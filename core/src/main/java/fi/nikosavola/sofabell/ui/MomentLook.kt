package fi.nikosavola.sofabell.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.timer.Moment
import fi.nikosavola.sofabell.timer.Phase

@get:DrawableRes
val Phase.icon: Int
  get() =
    when (this) {
      Phase.WORK -> R.drawable.ic_exercise
      Phase.REST -> R.drawable.ic_chair
    }

@get:StringRes
val Phase.label: Int
  get() =
    when (this) {
      Phase.WORK -> R.string.work
      Phase.REST -> R.string.rest
    }

@get:DrawableRes
val Moment.icon: Int
  get() =
    when {
      isLeadIn -> R.drawable.ic_timer_5
      isRunUp -> Phase.WORK.icon
      else -> phase.icon
    }

@get:StringRes
val Moment.label: Int
  get() = if (isRunUp) R.string.get_ready else phase.label

/** A lone digit in the last seconds before a set. */
val Moment.timeText: String
  get() = if (isRunUp) secondsText(remaining) else clockText(remaining)

/** The end of a rest already belongs to the set that is coming. */
val Moment.shownSet: Int
  get() = if (isRunUp) set + 1 else set
