package com.still.meditation.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import com.still.meditation.model.SoundTrack
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline procedural ambient audio synthesizer using Android AudioTrack PCM streaming.
 * Zero bundled MP3 bloat, instant playback for all 8 STILL ambient tracks, plus real
 * MediaPlayer support for local audio files selected via "Add from phone".
 */
class AmbientSoundEngine(private val context: Context) {

    private val sampleRate = 22050
    private var synthThread: Thread? = null
    private val isSynthRunning = AtomicBoolean(false)

    private var customPlayer: MediaPlayer? = null
    private var currentTrack: SoundTrack? = null
    private var playingCustom = false

    @Volatile
    private var backgroundVolume: Float = 0.68f

    @Volatile
    private var muted: Boolean = false

    @Volatile
    private var duckingActive: Boolean = false

    @Volatile
    private var smoothedGain: Float = 0.68f

    private fun targetGain(): Float {
        if (muted || backgroundVolume <= 0.001f) return 0f
        val duckMultiplier = if (duckingActive) 0.28f else 1.0f
        return (backgroundVolume * duckMultiplier).coerceIn(0f, 1f)
    }

    fun setVolume(percent: Int) {
        backgroundVolume = (percent.coerceIn(0, 100)) / 100f
        updateCustomPlayerVolume()
    }

    fun setMuted(isMuted: Boolean) {
        muted = isMuted
        updateCustomPlayerVolume()
    }

    fun setDucking(active: Boolean) {
        duckingActive = active
        updateCustomPlayerVolume()
    }

    private fun updateCustomPlayerVolume() {
        val g = targetGain()
        runCatching {
            customPlayer?.setVolume(g, g)
        }
    }

    fun startTrack(track: SoundTrack) {
        stop()
        currentTrack = track
        playingCustom = false
        isSynthRunning.set(true)
        smoothedGain = 0f

        synthThread = Thread({
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            val bufferSamples = 1024
            val pcm = ShortArray(bufferSamples)
            val generator = TrackGenerator(track, sampleRate)

            try {
                audioTrack.play()
                while (isSynthRunning.get()) {
                    val goal = targetGain() * 0.55f
                    for (i in 0 until bufferSamples) {
                        smoothedGain += (goal - smoothedGain) * 0.00045f
                        val sample = (generator.nextSample() * smoothedGain).coerceIn(-0.98f, 0.98f)
                        pcm[i] = (sample * Short.MAX_VALUE).toInt().toShort()
                    }
                    audioTrack.write(pcm, 0, bufferSamples)
                }
            } catch (_: Throwable) {
                // Swallow unexpected audio teardown errors
            } finally {
                runCatching {
                    audioTrack.pause()
                    audioTrack.flush()
                    audioTrack.stop()
                    audioTrack.release()
                }
            }
        }, "StillAmbientSynth").apply {
            isDaemon = true
            start()
        }
    }

