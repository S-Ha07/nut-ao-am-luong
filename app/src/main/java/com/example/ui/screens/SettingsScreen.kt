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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ButtonStyle
import com.example.data.DockEdge
import com.example.data.TouchVolSettings
import com.example.data.VolumeStream
import com.example.ui.TouchVolUiState
import com.example.ui.components.SectionTitle
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  uiState: TouchVolUiState,
  onUpdateSettings: ((TouchVolSettings) -> TouchVolSettings) -> Unit,
  onOpenBatterySettings: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val settings = uiState.settings

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
          Text(
            text = "Tùy chỉnh & Độ ổn định",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Cá nhân hóa độ mờ, kích thước nút ẩn và giữ tiến trình chạy bền bỉ",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Live Mini-Screen Edge Preview
      item { HiddenButtonPreviewCard(settings = settings) }

      // Style & Edge Docking
      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
          ) {
            Text("Kiểu nút nổi", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              ButtonStyle.entries.forEachIndexed { idx, style ->
                SegmentedButton(
                  selected = settings.buttonStyle == style,
                  onClick = { onUpdateSettings { it.copy(buttonStyle = style) } },
                  shape = SegmentedButtonDefaults.itemShape(idx, ButtonStyle.entries.size),
                  modifier = Modifier.testTag("style_segment_${style.name.lowercase()}"),
                ) {
                  Text(style.label, maxLines = 1)
                }
              }
            }

            Text("Vị trí neo cạnh màn hình", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              DockEdge.entries.forEachIndexed { idx, edge ->
                SegmentedButton(
                  selected = settings.dockEdge == edge,
                  onClick = { onUpdateSettings { it.copy(dockEdge = edge) } },
                  shape = SegmentedButtonDefaults.itemShape(idx, DockEdge.entries.size),
                  modifier = Modifier.testTag("edge_segment_${edge.name.lowercase()}"),
                ) {
                  Text(edge.label)
                }
              }
            }

            Text("Kênh âm lượng mặc định của nút ẩn", style = MaterialTheme.typography.titleSmall)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
              val quickStreams = listOf(VolumeStream.MUSIC, VolumeStream.RING, VolumeStream.ALARM)
              quickStreams.forEachIndexed { idx, stream ->
                SegmentedButton(
                  selected = settings.defaultStream == stream,
                  onClick = { onUpdateSettings { it.copy(defaultStream = stream) } },
                  shape = SegmentedButtonDefaults.itemShape(idx, quickStreams.size),
                  modifier = Modifier.testTag("default_stream_${stream.name.lowercase()}"),
                ) {
                  Text(stream.shortLabel, maxLines = 1)
                }
              }
            }
          }
        }
      }

      // Opacity, Auto-hide delay, Size sliders
      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            SliderSettingRow(
              title = "Độ mờ khi ẩn",
              valueText = "${(settings.idleOpacity * 100).roundToInt()}%",
              value = settings.idleOpacity,
              range = 0.06f..0.90f,
              onValueChange = { v -> onUpdateSettings { it.copy(idleOpacity = v) } },
              testTag = "idle_opacity_slider",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            SliderSettingRow(
              title = "Thời gian tự làm mờ",
              valueText = "${(settings.autoHideDelayMs / 100f).roundToInt() / 10.0}s",
              value = settings.autoHideDelayMs.toFloat(),
              range = 1000f..6000f,
              onValueChange = { v -> onUpdateSettings { it.copy(autoHideDelayMs = v.toLong()) } },
              testTag = "auto_hide_delay_slider",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            SliderSettingRow(
              title = "Kích thước nút",
              valueText = "${settings.buttonSizeDp}dp",
              value = settings.buttonSizeDp.toFloat(),
              range = 44f..68f,
              onValueChange = { v ->
                onUpdateSettings { it.copy(buttonSizeDp = v.roundToInt()) }
              },
              testTag = "button_size_slider",
            )
          }
        }
      }

      // Stability & Boot Reliability
      item {
        SectionTitle(
          title = "Chạy ổn định & Khởi động",
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

      item {
        Card(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        ) {
          Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    onUpdateSettings { it.copy(autoStartOnBoot = !it.autoStartOnBoot) }
                  }
                  .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Tự bật nút ẩn sau khi khởi động lại", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Tự khôi phục nút âm lượng khi máy vừa bật nguồn",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = settings.autoStartOnBoot,
                onCheckedChange = { on -> onUpdateSettings { it.copy(autoStartOnBoot = on) } },
                modifier = Modifier.testTag("auto_start_boot_switch"),
              )
            }

            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    onUpdateSettings { it.copy(autoPowerOnLaunch = !it.autoPowerOnLaunch) }
                  }
                  .padding(horizontal = 16.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.weight(1f).padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PowerSettingsNew,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.tertiary,
                  modifier = Modifier.size(20.dp),
                )
                Column {
                  Text("Mở app là gọi Bảng Nguồn", style = MaterialTheme.typography.titleSmall)
                  Text(
                    "Đếm ngược 2s rồi mở bảng Khởi động lại máy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Switch(
                checked = settings.autoPowerOnLaunch,
                onCheckedChange = { on -> onUpdateSettings { it.copy(autoPowerOnLaunch = on) } },
                modifier = Modifier.testTag("settings_auto_power_switch"),
              )
            }

            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )

            Surface(
              onClick = onOpenBatterySettings,
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .testTag("settings_battery_optimization_row"),
              color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.BatterySaver,
                  contentDescription = "Tối ưu hóa pin",
                  tint = MaterialTheme.colorScheme.primary,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text("Bỏ giới hạn pin nền", style = MaterialTheme.typography.titleSmall)
                  Text(
                    if (uiState.isBatteryUnrestricted) {
                      "Đã tắt tiết kiệm pin cho TouchVol"
                    } else {
                      "Khuyến nghị chọn 'Không hạn chế' để tránh bị tắt ngầm"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                  contentDescription = "Mở cài đặt pin",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun HiddenButtonPreviewCard(settings: TouchVolSettings) {
  val isLeft = settings.dockEdge == DockEdge.LEFT
  val pillAlign = if (isLeft) Alignment.CenterStart else Alignment.CenterEnd

  Card(
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text("Xem trước nút ẩn trên mép màn hình", style = MaterialTheme.typography.titleSmall)
        Text(
          text = "Độ mờ ${(settings.idleOpacity * 100).roundToInt()}%",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(116.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = pillAlign,
      ) {
        Text(
          text = "Nội dung ứng dụng khác...",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
          modifier = Modifier.align(Alignment.Center),
        )

        if (settings.buttonStyle == ButtonStyle.HIDDEN_PILL) {
          Box(
            modifier =
              Modifier.alpha(settings.idleOpacity.coerceAtLeast(0.14f))
                .width(14.dp)
                .height((settings.buttonSizeDp * 1.15f).dp)
                .clip(
                  if (isLeft) {
                    RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp)
                  } else {
                    RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp)
                  }
                )
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
          ) {
            Box(
              modifier =
                Modifier.width(3.dp)
                  .height((settings.buttonSizeDp * 0.5f).dp)
                  .clip(RoundedCornerShape(2.dp))
                  .background(MaterialTheme.colorScheme.primary)
            )
          }
        } else {
          Column(
            modifier =
              Modifier.padding(horizontal = 6.dp)
                .alpha(settings.idleOpacity.coerceAtLeast(0.18f))
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Text(
              "+",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              "−",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun SliderSettingRow(
  title: String,
  valueText: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  testTag: String,
) {
  Column {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(text = title, style = MaterialTheme.typography.titleSmall)
      Text(
        text = valueText,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Slider(
      value = value,
      onValueChange = onValueChange,
      valueRange = range,
      modifier = Modifier.fillMaxWidth().testTag(testTag),
    )
  }
}
