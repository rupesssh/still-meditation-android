package com.still.meditation.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.still.meditation.R
import com.still.meditation.model.SoundTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Plays studio-mastered, seamless stereo ambient loops (real CC0 nature recordings +
 * warm convolution-reverb instrumental loops) bundled offline in res/raw/, plus
 * local audio files picked via "Add from phone". Smoothly ramps volume during
 * slider drags, fades, and automatic voice ducking.
 */
class AmbientSoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: MediaPlayer? = null
    private var chimePlayer: MediaPlayer? = null
    private var rampJob: Job? = null

    private var backgroundVolume: Float = 0.68f
    private var muted: Boolean = false
    private var duckingActive: Boolean = false
    private var currentGain: Float = 0f

    private fun targetGain(): Float {
        if (muted || backgroundVolume <= 0.001f) return 0f
        // Warm, gentle perceptual curve so 68% feels soft and enveloping rather than loud
        val perceptual = backgroundVolume * backgroundVolume * 0.85f + backgroundVolume * 0.15f
        val duckFactor = if (duckingActive) 0.28f else 1.0f
        return (perceptual * duckFactor).coerceIn(0f, 1f)
    }

    fun setVolume(percent: Int) {
        backgroundVolume = (percent.coerceIn(0, 100)) / 100f
        rampTo(targetGain(), durationMs = 140L)
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
        rampTo(targetGain(), durationMs = 220L)
    }

    fun setDucking(active: Boolean) {
        duckingActive = active
        // Slow gentle dip (420ms) and even gentler swell back up (780ms)
        rampTo(targetGain(), durationMs = if (active) 420L else 780L)
    }

    private fun rampTo(goal: Float, durationMs: Long, onComplete: (() -> Unit)? = null) {
        rampJob?.cancel()
        val p = player ?: run {
            currentGain = goal
            onComplete?.invoke()
            return
        }
        val start = currentGain
        val steps = (durationMs / 22L).toInt().coerceAtLeast(1)
        rampJob = scope.launch {
            for (i in 1..steps) {
                val frac = i.toFloat() / steps
                // Smooth cubic ease
                val eased = frac * frac * (3f - 2f * frac)
                currentGain = start + (goal - start) * eased
                runCatching { p.setVolume(currentGain, currentGain) }
                delay(22L)
            }
            currentGain = goal
            runCatching { p.setVolume(goal, goal) }
            onComplete?.invoke()
        }
    }

    fun startTrack(track: SoundTrack) {
        stopImmediate()
        val resId = rawResFor(track)
        runCatching {
            val mp = MediaPlayer.create(context, resId) ?: return
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.isLooping = true
            mp.setVolume(0f, 0f)
            currentGain = 0f
            mp.start()
            player = mp
            rampTo(targetGain(), durationMs = 950L)
        }
    }

    fun startCustomAudio(uriString: String): Boolean {
        stopImmediate()
        return runCatching {
            val uri = Uri.parse(uriString)
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = true
                prepare()
                setVolume(0f, 0f)
                start()
            }
            currentGain = 0f
            player = mp
            rampTo(targetGain(), durationMs = 850L)
            true
        }.getOrElse {
            false
        }
    }

    fun stop(fadeOutMs: Long = 520L) {
        if (player == null) return
        rampTo(0f, durationMs = fadeOutMs) {
            stopImmediate()
        }
    }

    private fun stopImmediate() {
        rampJob?.cancel()
        player?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }
        player = null
        currentGain = 0f
    }

    /**
     * Warm stereo Tibetan singing bowl chime recorded/rendered in res/raw/chime_bowl.ogg.
     */
    fun playBell(volumePercent: Int = 60) {
        if (muted) return
        chimePlayer?.let { cp ->
            runCatching {
                if (cp.isPlaying) cp.stop()
                cp.release()
            }
        }
        runCatching {
            val level = ((volumePercent.coerceIn(20, 100)) / 100f) * 0.58f
            val mp = MediaPlayer.create(context, R.raw.chime_bowl) ?: return
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            mp.setVolume(level, level)
            mp.setOnCompletionListener { finished ->
                runCatching { finished.release() }
                if (chimePlayer === finished) chimePlayer = null
            }
            chimePlayer = mp
            mp.start()
        }
    }

    fun release() {
        stopImmediate()
        chimePlayer?.let { cp ->
            runCatching {
                if (cp.isPlaying) cp.stop()
                cp.release()
            }
        }
        chimePlayer = null
        scope.cancel()
    }

    private fun rawResFor(track: SoundTrack): Int = when (track) {
        SoundTrack.SOFT_PIANO -> R.raw.sound_soft_piano
        SoundTrack.WARM_STRINGS -> R.raw.sound_warm_strings
        SoundTrack.GENTLE_HARP -> R.raw.sound_gentle_harp
        SoundTrack.SOFT_RAIN -> R.raw.sound_soft_rain
        SoundTrack.GENTLE_OCEAN -> R.raw.sound_gentle_ocean
        SoundTrack.FLOWING_RIVER -> R.raw.sound_flowing_river
        SoundTrack.FOREST_BIRDS -> R.raw.sound_forest_birds
        SoundTrack.MONSOON_FOREST -> R.raw.sound_monsoon_forest
    }
}
