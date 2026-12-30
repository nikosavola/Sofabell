package fi.nikosavola.sofabell.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Looper
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.content.getSystemService
import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.R
import fi.nikosavola.sofabell.SofabellApp
import java.time.Duration as JavaDuration
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toKotlinDuration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

@RunWith(RobolectricTestRunner::class)
class TimerNotificationsTest {
  private val context = ApplicationProvider.getApplicationContext<Context>()
  private val timer = (context as SofabellApp).timer
  private val notifications = TimerNotifications(context, isAppVisible = { false })
  private val session = Session(Plan.DEFAULT, startedAt = 100.seconds)

  private fun Notification.hasCountdown() =
    extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) &&
      extras.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN)

  @Test
  fun `a running timer counts down by itself to the end of the phase`() {
    val notification = notifications.liveUpdate(session, now = 110.seconds)
    val millisLeft = notification.`when` - System.currentTimeMillis()
    assertTrue(notification.hasCountdown())
    // Rounded down by the system, this reads 0:35.
    assertEquals(35.9, millisLeft / 1_000.0, 0.5)
  }

  @Config(sdk = [37])
  @Test
  fun `the status bar gets a Live Update for every state`() {
    for (shown in listOf(session, session.pause(110.seconds))) {
      assertTrue(notifications.ongoing(shown, 110.seconds).hasPromotableCharacteristics())
    }
    val card = notifications.card(session, 110.seconds, silent = false)
    assertFalse(card.hasPromotableCharacteristics())
  }

  @Config(sdk = [37])
  @Test
  fun `Android 17 shows the time left and what comes next`() {
    fun timesAt(now: Duration, session: Session = this.session): List<Pair<String, Duration?>> {
      val shown = notifications.liveUpdate(session, now)
      assertFalse(shown.hasCountdown())
      val style = Notification.Builder.recoverBuilder(context, shown).style
      return (style as Notification.MetricStyle).metrics.map {
        val time = it.value as Notification.Metric.TimeDifference
        val length = time.pausedDuration?.toKotlinDuration()
        it.label.toString() to (length ?: time.zeroElapsedRealtime?.milliseconds)
      }
    }
    val setEnd = 145.seconds + ROUND_UP
    val restEnd = 235.seconds + ROUND_UP
    val firstSet = 100.seconds + ROUND_UP
    assertEquals(listOf("Left" to firstSet, "Set 1" to 45.seconds), timesAt(96.seconds))
    assertEquals(listOf("Left" to setEnd, "Rest" to 90.seconds), timesAt(110.seconds))
    assertEquals(listOf("Left" to restEnd, "Set 2" to 45.seconds), timesAt(150.seconds))
    val paused = session.pause(110.seconds)
    val left = 35.seconds + ROUND_UP
    assertEquals(listOf("Left" to left, "Rest" to 90.seconds), timesAt(500.seconds, paused))
  }

  @Test
  fun `a timer channel that is off stays the only one`() = checkOnlyTimerChannel(TIMER_CHANNEL_ID)

  @Test fun `a quiet channel that is off is not used`() = checkOnlyTimerChannel(QUIET_CHANNEL_ID)

  private fun checkOnlyTimerChannel(off: String) {
    val manager = checkNotNull(context.getSystemService<NotificationManager>())
    manager.deleteNotificationChannel(off)
    manager.createNotificationChannel(
      NotificationChannel(off, off, NotificationManager.IMPORTANCE_NONE),
    )
    val inApp = TimerNotifications(context, isAppVisible = { true })
    assertEquals(TIMER_CHANNEL_ID, inApp.ongoing(session, 110.seconds).channelId)
  }

  @Test
  fun `a paused timer shows the time that is left`() {
    val paused = session.pause(110.seconds)
    val notification = notifications.liveUpdate(paused, now = 500.seconds)
    assertFalse(notification.hasCountdown())
    assertEquals("00:35", notification.extras.getCharSequence(Notification.EXTRA_TEXT))
  }

  @Test
  fun `a paused card keeps its time however long the pause`() {
    val start = timer.now()
    val paused = Session(Plan.DEFAULT, start).pause(start + 10.seconds)
    ShadowSystemClock.advanceBy(JavaDuration.ofMinutes(5))
    val card = notifications.card(paused, timer.now(), silent = false).headsUpContentView
    val time = card.apply(context, FrameLayout(context)).findViewById<TextView>(R.id.card_time)
    assertEquals("00:35", time.text)
  }

  @Test
  fun `the end of a rest and the time to get ready show the set that is coming`() {
    fun titleAt(now: Duration) =
      notifications.liveUpdate(session, now).extras.getCharSequence(Notification.EXTRA_TITLE)
    val setAndRest = Plan.DEFAULT.run { work.length + rest.length }
    assertEquals("Get ready 1", titleAt(96.seconds))
    assertEquals("Set 1", titleAt(100.seconds))
    assertEquals("Rest 1", titleAt(100.seconds + setAndRest - 4.seconds))
    assertEquals("Get ready 2", titleAt(100.seconds + setAndRest - 3.seconds))
  }

  @Test
  fun `the bar waits for the first set`() {
    fun progressAt(now: Duration) =
      notifications.liveUpdate(session, now).extras.getInt(Notification.EXTRA_PROGRESS)
    assertEquals(0, progressAt(96.seconds))
    assertEquals(4, progressAt(104.seconds))
    assertEquals(47, progressAt(147.seconds))
  }

  @Test
  fun `the buttons control the timer`() = checkButtons { session, button ->
    notifications.liveUpdate(session, timer.now()).actions[button].actionIntent.send()
  }

  @Test
  fun `the buttons of the card control the timer`() = checkButtons { session, button ->
    val card = notifications.card(session, timer.now(), silent = false).headsUpContentView
    val views = card.apply(context, FrameLayout(context))
    views.findViewById<View>(listOf(R.id.card_main, R.id.card_side)[button]).performClick()
  }

  private fun checkButtons(press: (Session, Int) -> Unit) {
    fun pressAndWait(button: Int): Session? {
      press(checkNotNull(timer.session.value), button)
      shadowOf(Looper.getMainLooper()).idle()
      return timer.session.value
    }
    timer.start(Plan.DEFAULT.copy(getReady = false))
    assertEquals(Phase.REST, pressAndWait(1)?.momentAt(timer.now())?.phase)
    assertTrue(pressAndWait(0)?.isPaused == true)
    assertNull(pressAndWait(1))
  }
}
