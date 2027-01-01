package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CollectionsBookmark
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppDestination
import com.example.firebase.configureAppCheck
import com.example.ui.SightlineViewModel
import com.example.ui.components.AppCheckTokenDialog
import com.example.ui.components.FirebaseNoticeDialog
import com.example.ui.screens.CameraPermissionScreen
import com.example.ui.screens.CapturesScreen
import com.example.ui.screens.ControlsScreen
import com.example.ui.screens.LiveSightScreen
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanDim
import com.example.ui.theme.InkOnCyan
import com.example.ui.theme.ObsidianCanvas
import com.example.ui.theme.SightlineTheme
import com.example.ui.theme.SlateSurface

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run with launch intent before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        setContent {
            SightlineTheme {
                SightlineApp()
            }
        }
    }
}

@Composable
private fun SightlineApp(
    viewModel: SightlineViewModel = viewModel(),
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraDeniedOnce by remember { mutableStateOf(false) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) cameraDeniedOnce = true
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.startVoiceQuestion()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.importPhoto(uri)
        }
    }

    val launchPhotoPicker = {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
        )
    }

    val handleVoiceToggle = {
        if (uiState.speechState.isListening) {
            viewModel.stopVoiceQuestion()
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO,
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                viewModel.startVoiceQuestion()
            } else {
                audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val openAppSettings = {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        )
        context.startActivity(intent)
    }

    if (uiState.destination != AppDestination.LIVE) {
        BackHandler {
            viewModel.selectDestination(AppDestination.LIVE)
        }
    }

    val onSelectTab: (AppDestination) -> Unit = { target ->
        if (target != AppDestination.LIVE && uiState.isAutoWatching) {
            viewModel.stopAutoWatch()
        }
        viewModel.selectDestination(target)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        val showOnboarding = uiState.destination == AppDestination.LIVE &&
            !hasCameraPermission &&
            uiState.importedBitmap == null

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail && !showOnboarding) {
                SightlineNavigationRail(
                    selected = uiState.destination,
                    captureCount = uiState.captures.size,
                    onSelect = onSelectTab,
                )
            }

            Scaffold(
                containerColor = ObsidianCanvas,
                contentWindowInsets = WindowInsets.safeDrawing,
                bottomBar = {
                    if (!useRail && !showOnboarding) {
                        SightlineBottomBar(
                            selected = uiState.destination,
                            captureCount = uiState.captures.size,
                            onSelect = onSelectTab,
                        )
                    }
                },
                modifier = Modifier.weight(1f),
            ) { innerPadding ->
                when (uiState.destination) {
                    AppDestination.LIVE -> {
                        if (showOnboarding) {
                            CameraPermissionScreen(
                                permissionDeniedPreviously = cameraDeniedOnce,
                                showFirebaseNotice = !uiState.isLiveAiConnected,
                                onRequestPermission = {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                onOpenSettings = openAppSettings,
                                onPickPhoto = launchPhotoPicker,
                                onShowFirebaseNotice = { viewModel.setShowFirebaseNoticeDialog(true) },
                            )
                        } else {
                            LiveSightScreen(
                                uiState = uiState,
                                contentPadding = innerPadding,
                                onRegisterFrameProvider = viewModel::registerFrameProvider,
                                onFlashAvailabilityChanged = viewModel::updateFlashAvailability,
                                onToggleFlash = viewModel::toggleFlash,
                                onToggleCamera = viewModel::toggleCameraLens,
                                onPickPhoto = launchPhotoPicker,
                                onClearImportedPhoto = viewModel::clearImportedPhoto,
                                onToggleSpeakReplies = {
                                    viewModel.setSpeakResponses(!uiState.preferences.speakResponses)
                                },
                                onSelectMode = viewModel::selectMode,
                                onToggleAutoWatch = viewModel::toggleAutoWatch,
                                onAnalyzeNow = { viewModel.analyzeCurrentFrame() },
                                onPromptChanged = viewModel::updatePromptInput,
                                onSendPrompt = { viewModel.analyzeCurrentFrame() },
                                onToggleVoiceInput = handleVoiceToggle,
                                onSpeakResult = viewModel::speakText,
                                onStopSpeaking = viewModel::stopSpeaking,
                                onClearError = viewModel::clearError,
                                onOpenTokenDialog = { viewModel.setShowDebugTokenDialog(true) },
                                onShowFirebaseNotice = { viewModel.setShowFirebaseNoticeDialog(true) },
                            )
                        }
                    }

                    AppDestination.CAPTURES -> {
                        CapturesScreen(
                            captures = uiState.captures,
                            showFirebaseNotice = !uiState.isLiveAiConnected,
                            contentPadding = innerPadding,
                            onSpeakEntry = viewModel::speakText,
                            onDeleteEntry = viewModel::removeCapture,
                            onClearAll = viewModel::clearAllCaptures,
                            onShowFirebaseNotice = { viewModel.setShowFirebaseNoticeDialog(true) },
                        )
                    }

                    AppDestination.CONTROLS -> {
                        ControlsScreen(
                            preferences = uiState.preferences,
                            isLiveAiConnected = uiState.isLiveAiConnected,
                            contentPadding = innerPadding,
                            onIntervalChange = viewModel::setAutoWatchInterval,
                            onSpeakChange = viewModel::setSpeakResponses,
                            onReticleChange = viewModel::setShowReticle,
                            onHapticsChange = viewModel::setEnableHaptics,
                            onFrontCameraDefaultChange = viewModel::setDefaultFrontCamera,
                            onDetailLevelChange = viewModel::setDetailLevel,
                            onOpenTokenDialog = { viewModel.setShowDebugTokenDialog(true) },
                            onShowFirebaseNotice = { viewModel.setShowFirebaseNoticeDialog(true) },
                        )
                    }
                }
            }
        }
    }

    if (uiState.showDebugTokenDialog) {
        AppCheckTokenDialog(
            onDismiss = { viewModel.setShowDebugTokenDialog(false) },
        )
    }

    if (uiState.showFirebaseNoticeDialog) {
        FirebaseNoticeDialog(
            onDismiss = { viewModel.setShowFirebaseNoticeDialog(false) },
        )
    }
}

