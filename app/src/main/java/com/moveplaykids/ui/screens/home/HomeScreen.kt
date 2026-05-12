package com.moveplaykids.ui.screens.home

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moveplaykids.ui.components.MenuCard
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.DarkNavy
import com.moveplaykids.ui.theme.MintGreen
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    onGamesClick: () -> Unit,
    onExploreClick: () -> Unit,
    onParentClick: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.6f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "home_enter",
    )

    LaunchedEffect(Unit) {
        delay(100)
        visible = true
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFFE8F4FD), Color(0xFFF7F7F7)),
                )
            )
            .statusBarsPadding()
            .scale(scale),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Logo / Avatar
            Box(
                modifier = Modifier
                    .size(110.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(listOf(SunYellow, Coral))
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text("🏃", fontSize = 52.sp)
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = "MovePlay Kids",
                style = MaterialTheme.typography.headlineLarge,
                color = Coral,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "Hareket et, oyna, keşfet!",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.Gray,
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(40.dp))

            // Ana menü ızgarası
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MenuCard(
                    icon = "🎮",
                    label = "Oyunlar",
                    onClick = onGamesClick,
                    color = Coral,
                    modifier = Modifier.weight(1f),
                )
                MenuCard(
                    icon = "🔍",
                    label = "Keşfet",
                    onClick = onExploreClick,
                    color = Turquoise,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                MenuCard(
                    icon = "🏆",
                    label = "Skorlar",
                    onClick = { /* Faz 2 */ },
                    color = MintGreen,
                    modifier = Modifier.weight(1f),
                )
                MenuCard(
                    icon = "⚙️",
                    label = "Ebeveyn",
                    onClick = onParentClick,
                    color = DarkNavy,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}
