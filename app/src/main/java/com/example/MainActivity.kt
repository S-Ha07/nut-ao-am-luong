package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.TouchVolViewModel
import com.example.ui.components.AccessibilityGuideDialog
import com.example.ui.components.OverlayPermissionDialog
import com.example.ui.components.RootRebootConfirmDialog
import com.example.ui.components.TouchVolAtmosphereBackground
import com.example.ui.screens.ControlScreen
import com.example.ui.screens.GesturesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.TouchVolTheme

private enum class AppTab(
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
) {
  CONTROL("Điều khiển", Icons.Rounded.Tune, Icons.Outlined.Tune),
  GESTURES("Cử chỉ", Icons.Rounded.Gesture, Icons.Outlined.Gesture),
  SETTINGS("Tùy chỉnh", Icons.Rounded.Settings, Icons.Outlined.Settings),
}

class MainActivity : ComponentActivity() {

  private val viewModel: TouchVolViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    handleLaunchIntent(intent)

    setContent {
      TouchVolTheme {
        val uiState by viewModel.uiState.collectAsStateWithLifecycle()
        val lifecycleOwner = LocalLifecycleOwner.current
        val snackbarHostState = remember { SnackbarHostState() }
        var selectedTab by rememberSaveable { mutableStateOf(AppTab.CONTROL) }

        val notificationPermissionLauncher =
          rememberLauncherForActivityResult(
            ActivityResultContracts.RequestPermission()
          ) {
            viewModel.refreshSystemStatus()
          }

        DisposableEffect(lifecycleOwner) {
          val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
              viewModel.refreshSystemStatus()
            }
          }
          lifecycleOwner.lifecycle.addObserver(observer)
          onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        LaunchedEffect(Unit) { viewModel.startAutoPowerLaunchIfEnabled(forceImmediate = false) }

        LaunchedEffect(uiState.statusToast) {
          val msg = uiState.statusToast ?: return@LaunchedEffect
          snackbarHostState.showSnackbar(msg)
          viewModel.clearStatusToast()
        }

        BackHandler(enabled = selectedTab != AppTab.CONTROL) { selectedTab = AppTab.CONTROL }

        TouchVolAtmosphereBackground {
          BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
              containerColor = androidx.compose.ui.graphics.Color.Transparent,
              contentWindowInsets = WindowInsets.safeDrawing,
              snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
              bottomBar = {
                if (!useRail) {
                  NavigationBar(
                    windowInsets = WindowInsets.navigationBars,
                  ) {
                    AppTab.entries.forEach { tab ->
                      val selected = selectedTab == tab
                      NavigationBarItem(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        icon = {
                          Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                          )
                        },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}"),
                      )
                    }
                  }
                }
              },
            ) { innerPadding ->
              Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (useRail) {
                  NavigationRail(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                  ) {
                    AppTab.entries.forEach { tab ->
                      val selected = selectedTab == tab
                      NavigationRailItem(
                        selected = selected,
                        onClick = { selectedTab = tab },
                        icon = {
                          Icon(
                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                            contentDescription = tab.label,
                          )
                        },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}"),
                      )
                    }
                  }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                  when (selectedTab) {
                    AppTab.CONTROL ->
                      ControlScreen(
                        uiState = uiState,
                        onTriggerPowerMenu = viewModel::triggerPowerMenu,
                        onTriggerLockScreen = viewModel::triggerLockScreen,
                        onRequestRootReboot = viewModel::requestRootRebootDialog,
                        onCancelAutoPower = viewModel::cancelAutoPowerCountdown,
                        onToggleOverlay = { enabled ->
                          if (
                            enabled &&
                              !uiState.hasNotificationPermission &&
                              Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                          ) {
                            notificationPermissionLauncher.launch(
                              Manifest.permission.POST_NOTIFICATIONS
                            )
                          }
                          viewModel.setOverlayEnabled(enabled)
                        },
                        onApplyPreset = viewModel::applyPreset,
                        onRequestOverlayPermission = viewModel::openOverlaySettings,
                        onRequestAccessibilityPermission = viewModel::openAccessibilitySettings,
                        onRequestNotificationPermission = {
                          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notificationPermissionLauncher.launch(
                              Manifest.permission.POST_NOTIFICATIONS
                            )
                          }
                        },
                        onOpenBatterySettings = viewModel::openBatteryOptimizationSettings,
                        onAdjustStream = viewModel::adjustStream,
                        onSetStreamLevel = viewModel::setStreamLevel,
                        onToggleMute = viewModel::toggleStreamMute,
                        onToggleAutoPowerOnLaunch = { enabled ->
                          viewModel.updateSettings { it.copy(autoPowerOnLaunch = enabled) }
                        },
                      )

                    AppTab.GESTURES ->
                      GesturesScreen(
                        uiState = uiState,
                        onUpdateSettings = viewModel::updateSettings,
                        onSandboxGesture = viewModel::executeSandboxGesture,
                      )

                    AppTab.SETTINGS ->
                      SettingsScreen(
                        uiState = uiState,
                        onUpdateSettings = viewModel::updateSettings,
                        onOpenBatterySettings = viewModel::openBatteryOptimizationSettings,
                      )
                  }
                }
              }
            }
          }
        }

        if (uiState.showAccessibilityDialog) {
          AccessibilityGuideDialog(
            onDismiss = viewModel::dismissAccessibilityDialog,
            onOpenSettings = viewModel::openAccessibilitySettings,
          )
        }

        if (uiState.showOverlayPermissionDialog) {
          OverlayPermissionDialog(
            onDismiss = viewModel::dismissOverlayPermissionDialog,
            onOpenSettings = viewModel::openOverlaySettings,
          )
        }

        if (uiState.showRootRebootDialog) {
          RootRebootConfirmDialog(
            onDismiss = viewModel::dismissRootRebootDialog,
            onConfirm = viewModel::confirmRootReboot,
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleLaunchIntent(intent)
  }

  private fun handleLaunchIntent(intent: Intent?) {
    when (intent?.action) {
      ACTION_QUICK_REBOOT -> viewModel.startAutoPowerLaunchIfEnabled(forceImmediate = true)
      ACTION_REQUEST_ACCESSIBILITY -> viewModel.triggerPowerMenu()
    }
  }

  companion object {
    const val ACTION_QUICK_REBOOT = "com.example.ACTION_QUICK_REBOOT"
    const val ACTION_REQUEST_ACCESSIBILITY = "com.example.ACTION_REQUEST_ACCESSIBILITY"
  }
}
