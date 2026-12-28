package com.example.data.repository

import android.util.Log
import com.example.data.model.ResponseDetailLevel
import com.example.data.model.VisionAnalysisRequest
import com.example.data.model.VisionAnalysisResult
import com.example.data.model.VisionMode
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiVisionRepo"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val visionResponseSchema = Schema.obj(
    properties = mapOf(
        "headline" to Schema.string(
            description = "Short 2 to 5 word title summarizing what is in view.",
        ),
        "summary" to Schema.string(
            description = "Clear, helpful natural-language answer suitable to be read aloud.",
        ),
        "steps" to Schema.array(
            items = Schema.string(description = "One short actionable tip or step."),
            description = "1 to 4 practical next steps, tips, or key observations.",
        ),
    ),
)

private val sharedSystemInstruction: Content = content {
    text(
        "You are Sightline, a real-time camera vision assistant. " +
            "Inspect the provided camera frame carefully and help the user understand, read, identify, translate, or act on what is visible. " +
            "Be direct, grounded strictly in what you actually see in the frame, and mention uncertainty or blur when lighting/focus makes details unclear. " +
            "Write responses naturally so they sound crisp when spoken aloud via Text-to-Speech.",
    )
}

class FirebaseAiVisionRepository : AiVisionRepository {
    override val isLiveAiConnected: Boolean = true

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = visionResponseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = buildConfig(level),
            systemInstruction = sharedSystemInstruction,
        )

    private val primaryModel: GenerativeModel by lazy {
        // gemini-4-hydrogen defaults to HIGH and rejects MINIMAL with HTTP 400; LOW keeps latency snappy.
        createModel(PRIMARY_MODEL_NAME, ThinkingLevel.LOW)
    }

    private val fallbackModel: GenerativeModel by lazy {
        createModel(FALLBACK_MODEL_NAME, ThinkingLevel.MINIMAL)
    }

    override suspend fun analyzeFrame(request: VisionAnalysisRequest): VisionAnalysisResult {
        val frameBitmap = request.bitmap
            ?: throw IllegalStateException("No camera frame was available to analyze. Point your camera or import a photo and try again.")

        val modeDirective = when (request.mode) {
            VisionMode.DESCRIBE -> "Mode: Describe Scene. Give a helpful overview of what is visible and anything important."
            VisionMode.READ_TEXT -> "Mode: Read Text. Transcribe visible text, labels, menus, or signs accurately."
            VisionMode.GUIDE -> "Mode: Fix & Guide. Walk the user through practical step-by-step help based on what is visible."
            VisionMode.IDENTIFY -> "Mode: Identify. Name the primary object, plant, tool, food, or product visible."
            VisionMode.TRANSLATE -> "Mode: Translate. Detect and translate visible non-English text into clear English."
        }
        val lengthDirective = if (request.detailLevel == ResponseDetailLevel.CONCISE) {
            "Keep summary to 1-2 crisp sentences and include at most 2 short steps."
        } else {
            "Give a thorough, clear explanation and include up to 4 actionable steps."
        }
        val watchDirective = if (request.isAutoMonitor) {
            "This is a periodic live auto-watch frame. Highlight what is currently in view briefly."
        } else {
            ""
        }
        val telemetryContext = request.telemetry?.let {
            "Frame telemetry: ${it.width}x${it.height}, ${it.brightnessPercent}% luminance (${it.toneDescription} tone)."
        }.orEmpty()

        val promptContent = content {
            image(frameBitmap)
            text(
                listOf(
                    modeDirective,
                    lengthDirective,
                    watchDirective,
                    telemetryContext,
                    "User question: ${request.prompt}",
                ).filter { it.isNotBlank() }.joinToString("\n"),
            )
        }

        val rawJson = try {
            runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini vision call timed out after fallback attempt", e)
            throw IllegalStateException("Gemini timed out while analyzing the frame. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini vision call failed", e)
            throw e
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }

        val json = JSONObject(rawJson)
        val headline = json.optString("headline").ifBlank { "Live observation" }
        val summary = json.optString("summary").ifBlank {
            throw IllegalStateException("Gemini returned an incomplete response.")
        }
        val stepsArray = json.optJSONArray("steps")
        val steps = if (stepsArray != null) {
            (0 until stepsArray.length())
                .mapNotNull { idx -> stepsArray.optString(idx).takeIf { it.isNotBlank() } }
        } else {
            emptyList()
        }

        return VisionAnalysisResult(
            headline = headline,
            summary = summary,
            guidanceSteps = steps,
            isSamplePlaceholder = false,
            noticeText = "",
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over to $FALLBACK_MODEL_NAME", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; failing over to $FALLBACK_MODEL_NAME", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
