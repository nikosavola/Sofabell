package fi.nikosavola.sofabell.wear.tile

import androidx.compose.ui.graphics.toArgb
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.VERTICAL_ALIGN_CENTER
import androidx.wear.protolayout.layout.androidImageResource
import androidx.wear.protolayout.layout.box
import androidx.wear.protolayout.layout.column
import androidx.wear.protolayout.layout.imageResource
import androidx.wear.protolayout.layout.spacer
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.buttonGroup
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.iconEdgeButton
import androidx.wear.protolayout.material3.primaryLayout
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.modifiers.LayoutModifier
import androidx.wear.protolayout.modifiers.background
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.modifiers.clip
import androidx.wear.protolayout.modifiers.contentDescription
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.layoutString
import fi.nikosavola.sofabell.core.R as CoreR
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.ui.clockText
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.wear.R
import fi.nikosavola.sofabell.wear.ui.watchColors
import fi.nikosavola.sofabell.wear.ui.workColors
import kotlin.time.Duration.Companion.minutes

private const val CORNER = 26f
private val ICON_SIZE = dp(26f)

/** The length of a set and of a rest, and the start button. */
internal fun MaterialScope.setupTile(plan: Plan): LayoutElement =
  primaryLayout(
    mainSlot = {
      buttonGroup {
        for (phase in Phase.entries) buttonGroupItem { lengthCard(phase, plan) }
      }
    },
    bottomSlot = {
      iconEdgeButton(
        onClick = clickable(openApp(context, start = true), id = "start"),
        modifier = LayoutModifier.contentDescription(context.getString(CoreR.string.start)),
        colors =
          ButtonColors(
            containerColor = workColors.fill.toArgb().argb,
            iconColor = workColors.onFill.toArgb().argb,
          ),
        iconContent = { icon(imageResource(androidImageResource(CoreR.drawable.ic_play_arrow))) },
      )
    },
  )

private fun MaterialScope.lengthCard(phase: Phase, plan: Plan): LayoutElement {
  val time = clockText(plan[phase].length)
  val label =
    when (phase) {
      Phase.WORK -> context.getString(R.string.work_length, time)
      Phase.REST -> context.getString(R.string.rest_length, time)
    }
  val color = phase.watchColors.onFill.toArgb().argb
  // Both cards have the same size of digits, and those of 12:30 have to fit on a small watch.
  val isLong = Phase.entries.any { plan[it].length >= 10.minutes }
  val typography = if (isLong) Typography.NUMERAL_EXTRA_SMALL else Typography.NUMERAL_SMALL
  return box(
    column(
      icon(
        imageResource(androidImageResource(phase.icon)),
        width = ICON_SIZE,
        height = ICON_SIZE,
        tintColor = color,
      ),
      spacer(height = dp(2f)),
      text(time.layoutString, typography = typography, color = color),
      horizontalAlignment = HORIZONTAL_ALIGN_CENTER,
    ),
    width = expand(),
    height = expand(),
    modifier =
      LayoutModifier.contentDescription(label)
        .background(phase.watchColors.fill.toArgb().argb)
        .clip(CORNER)
        .clickable(clickable(openApp(context), id = phase.name)),
    horizontalAlignment = HORIZONTAL_ALIGN_CENTER,
    verticalAlignment = VERTICAL_ALIGN_CENTER,
  )
}
