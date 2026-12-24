package com.still.meditation.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.still.meditation.audio.AmbientSoundEngine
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
    private var duckFallbackJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = settingsRepository.settingsFlow.first()
            _uiState.update {
                it.copy(
                    themeMode = saved.themeMode,
                    durationMinutes = saved.durationMinutes,
                    voice = saved.voice,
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
        val shouldDuck = speaking && _uiState.value.softenDuringSpeech
        ambientEngine.setDucking(shouldDuck)
        _uiState.update { it.copy(isDuckingNow = shouldDuck) }
    }

    private fun showToast(message: String) {
        toastJob?.cancel()
        _uiState.update { it.copy(toastMessage = message) }
        toastJob = viewModelScope.launch {
            delay(2000L)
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

    fun closeSheets() {
        val state = _uiState.value
        _uiState.update { it.copy(activeSheet = ActiveSheet.NONE) }
        if (!state.isRunning && state.isAudioPlaying) {
            ambientEngine.stop()
            _uiState.update { it.copy(isAudioPlaying = false) }
        }
    }

    fun selectVoice(voice: GuideVoice) {
        _uiState.update { it.copy(voice = voice) }
        viewModelScope.launch { settingsRepository.saveVoice(voice) }
        previewVoice("${voice.label} voice selected. Rest gently.")
        showToast("${voice.label} guide voice")
    }

    fun selectSound(track: SoundTrack) {
        val boostVol = if (_uiState.value.backgroundVolume == 0) 55 else _uiState.value.backgroundVolume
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
        showToast("Playing ${track.displayName}")
    }

    fun importCustomAudio(uri: Uri) {
        val app = getApplication<Application>()
        runCatching {
            app.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val displayName = resolveDisplayName(uri) ?: "Custom audio"
        val boostVol = if (_uiState.value.backgroundVolume == 0) 60 else _uiState.value.backgroundVolume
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
            showToast("Added local audio")
        } else {
            showToast("Could not open audio file")
        }
    }

    fun clearCustomAudio() {
        ambientEngine.stop()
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
        _uiState.update { it.copy(voiceVolume = volume.coerceIn(0, 100)) }
        viewModelScope.launch { settingsRepository.saveVoiceVolume(volume) }
    }

    fun setBackgroundVolume(volume: Int) {
        val clamped = volume.coerceIn(0, 100)
        _uiState.update { it.copy(backgroundVolume = clamped) }
        ambientEngine.setVolume(clamped)
        if (clamped > 0 && _uiState.value.activeSheet == ActiveSheet.MIXER && !_uiState.value.isAudioPlaying) {
            playSelectedBackground()
        }
        viewModelScope.launch { settingsRepository.saveBackgroundVolume(clamped) }
    }

    fun setSoftenDuringSpeech(enabled: Boolean) {
        _uiState.update { it.copy(softenDuringSpeech = enabled) }
        if (!enabled) {
            ambientEngine.setDucking(false)
            _uiState.update { it.copy(isDuckingNow = false) }
        }
        viewModelScope.launch { settingsRepository.saveSoftenDuringSpeech(enabled) }
        showToast(if (enabled) "Softening enabled" else "Softening off")
    }

    fun toggleMute() {
        val muted = !_uiState.value.isMuted
        _uiState.update { it.copy(isMuted = muted) }
        ambientEngine.setMuted(muted)
        if (muted) voiceEngine.stop()
        showToast(if (muted) "Audio muted" else "Audio restored")
    }

    fun previewVoice(text: String = "Take a slow breath in, and let everything soften.") {
        val state = _uiState.value
        if (state.backgroundVolume > 0 && !state.isAudioPlaying && state.activeSheet == ActiveSheet.MIXER) {
            playSelectedBackground()
        }
        val startedTts = voiceEngine.speak(
            text = text,
            voice = state.voice,
            volumePercent = state.voiceVolume,
            muted = state.isMuted
        )
        if (!startedTts && state.softenDuringSpeech) {
            // Brief visual ducking demonstration when TTS voice pack isn't present
            duckFallbackJob?.cancel()
            handleSpeakingChanged(true)
            duckFallbackJob = viewModelScope.launch {
                delay(2400L)
                handleSpeakingChanged(false)
            }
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
        val total = _uiState.value.durationMinutes * 60
        _uiState.update {
            it.copy(
                screen = MeditationScreen.SESSION,
                activeSheet = ActiveSheet.NONE,
                isRunning = true,
                isPaused = false,
                totalSeconds = total,
                remainingSeconds = total,
                phaseIndex = 0,
                guidanceLine = MeditationCatalog.phases[0].cues[0],
                breathCue = BreathCue.INHALE
            )
        }

        ambientEngine.playBell(288.0, _uiState.value.voiceVolume)
        playSelectedBackground()
        startTimers()

        viewModelScope.launch {
            delay(1100L)
            if (_uiState.value.isRunning && !_uiState.value.isPaused) {
                previewVoice("Settle in. Rest your attention on your natural breath.")
            }
        }
    }

    fun togglePause() {
        val state = _uiState.value
        if (!state.isRunning) return
        val pausing = !state.isPaused
        _uiState.update { it.copy(isPaused = pausing) }
        if (pausing) {
            voiceEngine.stop()
            ambientEngine.stop()
            _uiState.update { it.copy(isAudioPlaying = false, isDuckingNow = false) }
        } else {
            playSelectedBackground()
            startBreathLoop()
        }
    }

    fun endSessionToHome() {
        timerJob?.cancel()
        breathJob?.cancel()
        voiceEngine.stop()
        ambientEngine.stop()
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
        voiceEngine.stop()
        ambientEngine.stop()
        ambientEngine.playBell(256.0, _uiState.value.voiceVolume)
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

    private fun startTimers() {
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

                val progress = 1f - nextSec.toFloat() / state.totalSeconds.coerceAtLeast(1)
                val nextPhase = when {
                    progress >= 0.78f -> 2
                    progress >= 0.22f -> 1
                    else -> 0
                }
                val phaseChanged = nextPhase != state.phaseIndex
                val cueList = MeditationCatalog.phases[nextPhase].cues
                val nextCue = when {
                    phaseChanged -> cueList.first()
                    nextSec % 24 == 0 -> cueList[(nextSec / 24) % cueList.size]
                    else -> state.guidanceLine
                }

                _uiState.update {
                    it.copy(
                        remainingSeconds = nextSec,
                        phaseIndex = nextPhase,
                        guidanceLine = nextCue
                    )
                }

                if (phaseChanged) {
                    previewVoice(nextCue)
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
        voiceEngine.release()
        ambientEngine.release()
    }
}
