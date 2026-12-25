package com.still.meditation.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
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
 * Plays:
 * 1) Real human full-length Hindi guided meditations (UCLA Mindful, unmodified CC BY-NC-ND 4.0)
 * 2) User's own uploaded recorded guide voice ("Upload your voice")
 * 3) Soft bundled AI English meditation cues (Female / Male Kokoro-82M)
 */
class VoiceGuideEngine(
    private val context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit
) {
    private var player: MediaPlayer? = null
    private var isPaused: Boolean = false

    private fun gainFor(volumePercent: Int): Float {
        val v = (volumePercent.coerceIn(0, 100)) / 100f
        if (v <= 0.01f) return 0f
        return (v * 0.85f + 0.15f).coerceIn(0f, 1f)
    }

    fun setVolume(volumePercent: Int, muted: Boolean) {
        val g = if (muted) 0f else gainFor(volumePercent)
        runCatching { player?.setVolume(g, g) }
    }

    fun playCue(
        cue: VoiceCue,
        voice: GuideVoice,
        volumePercent: Int,
        muted: Boolean
    ): Boolean {
        if (voice.isFullTrack) return false
        stop()
        if (muted || volumePercent <= 0) return false
        val resId = rawResForCue(voice, cue) ?: return false
        return runCatching {
            val g = gainFor(volumePercent)
            val mp = MediaPlayer.create(context, resId) ?: return false
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            mp.setVolume(g, g)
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
            isPaused = false
            onSpeakingChanged(true)
            mp.start()
            true
        }.getOrElse {
            onSpeakingChanged(false)
            false
        }
    }

    /**
     * Starts a full-length human guide recording (UCLA Mindful Hindi or custom uploaded voice).
     * Returns duration in seconds (or null on failure).
     */
    fun startFullTrack(
        voice: GuideVoice,
        customUri: String?,
        volumePercent: Int,
        muted: Boolean,
        previewOnly: Boolean = false,
        onCompleted: (() -> Unit)? = null
    ): Int? {
        stop()
        return runCatching {
            val mp = when (voice) {
                GuideVoice.HINDI_BREATHING -> MediaPlayer.create(context, R.raw.voice_hindi_breathing)
                GuideVoice.HINDI_LOVING_KINDNESS -> MediaPlayer.create(context, R.raw.voice_hindi_loving_kindness)
                GuideVoice.CUSTOM -> {
                    val uri = customUri?.let { Uri.parse(it) } ?: return null
                    MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                                .build()
                        )
                        setDataSource(context, uri)
                        prepare()
                    }
                }
                else -> return null
            } ?: return null

            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val g = if (muted) 0f else gainFor(volumePercent)
            mp.setVolume(g, g)
            mp.setOnCompletionListener { finished ->
                runCatching { finished.release() }
                if (player === finished) player = null
                onSpeakingChanged(false)
                if (!previewOnly) onCompleted?.invoke()
            }
            mp.setOnErrorListener { errored, _, _ ->
                runCatching { errored.release() }
                if (player === errored) player = null
                onSpeakingChanged(false)
                true
            }
            player = mp
            isPaused = false
            onSpeakingChanged(true)
            mp.start()
            (mp.duration / 1000).coerceAtLeast(10)
        }.getOrNull()
    }

    fun pause() {
        player?.let { mp ->
            runCatching {
                if (mp.isPlaying) {
                    mp.pause()
                    isPaused = true
                    onSpeakingChanged(false)
                }
            }
        }
    }

    fun resume() {
        player?.let { mp ->
            runCatching {
                if (isPaused) {
                    mp.start()
                    isPaused = false
                    onSpeakingChanged(true)
                }
            }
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
        isPaused = false
        onSpeakingChanged(false)
    }

    fun release() {
        stop()
    }

    private fun rawResForCue(voice: GuideVoice, cue: VoiceCue): Int? = when (voice) {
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
        else -> null
    }
}
