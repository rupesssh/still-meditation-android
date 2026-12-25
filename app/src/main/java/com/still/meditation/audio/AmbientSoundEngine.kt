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
 * Streams real, licensed, non-synthesized ambient field recordings and instrumental tracks
 * bundled offline in res/raw/, plus local audio files picked via "Add from phone".
 * Uses the real hand-forged Tibetan Singing Bowl (B2, JAMBATI) for start/end chimes.
 */
class AmbientSoundEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var player: MediaPlayer? = null
    private var chimePlayer: MediaPlayer? = null
    private var rampJob: Job? = null

    private var backgroundVolume: Float = 0.42f
    private var muted: Boolean = false
    private var duckingActive: Boolean = false
    private var currentGain: Float = 0f

    private fun targetGain(): Float {
        if (muted || backgroundVolume <= 0.001f) return 0f
        val perceptual = backgroundVolume * backgroundVolume * 0.80f + backgroundVolume * 0.20f
        val duckFactor = if (duckingActive) 0.30f else 1.0f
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
        rampTo(targetGain(), durationMs = if (active) 440L else 820L)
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

    fun pause() {
        rampTo(0f, durationMs = 300L) {
            runCatching { player?.pause() }
        }
    }

    fun resume() {
        val p = player ?: return
        runCatching {
            if (!p.isPlaying) {
                p.start()
                rampTo(targetGain(), durationMs = 600L)
            }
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
     * Real hand-forged Tibetan Singing Bowl (289.8 Hz D4 by JAMBATI, CC BY 4.0).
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
            val level = ((volumePercent.coerceIn(25, 100)) / 100f) * 0.55f
            val mp = MediaPlayer.create(context, R.raw.sound_b2_tibetan_bowl_d4) ?: return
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
        SoundTrack.RAIN_LEAVES -> R.raw.sound_r1_rain_leaves
        SoundTrack.CALM_OCEAN -> R.raw.sound_o1_calm_ocean
        SoundTrack.OCEAN_MIX -> R.raw.sound_o2_gentle_ocean_mix
        SoundTrack.FOREST_BROOK -> R.raw.sound_w1_forest_brook
        SoundTrack.BLACKBIRD_FOREST -> R.raw.sound_f1_blackbird_forest
        SoundTrack.TIBETAN_BOWL_D4 -> R.raw.sound_b2_tibetan_bowl_d4
        SoundTrack.TIBETAN_RESONANCE -> R.raw.sound_b3_tibetan_resonance
        SoundTrack.RELAXING_PIANO -> R.raw.sound_p3_relaxing_piano
        SoundTrack.IMPROMPTU_01 -> R.raw.sound_p4_impromptu_01
        SoundTrack.IMPROMPTU_02 -> R.raw.sound_p4_impromptu_02
        SoundTrack.IMPROMPTU_03 -> R.raw.sound_p4_impromptu_03
        SoundTrack.PEACE_OF_MIND -> R.raw.sound_s3_peace_of_mind
        SoundTrack.DEEP_RELAXATION -> R.raw.sound_h1_deep_relaxation
    }
}
