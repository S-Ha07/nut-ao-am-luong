package com.example.ui.screens

import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneInTalk
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.StreamVolumeState
import com.example.data.VolumeStream
import com.example.ui.OverlayPreset
import com.example.ui.TouchVolUiState
import com.example.ui.components.SectionTitle
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.EmeraldActive
import kotlin.math.roundToInt

@Composable
fun ControlScreen(
  uiState: TouchVolUiState,
  onTriggerPowerMenu: () -> Unit,
  onTriggerLockScreen: () -> Unit,
  onRequestRootReboot: () -> Unit,
  onCancelAutoPower: () -> Unit,
  onToggleOverlay: (Boolean) -> Unit,
  onApplyPreset: (OverlayPreset) -> Unit,
  onRequestOverlayPermission: () -> Unit,
  onRequestAccessibilityPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onOpenBatterySettings: () -> Unit,
  onAdjustStream: (VolumeStream, Int) -> Unit,
  onSetStreamLevel: (VolumeStream, Int) -> Unit,
  onToggleMute: (VolumeStream) -> Unit,
  onToggleAutoPowerOnLaunch: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Top App Identity Row
      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column {
            Text(
              text = "TouchVol",
              style = MaterialTheme.typography.headlineLarge,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = "Nút âm lượng ẩn & Khởi động lại nhanh",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          StatusPill(
            isActive = uiState.isOverlayRunning,
            activeText = "Đang chạy",
            inactiveText = "Đang tắt",
          )
        }
      }

      // Auto-power countdown banner if enabled
      item {
        AnimatedVisibility(visible = uiState.autoPowerCountdown != null) {
          Card(
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.tertiaryContainer
              ),
            shape = RoundedCornerShape(20.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text =
                  "Đang mở Bảng Nguồn sau ${uiState.autoPowerCountdown ?: 0}s...",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
              )
              TextButton(
                onClick = onCancelAutoPower,
                modifier = Modifier.testTag("cancel_auto_power_button"),
              ) {
                Text("Hủy", color = MaterialTheme.colorScheme.tertiary)
              }
            }
          }
        }
      }

      // HERO CARD: Power & Reboot Hub
      item {
        PowerRebootHeroCard(
          isAccessibilityReady = uiState.isAccessibilityEnabled,
          isRootAvailable = uiState.isRootAvailable,
          autoPowerOnLaunch = uiState.settings.autoPowerOnLaunch,
          onTriggerPowerMenu = onTriggerPowerMenu,
          onTriggerLockScreen = onTriggerLockScreen,
          onRequestRootReboot = onRequestRootReboot,
          onToggleAutoPowerOnLaunch = onToggleAutoPowerOnLaunch,
        )
      }

      // FLOATING HIDDEN VOLUME BUTTON CARD
      item {
        HiddenOverlayCard(
          uiState = uiState,
          onToggleOverlay = onToggleOverlay,
          onApplyPreset = onApplyPreset,
          onRequestOverlayPermission = onRequestOverlayPermission,
          onRequestAccessibilityPermission = onRequestAccessibilityPermission,
          onRequestNotificationPermission = onRequestNotificationPermission,
          onOpenBatterySettings = onOpenBatterySettings,
        )
      }

      // LIVE AUDIO MIXER
      item {
        SectionTitle(
          title = "Điều chỉnh âm lượng trực tiếp",
          subtitle = "Đồng bộ thời gian thực với hệ thống",
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
          Column(modifier = Modifier.padding(vertical = 8.dp)) {
            uiState.streams.forEachIndexed { index, streamState ->
              VolumeStreamRow(
                state = streamState,
                onAdjust = { dir -> onAdjustStream(streamState.stream, dir) },
                onSetLevel = { lvl -> onSetStreamLevel(streamState.stream, lvl) },
                onToggleMute = { onToggleMute(streamState.stream) },
              )
              if (index < uiState.streams.lastIndex) {
                HorizontalDivider(
                  modifier = Modifier.padding(horizontal = 16.dp),
                  color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun PowerRebootHeroCard(
  isAccessibilityReady: Boolean,
  isRootAvailable: Boolean,
  autoPowerOnLaunch: Boolean,
  onTriggerPowerMenu: () -> Unit,
  onTriggerLockScreen: () -> Unit,
  onRequestRootReboot: () -> Unit,
  onToggleAutoPowerOnLaunch: (Boolean) -> Unit,
) {
  val gradient =
    Brush.linearGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.9f),
          MaterialTheme.colorScheme.surfaceContainer,
        )
    )

  Surface(
    shape = RoundedCornerShape(28.dp),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
    tonalElevation = 4.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().background(gradient).padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.RestartAlt,
              contentDescription = "Khởi động lại thiết bị",
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(26.dp),
            )
          }
          Column {
            Text(
              text = "Khởi động lại máy",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                if (isAccessibilityReady) {
                  "Sẵn sàng mở Bảng Nguồn không cần phím cứng"
                } else {
                  "Cần bật Trợ năng 1 lần để gọi Bảng Nguồn"
                },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      Button(
        onClick = onTriggerPowerMenu,
        modifier = Modifier.fillMaxWidth().height(54.dp).testTag("power_reboot_button"),
        shape = RoundedCornerShape(18.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
          ),
      ) {
        Icon(
          imageVector = Icons.Rounded.PowerSettingsNew,
          contentDescription = null,
          modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text =
            if (isAccessibilityReady) {
              "Mở Bảng Khởi động lại"
            } else {
              "Kích hoạt & Khởi động lại"
            },
          style = MaterialTheme.typography.labelLarge,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        FilledTonalButton(
          onClick = onTriggerLockScreen,
          modifier = Modifier.weight(1f).height(48.dp).testTag("lock_screen_button"),
          shape = RoundedCornerShape(14.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text("Khóa màn hình", style = MaterialTheme.typography.labelLarge)
        }

        if (isRootAvailable) {
          OutlinedButton(
            onClick = onRequestRootReboot,
            modifier = Modifier.weight(1f).height(48.dp).testTag("root_reboot_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)),
          ) {
            Icon(
              imageVector = Icons.Rounded.RestartAlt,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Reboot (Root)", color = MaterialTheme.colorScheme.tertiary)
          }
        }
      }

      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f),
      ) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .clickable { onToggleAutoPowerOnLaunch(!autoPowerOnLaunch) }
              .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
              text = "Tự mở bảng nguồn khi mở app",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = "Bấm icon ứng dụng là hiện ngay tùy chọn Khởi động lại",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Switch(
            checked = autoPowerOnLaunch,
            onCheckedChange = onToggleAutoPowerOnLaunch,
            modifier = Modifier.testTag("auto_power_on_launch_switch"),
          )
        }
      }
    }
  }
}

@Composable
private fun HiddenOverlayCard(
  uiState: TouchVolUiState,
  onToggleOverlay: (Boolean) -> Unit,
  onApplyPreset: (OverlayPreset) -> Unit,
  onRequestOverlayPermission: () -> Unit,
  onRequestAccessibilityPermission: () -> Unit,
  onRequestNotificationPermission: () -> Unit,
  onOpenBatterySettings: () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(26.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border =
      BorderStroke(
        1.dp,
        if (uiState.isOverlayRunning) {
          MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
        } else {
          MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        },
      ),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f).padding(end = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(46.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = "Nút âm lượng ẩn",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(24.dp),
            )
          }
          Column {
            Text(
              text = "Nút âm lượng ẩn",
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text =
                "Cạnh ${uiState.settings.dockEdge.label.lowercase()} • Mờ ${(uiState.settings.idleOpacity * 100).roundToInt()}%",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        Switch(
          checked = uiState.settings.overlayEnabled && uiState.canDrawOverlays,
          onCheckedChange = onToggleOverlay,
          modifier = Modifier.testTag("overlay_master_switch"),
        )
      }

      // Quick Presets Row
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OverlayPreset.entries.forEach { preset ->
          Surface(
            onClick = { onApplyPreset(preset) },
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("preset_${preset.name.lowercase()}"),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = preset.label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
              Text(
                text = preset.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
              )
            }
          }
        }
      }

      // Permission & Stability Checklist
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PermissionRow(
          title = "Hiển thị trên ứng dụng khác",
          subtitle = "Bắt buộc để nút ẩn luôn nổi ổn định",
          isGranted = uiState.canDrawOverlays,
          onClick = onRequestOverlayPermission,
          testTag = "perm_overlay_row",
        )
        PermissionRow(
          title = "Quyền Trợ năng (Khởi động lại)",
          subtitle = "Mở bảng nguồn & khóa màn hình không cần Root",
          isGranted = uiState.isAccessibilityEnabled,
          onClick = onRequestAccessibilityPermission,
          testTag = "perm_accessibility_row",
        )
        if (!uiState.hasNotificationPermission) {
          PermissionRow(
            title = "Thông báo giữ tiến trình nền",
            subtitle = "Giúp Android không tự tắt nút ẩn khi chạy ngầm",
            isGranted = false,
            onClick = onRequestNotificationPermission,
            testTag = "perm_notification_row",
          )
        }
        PermissionRow(
          title = "Tối ưu pin nền",
          subtitle =
            if (uiState.isBatteryUnrestricted) "Đã bỏ giới hạn pin – chạy rất ổn định"
            else "Chạm để chọn Không hạn chế pin",
          isGranted = uiState.isBatteryUnrestricted,
          iconOverride = Icons.Rounded.BatteryChargingFull,
          onClick = onOpenBatterySettings,
          testTag = "perm_battery_row",
        )
      }
    }
  }
}

