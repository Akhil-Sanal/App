package com.example.audio

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class SpeechInputState(
    val isAvailable: Boolean = false,
    val isListening: Boolean = false,
    val partialText: String = "",
    val errorText: String? = null,
)

class SpeechInputManager(
    context: Context,
    private val onFinalTranscript: (String) -> Unit,
) {
    private val appContext = context.applicationContext
    private val recognizer: SpeechRecognizer? =
        runCatching {
            if (SpeechRecognizer.isRecognitionAvailable(appContext)) {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            } else {
                null
            }
        }.getOrNull()

    private val _state = MutableStateFlow(
        SpeechInputState(isAvailable = recognizer != null),
    )
    val state: StateFlow<SpeechInputState> = _state.asStateFlow()

    init {
        recognizer?.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    _state.value = _state.value.copy(
                        isListening = true,
                        partialText = "",
                        errorText = null,
                    )
                }

                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() {
                    _state.value = _state.value.copy(isListening = false)
                }

                override fun onError(error: Int) {
                    val hint = when (error) {
                        SpeechRecognizer.ERROR_NO_MATCH -> "No speech heard. Try again."
                        SpeechRecognizer.ERROR_AUDIO -> "Microphone input error."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                        -> "Voice recognition needs a connection."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission required."
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out."
                        else -> "Could not recognize speech."
                    }
                    _state.value = _state.value.copy(
                        isListening = false,
                        errorText = hint,
                    )
                }

                override fun onResults(results: Bundle?) {
                    val phrase = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        ?.trim()
                        .orEmpty()
                    _state.value = _state.value.copy(
                        isListening = false,
                        partialText = "",
                        errorText = null,
                    )
                    if (phrase.isNotEmpty()) {
                        onFinalTranscript(phrase)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                        .orEmpty()
                    _state.value = _state.value.copy(partialText = partial)
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            },
        )
    }

    fun startListening() {
        val instance = recognizer
        if (instance == null) {
            _state.value = _state.value.copy(
                errorText = "Voice recognition is unavailable on this device.",
            )
            return
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        _state.value = _state.value.copy(isListening = true, errorText = null, partialText = "")
        runCatching {
            instance.startListening(intent)
        }.onFailure {
            _state.value = _state.value.copy(
                isListening = false,
                errorText = "Could not start voice recognition.",
            )
        }
    }

    fun stopListening() {
        recognizer?.stopListening()
        _state.value = _state.value.copy(isListening = false)
    }

    fun clearError() {
        _state.value = _state.value.copy(errorText = null)
    }

    fun release() {
        recognizer?.destroy()
    }
}
