package com.moveplaykids

import android.Manifest
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.moveplaykids.service.tts.TTSManager
import com.moveplaykids.ui.navigation.MovePlayNavHost
import com.moveplaykids.ui.theme.MovePlayTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var ttsManager: TTSManager

    private var cameraGranted by mutableStateOf(false)

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        cameraGranted = granted
        if (!granted) {
            Toast.makeText(
                this,
                "MovePlay Kids kamera erişimi olmadan çalışamaz 📷",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Runtime kamera izni iste
        cameraGranted = checkSelfPermission(Manifest.permission.CAMERA) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
        if (!cameraGranted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }

        // Yüksek kaliteli offline ses verisini kontrol et
        ttsManager.ensureVoiceDataAvailable()

        setContent {
            MovePlayTheme {
                MovePlayNavHost(cameraGranted = cameraGranted)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Kullanıcı TTS ayarlarından döndüğünde sesi yeniden yükle
        // (ses paketi indirmişse yeni sesi kullan)
        if (ttsManager.isReady.value && !ttsManager.hasHighQualityOfflineVoice()) {
            ttsManager.reinitialize()
        }
    }
}
