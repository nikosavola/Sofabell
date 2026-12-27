package fi.nikosavola.sofabell.wear.tile

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.wear.protolayout.ColorBuilders.ColorProp
import androidx.wear.protolayout.DimensionBuilders.AngularLayoutConstraint
import androidx.wear.protolayout.DimensionBuilders.DegreesProp
import androidx.wear.protolayout.DimensionBuilders.dp
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders.ANGULAR_ALIGNMENT_START
import androidx.wear.protolayout.LayoutElementBuilders.ARC_ANCHOR_START
import androidx.wear.protolayout.LayoutElementBuilders.Arc
import androidx.wear.protolayout.LayoutElementBuilders.ArcLine
import androidx.wear.protolayout.LayoutElementBuilders.HORIZONTAL_ALIGN_CENTER
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.LayoutElementBuilders.VERTICAL_ALIGN_CENTER
import androidx.wear.protolayout.layout.androidImageResource
import androidx.wear.protolayout.layout.box
import androidx.wear.protolayout.layout.column
import androidx.wear.protolayout.layout.imageResource
import androidx.wear.protolayout.layout.row
import androidx.wear.protolayout.layout.spacer
import androidx.wear.protolayout.material3.ButtonColors
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.protolayout.material3.Typography
import androidx.wear.protolayout.material3.icon
import androidx.wear.protolayout.material3.iconButton
import androidx.wear.protolayout.material3.text
import androidx.wear.protolayout.modifiers.LayoutModifier
import androidx.wear.protolayout.modifiers.clickable
import androidx.wear.protolayout.modifiers.contentDescription
import androidx.wear.protolayout.modifiers.loadAction
import androidx.wear.protolayout.modifiers.padding
import androidx.wear.protolayout.types.LayoutColor
import androidx.wear.protolayout.types.LayoutString
import androidx.wear.protolayout.types.argb
import androidx.wear.protolayout.types.asLayoutColor
import androidx.wear.protolayout.types.asLayoutString
import androidx.wear.protolayout.types.layoutString
import androidx.wear.protolayout.types.stringLayoutConstraint
import fi.nikosavola.sofabell.timer.Moment
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.TimerButton
import fi.nikosavola.sofabell.timer.buttons
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.shownSet
import fi.nikosavola.sofabell.ui.timeText
import fi.nikosavola.sofabell.wear.ui.quietColor
import fi.nikosavola.sofabell.wear.ui.restColors
import fi.nikosavola.sofabell.wear.ui.watchColors
import fi.nikosavola.sofabell.wear.ui.workColors
import java.time.Instant
import kotlin.time.Duration

private const val RING_WIDTH = 8f
private const val EDGE = 2f
private const val FULL_CIRCLE = 360f
private const val TRACK_ALPHA = 0.25f
private const val QUIET_ALPHA = 0.3f
private const val WIDEST_TIME = "00:00"
private const val WIDEST_SET = "#000"

/** What changes while the timer runs, or stands still while it is paused. */
private class TileLook(
  val time: LayoutString,
  val set: LayoutString,
  val degreesLeft: DegreesProp,
  val color: (work: Color, rest: Color) -> LayoutColor,
)

/** The same picture as the running timer in the app. */
internal fun MaterialScope.runTile(
  session: Session,
  now: Duration,
  bootedAt: Instant,
): LayoutElement {
  val moment = session.momentAt(now)
  val look =
    if (session.isPaused) {
      pausedLook(moment)
    } else {
      runningLook(moment, LiveSession(session, bootedAt))
    }
  return box(
    box(ring(look), width = expand(), height = expand(), modifier = LayoutModifier.padding(EDGE)),
    column(
      phaseIcon(look),
      text(look.time, typography = Typography.NUMERAL_LARGE, color = Color.White.toArgb().argb),
      controls(session, look),
      spacer(height = dp(4f)),
      text(
        look.set,
        typography = Typography.TITLE_MEDIUM,
        color = quietColor.toArgb().argb,
      ),
      horizontalAlignment = HORIZONTAL_ALIGN_CENTER,
    ),
    width = expand(),
    height = expand(),
    modifier = LayoutModifier.clickable(clickable(openApp(context), id = "open")),
    horizontalAlignment = HORIZONTAL_ALIGN_CENTER,
    verticalAlignment = VERTICAL_ALIGN_CENTER,
  )
}

