package com.still.meditation.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.meditation.model.MeditationUiState
import com.still.meditation.ui.components.BreathingOrb
import com.still.meditation.ui.components.formatMmSs
import com.still.meditation.ui.theme.StillTheme

/**
 * Calm, minimalist active meditation screen:
 * only the orb, timer, one quiet guidance line, and the bottom controls.
 */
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Minimal Header: back, wordmark, mute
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
                color = colors.ink.copy(alpha = 0.85f)
            )
            IconButton(onClick = onToggleMute) {
                Icon(
                    imageVector = if (uiState.isMuted) {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    },
                    contentDescription = if (uiState.isMuted) "Unmute" else "Mute",
                    tint = colors.inkSecondary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Pure Center Anchor: Orb + Timer + One Calm Line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            BreathingOrb(
                size = 266.dp,
                isSessionMode = true,
                isPaused = uiState.isPaused,
                progressFraction = uiState.progressFraction,
                breathCue = uiState.breathCue,
                showBreathCue = true
            )

            Spacer(modifier = Modifier.height(28.dp))

            Text(
                text = formatMmSs(uiState.remainingSeconds),
                style = MaterialTheme.typography.displayLarge,
                color = colors.ink
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp)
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
                        fontSize = 15.sp,
                        color = colors.inkSecondary.copy(alpha = 0.88f),
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }
        }

        // Quiet Bottom Control Dock
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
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

            Text(
                text = "End session",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onRequestEnd)
                    .padding(horizontal = 20.dp, vertical = 10.dp)
            )
        }
    }
}
