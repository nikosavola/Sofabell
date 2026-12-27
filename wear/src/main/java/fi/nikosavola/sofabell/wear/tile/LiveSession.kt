package fi.nikosavola.sofabell.wear.tile

import androidx.annotation.ColorInt
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicBool
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicColor
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicFloat
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInstant
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicInt32
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicString
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.TICKS
import java.time.Instant
import kotlin.time.toJavaDuration

private const val SECONDS_PER_MINUTE = 60
private const val FULL_CIRCLE = 360f
private const val HALF_SECOND_MILLIS = 500L

/**
 * A running session as formulas that the watch works out by itself every second. The app only sends
 * them once, so the tile stays right through every set and rest however late the next update is.
 */
internal class LiveSession(session: Session, bootedAt: Instant) {
  private val work = session.plan.work.length.inWholeSeconds.toInt()
  private val cycle = work + session.plan.rest.length.inWholeSeconds.toInt()

  // From one cycle early, so that the time to get ready is the rest of set 0 here too.
  private val elapsed: DynamicInt32 =
    DynamicInstant.withSecondsPrecision(
        (bootedAt + session.startedAt.toJavaDuration())
          .plusMillis(HALF_SECOND_MILLIS)
          .minusSeconds(cycle.toLong()),
      )
      .durationUntil(DynamicInstant.platformTimeWithSecondsPrecision())
      .toIntSeconds()
  private val intoCycle = elapsed.rem(cycle)
  private val isWork: DynamicBool = intoCycle.lt(work)

  private val remaining: DynamicInt32 =
    DynamicInt32.onCondition(isWork)
      .use(DynamicInt32.constant(work).minus(intoCycle))
      .elseUse(DynamicInt32.constant(cycle).minus(intoCycle))

  /** The last seconds of a rest already look like the set that is coming. */
  private val looksLikeWork: DynamicBool = isWork.or(intoCycle.gte(cycle - TICKS))

  val setText: DynamicString = DynamicString.constant("#").concat(elapsed.div(cycle).format())

  val timeText: DynamicString =
    remaining
      .div(SECONDS_PER_MINUTE)
      .format()
      .concat(DynamicString.constant(":"))
      .concat(remaining.rem(SECONDS_PER_MINUTE).format(twoDigits))

  val degreesLeft: DynamicFloat =
    DynamicFloat.onCondition(isWork)
      .use(degrees(work, end = work))
      .elseUse(degrees(cycle - work, end = cycle))

  fun color(@ColorInt work: Int, @ColorInt rest: Int): DynamicColor =
    DynamicColor.onCondition(looksLikeWork)
      .use(DynamicColor.constant(work))
      .elseUse(DynamicColor.constant(rest))

  private fun degrees(length: Int, end: Int): DynamicFloat =
    DynamicInt32.constant(end).minus(intoCycle).asFloat().times(FULL_CIRCLE / length)
}

private val twoDigits = DynamicInt32.IntFormatter.Builder().setMinIntegerDigits(2).build()
