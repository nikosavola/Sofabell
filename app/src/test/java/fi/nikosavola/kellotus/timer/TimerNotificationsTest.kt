package fi.nikosavola.kellotus.timer

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.kellotus.KellotusApp
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class TimerNotificationsTest {
  private val context = ApplicationProvider.getApplicationContext<Context>()
  private val notifications = TimerNotifications(context)
  private val session = Session(Plan.DEFAULT, startedAt = 100.seconds)

  private fun Notification.hasCountdown() =
    extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) &&
      extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN)

  @Test
  fun `a running timer counts down by itself to the end of the phase`() {
    val notification = notifications.build(session, now = 110.seconds, quiet = true)
    val millisLeft = notification.`when` - System.currentTimeMillis()
    assertTrue(notification.hasCountdown())
    // Rounded down by the system, this reads 0:35.
    assertEquals(35.9, millisLeft / 1_000.0, 0.5)
  }

  @Test
  fun `a paused timer shows the time that is left`() {
    val paused = session.pause(110.seconds)
    val notification = notifications.build(paused, now = 500.seconds, quiet = true)
    assertFalse(notification.hasCountdown())
    assertEquals("0:35", notification.extras.getCharSequence(Notification.EXTRA_TEXT))
  }

  @Test
  fun `the buttons control the timer`() {
    val timer = (context as KellotusApp).timer
    timer.start(Plan.DEFAULT)
    val (pause, skip, stop) =
      notifications.build(timer.session.value, timer.now(), quiet = true).actions.map {
        it.actionIntent
      }
    press(pause)
    assertTrue(timer.session.value?.isPaused == true)
    press(skip)
    assertEquals(Phase.REST, timer.session.value?.momentAt(timer.now())?.phase)
    press(stop)
    assertNull(timer.session.value)
  }

  private fun press(button: PendingIntent) {
    button.send()
    shadowOf(Looper.getMainLooper()).idle()
  }
}
