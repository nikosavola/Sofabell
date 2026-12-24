package fi.nikosavola.kellotus.timer

import android.os.SystemClock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** The running session, shared by the screen, the service and the notification buttons. */
class GymTimer(val now: () -> Duration = { SystemClock.elapsedRealtime().milliseconds }) {
  val session: StateFlow<Session?>
    field = MutableStateFlow<Session?>(null)

  fun start(plan: Plan) {
    session.value = Session(plan, startedAt = now())
  }

  fun pause() {
    session.update { it?.pause(now()) }
  }

  fun resume() {
    session.update { it?.resume(now()) }
  }

  fun togglePause() {
    session.update { it?.run { if (isPaused) resume(now()) else pause(now()) } }
  }

  fun skip() {
    session.update { it?.skip(now()) }
  }

  fun stop() {
    session.value = null
  }
}
