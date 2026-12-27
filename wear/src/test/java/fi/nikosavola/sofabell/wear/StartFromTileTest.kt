package fi.nikosavola.sofabell.wear

import android.Manifest
import android.content.Intent
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class StartFromTileTest {
  private val app = ApplicationProvider.getApplicationContext<WearApp>()
  private val start = Intent(app, MainActivity::class.java).putExtra(EXTRA_START, true)

  @Before fun allow() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

  @After fun stop() = app.timer.stop()

  private fun open(intent: Intent) =
    Robolectric.buildActivity(MainActivity::class.java, intent).setup().also { settle() }

  // The saved times come from a file, on another thread.
  private fun settle() {
    repeat(20) {
      shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(10)
    }
  }

  @Test
  fun `the start button of the tile starts the timer in the app`() {
    open(start)
    assertNotNull(app.timer.session.value)
  }

  @Test
  fun `it also works with the app already open, and leaves a running timer alone`() {
    val activity = open(Intent(app, MainActivity::class.java))
    assertNull(app.timer.session.value)
    activity.newIntent(start)
    settle()
    val session = app.timer.session.value
    assertNotNull(session)
    activity.newIntent(start)
    settle()
    assertEquals(session, app.timer.session.value)
  }

  @Test
  fun `opening the app from the recent ones does not start it again`() {
    open(Intent(start).addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY))
    assertNull(app.timer.session.value)
  }
}
