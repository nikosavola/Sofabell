package fi.nikosavola.sofabell

import android.app.Application
import android.app.PendingIntent
import fi.nikosavola.sofabell.cue.CuePlayer
import fi.nikosavola.sofabell.timer.GymTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.plus

/** What an app needs for an assistant to run its timer. */
interface AssistantHost {
  /** Keeps a new session going outside the screen. */
  fun startTimerService()

  /** Opens the timer on the screen. */
  fun openTimer(): PendingIntent
}

/** Holds what the screen and the service of an app share. */
open class TimerApp(private val vibrateOnTicks: Boolean) : Application() {
  val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  val timer: GymTimer = GymTimer()
  lateinit var cues: CuePlayer
    private set

  val planStore: PlanStore by lazy { PlanStore(this, scope + Dispatchers.IO) }

  override fun onCreate() {
    super.onCreate()
    // Not on first use, because a sound that is still loading plays nothing.
    cues = CuePlayer(this, scope, vibrateOnTicks)
  }
}
