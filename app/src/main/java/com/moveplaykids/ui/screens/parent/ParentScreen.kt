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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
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
        ParentPinScreen(
            onUnlock = { isUnlocked = true },
            onBack = onBack,
        )
        return
    }

    val stats by viewModel.stats.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF1A237E), Color(0xFF283593)))
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Geri",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Text(
                    text = "⚙️ Ebeveyn Paneli",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(24.dp))

            // Haftalık istatistikler
            Text(
                text = "Bu Hafta",
                style = MaterialTheme.typography.headlineMedium,
                color = SunYellow,
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatCard(
                    icon = Icons.Rounded.Schedule,
                    label = "Oyun Süresi",
                    value = stats.weeklyPlaytimeFormatted,
                    color = Turquoise,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    icon = Icons.Rounded.SportsEsports,
                    label = "Oturum",
                    value = "${stats.weeklySessionCount}",
                    color = Coral,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StatCard(
                    icon = Icons.Rounded.EmojiEvents,
                    label = "En Yüksek Skor",
                    value = "${stats.highScore}",
                    color = SunYellow,
                    modifier = Modifier.weight(1f),
                )
                StatCard(
                    icon = Icons.Rounded.ChildCare,
                    label = "Aktivite",
                    value = "${stats.activityCount}",
                    color = MintGreen,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(28.dp))

            // Ayarlar bölümü
            Text(
                text = "Ayarlar",
                style = MaterialTheme.typography.headlineMedium,
                color = SunYellow,
            )
            Spacer(Modifier.height(12.dp))

            SettingsCard {
                SettingRow(
                    label = "Ses Efektleri",
                    checked = viewModel.soundEnabled,
                    onCheckedChange = { viewModel.updateSoundEnabled(it) },
                )
                SettingRow(
                    label = "Sesli Anlatım (TTS)",
                    checked = viewModel.ttsEnabled,
                    onCheckedChange = { viewModel.updateTtsEnabled(it) },
                )
                SettingRow(
                    label = "Zorlu Mod",
                    checked = viewModel.hardMode,
                    onCheckedChange = { viewModel.updateHardMode(it) },
                )
            }

            Spacer(Modifier.height(16.dp))

            // Gizlilik notu
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.08f)),
            ) {
                Text(
                    text = "🔒 Tüm kamera verisi cihaz üzerinde işlenir. Hiçbir veri sunucuya gönderilmez. COPPA & KVKK uyumlu.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp),
                )
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun StatCard(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.height(100.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.15f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.10f)),
    ) {
        Column(modifier = Modifier.padding(4.dp)) { content() }
    }
}

@Composable
private fun SettingRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Turquoise, checkedTrackColor = Turquoise.copy(0.4f)),
        )
    }
}

@Composable
private fun ParentPinScreen(onUnlock: () -> Unit, onBack: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    val correctPin = "1234" // Basit PIN
    var isError by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A237E), Color(0xFF283593)))),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri", tint = Color.White)
                }
            }

            Spacer(Modifier.height(40.dp))
            Text("Ebeveyn Paneli", color = Color.White, style = MaterialTheme.typography.headlineLarge)
            Spacer(Modifier.height(8.dp))
            Text("Lütfen PIN girin", color = Color.White.copy(alpha = 0.7f), fontSize = 18.sp)
            
            Spacer(Modifier.height(32.dp))

            // PIN Dots
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                for (i in 0 until 4) {
                    val isFilled = i < pin.length
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .background(
                                color = if (isError) Coral else if (isFilled) SunYellow else Color.White.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(12.dp)
                            )
                    )
                }
            }

            if (isError) {
                Spacer(Modifier.height(16.dp))
                Text("Yanlış PIN!", color = Coral, fontWeight = FontWeight.Bold)
            }

            Spacer(Modifier.height(48.dp))

            // Numpad
            val buttons = listOf(
                "1", "2", "3",
                "4", "5", "6",
                "7", "8", "9",
                "C", "0", "OK"
            )
            
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                for (row in 0..3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (col in 0..2) {
                            val btn = buttons[row * 3 + col]
                            KidsActionButton(
                                text = btn,
                                onClick = {
                                    isError = false
                                    when (btn) {
                                        "C" -> pin = ""
                                        "OK" -> {
                                            if (pin == correctPin) onUnlock()
                                            else {
                                                isError = true
                                                pin = ""
                                            }
                                        }
                                        else -> {
                                            if (pin.length < 4) pin += btn
                                            if (pin.length == 4) {
                                                if (pin == correctPin) onUnlock()
                                                else {
                                                    isError = true
                                                    pin = ""
                                                }
                                            }
                                        }
                                    }
                                },
                                color = if (btn == "OK") MintGreen else if (btn == "C") Coral else Color.White.copy(alpha = 0.2f),
                                modifier = Modifier.size(80.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
