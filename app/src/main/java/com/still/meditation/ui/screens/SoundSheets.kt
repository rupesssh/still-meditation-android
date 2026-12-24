package com.still.meditation.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.still.meditation.model.GuideVoice
import com.still.meditation.model.MeditationUiState
import com.still.meditation.model.SoundGroup
import com.still.meditation.model.SoundTrack
import com.still.meditation.ui.components.SoundEqualizerBars
import com.still.meditation.ui.components.StillRadioCircle
import com.still.meditation.ui.components.StillSwitch
import com.still.meditation.ui.components.StillVolumeSlider
import com.still.meditation.ui.components.iconForSound
import com.still.meditation.ui.theme.StillTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundMixerSheet(
    uiState: MeditationUiState,
    onSelectVoice: (GuideVoice) -> Unit,
    onOpenSoundLibrary: () -> Unit,
    onPickFromPhone: () -> Unit,
    onClearCustomAudio: () -> Unit,
    onVoiceVolumeChange: (Int) -> Unit,
    onBackgroundVolumeChange: (Int) -> Unit,
    onSoftenToggle: (Boolean) -> Unit,
    onPreviewVoice: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StillTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.surface,
        scrimColor = colors.scrim,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 14.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.borderStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 22.dp)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Sound & music",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Shape the voice and atmosphere",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.inkMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.primary)
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 18.dp, vertical = 9.dp)
                ) {
                    Text(
                        text = "DONE",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.3.sp,
                        color = colors.primaryInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Guide Voice Selector
            Text(
                text = "GUIDE VOICE",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GuideVoice.entries.forEach { voice ->
                    val selected = uiState.voice == voice
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(if (selected) colors.primarySoft else colors.surfaceSoft)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.primary else colors.border,
                                shape = RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectVoice(voice) }
                            .padding(horizontal = 14.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StillRadioCircle(selected = selected)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = voice.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.ink
                            )
                            Text(
                                text = voice.descriptor,
                                fontSize = 11.sp,
                                color = colors.inkMuted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Background Picker Row
            Text(
                text = "BACKGROUND",
                style = MaterialTheme.typography.labelSmall,
                color = colors.inkMuted
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceSoft)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenSoundLibrary)
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primarySoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (uiState.useCustomAudio) {
                                Icons.Rounded.MusicNote
                            } else {
                                iconForSound(uiState.selectedSound)
                            },
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = uiState.activeSoundLabel,
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = uiState.activeSoundDescription,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.inkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (uiState.isAudioPlaying && uiState.backgroundVolume > 0 && !uiState.isMuted) {
                        SoundEqualizerBars()
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Choose a sound",
                        tint = colors.inkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Add From Phone (dashed border button)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val strokeColor = colors.borderStrong
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .drawBehind {
                            drawRoundRect(
                                color = strokeColor,
                                cornerRadius = CornerRadius(14.dp.toPx()),
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                                )
                            )
                        }
                        .clickable(onClick = onPickFromPhone)
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UploadFile,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.customAudioName ?: "Add from phone",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (uiState.customAudioName != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.dangerBg)
                            .clickable(onClick = onClearCustomAudio)
                            .padding(horizontal = 12.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = "Remove",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.danger
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = colors.border)
            Spacer(modifier = Modifier.height(16.dp))

            // Volume Sliders
            StillVolumeSlider(
                label = "Voice",
                icon = Icons.Rounded.Mic,
                value = uiState.voiceVolume,
                onValueChange = onVoiceVolumeChange
            )
            Spacer(modifier = Modifier.height(12.dp))
            StillVolumeSlider(
                label = "Background",
                icon = Icons.Rounded.MusicNote,
                value = uiState.backgroundVolume,
                onValueChange = onBackgroundVolumeChange,
                zeroLabel = "Silent"
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Auto-ducking Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(colors.surfaceSoft)
                    .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                    .clickable { onSoftenToggle(!uiState.softenDuringSpeech) }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Soften background during speech",
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.ink
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Gently lowers music while the guide speaks",
                        fontSize = 11.5.sp,
                        color = colors.inkMuted
                    )
                }
                StillSwitch(
                    checked = uiState.softenDuringSpeech,
                    onCheckedChange = onSoftenToggle
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Footer helper + Voice Preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Tap a voice or sound to listen.\nBackground at 0% is silent.",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = colors.inkMuted,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.primarySoft)
                        .clickable(onClick = onPreviewVoice)
                        .padding(horizontal = 13.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "Preview voice",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundLibrarySheet(
    uiState: MeditationUiState,
    onSelectSound: (SoundTrack) -> Unit,
    onBack: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = StillTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onCancel,
        sheetState = sheetState,
        containerColor = colors.surface,
        scrimColor = colors.scrim,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 10.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.borderStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 18.dp)
                .navigationBarsPadding()
        ) {
            // Sheet Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(colors.surfaceSoft)
                        .clickable(onClick = onBack)
                        .padding(start = 6.dp, end = 12.dp, top = 7.dp, bottom = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = "Back",
                        tint = colors.inkSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.inkSecondary
                    )
                }

                Text(
                    text = "Choose a sound",
                    style = MaterialTheme.typography.headlineSmall,
                    color = colors.ink
                )

                TextButton(onClick = onCancel) {
                    Text(
                        text = "Cancel",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = colors.inkMuted
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                SoundGroup.entries.forEach { group ->
                    val tracks = SoundTrack.entries.filter { it.group == group }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = group.title.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                        tracks.forEach { track ->
                            val isSelected = !uiState.useCustomAudio && uiState.selectedSound == track
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (isSelected) colors.primarySoft else colors.surface)
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) colors.borderStrong else colors.surface,
                                        shape = RoundedCornerShape(16.dp)
                                    )
                                    .clickable { onSelectSound(track) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (isSelected) colors.primary else colors.surfaceSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = iconForSound(track),
                                            contentDescription = null,
                                            tint = if (isSelected) colors.primaryInk else colors.primary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = track.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.ink
                                        )
                                        Text(
                                            text = track.description,
                                            fontSize = 11.5.sp,
                                            color = colors.inkMuted
                                        )
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isSelected && uiState.isAudioPlaying && !uiState.isMuted) {
                                        SoundEqualizerBars()
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    StillRadioCircle(selected = isSelected)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfirmEndSessionSheet(
    onKeepGoing: () -> Unit,
    onConfirmEnd: () -> Unit
) {
    val colors = StillTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onKeepGoing,
        sheetState = sheetState,
        containerColor = colors.surface,
        scrimColor = colors.scrim,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 14.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.borderStrong)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 26.dp)
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "End this session?",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "You can gently pause instead, or return home whenever you're ready.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.inkSecondary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(22.dp))
            Button(
                onClick = onConfirmEnd,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.primary,
                    contentColor = colors.primaryInk
                )
            ) {
                Text("End session", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSoft)
                    .clickable(onClick = onKeepGoing),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Keep meditating",
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.ink
                )
            }
        }
    }
}
