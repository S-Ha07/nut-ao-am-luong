package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.media.AudioManager
import android.os.Build
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.StreamVolumeState
import com.example.audio.VolumeController
import com.example.data.ButtonStyle
import com.example.data.DockEdge
import com.example.data.GestureAction
import com.example.data.TouchVolPreferences
import com.example.data.TouchVolSettings
import com.example.data.VolumeStream
import com.example.power.PowerActionResult
import com.example.power.PowerController
import com.example.service.PowerAccessibilityService
import com.example.service.VolumeOverlayService
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class OverlayPreset(val label: String, val subtitle: String) {
  ULTRA_HIDDEN("Siêu ẩn", "Mờ 12%, sát mép"),
  BALANCED("Cân bằng", "Mờ 26%, gọn đẹp"),
  EASY_TAP("Dễ bấm", "Nút +/- nổi 55%"),
}

data class TouchVolUiState(
  val settings: TouchVolSettings = TouchVolSettings(),
  val streams: List<StreamVolumeState> = emptyList(),
  val canDrawOverlays: Boolean = false,
  val isAccessibilityEnabled: Boolean = false,
  val isOverlayRunning: Boolean = false,
  val hasNotificationPermission: Boolean = true,
  val isBatteryUnrestricted: Boolean = true,
  val isRootAvailable: Boolean = false,
  val showAccessibilityDialog: Boolean = false,
  val showOverlayPermissionDialog: Boolean = false,
  val showRootRebootDialog: Boolean = false,
  val autoPowerCountdown: Int? = null,
  val gestureFeedback: String? = null,
  val statusToast: String? = null,
)

class TouchVolViewModel(application: Application) : AndroidViewModel(application) {

  private val prefs = TouchVolPreferences.get(application)
  private val volumeController = VolumeController(application)

  private val _uiState =
    MutableStateFlow(
      TouchVolUiState(
        settings = prefs.current(),
        streams = volumeController.getAllStreams(),
        isRootAvailable = PowerController.isRootBinaryPresent(),
      )
    )
  val uiState: StateFlow<TouchVolUiState> = _uiState.asStateFlow()

  private var autoPowerJob: Job? = null

  init {
    prefs.settings
      .onEach { s -> _uiState.update { it.copy(settings = s) } }
      .launchIn(viewModelScope)

    volumeController
      .observeVolumeChanges()
      .onEach { _uiState.update { it.copy(streams = volumeController.getAllStreams()) } }
      .launchIn(viewModelScope)

    VolumeOverlayService.isRunning
      .onEach { running -> _uiState.update { it.copy(isOverlayRunning = running) } }
      .launchIn(viewModelScope)

    PowerAccessibilityService.isConnected
      .onEach { connected ->
        if (connected) {
          _uiState.update { it.copy(isAccessibilityEnabled = true) }
        } else {
          refreshSystemStatus()
        }
      }
      .launchIn(viewModelScope)

    refreshSystemStatus()
  }

  fun refreshSystemStatus() {
    val ctx = getApplication<Application>()
    val canOverlay = PowerController.canDrawOverlays(ctx)
    val a11y = PowerController.isAccessibilityEnabled(ctx)
    val batteryOk = PowerController.isIgnoringBatteryOptimizations(ctx)
    val notifOk =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }

    // Keep service running if user enabled it and permission is granted
    val currentPrefs = prefs.current()
    if (currentPrefs.overlayEnabled && canOverlay && !VolumeOverlayService.isRunning.value) {
      VolumeOverlayService.start(ctx)
    } else if (!canOverlay && currentPrefs.overlayEnabled) {
      prefs.update { it.copy(overlayEnabled = false) }
    }

