package com.moveplaykids.ui.screens.home

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moveplaykids.ui.components.MenuCard
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.DarkNavy
import com.moveplaykids.ui.theme.MintGreen
import com.moveplaykids.ui.theme.SoftPink
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(
    onGamesClick: () -> Unit,
    onExploreClick: () -> Unit,
    onScoresClick: () -> Unit,
    onParentClick: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.88f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow,
        ),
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
                    listOf(
                        Color(0xFFFFF6DC),
                        Color(0xFFEAF9FF),
                        Color(0xFFFFEEF5),
                    ),
                ),
            )
            .statusBarsPadding(),
    ) {
        PlayfulBackground()
        FloatingBubble(color = Turquoise, size = 120, x = (-22), y = 40, delay = 0)
        FloatingBubble(color = SunYellow, size = 82, x = 300, y = 92, delay = 250)
        FloatingBubble(color = SoftPink, size = 96, x = 28, y = 610, delay = 500)
        FloatingBubble(color = MintGreen, size = 132, x = 280, y = 670, delay = 750)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .scale(scale)
                .padding(horizontal = 24.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BrandBadge()

            Spacer(Modifier.height(14.dp))

            Text(
                text = "MovePlay Kids",
                style = MaterialTheme.typography.headlineLarge,
                color = DarkNavy,
                textAlign = TextAlign.Center,
            )

            Text(
                text = "Hareket et, oyna, keşfet!",
                style = MaterialTheme.typography.bodyLarge,
                color = DarkNavy.copy(alpha = 0.72f),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Bugün hangi maceraya gidelim?",
                style = MaterialTheme.typography.titleMedium,
                color = Coral,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .background(Color.White.copy(alpha = 0.78f), RoundedCornerShape(24.dp))
                    .border(1.dp, Color.White, RoundedCornerShape(24.dp))
                    .padding(horizontal = 18.dp, vertical = 10.dp),
            )

            Spacer(Modifier.height(32.dp))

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
                    onClick = onScoresClick,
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

        AnimatedBunnyFriend()
    }
}

@Composable
private fun PlayfulBackground() {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val trail = Path().apply {
            moveTo(size.width * 0.08f, size.height * 0.25f)
            cubicTo(
                size.width * 0.32f,
                size.height * 0.08f,
                size.width * 0.72f,
                size.height * 0.36f,
                size.width * 0.92f,
                size.height * 0.16f,
            )
        }
        drawPath(
            path = trail,
            color = Coral.copy(alpha = 0.16f),
            style = Stroke(width = 8.dp.toPx()),
        )

        val dots = listOf(
            Offset(size.width * 0.18f, size.height * 0.18f) to SunYellow,
            Offset(size.width * 0.72f, size.height * 0.22f) to Turquoise,
            Offset(size.width * 0.86f, size.height * 0.48f) to Coral,
            Offset(size.width * 0.16f, size.height * 0.72f) to MintGreen,
            Offset(size.width * 0.66f, size.height * 0.80f) to SoftPink,
        )
        dots.forEachIndexed { index, (offset, color) ->
            drawCircle(color = color.copy(alpha = 0.32f), radius = (8 + index * 2).dp.toPx(), center = offset)
            drawCircle(color = Color.White.copy(alpha = 0.42f), radius = 4.dp.toPx(), center = offset + Offset(4.dp.toPx(), -4.dp.toPx()))
        }
    }
}

