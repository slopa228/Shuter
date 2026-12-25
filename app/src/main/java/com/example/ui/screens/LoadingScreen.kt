package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.components.AtmosphericBackdrop
import com.example.ui.components.TacticalCornerBrackets
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHp
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBg
import kotlinx.coroutines.delay

private val LOADING_TIPS = listOf(
    "Скелеты держат дистанцию — обходи их с фланга или прижимай к стенам!",
    "Каждые 5 минут карта перезапускается со свежими сундуками и лутом.",
    "Золотые сундуки чаще прячутся у стен руин и рядом с боссами.",
    "Используй быструю аптечку прямо в бою, чтобы пережить волну мутантов."
)

private val LOADING_STAGES = listOf(
    "Подготовка арены...",
    "Загрузка текстур мира...",
    "Синхронизация арсенала...",
    "Подключение к отряду..."
)

@Composable
fun LoadingScreen() {
    val infinite = rememberInfiniteTransition(label = "loading_fx")
    val barProgress by infinite.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.96f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bar_progress"
    )
    val shimmer by infinite.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer"
    )
    val ringSpin by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_spin"
    )
    val pulse by infinite.animateFloat(
        initialValue = 0.7f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    var tipIndex by remember { mutableIntStateOf(0) }
    var stageIndex by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(2_800L)
            tipIndex = (tipIndex + 1) % LOADING_TIPS.size
        }
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_150L)
            stageIndex = (stageIndex + 1) % LOADING_STAGES.size
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBg)
    ) {
        AtmosphericBackdrop(
            imageRes = R.drawable.img_loading_bg,
            contentDescription = "Загрузка мира PixelStrike",
            scrimColors = listOf(
                VoidBg.copy(alpha = 0.62f),
                VoidBg.copy(alpha = 0.18f),
                VoidBg.copy(alpha = 0.48f),
                VoidBg.copy(alpha = 0.94f)
            ),
            emberCount = 34,
            amberAccentAlpha = 0.18f,
            cyanAccentAlpha = 0.10f,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 28.dp)
                .widthIn(max = 540.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // --- TOP EMBLAZONED TITLE ---
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Surface(
                    color = VoidBg.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier.border(1.5.dp, AmberGold.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            tint = AmberGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "ОПЕРАЦИЯ • ВЫЖИВАНИЕ",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberGold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Layered pixel drop shadow emblem
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "PIXELSTRIKE",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 27.sp),
                        color = VoidBg.copy(alpha = 0.92f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.offset(x = 3.dp, y = 4.dp)
                    )
                    Text(
                        text = "PIXELSTRIKE",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 27.sp),
                        color = AmberGold.copy(alpha = pulse),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.offset(x = 0.dp, y = 1.dp)
                    )
                    Text(
                        text = "PIXELSTRIKE",
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 27.sp),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "ZOMBIE SURVIVAL RPG SHOOTER",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan.copy(alpha = 0.92f),
                    letterSpacing = 1.2.sp
                )
            }

            // --- CENTER ANIMATED TACTICAL RETICLE ---
            Box(
                modifier = Modifier.size(92.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val r = size.minDimension * 0.42f
                    val center = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(AmberGold.copy(alpha = 0.22f * pulse), Color.Transparent),
                            center = center,
                            radius = size.minDimension * 0.5f
                        ),
                        radius = size.minDimension * 0.5f,
                        center = center
                    )
                    rotate(degrees = ringSpin, pivot = center) {
                        drawArc(
                            color = AmberGold.copy(alpha = 0.85f),
                            startAngle = 0f,
                            sweepAngle = 70f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 3.5f)
                        )
                        drawArc(
                            color = ElectricCyan.copy(alpha = 0.75f),
                            startAngle = 180f,
                            sweepAngle = 70f,
                            useCenter = false,
                            topLeft = Offset(center.x - r, center.y - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 3.5f)
                        )
                    }
                    rotate(degrees = -ringSpin * 0.6f, pivot = center) {
                        val ir = r * 0.72f
                        drawCircle(
                            color = AmberGold.copy(alpha = 0.35f),
                            radius = ir,
                            center = center,
                            style = Stroke(width = 1.5f)
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.GpsFixed,
                    contentDescription = "Загрузка",
                    tint = AmberGold.copy(alpha = pulse),
                    modifier = Modifier.size(30.dp)
                )
            }

            // --- BOTTOM GLASS PROGRESS DECK ---
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(SlateSurface.copy(alpha = 0.88f))
                    .border(1.5.dp, SlateBorder.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
            ) {
                TacticalCornerBrackets(
                    color = AmberGold.copy(alpha = 0.85f),
                    cornerLengthPx = 22f,
                    strokeWidthPx = 3f,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        AnimatedContent(
                            targetState = LOADING_STAGES[stageIndex],
                            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                            label = "loading_stage"
                        ) { stage ->
                            Text(
                                text = stage,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "${(barProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberGold
                        )
                    }

                    // Segmented retro RPG loading bar with glowing sweep
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(VoidBg.copy(alpha = 0.92f))
                            .border(1.dp, SlateBorder.copy(alpha = 0.7f), RoundedCornerShape(3.dp))
                    ) {
                        val segments = 16
                        val gap = 4f
                        val pad = 3f
                        val usableW = size.width - pad * 2f
                        val segW = (usableW - gap * (segments - 1)) / segments
                        val lit = (barProgress * segments).toInt().coerceIn(1, segments)
                        for (i in 0 until segments) {
                            val sx = pad + i * (segW + gap)
                            val isLit = i < lit
                            val dist = kotlin.math.abs((i.toFloat() / segments) - shimmer)
                            val glow = (1f - (dist / 0.18f)).coerceIn(0f, 1f)
                            val segColor = when {
                                !isLit -> SlateSurface.copy(alpha = 0.75f)
                                glow > 0.2f -> Color(0xFFFEF08A)
                                i >= segments - 3 -> EmeraldHp
                                else -> AmberGold
                            }
                            drawRect(
                                color = segColor,
                                topLeft = Offset(sx, pad),
                                size = Size(segW, size.height - pad * 2f)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Surface(
                            color = ElectricCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.border(1.dp, ElectricCyan.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                        ) {
                            Text(
                                text = "СОВЕТ",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                color = ElectricCyan,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(0.dp))
                        AnimatedContent(
                            targetState = LOADING_TIPS[tipIndex],
                            transitionSpec = { fadeIn(tween(340)) togetherWith fadeOut(tween(240)) },
                            label = "loading_tip",
                            modifier = Modifier.weight(1f)
                        ) { tip ->
                            Text(
                                text = tip,
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
