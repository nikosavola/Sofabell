package fi.nikosavola.sofabell.assistant

import android.app.ForegroundServiceStartNotAllowedException
import android.app.PendingIntent
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionElementAlreadyExistsException
import androidx.appfunctions.AppFunctionElementNotFoundException
import androidx.appfunctions.AppFunctionInvalidArgumentException
import androidx.appfunctions.AppFunctionNotSupportedException
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import androidx.appfunctions.AppFunctionStringValueConstraint
import fi.nikosavola.sofabell.AssistantHost
import fi.nikosavola.sofabell.TimerApp
import fi.nikosavola.sofabell.timer.GymTimer
import fi.nikosavola.sofabell.timer.Interval
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.ui.secondsLeft
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/** The state of the timer. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class TimerStatus(
  /**
   * What the timer counts down: "set", "rest", "get ready" for the 5 seconds before the first set,
   * or "none" when it is stopped.
   */
  @property:AppFunctionStringValueConstraint(enumValues = ["set", "rest", "get ready", "none"])
  val phase: String,
  /** The number of the current set, counted from 1. 0 before the first set and when stopped. */
  val setNumber: Int,
  /** The seconds left of the current phase. 0 when the timer is stopped. */
  val secondsLeft: Int,
  /** Whether the timer is paused. */
  val isPaused: Boolean,
  /** The length of a set in seconds. */
  val setSeconds: Int,
  /** The length of a rest in seconds. */
  val restSeconds: Int,
  /**
   * Opens the timer on the screen. On Android 17 and newer, a timer that was started while the app
   * was closed makes no sound until the app has been opened.
   */
  val openTimer: PendingIntent,
)

/** What an assistant can do with the timer. It reads the comments of the functions. */
@RequiresApi(Build.VERSION_CODES.BAKLAVA)
@AppFunctionServiceEntryPoint(
  serviceName = "TimerFunctionService",
  appFunctionXmlFileName = "timer_functions",
)
abstract class TimerFunctions : AppFunctionService() {
  private val app by lazy { application as TimerApp }
  private val host by lazy { application as AssistantHost }

  /**
   * Starts the gym timer, which alternates between a set and a rest until it is stopped. Before the
   * first set there are 5 seconds to get ready, unless the user has turned that off. Fails if a
   * timer is already running or paused. The given lengths are for this timer only and are not
   * saved.
   *
   * @param setSeconds The length of a set in seconds, from 1 to 3599. If null, the saved length.
   * @param restSeconds The length of a rest in seconds, from 1 to 3599. If null, the saved length.
   * @return The state of the started timer.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun startTimer(setSeconds: Int? = null, restSeconds: Int? = null): TimerStatus {
    val saved = app.planStore.plan.filterNotNull().first()
    val plan =
      saved.copy(work = saved.work.lasting(setSeconds), rest = saved.rest.lasting(restSeconds))
    // Starting the service again from the background would mute a timer that has its sounds.
    if (app.timer.session.value != null) {
      throw AppFunctionElementAlreadyExistsException("A timer is already running or paused.")
    }
    app.timer.start(plan)
    try {
      host.startTimerService()
    } catch (_: ForegroundServiceStartNotAllowedException) {
      app.timer.stop()
      throw AppFunctionNotSupportedException("The timer can only be started in the app right now.")
    }
    return status()
  }

  /**
   * Pauses the timer. A paused timer stays paused.
   *
   * @return The state of the paused timer.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun pauseTimer(): TimerStatus = control(GymTimer::pause)

  /**
   * Resumes the paused timer from where it was. A running timer goes on.
   *
   * @return The state of the running timer.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun resumeTimer(): TimerStatus = control(GymTimer::resume)

  /**
   * Ends the current set or rest early and moves on to the next one. While getting ready, it starts
   * the first set at once.
   *
   * @return The state of the timer after moving on.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun skipPhase(): TimerStatus = control(GymTimer::skip)

  /**
   * Stops the timer and clears the count of sets.
   *
   * @return The state from just before the timer stopped, with the number of the last set.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true)
  suspend fun stopTimer(): TimerStatus {
    val last = control {}
    app.timer.stop()
    return last
  }

  /**
   * Gets the state of the timer: its phase, the number of the set and the seconds left.
   *
   * @return The state of the timer. When it is stopped, the lengths are the saved ones.
   */
  @AppFunctionDeclaration(isDescribedByKDoc = true) suspend fun getTimer(): TimerStatus = status()

  private suspend fun control(action: GymTimer.() -> Unit): TimerStatus {
    if (app.timer.session.value == null) {
      throw AppFunctionElementNotFoundException("No timer is running or paused.")
    }
    app.timer.action()
    return status()
  }

  private suspend fun status(): TimerStatus {
    val session = app.timer.session.value
    val moment = session?.momentAt(app.timer.now())
    val plan = session?.plan ?: app.planStore.plan.filterNotNull().first()
    return TimerStatus(
      phase =
        when (moment?.phase) {
          Phase.WORK -> "set"
          Phase.REST if moment.isLeadIn -> "get ready"
          Phase.REST -> "rest"
          null -> "none"
        },
      setNumber = moment?.set ?: 0,
      secondsLeft = moment?.remaining?.secondsLeft ?: 0,
      isPaused = session?.isPaused == true,
      setSeconds = plan.work.length.secondsLeft,
      restSeconds = plan.rest.length.secondsLeft,
      openTimer = host.openTimer(),
    )
  }
}

private fun Interval.lasting(seconds: Int?): Interval {
  val length = seconds?.seconds ?: return this
  if (length !in Interval.MIN_LENGTH..Interval.MAX_LENGTH) {
    throw AppFunctionInvalidArgumentException("$seconds seconds is not between 1 and 3599.")
  }
  return copy(length = length)
}
