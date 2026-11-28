package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GestureAction
import com.example.data.TouchVolSettings
import com.example.ui.TouchVolUiState
import com.example.ui.components.SectionTitle
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class GestureSlot(val title: String, val icon: ImageVector) {
  SWIPE_UP("Vuốt lên trên nút ẩn", Icons.Rounded.ArrowUpward),
  SWIPE_DOWN("Vuốt xuống trên nút ẩn", Icons.Rounded.ArrowDownward),
  SWIPE_INWARD("Vuốt ngang vào giữa", Icons.Rounded.SwapHoriz),
  DOUBLE_TAP("Chạm nhanh 2 lần", Icons.Rounded.TouchApp),
  LONG_PRESS("Nhấn giữ nút ẩn", Icons.Rounded.Vibration),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GesturesScreen(
  uiState: TouchVolUiState,
  onUpdateSettings: ((TouchVolSettings) -> TouchVolSettings) -> Unit,
  onSandboxGesture: (String, GestureAction) -> Unit,
  modifier: Modifier = Modifier,
) {
  var editingSlot by remember { mutableStateOf<GestureSlot?>(null) }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column(modifier = Modifier.padding(horizontal = 4.dp)) {
          Text(
            text = "Cử chỉ âm thanh nhanh",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Vuốt trực tiếp trên nút ẩn ở mép màn hình để chỉnh âm lượng tức thì",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Interactive Sandbox Pad
      item {
        GestureSandboxPad(
          settings = uiState.settings,
          feedbackText = uiState.gestureFeedback,
          onTrigger = onSandboxGesture,
        )
      }

      // Customizable Gesture Mappings
      item {
        SectionTitle(
          title = "Tùy biến từng cử chỉ",
          subtitle = "Chạm vào mỗi mục để đổi hành động nhanh",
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
            GestureMappingRow(
              slot = GestureSlot.SWIPE_UP,
              currentAction = uiState.settings.swipeUpAction,
              onClick = { editingSlot = GestureSlot.SWIPE_UP },
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            GestureMappingRow(
              slot = GestureSlot.SWIPE_DOWN,
              currentAction = uiState.settings.swipeDownAction,
              onClick = { editingSlot = GestureSlot.SWIPE_DOWN },
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            GestureMappingRow(
              slot = GestureSlot.SWIPE_INWARD,
              currentAction = uiState.settings.swipeInwardAction,
              onClick = { editingSlot = GestureSlot.SWIPE_INWARD },
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            GestureMappingRow(
              slot = GestureSlot.DOUBLE_TAP,
              currentAction = uiState.settings.doubleTapAction,
              onClick = { editingSlot = GestureSlot.DOUBLE_TAP },
            )
            HorizontalDivider(
              modifier = Modifier.padding(horizontal = 16.dp),
              color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            GestureMappingRow(
              slot = GestureSlot.LONG_PRESS,
              currentAction = uiState.settings.longPressAction,
              onClick = { editingSlot = GestureSlot.LONG_PRESS },
            )
          }
        }
      }

      // Sensitivity & Feedback Controls
      item {
        SectionTitle(
          title = "Độ nhạy & Phản hồi",
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }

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
            Column {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = "Độ nhạy vuốt tăng/giảm",
                  style = MaterialTheme.typography.titleSmall,
                )
                Text(
                  text = "${(uiState.settings.gestureSensitivity * 10).roundToInt() / 10.0}x",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Slider(
                value = uiState.settings.gestureSensitivity,
                onValueChange = { valF ->
                  onUpdateSettings { it.copy(gestureSensitivity = valF) }
                },
                valueRange = 0.6f..1.8f,
                modifier = Modifier.testTag("gesture_sensitivity_slider"),
              )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable { onUpdateSettings { it.copy(hapticEnabled = !it.hapticEnabled) } }
                  .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Rung phản hồi (Haptic)", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Rung nhẹ mỗi nấc khi vuốt hoặc chạm nút ẩn",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = uiState.settings.hapticEnabled,
                onCheckedChange = { enabled ->
                  onUpdateSettings { it.copy(hapticEnabled = enabled) }
                },
                modifier = Modifier.testTag("haptic_switch"),
              )
            }

            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .clickable {
                    onUpdateSettings { it.copy(showSystemVolumeUi = !it.showSystemVolumeUi) }
                  }
                  .padding(vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                Text("Hiện thanh âm lượng của máy", style = MaterialTheme.typography.titleSmall)
                Text(
                  "Tắt để dùng thanh HUD gọn nhẹ riêng của TouchVol",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Switch(
                checked = uiState.settings.showSystemVolumeUi,
                onCheckedChange = { show ->
                  onUpdateSettings { it.copy(showSystemVolumeUi = show) }
                },
                modifier = Modifier.testTag("show_system_ui_switch"),
              )
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }

  editingSlot?.let { slot ->
    val selected =
      when (slot) {
        GestureSlot.SWIPE_UP -> uiState.settings.swipeUpAction
        GestureSlot.SWIPE_DOWN -> uiState.settings.swipeDownAction
        GestureSlot.SWIPE_INWARD -> uiState.settings.swipeInwardAction
        GestureSlot.DOUBLE_TAP -> uiState.settings.doubleTapAction
        GestureSlot.LONG_PRESS -> uiState.settings.longPressAction
      }

    ModalBottomSheet(onDismissRequest = { editingSlot = null }) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = slot.title,
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        GestureAction.entries.forEach { action ->
          val isSelected = action == selected
          Surface(
            onClick = {
              onUpdateSettings { s ->
                when (slot) {
                  GestureSlot.SWIPE_UP -> s.copy(swipeUpAction = action)
                  GestureSlot.SWIPE_DOWN -> s.copy(swipeDownAction = action)
                  GestureSlot.SWIPE_INWARD -> s.copy(swipeInwardAction = action)
                  GestureSlot.DOUBLE_TAP -> s.copy(doubleTapAction = action)
                  GestureSlot.LONG_PRESS -> s.copy(longPressAction = action)
                }
              }
              editingSlot = null
            },
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("pick_action_${action.name.lowercase()}"),
            shape = RoundedCornerShape(14.dp),
            color =
              if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer
              } else {
                Color.Transparent
              },
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                text = action.label,
                style = MaterialTheme.typography.bodyLarge,
                color =
                  if (isSelected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                  } else {
                    MaterialTheme.colorScheme.onSurface
                  },
              )
              if (isSelected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = "Đã chọn",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun GestureSandboxPad(
  settings: TouchVolSettings,
  feedbackText: String?,
  onTrigger: (String, GestureAction) -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  val scope = rememberCoroutineScope()
  val rippleProgress = remember { Animatable(0f) }
  var lastTouchPoint by remember { mutableStateOf(Offset.Zero) }
  val primaryColor = MaterialTheme.colorScheme.primary
  val tertiaryColor = MaterialTheme.colorScheme.tertiary

  fun pulseAt(point: Offset) {
    lastTouchPoint = point
    if (settings.hapticEnabled) {
      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }
    scope.launch {
      rippleProgress.snapTo(0f)
      rippleProgress.animateTo(1f, tween(420))
    }
  }

  Surface(
    shape = RoundedCornerShape(26.dp),
    border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.42f)),
    color = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(172.dp)
          .clip(RoundedCornerShape(26.dp))
          .background(
            Brush.radialGradient(
              colors =
                listOf(
                  primaryColor.copy(alpha = 0.16f),
                  MaterialTheme.colorScheme.surfaceContainer,
                )
            )
          )
          .pointerInput(settings) {
            detectTapGestures(
              onDoubleTap = { offset ->
                pulseAt(offset)
                onTrigger("Chạm 2 lần", settings.doubleTapAction)
              },
              onLongPress = { offset ->
                pulseAt(offset)
                onTrigger("Nhấn giữ", settings.longPressAction)
              },
            )
          }
          .pointerInput(settings) {
            var accX = 0f
            var accY = 0f
            var horizontalFired = false
            detectDragGestures(
              onDragStart = { start ->
                accX = 0f
                accY = 0f
                horizontalFired = false
                lastTouchPoint = start
              },
              onDrag = { change, dragAmount ->
                change.consume()
                accX += dragAmount.x
                accY += dragAmount.y
                val thresholdPx = (48f / settings.gestureSensitivity).coerceAtLeast(24f)

                if (!horizontalFired && abs(accX) > 72f && abs(accX) > abs(accY) * 1.4f) {
                  horizontalFired = true
                  pulseAt(change.position)
                  onTrigger("Vuốt ngang", settings.swipeInwardAction)
                } else if (abs(accY) >= thresholdPx) {
                  val isUp = accY < 0f
                  accY = 0f
                  pulseAt(change.position)
                  if (isUp) {
                    onTrigger("Vuốt lên", settings.swipeUpAction)
                  } else {
                    onTrigger("Vuốt xuống", settings.swipeDownAction)
                  }
                }
              },
            )
          }
          .testTag("gesture_sandbox_pad"),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        val center = if (lastTouchPoint == Offset.Zero) this.center else lastTouchPoint
        val progress = rippleProgress.value
        if (progress in 0.01f..0.99f) {
          drawCircle(
            color = primaryColor.copy(alpha = (1f - progress) * 0.55f),
            radius = 24f + progress * 140f,
            center = center,
            style = Stroke(width = 3f),
          )
          drawCircle(
            color = tertiaryColor.copy(alpha = (1f - progress) * 0.35f),
            radius = 12f + progress * 90f,
            center = center,
            style = Stroke(width = 2f),
          )
        }
      }

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(horizontal = 20.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Gesture,
          contentDescription = "Vùng thử cử chỉ nhanh",
          tint = primaryColor,
          modifier = Modifier.size(34.dp),
        )
        Text(
          text = feedbackText ?: "Thử vuốt lên / xuống / ngang hoặc chạm 2 lần tại đây",
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.SemiBold,
          color =
            if (feedbackText != null) primaryColor else MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Âm thanh sẽ thay đổi trực tiếp theo cấu hình của bạn",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun GestureMappingRow(
  slot: GestureSlot,
  currentAction: GestureAction,
  onClick: () -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 14.dp)
        .testTag("gesture_row_${slot.name.lowercase()}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Icon(
      imageVector = slot.icon,
      contentDescription = slot.title,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.size(22.dp),
    )
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = slot.title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = currentAction.label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.primary,
      )
    }
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = "Chọn hành động",
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
