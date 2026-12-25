package fi.nikosavola.kellotus.timer

import android.content.Context
import android.content.res.ColorStateList
import android.widget.RemoteViews
import androidx.annotation.IdRes
import androidx.compose.ui.graphics.toArgb
import fi.nikosavola.kellotus.R
import fi.nikosavola.kellotus.ui.ScreenColors
import fi.nikosavola.kellotus.ui.icon
import fi.nikosavola.kellotus.ui.label
import fi.nikosavola.kellotus.ui.screenColors
import fi.nikosavola.kellotus.ui.shownSet

/** The running screen as a row, for a notification in the same colour. */
internal fun timerCard(context: Context, session: Session, moment: Moment): RemoteViews {
  val colors = moment.phase.screenColors(session.isPaused)
  val content = colors.content.toArgb()
  val (main, side) = session.buttons
  return RemoteViews(context.packageName, R.layout.notification_card).apply {
    setImageViewResource(R.id.card_phase, moment.icon)
    setInt(R.id.card_phase, "setColorFilter", content)
    setContentDescription(R.id.card_phase, context.getString(moment.label))
    setTextViewText(R.id.card_set, "#${moment.shownSet}")
    setTextColor(R.id.card_set, content)
    val endsAt = (moment.endsAt + ROUND_UP).inWholeMilliseconds
    setChronometer(R.id.card_time, endsAt, null, !session.isPaused)
    // A stopped chronometer still works out its text from the current time.
    if (session.isPaused) setTextViewText(R.id.card_time, countdownText(moment.remaining))
    setTextColor(R.id.card_time, content)
    button(context, R.id.card_main, main, ScreenColors(colors.content, colors.background))
    button(
      context,
      R.id.card_side,
      side,
      ScreenColors(colors.content.copy(alpha = 0.2f), colors.content),
    )
  }
}

private fun RemoteViews.button(
  context: Context,
  @IdRes id: Int,
  button: TimerButton,
  colors: ScreenColors,
) {
  setImageViewResource(id, button.icon)
  setContentDescription(id, context.getString(button.label))
  setInt(id, "setColorFilter", colors.content.toArgb())
  setColorStateList(
    id,
    "setBackgroundTintList",
    ColorStateList.valueOf(colors.background.toArgb()),
  )
  setOnClickPendingIntent(id, button.action.pendingIntent(context))
}
