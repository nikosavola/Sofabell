package fi.nikosavola.sofabell.ui

import java.util.Locale
import kotlin.time.Duration

private const val MILLIS_PER_SECOND = 1_000L
private const val SECONDS_PER_MINUTE = 60

/** Whole seconds left, rounded up, so a countdown shows its full length first and never 0. */
val Duration.secondsLeft: Int
  get() = Math.ceilDiv(inWholeMilliseconds, MILLIS_PER_SECOND).toInt()

/** Seconds alone, such as 5. */
fun secondsText(duration: Duration): String =
  String.format(Locale.getDefault(), "%d", duration.secondsLeft)

/** Minutes and seconds, such as 1:05. */
fun clockText(duration: Duration): String {
  val seconds = duration.secondsLeft
  return String.format(
    Locale.getDefault(),
    "%d:%02d",
    seconds / SECONDS_PER_MINUTE,
    seconds % SECONDS_PER_MINUTE,
  )
}
