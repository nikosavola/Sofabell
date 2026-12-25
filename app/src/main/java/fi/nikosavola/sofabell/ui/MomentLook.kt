package fi.nikosavola.sofabell.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fi.nikosavola.sofabell.R
import fi.nikosavola.sofabell.timer.Moment
import fi.nikosavola.sofabell.timer.Phase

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

/** The end of a rest already belongs to the set that is coming. */
val Moment.shownSet: Int
  get() = if (isRunUp) set + 1 else set
