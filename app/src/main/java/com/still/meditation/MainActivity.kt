package com.still.meditation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.still.meditation.model.ActiveSheet
import com.still.meditation.model.AppThemeMode
import com.still.meditation.model.MeditationScreen
import com.still.meditation.ui.components.StillBackground
import com.still.meditation.ui.screens.CompletionScreen
import com.still.meditation.ui.screens.ConfirmEndSessionSheet
import com.still.meditation.ui.screens.CreditsSheet
import com.still.meditation.ui.screens.HomeScreen
import com.still.meditation.ui.screens.SessionScreen
import com.still.meditation.ui.screens.SoundLibrarySheet
import com.still.meditation.ui.screens.SoundMixerSheet
import com.still.meditation.ui.theme.StillMeditationTheme
import com.still.meditation.ui.theme.StillTheme
import com.still.meditation.viewmodel.MeditationViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MeditationViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(uiState.themeMode) {
                val isDark = uiState.themeMode == AppThemeMode.EVENING_MOSS
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            StillMeditationTheme(themeMode = uiState.themeMode) {
                StillAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun StillAppRoot(viewModel: MeditationViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = StillTheme.colors
    val lifecycleOwner = LocalLifecycleOwner.current

    // Stop any idle preview audio immediately when the app goes into the background
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                viewModel.onAppBackgrounded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // System audio picker for "Add music from phone"
    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importCustomAudio(uri)
    }

    // System audio picker for "Upload your recorded voice"
    val voicePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importCustomVoice(uri)
    }

    StillBackground {
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = uiState.screen,
                animationSpec = tween(durationMillis = 420),
                label = "screenCrossfade"
            ) { screen ->
                when (screen) {
                    MeditationScreen.HOME -> HomeScreen(
                        uiState = uiState,
                        onSelectDuration = viewModel::selectDuration,
                        onBeginMeditation = viewModel::startSession,
                        onOpenSoundSheet = { viewModel.openSheet(ActiveSheet.MIXER) },
                        onToggleTheme = viewModel::toggleTheme
                    )

                    MeditationScreen.SESSION -> SessionScreen(
                        uiState = uiState,
                        forceControlsVisible = uiState.activeSheet != ActiveSheet.NONE,
                        onTogglePause = viewModel::togglePause,
                        onToggleMute = viewModel::toggleMute,
                        onOpenSoundSheet = { viewModel.openSheet(ActiveSheet.MIXER) },
                        onRequestEnd = { viewModel.openSheet(ActiveSheet.CONFIRM_END) }
                    )

                    MeditationScreen.COMPLETE -> CompletionScreen(
                        durationMinutes = (uiState.totalSeconds / 60).coerceAtLeast(1),
                        onSitLonger = viewModel::startSession,
                        onReturnHome = viewModel::returnHome
                    )
                }
            }

            // Quiet Toast Pill
            AnimatedVisibility(
                visible = uiState.toastMessage != null,
                enter = fadeIn(tween(220)) + slideInVertically(tween(260)) { -it },
                exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 56.dp)
            ) {
                Box(
                    modifier = Modifier
                        .shadow(8.dp, CircleShape)
                        .clip(CircleShape)
                        .background(colors.primary)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = uiState.toastMessage.orEmpty(),
                        color = colors.primaryInk,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            // Bottom Sheets
            when (uiState.activeSheet) {
                ActiveSheet.MIXER -> SoundMixerSheet(
                    uiState = uiState,
                    onSelectVoice = viewModel::selectVoice,
                    onPickCustomVoice = { voicePicker.launch(arrayOf("audio/*")) },
                    onClearCustomVoice = viewModel::clearCustomVoice,
                    onOpenSoundLibrary = { viewModel.openSheet(ActiveSheet.SOUND_LIBRARY) },
                    onToggleBackgroundPreview = viewModel::toggleBackgroundPreview,
                    onPickFromPhone = { audioPicker.launch(arrayOf("audio/*")) },
                    onClearCustomAudio = viewModel::clearCustomAudio,
                    onVoiceVolumeChange = viewModel::setVoiceVolume,
                    onBackgroundVolumeChange = viewModel::setBackgroundVolume,
                    onSoftenToggle = viewModel::setSoftenDuringSpeech,
                    onPreviewVoice = { viewModel.previewVoice() },
                    onStopVoicePreview = viewModel::stopVoicePreview,
                    onOpenCredits = { viewModel.openSheet(ActiveSheet.CREDITS) },
                    onDismiss = viewModel::closeSheets
                )

                ActiveSheet.SOUND_LIBRARY -> SoundLibrarySheet(
                    uiState = uiState,
                    onSelectSound = viewModel::selectSound,
                    onBack = viewModel::backToMixerFromLibrary,
                    onCancel = viewModel::backToMixerFromLibrary
                )

                ActiveSheet.CREDITS -> CreditsSheet(
                    onDismiss = { viewModel.openSheet(ActiveSheet.MIXER) }
                )

                ActiveSheet.CONFIRM_END -> ConfirmEndSessionSheet(
                    onKeepGoing = { viewModel.openSheet(ActiveSheet.NONE) },
                    onConfirmEnd = viewModel::endSessionToHome
                )

                ActiveSheet.NONE -> Unit
            }
        }
    }
}
