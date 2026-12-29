package fi.nikosavola.sofabell

import android.Manifest
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.view.ViewConfiguration
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.getValue
import androidx.core.app.PendingIntentCompat
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fi.nikosavola.sofabell.timer.TimerService
import fi.nikosavola.sofabell.ui.SofabellActions
import fi.nikosavola.sofabell.ui.SofabellScreen
import fi.nikosavola.sofabell.ui.SofabellTheme
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private val DOUBLE_TAP = ViewConfiguration.getDoubleTapTimeout().milliseconds

open class MainActivity : ComponentActivity() {
  protected val app by lazy { application as SofabellApp }

  // The timer starts whatever the answer is. It only waits, so the question can't eat into the set.
  private val askToNotify =
    registerForActivityResult(RequestPermission()) {
      isAsking = false
      startTimer()
    }

  /** Android answers a second question at once, which would start the timer behind the first. */
  private var isAsking = false
  private var startedAt = Duration.ZERO

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    // Both screens keep clear of the navigation buttons, so the colour can go on behind them.
    window.isNavigationBarContrastEnforced = false
    volumeControlStream = AudioManager.STREAM_MUSIC
    val actions =
      SofabellActions(
        onIntervalChange = app.planStore::update,
        onGetReadyChange = { isOn -> app.planStore.update { it.copy(getReady = isOn) } },
        onPreview = { app.cues.play(it) },
        onOpenPrivacy = ::openPrivacyPolicy,
        onStart = ::onStartPressed,
        onPress = {
          // Pause comes up under the finger that pressed start, and a double tap would hit it.
          if (app.timer.now() - startedAt > DOUBLE_TAP) app.timer.press(it)
        },
      )
    setContent {
      val plan by app.planStore.plan.collectAsStateWithLifecycle()
      val session by app.timer.session.collectAsStateWithLifecycle()
      SofabellTheme { SofabellScreen(plan, session, app.timer.now, actions) }
    }
  }

  override fun onResume() {
    super.onResume()
    // A timer that an assistant started in the background may make sounds only after this.
    if (app.timer.session.value != null) TimerService.start(this)
  }

  protected open fun onStartPressed() {
    if (isAsking) return
    isAsking = true
    askToNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
  }

  protected fun startTimer() {
    app.timer.start(app.planStore.plan.value ?: return)
    startedAt = app.timer.now()
    TimerService.start(this)
  }

  /** The app has no internet permission, so the policy opens in the browser. */
  private fun openPrivacyPolicy() {
    val url = getString(R.string.privacy_url)
    try {
      startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
    } catch (_: ActivityNotFoundException) {
      Toast.makeText(this, url, Toast.LENGTH_LONG).show()
    }
  }

  companion object {
    fun pendingIntent(context: Context): PendingIntent {
      val intent =
        Intent(context, MainActivity::class.java)
          .setAction(Intent.ACTION_MAIN)
          .addCategory(Intent.CATEGORY_LAUNCHER)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      return checkNotNull(PendingIntentCompat.getActivity(context, 0, intent, 0, false))
    }
  }
}
