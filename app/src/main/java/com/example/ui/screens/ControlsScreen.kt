package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FlipCameraAndroid
import androidx.compose.material.icons.outlined.GridOn
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ResponseDetailLevel
import com.example.data.model.SightlinePreferences
import com.example.ui.theme.AmberNotice
import com.example.ui.theme.AmberNoticeDim
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.InkOnCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SlateBorder
import kotlin.math.roundToInt

@Composable
fun ControlsScreen(
    preferences: SightlinePreferences,
    isLiveAiConnected: Boolean,
    contentPadding: PaddingValues,
    onIntervalChange: (Int) -> Unit,
    onSpeakChange: (Boolean) -> Unit,
    onReticleChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onFrontCameraDefaultChange: (Boolean) -> Unit,
    onDetailLevelChange: (ResponseDetailLevel) -> Unit,
    onShowFirebaseNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianCanvas),
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = stringResource(R.string.settings_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                val context = androidx.compose.ui.platform.LocalContext.current
                val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                var showTokenDialog by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                var tokenDraft by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(
                        com.example.firebase.getUserAppCheckDebugToken(context),
                    )
                }
                var tokenSavedNotice by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }

                SectionLabel(stringResource(R.string.settings_section_ai))
                if (isLiveAiConnected) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_ai_live_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, com.example.ui.theme.EmeraldLive.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(
                                            com.example.ui.theme.EmeraldLive,
                                            androidx.compose.foundation.shape.CircleShape,
                                        ),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "Gemini Live Connected",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = com.example.ui.theme.EmeraldLive,
                                    )
                                    Text(
                                        text = "Provider: ${com.example.firebase.AppCheckStatus.activeProvider}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }

                            androidx.compose.material3.OutlinedButton(
                                onClick = {
                                    tokenDraft = com.example.firebase.getUserAppCheckDebugToken(context)
                                    tokenSavedNotice = false
                                    showTokenDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("configure_debug_token_button"),
                            ) {
                                Text(
                                    text = if (com.example.firebase.getUserAppCheckDebugToken(context).isNotBlank()) {
                                        "Update App Check Debug Token"
                                    } else {
                                        "Set App Check Debug Token"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            }

                            if (tokenSavedNotice) {
                                Text(
                                    text = "Saved. Close and reopen Sightline to apply the new token.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ElectricCyan,
                                )
                            }
                        }
                    }

                    if (showTokenDialog) {
                        androidx.compose.material3.AlertDialog(
                            onDismissRequest = { showTokenDialog = false },
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            title = { Text("App Check Debug Token") },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = "For sideloaded APKs, paste a debug token registered in Firebase Console → App Check → Apps → com.aistudio.sightline.qvkmrx → Manage debug tokens. Then close and reopen Sightline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    androidx.compose.material3.OutlinedTextField(
                                        value = tokenDraft,
                                        onValueChange = { tokenDraft = it },
                                        singleLine = true,
                                        placeholder = { Text("xxxxxxxx-xxxx-xxxx-xxxx-xxxxxxxxxxxx") },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        androidx.compose.material3.TextButton(
                                            onClick = {
                                                val generated = java.util.UUID.randomUUID().toString()
                                                tokenDraft = generated
                                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(generated))
                                            },
                                        ) {
                                            Text("Generate & Copy")
                                        }
                                        if (tokenDraft.isNotBlank()) {
                                            androidx.compose.material3.TextButton(
                                                onClick = { tokenDraft = "" },
                                            ) {
                                                Text("Clear")
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                androidx.compose.material3.TextButton(
                                    onClick = {
                                        com.example.firebase.saveUserAppCheckDebugToken(context, tokenDraft)
                                        tokenSavedNotice = true
                                        showTokenDialog = false
                                    },
                                ) {
                                    Text("Save")
                                }
                            },
                            dismissButton = {
                                androidx.compose.material3.TextButton(
                                    onClick = { showTokenDialog = false },
                                ) {
                                    Text("Cancel")
                                }
                            },
                        )
                    }
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable(onClick = onShowFirebaseNotice)
                            .testTag("settings_firebase_card"),
                        shape = RoundedCornerShape(20.dp),
                        color = AmberNoticeDim,
                        border = BorderStroke(1.dp, AmberNotice.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Info,
                                contentDescription = null,
                                tint = AmberNotice,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = stringResource(R.string.firebase_notice_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AmberNotice,
                                )
                                Text(
                                    text = stringResource(R.string.firebase_notice_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            item {
                SectionLabel(stringResource(R.string.settings_section_monitor))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, SlateBorder),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Timer,
                                    contentDescription = null,
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(20.dp),
                                )
                                Column {
                                    Text(
                                        text = stringResource(R.string.settings_interval_label),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(R.string.settings_interval_desc),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = ElectricCyanDim,
                            ) {
                                Text(
                                    text = "${preferences.autoWatchIntervalSeconds}s",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }

                        Slider(
                            value = preferences.autoWatchIntervalSeconds.toFloat(),
                            onValueChange = { onIntervalChange(it.roundToInt()) },
                            valueRange = 3f..15f,
                            steps = 11,
                            colors = SliderDefaults.colors(
                                thumbColor = ElectricCyan,
                                activeTrackColor = ElectricCyan,
                                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ),
                            modifier = Modifier.testTag("interval_slider"),
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = stringResource(R.string.settings_detail_level),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ResponseDetailLevel.entries.forEach { level ->
                                val selected = preferences.detailLevel == level
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onDetailLevelChange(level) }
                                        .testTag("detail_level_${level.name.lowercase()}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) ElectricCyan else MaterialTheme.colorScheme.surfaceContainerHighest,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) ElectricCyan else SlateBorder,
                                    ),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = stringResource(level.labelRes),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) InkOnCyan else MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionLabel(stringResource(R.string.settings_section_voice))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, SlateBorder),
                ) {
                    Column {
                        ToggleControlRow(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            title = stringResource(R.string.settings_tts_label),
                            subtitle = stringResource(R.string.settings_tts_desc),
                            checked = preferences.speakResponses,
                            onCheckedChange = onSpeakChange,
                            testTag = "switch_tts",
                        )
                        ToggleControlRow(
                            icon = Icons.Outlined.Vibration,
                            title = stringResource(R.string.settings_haptics_label),
                            subtitle = stringResource(R.string.settings_haptics_desc),
                            checked = preferences.enableHaptics,
                            onCheckedChange = onHapticsChange,
                            testTag = "switch_haptics",
                        )
                    }
                }
            }

            item {
                SectionLabel(stringResource(R.string.settings_section_camera))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, SlateBorder),
                ) {
                    Column {
                        ToggleControlRow(
                            icon = Icons.Outlined.GridOn,
                            title = stringResource(R.string.settings_reticle_label),
                            subtitle = stringResource(R.string.settings_reticle_desc),
                            checked = preferences.showReticle,
                            onCheckedChange = onReticleChange,
                            testTag = "switch_reticle",
                        )
                        ToggleControlRow(
                            icon = Icons.Outlined.FlipCameraAndroid,
                            title = stringResource(R.string.settings_lens_label),
                            subtitle = stringResource(R.string.settings_lens_desc),
                            checked = preferences.defaultFrontCamera,
                            onCheckedChange = onFrontCameraDefaultChange,
                            testTag = "switch_default_lens",
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
    )
}

@Composable
private fun ToggleControlRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (checked) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = InkOnCyan,
                checkedTrackColor = ElectricCyan,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
