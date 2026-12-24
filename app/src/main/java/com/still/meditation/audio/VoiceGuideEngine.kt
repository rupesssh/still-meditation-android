package com.still.meditation.audio

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.still.meditation.model.GuideVoice
import java.util.Locale
import java.util.UUID

/**
 * Offline Android TextToSpeech guidance engine with automatic ducking callbacks.
 */
class VoiceGuideEngine(
    context: Context,
    private val onSpeakingChanged: (Boolean) -> Unit
) {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = (status == TextToSpeech.SUCCESS)
            if (ready) {
                tts?.language = Locale.ENGLISH
                tts?.setSpeechRate(0.84f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        onSpeakingChanged(true)
                    }

                    override fun onDone(utteranceId: String?) {
                        onSpeakingChanged(false)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        onSpeakingChanged(false)
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        onSpeakingChanged(false)
                    }
                })
            }
        }
    }

    fun speak(
        text: String,
        voice: GuideVoice,
        volumePercent: Int,
        muted: Boolean
    ): Boolean {
        if (muted || volumePercent <= 0 || !ready) return false
        val engine = tts ?: return false

        // Select best matching English voice heuristically
        runCatching {
            val englishVoices = engine.voices?.filter {
                it.locale?.language.equals("en", ignoreCase = true)
            }.orEmpty()

            if (englishVoices.isNotEmpty()) {
                val chosen = englishVoices.firstOrNull { v ->
                    val name = v.name.lowercase(Locale.US)
                    if (voice == GuideVoice.FEMALE) {
                        name.contains("female") || name.contains("sfg") ||
                            name.contains("tpd") || name.contains("en-us-x-sfg") ||
                            name.contains("en-gb-x-gba")
                    } else {
                        name.contains("male") || name.contains("tpf") ||
                            name.contains("iom") || name.contains("en-us-x-iom") ||
                            name.contains("en-gb-x-gbb")
                    }
                } ?: englishVoices.first()
                engine.voice = chosen
            }
            engine.setPitch(if (voice == GuideVoice.FEMALE) 1.05f else 0.88f)
            engine.setSpeechRate(0.84f)
        }

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, (volumePercent / 100f).coerceIn(0.05f, 1f))
        }
        val utteranceId = UUID.randomUUID().toString()
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        return result == TextToSpeech.SUCCESS
    }

    fun stop() {
        runCatching { tts?.stop() }
        onSpeakingChanged(false)
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
        ready = false
    }
}
