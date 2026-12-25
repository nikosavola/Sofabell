package fi.nikosavola.kellotus.timer

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.widget.RemoteViews
import androidx.annotation.DrawableRes
import androidx.annotation.IdRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.applyCanvas
import androidx.core.graphics.createBitmap
import fi.nikosavola.kellotus.R
import fi.nikosavola.kellotus.ui.ScreenColors
import fi.nikosavola.kellotus.ui.icon
import fi.nikosavola.kellotus.ui.label
import fi.nikosavola.kellotus.ui.screenColors
import fi.nikosavola.kellotus.ui.shownSet

// The buttons as in notification_card.xml and card_button.xml.
private const val BUTTON_DP = 48
private const val ICON_DP = 24
private const val CORNER_DP = 20
private const val MARGIN_DP = 16

/** The running screen as a row, for a notification in the same colour. */
internal fun timerCard(context: Context, session: Session, moment: Moment): RemoteViews {
  val colors = moment.phase.screenColors(session.isPaused)
  val content = colors.content.toArgb()
  val (main, side) = session.buttons
  return RemoteViews(context.packageName, R.layout.notification_card).apply {
    // Older versions leave the colour and the margins of a custom layout to the app.
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
      val margin = (MARGIN_DP * context.resources.displayMetrics.density).toInt()
      setInt(R.id.card, "setBackgroundColor", colors.background.toArgb())
      setViewPadding(R.id.card, margin, 0, margin, 0)
    }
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
  setContentDescription(id, context.getString(button.label))
  setOnClickPendingIntent(id, button.action.pendingIntent(context))
  if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    setImageViewResource(id, button.icon)
    setInt(id, "setColorFilter", colors.content.toArgb())
    setColorStateList(
      id,
      "setBackgroundTintList",
      ColorStateList.valueOf(colors.background.toArgb()),
    )
  } else {
    setInt(id, "setBackgroundColor", Color.TRANSPARENT)
    setImageViewBitmap(id, drawButton(context, button.icon, colors))
  }
}

/** Android 11 can't tint the background of a view in a notification. */
private fun drawButton(context: Context, @DrawableRes icon: Int, colors: ScreenColors): Bitmap {
  val density = context.resources.displayMetrics.density
  val size = (BUTTON_DP * density).toInt()
  val inset = (size - (ICON_DP * density).toInt()) / 2
  return createBitmap(size, size).applyCanvas {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.background.toArgb() }
    val radius = CORNER_DP * density
    drawRoundRect(0f, 0f, size.toFloat(), size.toFloat(), radius, radius, paint)
    checkNotNull(context.getDrawable(icon)).mutate().run {
      setTint(colors.content.toArgb())
      setBounds(inset, inset, size - inset, size - inset)
      draw(this@applyCanvas)
    }
  }
}
