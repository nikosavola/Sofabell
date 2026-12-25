package fi.nikosavola.sofabell.wear

import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.PowerManager
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.follow
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val WAKE_LOCK_TAG = "sofabell:timer"
private val WAKE_LOCK_MARGIN = 5.seconds

/** Keeps the timer going, and vibrates and plays the sounds with the screen off. */
class WearTimerService : LifecycleService() {
  private val app by lazy { application as WearApp }
  private val notification by lazy { OngoingTimer(this) }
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
    // Only here, because calling it again from the background mutes the sounds on Android 17.
    ServiceCompat.startForeground(
      this,
      OngoingTimer.ID,
      notification.build(app.timer.session.value, app.timer.now()),
      ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST,
    )
    if (isFirstStart) lifecycleScope.launch { app.timer.session.collectLatest { run(it) } }
    // The session can end before this start gets here.
    if (app.timer.session.value == null) finish()
    // Restarted by the system, the service would have no session.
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
    session.follow(
      now = app.timer.now,
      onStart = {
        if (!session.isPaused) {
          wakeLock.acquire((it.remaining + WAKE_LOCK_MARGIN).inWholeMilliseconds)
        }
        notification.show(session, app.timer.now())
      },
      onTick = { app.cues.tick() },
      onEnd = { app.cues.play(session.plan[it.phase].cue, vibrateFor = it.phase) },
    )
  }

  private fun finish() {
    ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
    // The id keeps the service alive when a new session was started in the meantime.
    stopSelf(lastStartId)
  }

  companion object {
    /** Call with the app on screen. */
    fun start(context: Context) {
      ContextCompat.startForegroundService(context, Intent(context, WearTimerService::class.java))
    }
  }
}
