package fi.nikosavola.sofabell.timer

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import fi.nikosavola.sofabell.SofabellApp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val WAKE_LOCK_TAG = "sofabell:timer"
private val WAKE_LOCK_MARGIN = 5.seconds

/** A little longer than Android keeps a notification over other apps. */
private val POP_UP_TIME = 6.seconds
private const val BAR_STEPS = 60

/** Keeps the timer going and plays the sounds while the app is in the background. */
class TimerService : LifecycleService() {
  private val app by lazy { application as SofabellApp }
  private val notifications by lazy { TimerNotifications(this) }
  private val wakeLock by lazy {
    power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
      setReferenceCounted(false)
    }
  }
  private val power by lazy { checkNotNull(getSystemService<PowerManager>()) }
  private val keyguard by lazy { checkNotNull(getSystemService<KeyguardManager>()) }
  private var lastStartId = 0
  private var showing: Job? = null

  /** Until this time the notification looks like the card that popped up. */
  private var cardUntil = Duration.ZERO

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    super.onStartCommand(intent, flags, startId)
    val isFirstStart = lastStartId == 0
    lastStartId = startId
    // Only here. Calling it again from the background would take away the service's while-in-use
    // access, and Android 17 then mutes the sounds.
    ServiceCompat.startForeground(
      this,
      TimerNotifications.ID,
      notifications.ongoing(app.timer.session.value, app.timer.now()),
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST,
    )
    if (isFirstStart) observe()
    // The session can end before this start gets here.
    if (app.timer.session.value == null) finish()
    // Restarted by the system, the service would have no session and no right to play sounds.
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    wakeLock.release()
    super.onDestroy()
  }

  private fun observe() {
    lifecycleScope.launch { app.timer.session.collectLatest { run(it) } }
    // Leaving the app brings the timer up at the top of the screen, and returning hides it.
    lifecycleScope.launch { app.isVisible.drop(1).collect { showNotification(popUp = !it) } }
  }

  private suspend fun run(session: Session?) {
    if (session == null) {
      finish()
      return
    }
    if (session.isPaused) wakeLock.release()
    // Only for a phase that starts by itself. After a button, nothing should move under the finger.
    var popUp = false
    session.follow(
      now = app.timer.now,
      onStart = {
        if (!session.isPaused) stayAwake(it.remaining)
        showNotification(popUp)
      },
      onTick = { secondsLeft ->
        app.cues.tick()
        if (secondsLeft == TICKS) showNotification(popUp = true)
      },
      onEnd = {
        app.cues.play(session.plan[it.phase].cue, vibrateFor = it.phase)
        popUp = true
      },
    )
  }

  private fun finish() {
    showing?.cancel()
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    // The id keeps the service alive when a new session was started in the meantime.
    stopSelf(lastStartId)
  }

  private fun stayAwake(duration: Duration) {
    wakeLock.acquire((duration + WAKE_LOCK_MARGIN).inWholeMilliseconds)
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
