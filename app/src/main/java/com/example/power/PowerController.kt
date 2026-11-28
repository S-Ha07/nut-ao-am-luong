package com.example.power

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.service.PowerAccessibilityService
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed interface PowerActionResult {
  data object Success : PowerActionResult
  data object AccessibilityRequired : PowerActionResult
  data object Unsupported : PowerActionResult
}

object PowerController {

  fun canDrawOverlays(context: Context): Boolean {
    return Settings.canDrawOverlays(context)
  }

  fun isAccessibilityEnabled(context: Context): Boolean {
    if (PowerAccessibilityService.isRunning()) return true
    val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
      ?: return false
    val enabled =
      am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
    val targetPackage = context.packageName
    return enabled.any {
      it.resolveInfo?.serviceInfo?.packageName == targetPackage &&
        it.resolveInfo?.serviceInfo?.name == PowerAccessibilityService::class.java.name
    }
  }

  fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
    return pm.isIgnoringBatteryOptimizations(context.packageName)
  }

  fun triggerPowerMenu(): PowerActionResult {
    return if (PowerAccessibilityService.requestPowerDialog()) {
      PowerActionResult.Success
    } else {
      PowerActionResult.AccessibilityRequired
    }
  }

  fun triggerLockScreen(): PowerActionResult {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
      return PowerActionResult.Unsupported
    }
    return if (PowerAccessibilityService.requestLockScreen()) {
      PowerActionResult.Success
    } else {
      PowerActionResult.AccessibilityRequired
    }
  }

  fun isRootBinaryPresent(): Boolean {
    val paths =
      listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/magisk/.core/bin/su",
      )
    return paths.any { File(it).exists() }
  }

  suspend fun rebootViaRoot(): Boolean =
    withContext(Dispatchers.IO) {
      runCatching {
          val process = ProcessBuilder("su", "-c", "reboot").start()
          process.waitFor() == 0
        }
        .getOrDefault(false)
    }

  fun openOverlaySettings(context: Context) {
    val intent =
      Intent(
          Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
          Uri.parse("package:${context.packageName}"),
        )
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
  }

  fun openAccessibilitySettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
  }

  fun openBatteryOptimizationSettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
  }
}
