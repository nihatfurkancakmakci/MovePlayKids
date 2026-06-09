package com.moveplaykids.ui.screens.explore

import android.content.res.Configuration
import androidx.camera.core.CameraSelector
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.NavigateNext
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.moveplaykids.domain.model.Activity
import com.moveplaykids.domain.model.GameTrigger
import com.moveplaykids.ui.components.CameraPreviewView
import com.moveplaykids.ui.components.KidsActionButton
import com.moveplaykids.ui.theme.Coral
import com.moveplaykids.ui.theme.MintGreen
import com.moveplaykids.ui.theme.SunYellow
import com.moveplaykids.ui.theme.Turquoise

@Composable
fun ExploreScreen(
    onBack: () -> Unit,
    onGameTriggered: (String) -> Unit,
    viewModel: ExploreViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) { viewModel.startExplore() }
    DisposableEffect(Unit) { onDispose { viewModel.onDeclineActivity() } }

    Box(modifier = Modifier.fillMaxSize()) {
        // Arka kamera — nesne taramak için
        CameraPreviewView(
            onFrameAvailable = { imageProxy -> viewModel.processFrame(imageProxy) },
            modifier = Modifier.fillMaxSize(),
            cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA,
        )

        // Hedef kutusu — sadece SCANNING modunda göster
        if (state.phase == ExplorePhase.SCANNING) {
            ScanningFrame(
                isActive = state.liveLabel.isNotEmpty(),
                liveLabel = state.liveLabel,
            )
        }

        // Üst çubuk
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(12.dp)
                .background(Color.Black.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 6.dp),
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
                text = "🔍 Keşfet",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            Text(
                text = when (state.phase) {
                    ExplorePhase.SCANNING -> "📸"
                    ExplorePhase.ANNOUNCING -> "🔊"
                    ExplorePhase.SUGGESTING -> "💡"
                    ExplorePhase.ACTIVITY_GUIDE -> "🏃"
                },
                fontSize = 28.sp,
            )
        }

        // Nesne bilgi kartı
        AnimatedVisibility(
            visible = state.currentObjectEntry != null || state.suggestedActivity != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            val entry = state.currentObjectEntry
            if (entry != null) {
                ObjectInfoCard(
                    labelTr = entry.labelTr,
                    description = entry.descriptionTr,
                    phase = state.phase,
                    suggestedActivity = state.suggestedActivity,
                    currentStep = state.currentActivityStep,
                    onAccept = { viewModel.onAcceptActivity() },
                    onDecline = { viewModel.onDeclineActivity() },
                    onNextStep = { viewModel.onNextStep() },
                    modifier = Modifier.navigationBarsPadding(),
                )
            } else if (state.suggestedActivity != null) {
                // Bilinmeyen nesne için generic aktivite kartı
                ObjectInfoCard(
                    labelTr = state.liveLabel.substringBefore(" "),
                    description = "Hadi bununla bir şeyler yapalım!",
                    phase = state.phase,
                    suggestedActivity = state.suggestedActivity,
                    currentStep = state.currentActivityStep,
                    onAccept = { viewModel.onAcceptActivity() },
                    onDecline = { viewModel.onDeclineActivity() },
                    onNextStep = { viewModel.onNextStep() },
                    modifier = Modifier.navigationBarsPadding(),
                )
            }
        }

        // Oyun teklif dialog
        state.pendingGameTrigger?.let { trigger ->
            GameTriggerDialog(
                trigger = trigger,
                onAccept = {
                    val gameId = viewModel.onGameTriggerAccepted()
                    gameId?.let { onGameTriggered(it) }
                },
                onDecline = { viewModel.onGameTriggerDeclined() },
            )
        }
    }
}