@Composable
private fun SightlineBottomBar(
    selected: AppDestination,
    captureCount: Int,
    onSelect: (AppDestination) -> Unit,
) {
    NavigationBar(
        containerColor = SlateSurface,
        windowInsets = WindowInsets.navigationBars,
    ) {
        NavigationBarItem(
            selected = selected == AppDestination.LIVE,
            onClick = { onSelect(AppDestination.LIVE) },
            icon = {
                Icon(
                    imageVector = if (selected == AppDestination.LIVE) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt,
                    contentDescription = stringResource(R.string.tab_live),
                )
            },
            label = { Text(stringResource(R.string.tab_live)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = ElectricCyan,
                selectedTextColor = ElectricCyan,
                indicatorColor = ElectricCyanDim,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.testTag("nav_tab_live"),
        )
        NavigationBarItem(
            selected = selected == AppDestination.CAPTURES,
            onClick = { onSelect(AppDestination.CAPTURES) },
            icon = {
                BadgedBox(
                    badge = {
                        if (captureCount > 0) {
                            Badge(
                                containerColor = ElectricCyan,
                                contentColor = InkOnCyan,
                            ) {
                                Text(text = captureCount.coerceAtMost(99).toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (selected == AppDestination.CAPTURES) {
                            Icons.Filled.CollectionsBookmark
                        } else {
                            Icons.Outlined.CollectionsBookmark
                        },
                        contentDescription = stringResource(R.string.tab_journal),
                    )
                }
            },
            label = { Text(stringResource(R.string.tab_journal)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = ElectricCyan,
                selectedTextColor = ElectricCyan,
                indicatorColor = ElectricCyanDim,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.testTag("nav_tab_captures"),
        )
        NavigationBarItem(
            selected = selected == AppDestination.CONTROLS,
            onClick = { onSelect(AppDestination.CONTROLS) },
            icon = {
                Icon(
                    imageVector = if (selected == AppDestination.CONTROLS) Icons.Filled.Tune else Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.tab_settings),
                )
            },
            label = { Text(stringResource(R.string.tab_settings)) },
            colors = NavigationBarItemDefaults.colors(
                selectedIconColor = ElectricCyan,
                selectedTextColor = ElectricCyan,
                indicatorColor = ElectricCyanDim,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.testTag("nav_tab_controls"),
        )
    }
}

@Composable
private fun SightlineNavigationRail(
    selected: AppDestination,
    captureCount: Int,
    onSelect: (AppDestination) -> Unit,
) {
    NavigationRail(
        containerColor = SlateSurface,
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        NavigationRailItem(
            selected = selected == AppDestination.LIVE,
            onClick = { onSelect(AppDestination.LIVE) },
            icon = {
                Icon(
                    imageVector = if (selected == AppDestination.LIVE) Icons.Filled.CameraAlt else Icons.Outlined.CameraAlt,
                    contentDescription = stringResource(R.string.tab_live),
                )
            },
            label = { Text(stringResource(R.string.tab_live)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = ElectricCyan,
                selectedTextColor = ElectricCyan,
                indicatorColor = ElectricCyanDim,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        NavigationRailItem(
            selected = selected == AppDestination.CAPTURES,
            onClick = { onSelect(AppDestination.CAPTURES) },
            icon = {
                BadgedBox(
                    badge = {
                        if (captureCount > 0) {
                            Badge(containerColor = ElectricCyan, contentColor = InkOnCyan) {
                                Text(text = captureCount.coerceAtMost(99).toString())
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (selected == AppDestination.CAPTURES) {
                            Icons.Filled.CollectionsBookmark
                        } else {
                            Icons.Outlined.CollectionsBookmark
                        },
                        contentDescription = stringResource(R.string.tab_journal),
                    )
                }
            },
            label = { Text(stringResource(R.string.tab_journal)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = ElectricCyan,
                selectedTextColor = ElectricCyan,
                indicatorColor = ElectricCyanDim,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        NavigationRailItem(
            selected = selected == AppDestination.CONTROLS,
            onClick = { onSelect(AppDestination.CONTROLS) },
            icon = {
                Icon(
                    imageVector = if (selected == AppDestination.CONTROLS) Icons.Filled.Tune else Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.tab_settings),
                )
            },
            label = { Text(stringResource(R.string.tab_settings)) },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = ElectricCyan,
                selectedTextColor = ElectricCyan,
                indicatorColor = ElectricCyanDim,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
    }
}
