package com.example.data.model

import android.graphics.Bitmap
import androidx.annotation.StringRes
import com.example.R

enum class VisionMode(
    @StringRes val labelRes: Int,
    val defaultPrompt: String,
    val shortHint: String,
) {
    DESCRIBE(
        labelRes = R.string.mode_describe,
        defaultPrompt = "Describe what is currently in view and point out anything notable.",
        shortHint = "Scene overview",
    ),
    READ_TEXT(
        labelRes = R.string.mode_read_text,
        defaultPrompt = "Read and summarize any visible text, labels, or signs clearly.",
        shortHint = "OCR & labels",
    ),
    GUIDE(
        labelRes = R.string.mode_guide,
        defaultPrompt = "Give step-by-step guidance to help me interact with or fix what you see.",
        shortHint = "Step-by-step help",
    ),
    IDENTIFY(
        labelRes = R.string.mode_identify,
        defaultPrompt = "Identify the main object, brand, plant, tool, or item in the center.",
        shortHint = "Object lookup",
    ),
    TRANSLATE(
        labelRes = R.string.mode_translate,
        defaultPrompt = "Translate any foreign text visible in the camera frame into English.",
        shortHint = "Live translate",
    ),
}

enum class ResponseDetailLevel(@StringRes val labelRes: Int) {
    CONCISE(R.string.detail_concise),
    DETAILED(R.string.detail_detailed),
}

enum class AppDestination {
    LIVE,
    CAPTURES,
    CONTROLS,
}

data class FrameTelemetry(
    val width: Int,
    val height: Int,
    val brightnessPercent: Int,
    val toneDescription: String,
    val isLowLight: Boolean,
) {
    val label: String
        get() = "${width}x${height} · ${brightnessPercent}% lum"
}

data class VisionAnalysisRequest(
    val bitmap: Bitmap?,
    val telemetry: FrameTelemetry?,
    val prompt: String,
    val mode: VisionMode,
    val detailLevel: ResponseDetailLevel,
    val isAutoMonitor: Boolean,
)

data class VisionAnalysisResult(
    val headline: String,
    val summary: String,
    val guidanceSteps: List<String>,
    val isSamplePlaceholder: Boolean,
    val noticeText: String,
)

data class CaptureEntry(
    val id: String,
    val timestampMs: Long,
    val mode: VisionMode,
    val prompt: String,
    val headline: String,
    val responseText: String,
    val guidanceSteps: List<String>,
    val thumbnail: Bitmap?,
    val telemetryLabel: String?,
    val isSamplePlaceholder: Boolean,
    val isAutoMonitor: Boolean,
)

data class SightlinePreferences(
    val autoWatchIntervalSeconds: Int = 5,
    val speakResponses: Boolean = true,
    val showReticle: Boolean = true,
    val enableHaptics: Boolean = true,
    val defaultFrontCamera: Boolean = false,
    val detailLevel: ResponseDetailLevel = ResponseDetailLevel.CONCISE,
)
