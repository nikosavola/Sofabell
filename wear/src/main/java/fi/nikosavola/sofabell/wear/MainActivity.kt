package fi.nikosavola.sofabell.wear

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.core.app.PendingIntentCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import fi.nikosavola.sofabell.wear.ui.WatchActions
import fi.nikosavola.sofabell.wear.ui.WatchScreen
import fi.nikosavola.sofabell.wear.ui.WatchTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  private val app by lazy { application as WearApp }

  // The timer starts whatever the answer is. It only waits, so the question can't eat into the set.
  private val askToNotify = registerForActivityResult(RequestPermission()) { startTimer() }

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    volumeControlStream = AudioManager.STREAM_MUSIC
    val actions =
      WatchActions(
        onLengthChange = { phase, length ->
          app.scope.launch { app.planStore.update(phase) { it.copy(length = length) } }
        },
        onStart = { askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS) },
        onTogglePause = app.timer::togglePause,
        onSkip = app.timer::skip,
        onStop = app.timer::stop,
      )
    setContent {
      val plan by app.plan.collectAsStateWithLifecycle()
      val session by app.timer.session.collectAsStateWithLifecycle()
      CompositionLocalProvider(LocalAmbientModeManager provides rememberAmbientModeManager()) {
        WatchTheme { WatchScreen(plan, session, app.timer.now, actions) }
      }
    }
  }

  private fun startTimer() {
    app.timer.start(app.plan.value ?: return)
    WearTimerService.start(this)
  }

  companion object {
    fun pendingIntent(context: Context): PendingIntent {
      val intent =
        Intent(context, MainActivity::class.java)
          .setAction(Intent.ACTION_MAIN)
          .addCategory(Intent.CATEGORY_LAUNCHER)
          .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
      return checkNotNull(PendingIntentCompat.getActivity(context, 0, intent, 0, false))
    }
  }
}
