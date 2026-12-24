package fi.nikosavola.kellotus.timer

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import fi.nikosavola.kellotus.KellotusApp
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

private const val WAKE_LOCK_TAG = "kellotus:timer"
private val WAKE_LOCK_MARGIN = 5.seconds

/** Keeps the timer going and plays the sounds while the app is in the background. */
class TimerService : LifecycleService() {
  private val app by lazy { application as KellotusApp }
  private val notifications by lazy { TimerNotifications(this) }
  private val wakeLock by lazy {
    checkNotNull(getSystemService<PowerManager>())
      .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG)
      .apply { setReferenceCounted(false) }
  }
  private var lastStartId = 0

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    super.onStartCommand(intent, flags, startId)
    val isFirstStart = lastStartId == 0
    lastStartId = startId
    // Only here, with the app on screen. Calling it again from the background would take away the
    // service's while-in-use access, and Android 17 then mutes the sounds.
    ServiceCompat.startForeground(
      this,
      TimerNotifications.ID,
      notifications.build(app.timer.session.value, app.timer.now(), quiet = true),
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST,
    )
    if (isFirstStart) observe()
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
    lifecycleScope.launch { app.isVisible.drop(1).collect { showNotification() } }
  }

  private suspend fun run(session: Session?) {
    if (session == null) {
      ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
      // The id keeps the service alive when a new session was started in the meantime.
      stopSelf(lastStartId)
      return
    }
    if (session.isPaused) wakeLock.release()
    session.follow(
      now = app.timer.now,
      onStart = {
        if (!session.isPaused) stayAwake(it.remaining)
        showNotification()
      },
      onEnd = { app.cues.play(session.plan[it.phase].cue, vibrateFor = it.phase) },
    )
  }

  private fun stayAwake(duration: Duration) {
    wakeLock.acquire((duration + WAKE_LOCK_MARGIN).inWholeMilliseconds)
  }

  private fun showNotification() {
    val session = app.timer.session.value ?: return
    notifications.show(session, app.timer.now(), quiet = app.isVisible.value)
  }

  companion object {
    /** Call with the app on screen. */
    fun start(context: Context) {
      ContextCompat.startForegroundService(context, Intent(context, TimerService::class.java))
    }
  }
}
