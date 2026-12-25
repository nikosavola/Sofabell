package fi.nikosavola.kellotus.timer

import fi.nikosavola.kellotus.cue.Cue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

enum class Phase {
  WORK,
  REST,
}

/** One timer: how long it runs and the sound that ends it. */
data class Interval(val length: Duration, val cue: Cue) {
  init {
    require(length in MIN_LENGTH..MAX_LENGTH) { "$length is not between 1 s and 59:59" }
  }

  companion object {
    val MIN_LENGTH = 1.seconds
    val MAX_LENGTH = 59.minutes + 59.seconds
  }
}

/** With [getReady], a short countdown comes before the first set. */
data class Plan(val work: Interval, val rest: Interval, val getReady: Boolean = true) {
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
    val DEFAULT = Plan(Interval(45.seconds, Cue.BELL), Interval(90.seconds, Cue.WHISTLE))
  }
}
