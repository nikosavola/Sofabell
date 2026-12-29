package fi.nikosavola.sofabell.timer

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.os.Looper
import androidx.core.content.getSystemService
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.MainActivity
import fi.nikosavola.sofabell.R
import fi.nikosavola.sofabell.SofabellApp
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowChoreographer

/** When the card pops up over other apps, on a version where the plain look is another one. */
@Config(sdk = [36])
@RunWith(RobolectricTestRunner::class)
class TimerServiceTest {
  private val app = ApplicationProvider.getApplicationContext<SofabellApp>()
  private val service = Robolectric.buildService(TimerService::class.java)
  // Robolectric doesn't move it along with the activities.
  private val process = ProcessLifecycleOwner.get().lifecycle as LifecycleRegistry

  @Before
  fun open() {
    shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    process.currentState = Lifecycle.State.RESUMED
  }

  @After
  fun close() {
    app.timer.stop()
    process.currentState = Lifecycle.State.CREATED
  }

  private fun start() {
    app.timer.start(Plan.DEFAULT.copy(getReady = false))
    service.create().startCommand(0, 1)
    pass(0)
  }

  private fun pass(millis: Long) =
    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(millis))

  private fun leave() {
    process.currentState = Lifecycle.State.CREATED
    pass(100)
  }

  private fun shown(): Notification? =
    shadowOf(app.getSystemService<NotificationManager>()).getNotification(TIMER_NOTIFICATION_ID)

  private val isCard: Boolean
    get() = shown()?.headsUpContentView?.layoutId == R.layout.notification_card

  @Test
  fun `the app on screen never gets the card`() {
    start()
    assertEquals(false, isCard)
    pass(45_500)
    assertEquals("Rest 1", shown()?.extras?.getString(Notification.EXTRA_TITLE))
    assertEquals(false, isCard)
  }

  @Test
  fun `the card comes up on leaving and at every change, and goes away again`() {
    start()
    leave()
    assertEquals("on leaving", true, isCard)
    pass(6_500)
    assertEquals("later", false, isCard)
    pass(39_000)
    assertEquals("at the end of the set", true, isCard)
    pass(6_500)
    assertEquals("in the rest", false, isCard)
  }

  @Test
  fun `the notification is on the quiet channel only while the app is open`() {
    fun importance() =
      app
        .getSystemService<NotificationManager>()
        ?.getNotificationChannel(shown()?.channelId)
        ?.importance
    start()
    assertEquals("at the start", NotificationManager.IMPORTANCE_LOW, importance())
    pass(45_500)
    assertEquals("in the rest", NotificationManager.IMPORTANCE_LOW, importance())
    leave()
    assertEquals("on leaving", NotificationManager.IMPORTANCE_HIGH, importance())
    pass(6_500)
    assertEquals("later", NotificationManager.IMPORTANCE_HIGH, importance())
    process.currentState = Lifecycle.State.RESUMED
    pass(100)
    assertEquals("back in the app", NotificationManager.IMPORTANCE_LOW, importance())
  }

  @Test fun `the bar moves with new notifications`() = checkUpdates(expected = true)

  @Config(sdk = [37])
  @Test
  fun `Android 17 counts down without new notifications`() = checkUpdates(expected = false)

  private fun checkUpdates(expected: Boolean) {
    start()
    val first = shown()
    pass(10_000)
    assertEquals(expected, shown() !== first)
  }

  @Test
  fun `a button in the plain notification keeps it plain`() {
    start()
    leave()
    pass(6_500)
    app.timer.press(TimerButton.PAUSE)
    pass(100)
    assertEquals(false, isCard)
  }

  @Test
  fun `a button on the card keeps the card`() {
    start()
    leave()
    app.timer.press(TimerButton.PAUSE)
    pass(5_500)
    assertEquals(true, isCard)
  }

  @Test
  fun `coming back to a running timer starts the service again, for its sounds`() {
    fun nextService() = shadowOf(app).nextStartedService?.component?.className
    ActivityScenario.launch(MainActivity::class.java).use { activity ->
      // The running screen draws all the time. Without a break between frames, idling never ends.
      ShadowChoreographer.setPaused(true)
      ShadowChoreographer.setFrameDelay(Duration.ofMillis(100))
      assertNull(nextService())
      activity.moveToState(Lifecycle.State.CREATED)
      app.timer.start(Plan.DEFAULT)
      activity.moveToState(Lifecycle.State.RESUMED)
      assertEquals(TimerService::class.java.name, nextService())
    }
  }
}