    _uiState.update {
      it.copy(
        canDrawOverlays = canOverlay,
        isAccessibilityEnabled = a11y,
        isOverlayRunning = VolumeOverlayService.isRunning.value,
        hasNotificationPermission = notifOk,
        isBatteryUnrestricted = batteryOk,
        streams = volumeController.getAllStreams(),
      )
    }
  }

  fun setOverlayEnabled(enabled: Boolean) {
    val ctx = getApplication<Application>()
    if (enabled && !PowerController.canDrawOverlays(ctx)) {
      _uiState.update { it.copy(showOverlayPermissionDialog = true) }
      return
    }
    prefs.update { it.copy(overlayEnabled = enabled) }
    if (enabled) {
      VolumeOverlayService.start(ctx)
      setStatusToast("Đã bật nút âm lượng ẩn trên màn hình")
    } else {
      VolumeOverlayService.stop(ctx)
      setStatusToast("Đã tắt nút âm lượng ẩn")
    }
  }

  fun applyPreset(preset: OverlayPreset) {
    prefs.update { s ->
      when (preset) {
        OverlayPreset.ULTRA_HIDDEN ->
          s.copy(
            buttonStyle = ButtonStyle.HIDDEN_PILL,
            idleOpacity = 0.12f,
            autoHideDelayMs = 1500L,
            buttonSizeDp = 48,
          )
        OverlayPreset.BALANCED ->
          s.copy(
            buttonStyle = ButtonStyle.HIDDEN_PILL,
            idleOpacity = 0.26f,
            autoHideDelayMs = 2200L,
            buttonSizeDp = 52,
          )
        OverlayPreset.EASY_TAP ->
          s.copy(
            buttonStyle = ButtonStyle.DUAL_PILL,
            idleOpacity = 0.55f,
            autoHideDelayMs = 3200L,
            buttonSizeDp = 56,
          )
      }
    }
    setStatusToast("Đã áp dụng cấu hình ${preset.label}")
  }

  fun updateSettings(transform: (TouchVolSettings) -> TouchVolSettings) {
    prefs.update(transform)
  }

  fun adjustStream(stream: VolumeStream, direction: Int) {
    volumeController.adjustVolume(stream, direction, showSystemUi = false)
    _uiState.update { it.copy(streams = volumeController.getAllStreams()) }
  }

  fun setStreamLevel(stream: VolumeStream, level: Int) {
    volumeController.setVolume(stream, level, showSystemUi = false)
    _uiState.update { it.copy(streams = volumeController.getAllStreams()) }
  }

  fun toggleStreamMute(stream: VolumeStream) {
    volumeController.toggleMute(stream, showSystemUi = false)
    _uiState.update { it.copy(streams = volumeController.getAllStreams()) }
  }

  fun executeSandboxGesture(gestureTitle: String, action: GestureAction) {
    val targetStream = prefs.current().defaultStream
    val feedback =
      when (action) {
        GestureAction.VOLUME_UP -> {
          val state =
            volumeController.adjustVolume(
              targetStream,
              AudioManager.ADJUST_RAISE,
              prefs.current().showSystemVolumeUi,
            )
          "$gestureTitle → Tăng ${targetStream.shortLabel} (${state.percent}%)"
        }
        GestureAction.VOLUME_DOWN -> {
          val state =
            volumeController.adjustVolume(
              targetStream,
              AudioManager.ADJUST_LOWER,
              prefs.current().showSystemVolumeUi,
            )
          "$gestureTitle → Giảm ${targetStream.shortLabel} (${state.percent}%)"
        }
        GestureAction.TOGGLE_MUTE -> {
          val state =
            volumeController.toggleMute(targetStream, prefs.current().showSystemVolumeUi)
          val label = if (state.isMuted || state.current == 0) "Đã tắt tiếng" else "${state.percent}%"
          "$gestureTitle → $label"
        }
        GestureAction.MEDIA_PLAY_PAUSE -> {
          volumeController.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
          "$gestureTitle → Phát / Tạm dừng nhạc"
        }
        GestureAction.MEDIA_NEXT -> {
          volumeController.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
          "$gestureTitle → Chuyển bài tiếp theo"
        }
        GestureAction.EXPAND_PANEL -> "$gestureTitle → Mở bảng nút ẩn"
        GestureAction.POWER_MENU -> {
          triggerPowerMenu()
          "$gestureTitle → Mở bảng nguồn / Khởi động lại"
        }
        GestureAction.LOCK_SCREEN -> {
          triggerLockScreen()
          "$gestureTitle → Khóa màn hình"
        }
        GestureAction.NONE -> "$gestureTitle → Đang tắt"
      }
    _uiState.update {
      it.copy(gestureFeedback = feedback, streams = volumeController.getAllStreams())
    }
  }

  fun triggerPowerMenu() {
    when (PowerController.triggerPowerMenu()) {
      PowerActionResult.Success -> Unit
      PowerActionResult.AccessibilityRequired,
      PowerActionResult.Unsupported -> {
        _uiState.update { it.copy(showAccessibilityDialog = true) }
      }
    }
  }

  fun triggerLockScreen() {
    when (PowerController.triggerLockScreen()) {
      PowerActionResult.Success -> Unit
      PowerActionResult.AccessibilityRequired -> {
        _uiState.update { it.copy(showAccessibilityDialog = true) }
      }
      PowerActionResult.Unsupported -> {
        setStatusToast("Tính năng khóa màn hình yêu cầu Android 9 trở lên")
      }
    }
  }

  fun startAutoPowerLaunchIfEnabled(forceImmediate: Boolean = false) {
    if (forceImmediate) {
      triggerPowerMenu()
      return
    }
    if (!prefs.current().autoPowerOnLaunch) return
    if (!PowerController.isAccessibilityEnabled(getApplication())) return
    if (autoPowerJob?.isActive == true) return

    autoPowerJob =
      viewModelScope.launch {
        for (sec in 2 downTo 1) {
          _uiState.update { it.copy(autoPowerCountdown = sec) }
          delay(1000L)
        }
        _uiState.update { it.copy(autoPowerCountdown = null) }
        triggerPowerMenu()
      }
  }

  fun cancelAutoPowerCountdown() {
    autoPowerJob?.cancel()
    autoPowerJob = null
    _uiState.update { it.copy(autoPowerCountdown = null) }
  }

  fun requestRootRebootDialog() {
    _uiState.update { it.copy(showRootRebootDialog = true) }
  }

  fun dismissRootRebootDialog() {
    _uiState.update { it.copy(showRootRebootDialog = false) }
  }

  fun confirmRootReboot() {
    _uiState.update { it.copy(showRootRebootDialog = false) }
    viewModelScope.launch {
      val ok = PowerController.rebootViaRoot()
      if (!ok) {
        setStatusToast("Thiết bị chưa cấp quyền Root (su). Hãy dùng Bảng Nguồn hệ thống.")
      }
    }
  }

  fun dismissAccessibilityDialog() {
    _uiState.update { it.copy(showAccessibilityDialog = false) }
  }

  fun dismissOverlayPermissionDialog() {
    _uiState.update { it.copy(showOverlayPermissionDialog = false) }
  }

  fun openOverlaySettings() {
    _uiState.update { it.copy(showOverlayPermissionDialog = false) }
    PowerController.openOverlaySettings(getApplication())
  }

  fun openAccessibilitySettings() {
    _uiState.update { it.copy(showAccessibilityDialog = false) }
    PowerController.openAccessibilitySettings(getApplication())
  }

  fun openBatteryOptimizationSettings() {
    PowerController.openBatteryOptimizationSettings(getApplication())
  }

  fun clearStatusToast() {
    _uiState.update { it.copy(statusToast = null) }
  }

  private fun setStatusToast(message: String) {
    _uiState.update { it.copy(statusToast = message) }
  }
}
