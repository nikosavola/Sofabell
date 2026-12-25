package fi.nikosavola.sofabell.timer

import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.cue.Rumble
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
  private val plan =
    Plan(
      Interval(40.seconds, Cue.BELL, Rumble.LONG),
      Interval(20.seconds, Cue.WHISTLE, Rumble.TRIPLE),
    )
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
  fun `getting ready counts down to the first set`() {
    assertEquals(Triple(Phase.REST, 0, 5.seconds), session.summaryAt((-5).seconds))
    assertEquals(Triple(Phase.REST, 0, 1.milliseconds), session.summaryAt((-1).milliseconds))
    assertEquals(1f, session.momentAt(BOOT - 5.seconds).fractionLeft)
  }

  @Test
  fun `getting ready can be paused and skipped`() {
    val paused = session.pause(BOOT - 2.seconds)
    assertEquals(Triple(Phase.REST, 0, 2.seconds), paused.summaryAt(500.seconds))
    val resumed = paused.resume(BOOT + 500.seconds)
    assertEquals(Triple(Phase.WORK, 1, 40.seconds), resumed.summaryAt(502.seconds))
    val skipped = session.skip(BOOT - 4.seconds)
    assertEquals(Triple(Phase.WORK, 1, 40.seconds), skipped.summaryAt((-4).seconds))
  }

  @Test
  fun `the timer gets ready first unless that is turned off`() {
    val timer = GymTimer(now = { BOOT })
    timer.start(plan)
    assertEquals(BOOT + 5.seconds, timer.session.value?.startedAt)
    timer.start(plan.copy(getReady = false))
    assertEquals(BOOT, timer.session.value?.startedAt)
  }

  @Test
  fun `only the last three seconds before a set are a run-up`() {
    fun runUpAt(time: Duration) = session.momentAt(BOOT + time).run { isRunUp to runUp }
    assertEquals(true to 0f, runUpAt((-5).seconds))
    assertEquals(true to 0.5f, runUpAt((-1_500).milliseconds))
    assertEquals(false to 0f, runUpAt(39.seconds))
    assertEquals(false to 0f, runUpAt(56_999.milliseconds))
    assertEquals(true to 0f, runUpAt(57.seconds))
    assertEquals(true to 0.5f, runUpAt(58_500.milliseconds))
  }

  @Test
  fun `a timer can't be empty or longer than the wheels show`() {
    assertThrows(IllegalArgumentException::class.java) {
      Interval(0.seconds, Cue.BELL, Rumble.LONG)
    }
    assertThrows(IllegalArgumentException::class.java) { Interval(1.hours, Cue.BELL, Rumble.LONG) }
  }

  @Test
  fun `every phase ends once and on time`() = runTest {
    val (ended, _) = follow(clock = { BOOT + currentTime.milliseconds }, until = 125.seconds)
    assertEquals(
      listOf(40 to Phase.WORK, 60 to Phase.REST, 100 to Phase.WORK, 120 to Phase.REST),
      ended.map { (time, phase) -> time.inWholeSeconds.toInt() to phase },
    )
  }

  @Test
  fun `the last three seconds before each set tick`() = runTest {
    val (ended, ticks) =
      follow(clock = { BOOT - 5.seconds + currentTime.milliseconds }, until = 70.seconds)
    assertEquals(listOf(5, 45, 65), ended.map { (time, _) -> time.inWholeSeconds.toInt() })
    assertEquals(
      listOf(2 to 3, 3 to 2, 4 to 1, 62 to 3, 63 to 2, 64 to 1),
      ticks.map { (time, left) -> time.inWholeSeconds.toInt() to left },
    )
  }

  @Test
  fun `seconds that have already passed do not tick`() = runTest {
    val (_, resumed) =
      follow(clock = { BOOT + 57_500.milliseconds + currentTime.milliseconds }, until = 2.seconds)
    assertEquals(
      listOf(500 to 2, 1_500 to 1),
      resumed.map { (time, left) -> time.inWholeMilliseconds.toInt() to left },
    )
  }

  @Test
  fun `a rest as short as the ticks has none at its start`() = runTest {
    val short =
      Session(plan.copy(rest = Interval(3.seconds, Cue.BELL, Rumble.LONG)), startedAt = BOOT)
    val (_, ticks) =
      follow(clock = { BOOT + 40.seconds + currentTime.milliseconds }, until = 2.seconds, short)
    assertEquals(listOf(2, 1), ticks.map { (_, left) -> left })
  }

  @Test
  fun `a clock that lags behind the delay does not end a phase twice`() = runTest {
    // Shows the time a few milliseconds late, like two clocks that tick at different moments.
    val (ended, _) =
      follow(clock = { BOOT + (currentTime - currentTime % 7).milliseconds }, until = 125.seconds)
    assertEquals(
      listOf(Phase.WORK, Phase.REST, Phase.WORK, Phase.REST),
      ended.map { (_, phase) -> phase },
    )
  }

  /** The phases that ended and the ticks, with the times they came at. */
  private fun TestScope.follow(
    clock: () -> Duration,
    until: Duration,
    session: Session = this@SessionTest.session,
  ): Pair<List<Pair<Duration, Phase>>, List<Pair<Duration, Int>>> {
    val ended = mutableListOf<Pair<Duration, Phase>>()
    val ticks = mutableListOf<Pair<Duration, Int>>()
    backgroundScope.launch {
      session.follow(
        clock,
        onStart = {},
        onTick = { ticks += currentTime.milliseconds to it },
        onEnd = { ended += currentTime.milliseconds to it.phase },
      )
    }
    testScheduler.advanceTimeBy(until)
    runCurrent()
    return ended to ticks
  }
}
