package com.example.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import com.example.data.VolumeStream
import kotlin.math.roundToInt
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

data class StreamVolumeState(
  val stream: VolumeStream,
  val current: Int,
  val max: Int,
  val isMuted: Boolean,
) {
  val percent: Int
    get() = if (max <= 0) 0 else ((current.toFloat() / max.toFloat()) * 100f).roundToInt()
}

class VolumeController(private val context: Context) {
  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

  fun getStreamState(stream: VolumeStream): StreamVolumeState {
    val max = audioManager.getStreamMaxVolume(stream.audioStreamType).coerceAtLeast(1)
    val current = audioManager.getStreamVolume(stream.audioStreamType).coerceIn(0, max)
    val isMuted =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        audioManager.isStreamMute(stream.audioStreamType) || current == 0
      } else {
        current == 0
      }
    return StreamVolumeState(stream = stream, current = current, max = max, isMuted = isMuted)
  }

  fun getAllStreams(): List<StreamVolumeState> {
    return VolumeStream.entries.map { getStreamState(it) }
  }

  fun adjustVolume(
    stream: VolumeStream,
    direction: Int,
    showSystemUi: Boolean,
  ): StreamVolumeState {
    val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
    runCatching {
      audioManager.adjustStreamVolume(stream.audioStreamType, direction, flags)
    }
    return getStreamState(stream)
  }

  fun setVolume(
    stream: VolumeStream,
    level: Int,
    showSystemUi: Boolean,
  ): StreamVolumeState {
    val max = audioManager.getStreamMaxVolume(stream.audioStreamType).coerceAtLeast(1)
    val clamped = level.coerceIn(0, max)
    val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
    runCatching {
      audioManager.setStreamVolume(stream.audioStreamType, clamped, flags)
    }
    return getStreamState(stream)
  }

  fun toggleMute(stream: VolumeStream, showSystemUi: Boolean): StreamVolumeState {
    val state = getStreamState(stream)
    val direction =
      if (state.isMuted || state.current == 0) {
        AudioManager.ADJUST_UNMUTE
      } else {
        AudioManager.ADJUST_MUTE
      }
    val flags = if (showSystemUi) AudioManager.FLAG_SHOW_UI else 0
    runCatching {
      audioManager.adjustStreamVolume(stream.audioStreamType, direction, flags)
      // Fallback for devices where ADJUST_UNMUTE keeps 0 volume
      if (direction == AudioManager.ADJUST_UNMUTE && getStreamState(stream).current == 0) {
        val fallback = (state.max * 0.35f).roundToInt().coerceAtLeast(1)
        audioManager.setStreamVolume(stream.audioStreamType, fallback, flags)
      }
    }
    return getStreamState(stream)
  }

  fun dispatchMediaKey(keyCode: Int) {
    val eventTime = SystemClock.uptimeMillis()
    val downEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_DOWN, keyCode, 0)
    val upEvent = KeyEvent(eventTime, eventTime, KeyEvent.ACTION_UP, keyCode, 0)
    runCatching {
      audioManager.dispatchMediaKeyEvent(downEvent)
      audioManager.dispatchMediaKeyEvent(upEvent)
    }
  }

  fun observeVolumeChanges(): Flow<Unit> = callbackFlow {
    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
          trySend(Unit)
        }
      }
    val observer =
      object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
          trySend(Unit)
        }
      }

    val filter = IntentFilter("android.media.VOLUME_CHANGED_ACTION")
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
      @Suppress("UnspecifiedRegisterReceiverFlag")
      context.registerReceiver(receiver, filter)
    }
    context.contentResolver.registerContentObserver(
      Settings.System.CONTENT_URI,
      true,
      observer,
    )

    trySend(Unit)

    awaitClose {
      runCatching { context.unregisterReceiver(receiver) }
      runCatching { context.contentResolver.unregisterContentObserver(observer) }
    }
  }
}
