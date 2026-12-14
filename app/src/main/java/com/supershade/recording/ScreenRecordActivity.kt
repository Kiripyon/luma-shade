package com.supershade.recording

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat

/**
 * Started by the Screen Record tile: asks "with or without audio", then Android's own
 * screen-capture consent (required every time), then hands the consent to
 * [ScreenRecordService]. Transparent, so only the dialogs show.
 */
class ScreenRecordActivity : ComponentActivity() {

    private var withAudio = false
    private var showChoice by mutableStateOf(true)

    private val micPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            withAudio = false
            Toast.makeText(this, "No microphone access, recording without audio", Toast.LENGTH_SHORT).show()
        }
        askCaptureConsent()
    }

    private val captureConsent = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            ScreenRecordService.start(this, result.resultCode, result.data!!, withAudio)
        }
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) showChoice = false
        setContent {
            val ctx = LocalContext.current
            val scheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicDarkColorScheme(ctx) else darkColorScheme()
            MaterialTheme(colorScheme = scheme) {
                if (showChoice) {
                    AlertDialog(
                        onDismissRequest = { finish() },
                        shape = RoundedCornerShape(28.dp),
                        title = { Text("Start screen recording?") },
                        text = {
                            Text(
                                "Luma Shade records everything shown on your screen, including notifications. " +
                                    "Recordings are saved to Movies/Luma Shade.",
                            )
                        },
                        confirmButton = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { choose(audio = true) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Default.Mic, contentDescription = null)
                                    Text("  Record with Audio")
                                }
                                FilledTonalButton(
                                    onClick = { choose(audio = false) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                ) {
                                    Icon(Icons.Default.MicOff, contentDescription = null)
                                    Text("  Record without Audio")
                                }
                                TextButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) {
                                    Text("Cancel")
                                }
                            }
                        },
                    )
                }
            }
        }
    }

    private fun choose(audio: Boolean) {
        withAudio = audio
        showChoice = false
        val hasMic = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (audio && !hasMic) micPermission.launch(Manifest.permission.RECORD_AUDIO) else askCaptureConsent()
    }

    private fun askCaptureConsent() {
        val mpm = getSystemService(MediaProjectionManager::class.java)
        if (mpm == null) { finish(); return }
        runCatching { captureConsent.launch(mpm.createScreenCaptureIntent()) }
            .onFailure { finish() }
    }

    companion object {
        fun intent(ctx: android.content.Context): Intent = Intent(ctx, ScreenRecordActivity::class.java)
    }
}