@Composable
private fun AnimatedBunnyFriend() {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val infiniteTransition = rememberInfiniteTransition(label = "bunny_friend")
        val progress by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 9800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "bunny_route",
        )
        val hop by infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "bunny_hop",
        )
        val look by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "bunny_look",
        )

        val bunnySize = 112.dp
        val startX = 6.dp
        val endX = maxWidth - bunnySize - 6.dp
        val topY = maxHeight * 0.52f
        val bottomY = maxHeight * 0.70f

        val runRight = progress < 0.34f
        val stopRight = progress in 0.34f..0.48f
        val runLeft = progress in 0.48f..0.82f
        val stopLeft = progress >= 0.82f
        val isRunning = runRight || runLeft

        val x = when {
            runRight -> startX + (endX - startX) * (progress / 0.34f)
            stopRight -> endX
            runLeft -> endX - (endX - startX) * ((progress - 0.48f) / 0.34f)
            else -> startX
        }
        val baseY = if (runRight || stopRight) topY else bottomY
        val jump = if (isRunning) kotlin.math.sin(hop * Math.PI).toFloat() else 0f
        val y = baseY - (jump * 42f).dp
        val direction = if (runLeft) -1f else 1f
        val legCycle = if (isRunning) kotlin.math.sin(hop * Math.PI * 2f).toFloat() else 0f
        val earCycle = if (isRunning) kotlin.math.sin((hop + 0.15f) * Math.PI * 2f).toFloat() else look * 0.18f
        val blink = !isRunning && ((progress * 100).toInt() % 20 < 4)
        val lookOffset = if (isRunning) 0f else look

        BunnyStarTrail(
            bunnyX = x,
            bunnyY = y,
            progress = progress,
            direction = direction,
            visible = isRunning,
        )

        Canvas(
            modifier = Modifier
                .offset(x = x, y = y)
                .size(bunnySize)
                .graphicsLayer {
                    scaleX = direction
                    rotationZ = direction * jump * 5f
                },
        ) {
            drawBunnyCharacter(
                legCycle = legCycle,
                earCycle = earCycle,
                blink = blink,
                lookOffset = lookOffset,
            )
        }
    }
}

@Composable
private fun BunnyStarTrail(
    bunnyX: Dp,
    bunnyY: Dp,
    progress: Float,
    direction: Float,
    visible: Boolean,
) {
    if (!visible) return

    val stars = listOf(
        Triple(0.08f, 0.dp, 20.sp),
        Triple(0.17f, 18.dp, 16.sp),
        Triple(0.26f, (-14).dp, 13.sp),
        Triple(0.35f, 30.dp, 12.sp),
        Triple(0.44f, (-2).dp, 10.sp),
    )

    stars.forEachIndexed { index, (distance, yOffset, size) ->
        val driftX = (distance * 230f * direction).dp
        val fadeScale = 1f - index * 0.10f
        Text(
            text = if (index % 2 == 0) "⭐" else "✦",
            fontSize = size,
            color = SunYellow.copy(alpha = 0.85f),
            modifier = Modifier
                .offset(
                    x = bunnyX - driftX,
                    y = bunnyY + 56.dp + yOffset,
                )
                .scale(fadeScale + kotlin.math.sin((progress + distance) * 8f).toFloat() * 0.08f),
        )
    }
}

