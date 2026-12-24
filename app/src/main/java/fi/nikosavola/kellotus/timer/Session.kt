package fi.nikosavola.kellotus.timer

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

/** Where a session is at one point in time. Times are since boot. */
data class Moment(
  val phase: Phase,
  val set: Int,
  val length: Duration,
  val remaining: Duration,
  val endsAt: Duration,
) {
  /** From 1 at the start of the phase down to 0 at its end. */
  val fractionLeft: Float
    get() = (remaining / length).toFloat()
}

/**
 * A plan repeating since [startedAt]. Every phase is worked out from that one time, so a late
 * wakeup never pushes the later phases back.
 */
data class Session(val plan: Plan, val startedAt: Duration, val pausedAt: Duration? = null) {
  val isPaused: Boolean
    get() = pausedAt != null

  fun momentAt(now: Duration): Moment {
    val time = pausedAt ?: now
    val elapsed = (time - startedAt).inWholeMilliseconds.coerceAtLeast(0)
    val work = plan.work.length.inWholeMilliseconds
    val cycle = work + plan.rest.length.inWholeMilliseconds
    val intoCycle = elapsed % cycle
    val phase = if (intoCycle < work) Phase.WORK else Phase.REST
    val remaining = ((if (phase == Phase.WORK) work else cycle) - intoCycle).milliseconds
    return Moment(
      phase = phase,
      set = (elapsed / cycle).toInt() + 1,
      length = plan[phase].length,
      remaining = remaining,
      endsAt = time + remaining,
    )
  }

  fun pause(now: Duration): Session = if (isPaused) this else copy(pausedAt = now)

  fun resume(now: Duration): Session =
    if (pausedAt == null) this else copy(startedAt = startedAt + (now - pausedAt), pausedAt = null)

  /** Jumps to the start of the next phase. */
  fun skip(now: Duration): Session = copy(startedAt = startedAt - momentAt(now).remaining)
}

/** Reports each phase as it starts and as it ends, for as long as the session runs. */
suspend fun Session.follow(
  now: () -> Duration,
  onStart: (Moment) -> Unit,
  onEnd: (Moment) -> Unit,
) {
  while (true) {
    val moment = momentAt(now())
    onStart(moment)
    if (isPaused) return
    // A delay can end a millisecond early on this clock, which would end the same phase twice.
    while (now() < moment.endsAt) delay(moment.endsAt - now())
    onEnd(moment)
  }
}
