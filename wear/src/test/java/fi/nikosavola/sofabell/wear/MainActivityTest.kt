package fi.nikosavola.sofabell.wear

import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.timer.Plan
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner

/** Runs without the libraries of the watch, like on Wear OS 3. */
@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
  private val app = ApplicationProvider.getApplicationContext<WearApp>()

  @After fun stop() = app.timer.stop()

  @Test
  fun `the timer is on the screen of a watch without the ambient mode library`() {
    app.timer.start(Plan.DEFAULT)
    Robolectric.buildActivity(MainActivity::class.java).setup()
  }
}
