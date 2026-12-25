package com.still.meditation.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.meditation.model.MeditationCatalog
import com.still.meditation.model.MeditationUiState
import com.still.meditation.ui.components.BreathingOrb
import com.still.meditation.ui.components.formatMmSs
import com.still.meditation.ui.theme.StillTheme

@Composable
fun SessionScreen(
    uiState: MeditationUiState,
    onTogglePause: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenSoundSheet: () -> Unit,
    onRequestEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StillTheme.colors
    val phaseName = MeditationCatalog.phases.getOrNull(uiState.phaseIndex)?.title ?: "Settle in"

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal Header
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onRequestEnd) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Back",
                        tint = colors.inkSecondary
                    )
                }
                Text(
                    text = "STILL",
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    letterSpacing = 6.sp,
                    color = colors.ink
                )
                IconButton(onClick = onToggleMute) {
                    Icon(
                        imageVector = if (uiState.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = if (uiState.isMuted) "Unmute" else "Mute",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "A little space",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 29.sp),
                color = colors.ink
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.badgeBg)
                    .padding(horizontal = 14.dp, vertical = 5.dp)
            ) {
                Text(
                    text = "${(uiState.totalSeconds / 60).coerceAtLeast(1)} min  ·  ${uiState.activeVoiceShortLabel}  ·  ${uiState.activeSoundLabel}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                    color = colors.inkSecondary
                )
            }
        }

        // Center Breathing Orb + Progress + Timer + Poetic Cue
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BreathingOrb(
                size = 256.dp,
                isSessionMode = true,
                isPaused = uiState.isPaused,
                progressFraction = uiState.progressFraction,
                breathCue = uiState.breathCue,
                showBreathCue = true
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Phase Progress Dots
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(3) { index ->
                    val active = index == uiState.phaseIndex
                    val width by animateDpAsState(
                        targetValue = if (active) 22.dp else 6.dp,
                        animationSpec = tween(300),
                        label = "dotWidth"
                    )
                    Box(
                        modifier = Modifier
                            .width(width)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(if (index <= uiState.phaseIndex) colors.primary else colors.ringTrack)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = phaseName,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.6.sp
                ),
                color = colors.inkSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = formatMmSs(uiState.remainingSeconds),
                style = MaterialTheme.typography.displayLarge,
                color = colors.ink
            )

            Spacer(modifier = Modifier.height(14.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                AnimatedContent(
                    targetState = uiState.guidanceLine,
                    transitionSpec = {
                        (fadeIn(tween(520)) + slideInVertically(tween(520)) { it / 4 })
                            .togetherWith(fadeOut(tween(260)))
                    },
                    label = "guidanceSwap"
                ) { line ->
                    Text(
                        text = line,
                        fontFamily = FontFamily.Serif,
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                        color = colors.inkSecondary,
                        textAlign = TextAlign.Center
                    )
                }
            }

            AnimatedVisibility(visible = uiState.isDuckingNow) {
                Row(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .clip(CircleShape)
                        .background(colors.primarySoft)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Background softened during speech",
                        fontSize = 11.sp,
                        color = colors.primary
                    )
                }
            }
        }

        // Balanced Bottom Control Dock
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .clip(CircleShape)
                        .border(1.dp, colors.border, CircleShape)
                        .clickable(onClick = onOpenSoundSheet),
                    shape = CircleShape,
                    color = colors.surfaceSoft
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(
                            text = "Sound",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                    }
                }

                Button(
                    onClick = onTogglePause,
                    modifier = Modifier
                        .weight(1.5f)
                        .height(54.dp)
                        .shadow(
                            elevation = if (colors.isDark) 6.dp else 12.dp,
                            shape = CircleShape,
                            ambientColor = colors.primary.copy(alpha = 0.25f),
                            spotColor = colors.primary.copy(alpha = 0.25f)
                        ),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.primary,
                        contentColor = colors.primaryInk
                    )
                ) {
                    Icon(
                        imageVector = if (uiState.isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.isPaused) "Resume" else "Pause",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.badgeBg)
                    .clickable(onClick = onRequestEnd)
                    .padding(horizontal = 20.dp, vertical = 9.dp)
            ) {
                Text(
                    text = "End session",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = colors.inkSecondary
                )
            }
        }
    }
}
