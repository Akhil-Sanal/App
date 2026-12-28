package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * Manages on-device TextToSpeech playback for hands-free camera feedback.
 */
class VoiceFeedbackManager(context: Context) : TextToSpeech.OnInitListener {
    private var engine: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var ready = false

    private val _speaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _speaking.asStateFlow()

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) return
        val instance = engine ?: return
        instance.language = Locale.getDefault()
        instance.setSpeechRate(1.0f)
        instance.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
                override fun onStart(id: String?) {
                    _speaking.value = true
                }

                override fun onDone(id: String?) {
                    _speaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    _speaking.value = false
                }

                override fun onStop(id: String?, interrupted: Boolean) {
                    _speaking.value = false
                }
            },
        )
        ready = true
    }

    fun speak(message: String) {
        if (!ready || message.isBlank()) return
        engine?.speak(message, TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        engine?.stop()
        _speaking.value = false
    }

    fun release() {
        stop()
        engine?.shutdown()
        engine = null
        ready = false
    }
}
