package fi.nikosavola.sofabell.timer

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fi.nikosavola.sofabell.core.R

/** A button of the notification. */
internal enum class TimerButton(
  @param:DrawableRes val icon: Int,
  @param:StringRes val label: Int,
  val action: TimerAction,
) {
  PAUSE(R.drawable.ic_pause, R.string.pause, TimerAction.TOGGLE_PAUSE),
  RESUME(R.drawable.ic_play_arrow, R.string.resume, TimerAction.TOGGLE_PAUSE),
  SKIP(R.drawable.ic_skip_next, R.string.skip, TimerAction.SKIP),
  STOP(R.drawable.ic_stop, R.string.stop, TimerAction.STOP),
}

/** The main button and the one beside it, the same as in the app. */
internal val Session.buttons: Pair<TimerButton, TimerButton>
  get() =
    if (isPaused) TimerButton.RESUME to TimerButton.STOP else TimerButton.PAUSE to TimerButton.SKIP
