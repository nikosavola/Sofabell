package fi.nikosavola.kellotus

import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ProcessLifecycleOwner
import fi.nikosavola.kellotus.cue.CuePlayer
import fi.nikosavola.kellotus.timer.GymTimer
import fi.nikosavola.kellotus.timer.Plan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus

/** Holds what the screen and the service share. */
class KellotusApp : Application() {
  val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  val timer: GymTimer = GymTimer()
  lateinit var cues: CuePlayer
    private set

  val planStore: PlanStore by lazy { PlanStore(this, scope + Dispatchers.IO) }

  /** Null until it has been read from storage. */
  val plan: StateFlow<Plan?> by lazy { planStore.plan.stateIn(scope, SharingStarted.Eagerly, null) }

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

  override fun onCreate() {
    super.onCreate()
    // Not on first use, because a sound that is still loading plays nothing.
    cues = CuePlayer(this, scope)
  }
}
