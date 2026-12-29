package fi.nikosavola.sofabell.tv

import android.media.AudioManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import fi.nikosavola.sofabell.timer.follow
import fi.nikosavola.sofabell.tv.ui.TvActions
import fi.nikosavola.sofabell.tv.ui.TvScreen
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** The timer runs while this is on the screen, and pauses when the user leaves. */
class MainActivity : ComponentActivity() {
  private val app by lazy { application as TvApp }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    volumeControlStream = AudioManager.STREAM_MUSIC
    val actions =
      TvActions(
        onIntervalChange = app.planStore::update,
        onGetReadyChange = { isOn -> app.planStore.update { it.copy(getReady = isOn) } },
        onPreview = { app.cues.play(it) },
        onStart = ::startTimer,
        onPress = app.timer::press,
      )
    setContent {
      val plan by app.planStore.plan.collectAsStateWithLifecycle()
      val session by app.timer.session.collectAsStateWithLifecycle()
      TvScreen(plan, session, app.timer.now, actions)
    }
    lifecycleScope.launch { repeatOnLifecycle(Lifecycle.State.STARTED) { playCues() } }
  }

  override fun onStop() {
    super.onStop()
    app.timer.pause()
  }

  override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
    val isRunning = app.timer.session.value?.isPaused == false
    val action =
      when (keyCode) {
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> if (isRunning) app.timer::pause else ::play
        KeyEvent.KEYCODE_MEDIA_PLAY -> ::play
        KeyEvent.KEYCODE_MEDIA_PAUSE -> app.timer::pause
        else -> return super.onKeyDown(keyCode, event)
      }
    if (event.repeatCount == 0) action()
    return true
  }

  private fun play() {
    if (app.timer.session.value == null) startTimer() else app.timer.resume()
  }

  private suspend fun playCues() {
    app.timer.session.collectLatest { session ->
      session?.follow(
        now = app.timer.now,
        onStart = {},
        onTick = { app.cues.tick(session.plan) },
        onEnd = { app.cues.end(it.phase, session.plan) },
      )
    }
  }

  private fun startTimer() {
    app.timer.start(app.planStore.plan.value ?: return)
  }
}
