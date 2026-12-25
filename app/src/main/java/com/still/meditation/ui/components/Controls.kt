package com.still.meditation.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.EaseInOutSine
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Forest
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Piano
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.Water
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.meditation.model.SoundTrack
import com.still.meditation.ui.theme.StillTheme

/**
 * Calm atmospheric background with subtle radial botanical glow.
 */
@Composable
fun StillBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val colors = StillTheme.colors
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(colors.bgTop, colors.bgMid, colors.bgBottom)
                )
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.glowPrimary, Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.22f),
                    radius = size.width * 0.92f
                ),
                radius = size.width * 0.92f,
                center = Offset(size.width * 0.5f, size.height * 0.22f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.glowWarm, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.86f),
                    radius = size.width * 0.72f
                ),
                radius = size.width * 0.72f,
                center = Offset(size.width * 0.85f, size.height * 0.86f)
            )
        }
        content()
    }
}

/**
 * Sliding segmented duration selector (3 min / 5 min / 10 min) with haptic feedback.
 */
@Composable
fun DurationSegmentedPicker(
    durations: List<Int>,
    selectedDuration: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StillTheme.colors
    val haptics = LocalHapticFeedback.current
    val selectedIndex = durations.indexOf(selectedDuration).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(CircleShape)
            .background(colors.surfaceTrack)
            .border(1.dp, colors.border, CircleShape)
            .padding(4.dp)
    ) {
        val segmentWidth = maxWidth / durations.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "durationThumb"
        )

        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(
                    elevation = if (colors.isDark) 4.dp else 6.dp,
                    shape = CircleShape,
                    ambientColor = colors.primary.copy(alpha = 0.25f),
                    spotColor = colors.primary.copy(alpha = 0.25f)
                )
                .clip(CircleShape)
                .background(colors.primary)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            durations.forEach { minutes ->
                val isSelected = minutes == selectedDuration
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) colors.primaryInk else colors.inkSecondary,
                    animationSpec = tween(220),
                    label = "durationTextColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (minutes != selectedDuration) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(minutes)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$minutes min",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFeatureSettings = "tnum"
                        ),
                        color = textColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Refined volume slider with label, leading icon, and live tabular percentage.
 */
@Composable
fun StillVolumeSlider(
    label: String,
    icon: ImageVector,
    value: Int,
    onValueChange: (Int) -> Unit,
    zeroLabel: String = "0%",
    modifier: Modifier = Modifier
) {
    val colors = StillTheme.colors
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.inkMuted,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink
                )
            }
            Text(
                text = if (value == 0) zeroLabel else "$value%",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = colors.primary
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChange(it.toInt().coerceIn(0, 100)) },
            valueRange = 0f..100f,
            colors = SliderDefaults.colors(
                thumbColor = colors.surface,
                activeTrackColor = colors.primary,
                inactiveTrackColor = colors.surfaceTrack,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * Bespoke rounded toggle switch used for "Soften background during speech".
 */
@Composable
fun StillSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StillTheme.colors
    val haptics = LocalHapticFeedback.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) colors.primary else colors.toggleOff,
        animationSpec = tween(240),
        label = "switchTrack"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "switchThumb"
    )

    Box(
        modifier = modifier
            .width(48.dp)
            .height(28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(22.dp)
                .shadow(2.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked) colors.toggleKnobActive else colors.toggleKnob)
        )
    }
}

/**
 * Gentle animated 3-bar equalizer showing active soundscape playback.
 */
@Composable
fun SoundEqualizerBars(
    modifier: Modifier = Modifier,
    color: Color = StillTheme.colors.primary
) {
    val transition = rememberInfiniteTransition(label = "eq")
    val bar1 by transition.animateFloat(
        initialValue = 0.3f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(460, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "b1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.9f, targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(580, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "b2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f, targetValue = 0.95f,
        animationSpec = infiniteRepeatable(tween(420, easing = EaseInOutSine), RepeatMode.Reverse),
        label = "b3"
    )

    Row(
        modifier = modifier.height(14.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { frac ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .fillMaxHeight(frac)
                    .clip(CircleShape)
                    .background(color)
            )
        }
    }
}

/**
 * Clean custom-styled radio indicator matching the elevated STILL visual system.
 */
@Composable
fun StillRadioCircle(
    selected: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = StillTheme.colors
    Box(
        modifier = modifier
            .size(20.dp)
            .border(
                width = 2.dp,
                color = if (selected) colors.primary else colors.borderStrong,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(colors.primary)
            )
        }
    }
}

fun iconForSound(track: SoundTrack): ImageVector = when (track) {
    SoundTrack.RAIN_LEAVES -> Icons.Rounded.Grain
    SoundTrack.CALM_OCEAN -> Icons.Rounded.Waves
    SoundTrack.OCEAN_MIX -> Icons.Rounded.Air
    SoundTrack.FOREST_BROOK -> Icons.Rounded.Water
    SoundTrack.BLACKBIRD_FOREST -> Icons.Rounded.Forest
    SoundTrack.TIBETAN_BOWL_D4 -> Icons.Rounded.GraphicEq
    SoundTrack.TIBETAN_RESONANCE -> Icons.Rounded.CloudQueue
    SoundTrack.RELAXING_PIANO -> Icons.Rounded.Piano
    SoundTrack.IMPROMPTU_01 -> Icons.Rounded.Piano
    SoundTrack.IMPROMPTU_02 -> Icons.Rounded.Piano
    SoundTrack.IMPROMPTU_03 -> Icons.Rounded.Piano
    SoundTrack.PEACE_OF_MIND -> Icons.Rounded.GraphicEq
    SoundTrack.DEEP_RELAXATION -> Icons.Rounded.MusicNote
}

fun formatMmSs(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%02d:%02d".format(mins, secs)
}
