package fi.nikosavola.kellotus.timer

import fi.nikosavola.kellotus.cue.Cue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

private val BOOT = 1_000.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SessionTest {
  private val plan = Plan(Interval(40.seconds, Cue.BELL), Interval(20.seconds, Cue.WHISTLE))
  private val session = Session(plan, startedAt = BOOT)

  private fun Session.summaryAt(time: Duration) =
    momentAt(BOOT + time).let { Triple(it.phase, it.set, it.remaining) }

  @Test
  fun `set and rest follow each other for as long as the session runs`() {
    assertEquals(Triple(Phase.WORK, 1, 40.seconds), session.summaryAt(0.seconds))
    assertEquals(Triple(Phase.WORK, 1, 1.milliseconds), session.summaryAt(39_999.milliseconds))
    assertEquals(Triple(Phase.REST, 1, 20.seconds), session.summaryAt(40.seconds))
    assertEquals(Triple(Phase.WORK, 2, 40.seconds), session.summaryAt(60.seconds))
    assertEquals(Triple(Phase.REST, 121, 5.seconds), session.summaryAt(2.hours + 55.seconds))
  }

  @Test
  fun `a pause stops the clock and resuming continues where it stopped`() {
    val paused = session.pause(BOOT + 50.seconds)
    assertEquals(Triple(Phase.REST, 1, 10.seconds), paused.summaryAt(500.seconds))

    val resumed = paused.resume(BOOT + 500.seconds)
    assertEquals(Triple(Phase.REST, 1, 10.seconds), resumed.summaryAt(500.seconds))
    assertEquals(Triple(Phase.WORK, 2, 40.seconds), resumed.summaryAt(510.seconds))
  }

  @Test
  fun `pausing or resuming twice changes nothing`() {
    val paused = session.pause(BOOT + 5.seconds)
    assertEquals(paused, paused.pause(BOOT + 9.seconds))
    assertEquals(session, session.resume(BOOT + 9.seconds))
  }

  @Test
  fun `skipping starts the next phase in full`() {
    val resting = session.skip(BOOT + 13.seconds)
    assertEquals(Triple(Phase.REST, 1, 20.seconds), resting.summaryAt(13.seconds))
    assertEquals(
      Triple(Phase.WORK, 2, 40.seconds),
      resting.skip(BOOT + 14.seconds).summaryAt(14.seconds),
    )
  }

  @Test
  fun `skipping while paused stays paused at the start of the next phase`() {
    val skipped = session.pause(BOOT + 13.seconds).skip(BOOT + 100.seconds)
    assertEquals(Triple(Phase.REST, 1, 20.seconds), skipped.summaryAt(200.seconds))
  }

  @Test
  fun `a timer can't be empty or longer than the wheels show`() {
    assertThrows(IllegalArgumentException::class.java) { Interval(0.seconds, Cue.BELL) }
    assertThrows(IllegalArgumentException::class.java) { Interval(1.hours, Cue.BELL) }
  }

  @Test
  fun `every phase ends once and on time`() = runTest {
    val ended = follow(clock = { BOOT + currentTime.milliseconds }, until = 125.seconds)
    assertEquals(
      listOf(40 to Phase.WORK, 60 to Phase.REST, 100 to Phase.WORK, 120 to Phase.REST),
      ended.map { (time, phase) -> time.inWholeSeconds.toInt() to phase },
    )
  }

  @Test
  fun `a clock that lags behind the delay does not end a phase twice`() = runTest {
    // Shows the time a few milliseconds late, like two clocks that tick at different moments.
    val ended =
      follow(clock = { BOOT + (currentTime - currentTime % 7).milliseconds }, until = 125.seconds)
    assertEquals(
      listOf(Phase.WORK, Phase.REST, Phase.WORK, Phase.REST),
      ended.map { (_, phase) -> phase },
    )
  }

  private fun TestScope.follow(
    clock: () -> Duration,
    until: Duration,
  ): List<Pair<Duration, Phase>> {
    val ended = mutableListOf<Pair<Duration, Phase>>()
    backgroundScope.launch {
      session.follow(clock, onStart = {}, onEnd = { ended += currentTime.milliseconds to it.phase })
    }
    testScheduler.advanceTimeBy(until)
    runCurrent()
    return ended
  }
}
