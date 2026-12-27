package fi.nikosavola.sofabell.wear.tile

import android.graphics.Color
import android.icu.util.ULocale
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicColor
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicFloat
import androidx.wear.protolayout.expression.DynamicBuilders.DynamicString
import androidx.wear.protolayout.expression.pipeline.DynamicTypeBindingRequest
import androidx.wear.protolayout.expression.pipeline.DynamicTypeEvaluator
import androidx.wear.protolayout.expression.pipeline.DynamicTypeValueReceiver
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.ui.clockText
import java.time.Instant
import java.util.concurrent.Executor
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Works the formulas out like a watch does, and compares them with the timer itself. */
@RunWith(RobolectricTestRunner::class)
class LiveSessionTest {
  private val bootedAt = Instant.parse("2026-12-27T10:00:00Z")
  private val plan =
    Plan.DEFAULT.run {
      copy(work = work.copy(length = 45.seconds), rest = rest.copy(length = 75.seconds))
    }
  private val session = Session(plan, startedAt = 100.seconds)
  private val live = LiveSession(session, bootedAt)
  private val now = Executor(Runnable::run)

  private class Received<T : Any> : DynamicTypeValueReceiver<T> {
    lateinit var value: T

    override fun onData(newData: T) {
      value = newData
    }

    override fun onInvalidated() = error("The watch can't work this out")
  }

  private fun <T : Any> valueAt(
    time: Duration,
    request: (Received<T>) -> DynamicTypeBindingRequest,
  ): T {
    val clock = bootedAt + time.toJavaDuration()
    val evaluator =
      DynamicTypeEvaluator(DynamicTypeEvaluator.Config.Builder().setClock { clock }.build())
    val received = Received<T>()
    evaluator.bind(request(received)).use { it.startEvaluation() }
    return received.value
  }

  private fun text(string: DynamicString, time: Duration): String =
    valueAt(time) { DynamicTypeBindingRequest.forDynamicString(string, ULocale.ENGLISH, now, it) }

  private fun number(float: DynamicFloat, time: Duration): Float =
    valueAt(time) { DynamicTypeBindingRequest.forDynamicFloat(float, now, it) }

  private fun color(color: DynamicColor, time: Duration): Int =
    valueAt(time) { DynamicTypeBindingRequest.forDynamicColor(color, now, it) }

  @Test
  fun `the tile counts like the timer through three sets`() {
    for (second in 95..460) {
      val time = second.seconds
      val moment = session.momentAt(time)
      assertEquals("$second", clockText(moment.remaining), text(live.timeText, time))
      assertEquals("$second", "#${moment.set}", text(live.setText, time))
      assertEquals("$second", 360 * moment.fractionLeft, degrees(moment.isLeadIn, time), 0.1f)
    }
  }

  // The ring of the short time to get ready is that of a whole rest on the tile.
  private fun degrees(isLeadIn: Boolean, time: Duration): Float {
    val degrees = number(live.degreesLeft, time)
    return if (isLeadIn) degrees * plan.rest.length.inWholeSeconds / 5 else degrees
  }

  @Test
  fun `a rest turns into the colour of the set just before the set`() {
    val color = live.color(Color.RED, Color.BLUE)
    assertEquals(Color.RED, color(color, 144.seconds))
    assertEquals(Color.BLUE, color(color, 145.seconds))
    assertEquals(Color.BLUE, color(color, 216.seconds))
    assertEquals(Color.RED, color(color, 217.seconds))
  }
}
