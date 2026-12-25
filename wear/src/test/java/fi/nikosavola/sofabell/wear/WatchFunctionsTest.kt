package fi.nikosavola.sofabell.wear

import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.assistant.TimerFunctionService
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** The app functions that both apps share, with the service and the screen of the watch. */
@Config(sdk = [36])
@RunWith(RobolectricTestRunner::class)
class WatchFunctionsTest {
  private val app = ApplicationProvider.getApplicationContext<WearApp>()
  private val functions = Robolectric.setupService(TimerFunctionService::class.java)

  @After fun stop() = app.timer.stop()

  @Test
  fun `an assistant starts the timer of the watch`() {
    val status = runBlocking { functions.startTimer(setSeconds = 30) }
    assertEquals(30, status.setSeconds)
    val service = shadowOf(app).nextStartedService.component?.className
    assertEquals(WearTimerService::class.java.name, service)
    val screen = shadowOf(status.openTimer).savedIntent.component?.className
    assertEquals(MainActivity::class.java.name, screen)
  }
}