@Composable
private fun PermissionRow(
  title: String,
  subtitle: String,
  isGranted: Boolean,
  onClick: () -> Unit,
  testTag: String,
  iconOverride: ImageVector? = null,
) {
  val statusColor = if (isGranted) EmeraldActive else AmberSignal
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector =
          iconOverride
            ?: if (isGranted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
        contentDescription = null,
        tint = statusColor,
        modifier = Modifier.size(20.dp),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (!isGranted) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
          contentDescription = "Mở cài đặt",
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun VolumeStreamRow(
  state: StreamVolumeState,
  onAdjust: (Int) -> Unit,
  onSetLevel: (Int) -> Unit,
  onToggleMute: () -> Unit,
) {
  val icon =
    when (state.stream) {
      VolumeStream.MUSIC -> Icons.Rounded.MusicNote
      VolumeStream.RING -> Icons.Rounded.PhoneInTalk
      VolumeStream.NOTIFICATION -> Icons.Rounded.NotificationsActive
      VolumeStream.ALARM -> Icons.Rounded.Alarm
    }

  Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        IconButton(
          onClick = onToggleMute,
          modifier = Modifier.size(48.dp).testTag("mute_stream_${state.stream.name.lowercase()}"),
        ) {
          Icon(
            imageVector =
              if (state.isMuted || state.current == 0) {
                Icons.AutoMirrored.Rounded.VolumeOff
              } else {
                icon
              },
            contentDescription = "Tắt/bật tiếng ${state.stream.label}",
            tint =
              if (state.isMuted || state.current == 0) {
                MaterialTheme.colorScheme.tertiary
              } else {
                MaterialTheme.colorScheme.primary
              },
          )
        }
        Column {
          Text(
            text = state.stream.label,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = "${state.current}/${state.max} nấc",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        FilledTonalIconButton(
          onClick = { onAdjust(AudioManager.ADJUST_LOWER) },
          modifier =
            Modifier.size(48.dp).testTag("vol_down_${state.stream.name.lowercase()}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Remove,
            contentDescription = "Giảm âm lượng ${state.stream.label}",
          )
        }

        Text(
          text = "${state.percent}%",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.width(44.dp),
        )

        FilledTonalIconButton(
          onClick = { onAdjust(AudioManager.ADJUST_RAISE) },
          modifier = Modifier.size(48.dp).testTag("vol_up_${state.stream.name.lowercase()}"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "Tăng âm lượng ${state.stream.label}",
          )
        }
      }
    }

    Slider(
      value = state.current.toFloat(),
      onValueChange = { onSetLevel(it.roundToInt()) },
      valueRange = 0f..state.max.toFloat(),
      steps = (state.max - 1).coerceAtLeast(0),
      colors =
        SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.primary,
          activeTrackColor = MaterialTheme.colorScheme.primary,
        ),
      modifier = Modifier.fillMaxWidth().testTag("slider_${state.stream.name.lowercase()}"),
    )
  }
}
