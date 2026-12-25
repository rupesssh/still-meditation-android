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
 * Streams real, licensed ambient field recordings and instrumental tracks bundled offline
 * in res/raw/, plus local audio files picked via "Add from phone".
 * Uses a generation token so volume/ducking ramps can NEVER cancel a pending stop().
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

    // When true, no volume/duck ramp may keep the player alive or restart playback.
    private var stopping: Boolean = false
    private var sessionToken: Int = 0

    val isPlaying: Boolean
        get() = !stopping && runCatching { player?.isPlaying == true }.getOrDefault(false)

    private fun targetGain(): Float {
        if (stopping || muted || backgroundVolume <= 0.001f) return 0f
        val perceptual = backgroundVolume * backgroundVolume * 0.80f + backgroundVolume * 0.20f
        val duckFactor = if (duckingActive) 0.30f else 1.0f
        return (perceptual * duckFactor).coerceIn(0f, 1f)
    }

    fun setVolume(percent: Int) {
        backgroundVolume = (percent.coerceIn(0, 100)) / 100f
        if (stopping || player == null) return
        rampTo(targetGain(), durationMs = 140L)
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
        if (stopping || player == null) return
        rampTo(targetGain(), durationMs = 200L)
    }

    fun setDucking(active: Boolean) {
        duckingActive = active
        if (stopping || player == null) return
        rampTo(targetGain(), durationMs = if (active) 400L else 760L)
    }

    private fun rampTo(goal: Float, durationMs: Long, onComplete: (() -> Unit)? = null) {
        rampJob?.cancel()
        val token = sessionToken
        val p = player ?: run {
            currentGain = goal
            onComplete?.invoke()
            return
        }
        val start = currentGain
        val steps = (durationMs / 22L).toInt().coerceAtLeast(1)
        rampJob = scope.launch {
            for (i in 1..steps) {
                if (token != sessionToken) return@launch
                val frac = i.toFloat() / steps
                val eased = frac * frac * (3f - 2f * frac)
                currentGain = start + (goal - start) * eased
                runCatching { p.setVolume(currentGain, currentGain) }
                delay(22L)
            }
            if (token != sessionToken) return@launch
            currentGain = goal
            runCatching { p.setVolume(goal, goal) }
            onComplete?.invoke()
        }
    }

    fun startTrack(track: SoundTrack) {
        stopImmediate()
        stopping = false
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
            rampTo(targetGain(), durationMs = 750L)
        }
    }

    fun startCustomAudio(uriString: String): Boolean {
        stopImmediate()
        stopping = false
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
            rampTo(targetGain(), durationMs = 700L)
            true
        }.getOrElse {
            false
        }
    }

    fun pause() {
        val p = player ?: return
        stopping = true
        sessionToken++
        rampJob?.cancel()
        runCatching {
            p.setVolume(0f, 0f)
            if (p.isPlaying) p.pause()
        }
        currentGain = 0f
    }

    fun resume() {
        val p = player ?: return
        stopping = false
        runCatching {
            if (!p.isPlaying) {
                p.start()
            }
            rampTo(targetGain(), durationMs = 550L)
        }
    }

    fun stop(fadeOutMs: Long = 0L) {
        if (fadeOutMs <= 0L) {
            stopImmediate()
            return
        }
        if (player == null) {
            stopImmediate()
            return
        }
        stopping = true
        val token = ++sessionToken
        rampJob?.cancel()
        val p = player ?: return
        val start = currentGain
        val steps = (fadeOutMs / 20L).toInt().coerceAtLeast(1)
        rampJob = scope.launch {
            for (i in 1..steps) {
                if (token != sessionToken) return@launch
                val frac = i.toFloat() / steps
                val g = start * (1f - frac)
                runCatching { p.setVolume(g, g) }
                delay(20L)
            }
            if (token == sessionToken) {
                stopImmediate()
            }
        }
    }

    fun stopImmediate() {
        stopping = true
        sessionToken++
        rampJob?.cancel()
        rampJob = null
        player?.let { mp ->
            runCatching {
                mp.setVolume(0f, 0f)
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
        stopBell()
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

    fun stopBell() {
        chimePlayer?.let { cp ->
            runCatching {
                if (cp.isPlaying) cp.stop()
                cp.release()
            }
        }
        chimePlayer = null
    }

    fun release() {
        stopImmediate()
        stopBell()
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
