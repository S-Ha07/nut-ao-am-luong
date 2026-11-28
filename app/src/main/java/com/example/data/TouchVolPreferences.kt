package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.media.AudioManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class DockEdge(val label: String) {
  LEFT("Cạnh trái"),
  RIGHT("Cạnh phải"),
}

enum class ButtonStyle(val label: String, val subtitle: String) {
  HIDDEN_PILL("Thanh ẩn cạnh", "Nằm gọn sát mép, chạm để mở nút +/-"),
  DUAL_PILL("Nút +/- nổi", "Hiện sẵn 2 nút tăng giảm âm lượng mờ"),
}

enum class VolumeStream(
  val audioStreamType: Int,
  val label: String,
  val shortLabel: String,
) {
  MUSIC(AudioManager.STREAM_MUSIC, "Nhạc & Video", "Media"),
  RING(AudioManager.STREAM_RING, "Nhạc chuông", "Chuông"),
  NOTIFICATION(AudioManager.STREAM_NOTIFICATION, "Thông báo", "T.Báo"),
  ALARM(AudioManager.STREAM_ALARM, "Báo thức", "B.Thức"),
}

enum class GestureAction(val label: String) {
  VOLUME_UP("Tăng âm lượng"),
  VOLUME_DOWN("Giảm âm lượng"),
  TOGGLE_MUTE("Bật / Tắt tiếng"),
  MEDIA_PLAY_PAUSE("Phát / Tạm dừng nhạc"),
  MEDIA_NEXT("Chuyển bài tiếp theo"),
  EXPAND_PANEL("Mở bảng âm lượng"),
  POWER_MENU("Mở bảng nguồn (Khởi động lại)"),
  LOCK_SCREEN("Khóa màn hình"),
  NONE("Không thực hiện"),
}

data class TouchVolSettings(
  val overlayEnabled: Boolean = false,
  val autoStartOnBoot: Boolean = true,
  val autoPowerOnLaunch: Boolean = false,
  val dockEdge: DockEdge = DockEdge.RIGHT,
  val buttonStyle: ButtonStyle = ButtonStyle.HIDDEN_PILL,
  val buttonSizeDp: Int = 52,
  val idleOpacity: Float = 0.24f,
  val autoHideDelayMs: Long = 2200L,
  val overlayYFraction: Float = 0.46f,
  val hapticEnabled: Boolean = true,
  val showSystemVolumeUi: Boolean = false,
  val gestureSensitivity: Float = 1.0f,
  val defaultStream: VolumeStream = VolumeStream.MUSIC,
  val swipeUpAction: GestureAction = GestureAction.VOLUME_UP,
  val swipeDownAction: GestureAction = GestureAction.VOLUME_DOWN,
  val doubleTapAction: GestureAction = GestureAction.TOGGLE_MUTE,
  val longPressAction: GestureAction = GestureAction.POWER_MENU,
  val swipeInwardAction: GestureAction = GestureAction.MEDIA_PLAY_PAUSE,
)

class TouchVolPreferences private constructor(context: Context) {
  private val prefs: SharedPreferences =
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  private val _settings = MutableStateFlow(readSettings())
  val settings: StateFlow<TouchVolSettings> = _settings.asStateFlow()

