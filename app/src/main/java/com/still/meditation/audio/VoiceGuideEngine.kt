package com.still.meditation.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.still.meditation.R
import com.still.meditation.model.GuideVoice

enum class VoiceCue {
    PREVIEW,
    SETTLE_1,
    SETTLE_2,
    BREATH_1,
    BREATH_2,
    BREATH_3,
    RETURN_1,
    RETURN_2
}

/**
 * Plays warm, realistic, studio-mastered neural meditation narration clips bundled
 * offline in res/raw/ (zero robotic Android TTS!), with automatic ducking callbacks.
 */
class VoiceGuideEngine(
    private val context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit
) {
    private var player: MediaPlayer? = null

    fun playCue(
        cue: VoiceCue,
        voice: GuideVoice,
        volumePercent: Int,
        muted: Boolean
    ): Boolean {
        stop()
        if (muted || volumePercent <= 0) return false
        val resId = rawResFor(voice, cue)
        return runCatching {
            val level = (volumePercent.coerceIn(0, 100) / 100f).let { v ->
                // Comfortable floor so low slider positions (like 24%) stay warm and audible
                (v * 0.72f + 0.28f * if (v > 0.02f) 1f else 0f).coerceIn(0f, 1f)
            }
            val mp = MediaPlayer.create(context, resId) ?: return false
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setVolume(level, level)
            mp.setOnCompletionListener { finished ->
                runCatching { finished.release() }
                if (player === finished) player = null
                onSpeakingChanged(false)
            }
            mp.setOnErrorListener { errored, _, _ ->
                runCatching { errored.release() }
                if (player === errored) player = null
                onSpeakingChanged(false)
                true
            }
            player = mp
            onSpeakingChanged(true)
            mp.start()
            true
        }.getOrElse {
            onSpeakingChanged(false)
            false
        }
    }

    fun stop() {
        player?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        player = null
        onSpeakingChanged(false)
    }

    fun release() {
        stop()
    }

    private fun rawResFor(voice: GuideVoice, cue: VoiceCue): Int = when (voice) {
        GuideVoice.FEMALE -> when (cue) {
            VoiceCue.PREVIEW -> R.raw.voice_female_preview
            VoiceCue.SETTLE_1 -> R.raw.voice_female_settle_1
            VoiceCue.SETTLE_2 -> R.raw.voice_female_settle_2
            VoiceCue.BREATH_1 -> R.raw.voice_female_breath_1
            VoiceCue.BREATH_2 -> R.raw.voice_female_breath_2
            VoiceCue.BREATH_3 -> R.raw.voice_female_breath_3
            VoiceCue.RETURN_1 -> R.raw.voice_female_return_1
            VoiceCue.RETURN_2 -> R.raw.voice_female_return_2
        }
        GuideVoice.MALE -> when (cue) {
            VoiceCue.PREVIEW -> R.raw.voice_male_preview
            VoiceCue.SETTLE_1 -> R.raw.voice_male_settle_1
            VoiceCue.SETTLE_2 -> R.raw.voice_male_settle_2
            VoiceCue.BREATH_1 -> R.raw.voice_male_breath_1
            VoiceCue.BREATH_2 -> R.raw.voice_male_breath_2
            VoiceCue.BREATH_3 -> R.raw.voice_male_breath_3
            VoiceCue.RETURN_1 -> R.raw.voice_male_return_1
            VoiceCue.RETURN_2 -> R.raw.voice_male_return_2
        }
    }
}
