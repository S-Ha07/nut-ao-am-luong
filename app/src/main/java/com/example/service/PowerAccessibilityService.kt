package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PowerAccessibilityService : AccessibilityService() {

  override fun onServiceConnected() {
    super.onServiceConnected()
    activeInstance = this
    _isConnected.value = true
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    // Minimal service: does not inspect or store screen content.
  }

  override fun onInterrupt() {
    // No ongoing feedback to interrupt.
  }

  override fun onUnbind(intent: Intent?): Boolean {
    if (activeInstance === this) {
      activeInstance = null
    }
    _isConnected.value = false
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    if (activeInstance === this) {
      activeInstance = null
    }
    _isConnected.value = false
    super.onDestroy()
  }

  companion object {
    @Volatile private var activeInstance: PowerAccessibilityService? = null
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    fun isRunning(): Boolean = activeInstance != null

    fun requestPowerDialog(): Boolean {
      val service = activeInstance ?: return false
      return runCatching {
          service.performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
        }
        .getOrDefault(false)
    }

    fun requestLockScreen(): Boolean {
      val service = activeInstance ?: return false
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
      return runCatching {
          service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
        }
        .getOrDefault(false)
    }
  }
}
