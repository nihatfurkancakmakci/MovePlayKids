package com.moveplaykids.ui.screens.scores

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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.moveplaykids.ui.screens.parent.ParentViewModel
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.DarkNavy
import com.moveplaykids.ui.theme.MintGreen
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise

@Composable
fun ScoresScreen(
    onBack: () -> Unit,
    viewModel: ParentViewModel = hiltViewModel(),
) {
    val stats by viewModel.stats.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFFFFF6DC),
                        Color(0xFFEAF9FF),
                        Color(0xFFFFEEF5),
                    ),
                ),
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.size(52.dp)) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Geri",
                        tint = Coral,
                        modifier = Modifier.size(34.dp),
                    )
                }
                Text(
                    text = "🏆 Skorlar",
                    style = MaterialTheme.typography.headlineLarge,
                    color = DarkNavy,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(Modifier.height(18.dp))

            ScoreHero(
                score = stats.highScore,
                sessions = stats.weeklySessionCount,
                playtime = stats.weeklyPlaytimeFormatted,
            )

            Spacer(Modifier.height(18.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ScoreStat("⏱️", "Bu hafta", stats.weeklyPlaytimeFormatted, Turquoise, Modifier.weight(1f))
                ScoreStat("🎮", "Oturum", "${stats.weeklySessionCount}", Coral, Modifier.weight(1f))
            }

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                ScoreStat("⭐", "En yüksek", "${stats.highScore}", SunYellow, Modifier.weight(1f))
                ScoreStat("💡", "Aktivite", "${stats.activityCount}", MintGreen, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ScoreHero(score: Int, sessions: Int, playtime: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = DarkNavy),
        elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("Harika gidiyorsun!", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.height(8.dp))
            Text("⭐ $score", style = MaterialTheme.typography.displayLarge, color = SunYellow)
            Text(
                text = "$sessions oyun oturumu · $playtime hareketli süre",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ScoreStat(icon: String, label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.height(130.dp),
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(icon, style = MaterialTheme.typography.headlineMedium)
            Text(value, style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Text(label, style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.86f))
        }
    }
}
