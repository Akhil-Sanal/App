package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SpeechInputManager
import com.example.audio.SpeechInputState
import com.example.audio.VoiceFeedbackManager
import com.example.camera.FrameProcessor
import com.example.data.model.AppDestination
import com.example.data.model.CaptureEntry
import com.example.data.model.FrameTelemetry
import com.example.data.model.ResponseDetailLevel
import com.example.data.model.SightlinePreferences
import com.example.data.model.VisionAnalysisRequest
import com.example.data.model.VisionAnalysisResult
import com.example.data.model.VisionMode
import com.example.data.preferences.PreferencesRepository
import com.example.data.repository.AiVisionRepository
import com.example.data.repository.FirebaseAiVisionRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class SightlineUiState(
    val destination: AppDestination = AppDestination.LIVE,
    val selectedMode: VisionMode = VisionMode.DESCRIBE,
    val isAutoWatching: Boolean = false,
    val autoWatchSecondsRemaining: Int = 5,
    val isAnalyzing: Boolean = false,
    val useFrontCamera: Boolean = false,
    val flashEnabled: Boolean = false,
    val hasFlashUnit: Boolean = false,
    val importedBitmap: Bitmap? = null,
    val latestTelemetry: FrameTelemetry? = null,
    val promptInput: String = "",
    val latestResult: VisionAnalysisResult? = null,
    val captures: List<CaptureEntry> = emptyList(),
    val errorMessage: String? = null,
    val isAppCheckError: Boolean = false,
    val showDebugTokenDialog: Boolean = false,
    val isSpeaking: Boolean = false,
    val speechState: SpeechInputState = SpeechInputState(),
    val preferences: SightlinePreferences = SightlinePreferences(),
    val isLiveAiConnected: Boolean = false,
    val showFirebaseNoticeDialog: Boolean = false,
    val pulseToken: Int = 0,
)

class SightlineViewModel(application: Application) : AndroidViewModel(application) {
    private val aiRepository: AiVisionRepository = FirebaseAiVisionRepository()
    private val preferencesRepository = PreferencesRepository(application)
    private val voiceFeedback = VoiceFeedbackManager(application)
    private val speechInput = SpeechInputManager(application) { transcript ->
        _uiState.update { it.copy(promptInput = transcript) }
        analyzeCurrentFrame(customPrompt = transcript, isAutoMonitor = false)
    }

    private var frameProvider: (() -> Bitmap?)? = null
    private var autoWatchJob: Job? = null
    private var initializedCameraDefault = false

