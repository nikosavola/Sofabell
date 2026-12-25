package fi.nikosavola.sofabell.wear

import android.app.Application
import fi.nikosavola.sofabell.PlanStore
import fi.nikosavola.sofabell.cue.CuePlayer
import fi.nikosavola.sofabell.timer.GymTimer
import fi.nikosavola.sofabell.timer.Plan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.plus

/** Holds what the screen and the service share. */
class WearApp : Application() {
  val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  val timer: GymTimer = GymTimer()
  lateinit var cues: CuePlayer
    private set

  val planStore: PlanStore by lazy { PlanStore(this, scope + Dispatchers.IO) }

  /** Null until it has been read from storage. */
  val plan: StateFlow<Plan?> by lazy { planStore.plan.stateIn(scope, SharingStarted.Eagerly, null) }

  override fun onCreate() {
    super.onCreate()
    // Not on first use, because a sound that is still loading plays nothing.
    cues = CuePlayer(this, scope, vibrateOnTicks = true)
  }
}
