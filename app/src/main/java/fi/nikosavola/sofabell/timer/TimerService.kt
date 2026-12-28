package fi.nikosavola.sofabell.timer

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.lifecycleScope
import fi.nikosavola.sofabell.SofabellApp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** A little longer than Android keeps a notification over other apps. */
private val POP_UP_TIME = 6.seconds
private const val BAR_STEPS = 60

/** Shows the running timer in the notifications, and at the top of the screen over other apps. */
class TimerService : SessionService() {
  private val app by lazy { application as SofabellApp }
  private val notifications by lazy { TimerNotifications(this, app.isVisible::value) }
  private val power by lazy { checkNotNull(getSystemService<PowerManager>()) }
  private val keyguard by lazy { checkNotNull(getSystemService<KeyguardManager>()) }
  private var showing: Job? = null

  /** Until this time the notification looks like the card that popped up. */
  private var cardUntil = Duration.ZERO

  override fun firstNotification(session: Session?) =
    notifications.ongoing(session, app.timer.now())

  override fun onFirstStart() {
    // Leaving the app brings the timer up at the top of the screen, and returning hides it.
    lifecycleScope.launch { app.isVisible.drop(1).collect { showNotification(popUp = !it) } }
  }

  // After a button, nothing should move under the finger.
  override fun onPhase(session: Session, byItself: Boolean) = showNotification(popUp = byItself)

  override fun onTick(secondsLeft: Int) {
    if (secondsLeft == TICKS) showNotification(popUp = true)
  }

  override fun onFinish() {
    showing?.cancel()
  }

  private fun showNotification(popUp: Boolean) {
    val session = app.timer.session.value ?: return
    val start = app.timer.now()
    val hasPoppedUp = cardUntil > start
    // A press on the card keeps it up. Without it the next tap would land on the app below.
    cardUntil = if (isInOtherApp() && (popUp || hasPoppedUp)) start + POP_UP_TIME else start
    showing?.cancel()
    showing = lifecycleScope.launch {
      if (cardUntil > start) {
        notifications.show(notifications.card(session, start, silent = false))
        delay(cardUntil - start)
        // Swiped away in the meantime.
        if (!notifications.isShown) return@launch
      }
      notifications.show(notifications.ongoing(session, app.timer.now()))
      if (notifications.hasLiveUpdates && !session.isPaused) moveBar(session)
    }
  }

  private fun isInOtherApp() =
    !app.isVisible.value && power.isInteractive && !keyguard.isKeyguardLocked

  /** The countdown runs by itself, but the bar only moves with a new notification. */
  private suspend fun moveBar(session: Session) {
    val step = (session.momentAt(app.timer.now()).length / BAR_STEPS).coerceAtLeast(1.seconds)
    while (true) {
      delay(step)
      if (power.isInteractive && notifications.isShown) {
        notifications.show(notifications.ongoing(session, app.timer.now()))
      }
    }
  }

  companion object {
    /**
     * Call with the app on screen, or from the background for a new session only. Android 17 mutes
     * that one until this is called again with the app on screen.
     */
    fun start(context: Context) {
      ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
    }
  }
}
