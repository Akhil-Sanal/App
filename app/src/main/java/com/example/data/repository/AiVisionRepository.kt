package com.example.data.repository

import com.example.data.model.VisionAnalysisRequest
import com.example.data.model.VisionAnalysisResult

/**
 * Single boundary for AI vision analysis calls.
 * Backed by [FirebaseAiVisionRepository] via Firebase AI Logic.
 */
interface AiVisionRepository {
    val isLiveAiConnected: Boolean
    suspend fun analyzeFrame(request: VisionAnalysisRequest): VisionAnalysisResult
}
