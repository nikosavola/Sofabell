package fi.nikosavola.sofabell.timer

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fi.nikosavola.sofabell.core.R

/** A button of the running timer, on the screen or in the notification. */
enum class TimerButton(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
  PAUSE(R.drawable.ic_pause, R.string.pause),
  RESUME(R.drawable.ic_play_arrow, R.string.resume),
  SKIP(R.drawable.ic_skip_next, R.string.skip),
  STOP(R.drawable.ic_stop, R.string.stop),
}

/**
 * The main button and the one beside it. Only a paused workout can be stopped, so a stray tap never
 * loses the set count.
 */
val Session.buttons: Pair<TimerButton, TimerButton>
  get() =
    if (isPaused) TimerButton.RESUME to TimerButton.STOP else TimerButton.PAUSE to TimerButton.SKIP
