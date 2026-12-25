package fi.nikosavola.sofabell.timer

import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

/** The time to get ready before the first set. */
val LEAD_IN: Duration = 5.seconds

/** The seconds before a set that have a tick each. */
internal const val TICKS = 3
private val RUN_UP = TICKS.seconds

/**
 * Where a session is at one point in time. Times are since boot. The time to get ready is the rest
 * of set 0.
 */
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

  val isLeadIn: Boolean
    get() = set == 0

  /** Whether a set is about to start, before the first one or after a rest. */
  val isRunUp: Boolean
    get() = phase == Phase.REST && (isLeadIn || remaining <= RUN_UP)

  /** From 0 up to 1 over the last seconds before a set. */
  val runUp: Float
    get() = if (isRunUp) (1 - remaining / RUN_UP).toFloat().coerceAtLeast(0f) else 0f
}

/**
 * A plan repeating since [startedAt], with the time to get ready before that. Every phase is worked
 * out from that one time, so a late wakeup never pushes the later phases back.
 */
data class Session(val plan: Plan, val startedAt: Duration, val pausedAt: Duration? = null) {
  val isPaused: Boolean
    get() = pausedAt != null

  fun momentAt(now: Duration): Moment {
    val time = pausedAt ?: now
    val elapsed = (time - startedAt).inWholeMilliseconds
    if (elapsed < 0) {
      return Moment(Phase.REST, set = 0, LEAD_IN, remaining = -elapsed.milliseconds, startedAt)
    }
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

/**
 * Reports each phase as it starts and as it ends, and the last seconds before each set, for as long
 * as the session runs.
 */
suspend fun Session.follow(
  now: () -> Duration,
  onStart: (Moment) -> Unit,
  onTick: (secondsLeft: Int) -> Unit,
  onEnd: (Moment) -> Unit,
) {
  while (true) {
    val moment = momentAt(now())
    onStart(moment)
    if (isPaused) return
    if (moment.phase == Phase.REST) {
      for (secondsLeft in TICKS downTo 1) {
        val tickAt = moment.endsAt - secondsLeft.seconds
        if (tickAt <= now()) continue
        waitUntil(tickAt, now)
        onTick(secondsLeft)
      }
    }
    waitUntil(moment.endsAt, now)
    onEnd(moment)
  }
}

/** A delay can end a millisecond early on this clock, which would end the same phase twice. */
private suspend fun waitUntil(time: Duration, now: () -> Duration) {
  while (now() < time) delay(time - now())
}