  private val listener =
    SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> _settings.value = readSettings() }

  init {
    prefs.registerOnSharedPreferenceChangeListener(listener)
  }

  fun current(): TouchVolSettings = _settings.value

  fun update(transform: (TouchVolSettings) -> TouchVolSettings) {
    val updated = transform(_settings.value)
    writeSettings(updated)
    _settings.value = updated
  }

  private fun readSettings(): TouchVolSettings {
    return TouchVolSettings(
      overlayEnabled = prefs.getBoolean(KEY_OVERLAY_ENABLED, false),
      autoStartOnBoot = prefs.getBoolean(KEY_AUTO_START_ON_BOOT, true),
      autoPowerOnLaunch = prefs.getBoolean(KEY_AUTO_POWER_ON_LAUNCH, false),
      dockEdge = enumOrDefault(prefs.getString(KEY_DOCK_EDGE, null), DockEdge.RIGHT),
      buttonStyle = enumOrDefault(prefs.getString(KEY_BUTTON_STYLE, null), ButtonStyle.HIDDEN_PILL),
      buttonSizeDp = prefs.getInt(KEY_BUTTON_SIZE_DP, 52).coerceIn(44, 68),
      idleOpacity = prefs.getFloat(KEY_IDLE_OPACITY, 0.24f).coerceIn(0.06f, 0.90f),
      autoHideDelayMs = prefs.getLong(KEY_AUTO_HIDE_DELAY_MS, 2200L).coerceIn(1000L, 6000L),
      overlayYFraction = prefs.getFloat(KEY_OVERLAY_Y_FRACTION, 0.46f).coerceIn(0.08f, 0.88f),
      hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true),
      showSystemVolumeUi = prefs.getBoolean(KEY_SHOW_SYSTEM_UI, false),
      gestureSensitivity = prefs.getFloat(KEY_GESTURE_SENSITIVITY, 1.0f).coerceIn(0.6f, 1.8f),
      defaultStream = enumOrDefault(prefs.getString(KEY_DEFAULT_STREAM, null), VolumeStream.MUSIC),
      swipeUpAction = enumOrDefault(prefs.getString(KEY_SWIPE_UP, null), GestureAction.VOLUME_UP),
      swipeDownAction =
        enumOrDefault(prefs.getString(KEY_SWIPE_DOWN, null), GestureAction.VOLUME_DOWN),
      doubleTapAction =
        enumOrDefault(prefs.getString(KEY_DOUBLE_TAP, null), GestureAction.TOGGLE_MUTE),
      longPressAction =
        enumOrDefault(prefs.getString(KEY_LONG_PRESS, null), GestureAction.POWER_MENU),
      swipeInwardAction =
        enumOrDefault(prefs.getString(KEY_SWIPE_INWARD, null), GestureAction.MEDIA_PLAY_PAUSE),
    )
  }

  private fun writeSettings(s: TouchVolSettings) {
    prefs
      .edit()
      .putBoolean(KEY_OVERLAY_ENABLED, s.overlayEnabled)
      .putBoolean(KEY_AUTO_START_ON_BOOT, s.autoStartOnBoot)
      .putBoolean(KEY_AUTO_POWER_ON_LAUNCH, s.autoPowerOnLaunch)
      .putString(KEY_DOCK_EDGE, s.dockEdge.name)
      .putString(KEY_BUTTON_STYLE, s.buttonStyle.name)
      .putInt(KEY_BUTTON_SIZE_DP, s.buttonSizeDp)
      .putFloat(KEY_IDLE_OPACITY, s.idleOpacity)
      .putLong(KEY_AUTO_HIDE_DELAY_MS, s.autoHideDelayMs)
      .putFloat(KEY_OVERLAY_Y_FRACTION, s.overlayYFraction)
      .putBoolean(KEY_HAPTIC_ENABLED, s.hapticEnabled)
      .putBoolean(KEY_SHOW_SYSTEM_UI, s.showSystemVolumeUi)
      .putFloat(KEY_GESTURE_SENSITIVITY, s.gestureSensitivity)
      .putString(KEY_DEFAULT_STREAM, s.defaultStream.name)
      .putString(KEY_SWIPE_UP, s.swipeUpAction.name)
      .putString(KEY_SWIPE_DOWN, s.swipeDownAction.name)
      .putString(KEY_DOUBLE_TAP, s.doubleTapAction.name)
      .putString(KEY_LONG_PRESS, s.longPressAction.name)
      .putString(KEY_SWIPE_INWARD, s.swipeInwardAction.name)
      .apply()
  }

  private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T {
    if (raw.isNullOrEmpty()) return default
    return runCatching { enumValueOf<T>(raw) }.getOrDefault(default)
  }

  companion object {
    private const val PREFS_NAME = "touchvol_prefs"
    private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
    private const val KEY_AUTO_START_ON_BOOT = "auto_start_on_boot"
    private const val KEY_AUTO_POWER_ON_LAUNCH = "auto_power_on_launch"
    private const val KEY_DOCK_EDGE = "dock_edge"
    private const val KEY_BUTTON_STYLE = "button_style"
    private const val KEY_BUTTON_SIZE_DP = "button_size_dp"
    private const val KEY_IDLE_OPACITY = "idle_opacity"
    private const val KEY_AUTO_HIDE_DELAY_MS = "auto_hide_delay_ms"
    private const val KEY_OVERLAY_Y_FRACTION = "overlay_y_fraction"
    private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
    private const val KEY_SHOW_SYSTEM_UI = "show_system_ui"
    private const val KEY_GESTURE_SENSITIVITY = "gesture_sensitivity"
    private const val KEY_DEFAULT_STREAM = "default_stream"
    private const val KEY_SWIPE_UP = "swipe_up"
    private const val KEY_SWIPE_DOWN = "swipe_down"
    private const val KEY_DOUBLE_TAP = "double_tap"
    private const val KEY_LONG_PRESS = "long_press"
    private const val KEY_SWIPE_INWARD = "swipe_inward"

    @Volatile private var instance: TouchVolPreferences? = null

    fun get(context: Context): TouchVolPreferences {
      return instance
        ?: synchronized(this) {
          instance ?: TouchVolPreferences(context).also { instance = it }
        }
    }
  }
}
