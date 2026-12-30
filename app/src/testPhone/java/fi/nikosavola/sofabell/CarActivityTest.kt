package fi.nikosavola.sofabell

import android.app.ActivityOptions
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.timer.Plan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowChoreographer
import org.robolectric.shadows.ShadowDisplayManager

@RunWith(RobolectricTestRunner::class)
class CarActivityTest {
  private val app = ApplicationProvider.getApplicationContext<SofabellApp>()

  private val isPaused: Boolean
    get() = checkNotNull(app.timer.session.value).isPaused

  @Test
  fun `Android Auto finds only the car screen`() {
    val intent = Intent(Intent.ACTION_MAIN).addCategory("android.intent.category.CAR_LAUNCHER")
    val found = app.packageManager.queryIntentActivities(intent, 0).map { it.activityInfo.name }
    assertEquals(listOf(CarActivity::class.java.name), found)
  }

  @Test
  fun `the timer pauses when the car screen closes`() {
    val car = ShadowDisplayManager.addDisplay("w800dp-h480dp-land-mdpi")
    val options = ActivityOptions.makeBasic().setLaunchDisplayId(car).toBundle()
    ActivityScenario.launch(CarActivity::class.java, options).use {
      start()
      assertFalse(isPaused)
      it.moveToState(Lifecycle.State.CREATED)
      assertTrue(isPaused)
    }
  }

  @Test
  fun `the car screen pauses and closes when it ends up on the phone`() {
    app.timer.start(Plan.DEFAULT)
    Robolectric.buildActivity(CarActivity::class.java).use {
      assertTrue(it.create().get().isFinishing)
      assertTrue(isPaused)
    }
  }

  @Test
  fun `the timer goes on when the phone screen closes`() {
    ActivityScenario.launch(MainActivity::class.java).use {
      start()
      it.moveToState(Lifecycle.State.CREATED)
      assertFalse(isPaused)
    }
  }

  private fun start() {
    // The ring of a running timer never stops drawing, and the test would wait for it.
    ShadowChoreographer.setPaused(true)
    app.timer.start(Plan.DEFAULT)
  }
}
