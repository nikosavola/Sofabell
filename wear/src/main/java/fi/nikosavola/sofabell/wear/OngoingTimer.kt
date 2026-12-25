package fi.nikosavola.sofabell.wear

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationManagerCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.timer.Moment
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.TIMER_CHANNEL_ID
import fi.nikosavola.sofabell.timer.TIMER_NOTIFICATION_ID
import fi.nikosavola.sofabell.timer.timerNotification
import fi.nikosavola.sofabell.timer.title
import fi.nikosavola.sofabell.ui.icon
import kotlin.time.Duration

/**
 * The timer on the watch face and among the recent apps, one tap from the app. It also keeps the
 * app on screen when the watch dims.
 */
class OngoingTimer(private val context: Context) {
  private val manager = NotificationManagerCompat.from(context)

  init {
    manager.createNotificationChannel(
      NotificationChannel(
        TIMER_CHANNEL_ID,
        context.getString(R.string.channel_timer),
        NotificationManager.IMPORTANCE_LOW,
      ),
    )
  }

  // Without the permission the call does nothing, and the timer works the same.
  @SuppressLint("MissingPermission")
  fun show(session: Session, now: Duration) {
    manager.notify(TIMER_NOTIFICATION_ID, build(session, now))
  }

  fun build(session: Session?, now: Duration): Notification {
    val open = MainActivity.pendingIntent(context)
    val moment = session?.momentAt(now)
    val builder = timerNotification(context, session, moment, open).setLocalOnly(true)
    if (moment != null) {
      OngoingActivity.Builder(context, TIMER_NOTIFICATION_ID, builder)
        .setStaticIcon(if (session.isPaused) R.drawable.ic_pause else moment.icon)
        .setTouchIntent(open)
        .setStatus(status(moment, session.pausedAt))
        .build()
        .apply(context)
    }
    return builder.build()
  }

  private fun status(moment: Moment, pausedAt: Duration?): Status {
    val endsAt = moment.endsAt.inWholeMilliseconds
    val timer =
      if (pausedAt == null) {
        Status.TimerPart(endsAt)
      } else {
        Status.TimerPart(endsAt, pausedAt.inWholeMilliseconds)
      }
    return Status.Builder()
      .addTemplate("#title# #time#")
      .addPart("title", Status.TextPart(moment.title(context)))
      .addPart("time", timer)
      .build()
  }
}
