package com.example.service

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.audio.VolumeController
import com.example.data.ButtonStyle
import com.example.data.DockEdge
import com.example.data.GestureAction
import com.example.data.TouchVolPreferences
import com.example.data.TouchVolSettings
import com.example.data.VolumeStream
import com.example.power.PowerActionResult
import com.example.power.PowerController
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

class VolumeOverlayService : Service() {

  private lateinit var windowManager: WindowManager
  private lateinit var preferences: TouchVolPreferences
  private lateinit var volumeController: VolumeController

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val mainHandler = Handler(Looper.getMainLooper())

  private var overlayContainer: OverlayRootView? = null
  private var overlayParams: WindowManager.LayoutParams? = null

  private var hudView: TextView? = null
  private var hudParams: WindowManager.LayoutParams? = null

  private var currentSettings: TouchVolSettings = TouchVolSettings()
  private var activeStream: VolumeStream = VolumeStream.MUSIC
  private var isExpanded: Boolean = false

  private val hideIdleRunnable = Runnable { applyIdleState() }
  private val collapseRunnable = Runnable { setExpanded(false) }
  private val hideHudRunnable = Runnable { removeHudView() }

  private var screenWidthPx: Int = 1080
  private var screenHeightPx: Int = 2400

  override fun onCreate() {
    super.onCreate()
    windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    preferences = TouchVolPreferences.get(this)
    volumeController = VolumeController(this)

    createNotificationChannel()
    startForegroundCompat()

    if (!Settings.canDrawOverlays(this)) {
      preferences.update { it.copy(overlayEnabled = false) }
      stopSelf()
      return
    }

    updateScreenBounds()
    currentSettings = preferences.current()
    activeStream = currentSettings.defaultStream
    _isRunning.value = true

    createAndAttachOverlay()

    preferences.settings
      .onEach { newSettings ->
        val previous = currentSettings
        currentSettings = newSettings
        if (!newSettings.overlayEnabled) {
          stopOverlayAndSelf()
          return@onEach
        }
        if (previous.defaultStream != newSettings.defaultStream) {
          activeStream = newSettings.defaultStream
        }
        refreshOverlayAppearance(edgeChanged = previous.dockEdge != newSettings.dockEdge)
      }
      .launchIn(serviceScope)

    volumeController
      .observeVolumeChanges()
      .onEach { overlayContainer?.refreshVolumeReadout() }
      .launchIn(serviceScope)
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        preferences.update { it.copy(overlayEnabled = false) }
        stopOverlayAndSelf()
        return START_NOT_STICKY
      }
      ACTION_POWER_MENU -> {
        handlePowerAction()
      }
    }
    return START_STICKY
  }

  override fun onConfigurationChanged(newConfig: Configuration) {
    super.onConfigurationChanged(newConfig)
    updateScreenBounds()
    repositionOverlayToBounds()
  }

  override fun onDestroy() {
    mainHandler.removeCallbacksAndMessages(null)
    serviceScope.cancel()
    removeOverlay()
    removeHudView()
    _isRunning.value = false
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun stopOverlayAndSelf() {
    removeOverlay()
    removeHudView()
    _isRunning.value = false
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun startForegroundCompat() {
    val notification = buildNotification()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val manager = getSystemService(NotificationManager::class.java)
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
          )
          .apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
          }
      manager.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(): Notification {
    val openAppIntent =
      Intent(this, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    val openPendingIntent =
      PendingIntent.getActivity(
        this,
        0,
        openAppIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val powerIntent =
      Intent(this, VolumeOverlayService::class.java).apply { action = ACTION_POWER_MENU }
    val powerPendingIntent =
      PendingIntent.getService(
        this,
        1,
        powerIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    val stopIntent = Intent(this, VolumeOverlayService::class.java).apply { action = ACTION_STOP }
    val stopPendingIntent =
      PendingIntent.getService(
        this,
        2,
        stopIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_stat_touchvol)
      .setContentTitle(getString(R.string.notification_title))
      .setContentText(getString(R.string.notification_text))
      .setOngoing(true)
      .setSilent(true)
      .setPriority(NotificationCompat.PRIORITY_LOW)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setContentIntent(openPendingIntent)
      .addAction(0, getString(R.string.action_power_menu), powerPendingIntent)
      .addAction(0, getString(R.string.action_stop_overlay), stopPendingIntent)
      .build()
  }

  private fun updateScreenBounds() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = windowManager.currentWindowMetrics.bounds
      screenWidthPx = bounds.width().coerceAtLeast(320)
      screenHeightPx = bounds.height().coerceAtLeast(480)
    } else {
      val dm = resources.displayMetrics
      screenWidthPx = dm.widthPixels.coerceAtLeast(320)
      screenHeightPx = dm.heightPixels.coerceAtLeast(480)
    }
  }

  private fun dp(value: Float): Int =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)
      .roundToInt()

  private fun dpF(value: Float): Float =
    TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics)

  private fun createOverlayParams(): WindowManager.LayoutParams {
    val type =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
      }
    return WindowManager.LayoutParams(
        WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.WRAP_CONTENT,
        type,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
          WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
          WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
        PixelFormat.TRANSLUCENT,
      )
      .apply {
        gravity = Gravity.TOP or Gravity.START
        x = if (currentSettings.dockEdge == DockEdge.LEFT) 0 else screenWidthPx
        y = (screenHeightPx * currentSettings.overlayYFraction).roundToInt()
      }
  }

  private fun createAndAttachOverlay() {
    removeOverlay()
    val view = OverlayRootView(this)
    val params = createOverlayParams()
    overlayContainer = view
    overlayParams = params

    runCatching { windowManager.addView(view, params) }
      .onSuccess {
        repositionOverlayToBounds()
        scheduleIdleHide()
      }
      .onFailure {
        overlayContainer = null
        overlayParams = null
        stopSelf()
      }
  }

  private fun removeOverlay() {
    val view = overlayContainer ?: return
    runCatching { windowManager.removeViewImmediate(view) }
    overlayContainer = null
    overlayParams = null
  }

  private fun refreshOverlayAppearance(edgeChanged: Boolean) {
    val view = overlayContainer ?: return
    view.rebuildLayout()
    if (edgeChanged) {
      repositionOverlayToBounds()
    } else {
      updateLayoutSafe()
    }
    if (!isExpanded) {
      scheduleIdleHide()
    }
  }

  private fun repositionOverlayToBounds() {
    val params = overlayParams ?: return
    val view = overlayContainer ?: return
    val viewWidth = view.measuredWidth.takeIf { it > 0 } ?: view.expectedWidthPx()
    val viewHeight = view.measuredHeight.takeIf { it > 0 } ?: view.expectedHeightPx()

    val minY = dp(48f)
    val maxY = (screenHeightPx - viewHeight - dp(64f)).coerceAtLeast(minY)
    params.y = (screenHeightPx * currentSettings.overlayYFraction).roundToInt().coerceIn(minY, maxY)
    params.x =
      if (currentSettings.dockEdge == DockEdge.LEFT) {
        0
      } else {
        (screenWidthPx - viewWidth).coerceAtLeast(0)
      }
    updateLayoutSafe()
  }

  private fun updateLayoutSafe() {
    val view = overlayContainer ?: return
    val params = overlayParams ?: return
    if (view.isAttachedToWindow) {
      runCatching { windowManager.updateViewLayout(view, params) }
    }
  }

  private fun scheduleIdleHide() {
    mainHandler.removeCallbacks(hideIdleRunnable)
    if (!isExpanded) {
      mainHandler.postDelayed(hideIdleRunnable, currentSettings.autoHideDelayMs)
    }
  }

  private fun wakeOverlay() {
    mainHandler.removeCallbacks(hideIdleRunnable)
    overlayContainer?.animateAlpha(1.0f, 120L)
    if (isExpanded) {
      mainHandler.removeCallbacks(collapseRunnable)
      mainHandler.postDelayed(collapseRunnable, currentSettings.autoHideDelayMs + 2600L)
    } else {
      scheduleIdleHide()
    }
  }

  private fun applyIdleState() {
    if (!isExpanded) {
      overlayContainer?.animateAlpha(currentSettings.idleOpacity, 280L)
    }
  }

  private fun setExpanded(expand: Boolean) {
    if (isExpanded == expand) return
    isExpanded = expand
    mainHandler.removeCallbacks(collapseRunnable)
    mainHandler.removeCallbacks(hideIdleRunnable)

    overlayContainer?.rebuildLayout()
    overlayContainer?.post {
      repositionOverlayToBounds()
      if (expand) {
        overlayContainer?.animateAlpha(1.0f, 150L)
        mainHandler.postDelayed(collapseRunnable, currentSettings.autoHideDelayMs + 2800L)
      } else {
        scheduleIdleHide()
      }
    }
  }

  private fun performHaptic(view: View?) {
    if (currentSettings.hapticEnabled) {
      view?.performHapticFeedback(
        HapticFeedbackConstants.CLOCK_TICK,
        HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
      )
    }
  }

  private fun executeGestureAction(action: GestureAction, sourceView: View?) {
    when (action) {
      GestureAction.VOLUME_UP -> {
        val state =
          volumeController.adjustVolume(
            activeStream,
            AudioManager.ADJUST_RAISE,
            currentSettings.showSystemVolumeUi,
          )
        performHaptic(sourceView)
        if (!currentSettings.showSystemVolumeUi) {
          showHud("${activeStream.shortLabel}: ${state.percent}%")
        }
      }
      GestureAction.VOLUME_DOWN -> {
        val state =
          volumeController.adjustVolume(
            activeStream,
            AudioManager.ADJUST_LOWER,
            currentSettings.showSystemVolumeUi,
          )
        performHaptic(sourceView)
        if (!currentSettings.showSystemVolumeUi) {
          showHud("${activeStream.shortLabel}: ${state.percent}%")
        }
      }
      GestureAction.TOGGLE_MUTE -> {
        val state = volumeController.toggleMute(activeStream, currentSettings.showSystemVolumeUi)
        performHaptic(sourceView)
        val label = if (state.isMuted || state.current == 0) "Đã tắt tiếng" else "Âm: ${state.percent}%"
        showHud(label)
      }
      GestureAction.MEDIA_PLAY_PAUSE -> {
        volumeController.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
        performHaptic(sourceView)
        showHud("Phát / Tạm dừng")
      }
      GestureAction.MEDIA_NEXT -> {
        volumeController.dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
        performHaptic(sourceView)
        showHud("Bài tiếp theo")
      }
      GestureAction.EXPAND_PANEL -> {
        performHaptic(sourceView)
        setExpanded(!isExpanded)
      }
      GestureAction.POWER_MENU -> {
        performHaptic(sourceView)
        handlePowerAction()
      }
      GestureAction.LOCK_SCREEN -> {
        performHaptic(sourceView)
        when (PowerController.triggerLockScreen()) {
          PowerActionResult.Success -> showHud("Đã khóa màn hình")
          PowerActionResult.AccessibilityRequired -> openAppForAccessibility()
          PowerActionResult.Unsupported -> showHud("Cần Android 9+")
        }
      }
      GestureAction.NONE -> Unit
    }
    overlayContainer?.refreshVolumeReadout()
  }

  private fun handlePowerAction() {
    when (PowerController.triggerPowerMenu()) {
      PowerActionResult.Success -> {
        if (isExpanded) setExpanded(false)
      }
      PowerActionResult.AccessibilityRequired,
      PowerActionResult.Unsupported -> openAppForAccessibility()
    }
  }

  private fun openAppForAccessibility() {
    showHud("Mở TouchVol để bật quyền Nguồn")
    val intent =
      Intent(this, MainActivity::class.java).apply {
        action = MainActivity.ACTION_REQUEST_ACCESSIBILITY
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
      }
    startActivity(intent)
  }

  private fun showHud(text: String) {
    mainHandler.removeCallbacks(hideHudRunnable)
    val tv =
      hudView
        ?: TextView(this).apply {
          setTextColor(Color.WHITE)
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
          typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
          setPadding(dp(16f), dp(9f), dp(16f), dp(9f))
          background =
            GradientDrawable().apply {
              shape = GradientDrawable.RECTANGLE
              cornerRadius = dpF(20f)
              setColor(Color.argb(235, 15, 23, 42))
              setStroke(dp(1f), Color.argb(140, 34, 211, 238))
            }
          elevation = dpF(8f)
        }
    tv.text = text

    if (hudView == null) {
      hudView = tv
      val type =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
          WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
          @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        }
      val params =
        WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
              WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT,
          )
          .apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(76f)
          }
      hudParams = params
      runCatching { windowManager.addView(tv, params) }
    }
    mainHandler.postDelayed(hideHudRunnable, 1250L)
  }

  private fun removeHudView() {
    val tv = hudView ?: return
    runCatching { windowManager.removeViewImmediate(tv) }
    hudView = null
    hudParams = null
  }

  @SuppressLint("ViewConstructor")
  private inner class OverlayRootView(context: Context) : FrameLayout(context) {
    private var alphaAnimator: ValueAnimator? = null
    private var percentBadge: TextView? = null
    private var streamLabelView: TextView? = null
    private var muteButtonView: TextView? = null
    private var volumeMeterView: VerticalVolumeMeter? = null

    init {
      isClickable = true
      rebuildLayout()
    }

    fun expectedWidthPx(): Int {
      return when {
        isExpanded -> dp(74f)
        currentSettings.buttonStyle == ButtonStyle.DUAL_PILL -> dp(currentSettings.buttonSizeDp.toFloat())
        else -> dp(22f)
      }
    }

    fun expectedHeightPx(): Int {
      return when {
        isExpanded -> dp(292f)
        currentSettings.buttonStyle == ButtonStyle.DUAL_PILL ->
          dp((currentSettings.buttonSizeDp * 2.35f))
        else -> dp((currentSettings.buttonSizeDp * 1.45f))
      }
    }

    fun animateAlpha(target: Float, durationMs: Long) {
      alphaAnimator?.cancel()
      alphaAnimator =
        ValueAnimator.ofFloat(alpha, target).apply {
          duration = durationMs
          interpolator = DecelerateInterpolator()
          addUpdateListener { alpha = it.animatedValue as Float }
          start()
        }
    }

    fun refreshVolumeReadout() {
      val state = volumeController.getStreamState(activeStream)
      percentBadge?.text = "${state.percent}%"
      streamLabelView?.text = activeStream.shortLabel
      muteButtonView?.text = if (state.isMuted || state.current == 0) "🔇" else "🔊"
      volumeMeterView?.setProgress(state.current.toFloat() / state.max.toFloat())
    }

    override fun onTouchEvent(event: MotionEvent?): Boolean {
      if (event?.action == MotionEvent.ACTION_OUTSIDE && isExpanded) {
        setExpanded(false)
        return true
      }
      return super.onTouchEvent(event)
    }

    fun rebuildLayout() {
      removeAllViews()
      percentBadge = null
      streamLabelView = null
      muteButtonView = null
      volumeMeterView = null

      when {
        isExpanded -> buildExpandedCapsule()
        currentSettings.buttonStyle == ButtonStyle.DUAL_PILL -> buildDualPill()
        else -> buildHiddenEdgePill()
      }
      refreshVolumeReadout()
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildHiddenEdgePill() {
      val pillWidth = dp(20f)
      val pillHeight = dp((currentSettings.buttonSizeDp * 1.48f))
      val isLeft = currentSettings.dockEdge == DockEdge.LEFT

      val handleView =
        object : View(context) {
          private val bgPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(232, 16, 24, 40) }
          private val borderPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
              style = Paint.Style.STROKE
              strokeWidth = dpF(1.2f)
              color = Color.argb(180, 34, 211, 238)
            }
          private val barPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
              color = Color.rgb(34, 211, 238)
              strokeCap = Paint.Cap.ROUND
            }
          private val rect = RectF()
          private val barRect = RectF()

          override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            val radius = dpF(12f)
            if (isLeft) {
              rect.set(-radius, dpF(1f), w - dpF(1f), h - dpF(1f))
            } else {
              rect.set(dpF(1f), dpF(1f), w + radius, h - dpF(1f))
            }
            canvas.drawRoundRect(rect, radius, radius, bgPaint)
            canvas.drawRoundRect(rect, radius, radius, borderPaint)

            val barW = dpF(3.2f)
            val barH = h * 0.44f
            val cx = if (isLeft) w * 0.56f else w * 0.44f
            barRect.set(cx - barW / 2f, (h - barH) / 2f, cx + barW / 2f, (h + barH) / 2f)
            canvas.drawRoundRect(barRect, barW / 2f, barW / 2f, barPaint)
          }
        }

      handleView.setOnTouchListener(QuickGestureTouchListener(isLeftEdge = isLeft))
      addView(handleView, LayoutParams(pillWidth, pillHeight))
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildDualPill() {
      val widthPx = dp(currentSettings.buttonSizeDp.toFloat())
      val container =
        LinearLayout(context).apply {
          orientation = LinearLayout.VERTICAL
          gravity = Gravity.CENTER_HORIZONTAL
          background =
            GradientDrawable().apply {
              shape = GradientDrawable.RECTANGLE
              cornerRadius = dpF(26f)
              setColor(Color.argb(235, 15, 23, 42))
              setStroke(dp(1.2f), Color.argb(160, 56, 189, 248))
            }
          setPadding(dp(4f), dp(6f), dp(4f), dp(6f))
        }

      val btnSize = (widthPx - dp(8f)).coerceAtLeast(dp(36f))
      val plusBtn =
        createRepeatActionButton(
          label = "+",
          textColor = Color.rgb(34, 211, 238),
          direction = AudioManager.ADJUST_RAISE,
          sizePx = btnSize,
        )
      val centerGrip =
        TextView(context).apply {
          text = "•••"
          setTextColor(Color.argb(190, 148, 163, 184))
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
          gravity = Gravity.CENTER
          setOnTouchListener(QuickGestureTouchListener(isLeftEdge = currentSettings.dockEdge == DockEdge.LEFT))
        }
      val minusBtn =
        createRepeatActionButton(
          label = "−",
          textColor = Color.WHITE,
          direction = AudioManager.ADJUST_LOWER,
          sizePx = btnSize,
        )

      container.addView(plusBtn, LinearLayout.LayoutParams(btnSize, btnSize))
      container.addView(centerGrip, LinearLayout.LayoutParams(widthPx - dp(8f), dp(22f)))
      container.addView(minusBtn, LinearLayout.LayoutParams(btnSize, btnSize))

      addView(container, LayoutParams(widthPx, LayoutParams.WRAP_CONTENT))
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun buildExpandedCapsule() {
      val widthPx = dp(72f)
      val container =
        LinearLayout(context).apply {
          orientation = LinearLayout.VERTICAL
          gravity = Gravity.CENTER_HORIZONTAL
          background =
            GradientDrawable().apply {
              shape = GradientDrawable.RECTANGLE
              cornerRadius = dpF(24f)
              setColor(Color.argb(244, 13, 19, 33))
              setStroke(dp(1.4f), Color.argb(190, 34, 211, 238))
            }
          elevation = dpF(12f)
          setPadding(dp(8f), dp(8f), dp(8f), dp(10f))
        }

      // Drag handle to move position along Left/Right edge
      val dragGrip =
        TextView(context).apply {
          text = "≡"
          setTextColor(Color.argb(180, 148, 163, 184))
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
          gravity = Gravity.CENTER
          setOnTouchListener(DragMoveTouchListener())
        }
      container.addView(dragGrip, LinearLayout.LayoutParams(dp(52f), dp(26f)))

      // Stream cycle pill
      val streamPill =
        TextView(context).apply {
          setTextColor(Color.rgb(34, 211, 238))
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
          typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
          gravity = Gravity.CENTER
          background =
            GradientDrawable().apply {
              shape = GradientDrawable.RECTANGLE
              cornerRadius = dpF(10f)
              setColor(Color.argb(40, 34, 211, 238))
            }
          setOnClickListener {
            wakeOverlay()
            performHaptic(this)
            val streams = VolumeStream.entries
            activeStream = streams[(streams.indexOf(activeStream) + 1) % streams.size]
            refreshVolumeReadout()
          }
        }
      streamLabelView = streamPill
      container.addView(
        streamPill,
        LinearLayout.LayoutParams(dp(56f), dp(24f)).apply { bottomMargin = dp(4f) },
      )

      // Live volume percentage
      val pctView =
        TextView(context).apply {
          setTextColor(Color.WHITE)
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
          typeface = Typeface.MONOSPACE
          gravity = Gravity.CENTER
        }
      percentBadge = pctView
      container.addView(
        pctView,
        LinearLayout.LayoutParams(dp(56f), dp(22f)).apply { bottomMargin = dp(6f) },
      )

      // Volume + Button (with long-press repeat)
      val plusBtn =
        createRepeatActionButton(
          label = "+",
          textColor = Color.rgb(34, 211, 238),
          direction = AudioManager.ADJUST_RAISE,
          sizePx = dp(48f),
        )
      container.addView(plusBtn, LinearLayout.LayoutParams(dp(48f), dp(48f)))

      // Visual meter bar
      val meter = VerticalVolumeMeter(context)
      volumeMeterView = meter
      container.addView(
        meter,
        LinearLayout.LayoutParams(dp(10f), dp(42f)).apply {
          topMargin = dp(6f)
          bottomMargin = dp(6f)
        },
      )

      // Volume - Button (with long-press repeat)
      val minusBtn =
        createRepeatActionButton(
          label = "−",
          textColor = Color.WHITE,
          direction = AudioManager.ADJUST_LOWER,
          sizePx = dp(48f),
        )
      container.addView(minusBtn, LinearLayout.LayoutParams(dp(48f), dp(48f)))

      // Bottom utility row: Mute + Power/Reboot
      val bottomRow =
        LinearLayout(context).apply {
          orientation = LinearLayout.HORIZONTAL
          gravity = Gravity.CENTER
        }

      val muteBtn =
        TextView(context).apply {
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
          gravity = Gravity.CENTER
          background = createRoundButtonBg(Color.argb(36, 255, 255, 255))
          setOnClickListener {
            wakeOverlay()
            executeGestureAction(GestureAction.TOGGLE_MUTE, this)
          }
        }
      muteButtonView = muteBtn

      val powerBtn =
        TextView(context).apply {
          text = "⏻"
          setTextColor(Color.rgb(251, 113, 133))
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
          typeface = Typeface.DEFAULT_BOLD
          gravity = Gravity.CENTER
          background = createRoundButtonBg(Color.argb(46, 251, 113, 133))
          setOnClickListener {
            wakeOverlay()
            performHaptic(this)
            handlePowerAction()
          }
        }

      bottomRow.addView(
        muteBtn,
        LinearLayout.LayoutParams(dp(26f), dp(26f)).apply { marginEnd = dp(4f) },
      )
      bottomRow.addView(powerBtn, LinearLayout.LayoutParams(dp(26f), dp(26f)))

      container.addView(
        bottomRow,
        LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, dp(32f)).apply { topMargin = dp(8f) },
      )

      addView(container, LayoutParams(widthPx, LayoutParams.WRAP_CONTENT))
    }

    private fun createRoundButtonBg(fillColor: Int): GradientDrawable {
      return GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(fillColor)
      }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun createRepeatActionButton(
      label: String,
      textColor: Int,
      direction: Int,
      sizePx: Int,
    ): TextView {
      val btn =
        TextView(context).apply {
          text = label
          setTextColor(textColor)
          setTextSize(TypedValue.COMPLEX_UNIT_SP, 24f)
          typeface = Typeface.DEFAULT_BOLD
          gravity = Gravity.CENTER
          background = createRoundButtonBg(Color.argb(30, 255, 255, 255))
        }

      val repeatRunnable =
        object : Runnable {
          override fun run() {
            wakeOverlay()
            val state =
              volumeController.adjustVolume(
                activeStream,
                direction,
                currentSettings.showSystemVolumeUi,
              )
            performHaptic(btn)
            refreshVolumeReadout()
            if (!currentSettings.showSystemVolumeUi && !isExpanded) {
              showHud("${activeStream.shortLabel}: ${state.percent}%")
            }
            mainHandler.postDelayed(this, 120L)
          }
        }

      btn.setOnTouchListener { v, event ->
        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            wakeOverlay()
            v.alpha = 0.65f
            val state =
              volumeController.adjustVolume(
                activeStream,
                direction,
                currentSettings.showSystemVolumeUi,
              )
            performHaptic(v)
            refreshVolumeReadout()
            if (!currentSettings.showSystemVolumeUi && !isExpanded) {
              showHud("${activeStream.shortLabel}: ${state.percent}%")
            }
            mainHandler.postDelayed(repeatRunnable, 360L)
            true
          }
          MotionEvent.ACTION_UP,
          MotionEvent.ACTION_CANCEL -> {
            v.alpha = 1.0f
            mainHandler.removeCallbacks(repeatRunnable)
            true
          }
          else -> false
        }
      }
      return btn
    }

    private inner class QuickGestureTouchListener(private val isLeftEdge: Boolean) :
      OnTouchListener {
      private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop.toFloat()
      private val doubleTapTimeout = ViewConfiguration.getDoubleTapTimeout().toLong()
      private var downX = 0f
      private var downY = 0f
      private var lastSteppedY = 0f
      private var gestureTriggered = false
      private var longPressFired = false
      private var tapCount = 0

      private val longPressRunnable = Runnable {
        if (!gestureTriggered) {
          longPressFired = true
          gestureTriggered = true
          executeGestureAction(currentSettings.longPressAction, overlayContainer)
        }
      }

      private val singleTapConfirmRunnable = Runnable {
        if (tapCount == 1) {
          tapCount = 0
          performHaptic(overlayContainer)
          setExpanded(!isExpanded)
        }
      }

      override fun onTouch(v: View, event: MotionEvent): Boolean {
        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            wakeOverlay()
            downX = event.rawX
            downY = event.rawY
            lastSteppedY = downY
            gestureTriggered = false
            longPressFired = false
            mainHandler.postDelayed(longPressRunnable, 420L)
            return true
          }
          MotionEvent.ACTION_MOVE -> {
            val dx = event.rawX - downX
            val dy = event.rawY - downY
            val stepPx = dpF(24f) / currentSettings.gestureSensitivity

            // Horizontal inward swipe
            val inwardDx = if (isLeftEdge) dx else -dx
            if (!gestureTriggered && inwardDx > dpF(34f) && abs(dx) > abs(dy) * 1.25f) {
              mainHandler.removeCallbacks(longPressRunnable)
              gestureTriggered = true
              tapCount = 0
              mainHandler.removeCallbacks(singleTapConfirmRunnable)
              executeGestureAction(currentSettings.swipeInwardAction, v)
              return true
            }

            // Continuous vertical swipe for volume or custom vertical gesture
            val deltaSinceStep = event.rawY - lastSteppedY
            if (abs(deltaSinceStep) >= stepPx && abs(dy) > touchSlop) {
              mainHandler.removeCallbacks(longPressRunnable)
              gestureTriggered = true
              tapCount = 0
              mainHandler.removeCallbacks(singleTapConfirmRunnable)

              val isUp = deltaSinceStep < 0f
              val mappedAction =
                if (isUp) currentSettings.swipeUpAction else currentSettings.swipeDownAction
              if (
                mappedAction == GestureAction.VOLUME_UP ||
                  mappedAction == GestureAction.VOLUME_DOWN
              ) {
                executeGestureAction(mappedAction, v)
                lastSteppedY = event.rawY
              } else if (!longPressFired) {
                executeGestureAction(mappedAction, v)
                longPressFired = true
              }
            }
            return true
          }
          MotionEvent.ACTION_UP -> {
            mainHandler.removeCallbacks(longPressRunnable)
            if (!gestureTriggered) {
              if (currentSettings.doubleTapAction == GestureAction.NONE) {
                performHaptic(v)
                setExpanded(!isExpanded)
              } else {
                tapCount += 1
                if (tapCount >= 2) {
                  tapCount = 0
                  mainHandler.removeCallbacks(singleTapConfirmRunnable)
                  executeGestureAction(currentSettings.doubleTapAction, v)
                } else {
                  mainHandler.postDelayed(
                    singleTapConfirmRunnable,
                    (doubleTapTimeout * 0.72f).toLong(),
                  )
                }
              }
            }
            wakeOverlay()
            return true
          }
          MotionEvent.ACTION_CANCEL -> {
            mainHandler.removeCallbacks(longPressRunnable)
            wakeOverlay()
            return true
          }
        }
        return false
      }
    }

    private inner class DragMoveTouchListener : OnTouchListener {
      private var startRawX = 0f
      private var startRawY = 0f
      private var startParamX = 0
      private var startParamY = 0

      override fun onTouch(v: View, event: MotionEvent): Boolean {
        val params = overlayParams ?: return false
        when (event.actionMasked) {
          MotionEvent.ACTION_DOWN -> {
            wakeOverlay()
            startRawX = event.rawX
            startRawY = event.rawY
            startParamX = params.x
            startParamY = params.y
            performHaptic(v)
            return true
          }
          MotionEvent.ACTION_MOVE -> {
            wakeOverlay()
            val dx = (event.rawX - startRawX).roundToInt()
            val dy = (event.rawY - startRawY).roundToInt()
            val maxX = (screenWidthPx - width).coerceAtLeast(0)
            val minY = dp(48f)
            val maxY = (screenHeightPx - height - dp(64f)).coerceAtLeast(minY)
            params.x = (startParamX + dx).coerceIn(0, maxX)
            params.y = (startParamY + dy).coerceIn(minY, maxY)
            updateLayoutSafe()
            return true
          }
          MotionEvent.ACTION_UP,
          MotionEvent.ACTION_CANCEL -> {
            val centerX = params.x + width / 2
            val newEdge = if (centerX < screenWidthPx / 2) DockEdge.LEFT else DockEdge.RIGHT
            val newYFraction =
              (params.y.toFloat() / screenHeightPx.toFloat()).coerceIn(0.08f, 0.88f)
            preferences.update {
              it.copy(dockEdge = newEdge, overlayYFraction = newYFraction)
            }
            repositionOverlayToBounds()
            wakeOverlay()
            return true
          }
        }
        return false
      }
    }
  }

  private class VerticalVolumeMeter(context: Context) : View(context) {
    private var progress: Float = 0.5f
    private val trackPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(45, 255, 255, 255) }
    private val fillPaint =
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(34, 211, 238) }
    private val rect = RectF()
    private val fillRect = RectF()

    fun setProgress(value: Float) {
      progress = value.coerceIn(0f, 1f)
      invalidate()
    }

    override fun onDraw(canvas: Canvas) {
      super.onDraw(canvas)
      val w = width.toFloat()
      val h = height.toFloat()
      val r = w / 2f
      rect.set(0f, 0f, w, h)
      canvas.drawRoundRect(rect, r, r, trackPaint)

      val fillH = h * progress
      if (fillH > 0f) {
        fillRect.set(0f, h - fillH, w, h)
        canvas.drawRoundRect(fillRect, r, r, fillPaint)
      }
    }
  }

  companion object {
    const val ACTION_STOP = "com.example.service.ACTION_STOP_OVERLAY"
    const val ACTION_POWER_MENU = "com.example.service.ACTION_POWER_MENU"
    private const val CHANNEL_ID = "touchvol_overlay_channel"
    private const val NOTIFICATION_ID = 4102

    private val _isRunning = MutableStateFlow(false)
    val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

    fun start(context: Context) {
      if (!Settings.canDrawOverlays(context)) return
      val intent = Intent(context, VolumeOverlayService::class.java)
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      val intent = Intent(context, VolumeOverlayService::class.java).apply { action = ACTION_STOP }
      runCatching { context.startService(intent) }
        .onFailure { context.stopService(Intent(context, VolumeOverlayService::class.java)) }
    }
  }
}
