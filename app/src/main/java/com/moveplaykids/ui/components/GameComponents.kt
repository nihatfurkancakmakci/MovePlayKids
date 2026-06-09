package com.moveplaykids.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise
import kotlinx.coroutines.delay

@Composable
fun KidsActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = Coral,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "btn_scale",
    )

    val context = androidx.compose.ui.platform.LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "button_idle")
    val idleScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1250),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "button_idle_scale",
    )
    val animatedColor by animateColorAsState(
        targetValue = if (enabled) color else Color(0xFFB0BEC5),
        label = "button_color",
    )

    Button(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            try {
                android.media.MediaPlayer.create(context, com.moveplaykids.R.raw.ui_tap)?.start()
            } catch (e: Exception) {}
            onClick()
        },
        modifier = modifier
            .heightIn(min = 64.dp)
            .scale(scale * idleScale)
            .shadow(10.dp, RoundedCornerShape(32.dp), clip = false)
            .background(
                Brush.linearGradient(
                    listOf(
                        animatedColor.copy(alpha = 0.98f),
                        animatedColor.copy(alpha = 0.78f),
                        SunYellow.copy(alpha = 0.40f),
                    ),
                ),
                RoundedCornerShape(32.dp),
            )
            .border(2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(32.dp)),
        interactionSource = interactionSource,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = Color.White,
            disabledContentColor = Color.White.copy(alpha = 0.65f),
        ),
        shape = RoundedCornerShape(32.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        icon?.let {
            Icon(it, contentDescription = null, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun GameCountdown(onCountdownFinished: () -> Unit) {
    var count by remember { mutableIntStateOf(3) }

    LaunchedEffect(Unit) {
        repeat(3) {
            delay(1000)
            count--
        }
        onCountdownFinished()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val scale by animateFloatAsState(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.3f, stiffness = 200f),
            label = "countdown_scale",
        )
        Text(
            text = if (count > 0) count.toString() else "Başla!",
            style = MaterialTheme.typography.displayLarge.copy(fontSize = 96.sp),
            color = SunYellow,
            modifier = Modifier.scale(scale),
        )
    }
}

@Composable
fun GameOverDialog(
    score: Int,
    onRestart: () -> Unit,
    onHome: () -> Unit,
) {
    Dialog(onDismissRequest = {}) {
        Card(
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp),
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("⭐ Harika! ⭐", style = MaterialTheme.typography.headlineLarge)
                Text(
                    text = "Skorun: $score",
                    style = MaterialTheme.typography.headlineMedium,
                    color = Coral,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KidsActionButton(
                        text = "Tekrar 🔄",
                        onClick = onRestart,
                        color = Turquoise,
                        modifier = Modifier.weight(1f),
                    )
                    KidsActionButton(
                        text = "Menü 🏠",
                        onClick = onHome,
                        color = Coral,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun MenuCard(
    icon: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = Coral,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 400f),
        label = "card_scale",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "menu_idle")
    val bob by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.035f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "menu_bob",
    )
    val haptic = LocalHapticFeedback.current
    val context = androidx.compose.ui.platform.LocalContext.current

    Card(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            try {
                android.media.MediaPlayer.create(context, com.moveplaykids.R.raw.ui_tap)?.start()
            } catch (e: Exception) {}
            onClick()
        },
        modifier = modifier
            .scale(scale * bob)
            .height(130.dp),
        interactionSource = interactionSource,
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = color),
        elevation = CardDefaults.cardElevation(defaultElevation = 14.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        listOf(
                            Color.White.copy(alpha = 0.42f),
                            color.copy(alpha = 0.82f),
                            color,
                        ),
                    ),
                ),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(24.dp)
                    .background(Color.White.copy(alpha = 0.28f), RoundedCornerShape(50)),
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(icon, fontSize = 46.sp, modifier = Modifier.scale(bob))
                Spacer(Modifier.height(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
