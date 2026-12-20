package com.example.ui.components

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.WaterBright
import com.example.ui.theme.WaterDeep
import com.example.ui.theme.WaterFoam
import com.example.ui.theme.WaterMid
import kotlin.math.PI
import kotlin.math.sin

/**
 * Animated dual-wave liquid level vessel showing daily hydration progress.
 */
@Composable
fun WaterVessel(
    currentMl: Int,
    goalMl: Int,
    modifier: Modifier = Modifier,
    width: Dp = 190.dp,
    height: Dp = 228.dp
) {
    val rawRatio = if (goalMl <= 0) 0f else (currentMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f)
    val animatedLevel by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "waterLevel"
    )
    val infinite = rememberInfiniteTransition(label = "waterWave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val percent = if (goalMl <= 0) 0 else ((currentMl.toFloat() / goalMl.toFloat()) * 100f).toInt()
    val outlineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
    val glassBg = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.32f)
    val tickColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f)

    Box(
        modifier = modifier
            .size(width = width, height = height)
            .semantics {
                contentDescription = "Water intake $currentMl of $goalMl milliliters, $percent percent"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val stroke = 3.dp.toPx()
            val radius = CornerRadius(w * 0.24f, w * 0.24f)

            // Vessel outer background
            drawRoundRect(
                color = glassBg,
                topLeft = Offset(stroke, stroke),
                size = Size(w - stroke * 2, h - stroke * 2),
                cornerRadius = radius
            )

            // Clip inner liquid waves
            val clip = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = stroke + 2f,
                        top = stroke + 2f,
                        right = w - stroke - 2f,
                        bottom = h - stroke - 2f,
                        cornerRadius = radius
                    )
                )
            }

            clipPath(clip) {
                val liquidTop = h - (h * (0.04f + animatedLevel * 0.90f))
                val waveAmp = if (animatedLevel in 0.01f..0.98f) 9.dp.toPx() else 3.dp.toPx()

                // Back wave (brighter aqua)
                val backPath = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w + 12f) {
                        val y = liquidTop + sin((x / w) * 2f * PI + phase + 1.4f).toFloat() * (waveAmp * 0.85f)
                        lineTo(x, y)
                        x += 8f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = backPath,
                    color = WaterBright.copy(alpha = 0.55f)
                )

                // Front wave (deep cerulean gradient)
                val frontPath = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w + 12f) {
                        val y = liquidTop + sin((x / w) * 2.2f * PI - phase).toFloat() * waveAmp
                        lineTo(x, y)
                        x += 8f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = frontPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(WaterMid, WaterDeep),
                        startY = liquidTop,
                        endY = h
                    )
                )

                // Soft foam bubbles rising inside water
                if (animatedLevel > 0.12f) {
                    val bubbleOffset = (phase / (2f * PI).toFloat())
                    val bubbles = listOf(
                        Triple(0.24f, 0.25f, 4.5.dp.toPx()),
                        Triple(0.68f, 0.55f, 3.5.dp.toPx()),
                        Triple(0.45f, 0.80f, 3.dp.toPx())
                    )
                    bubbles.forEach { (bx, baseY, r) ->
                        val cy = h - ((h - liquidTop) * ((baseY + bubbleOffset * 0.45f) % 0.88f))
                        drawCircle(
                            color = WaterFoam.copy(alpha = 0.45f),
                            radius = r,
                            center = Offset(w * bx, cy)
                        )
                    }
                }
            }

            // Glass measurement ticks (25%, 50%, 75%)
            listOf(0.25f, 0.5f, 0.75f).forEach { mark ->
                val y = h - (h * (0.04f + mark * 0.90f))
                drawLine(
                    color = tickColor,
                    start = Offset(w * 0.10f, y),
                    end = Offset(w * 0.20f, y),
                    strokeWidth = 2.dp.toPx()
                )
            }

            // Vessel rim stroke
            drawRoundRect(
                color = outlineColor,
                topLeft = Offset(stroke, stroke),
                size = Size(w - stroke * 2, h - stroke * 2),
                cornerRadius = radius,
                style = Stroke(width = stroke)
            )
        }

        val textColor = if (animatedLevel > 0.46f) Color.White else MaterialTheme.colorScheme.onSurface
        val subTextColor = if (animatedLevel > 0.46f) {
            Color.White.copy(alpha = 0.88f)
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                color = textColor
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "$currentMl ml",
                style = MaterialTheme.typography.labelLarge,
                color = subTextColor
            )
        }
    }
}

/**
 * Compact circular liquid gauge for the Today screen hydration card.
 */
@Composable
fun WaterMiniGauge(
    currentMl: Int,
    goalMl: Int,
    modifier: Modifier = Modifier,
    diameter: Dp = 68.dp
) {
    val rawRatio = if (goalMl <= 0) 0f else (currentMl.toFloat() / goalMl.toFloat()).coerceIn(0f, 1f)
    val animatedLevel by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "miniWaterLevel"
    )
    val infinite = rememberInfiniteTransition(label = "miniWave")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "miniWavePhase"
    )
    val percent = if (goalMl <= 0) 0 else ((currentMl.toFloat() / goalMl.toFloat()) * 100f).toInt()
    val containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    val ringColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)

    Box(
        modifier = modifier
            .size(diameter)
            .semantics {
                contentDescription = "Hydration gauge $percent percent"
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(color = containerColor)

            val clip = Path().apply {
                addOval(androidx.compose.ui.geometry.Rect(0f, 0f, w, h))
            }
            clipPath(clip) {
                val top = h - h * (animatedLevel * 0.94f + 0.03f)
                val amp = if (animatedLevel in 0.03f..0.97f) 3.5.dp.toPx() else 1.dp.toPx()
                val path = Path().apply {
                    moveTo(0f, h)
                    var x = 0f
                    while (x <= w + 6f) {
                        val y = top + sin((x / w) * 2.2f * PI + phase).toFloat() * amp
                        lineTo(x, y)
                        x += 4f
                    }
                    lineTo(w, h)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.verticalGradient(
                        colors = listOf(WaterBright, WaterDeep),
                        startY = top,
                        endY = h
                    )
                )
            }
            drawCircle(color = ringColor, style = Stroke(width = 2.dp.toPx()))
        }
        Text(
            text = "$percent%",
            style = MaterialTheme.typography.labelLarge,
            color = if (animatedLevel > 0.48f) Color.White else MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}
