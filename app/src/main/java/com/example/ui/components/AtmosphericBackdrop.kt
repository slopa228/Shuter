package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.ui.theme.AmberGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.VoidBg
import kotlin.math.sin
import kotlin.random.Random

private data class EmberParticle(
    val xFrac: Float,
    val phase: Float,
    val speed: Float,
    val radius: Float,
    val swayAmp: Float,
    val isCyan: Boolean
)

/**
 * Full-bleed animated pixel-art backdrop with gentle Ken Burns drift,
 * atmospheric scrim, subtle scanlines, and rising ember motes.
 */
@Composable
fun AtmosphericBackdrop(
    @DrawableRes imageRes: Int,
    contentDescription: String,
    scrimColors: List<Color>,
    modifier: Modifier = Modifier,
    emberCount: Int = 26,
    showScanlines: Boolean = true,
    cyanAccentAlpha: Float = 0.08f,
    amberAccentAlpha: Float = 0.14f,
    enableDrift: Boolean = true
) {
    val infinite = rememberInfiniteTransition(label = "backdrop_anim")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )
    val emberClock by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9_500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ember_clock"
    )

    val embers = remember(emberCount) {
        val rng = Random(42_019)
        List(emberCount) { idx ->
            EmberParticle(
                xFrac = rng.nextFloat(),
                phase = rng.nextFloat(),
                speed = 0.65f + rng.nextFloat() * 0.9f,
                radius = 1.6f + rng.nextFloat() * 2.8f,
                swayAmp = 0.012f + rng.nextFloat() * 0.025f,
                isCyan = idx % 4 == 0
            )
        }
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(id = imageRes)
    } else {
        null
    }

    Box(modifier = modifier) {
        AsyncImage(
            model = imageRes,
            contentDescription = contentDescription,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    if (enableDrift) {
                        val s = 1.05f + drift * 0.06f
                        scaleX = s
                        scaleY = s
                        translationX = (drift - 0.5f) * 26f
                        translationY = (0.5f - drift) * 14f
                    }
                }
        )

        Canvas(modifier = Modifier.fillMaxSize()) {
            // Vertical gradient scrim for crisp UI legibility
            drawRect(brush = Brush.verticalGradient(colors = scrimColors))

            // Subtle corner radial atmosphere (warm amber left/bottom, cool cyan top/right)
            if (amberAccentAlpha > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AmberGold.copy(alpha = amberAccentAlpha), Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.78f),
                        radius = size.maxDimension * 0.55f
                    ),
                    radius = size.maxDimension * 0.55f,
                    center = Offset(size.width * 0.18f, size.height * 0.78f)
                )
            }
            if (cyanAccentAlpha > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ElectricCyan.copy(alpha = cyanAccentAlpha), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.22f),
                        radius = size.maxDimension * 0.48f
                    ),
                    radius = size.maxDimension * 0.48f,
                    center = Offset(size.width * 0.85f, size.height * 0.22f)
                )
            }

            // Soft vignette edge darkening
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, VoidBg.copy(alpha = 0.58f)),
                    center = Offset(size.width / 2f, size.height * 0.46f),
                    radius = size.maxDimension * 0.72f
                )
            )

            // Fine CRT/tactical scanlines
            if (showScanlines) {
                var y = 0f
                val step = 6f
                while (y < size.height) {
                    drawRect(
                        color = VoidBg.copy(alpha = 0.08f),
                        topLeft = Offset(0f, y),
                        size = Size(size.width, 1.5f)
                    )
                    y += step
                }
            }

            // Rising glowing ember motes
            val twoPi = (Math.PI * 2.0).toFloat()
            embers.forEach { p ->
                val progress = (emberClock * p.speed + p.phase) % 1f
                val y = size.height * (1.06f - progress * 1.14f)
                val sway = sin((progress * twoPi * 1.5f + p.phase * twoPi).toDouble()).toFloat() * p.swayAmp
                val x = size.width * (p.xFrac + sway)
                val fadeIn = (progress / 0.15f).coerceIn(0f, 1f)
                val fadeOut = ((1f - progress) / 0.25f).coerceIn(0f, 1f)
                val alpha = (fadeIn * fadeOut) * 0.85f
                val baseColor = if (p.isCyan) ElectricCyan else AmberGold

                // Soft outer halo
                drawCircle(
                    color = baseColor.copy(alpha = alpha * 0.28f),
                    radius = p.radius * 3.1f,
                    center = Offset(x, y)
                )
                // Crisp square pixel ember core
                val core = p.radius * 1.6f
                drawRect(
                    color = baseColor.copy(alpha = alpha),
                    topLeft = Offset(x - core / 2f, y - core / 2f),
                    size = Size(core, core)
                )
            }
        }
    }
}

/**
 * Draws crisp tactical corner brackets framing a panel or card.
 */
@Composable
fun TacticalCornerBrackets(
    color: Color,
    cornerLengthPx: Float = 18f,
    strokeWidthPx: Float = 2.6f,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val len = cornerLengthPx.coerceAtMost(minOf(w, h) * 0.28f)
        val inset = strokeWidthPx / 2f
        val path = Path().apply {
            // Top-left
            moveTo(inset, len)
            lineTo(inset, inset)
            lineTo(len, inset)
            // Top-right
            moveTo(w - len, inset)
            lineTo(w - inset, inset)
            lineTo(w - inset, len)
            // Bottom-left
            moveTo(inset, h - len)
            lineTo(inset, h - inset)
            lineTo(len, h - inset)
            // Bottom-right
            moveTo(w - len, h - inset)
            lineTo(w - inset, h - inset)
            lineTo(w - inset, h - len)
        }
        drawPath(path = path, color = color, style = Stroke(width = strokeWidthPx))
    }
}