// ── Hedef Kutusu ─────────────────────────────────────────────────────────────
@Composable
private fun ScanningFrame(isActive: Boolean, liveLabel: String) {
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Landscape: cihaz yatay — nesne dikey olabilir (laptop, ekran)
    // Bu yüzden kutunun genişliğini düşür, yüksekliğini artir
    val wFrac = if (isLandscape) 0.48f else 0.82f
    val hFrac = if (isLandscape) 0.90f else 0.55f

    val infiniteTransition = rememberInfiniteTransition(label = "scan")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val frameColor = if (isActive) SunYellow else Color.White

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        // Karartma overlay — kutunun dışını karart, içi temiz
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val frameW = size.width * wFrac
                    val frameH = size.height * hFrac
                    val left   = (size.width - frameW) / 2f
                    val top    = (size.height - frameH) / 2f
                    val corner = 32f

                    val cutoutPath = Path().apply {
                        addRoundRect(
                            RoundRect(
                                rect = Rect(Offset(left, top), Size(frameW, frameH)),
                                cornerRadius = CornerRadius(corner),
                            )
                        )
                    }

                    onDrawWithContent {
                        drawContent()
                        // Karartma — cutout dışı
                        clipPath(cutoutPath, clipOp = ClipOp.Difference) {
                            drawRect(color = Color.Black.copy(alpha = 0.50f))
                        }
                    }
                },
        )

        // Animasyonlu çerçeve çizgisi
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val frameW = size.width * wFrac * pulse
                    val frameH = size.height * hFrac * pulse
                    val left   = (size.width - frameW) / 2f
                    val top    = (size.height - frameH) / 2f

                    onDrawWithContent {
                        drawContent()
                        // Ana çerçeve
                        drawRoundRect(
                            color = frameColor,
                            topLeft = Offset(left, top),
                            size = Size(frameW, frameH),
                            cornerRadius = CornerRadius(32f),
                            style = Stroke(width = 4f),
                        )
                        // Köşe vurguları
                        val cLen = 40f
                        val lns = listOf(
                            // sol üst
                            Pair(Offset(left, top + cLen), Offset(left, top)),
                            Pair(Offset(left, top), Offset(left + cLen, top)),
                            // sağ üst
                            Pair(Offset(left + frameW - cLen, top), Offset(left + frameW, top)),
                            Pair(Offset(left + frameW, top), Offset(left + frameW, top + cLen)),
                            // sol alt
                            Pair(Offset(left, top + frameH - cLen), Offset(left, top + frameH)),
                            Pair(Offset(left, top + frameH), Offset(left + cLen, top + frameH)),
                            // sağ alt
                            Pair(Offset(left + frameW - cLen, top + frameH), Offset(left + frameW, top + frameH)),
                            Pair(Offset(left + frameW, top + frameH - cLen), Offset(left + frameW, top + frameH)),
                        )
                        lns.forEach { (a, b) ->
                            drawLine(frameColor, a, b, strokeWidth = 6f)
                        }
                    }
                },
        )

        // Alt yardım metni
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(top = (280).dp), // çerçevenin altına yerleş
        ) {
            Spacer(Modifier.height(8.dp))
            if (liveLabel.isNotEmpty()) {
                Text(
                    text = "🔍 $liveLabel",
                    color = SunYellow,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.70f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                )
            } else {
                Text(
                    text = "📦 Nesneyi çerçeveye tut!",
                    color = Color.White,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .background(Color.Black.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }
        }
    }
}

// ── Nesne Bilgi Kartı ─────────────────────────────────────────────────────────
@Composable
private fun ObjectInfoCard(
    labelTr: String,
    description: String,
    phase: ExplorePhase,
    suggestedActivity: Activity?,
    currentStep: Int,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(labelTr, style = MaterialTheme.typography.headlineLarge, color = Coral)
            Spacer(Modifier.height(8.dp))

            when (phase) {
                ExplorePhase.ANNOUNCING -> {
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = Color.DarkGray,
                    )
                }

                ExplorePhase.SUGGESTING -> {
                    suggestedActivity?.let { activity ->
                        Text(
                            text = "🎯 ${activity.title}",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            KidsActionButton(
                                text = "Hayır 👋", onClick = onDecline,
                                color = Color(0xFFB0BEC5), modifier = Modifier.weight(1f),
                            )
                            KidsActionButton(
                                text = "Yapalım! 🏃", onClick = onAccept,
                                color = MintGreen, modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                ExplorePhase.ACTIVITY_GUIDE -> {
                    suggestedActivity?.let { activity ->
                        val step = activity.steps.getOrNull(currentStep)
                        Text(
                            text = "Adım ${currentStep + 1} / ${activity.steps.size}",
                            style = MaterialTheme.typography.labelMedium, color = Color.Gray,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = step?.instruction ?: "",
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center,
                        )
                        step?.tip?.let { tip ->
                            Spacer(Modifier.height(6.dp))
                            Text("💡 $tip", style = MaterialTheme.typography.bodyLarge,
                                color = SunYellow, textAlign = TextAlign.Center)
                        }
                        Spacer(Modifier.height(16.dp))
                        KidsActionButton(
                            text = if (currentStep < activity.steps.size - 1) "Sonraki ➡️" else "Bitti! 🎉",
                            onClick = onNextStep, color = Turquoise,
                            icon = Icons.AutoMirrored.Rounded.NavigateNext,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                else -> Unit
            }
        }
    }
}

// ── Oyun Teklif Dialog ────────────────────────────────────────────────────────
@Composable
private fun GameTriggerDialog(
    trigger: GameTrigger,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f)),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(32.dp),
            shape = RoundedCornerShape(32.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 20.dp),
        ) {
            Column(
                modifier = Modifier.padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text("🎮", fontSize = 56.sp)
                Text(
                    text = trigger.promptTr,
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center, color = Coral,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    KidsActionButton(text = "Hayır 🙅", onClick = onDecline,
                        color = Color(0xFFB0BEC5), modifier = Modifier.weight(1f))
                    KidsActionButton(text = trigger.confirmLabel, onClick = onAccept,
                        color = Coral, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
