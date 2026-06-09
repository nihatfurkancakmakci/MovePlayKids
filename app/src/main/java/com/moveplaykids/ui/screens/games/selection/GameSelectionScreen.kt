package com.moveplaykids.ui.screens.games.selection

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.ForestGreenStart
import com.moveplaykids.ui.theme.MintGreen
import com.moveplaykids.ui.theme.PurplePinkStart
import com.moveplaykids.ui.theme.SkyBlueStart
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise
import kotlinx.coroutines.delay

data class GameEntry(
    val id: String,
    val title: String,
    val emoji: String,
    val description: String,
    val color: Color,
    val accentColor: Color,
    val ageRange: String,
    val isAvailable: Boolean = true,
)

private val GAMES = listOf(
    GameEntry(
        id = "balloon_pop",
        title = "Balon Patlat",
        emoji = "🎈",
        description = "Ellerini kaldır ve balonları patlat!",
        color = SkyBlueStart,
        accentColor = Turquoise,
        ageRange = "4-10",
    ),
    GameEntry(
        id = "endless_runner",
        title = "Altın Koşusu",
        emoji = "🏃",
        description = "Eğilerek altınları topla!",
        color = SunYellow,
        accentColor = Coral,
        ageRange = "5-10",
    ),
    GameEntry(
        id = "dodge_game",
        title = "Engel Kaç",
        emoji = "⚡",
        description = "Zıplayarak ve eğilerek geç!",
        color = PurplePinkStart,
        accentColor = MintGreen,
        ageRange = "6-10",
    ),
    GameEntry(
        id = "tetris_blocks",
        title = "Blok Yerleştir",
        emoji = "🧩",
        description = "Ellerini kullanarak blokları yerleştir!",
        color = PurplePinkStart,
        accentColor = MintGreen,
        ageRange = "5-10",
    ),
)

@Composable
fun GameSelectionScreen(
    onGameSelected: (String) -> Unit,
    onBack: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(80)
        visible = true
    }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.92f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "selection_enter",
    )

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
            )
            .scale(scale),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 18.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 14.dp),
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
                    text = "🎮 Oyun Seç",
                    style = MaterialTheme.typography.headlineLarge,
                    color = Coral,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
            }

            Text(
                text = "Bugün bedenimizi hangi oyunda kullanıyoruz?",
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF2C3E50).copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(Modifier.height(18.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(GAMES) { game ->
                    GameCard(game = game, onClick = { onGameSelected(game.id) })
                }
            }
        }
    }
}

@Composable
private fun GameCard(game: GameEntry, onClick: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "game_card_scale",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "game_card_idle")
    val idleScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "game_card_idle_scale",
    )

    Card(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .scale(scale * idleScale)
            .shadow(14.dp, RoundedCornerShape(30.dp), clip = false)
            .border(2.dp, Color.White.copy(alpha = 0.60f), RoundedCornerShape(30.dp)),
        interactionSource = interactionSource,
        shape = RoundedCornerShape(30.dp),
        colors = CardDefaults.cardColors(containerColor = game.color),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.38f),
                            game.accentColor.copy(alpha = 0.32f),
                            Color.Transparent,
                        ),
                    ),
                )
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(70.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.34f))
                    .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(game.emoji, fontSize = 42.sp, modifier = Modifier.scale(idleScale))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = game.title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = game.description,
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp, lineHeight = 16.sp),
                color = Color.White.copy(alpha = 0.90f),
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "🎂 ${game.ageRange} yaş",
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
            )
        }
    }
}
