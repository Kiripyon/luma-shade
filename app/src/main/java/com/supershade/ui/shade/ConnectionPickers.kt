package com.supershade.ui.shade

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.supershade.domain.system.WifiNetwork
import com.supershade.domain.system.WifiSecurity
import com.supershade.domain.system.parseSavedNetworks
import com.supershade.domain.system.parseScanResults
import com.supershade.shizuku.StatusBarGovernor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.koin.core.context.GlobalContext

@Composable
private fun PickerRow(name: String, status: String, highlighted: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = if (highlighted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                name, style = MaterialTheme.typography.bodyMedium, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
            )
            Text(status, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Nearby networks; tap to join without leaving the shade. Needs Shizuku. */
@Composable
internal fun WifiNetworkPicker(currentSsid: String) {
    val governor = remember { GlobalContext.get().get<StatusBarGovernor>() }
    val scope = rememberCoroutineScope()
    var networks by remember { mutableStateOf<List<WifiNetwork>?>(null) }
    var saved by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var connected by remember { mutableStateOf(currentSsid) }
    var asking by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var scans by remember { mutableStateOf(0) }

    suspend fun read() {
        saved = parseSavedNetworks(governor.runShellOutput("cmd", "wifi", "list-networks"))
        networks = parseScanResults(governor.runShellOutput("cmd", "wifi", "list-scan-results"))
    }
    LaunchedEffect(scans) {
        read() // what Android already knows, straight away
        governor.runShell("cmd", "wifi", "start-scan")
        delay(3_000L)
        read()
    }

    fun join(network: WifiNetwork, pass: String?) {
        if (busy) return
        busy = true
        asking = null
        password = ""
        message = "Connecting to ${network.ssid}…"
        scope.launch {
            val id = saved[network.ssid]
            val sent = when {
                pass != null -> governor.runShell("cmd", "wifi", "connect-network", network.ssid, network.security.shellName, pass)
                id != null -> governor.connectSavedWifi(id)
                else -> governor.runShell("cmd", "wifi", "connect-network", network.ssid, network.security.shellName)
            }
            var ok = false
            var tries = 0
            while (sent && !ok && tries++ < 10) {
                delay(1_000L)
                ok = governor.runShellOutput("cmd", "wifi", "status").contains("connected to \"${network.ssid}\"")
            }
            if (ok) {
                connected = network.ssid
                message = null
            } else {
                message = if (pass != null) "Couldn't connect. Check the password." else "Couldn't connect from here. Try Wi-Fi Settings."
                // Don't leave a network saved with a wrong password.
                if (pass != null && id == null) {
                    parseSavedNetworks(governor.runShellOutput("cmd", "wifi", "list-networks"))[network.ssid]
                        ?.let { governor.runShell("cmd", "wifi", "forget-network", it.toString()) }
                }
            }
            read()
            busy = false
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Networks", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { scans++ }) { Text("Refresh") }
        }
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        val list = networks
        if (list == null) Text("Looking for networks…", style = MaterialTheme.typography.bodySmall)
        else if (list.isEmpty()) Text("None found. Check Wi-Fi is on and Shizuku is running.", style = MaterialTheme.typography.bodySmall)
        list.orEmpty().sortedByDescending { it.ssid == connected }.take(8).forEach { network ->
            val isCurrent = network.ssid == connected
            val isSaved = network.ssid in saved
            val signal = if (network.rssi >= -60) "Strong" else if (network.rssi >= -75) "Good" else "Weak"
            val kind = when {
                isCurrent -> "Connected"
                isSaved -> "Saved · $signal"
                network.security == WifiSecurity.OPEN || network.security == WifiSecurity.OWE -> "Open · $signal"
                else -> "Password · $signal"
            }
            PickerRow(network.ssid, kind, isCurrent) {
                when {
                    isCurrent -> Unit
                    isSaved || network.security == WifiSecurity.OPEN || network.security == WifiSecurity.OWE -> join(network, null)
                    network.security == WifiSecurity.OTHER -> message = "Set this one up in Wi-Fi Settings."
                    else -> { asking = network.ssid; password = "" }
                }
            }
            if (asking == network.ssid) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(onGo = { if (password.length >= 8) join(network, password) }),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(onClick = { join(network, password) }, enabled = password.length >= 8) { Text("Connect") }
            }
        }
    }
}

/** Paired devices; tap to connect or disconnect. Needs Shizuku. */
@Composable
internal fun BluetoothDevicePicker() {
    val context = LocalContext.current
    val governor = remember { GlobalContext.get().get<StatusBarGovernor>() }
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun isConnected(device: BluetoothDevice): Boolean = runCatching {
        BluetoothDevice::class.java.getMethod("isConnected").invoke(device) as Boolean
    }.getOrDefault(false)

    val devices = remember(refresh) {
        runCatching {
            context.getSystemService(BluetoothManager::class.java)?.adapter?.bondedDevices
                ?.map { Triple(it, it.name ?: it.address, isConnected(it)) }
                ?.sortedWith(compareByDescending<Triple<BluetoothDevice, String, Boolean>> { it.third }.thenBy { it.second })
        }.getOrNull().orEmpty()
    }

    if (devices.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("Paired Devices", style = MaterialTheme.typography.labelMedium)
        message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        devices.take(8).forEach { (device, name, connected) ->
            val status = when {
                busy == device.address -> if (connected) "Disconnecting…" else "Connecting…"
                connected -> "Connected"
                else -> "Tap to connect"
            }
            PickerRow(name, status, connected) {
                if (busy != null) return@PickerRow
                busy = device.address
                message = null
                scope.launch {
                    val sent = governor.setBluetoothDevice(device.address, !connected)
                    var tries = 0
                    while (sent && isConnected(device) == connected && tries++ < 10) delay(1_000L)
                    if (isConnected(device) == connected) {
                        message = "That didn't work. Try Bluetooth Settings."
                    }
                    busy = null
                    refresh++
                }
            }
        }
    }
}
