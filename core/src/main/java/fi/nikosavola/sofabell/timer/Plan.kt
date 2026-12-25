package fi.nikosavola.sofabell.timer

import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.cue.Rumble
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/** The step of the lengths in the apps, and the shortest one there. */
const val SECONDS_STEP: Int = 5

enum class Phase {
  WORK,
  REST,
}

/** One timer: how long it runs, and the sound and the vibration that end it. */
data class Interval(val length: Duration, val cue: Cue, val rumble: Rumble) {
  init {
    require(length in MIN_LENGTH..MAX_LENGTH) { "$length is not between 1 s and 59:59" }
  }

  companion object {
    val MIN_LENGTH = 1.seconds
    val MAX_LENGTH = 59.minutes + 59.seconds
  }
}

/**
 * With [getReady], a short countdown comes before the first set. Without [hasSound] it is silent.
 * With [showsDimmedTime], a watch goes on counting the seconds on its dimmed screen.
 */
data class Plan(
  val work: Interval,
  val rest: Interval,
  val getReady: Boolean = true,
  val hasSound: Boolean = true,
  val showsDimmedTime: Boolean = true,
) {
  operator fun get(phase: Phase): Interval =
    when (phase) {
      Phase.WORK -> work
      Phase.REST -> rest
    }

  fun with(phase: Phase, interval: Interval): Plan =
    when (phase) {
      Phase.WORK -> copy(work = interval)
      Phase.REST -> copy(rest = interval)
    }

  companion object {
    /** One long buzz to stop, three short ones to go. */
    val DEFAULT =
      Plan(
        work = Interval(45.seconds, Cue.BELL, Rumble.LONG),
        rest = Interval(90.seconds, Cue.WHISTLE, Rumble.TRIPLE),
      )
  }
}
