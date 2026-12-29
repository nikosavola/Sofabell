package fi.nikosavola.sofabell.wear

import android.app.Notification
import android.app.NotificationManager
import android.os.Looper
import android.os.Vibrator
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.cue.Rumble
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.TIMER_NOTIFICATION_ID
import fi.nikosavola.sofabell.timer.TimerButton
import fi.nikosavola.sofabell.wear.ui.restColors
import fi.nikosavola.sofabell.wear.ui.workColors
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The service that both apps share, run with the notification of the watch. */
@RunWith(RobolectricTestRunner::class)
class WearTimerServiceTest {
  private val app = ApplicationProvider.getApplicationContext<WearApp>()
  private val vibrator = shadowOf(app.getSystemService<Vibrator>())
  private val service = Robolectric.buildService(WearTimerService::class.java)
  private val plan =
    Plan.DEFAULT.run { copy(work = work.copy(rumble = Rumble.DOUBLE), getReady = false) }

  @After fun stop() = app.timer.stop()

  private fun start(plan: Plan) {
    app.timer.start(plan)
    service.create().startCommand(0, 1)
    pass(0)
  }

  private fun pass(seconds: Long) =
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(seconds))

  private fun title() =
    shadowOf(app.getSystemService<NotificationManager>())
      .getNotification(TIMER_NOTIFICATION_ID)
      ?.extras
      ?.getString("android.title")

  @Test
  fun `a set ends with the vibration picked for it`() {
    start(plan)
    pass(44)
    assertFalse(vibrator.isVibrating)
    assertEquals("Set 1", title())
    pass(1)
    assertTrue(vibrator.isVibrating)
    assertEquals(listOf(0L, 300L, 150L, 300L), vibrator.pattern.toList())
    assertEquals("Rest 1", title())
  }

  @Config(sdk = [37])
  @Test
  fun `Wear OS 7 gets a Live Update in the colour of the phase`() {
    fun shown() =
      checkNotNull(
        shadowOf(app.getSystemService<NotificationManager>())
          .getNotification(TIMER_NOTIFICATION_ID),
      )
    start(plan)
    assertTrue(shown().hasPromotableCharacteristics())
    assertTrue(shown().extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
    assertEquals(workColors.fill.toArgb(), shown().color)
    pass(45)
    assertTrue(shown().hasPromotableCharacteristics())
    assertEquals(restColors.fill.toArgb(), shown().color)
    app.timer.pause()
    pass(0)
    assertFalse(shown().extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
    assertEquals("01:30", shown().extras.getCharSequence(Notification.EXTRA_TEXT))
  }

  @Test
  fun `no vibration means none at the end and none for the ticks`() {
    start(plan.copy(rest = plan.rest.copy(rumble = Rumble.OFF)))
    app.timer.skip()
    pass(0)
    for (second in 1..90) {
      assertFalse("$second", vibrator.isVibrating)
      pass(1)
    }
    assertEquals("Set 2", title())
    assertFalse(vibrator.isVibrating)
  }

  @Test
  fun `stopping takes the service and its notification away`() {
    start(plan)
    assertNotNull(shadowOf(service.get()).lastForegroundNotification)
    app.timer.press(TimerButton.PAUSE)
    pass(300)
    assertFalse(shadowOf(service.get()).isStoppedBySelf)
    app.timer.stop()
    pass(0)
    assertTrue(shadowOf(service.get()).isStoppedBySelf)
    assertTrue(shadowOf(service.get()).isForegroundStopped)
  }
}