private fun pausedLook(moment: Moment) =
  TileLook(
    time = moment.timeText.layoutString,
    set = "#${moment.shownSet}".layoutString,
    degreesLeft = DegreesProp.Builder(FULL_CIRCLE * moment.fractionLeft).build(),
    color = { work, rest -> (if (moment.looksLikeWork) work else rest).toArgb().argb },
  )

// The first watches with tiles can't work out the formulas. They get no time instead of a wrong
// one.
private fun runningLook(moment: Moment, live: LiveSession) =
  TileLook(
    time = live.timeText.asLayoutString("", stringLayoutConstraint(WIDEST_TIME)),
    set = live.setText.asLayoutString("", stringLayoutConstraint(WIDEST_SET)),
    degreesLeft = DegreesProp.Builder(FULL_CIRCLE).setDynamicValue(live.degreesLeft).build(),
    color = { work, rest ->
      live
        .color(work.toArgb(), rest.toArgb())
        .asLayoutColor((if (moment.looksLikeWork) work else rest).toArgb())
    },
  )

private val Moment.looksLikeWork
  get() = phase == Phase.WORK || isRunUp

private fun MaterialScope.phaseIcon(look: TileLook): LayoutElement {
  // An icon can't change by itself, but its colour can. So both are there and one is invisible.
  fun picture(phase: Phase, color: LayoutColor) =
    icon(
      imageResource(androidImageResource(phase.icon)),
      width = dp(24f),
      height = dp(24f),
      tintColor = color,
    )
  return box(
    picture(Phase.WORK, look.color(workColors.onBlack, Color.Transparent)),
    picture(Phase.REST, look.color(Color.Transparent, restColors.onBlack)),
  )
}

private fun ring(look: TileLook): LayoutElement {
  val color = look.color(workColors.onBlack, restColors.onBlack)
  val track =
    look.color(
      workColors.onBlack.copy(alpha = TRACK_ALPHA),
      restColors.onBlack.copy(alpha = TRACK_ALPHA),
    )
  return box(
    arc(DegreesProp.Builder(FULL_CIRCLE).build(), track),
    arc(look.degreesLeft, color),
    width = expand(),
    height = expand(),
  )
}

private fun arc(length: DegreesProp, color: LayoutColor): LayoutElement =
  Arc.Builder()
    .setAnchorAngle(DegreesProp.Builder(0f).build())
    .setAnchorType(ARC_ANCHOR_START)
    .addContent(
      ArcLine.Builder()
        .setLength(length)
        .setLayoutConstraintsForDynamicLength(
          AngularLayoutConstraint.Builder(FULL_CIRCLE)
            .setAngularAlignment(ANGULAR_ALIGNMENT_START)
            .build(),
        )
        .setThickness(dp(RING_WIDTH))
        .setColor(color.toProp())
        .build(),
    )
    .build()

private fun LayoutColor.toProp(): ColorProp =
  ColorProp.Builder(staticArgb).apply { dynamicArgb?.let(::setDynamicValue) }.build()

private fun MaterialScope.controls(session: Session, look: TileLook): LayoutElement {
  val (main, side) = session.buttons
  val strong = look.color(workColors.fill, restColors.fill)
  val quiet =
    look.color(
      workColors.onBlack.copy(alpha = QUIET_ALPHA),
      restColors.onBlack.copy(alpha = QUIET_ALPHA),
    )
  return row(
    control(main, session, strong),
    spacer(width = dp(6f)),
    control(side, session, quiet),
  )
}

private fun MaterialScope.control(
  button: TimerButton,
  session: Session,
  background: LayoutColor,
): LayoutElement =
  iconButton(
    onClick = clickable(loadAction(), id = button.clickId(session)),
    modifier = LayoutModifier.contentDescription(context.getString(button.label)),
    width = dp(60f),
    height = dp(48f),
    colors =
      ButtonColors(
        containerColor = background,
        iconColor = Phase.WORK.watchColors.onFill.toArgb().argb,
      ),
    iconContent = {
      icon(imageResource(androidImageResource(button.icon)), width = dp(28f), height = dp(28f))
    },
  )
