package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.theme.DeepSapphire
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkOnCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.ObsidianDeep
import kotlin.math.min

@Composable
fun CameraPermissionScreen(
    permissionDeniedPreviously: Boolean,
    showFirebaseNotice: Boolean,
    onRequestPermission: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickPhoto: () -> Unit,
    onShowFirebaseNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize().background(ObsidianDeep)) {
        OpticalLensBackdrop(modifier = Modifier.fillMaxSize())

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to ObsidianDeep.copy(alpha = 0.65f),
                        0.45f to Color.Transparent,
                        0.76f to ObsidianCanvas.copy(alpha = 0.90f),
                        1f to ObsidianCanvas,
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .widthIn(max = 540.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(ElectricCyan, RoundedCornerShape(3.dp)),
                    )
                    Text(
                        text = stringResource(R.string.onboarding_eyebrow),
                        style = MaterialTheme.typography.labelMedium,
                        color = ElectricCyan,
                    )
                }

                if (showFirebaseNotice) {
                    FirebaseNoticeBanner(onClick = onShowFirebaseNotice)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = stringResource(R.string.onboarding_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = if (permissionDeniedPreviously) {
                        stringResource(R.string.onboarding_permission_rationale)
                    } else {
                        stringResource(R.string.onboarding_subtitle)
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))

                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("enable_camera_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = InkOnCyan,
                    ),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Videocam,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.onboarding_enable_camera),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                OutlinedButton(
                    onClick = onPickPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("onboarding_pick_photo_button"),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.onboarding_pick_photo),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }

                if (permissionDeniedPreviously) {
                    TextButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .height(48.dp)
                            .testTag("open_settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.onboarding_open_settings))
                    }
                }
            }
        }
    }
}

@Composable
private fun OpticalLensBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "lens_pulse")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width * 0.5f, size.height * 0.36f)
        val unit = min(size.width, size.height)

        // Deep cyan-sapphire ambient optical glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    ElectricCyan.copy(alpha = 0.26f),
                    DeepSapphire.copy(alpha = 0.14f),
                    Color.Transparent,
                ),
                center = center,
                radius = unit * 0.62f * pulse,
            ),
            radius = unit * 0.62f * pulse,
            center = center,
        )

        // Concentric lens barrel rings
        val ringSpecs = listOf(
            0.39f to Color.White.copy(alpha = 0.08f),
            0.31f to ElectricCyan.copy(alpha = 0.24f),
            0.24f to DeepSapphire.copy(alpha = 0.42f),
            0.18f to ElectricCyan.copy(alpha = 0.55f),
            0.11f to Color.White.copy(alpha = 0.18f),
        )
        ringSpecs.forEach { (factor, color) ->
            drawCircle(
                color = color,
                radius = unit * factor,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        // Curved optical coating highlights
        val arcRadius = unit * 0.275f
        drawArc(
            color = ElectricCyan.copy(alpha = 0.65f),
            startAngle = -55f,
            sweepAngle = 72f,
            useCenter = false,
            topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
            size = Size(arcRadius * 2f, arcRadius * 2f),
            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
        )
        drawArc(
            color = DeepSapphire.copy(alpha = 0.55f),
            startAngle = 125f,
            sweepAngle = 68f,
            useCenter = false,
            topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
            size = Size(arcRadius * 2f, arcRadius * 2f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
        )

        // Luminous four-point center spark
        val rOuter = unit * 0.075f * pulse
        val rInner = rOuter * 0.28f
        val star = Path().apply {
            moveTo(center.x, center.y - rOuter)
            lineTo(center.x + rInner, center.y - rInner)
            lineTo(center.x + rOuter, center.y)
            lineTo(center.x + rInner, center.y + rInner)
            lineTo(center.x, center.y + rOuter)
            lineTo(center.x - rInner, center.y + rInner)
            lineTo(center.x - rOuter, center.y)
            lineTo(center.x - rInner, center.y - rInner)
            close()
        }
        drawPath(path = star, color = Color(0xFFF2F6FC))

        // Corner framing brackets
        val bw = unit * 0.68f
        val left = center.x - bw / 2f
        val right = center.x + bw / 2f
        val top = center.y - bw / 2f
        val bottom = center.y + bw / 2f
        val len = 26.dp.toPx()
        val stroke = 2.5.dp.toPx()
        val bracketColor = ElectricCyan.copy(alpha = 0.7f)
        drawLine(bracketColor, Offset(left, top), Offset(left + len, top), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(left, top), Offset(left, top + len), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(right, top), Offset(right - len, top), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(right, top), Offset(right, top + len), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(left, bottom), Offset(left + len, bottom), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(left, bottom), Offset(left, bottom - len), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(right, bottom), Offset(right - len, bottom), stroke, StrokeCap.Round)
        drawLine(bracketColor, Offset(right, bottom), Offset(right, bottom - len), stroke, StrokeCap.Round)
    }
}
