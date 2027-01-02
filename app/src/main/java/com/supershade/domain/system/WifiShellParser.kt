package com.supershade.domain.system

/** One nearby network, as reported by `cmd wifi list-scan-results`. */
data class WifiNetwork(val ssid: String, val rssi: Int, val security: WifiSecurity)

enum class WifiSecurity(val shellName: String) { OPEN("open"), OWE("owe"), WPA2("wpa2"), WPA3("wpa3"), OTHER("") }

private val SCAN_LINE = Regex("""^\s*[0-9a-fA-F:]{17}\s+\d+\s+(-?\d+)(?:\([^)]*\))?\s+>?[\d.]+\s+(.*?)\s*(\[.*)$""")
private val SAVED_LINE = Regex("""^\s*(\d+)\s+(.*?)\s+(?:open|owe|wpa|wep|sae|psk|eap|dpp|wapi|passpoint)\S*\s*$""", RegexOption.IGNORE_CASE)

/** Named networks only, one per name at its strongest signal, strongest first. */
fun parseScanResults(output: String): List<WifiNetwork> = output.lineSequence()
    .mapNotNull { line ->
        val (rssi, ssid, flags) = SCAN_LINE.find(line)?.destructured ?: return@mapNotNull null
        if (ssid.isBlank()) return@mapNotNull null
        val security = when {
            "EAP" in flags || "WEP" in flags -> WifiSecurity.OTHER
            "PSK" in flags -> WifiSecurity.WPA2
            "SAE" in flags -> WifiSecurity.WPA3
            "OWE" in flags -> WifiSecurity.OWE
            else -> WifiSecurity.OPEN
        }
        WifiNetwork(ssid, rssi.toInt(), security)
    }
    .sortedByDescending { it.rssi }
    .distinctBy { it.ssid }
    .toList()

/** Saved network name to its id, from `cmd wifi list-networks`. */
fun parseSavedNetworks(output: String): Map<String, Int> = output.lineSequence()
    .mapNotNull { line -> SAVED_LINE.find(line)?.destructured?.let { (id, ssid) -> ssid to id.toInt() } }
    .toMap()