private fun DrawScope.drawBunnyCharacter(
    legCycle: Float,
    earCycle: Float,
    blink: Boolean,
    lookOffset: Float,
) {
    val w = size.width
    val h = size.height
    val white = Color(0xFFFFFBF4)
    val outline = Color(0xFF57453A)
    val innerEar = Color(0xFFFFB8C8)
    val cheek = Color(0xFFFF9CAA)

    val footSwing = legCycle * w * 0.08f
    val armSwing = -legCycle * w * 0.08f
    val earSwing = earCycle * w * 0.05f
    val eyeShift = lookOffset * w * 0.025f

    drawOval(
        color = Color(0xFF5D4037).copy(alpha = 0.18f),
        topLeft = Offset(w * 0.18f, h * 0.84f),
        size = Size(w * 0.62f, h * 0.10f),
    )

    drawLine(
        color = outline.copy(alpha = 0.58f),
        start = Offset(w * 0.42f, h * 0.70f),
        end = Offset(w * (0.28f + footSwing / w), h * 0.90f),
        strokeWidth = w * 0.08f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = outline.copy(alpha = 0.58f),
        start = Offset(w * 0.55f, h * 0.70f),
        end = Offset(w * (0.70f - footSwing / w), h * 0.90f),
        strokeWidth = w * 0.08f,
        cap = StrokeCap.Round,
    )

    drawOval(
        color = white,
        topLeft = Offset(w * 0.25f, h * 0.44f),
        size = Size(w * 0.52f, h * 0.40f),
    )
    drawOval(
        color = Color.White,
        topLeft = Offset(w * 0.38f, h * 0.53f),
        size = Size(w * 0.26f, h * 0.24f),
    )

    drawLine(
        color = white,
        start = Offset(w * 0.36f, h * 0.57f),
        end = Offset(w * (0.18f + armSwing / w), h * 0.68f),
        strokeWidth = w * 0.07f,
        cap = StrokeCap.Round,
    )
    drawLine(
        color = white,
        start = Offset(w * 0.66f, h * 0.57f),
        end = Offset(w * (0.84f - armSwing / w), h * 0.68f),
        strokeWidth = w * 0.07f,
        cap = StrokeCap.Round,
    )

    drawOval(
        color = white,
        topLeft = Offset(w * (0.27f - earSwing / w), h * 0.03f),
        size = Size(w * 0.17f, h * 0.46f),
    )
    drawOval(
        color = white,
        topLeft = Offset(w * (0.56f + earSwing / w), h * 0.03f),
        size = Size(w * 0.17f, h * 0.46f),
    )
    drawOval(
        color = innerEar,
        topLeft = Offset(w * (0.31f - earSwing / w), h * 0.10f),
        size = Size(w * 0.08f, h * 0.32f),
    )
    drawOval(
        color = innerEar,
        topLeft = Offset(w * (0.60f + earSwing / w), h * 0.10f),
        size = Size(w * 0.08f, h * 0.32f),
    )

    drawCircle(color = white, radius = w * 0.25f, center = Offset(w * 0.50f, h * 0.38f))
    drawCircle(color = cheek.copy(alpha = 0.46f), radius = w * 0.055f, center = Offset(w * 0.35f, h * 0.44f))
    drawCircle(color = cheek.copy(alpha = 0.46f), radius = w * 0.055f, center = Offset(w * 0.65f, h * 0.44f))

    if (blink) {
        drawLine(
            color = outline,
            start = Offset(w * 0.39f, h * 0.36f),
            end = Offset(w * 0.47f, h * 0.36f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = outline,
            start = Offset(w * 0.55f, h * 0.36f),
            end = Offset(w * 0.63f, h * 0.36f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round,
        )
    } else {
        drawCircle(color = outline, radius = w * 0.035f, center = Offset(w * 0.43f + eyeShift, h * 0.36f))
        drawCircle(color = outline, radius = w * 0.035f, center = Offset(w * 0.59f + eyeShift, h * 0.36f))
        drawCircle(color = Color.White, radius = w * 0.011f, center = Offset(w * 0.44f + eyeShift, h * 0.35f))
        drawCircle(color = Color.White, radius = w * 0.011f, center = Offset(w * 0.60f + eyeShift, h * 0.35f))
    }

    drawCircle(color = Coral, radius = w * 0.026f, center = Offset(w * 0.52f, h * 0.43f))
    drawLine(
        color = outline.copy(alpha = 0.65f),
        start = Offset(w * 0.52f, h * 0.46f),
        end = Offset(w * 0.52f, h * 0.50f),
        strokeWidth = w * 0.012f,
        cap = StrokeCap.Round,
    )
}

@Composable
private fun BrandBadge() {
    val infiniteTransition = rememberInfiniteTransition(label = "brand_badge")
    val float by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "brand_float",
    )

    Box(
        modifier = Modifier
            .size(128.dp)
            .scale(float)
            .shadow(22.dp, RoundedCornerShape(38.dp), clip = false)
            .clip(RoundedCornerShape(38.dp))
            .background(
                Brush.linearGradient(
                    listOf(DarkNavy, Color(0xFF253D66), Coral),
                ),
            )
            .border(3.dp, Color.White.copy(alpha = 0.70f), RoundedCornerShape(38.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .offset(x = 16.dp, y = 18.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(SunYellow),
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-16).dp, y = (-18).dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(MintGreen),
        )
        Text("▶", color = Color.White, fontSize = 58.sp)
    }
}

@Composable
private fun FloatingBubble(color: Color, size: Int, x: Int, y: Int, delay: Int) {
    val infiniteTransition = rememberInfiniteTransition(label = "bubble_$x$y")
    val drift by infiniteTransition.animateFloat(
        initialValue = -8f,
        targetValue = 8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800 + delay, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "bubble_drift_$x$y",
    )

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = x.dp.roundToPx(),
                    y = (y + drift).dp.roundToPx(),
                )
            }
            .size(size.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.18f)),
    )
}
