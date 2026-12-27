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
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.foundation.rememberAmbientModeManager
import fi.nikosavola.sofabell.wear.ui.WatchActions
import fi.nikosavola.sofabell.wear.ui.WatchScreen
import fi.nikosavola.sofabell.wear.ui.WatchTheme
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Starts the timer with the saved times, for the tile. */
const val EXTRA_START: String = "start"

/** The library for it is part of the watch, and Wear OS 3 doesn't have it. */
private val hasAmbientMode =
  try {
    Class.forName("com.google.wear.services.ambient.AmbientManager")
    true
  } catch (_: ClassNotFoundException) {
    false
  }

class MainActivity : ComponentActivity() {
  private val app by lazy { application as WearApp }

  // The timer starts whatever the answer is. It only waits, so the question can't eat into the set.
  private val askToNotify =
    registerForActivityResult(RequestPermission()) {
      isAsking = false
      startTimer()
    }

  /** Android answers a second question at once, which would start the timer behind the first. */
  private var isAsking = false

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    super.onCreate(savedInstanceState)
    volumeControlStream = AudioManager.STREAM_MUSIC
    val actions =
      WatchActions(
        onLengthChange = { phase, length ->
          app.planStore.update(phase) { it.copy(length = length) }
        },
        onRumbleChange = { phase, rumble ->
          app.cues.rumble(rumble)
          app.planStore.update(phase) { it.copy(rumble = rumble) }
        },
        onSoundChange = { isOn ->
          if (isOn) app.planStore.plan.value?.let { app.cues.play(it.work.cue) }
          app.planStore.update { it.copy(hasSound = isOn) }
        },
        onDimmedTimeChange = { isOn ->
          app.planStore.update { it.copy(showsDimmedTime = isOn) }
        },
        onStart = ::askAndStart,
        onPress = app.timer::press,
      )
    setContent {
      val plan by app.planStore.plan.collectAsStateWithLifecycle()
      val session by app.timer.session.collectAsStateWithLifecycle()
      // Only the running timer has a dimmed look of its own. The rest is up to the system.
      val ambient = if (session != null && hasAmbientMode) rememberAmbientModeManager() else null
      CompositionLocalProvider(LocalAmbientModeManager provides ambient) {
        WatchTheme { WatchScreen(plan, session, app.timer.now, actions) }
      }
    }
    // Android repeats the intent of a tap from long ago when the app is opened from the recent
    // ones.
    val isOld = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
    if (savedInstanceState == null && !isOld) startFrom(intent)
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    startFrom(intent)
  }

  private fun startFrom(intent: Intent) {
    if (!intent.getBooleanExtra(EXTRA_START, false)) return
    lifecycleScope.launch {
      app.planStore.plan.filterNotNull().first()
      withResumed { if (app.timer.session.value == null) askAndStart() }
    }
  }

  private fun askAndStart() {
    if (isAsking) return
    isAsking = true
    askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
  }

  private fun startTimer() {
    app.timer.start(app.planStore.plan.value ?: return)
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