    private val _uiState = MutableStateFlow(
        SightlineUiState(isLiveAiConnected = aiRepository.isLiveAiConnected),
    )
    val uiState: StateFlow<SightlineUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            preferencesRepository.preferences.collect { prefs ->
                _uiState.update { current ->
                    val startFront = if (!initializedCameraDefault) {
                        initializedCameraDefault = true
                        prefs.defaultFrontCamera
                    } else {
                        current.useFrontCamera
                    }
                    current.copy(
                        preferences = prefs,
                        useFrontCamera = startFront,
                        autoWatchSecondsRemaining = if (current.isAutoWatching) {
                            current.autoWatchSecondsRemaining
                        } else {
                            prefs.autoWatchIntervalSeconds
                        },
                    )
                }
            }
        }

        viewModelScope.launch {
            voiceFeedback.isSpeaking.collect { speaking ->
                _uiState.update { it.copy(isSpeaking = speaking) }
            }
        }

        viewModelScope.launch {
            speechInput.state.collect { speechState ->
                _uiState.update { it.copy(speechState = speechState) }
            }
        }
    }

    fun registerFrameProvider(provider: () -> Bitmap?) {
        frameProvider = provider
    }

    fun selectDestination(destination: AppDestination) {
        _uiState.update { it.copy(destination = destination) }
    }

    fun selectMode(mode: VisionMode) {
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun updatePromptInput(value: String) {
        _uiState.update { it.copy(promptInput = value) }
    }

    fun toggleCameraLens() {
        _uiState.update {
            val nextFront = !it.useFrontCamera
            it.copy(
                useFrontCamera = nextFront,
                flashEnabled = if (nextFront) false else it.flashEnabled,
            )
        }
    }

    fun toggleFlash() {
        _uiState.update {
            if (!it.hasFlashUnit || it.useFrontCamera) it else it.copy(flashEnabled = !it.flashEnabled)
        }
    }

    fun updateFlashAvailability(available: Boolean) {
        _uiState.update {
            it.copy(
                hasFlashUnit = available,
                flashEnabled = if (available) it.flashEnabled else false,
            )
        }
    }

    fun toggleAutoWatch() {
        if (_uiState.value.isAutoWatching) {
            stopAutoWatch()
        } else {
            startAutoWatch()
        }
    }

    private fun startAutoWatch() {
        autoWatchJob?.cancel()
        val interval = _uiState.value.preferences.autoWatchIntervalSeconds.coerceIn(3, 15)
        _uiState.update {
            it.copy(
                isAutoWatching = true,
                autoWatchSecondsRemaining = interval,
                errorMessage = null,
                isAppCheckError = false,
            )
        }
        autoWatchJob = viewModelScope.launch {
            // Trigger first capture immediately for responsive feedback
            analyzeCurrentFrame(customPrompt = null, isAutoMonitor = true)
            while (isActive && _uiState.value.isAutoWatching) {
                val total = _uiState.value.preferences.autoWatchIntervalSeconds.coerceIn(3, 15)
                for (remaining in total downTo 1) {
                    if (!isActive || !_uiState.value.isAutoWatching) return@launch
                    _uiState.update { it.copy(autoWatchSecondsRemaining = remaining) }
                    delay(1000L)
                }
                if (isActive && _uiState.value.isAutoWatching && !_uiState.value.isAnalyzing) {
                    analyzeCurrentFrame(customPrompt = null, isAutoMonitor = true)
                }
            }
        }
    }

    fun stopAutoWatch() {
        autoWatchJob?.cancel()
        autoWatchJob = null
        _uiState.update {
            it.copy(
                isAutoWatching = false,
                autoWatchSecondsRemaining = it.preferences.autoWatchIntervalSeconds,
            )
        }
    }

    fun importPhoto(uri: Uri) {
        viewModelScope.launch {
            stopAutoWatch()
            val bitmap = withContext(Dispatchers.IO) {
                FrameProcessor.decodeFromUri(getApplication(), uri)
            }
            if (bitmap == null) {
                _uiState.update { it.copy(errorMessage = "Could not load selected photo.") }
                return@launch
            }
            val telemetry = withContext(Dispatchers.Default) {
                FrameProcessor.computeTelemetry(bitmap)
            }
            _uiState.update {
                it.copy(
                    importedBitmap = bitmap,
                    latestTelemetry = telemetry,
                    errorMessage = null,
                    destination = AppDestination.LIVE,
                )
            }
            analyzeCurrentFrame(customPrompt = null, isAutoMonitor = false)
        }
    }

    fun clearImportedPhoto() {
        _uiState.update { it.copy(importedBitmap = null, latestTelemetry = null) }
    }

    fun analyzeCurrentFrame(customPrompt: String? = null, isAutoMonitor: Boolean = false) {
        val current = _uiState.value
        if (current.isAnalyzing) return

        val mode = current.selectedMode
        val prompt = (customPrompt ?: current.promptInput).trim().ifEmpty { mode.defaultPrompt }
        val capturedBitmap = current.importedBitmap ?: frameProvider?.invoke()

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isAnalyzing = true,
                    errorMessage = null,
                    isAppCheckError = false,
                    pulseToken = it.pulseToken + 1,
                )
            }
            try {
                val scaled = capturedBitmap?.let { bmp ->
                    withContext(Dispatchers.Default) { FrameProcessor.scaleDown(bmp) }
                }
                val telemetry = scaled?.let { bmp ->
                    withContext(Dispatchers.Default) { FrameProcessor.computeTelemetry(bmp) }
                }
                val thumb = scaled?.let { bmp ->
                    withContext(Dispatchers.Default) { FrameProcessor.makeThumbnail(bmp) }
                }

                val result = aiRepository.analyzeFrame(
                    VisionAnalysisRequest(
                        bitmap = scaled,
                        telemetry = telemetry,
                        prompt = prompt,
                        mode = mode,
                        detailLevel = _uiState.value.preferences.detailLevel,
                        isAutoMonitor = isAutoMonitor,
                    ),
                )

                val entry = CaptureEntry(
                    id = UUID.randomUUID().toString(),
                    timestampMs = System.currentTimeMillis(),
                    mode = mode,
                    prompt = prompt,
                    headline = result.headline,
                    responseText = result.summary,
                    guidanceSteps = result.guidanceSteps,
                    thumbnail = thumb,
                    telemetryLabel = telemetry?.label,
                    isSamplePlaceholder = result.isSamplePlaceholder,
                    isAutoMonitor = isAutoMonitor,
                )

                _uiState.update { state ->
                    state.copy(
                        isAnalyzing = false,
                        latestTelemetry = telemetry ?: state.latestTelemetry,
                        latestResult = result,
                        captures = (listOf(entry) + state.captures).take(40),
                        promptInput = if (!isAutoMonitor) "" else state.promptInput,
                    )
                }

                if (_uiState.value.preferences.speakResponses) {
                    voiceFeedback.speak(result.summary)
                }
            } catch (e: CancellationException) {
                _uiState.update { it.copy(isAnalyzing = false) }
                throw e
            } catch (e: Exception) {
                val raw = e.localizedMessage.orEmpty()
                val isAppCheckError =
                    raw.contains("app check", ignoreCase = true) ||
                        raw.contains("appcheck", ignoreCase = true) ||
                        (raw.contains("token", ignoreCase = true) && raw.contains("invalid", ignoreCase = true)) ||
                        (raw.contains("403") && (raw.contains("attest", ignoreCase = true) ||
                            raw.contains("recaptcha", ignoreCase = true) ||
                            raw.contains("token", ignoreCase = true)))
                if (isAppCheckError && _uiState.value.isAutoWatching) {
                    stopAutoWatch()
                }
                val friendly = if (isAppCheckError) {
                    val provider = com.example.firebase.AppCheckStatus.activeProvider
                    "App Check failed [$provider]. ${raw.ifBlank { "Firebase rejected attestation for this build." }}"
                } else {
                    raw.ifBlank { "Frame analysis failed." }
                }
                _uiState.update {
                    it.copy(
                        isAnalyzing = false,
                        errorMessage = friendly,
                        isAppCheckError = isAppCheckError,
                    )
                }
            }
        }
    }

    fun startVoiceQuestion() {
        stopSpeaking()
        speechInput.startListening()
    }

    fun stopVoiceQuestion() {
        speechInput.stopListening()
    }

    fun clearSpeechError() {
        speechInput.clearError()
    }

    fun speakText(text: String) {
        voiceFeedback.speak(text)
    }

    fun stopSpeaking() {
        voiceFeedback.stop()
    }

    fun removeCapture(id: String) {
        _uiState.update { it.copy(captures = it.captures.filterNot { entry -> entry.id == id }) }
    }

    fun clearAllCaptures() {
        _uiState.update { it.copy(captures = emptyList()) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, isAppCheckError = false) }
    }

    fun setShowDebugTokenDialog(show: Boolean) {
        _uiState.update { it.copy(showDebugTokenDialog = show) }
    }

    fun setShowFirebaseNoticeDialog(show: Boolean) {
        _uiState.update { it.copy(showFirebaseNoticeDialog = show) }
    }

    fun setAutoWatchInterval(seconds: Int) {
        viewModelScope.launch { preferencesRepository.setAutoWatchInterval(seconds) }
    }

    fun setSpeakResponses(enabled: Boolean) {
        if (!enabled) voiceFeedback.stop()
        viewModelScope.launch { preferencesRepository.setSpeakResponses(enabled) }
    }

    fun setShowReticle(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowReticle(enabled) }
    }

    fun setEnableHaptics(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setEnableHaptics(enabled) }
    }

    fun setDefaultFrontCamera(useFront: Boolean) {
        viewModelScope.launch { preferencesRepository.setDefaultFrontCamera(useFront) }
    }

    fun setDetailLevel(level: ResponseDetailLevel) {
        viewModelScope.launch { preferencesRepository.setDetailLevel(level) }
    }

    override fun onCleared() {
        super.onCleared()
        stopAutoWatch()
        voiceFeedback.release()
        speechInput.release()
    }
}
