package fi.nikosavola.sofabell.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import fi.nikosavola.sofabell.TimerApp
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val WAKE_LOCK_TAG = "sofabell:timer"
private val WAKE_LOCK_MARGIN = 5.seconds

/**
 * Keeps the timer going with its sounds and vibrations while the app is in the background or the
 * screen is off. The apps only differ in the notification.
 */
abstract class SessionService : LifecycleService() {
  private val app by lazy { application as TimerApp }
  private val wakeLock by lazy {
    checkNotNull(getSystemService<PowerManager>())
      .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
      .apply { setReferenceCounted(false) }
  }
  private var lastStartId = 0

  /** The notification to start with. The session is null when it has already ended. */
  protected abstract fun firstNotification(session: Session?): Notification

  /** A phase has started, or the user has pressed a button. Only the first is [byItself]. */
  protected abstract fun onPhase(session: Session, byItself: Boolean)

  protected open fun onTick(secondsLeft: Int) = Unit

  protected open fun onFirstStart() = Unit

  protected open fun onFinish() = Unit

  // The manifests of the two apps have the type.
  @SuppressLint("ForegroundServiceType")
  final override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    super.onStartCommand(intent, flags, startId)
    val isFirstStart = lastStartId == 0
    lastStartId = startId
    // Only here. Calling it again from the background would take away the service's while-in-use
    // access, and Android 17 then mutes the sounds.
    ServiceCompat.startForeground(
      this,
      TIMER_NOTIFICATION_ID,
      firstNotification(app.timer.session.value),
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST,
    )
    if (isFirstStart) {
      lifecycleScope.launch { app.timer.session.collectLatest { run(it) } }
      onFirstStart()
    }
    // The session can end before this start gets here.
    if (app.timer.session.value == null) finish()
    // Restarted by the system, the service would have no session and no right to play sounds.
    return START_NOT_STICKY
  }

  override fun onDestroy() {
    wakeLock.release()
    super.onDestroy()
  }

  private suspend fun run(session: Session?) {
    if (session == null) {
      finish()
      return
    }
    if (session.isPaused) wakeLock.release()
    var byItself = false
    session.follow(
      now = app.timer.now,
      onStart = {
        if (!session.isPaused) {
          wakeLock.acquire((it.remaining + WAKE_LOCK_MARGIN).inWholeMilliseconds)
        }
        onPhase(session, byItself)
      },
      onTick = { secondsLeft ->
        app.cues.tick(session.plan)
        onTick(secondsLeft)
      },
      onEnd = {
        app.cues.end(it.phase, session.plan)
        byItself = true
      },
    )
  }

  private fun finish() {
    onFinish()
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    // The id keeps the service alive when a new session was started in the meantime.
    stopSelf(lastStartId)
  }
}
