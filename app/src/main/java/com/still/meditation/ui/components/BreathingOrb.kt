package com.still.meditation.ui.components

import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.meditation.model.BreathCue
import com.still.meditation.ui.theme.StillTheme

/**
 * Multi-layer botanical breathing orb with optional live circular countdown ring,
 * floating dew particles, soft inner specular glow, and closed-eye horizon emblem.
 */
@Composable
fun BreathingOrb(
    modifier: Modifier = Modifier,
    size: Dp = 200.dp,
    isSessionMode: Boolean = false,
    isPaused: Boolean = false,
    progressFraction: Float = 0f,
    breathCue: BreathCue = BreathCue.INHALE,
    showBreathCue: Boolean = false
) {
    val colors = StillTheme.colors

    val idleTransition = rememberInfiniteTransition(label = "orbIdle")
    val idleScale by idleTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.045f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idleScale"
    )
    val dewDrift by idleTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dewDrift"
    )

    val targetBreathScale = when {
        !isSessionMode -> idleScale
        isPaused -> 1f
        breathCue == BreathCue.INHALE -> 1.13f
        breathCue == BreathCue.HOLD -> 1.13f
        else -> 0.88f
    }

    val sessionScale by animateFloatAsState(
        targetValue = targetBreathScale,
        animationSpec = tween(
            durationMillis = if (isPaused) 450 else when (breathCue) {
                BreathCue.INHALE -> 3700
                BreathCue.HOLD -> 600
                BreathCue.EXHALE -> 4600
            },
            easing = EaseInOutSine
        ),
        label = "sessionScale"
    )

    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 800),
        label = "arcProgress"
    )

    val scale = if (isSessionMode) sessionScale else idleScale

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val cx = w / 2f
            val cy = h / 2f
            val center = Offset(cx, cy)
            val baseRadius = minOf(w, h) / 2f

            // Session circular progress track & sweep arc
            if (isSessionMode) {
                val ringRadius = baseRadius * 0.92f
                val strokePx = 2.8.dp.toPx()
                val arcSize = Size(ringRadius * 2f, ringRadius * 2f)
                val topLeft = Offset(cx - ringRadius, cy - ringRadius)

                drawCircle(
                    color = colors.ringTrack,
                    radius = ringRadius,
                    center = center,
                    style = Stroke(width = 1.9.dp.toPx())
                )

                val sweep = (360f * animatedProgress).coerceAtLeast(3f)
                drawArc(
                    color = colors.ringFill,
                    startAngle = -90f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )

                // Subtle top anchor tick (echoes original STILL identity)
                drawLine(
                    color = colors.primary,
                    start = Offset(cx - 5.dp.toPx(), cy - ringRadius - 10.dp.toPx()),
                    end = Offset(cx + 5.dp.toPx(), cy - ringRadius - 10.dp.toPx()),
                    strokeWidth = 2.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                // Floating botanical dew particles on home hero
                drawCircle(
                    color = colors.accent.copy(alpha = 0.38f),
                    radius = 2.8.dp.toPx(),
                    center = Offset(cx - baseRadius * 0.68f, cy - baseRadius * 0.62f + dewDrift)
                )
                drawCircle(
                    color = colors.accent.copy(alpha = 0.45f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(cx + baseRadius * 0.64f, cy + baseRadius * 0.56f - dewDrift * 0.8f)
                )
                drawCircle(
                    color = colors.accent.copy(alpha = 0.28f),
                    radius = 1.9.dp.toPx(),
                    center = Offset(cx + baseRadius * 0.72f, cy - baseRadius * 0.38f + dewDrift * 0.6f)
                )
            }

            // Concentric translucent sage halos
            val contentFactor = if (isSessionMode) 0.79f else 0.98f
            val r1 = baseRadius * contentFactor * (0.94f + (scale - 1f) * 0.55f)
            val r2 = baseRadius * contentFactor * 0.83f * (0.96f + (scale - 1f) * 0.65f)
            val r3 = baseRadius * contentFactor * 0.68f * (0.98f + (scale - 1f) * 0.8f)
            val rCore = baseRadius * contentFactor * 0.50f * (0.99f + (scale - 1f) * 0.85f)

            drawCircle(color = colors.orbLayer1, radius = r1, center = center)
            if (!isSessionMode) {
                drawCircle(
                    color = colors.border,
                    radius = r1,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            drawCircle(color = colors.orbLayer2, radius = r2, center = center)
            drawCircle(color = colors.orbLayer3, radius = r3, center = center)

            // Specular core sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (colors.isDark) 0.14f else 0.24f),
                        colors.orbCore
                    ),
                    center = Offset(cx - rCore * 0.25f, cy - rCore * 0.28f),
                    radius = rCore * 1.3f
                ),
                radius = rCore,
                center = center
            )

            // Refined resting eye / horizon emblem inside orb
            val arcW = rCore * 0.82f
            val arcY = if (showBreathCue) cy - rCore * 0.08f else cy + rCore * 0.14f
            val arcPeak = if (showBreathCue) cy - rCore * 0.34f else cy - rCore * 0.20f

            val path = Path().apply {
                moveTo(cx - arcW, arcY)
                cubicTo(
                    cx - arcW * 0.45f, arcPeak,
                    cx + arcW * 0.45f, arcPeak,
                    cx + arcW, arcY
                )
            }
            drawPath(
                path = path,
                color = colors.orbStroke.copy(alpha = 0.90f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )

            if (!showBreathCue) {
                drawCircle(
                    color = colors.orbStroke.copy(alpha = 0.46f),
                    radius = 1.8.dp.toPx(),
                    center = Offset(cx, arcY + 4.dp.toPx())
                )
            }
        }

        if (showBreathCue) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(modifier = Modifier.height(22.dp))
                Text(
                    text = if (isPaused) "PAUSED" else breathCue.label.uppercase(),
                    color = colors.orbStroke.copy(alpha = 0.82f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 1.6.sp
                )
            }
        }
    }
}
