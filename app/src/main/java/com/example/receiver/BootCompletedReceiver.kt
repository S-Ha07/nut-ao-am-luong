package com.example.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.example.data.TouchVolPreferences
import com.example.service.VolumeOverlayService

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (
      action != Intent.ACTION_BOOT_COMPLETED &&
        action != Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      return
    }
    val prefs = TouchVolPreferences.get(context).current()
    if (prefs.overlayEnabled && prefs.autoStartOnBoot && Settings.canDrawOverlays(context)) {
      VolumeOverlayService.start(context)
    }
  }
}