    fun startCustomAudio(uriString: String): Boolean {
        stop()
        return runCatching {
            val uri = Uri.parse(uriString)
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, uri)
                isLooping = true
                prepare()
                val g = targetGain()
                setVolume(g, g)
                start()
            }
            customPlayer = player
            playingCustom = true
            true
        }.getOrElse {
            playingCustom = false
            false
        }
    }

    fun stop() {
        isSynthRunning.set(false)
        synthThread?.interrupt()
        synthThread = null
        currentTrack = null
        playingCustom = false

        customPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        customPlayer = null
    }

    /**
     * Gentle harmonic singing bowl chime for session start & completion.
     */
    fun playBell(baseFreq: Double = 288.0, volumePercent: Int = 60) {
        if (muted) return
        val level = ((volumePercent.coerceIn(15, 100)) / 100f) * 0.24f
        Thread({
            val durationSec = 3.2
            val totalSamples = (sampleRate * durationSec).toInt()
            val pcm = ShortArray(totalSamples)
            val twoPi = 2.0 * PI

            for (i in 0 until totalSamples) {
                val t = i.toDouble() / sampleRate
                val attack = (t / 0.02).coerceIn(0.0, 1.0)
                val decay1 = exp(-t * 1.15)
                val decay2 = exp(-t * 1.9)
                val decay3 = exp(-t * 2.8)
                val s = attack * (
                    sin(twoPi * baseFreq * t) * decay1 +
                        0.30 * sin(twoPi * baseFreq * 2.01 * t) * decay2 +
                        0.12 * sin(twoPi * baseFreq * 2.98 * t) * decay3
                    )
                pcm[i] = ((s * level).coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
            }

            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                Thread.sleep((durationSec * 1000).toLong() + 120L)
                track.stop()
                track.release()
            }
        }, "StillBellChime").apply {
            isDaemon = true
            start()
        }
    }

    fun release() {
        stop()
    }

    private class TrackGenerator(
        private val track: SoundTrack,
        private val sr: Int
    ) {
        private var sampleIndex: Long = 0
        private var b0 = 0.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var b3 = 0.0
        private var b4 = 0.0
        private var b5 = 0.0
        private var b6 = 0.0
        private var brown = 0.0
        private var lp1 = 0.0
        private var lp2 = 0.0
        private var bp = 0.0
        private var birdTime = 0.0
        private var birdActive = false
        private var birdBaseFreq = 1850.0
        private var nextBirdSample = (sr * 1.4).toLong()

        private val twoPi = 2.0 * PI

        private val pianoChords = arrayOf(
            doubleArrayOf(220.0, 261.63, 329.63),
            doubleArrayOf(174.61, 220.0, 261.63),
            doubleArrayOf(196.0, 246.94, 293.66),
            doubleArrayOf(130.81, 196.0, 261.63)
        )
        private val harpNotes = doubleArrayOf(261.63, 329.63, 392.0, 493.88, 523.25, 392.0, 329.63, 293.66)

        private fun pinkNoise(): Double {
            val white = Random.nextDouble(-1.0, 1.0)
            b0 = 0.99886 * b0 + white * 0.0555179
            b1 = 0.99332 * b1 + white * 0.0750759
            b2 = 0.96900 * b2 + white * 0.1538520
            b3 = 0.86650 * b3 + white * 0.3104856
            b4 = 0.55000 * b4 + white * 0.5329522
            b5 = -0.7616 * b5 - white * 0.0168980
            val out = (b0 + b1 + b2 + b3 + b4 + b5 + b6 + white * 0.5362) * 0.11
            b6 = white * 0.115926
            return out
        }

        private fun brownNoise(): Double {
            val white = Random.nextDouble(-1.0, 1.0)
            brown = (brown + 0.02 * white) / 1.02
            return brown * 2.6
        }

        fun nextSample(): Float {
            val idx = sampleIndex++
            val t = idx.toDouble() / sr

            val value = when (track) {
                SoundTrack.SOFT_RAIN -> {
                    val p = pinkNoise()
                    lp1 += (p - lp1) * 0.30
                    lp2 += (lp1 - lp2) * 0.05
                    (lp1 - lp2 * 0.55) * 0.92
                }

                SoundTrack.MONSOON_FOREST -> {
                    val rain = pinkNoise()
                    lp1 += (rain - lp1) * 0.22
                    val breeze = brownNoise()
                    val swell = 0.55 + 0.45 * sin(twoPi * 0.11 * t)
                    lp2 += (breeze - lp2) * (0.04 + 0.03 * swell)
                    lp1 * 0.72 + lp2 * 0.55
                }

                SoundTrack.GENTLE_OCEAN -> {
                    val tide = 0.38 + 0.62 * ((sin(twoPi * 0.105 * t) + 1.0) * 0.5).pow(1.4)
                    val b = brownNoise() * 0.8 + pinkNoise() * 0.22
                    lp1 += (b - lp1) * (0.05 + 0.14 * tide)
                    lp1 * (0.45 + 0.65 * tide)
                }

                SoundTrack.FLOWING_RIVER -> {
                    val p = pinkNoise()
                    val mod = 0.16 + 0.09 * sin(twoPi * 0.62 * t) + 0.05 * cos(twoPi * 0.27 * t)
                    lp1 += (p - lp1) * mod
                    bp += (lp1 - bp) * 0.04
                    (lp1 - bp) * 1.15
                }

                SoundTrack.FOREST_BIRDS -> {
                    val air = pinkNoise()
                    lp1 += (air - lp1) * 0.10
                    var bird = 0.0
                    if (idx >= nextBirdSample) {
                        birdActive = true
                        birdTime = 0.0
                        birdBaseFreq = 1650.0 + Random.nextDouble(0.0, 950.0)
                        nextBirdSample = idx + (sr * Random.nextDouble(2.4, 4.8)).toLong()
                    }
                    if (birdActive) {
                        val env = sin((birdTime / 0.28) * PI).coerceAtLeast(0.0)
                        val freq = birdBaseFreq * (1.0 + 0.18 * sin(twoPi * 3.8 * birdTime))
                        bird = sin(twoPi * freq * birdTime) * env * 0.14
                        birdTime += 1.0 / sr
                        if (birdTime >= 0.28) birdActive = false
                    }
                    lp1 * 0.40 + bird
                }

                SoundTrack.WARM_STRINGS -> {
                    val swell = 0.72 + 0.28 * sin(twoPi * 0.13 * t)
                    val s =
                        0.26 * sin(twoPi * 130.81 * t) +
                            0.20 * sin(twoPi * 196.0 * t + sin(twoPi * 0.19 * t) * 0.18) +
                            0.18 * sin(twoPi * 261.63 * t + 0.3) +
                            0.14 * sin(twoPi * 329.63 * t) +
                            0.08 * sin(twoPi * 131.35 * t)
                    s * swell * 0.52
                }

                SoundTrack.SOFT_PIANO -> {
                    val barLen = 4.2
                    val chordIdx = ((t / barLen).toInt()) % pianoChords.size
                    val localT = t % barLen
                    val chord = pianoChords[chordIdx]
                    var sum = 0.0
                    for (n in chord.indices) {
                        val nt = localT - n * 0.14
                        if (nt > 0.0) {
                            val env = (nt / 0.045).coerceIn(0.0, 1.0) * exp(-nt * 0.78)
                            val f = chord[n]
                            sum += env * (sin(twoPi * f * nt) + 0.16 * sin(twoPi * f * 2.0 * nt) * exp(-nt * 1.5))
                        }
                    }
                    sum * 0.24
                }

                SoundTrack.GENTLE_HARP -> {
                    val stepLen = 1.15
                    val noteIdx = ((t / stepLen).toInt()) % harpNotes.size
                    val nt = t % stepLen
                    val env = (nt / 0.015).coerceIn(0.0, 1.0) * exp(-nt * 1.75)
                    val f = harpNotes[noteIdx]
                    val tone = sin(twoPi * f * nt) + 0.22 * sin(twoPi * f * 2.0 * nt) * exp(-nt * 3.0)
                    tone * env * 0.34
                }
            }

            return value.toFloat()
        }
    }
}
