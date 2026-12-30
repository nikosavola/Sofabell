package fi.nikosavola.sofabell

import android.app.PendingIntent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import fi.nikosavola.sofabell.timer.TimerService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SofabellApp : TimerApp(vibrateOnTicks = false), AssistantHost {
  val isVisible: StateFlow<Boolean> by lazy {
    val lifecycle = ProcessLifecycleOwner.get().lifecycle
    lifecycle.currentStateFlow
      .map { it.isAtLeast(Lifecycle.State.STARTED) }
      .stateIn(
        scope,
        SharingStarted.Eagerly,
        lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED),
      )
  }

  override fun startTimerService() = TimerService.start(this)

  override fun openTimer(): PendingIntent = MainActivity.pendingIntent(this)
}
