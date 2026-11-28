package com.example

import android.content.Context
import android.media.AudioManager
import androidx.test.core.app.ApplicationProvider
import com.example.audio.VolumeController
import com.example.data.ButtonStyle
import com.example.data.DockEdge
import com.example.data.GestureAction
import com.example.data.TouchVolPreferences
import com.example.data.VolumeStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `app name matches TouchVol`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("TouchVol", appName)
  }

  @Test
  fun `preferences persist hidden button and gesture config`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val prefs = TouchVolPreferences.get(context)

    prefs.update {
      it.copy(
        dockEdge = DockEdge.LEFT,
        buttonStyle = ButtonStyle.DUAL_PILL,
        idleOpacity = 0.15f,
        autoPowerOnLaunch = true,
        swipeInwardAction = GestureAction.MEDIA_NEXT,
      )
    }

    val saved = prefs.current()
    assertEquals(DockEdge.LEFT, saved.dockEdge)
    assertEquals(ButtonStyle.DUAL_PILL, saved.buttonStyle)
    assertEquals(0.15f, saved.idleOpacity, 0.01f)
    assertTrue(saved.autoPowerOnLaunch)
    assertEquals(GestureAction.MEDIA_NEXT, saved.swipeInwardAction)
  }

  @Test
  fun `volume controller adjusts music stream cleanly`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val controller = VolumeController(context)
    val initial = controller.setVolume(VolumeStream.MUSIC, 5, showSystemUi = false)
    assertEquals(5, initial.current)

    val raised =
      controller.adjustVolume(VolumeStream.MUSIC, AudioManager.ADJUST_RAISE, showSystemUi = false)
    assertTrue(raised.current >= initial.current)
  }
}
