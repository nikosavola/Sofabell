package fi.nikosavola.sofabell.tv

import android.view.KeyEvent
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.timer.Plan
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowChoreographer

@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
  private val app = ApplicationProvider.getApplicationContext<TvApp>()

  private val isPaused: Boolean?
    get() = app.timer.session.value?.isPaused

  @Test
  fun `leaving pauses the timer`() {
    ActivityScenario.launch(MainActivity::class.java).use {
      start()
      assertFalse(checkNotNull(isPaused))
      it.moveToState(Lifecycle.State.CREATED)
      assertTrue(checkNotNull(isPaused))
    }
  }

  @Test
  fun `the play button of the remote pauses and resumes`() {
    ActivityScenario.launch(MainActivity::class.java).use {
      start()
      it.pressPlayPause()
      assertTrue(checkNotNull(isPaused))
      it.pressPlayPause()
      assertFalse(checkNotNull(isPaused))
    }
  }

  private fun start() {
    // The ring of a running timer never stops drawing, and the test would wait for it.
    ShadowChoreographer.setPaused(true)
    app.timer.start(Plan.DEFAULT)
  }

  private fun ActivityScenario<MainActivity>.pressPlayPause() = onActivity {
    val key = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
    it.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
    it.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
  }
}
