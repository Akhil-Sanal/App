package com.example.ui.components

import android.graphics.Bitmap
import android.util.Log
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.ObsidianDeep

private const val CAMERA_TAG = "CameraViewfinder"

@Composable
fun CameraViewfinder(
    useFrontCamera: Boolean,
    flashEnabled: Boolean,
    importedBitmap: Bitmap?,
    showReticle: Boolean,
    isAnalyzing: Boolean,
    isAutoWatching: Boolean,
    onFlashAvailabilityChanged: (Boolean) -> Unit,
    onRegisterFrameProvider: (() -> Bitmap?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    Box(modifier = modifier.background(ObsidianDeep)) {
        if (importedBitmap != null) {
            Image(
                bitmap = importedBitmap.asImageBitmap(),
                contentDescription = "Selected photo for analysis",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            DisposableEffect(Unit) {
                onRegisterFrameProvider { importedBitmap }
                onDispose { }
            }
        } else {
            val previewView = remember {
                PreviewView(context).apply {
                    implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                }
            }

            DisposableEffect(previewView) {
                onRegisterFrameProvider { previewView.bitmap }
                onDispose { onRegisterFrameProvider { null } }
            }

            LaunchedEffect(useFrontCamera, lifecycleOwner) {
                val future = ProcessCameraProvider.getInstance(context)
                future.addListener(
                    {
                        runCatching {
                            val provider = future.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val selector = if (useFrontCamera) {
                                CameraSelector.DEFAULT_FRONT_CAMERA
                            } else {
                                CameraSelector.DEFAULT_BACK_CAMERA
                            }
                            provider.unbindAll()
                            val camera = provider.bindToLifecycle(
                                lifecycleOwner,
                                selector,
                                preview,
                            )
                            boundCamera = camera
                            onFlashAvailabilityChanged(camera.cameraInfo.hasFlashUnit())
                        }.onFailure { error ->
                            Log.e(CAMERA_TAG, "Failed to bind CameraX preview", error)
                            onFlashAvailabilityChanged(false)
                        }
                    },
                    ContextCompat.getMainExecutor(context),
                )
            }

            LaunchedEffect(flashEnabled, boundCamera) {
                boundCamera?.let { camera ->
                    if (camera.cameraInfo.hasFlashUnit()) {
                        runCatching {
                            camera.cameraControl.enableTorch(flashEnabled)
                        }.onFailure { error ->
                            Log.w(CAMERA_TAG, "Failed to toggle torch", error)
                        }
                    }
                }
            }

            AndroidView(
                factory = { previewView },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle optical vignette for overlay readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianDeep.copy(alpha = 0.72f),
                        0.22f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to ObsidianDeep.copy(alpha = 0.92f),
                    ),
                ),
        )

        if (showReticle || isAnalyzing || isAutoWatching) {
            OpticalReticleOverlay(
                showGuides = showReticle,
                isAnalyzing = isAnalyzing,
                isAutoWatching = isAutoWatching,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun OpticalReticleOverlay(
    showGuides: Boolean,
    isAnalyzing: Boolean,
    isAutoWatching: Boolean,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "reticle_scan")
    val scanFraction by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "scan_line",
    )
    val accent = when {
        isAnalyzing -> ElectricCyan
        isAutoWatching -> EmeraldLive
        else -> ElectricCyan.copy(alpha = 0.7f)
    }

    Canvas(modifier = modifier) {
        val left = size.width * 0.10f
        val right = size.width * 0.90f
        val top = size.height * 0.21f
        val bottom = size.height * 0.54f
        val bracketLen = 28.dp.toPx()
        val strokeWidth = if (isAnalyzing || isAutoWatching) 2.5.dp.toPx() else 1.8.dp.toPx()

        if (showGuides) {
            val gridColor = Color.White.copy(alpha = 0.10f)
            val thirdX1 = left + (right - left) / 3f
            val thirdX2 = left + 2f * (right - left) / 3f
            val thirdY1 = top + (bottom - top) / 3f
            val thirdY2 = top + 2f * (bottom - top) / 3f
            drawLine(gridColor, Offset(thirdX1, top), Offset(thirdX1, bottom), strokeWidth = 1f)
            drawLine(gridColor, Offset(thirdX2, top), Offset(thirdX2, bottom), strokeWidth = 1f)
            drawLine(gridColor, Offset(left, thirdY1), Offset(right, thirdY1), strokeWidth = 1f)
            drawLine(gridColor, Offset(left, thirdY2), Offset(right, thirdY2), strokeWidth = 1f)

            // Center crosshair ticks
            val cx = (left + right) / 2f
            val cy = (top + bottom) / 2f
            val tick = 9.dp.toPx()
            drawLine(accent.copy(alpha = 0.55f), Offset(cx - tick, cy), Offset(cx + tick, cy), strokeWidth = 1.5f)
            drawLine(accent.copy(alpha = 0.55f), Offset(cx, cy - tick), Offset(cx, cy + tick), strokeWidth = 1.5f)
        }

        // Top-left corner bracket
        drawLine(accent, Offset(left, top), Offset(left + bracketLen, top), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left, top), Offset(left, top + bracketLen), strokeWidth, StrokeCap.Round)
        // Top-right corner bracket
        drawLine(accent, Offset(right, top), Offset(right - bracketLen, top), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(right, top), Offset(right, top + bracketLen), strokeWidth, StrokeCap.Round)
        // Bottom-left corner bracket
        drawLine(accent, Offset(left, bottom), Offset(left + bracketLen, bottom), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(left, bottom), Offset(left, bottom - bracketLen), strokeWidth, StrokeCap.Round)
        // Bottom-right corner bracket
        drawLine(accent, Offset(right, bottom), Offset(right - bracketLen, bottom), strokeWidth, StrokeCap.Round)
        drawLine(accent, Offset(right, bottom), Offset(right, bottom - bracketLen), strokeWidth, StrokeCap.Round)

        if (isAnalyzing) {
            val scanY = top + (bottom - top) * scanFraction
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, ElectricCyan, Color.Transparent),
                    startX = left,
                    endX = right,
                ),
                start = Offset(left, scanY),
                end = Offset(right, scanY),
                strokeWidth = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}
