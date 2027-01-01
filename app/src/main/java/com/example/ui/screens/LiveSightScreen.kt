package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.FlipCameraAndroid
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.VisionAnalysisResult
import com.example.data.model.VisionMode
import com.example.ui.SightlineUiState
import com.example.ui.components.CameraViewfinder
import com.example.ui.components.FirebaseNoticeBanner
import com.example.ui.components.SamplePillBadge
import com.example.ui.components.icon
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.EmeraldLive
import com.example.ui.theme.EmeraldLiveDim
import com.example.ui.theme.GlassOverlayCard
import com.example.ui.theme.GlassOverlayDark
import com.example.ui.theme.InkOnCyan
import com.example.ui.theme.SlateBorder

@Composable
fun LiveSightScreen(
    uiState: SightlineUiState,
    contentPadding: PaddingValues,
    onRegisterFrameProvider: (() -> Bitmap?) -> Unit,
    onFlashAvailabilityChanged: (Boolean) -> Unit,
    onToggleFlash: () -> Unit,
    onToggleCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onClearImportedPhoto: () -> Unit,
    onToggleSpeakReplies: () -> Unit,
    onSelectMode: (VisionMode) -> Unit,
    onToggleAutoWatch: () -> Unit,
    onAnalyzeNow: () -> Unit,
    onPromptChanged: (String) -> Unit,
    onSendPrompt: () -> Unit,
    onToggleVoiceInput: () -> Unit,
    onSpeakResult: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onClearError: () -> Unit,
    onOpenTokenDialog: () -> Unit,
    onShowFirebaseNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val clipboard = LocalClipboardManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var expandSteps by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-bleed live camera feed or imported gallery photo
        CameraViewfinder(
            useFrontCamera = uiState.useFrontCamera,
            flashEnabled = uiState.flashEnabled,
            importedBitmap = uiState.importedBitmap,
            showReticle = uiState.preferences.showReticle,
            isAnalyzing = uiState.isAnalyzing,
            isAutoWatching = uiState.isAutoWatching,
            onFlashAvailabilityChanged = onFlashAvailabilityChanged,
            onRegisterFrameProvider = onRegisterFrameProvider,
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar + notice banner
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TopViewfinderBar(
                    isAutoWatching = uiState.isAutoWatching,
                    countdownSec = uiState.autoWatchSecondsRemaining,
                    isPhotoMode = uiState.importedBitmap != null,
                    hasFlash = uiState.hasFlashUnit && !uiState.useFrontCamera && uiState.importedBitmap == null,
                    flashEnabled = uiState.flashEnabled,
                    speakEnabled = uiState.preferences.speakResponses,
                    onToggleFlash = onToggleFlash,
                    onToggleCamera = onToggleCamera,
                    onPickPhoto = onPickPhoto,
                    onClearPhoto = onClearImportedPhoto,
                    onToggleSpeak = onToggleSpeakReplies,
                )

                if (!uiState.isLiveAiConnected) {
                    FirebaseNoticeBanner(onClick = onShowFirebaseNotice)
                }

                // Telemetry chip if a frame has been inspected
                uiState.latestTelemetry?.let { telemetry ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GlassOverlayDark,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    ) {
                        Text(
                            text = "${telemetry.label} · ${telemetry.toneDescription}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            // Bottom floating insight card + control console
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Speech listening pill
                AnimatedVisibility(
                    visible = uiState.speechState.isListening || uiState.speechState.errorText != null,
                    enter = fadeIn() + slideInVertically { it / 2 },
                    exit = fadeOut() + slideOutVertically { it / 2 },
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (uiState.speechState.isListening) ElectricCyanDim else MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(
                            1.dp,
                            if (uiState.speechState.isListening) ElectricCyan.copy(alpha = 0.6f) else MaterialTheme.colorScheme.error.copy(alpha = 0.5f),
                        ),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = if (uiState.speechState.isListening) ElectricCyan else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = when {
                                    uiState.speechState.isListening && uiState.speechState.partialText.isNotBlank() ->
                                        uiState.speechState.partialText
                                    uiState.speechState.isListening ->
                                        stringResource(R.string.action_voice_listening)
                                    else -> uiState.speechState.errorText.orEmpty()
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Assistant response card
                AnimatedVisibility(
                    visible = uiState.latestResult != null || uiState.errorMessage != null,
                    enter = fadeIn() + slideInVertically { it / 3 },
                    exit = fadeOut() + slideOutVertically { it / 3 },
                ) {
                    if (uiState.errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = uiState.errorMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(top = 4.dp),
                                    )
                                    IconButton(
                                        onClick = { clipboard.setText(AnnotatedString(uiState.errorMessage)) },
                                        modifier = Modifier.testTag("error_copy_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = stringResource(R.string.action_copy),
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                    IconButton(
                                        onClick = onClearError,
                                        modifier = Modifier.testTag("error_dismiss_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = "Dismiss error",
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }

                                if (uiState.isAppCheckError) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(end = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = "Sideloaded builds need a registered debug token.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            modifier = Modifier
                                                .height(48.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(onClick = onOpenTokenDialog)
                                                .testTag("error_fix_token_button"),
                                            shape = RoundedCornerShape(12.dp),
                                            color = ElectricCyan,
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Key,
                                                    contentDescription = null,
                                                    tint = InkOnCyan,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = "Fix Token",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = InkOnCyan,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else if (uiState.latestResult != null) {
                        AssistantInsightCard(
                            result = uiState.latestResult,
                            isSpeaking = uiState.isSpeaking,
                            expanded = expandSteps,
                            onToggleExpand = { expandSteps = !expandSteps },
                            onReadAloud = {
                                if (uiState.isSpeaking) {
                                    onStopSpeaking()
                                } else {
                                    onSpeakResult(uiState.latestResult.summary)
                                }
                            },
                            onCopy = {
                                clipboard.setText(AnnotatedString(uiState.latestResult.summary))
                            },
                        )
                    }
                }

                // Mode selector chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VisionMode.entries.forEach { mode ->
                        val selected = mode == uiState.selectedMode
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_chip_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) ElectricCyanDim else GlassOverlayDark,
                            border = BorderStroke(
                                1.dp,
                                if (selected) ElectricCyan else Color.White.copy(alpha = 0.14f),
                            ),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = mode.icon(),
                                    contentDescription = null,
                                    tint = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = stringResource(mode.labelRes),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }

                // Primary capture control deck
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = GlassOverlayCard,
                    border = BorderStroke(1.dp, SlateBorder),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Auto Watch toggle
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (uiState.preferences.enableHaptics) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        onToggleAutoWatch()
                                    }
                                    .testTag("auto_watch_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (uiState.isAutoWatching) EmeraldLiveDim else MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.isAutoWatching) EmeraldLive else SlateBorder,
                                ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isAutoWatching) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = if (uiState.isAutoWatching) EmeraldLive else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.isAutoWatching) {
                                            "${stringResource(R.string.monitor_stop)} ${uiState.autoWatchSecondsRemaining}s"
                                        } else {
                                            stringResource(R.string.monitor_start)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (uiState.isAutoWatching) EmeraldLive else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Central Analyze Shutter button
                            Surface(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !uiState.isAnalyzing) {
                                        if (uiState.preferences.enableHaptics) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        onAnalyzeNow()
                                    }
                                    .testTag("analyze_frame_button"),
                                shape = CircleShape,
                                color = ElectricCyan,
                                border = BorderStroke(3.dp, Color.White.copy(alpha = 0.25f)),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (uiState.isAnalyzing) {
                                        CircularProgressIndicator(
                                            color = InkOnCyan,
                                            strokeWidth = 2.5.dp,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AutoAwesome,
                                            contentDescription = stringResource(R.string.action_scan_now),
                                            tint = InkOnCyan,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            // Voice Ask button
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (uiState.preferences.enableHaptics) {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        onToggleVoiceInput()
                                    }
                                    .testTag("voice_ask_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = if (uiState.speechState.isListening) ElectricCyanDim else MaterialTheme.colorScheme.surfaceContainerHighest,
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.speechState.isListening) ElectricCyan else SlateBorder,
                                ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                ) {
                                    Icon(
                                        imageVector = if (uiState.speechState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                        contentDescription = stringResource(R.string.action_voice_ask),
                                        tint = if (uiState.speechState.isListening) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.speechState.isListening) "Stop" else "Voice Ask",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (uiState.speechState.isListening) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }

                        // Inline prompt input
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = uiState.promptInput,
                                onValueChange = onPromptChanged,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.action_ask_hint),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = SlateBorder,
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        keyboard?.hide()
                                        onSendPrompt()
                                    },
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prompt_input_field"),
                            )
                            Surface(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(enabled = !uiState.isAnalyzing) {
                                        keyboard?.hide()
                                        onSendPrompt()
                                    }
                                    .testTag("send_prompt_button"),
                                shape = RoundedCornerShape(14.dp),
                                color = ElectricCyanDim,
                                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.55f)),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = stringResource(R.string.action_send_prompt),
                                        tint = ElectricCyan,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopViewfinderBar(
    isAutoWatching: Boolean,
    countdownSec: Int,
    isPhotoMode: Boolean,
    hasFlash: Boolean,
    flashEnabled: Boolean,
    speakEnabled: Boolean,
    onToggleFlash: () -> Unit,
    onToggleCamera: () -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onToggleSpeak: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Brand & Live status pill
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassOverlayDark,
            border = BorderStroke(
                1.dp,
                if (isAutoWatching) EmeraldLive.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.14f),
            ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = when {
                                isAutoWatching -> EmeraldLive
                                isPhotoMode -> ElectricCyan
                                else -> ElectricCyan.copy(alpha = 0.85f)
                            },
                            shape = CircleShape,
                        ),
                )
                Text(
                    text = when {
                        isAutoWatching -> "WATCH · ${countdownSec}S"
                        isPhotoMode -> "PHOTO"
                        else -> "SIGHTLINE"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isAutoWatching) EmeraldLive else MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Optical action cluster
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = GlassOverlayDark,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleSpeak,
                    modifier = Modifier.testTag("toggle_speak_button"),
                ) {
                    Icon(
                        imageVector = if (speakEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = stringResource(R.string.action_toggle_speak),
                        tint = if (speakEnabled) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }

                if (hasFlash) {
                    IconButton(
                        onClick = onToggleFlash,
                        modifier = Modifier.testTag("toggle_flash_button"),
                    ) {
                        Icon(
                            imageVector = if (flashEnabled) Icons.Outlined.FlashOn else Icons.Outlined.FlashOff,
                            contentDescription = stringResource(R.string.action_toggle_flash),
                            tint = if (flashEnabled) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                IconButton(
                    onClick = onPickPhoto,
                    modifier = Modifier.testTag("import_photo_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PhotoLibrary,
                        contentDescription = stringResource(R.string.action_pick_photo),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp),
                    )
                }

                if (isPhotoMode) {
                    IconButton(
                        onClick = onClearPhoto,
                        modifier = Modifier.testTag("clear_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.action_clear_photo),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    IconButton(
                        onClick = onToggleCamera,
                        modifier = Modifier.testTag("switch_camera_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FlipCameraAndroid,
                            contentDescription = stringResource(R.string.action_switch_camera),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantInsightCard(
    result: VisionAnalysisResult,
    isSpeaking: Boolean,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onReadAloud: () -> Unit,
    onCopy: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggleExpand)
            .testTag("assistant_insight_card"),
        shape = RoundedCornerShape(18.dp),
        color = GlassOverlayCard,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = result.headline,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (result.isSamplePlaceholder) {
                        SamplePillBadge()
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onReadAloud,
                        modifier = Modifier.testTag("insight_read_aloud_button"),
                    ) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = stringResource(
                                if (isSpeaking) R.string.action_stop_speaking else R.string.action_replay_speech,
                            ),
                            tint = ElectricCyan,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.testTag("insight_copy_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Text(
                text = result.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = if (expanded) 8 else 3,
                overflow = TextOverflow.Ellipsis,
            )

            if (expanded && result.guidanceSteps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                result.guidanceSteps.forEachIndexed { idx, step ->
                    Text(
                        text = "${idx + 1}. $step",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            if (result.isSamplePlaceholder) {
                Text(
                    text = result.noticeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}
