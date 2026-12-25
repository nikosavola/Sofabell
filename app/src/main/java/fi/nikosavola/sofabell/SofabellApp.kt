package fi.nikosavola.sofabell

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class SofabellApp : TimerApp(vibrateOnTicks = false) {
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
}
