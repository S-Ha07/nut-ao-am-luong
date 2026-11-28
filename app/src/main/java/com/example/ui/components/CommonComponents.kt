package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.EmeraldActive

@Composable
fun TouchVolAtmosphereBackground(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val bg = MaterialTheme.colorScheme.background
  val cyanGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
  val coralGlow = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.11f)

  Box(modifier = modifier.fillMaxSize().background(bg)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(cyanGlow, Color.Transparent),
            center = Offset(size.width * 0.88f, size.height * 0.10f),
            radius = size.maxDimension * 0.55f,
          ),
        radius = size.maxDimension * 0.55f,
        center = Offset(size.width * 0.88f, size.height * 0.10f),
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(coralGlow, Color.Transparent),
            center = Offset(size.width * 0.12f, size.height * 0.04f),
            radius = size.maxDimension * 0.42f,
          ),
        radius = size.maxDimension * 0.42f,
        center = Offset(size.width * 0.12f, size.height * 0.04f),
      )
    }
    content()
  }
}

@Composable
fun StatusPill(
  isActive: Boolean,
  activeText: String,
  inactiveText: String,
  modifier: Modifier = Modifier,
) {
  val dotColor by
    animateColorAsState(
      targetValue = if (isActive) EmeraldActive else AmberSignal,
      label = "status_dot",
    )
  val containerColor by
    animateColorAsState(
      targetValue =
        if (isActive) {
          EmeraldActive.copy(alpha = 0.14f)
        } else {
          AmberSignal.copy(alpha = 0.14f)
        },
      label = "status_bg",
    )

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = containerColor,
    border = BorderStroke(1.dp, dotColor.copy(alpha = 0.35f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
      Text(
        text = if (isActive) activeText else inactiveText,
        style = MaterialTheme.typography.labelSmall,
        color = dotColor,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
fun SectionTitle(
  title: String,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    if (!subtitle.isNullOrBlank()) {
      Spacer(modifier = Modifier.height(2.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun AccessibilityGuideDialog(
  onDismiss: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.AccessibilityNew,
        contentDescription = "Quyền Trợ năng",
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(32.dp),
      )
    },
    title = { Text("Bật Trợ năng để Khởi động lại") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text =
            "Android yêu cầu quyền Trợ năng (Accessibility) để ứng dụng mở được Bảng Nguồn hệ thống (Khởi động lại / Tắt nguồn) mà không cần Root máy.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          shape = RoundedCornerShape(12.dp),
        ) {
          Text(
            text =
              "Trong Cài đặt Trợ năng, hãy tìm mục \"TouchVol – Nút Nguồn & Khởi động lại\" và bật lên. Ứng dụng không đọc dữ liệu màn hình của bạn.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onOpenSettings,
        modifier = Modifier.testTag("dialog_open_accessibility_button"),
      ) {
        Text("Mở Cài đặt")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("dialog_cancel_accessibility")) {
        Text("Để sau")
      }
    },
  )
}

@Composable
fun OverlayPermissionDialog(
  onDismiss: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Layers,
        contentDescription = "Quyền hiển thị trên ứng dụng khác",
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(32.dp),
      )
    },
    title = { Text("Cấp quyền Hiển thị nổi") },
    text = {
      Text(
        text =
          "Để nút âm lượng ẩn hoạt động ổn định trên mọi ứng dụng và màn hình, vui lòng bật quyền \"Hiển thị trên ứng dụng khác\" cho TouchVol.",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onOpenSettings,
        modifier = Modifier.testTag("dialog_open_overlay_button"),
      ) {
        Text("Cấp quyền ngay")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("dialog_cancel_overlay")) {
        Text("Đóng")
      }
    },
  )
}

@Composable
fun RootRebootConfirmDialog(
  onDismiss: () -> Unit,
  onConfirm: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.PowerSettingsNew,
        contentDescription = "Xác nhận khởi động lại",
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(32.dp),
      )
    },
    title = { Text("Khởi động lại ngay (Root)?") },
    text = {
      Text(
        text =
          "Thiết bị sẽ khởi động lại ngay lập tức thông qua quyền Root (su). Nếu máy chưa Root, hãy sử dụng nút Mở Bảng Khởi động lại.",
        style = MaterialTheme.typography.bodyMedium,
      )
    },
    confirmButton = {
      Button(
        onClick = onConfirm,
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.tertiary,
            contentColor = MaterialTheme.colorScheme.onTertiary,
          ),
        modifier = Modifier.testTag("confirm_root_reboot_button"),
      ) {
        Text("Khởi động lại")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, modifier = Modifier.testTag("cancel_root_reboot_button")) {
        Text("Hủy")
      }
    },
  )
}
