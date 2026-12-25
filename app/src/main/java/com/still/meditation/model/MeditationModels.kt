package com.still.meditation.model

enum class GuideVoice(
    val label: String,
    val descriptor: String,
    val sessionMeta: String,
    val isFullTrack: Boolean
) {
    HINDI_BREATHING(
        label = "Breathing (Hindi)",
        descriptor = "Real human · 6m 48s · UCLA Mindful",
        sessionMeta = "Hindi breathing guide",
        isFullTrack = true
    ),
    HINDI_LOVING_KINDNESS(
        label = "Loving Kindness (Hindi)",
        descriptor = "Real human · 14m 22s · UCLA Mindful",
        sessionMeta = "Hindi loving kindness",
        isFullTrack = true
    ),
    FEMALE(
        label = "Female",
        descriptor = "Warm AI · English",
        sessionMeta = "Female voice",
        isFullTrack = false
    ),
    MALE(
        label = "Male",
        descriptor = "Calm AI · English",
        sessionMeta = "Male voice",
        isFullTrack = false
    ),
    CUSTOM(
        label = "Your voice",
        descriptor = "Uploaded from phone",
        sessionMeta = "Your guide voice",
        isFullTrack = true
    )
}

enum class SoundGroup(val title: String) {
    NATURE("Nature"),
    BOWLS("Singing Bowls"),
    INSTRUMENTAL("Instrumental")
}

enum class SoundTrack(
    val id: String,
    val displayName: String,
    val description: String,
    val credit: String,
    val group: SoundGroup
) {
    // Real Nature field recordings
    RAIN_LEAVES(
        "r1-rain-leaves",
        "Gentle rain on leaves",
        "Stereo field recording · CC0",
        "Garuda1982 (CC0)",
        SoundGroup.NATURE
    ),
    CALM_OCEAN(
        "o1-calm-ocean",
        "Calm ocean waves",
        "Coastal waves · CC0",
        "SamsterBirdies (CC0)",
        SoundGroup.NATURE
    ),
    OCEAN_MIX(
        "o2-ocean-mix",
        "Gentle ocean mix",
        "Waves & light breeze · CC0",
        "esh9419 (CC0)",
        SoundGroup.NATURE
    ),
    FOREST_BROOK(
        "w1-forest-brook",
        "Forest brook",
        "Flowing stream · CC0",
        "TRP (CC0)",
        SoundGroup.NATURE
    ),
    BLACKBIRD_FOREST(
        "f1-blackbird-forest",
        "Blackbird in forest",
        "Summer woodland · CC BY 4.0",
        "klankbeeld (CC BY 4.0)",
        SoundGroup.NATURE
    ),

    // Real Hand-Forged Singing Bowls
    TIBETAN_BOWL_D4(
        "b2-bowl-d4",
        "Tibetan singing bowl",
        "289.8 Hz hand-forged · CC BY 4.0",
        "JAMBATI (CC BY 4.0)",
        SoundGroup.BOWLS
    ),
    TIBETAN_RESONANCE(
        "b3-bowl-resonance",
        "Bowl resonance",
        "Sustained harmonic tones · CC BY 4.0",
        "bassimat (CC BY 4.0)",
        SoundGroup.BOWLS
    ),

    // Real Instrumental compositions (Kevin MacLeod, CC BY 4.0)
    RELAXING_PIANO(
        "p3-relaxing-piano",
        "Relaxing piano",
        "Calm piano in G · CC BY 4.0",
        "Kevin MacLeod (CC BY 4.0)",
        SoundGroup.INSTRUMENTAL
    ),
    IMPROMPTU_01(
        "p4-impromptu-01",
        "Meditation Impromptu I",
        "Piano in D♭ major · CC BY 4.0",
        "Kevin MacLeod (CC BY 4.0)",
        SoundGroup.INSTRUMENTAL
    ),
    IMPROMPTU_02(
        "p4-impromptu-02",
        "Meditation Impromptu II",
        "Quiet reflection · CC BY 4.0",
        "Kevin MacLeod (CC BY 4.0)",
        SoundGroup.INSTRUMENTAL
    ),
    IMPROMPTU_03(
        "p4-impromptu-03",
        "Meditation Impromptu III",
        "Gentle close · CC BY 4.0",
        "Kevin MacLeod (CC BY 4.0)",
        SoundGroup.INSTRUMENTAL
    ),
    PEACE_OF_MIND(
        "s3-peace-of-mind",
        "Peace of mind",
        "Serene ambient strings · CC BY 4.0",
        "Kevin MacLeod (CC BY 4.0)",
        SoundGroup.INSTRUMENTAL
    ),
    DEEP_RELAXATION(
        "h1-deep-relaxation",
        "Deep relaxation",
        "Harp, piano & keys · CC BY 4.0",
        "Kevin MacLeod (CC BY 4.0)",
        SoundGroup.INSTRUMENTAL
    );

    companion object {
        fun fromId(id: String?): SoundTrack =
            entries.firstOrNull { it.id == id } ?: RAIN_LEAVES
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
    CONFIRM_END,
    CREDITS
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
    val voice: GuideVoice = GuideVoice.HINDI_BREATHING,
    val customVoiceUri: String? = null,
    val customVoiceName: String? = null,
    val selectedSound: SoundTrack = SoundTrack.RAIN_LEAVES,
    val useCustomAudio: Boolean = false,
    val customAudioUri: String? = null,
    val customAudioName: String? = null,
    val voiceVolume: Int = 78,
    val backgroundVolume: Int = 42,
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
    val isVoiceSpeaking: Boolean = false,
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

    val activeVoiceShortLabel: String
        get() = when (voice) {
            GuideVoice.CUSTOM -> customVoiceName?.substringBeforeLast('.') ?: "Your voice"
            GuideVoice.HINDI_BREATHING -> "Hindi breathing"
            GuideVoice.HINDI_LOVING_KINDNESS -> "Hindi kindness"
            GuideVoice.FEMALE -> "Female"
            GuideVoice.MALE -> "Male"
        }

    val progressFraction: Float
        get() = if (totalSeconds <= 0) 0f
        else (1f - remainingSeconds.toFloat() / totalSeconds.toFloat()).coerceIn(0f, 1f)
}
