package fi.nikosavola.kellotus.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import fi.nikosavola.kellotus.R
import fi.nikosavola.kellotus.timer.Moment
import fi.nikosavola.kellotus.timer.Phase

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
