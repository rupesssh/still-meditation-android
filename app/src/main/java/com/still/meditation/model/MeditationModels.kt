package com.still.meditation.model

enum class GuideVoice(
    val label: String,
    val descriptor: String,
    val sessionMeta: String
) {
    FEMALE("Female", "Warm & soft", "Female voice"),
    MALE("Male", "Calm & steady", "Male voice")
}

enum class SoundGroup(val title: String) {
    INSTRUMENTAL("Instrumental"),
    NATURE("Nature & Monsoon")
}

enum class SoundTrack(
    val id: String,
    val displayName: String,
    val description: String,
    val group: SoundGroup
) {
    SOFT_PIANO("soft-piano", "Soft piano", "Felt-hammered slow chords", SoundGroup.INSTRUMENTAL),
    WARM_STRINGS("warm-strings", "Warm strings", "Slow breathing cello & pad", SoundGroup.INSTRUMENTAL),
    GENTLE_HARP("gentle-harp", "Gentle harp", "Airy plucked harmonics", SoundGroup.INSTRUMENTAL),
    SOFT_RAIN("soft-rain", "Soft rain", "Light rainfall on broad leaves", SoundGroup.NATURE),
    GENTLE_OCEAN("gentle-ocean", "Gentle ocean", "Unrushed evening tide", SoundGroup.NATURE),
    FLOWING_RIVER("flowing-river", "Flowing river", "Clear water over smooth stone", SoundGroup.NATURE),
    FOREST_BIRDS("forest-birds", "Forest birds", "Morning canopy & distant song", SoundGroup.NATURE),
    MONSOON_FOREST("monsoon-forest", "Monsoon forest", "Warm downpour & misty breeze", SoundGroup.NATURE);

    companion object {
        fun fromId(id: String?): SoundTrack =
            entries.firstOrNull { it.id == id } ?: SOFT_RAIN
    }
}

enum class AppThemeMode {
    MORNING_LINEN,
    EVENING_MOSS
}

enum class MeditationScreen {
    HOME,
    SESSION,
    COMPLETE
}

enum class ActiveSheet {
    NONE,
    MIXER,
    SOUND_LIBRARY,
    CONFIRM_END
}

enum class BreathCue(val label: String, val durationMillis: Long) {
    INHALE("Inhale", 3800L),
    HOLD("Hold softly", 1400L),
    EXHALE("Exhale", 4800L)
}

data class SessionPhase(
    val title: String,
    val cues: List<String>
)

object MeditationCatalog {
    val durations = listOf(3, 5, 10)

    val phases = listOf(
        SessionPhase(
            title = "Settle in",
            cues = listOf(
                "Rest your attention on your natural breath.",
                "Let your shoulders drop away from your ears.",
                "Soften your jaw and gently close your eyes."
            )
        ),
        SessionPhase(
            title = "Notice your breath",
            cues = listOf(
                "Feel the quiet rise and fall without changing it.",
                "When a thought drifts by, simply welcome it back.",
                "Each exhale makes a little more room inside."
            )
        ),
        SessionPhase(
            title = "Gently return",
            cues = listOf(
                "Broaden your awareness to the sounds around you.",
                "Notice the warmth and stillness you created.",
                "Carry this ease into your next moment."
            )
        )
    )

    fun arcSummaryFor(minutes: Int): String = when (minutes) {
        3 -> "0:40 settle · 1:40 breath · 0:40 return"
        5 -> "1:00 settle · 3:00 breath · 1:00 return"
        else -> "2:00 settle · 6:00 breath · 2:00 return"
    }
}

data class MeditationUiState(
    val themeMode: AppThemeMode = AppThemeMode.MORNING_LINEN,
    val durationMinutes: Int = 3,
    val voice: GuideVoice = GuideVoice.MALE,
    val selectedSound: SoundTrack = SoundTrack.SOFT_RAIN,
    val useCustomAudio: Boolean = false,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val voiceVolume: Int = 24,
    val backgroundVolume: Int = 68,
    val softenDuringSpeech: Boolean = true,
    val isMuted: Boolean = false,
    val screen: MeditationScreen = MeditationScreen.HOME,
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val totalSeconds: Int = 180,
    val remainingSeconds: Int = 180,
    val phaseIndex: Int = 0,
    val guidanceLine: String = "Rest your attention on your natural breath.",
    val breathCue: BreathCue = BreathCue.INHALE,
    val isDuckingNow: Boolean = false,
    val isAudioPlaying: Boolean = false,
    val toastMessage: String? = null
) {
    val activeSoundLabel: String
        get() = when {
            backgroundVolume == 0 -> "Silent"
            useCustomAudio && !customAudioName.isNullOrBlank() ->
                customAudioName.substringBeforeLast('.')
            else -> selectedSound.displayName
        }

    val activeSoundDescription: String
        get() = when {
            backgroundVolume == 0 -> "Muted at 0% volume"
            useCustomAudio && !customAudioName.isNullOrBlank() -> "Local audio track"
            else -> selectedSound.description
        }

    val progressFraction: Float
        get() = if (totalSeconds <= 0) 0f
        else (1f - remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}
