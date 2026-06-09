package com.moveplaykids.ui.screens.parent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.moveplaykids.service.tts.VoiceDataStatus
import com.moveplaykids.ui.components.KidsActionButton
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.DarkNavy
import com.moveplaykids.ui.theme.MintGreen
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise

@Composable
fun ParentScreen(
    onBack: () -> Unit,
    viewModel: ParentViewModel = hiltViewModel(),
) {
    var isUnlocked by remember { mutableStateOf(false) }

    if (!isUnlocked) {
        ParentPinScreen(onUnlock = { isUnlocked = true }, onBack = onBack)
        return
    }

    val stats by viewModel.stats.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF172033), Color(0xFF253D66), Color(0xFF1E6F78)),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Header(title = "⚙️ Ebeveyn Paneli", onBack = onBack)

            Spacer(Modifier.height(22.dp))

            Text("Bu Hafta", style = MaterialTheme.typography.headlineMedium, color = SunYellow)
            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(Icons.Rounded.Schedule, "Oyun Süresi", stats.weeklyPlaytimeFormatted, Turquoise, Modifier.weight(1f))
                StatCard(Icons.Rounded.SportsEsports, "Oturum", "${stats.weeklySessionCount}", Coral, Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(Icons.Rounded.EmojiEvents, "En Yüksek Skor", "${stats.highScore}", SunYellow, Modifier.weight(1f))
                StatCard(Icons.Rounded.ChildCare, "Aktivite", "${stats.activityCount}", MintGreen, Modifier.weight(1f))
            }

            Spacer(Modifier.height(28.dp))

            Text("Ayarlar", style = MaterialTheme.typography.headlineMedium, color = SunYellow)
            Spacer(Modifier.height(12.dp))

            SettingsCard {
                SettingRow("Ses Efektleri", viewModel.soundEnabled) { viewModel.updateSoundEnabled(it) }
                SettingRow("Sesli Anlatım", viewModel.ttsEnabled) { viewModel.updateTtsEnabled(it) }
                SettingRow("Zorlu Mod", viewModel.hardMode) { viewModel.updateHardMode(it) }
            }

            Spacer(Modifier.height(16.dp))

            // ── Ses Kalitesi Kartı ──
            VoiceQualityCard(viewModel = viewModel)

            Spacer(Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.12f)),
            ) {
                Text(
                    text = "🔒 Kamera görüntüsü cihaz üzerinde işlenir. Görüntü sunucuya gönderilmez. Çocuk güvenliği ve veri minimizasyonu önceliklidir.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.84f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(18.dp),
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun Header(title: String, onBack: () -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.size(52.dp)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = Color.White, modifier = Modifier.size(34.dp))
        }
        Text(title, style = MaterialTheme.typography.headlineLarge, color = Color.White, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
    }
}

@Composable
private fun StatCard(icon: ImageVector, label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(116.dp),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.12f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(5.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.12f)),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) { content() }
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = Color.White, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = SunYellow,
                checkedTrackColor = Turquoise.copy(alpha = 0.55f),
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.White.copy(alpha = 0.22f),
            ),
        )
    }
}

@Composable
private fun ParentPinScreen(onUnlock: () -> Unit, onBack: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }
    val correctPin = "1234"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF172033), Color(0xFF253D66)))),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Header(title = "Ebeveyn Girişi", onBack = onBack)
            Spacer(Modifier.height(34.dp))
            Text("PIN kodunu gir", color = Color.White, style = MaterialTheme.typography.headlineMedium)
            Text("Varsayılan PIN: 1234", color = Color.White.copy(alpha = 0.62f), fontSize = 16.sp)

            Spacer(Modifier.height(26.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(4) { index ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                color = if (isError) Coral else if (index < pin.length) SunYellow else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(12.dp),
                            ),
                    )
                }
            }

            if (isError) {
                Spacer(Modifier.height(14.dp))
                Text("Yanlış PIN, tekrar dene.", color = Coral, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(34.dp))

            val buttons = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "Sil", "0", "Tamam")
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                for (row in 0..3) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        for (col in 0..2) {
                            val btn = buttons[row * 3 + col]
                            KidsActionButton(
                                text = btn,
                                onClick = {
                                    isError = false
                                    when (btn) {
                                        "Sil" -> pin = pin.dropLast(1)
                                        "Tamam" -> {
                                            if (pin == correctPin) onUnlock() else {
                                                isError = true
                                                pin = ""
                                            }
                                        }
                                        else -> {
                                            if (pin.length < 4) pin += btn
                                            if (pin.length == 4) {
                                                if (pin == correctPin) onUnlock() else {
                                                    isError = true
                                                    pin = ""
                                                }
                                            }
                                        }
                                    }
                                },
                                color = when (btn) {
                                    "Tamam" -> MintGreen
                                    "Sil" -> Coral
                                    else -> Turquoise
                                },
                                modifier = Modifier.weight(1f).height(70.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ──────────────────────────────────────────────
 *  Ses Kalitesi Kartı — Yerleşik Yapay Zeka Motoru
 * ────────────────────────────────────────────── */

@Composable
private fun VoiceQualityCard(viewModel: ParentViewModel) {
    val voiceStatus by viewModel.voiceDataStatus.collectAsState()
    val voiceName by viewModel.selectedVoiceName.collectAsState()

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.12f)),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            // Başlık
            Text(
                text = "🎤 Sesli Anlatım Motoru",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
            )

            Spacer(Modifier.height(12.dp))

            // Durum göstergesi
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MintGreen,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Yerleşik Yapay Zeka Sesi (Offline)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintGreen,
                )
            }

            // Seçili ses adı
            voiceName?.let { name ->
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Aktif Model: $name",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.6f),
                )
            }

            // Açıklama
            Spacer(Modifier.height(12.dp))
            Text(
                text = "💡 Uygulama, cihaz üzerinde çalışan tamamen bağımsız ve gelişmiş bir yapay zeka ses motoru (Piper) kullanmaktadır. İnternet bağlantısı gerektirmez.",
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.55f),
                lineHeight = 18.sp,
            )
        }
    }
}

