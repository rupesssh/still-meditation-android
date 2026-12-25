package com.still.meditation.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LightMode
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.meditation.model.AppThemeMode
import com.still.meditation.model.MeditationCatalog
import com.still.meditation.model.MeditationUiState
import com.still.meditation.ui.components.BreathingOrb
import com.still.meditation.ui.components.DurationSegmentedPicker
import com.still.meditation.ui.theme.StillTheme

@Composable
fun HomeScreen(
    uiState: MeditationUiState,
    onSelectDuration: (Int) -> Unit,
    onBeginMeditation: () -> Unit,
    onOpenSoundSheet: () -> Unit,
    onToggleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StillTheme.colors

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 28.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Brand Wordmark Header + Day / Evening Theme Switcher
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "STILL",
                    fontFamily = FontFamily.Serif,
                    fontSize = 19.sp,
                    letterSpacing = 6.sp,
                    color = colors.ink,
                    modifier = Modifier.align(Alignment.Center)
                )
                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.badgeBg)
                ) {
                    Icon(
                        imageVector = if (uiState.themeMode == AppThemeMode.EVENING_MOSS) {
                            Icons.Rounded.LightMode
                        } else {
                            Icons.Rounded.DarkMode
                        },
                        contentDescription = "Switch theme",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
            Text(
                text = "A little space for yourself",
                style = MaterialTheme.typography.bodySmall,
                color = colors.inkMuted
            )
        }

        // Centerpiece Orb + Headline
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BreathingOrb(
                size = 204.dp,
                isSessionMode = false
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Come back to calm.",
                style = MaterialTheme.typography.displayMedium,
                color = colors.ink,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "A gentle voice. Soft music.\nA few moments, just for you.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )
        }

        // Bottom Controls Stack
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Duration Picker
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "HOW MUCH TIME DO YOU HAVE?",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
                Spacer(modifier = Modifier.height(10.dp))
                DurationSegmentedPicker(
                    durations = MeditationCatalog.durations,
                    selectedDuration = uiState.durationMinutes,
                    onSelect = onSelectDuration
                )
            }

            // Session Arc Preview Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surfaceTranslucent)
                    .border(1.dp, colors.border, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "A little space",
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 19.sp),
                    color = colors.ink
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "Settle in  ·  Notice your breath  ·  Gently return",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = MeditationCatalog.arcSummaryFor(uiState.durationMinutes),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = colors.inkMuted
                )
            }

            // Primary Begin Meditation CTA
            Button(
                onClick = onBeginMeditation,
                modifier = Modifier
                    .fillMaxWidth()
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
                Text(
                    text = "Begin meditation",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Rounded.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }

            // Secondary Sound & Music Pill Row
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clip(CircleShape)
                    .border(1.dp, colors.border, CircleShape)
                    .clickable(onClick = onOpenSoundSheet),
                shape = CircleShape,
                color = colors.surfaceSoft
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.primarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = colors.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Sound & music",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${uiState.activeSoundLabel} · ${uiState.activeVoiceShortLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Trust Footer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
            ) {
                Text(
                    text = "Always offline  ·  No account  ·  No ads",
                    fontSize = 11.sp,
                    color = colors.inkMuted
                )
                Text(
                    text = if (uiState.voice.isFullTrack) {
                        "Full-length real human guide · Timer matches audio"
                    } else {
                        "Real field recordings  ·  English & Hindi guides"
                    },
                    fontSize = 11.sp,
                    color = colors.inkMuted.copy(alpha = 0.85f)
                )
            }
        }
    }
}
