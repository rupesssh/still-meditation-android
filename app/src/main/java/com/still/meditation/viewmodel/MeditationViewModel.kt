package com.still.meditation.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.still.meditation.audio.AmbientSoundEngine
import com.still.meditation.audio.VoiceCue
import com.still.meditation.audio.VoiceGuideEngine
import com.still.meditation.data.SettingsRepository
import com.still.meditation.model.ActiveSheet
import com.still.meditation.model.AppThemeMode
import com.still.meditation.model.BreathCue
import com.still.meditation.model.GuideVoice
import com.still.meditation.model.MeditationCatalog
import com.still.meditation.model.MeditationScreen
import com.still.meditation.model.MeditationUiState
import com.still.meditation.model.SoundTrack
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MeditationViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository(application)
    private val ambientEngine = AmbientSoundEngine(application)
    private val voiceEngine = VoiceGuideEngine(application) { speaking ->
        handleSpeakingChanged(speaking)
    }

    private val _uiState = MutableStateFlow(MeditationUiState())
    val uiState: StateFlow<MeditationUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var breathJob: Job? = null
    private var toastJob: Job? = null
    private var voicePreviewTimeoutJob: Job? = null
    private var lastVoiceKey: String = ""

    init {
        viewModelScope.launch {
            val saved = settingsRepository.settingsFlow.first()
            val safeVoice = if (saved.voice == GuideVoice.CUSTOM && saved.customVoiceUri.isNullOrBlank()) {
                GuideVoice.HINDI_BREATHING
            } else {
                saved.voice
            }
            _uiState.update {
                it.copy(
                    themeMode = saved.themeMode,
                    durationMinutes = saved.durationMinutes,
                    voice = safeVoice,
                    customVoiceUri = saved.customVoiceUri,
                    customVoiceName = saved.customVoiceName,
                    selectedSound = saved.soundTrack,
                    useCustomAudio = saved.useCustomAudio && !saved.customAudioUri.isNullOrBlank(),
                    customAudioUri = saved.customAudioUri,
                    customAudioName = saved.customAudioName,
                    voiceVolume = saved.voiceVolume,
                    backgroundVolume = saved.backgroundVolume,
                    softenDuringSpeech = saved.softenDuringSpeech,
                    totalSeconds = saved.durationMinutes * 60,
                    remainingSeconds = saved.durationMinutes * 60
                )
            }
            ambientEngine.setVolume(saved.backgroundVolume)
        }
    }

    private fun handleSpeakingChanged(speaking: Boolean) {
        val state = _uiState.value
        val shouldDuck = speaking && state.softenDuringSpeech && state.isAudioPlaying
        ambientEngine.setDucking(shouldDuck)
        _uiState.update { it.copy(isDuckingNow = shouldDuck, isVoiceSpeaking = speaking) }
    }

    private fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(1900L)
            _uiState.update { it.copy(toastMessage = null) }
        }
    }

    fun toggleTheme() {
        val next = if (_uiState.value.themeMode == AppThemeMode.MORNING_LINEN) {
            AppThemeMode.EVENING_MOSS
        } else {
            AppThemeMode.MORNING_LINEN
        }
        _uiState.update { it.copy(themeMode = next) }
        viewModelScope.launch { settingsRepository.saveTheme(next) }
    }

    fun selectDuration(minutes: Int) {
        _uiState.update {
            it.copy(
                durationMinutes = minutes,
                totalSeconds = minutes * 60,
                remainingSeconds = minutes * 60
            )
        }
        viewModelScope.launch { settingsRepository.saveDuration(minutes) }
    }

    fun openSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
    }

    fun stopAllPreviewsIfIdle() {
        if (!_uiState.value.isRunning) {
            voicePreviewTimeoutJob?.cancel()
            voiceEngine.stop()
            ambientEngine.stopImmediate()
            ambientEngine.stopBell()
            _uiState.update { it.copy(isAudioPlaying = false, isDuckingNow = false, isVoiceSpeaking = false) }
        }
    }

    fun stopBackgroundPreview() {
        if (!_uiState.value.isRunning) {
            ambientEngine.stopImmediate()
            _uiState.update { it.copy(isAudioPlaying = false, isDuckingNow = false) }
        }
    }

    fun stopVoicePreview() {
        voicePreviewTimeoutJob?.cancel()
        voiceEngine.stop()
        _uiState.update { it.copy(isDuckingNow = false, isVoiceSpeaking = false) }
    }

    fun backToMixerFromLibrary() {
        // Stop preview immediately when leaving the sound picker outside a live session
        stopBackgroundPreview()
        _uiState.update { it.copy(activeSheet = ActiveSheet.MIXER) }
    }

    fun closeSheets() {
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
        stopAllPreviewsIfIdle()
    }

    fun onAppBackgrounded() {
        // Ensure no preview audio keeps looping after leaving the app
        stopAllPreviewsIfIdle()
    }

    fun selectVoice(voice: GuideVoice) {
        if (voice == GuideVoice.CUSTOM && _uiState.value.customVoiceUri.isNullOrBlank()) {
            showToast("Upload a voice file first")
            return
        }
        val alreadySelected = _uiState.value.voice == voice
        _uiState.update { it.copy(voice = voice) }
        viewModelScope.launch { settingsRepository.saveVoice(voice) }

        if (alreadySelected && _uiState.value.isVoiceSpeaking) {
            // Tapping an active preview stops it
            stopVoicePreview()
            return
        }
        if (!_uiState.value.isRunning) {
            previewVoice()
        }
    }

    fun importCustomVoice(uri: Uri) {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val displayName = resolveDisplayName(uri) ?: "My guide voice"
        _uiState.update {
            it.copy(
                voice = GuideVoice.CUSTOM,
                customVoiceUri = uri.toString(),
                customVoiceName = displayName
            )
        }
        viewModelScope.launch {
            settingsRepository.saveCustomVoice(uri.toString(), displayName)
        }
        previewVoice()
        showToast("Added guide voice")
    }

    fun clearCustomVoice() {
        stopVoicePreview()
        _uiState.update {
            it.copy(
                customVoiceUri = null,
                customVoiceName = null,
                voice = if (it.voice == GuideVoice.CUSTOM) GuideVoice.HINDI_BREATHING else it.voice
            )
        }
        viewModelScope.launch { settingsRepository.clearCustomVoice() }
        showToast("Custom voice removed")
    }

    fun selectSound(track: SoundTrack) {
        val state = _uiState.value
        val alreadyPlayingSame = !state.useCustomAudio && state.selectedSound == track && state.isAudioPlaying

        // Outside an active session: tapping the currently playing sound STOPS the preview!
        if (!state.isRunning && alreadyPlayingSame) {
            stopBackgroundPreview()
            return
        }

        val boostVol = if (state.backgroundVolume == 0) 45 else state.backgroundVolume
        _uiState.update {
            it.copy(
                selectedSound = track,
                useCustomAudio = false,
                backgroundVolume = boostVol,
                isAudioPlaying = true
            )
        }
        ambientEngine.setVolume(boostVol)
        ambientEngine.startTrack(track)
        viewModelScope.launch {
            settingsRepository.saveSound(track)
            settingsRepository.saveBackgroundVolume(boostVol)
        }
    }

    fun toggleBackgroundPreview() {
        val state = _uiState.value
        if (state.isAudioPlaying && !state.isRunning) {
            stopBackgroundPreview()
        } else {
            playSelectedBackground()
        }
    }

    fun importCustomAudio(uri: Uri) {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val displayName = resolveDisplayName(uri) ?: "Custom ambience"
        val boostVol = if (_uiState.value.backgroundVolume == 0) 45 else _uiState.value.backgroundVolume
        val ok = ambientEngine.startCustomAudio(uri.toString())
        if (ok) {
            ambientEngine.setVolume(boostVol)
            _uiState.update {
                it.copy(
                    useCustomAudio = true,
                    customAudioUri = uri.toString(),
                    customAudioName = displayName,
                    backgroundVolume = boostVol,
                    isAudioPlaying = true
                )
            }
            viewModelScope.launch {
                settingsRepository.saveCustomAudio(uri.toString(), displayName)
                settingsRepository.saveBackgroundVolume(boostVol)
            }
            showToast("Added background audio")
        } else {
            showToast("Could not open audio file")
        }
    }

    fun clearCustomAudio() {
        ambientEngine.stopImmediate()
        _uiState.update {
            it.copy(
                useCustomAudio = false,
                customAudioUri = null,
                customAudioName = null,
                isAudioPlaying = false
            )
        }
        viewModelScope.launch { settingsRepository.clearCustomAudio() }
        showToast("Local track removed")
    }

    fun setVoiceVolume(volume: Int) {
        val clamped = volume.coerceIn(0, 100)
        _uiState.update { it.copy(voiceVolume = clamped) }
        voiceEngine.setVolume(clamped, _uiState.value.isMuted)
        viewModelScope.launch { settingsRepository.saveVoiceVolume(clamped) }
    }

    fun setBackgroundVolume(volume: Int) {
        val clamped = volume.coerceIn(0, 100)
        _uiState.update { it.copy(backgroundVolume = clamped) }
        ambientEngine.setVolume(clamped)
        viewModelScope.launch { settingsRepository.saveBackgroundVolume(clamped) }
    }

    fun setSoftenDuringSpeech(enabled: Boolean) {
        _uiState.update { it.copy(softenDuringSpeech = enabled) }
        if (!enabled) {
            ambientEngine.setDucking(false)
            _uiState.update { it.copy(isDuckingNow = false) }
        }
        viewModelScope.launch { settingsRepository.saveSoftenDuringSpeech(enabled) }
    }

    fun toggleMute() {
        val muted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = muted) }
        ambientEngine.setMuted(muted)
        voiceEngine.setVolume(_uiState.value.voiceVolume, muted)
    }

    fun previewVoice() {
        val state = _uiState.value
        voicePreviewTimeoutJob?.cancel()
        if (state.voice.isFullTrack) {
            val startedDur = voiceEngine.startFullTrack(
                voice = state.voice,
                customUri = state.customVoiceUri,
                volumePercent = state.voiceVolume,
                muted = state.isMuted,
                previewOnly = true
            )
            // Cap full-length Hindi / custom voice previews at 12s so they never play endlessly
            if (startedDur != null) {
                voicePreviewTimeoutJob = viewModelScope.launch {
                    delay(12_000L)
                    if (!_uiState.value.isRunning) {
                        stopVoicePreview()
                    }
                }
            }
        } else {
            voiceEngine.playCue(
                cue = VoiceCue.PREVIEW,
                voice = state.voice,
                volumePercent = state.voiceVolume,
                muted = state.isMuted
            )
        }
    }

    private fun playSelectedBackground() {
        val state = _uiState.value
        if (state.backgroundVolume <= 0) return
        ambientEngine.setVolume(state.backgroundVolume)
        ambientEngine.setMuted(state.isMuted)
        if (state.useCustomAudio && !state.customAudioUri.isNullOrBlank()) {
            val ok = ambientEngine.startCustomAudio(state.customAudioUri)
            if (!ok) ambientEngine.startTrack(state.selectedSound)
        } else {
            ambientEngine.startTrack(state.selectedSound)
        }
        _uiState.update { it.copy(isAudioPlaying = true) }
    }

    fun startSession() {
        stopAllPreviewsIfIdle()
        val state = _uiState.value
        lastVoiceKey = ""
        val fallbackTotal = state.durationMinutes * 60

        _uiState.update {
            it.copy(
                screen = MeditationScreen.SESSION,
                activeSheet = ActiveSheet.NONE,
                isRunning = true,
                isPaused = false,
                totalSeconds = fallbackTotal,
                remainingSeconds = fallbackTotal,
                phaseIndex = 0,
                guidanceLine = when (state.voice) {
                    GuideVoice.HINDI_BREATHING -> "साँसों पर ध्यान केंद्रित करें"
                    GuideVoice.HINDI_LOVING_KINDNESS -> "मैत्री भावना का अभ्यास"
                    GuideVoice.CUSTOM -> state.customVoiceName?.substringBeforeLast('.') ?: "Your guide voice"
                    else -> MeditationCatalog.phases[0].cues[0]
                },
                breathCue = BreathCue.INHALE
            )
        }

        ambientEngine.playBell(state.voiceVolume)
        playSelectedBackground()

        if (state.voice.isFullTrack) {
            val realDur = voiceEngine.startFullTrack(
                voice = state.voice,
                customUri = state.customVoiceUri,
                volumePercent = state.voiceVolume,
                muted = state.isMuted,
                previewOnly = false,
                onCompleted = { completeSession() }
            )
            if (realDur != null && realDur > 0) {
                _uiState.update {
                    it.copy(
                        totalSeconds = realDur,
                        remainingSeconds = realDur
                    )
                }
            }
            startTimers(isFullTrackMode = true)
        } else {
            startTimers(isFullTrackMode = false)
            viewModelScope.launch {
                delay(2200L)
                if (_uiState.value.isRunning && !_uiState.value.isPaused) {
                    playNarration("settle_1", VoiceCue.SETTLE_1)
                }
            }
        }
    }

    private fun playNarration(key: String, cue: VoiceCue) {
        if (key == lastVoiceKey) return
        lastVoiceKey = key
        val state = _uiState.value
        voiceEngine.playCue(
            cue = cue,
            voice = state.voice,
            volumePercent = state.voiceVolume,
            muted = state.isMuted
        )
    }

    fun togglePause() {
        val state = _uiState.value
        if (!state.isRunning) return
        val pausing = !state.isPaused
        _uiState.update { it.copy(isPaused = pausing) }
        if (pausing) {
            voiceEngine.pause()
            ambientEngine.pause()
            _uiState.update { it.copy(isAudioPlaying = false, isDuckingNow = false) }
        } else {
            ambientEngine.resume()
            voiceEngine.resume()
            _uiState.update { it.copy(isAudioPlaying = true) }
            startBreathLoop()
        }
    }

    fun endSessionToHome() {
        timerJob?.cancel()
        breathJob?.cancel()
        voicePreviewTimeoutJob?.cancel()
        voiceEngine.stop()
        ambientEngine.stopImmediate()
        ambientEngine.stopBell()
        _uiState.update {
            it.copy(
                screen = MeditationScreen.HOME,
                activeSheet = ActiveSheet.NONE,
                isRunning = false,
                isPaused = false,
                isAudioPlaying = false,
                isDuckingNow = false,
                remainingSeconds = it.durationMinutes * 60
            )
        }
    }

    fun completeSession() {
        timerJob?.cancel()
        breathJob?.cancel()
        voicePreviewTimeoutJob?.cancel()
        voiceEngine.stop()
        ambientEngine.stop(fadeOutMs = 950L)
        ambientEngine.playBell(_uiState.value.voiceVolume)
        _uiState.update {
            it.copy(
                screen = MeditationScreen.COMPLETE,
                activeSheet = ActiveSheet.NONE,
                isRunning = false,
                isPaused = false,
                isAudioPlaying = false,
                isDuckingNow = false
            )
        }
    }

    fun returnHome() {
        _uiState.update {
            it.copy(
                screen = MeditationScreen.HOME,
                activeSheet = ActiveSheet.NONE,
                remainingSeconds = it.durationMinutes * 60
            )
        }
    }

    private fun startTimers(isFullTrackMode: Boolean) {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_uiState.value.isRunning) {
                delay(1000L)
                val state = _uiState.value
                if (!state.isRunning || state.isPaused) continue

                val nextSec = state.remainingSeconds - 1
                if (nextSec <= 0) {
                    completeSession()
                    break
                }

                val elapsed = state.totalSeconds - nextSec
                val progress = elapsed.toFloat() / state.totalSeconds.coerceAtLeast(1)

                val nextPhase = when {
                    progress >= 0.78f -> 2
                    progress >= 0.22f -> 1
                    else -> 0
                }

                if (isFullTrackMode) {
                    _uiState.update {
                        it.copy(
                            remainingSeconds = nextSec,
                            phaseIndex = nextPhase
                        )
                    }
                } else {
                    val (cueKey, voiceCue, caption) = when {
                        progress >= 0.90f -> Triple("return_2", VoiceCue.RETURN_2, "Take one more calm breath.")
                        progress >= 0.78f -> Triple("return_1", VoiceCue.RETURN_1, "Gently return to the room.")
                        progress >= 0.58f -> Triple("breath_3", VoiceCue.BREATH_3, "Soften your shoulders and jaw.")
                        progress >= 0.39f -> Triple("breath_2", VoiceCue.BREATH_2, "Notice the thought, return gently.")
                        progress >= 0.22f -> Triple("breath_1", VoiceCue.BREATH_1, "Notice each quiet breath.")
                        elapsed >= 18 -> Triple("settle_2", VoiceCue.SETTLE_2, "Let every exhale soften.")
                        else -> Triple("settle_1", VoiceCue.SETTLE_1, "Rest on your natural breath.")
                    }

                    _uiState.update {
                        it.copy(
                            remainingSeconds = nextSec,
                            phaseIndex = nextPhase,
                            guidanceLine = caption
                        )
                    }

                    if (cueKey != "settle_1" && cueKey != lastVoiceKey) {
                        playNarration(cueKey, voiceCue)
                    }
                }
            }
        }
        startBreathLoop()
    }

    private fun startBreathLoop() {
        breathJob?.cancel()
        breathJob = viewModelScope.launch {
            val sequence = listOf(BreathCue.INHALE, BreathCue.HOLD, BreathCue.EXHALE)
            var index = 0
            while (_uiState.value.isRunning && !_uiState.value.isPaused) {
                val cue = sequence[index % sequence.size]
                _uiState.update { it.copy(breathCue = cue) }
                delay(cue.durationMillis)
                index++
            }
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            val cr = getApplication<Application>().contentResolver
            cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        breathJob?.cancel()
        voicePreviewTimeoutJob?.cancel()
        voiceEngine.release()
        ambientEngine.release()
    }
}
