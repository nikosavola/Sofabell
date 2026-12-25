package fi.nikosavola.sofabell.assistant

import androidx.appfunctions.AppFunctionElementAlreadyExistsException
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.SofabellApp
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.TimerService
import java.time.Duration
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSystemClock

// The first version with app functions.
@Config(sdk = [36])
@RunWith(RobolectricTestRunner::class)
class TimerFunctionsTest {
  private val app = ApplicationProvider.getApplicationContext<SofabellApp>()
  private val functions = Robolectric.setupService(TimerFunctionService::class.java)

  private fun turnOffGetReady() = runBlocking {
    app.planStore.plan.filterNotNull().first()
    app.planStore.update { it.copy(getReady = false) }
  }

  private fun pass(seconds: Long) = ShadowSystemClock.advanceBy(Duration.ofSeconds(seconds))

  @Test
  fun `a start gets ready first`() {
    val status = runBlocking { functions.startTimer(setSeconds = 30) }
    assertEquals("get ready", status.phase)
    assertEquals(0, status.setNumber)
    assertEquals(5, status.secondsLeft)
    assertEquals("set", runBlocking { functions.skipPhase() }.phase)
  }

  @Test
  fun `a start without lengths uses the saved plan`() {
    turnOffGetReady()
    val status = runBlocking { functions.startTimer() }
    assertEquals("set", status.phase)
    assertEquals(1, status.setNumber)
    assertEquals(45, status.secondsLeft)
    assertEquals(90, status.restSeconds)
    assertEquals(Plan.DEFAULT.copy(getReady = false), app.timer.session.value?.plan)
    val service = shadowOf(app).nextStartedService.component?.className
    assertEquals(TimerService::class.java.name, service)
  }

  @Test
  fun `one given length leaves the other as saved`() {
    val status = runBlocking { functions.startTimer(restSeconds = 37) }
    assertEquals(45, status.setSeconds)
    assertEquals(37, status.restSeconds)
  }

  @Test
  fun `a length that does not fit starts nothing`() {
    for (seconds in listOf(-1, 0, 3_600)) {
      assertThrows(AppFunctionInvalidArgumentException::class.java) {
        runBlocking { functions.startTimer(setSeconds = seconds) }
      }
    }
    assertNull(app.timer.session.value)
    assertNull(shadowOf(app).nextStartedService)
  }

  @Test
  fun `a second start leaves the timer and its service alone`() {
    runBlocking { functions.startTimer() }
    shadowOf(app).clearStartedServices()
    val session = app.timer.session.value
    assertThrows(AppFunctionElementAlreadyExistsException::class.java) {
      runBlocking { functions.startTimer(setSeconds = 10) }
    }
    assertEquals(session, app.timer.session.value)
    assertNull(shadowOf(app).nextStartedService)
  }

  @Test
  fun `pausing or resuming twice changes nothing`() {
    turnOffGetReady()
    runBlocking { functions.startTimer() }
    pass(5)
    runBlocking { functions.pauseTimer() }
    pass(60)
    val paused = runBlocking { functions.pauseTimer() }
    assertTrue(paused.isPaused)
    assertEquals(40, paused.secondsLeft)
    runBlocking { functions.resumeTimer() }
    pass(1)
    val running = runBlocking { functions.resumeTimer() }
    assertFalse(running.isPaused)
    assertEquals(39, running.secondsLeft)
  }

  @Test
  fun `skipping and stopping report the timer`() {
    turnOffGetReady()
    runBlocking {
      functions.startTimer()
      assertEquals("rest", functions.skipPhase().phase)
      assertEquals(2, functions.skipPhase().setNumber)
      assertEquals(2, functions.stopTimer().setNumber)
    }
    assertNull(app.timer.session.value)
    val stopped = runBlocking { functions.getTimer() }
    assertEquals("none", stopped.phase)
    assertEquals(0, stopped.secondsLeft)
    assertEquals(45, stopped.setSeconds)
  }

  @Test
  fun `controls without a timer say so`() {
    val controls =
      listOf(
        functions::pauseTimer,
        functions::resumeTimer,
        functions::skipPhase,
        functions::stopTimer,
      )
    for (control in controls) {
      assertThrows(AppFunctionElementNotFoundException::class.java) { runBlocking { control() } }
    }
  }
}
