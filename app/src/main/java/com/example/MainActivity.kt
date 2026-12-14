package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.MainViewModel
import com.example.ui.screens.AiShieldScreen
import com.example.ui.screens.ShieldDashboardScreen
import com.example.ui.screens.ZonesConfigScreen
import com.example.ui.theme.EscudoTiltTheme
import com.example.ui.theme.ObsidianSurface

private enum class EscudoTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    SHIELD(R.string.tab_shield, Icons.Filled.Shield, Icons.Outlined.Shield, "nav_tab_shield"),
    ZONES(R.string.tab_zones, Icons.Filled.Tune, Icons.Outlined.Tune, "nav_tab_zones"),
    AI(R.string.tab_ai, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_tab_ai")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check before any Compose UI, ViewModel, or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            EscudoTiltTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    EscudoTiltApp()
                }
            }
        }
    }
}

@Composable
private fun EscudoTiltApp(
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val config by viewModel.config.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle()
    val hasOverlayPermission by viewModel.hasOverlayPermission.collectAsStateWithLifecycle()
    val simulatedTiltDeg by viewModel.simulatedTiltDeg.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(EscudoTab.SHIELD) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.startOverlayShield()
    }

    val startShieldWithPermissions: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.startOverlayShield()
        }
    }

    val openOverlaySettings: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            context.startActivity(intent)
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    if (currentTab != EscudoTab.SHIELD) {
        BackHandler {
            currentTab = EscudoTab.SHIELD
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface
                    ) {
                        EscudoTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = stringResource(tab.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(containerColor = ObsidianSurface) {
                        EscudoTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val label = stringResource(tab.labelRes)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                when (currentTab) {
                    EscudoTab.SHIELD -> ShieldDashboardScreen(
                        config = config,
                        status = status,
                        hasOverlayPermission = hasOverlayPermission,
                        simulatedTiltDeg = simulatedTiltDeg,
                        onRequestOverlayPermission = openOverlaySettings,
                        onStartOverlay = startShieldWithPermissions,
                        onStopOverlay = { viewModel.stopOverlayShield() },
                        onTogglePause = { viewModel.togglePause() },
                        onToggleBlackout = { viewModel.toggleManualBlackout() },
                        onCalibrateZero = { viewModel.calibrateZero() },
                        onSimulatedTiltChange = { viewModel.setSimulatedTilt(it) },
                        onApplyPreset = { viewModel.applyQuickPreset(it) },
                        onTriggerAngleChange = { viewModel.updateTriggerAngle(it) },
                        onMaxOpacityChange = { viewModel.updateMaxOpacity(it) },
                        onBlackoutAngleChange = { viewModel.updateBlackoutAngle(it) },
                        onAutoBlackoutChange = { viewModel.setAutoBlackout(it) },
                        onKeepAwakeChange = { viewModel.setKeepScreenAwake(it) }
                    )

                    EscudoTab.ZONES -> ZonesConfigScreen(
                        config = config,
                        tiltReading = status.tiltReading,
                        onSelectMaskMode = { viewModel.selectMaskMode(it) },
                        onSideMaskWidthChange = { viewModel.updateSideMaskWidth(it) },
                        onMicroLouversChange = { viewModel.setMicroLouvers(it) },
                        onFullPrivacyAngleChange = { viewModel.updateFullPrivacyAngle(it) }
                    )

                    EscudoTab.AI -> AiShieldScreen(
                        aiState = aiState,
                        hasOverlayPermission = hasOverlayPermission,
                        onAskAi = { viewModel.askAiForProfile(it) },
                        onApplyRecommendation = { viewModel.applyAiRecommendation(it) },
                        onApplyAndLaunchOverlay = { rec ->
                            viewModel.applyAiRecommendation(rec)
                            startShieldWithPermissions()
                        }
                    )
                }
            }
        }
    }
}
