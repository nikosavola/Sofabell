package fi.nikosavola.sofabell.wear

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.timer.Moment
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.label
import fi.nikosavola.sofabell.ui.shownSet
import kotlin.time.Duration

private const val CHANNEL_ID = "timer"

/**
 * The timer on the watch face and among the recent apps, one tap from the app. It also keeps the
 * app on screen when the watch dims.
 */
class OngoingTimer(private val context: Context) {
  private val manager = NotificationManagerCompat.from(context)

  init {
    manager.createNotificationChannel(
      NotificationChannel(
        CHANNEL_ID,
        context.getString(R.string.channel_timer),
        NotificationManager.IMPORTANCE_LOW,
      ),
    )
  }

  // Without the permission the call does nothing, and the timer works the same.
  @SuppressLint("MissingPermission")
  fun show(session: Session, now: Duration) {
    manager.notify(ID, build(session, now))
  }

  fun build(session: Session?, now: Duration): Notification {
    val open = MainActivity.pendingIntent(context)
    val moment = session?.momentAt(now)
    val icon = if (session?.isPaused == true) R.drawable.ic_pause else moment?.icon
    val builder =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(icon ?: R.drawable.ic_exercise)
        .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setContentTitle(moment?.let(::title) ?: context.getString(R.string.work))
        .setContentIntent(open)
        .setOngoing(true)
        .setLocalOnly(true)
        .setSilent(true)
    if (moment != null) {
      OngoingActivity.Builder(context, ID, builder)
        .setStaticIcon(icon ?: R.drawable.ic_exercise)
        .setTouchIntent(open)
        .setStatus(status(moment, session.pausedAt))
        .build()
        .apply(context)
    }
    return builder.build()
  }

  private fun title(moment: Moment) = "${context.getString(moment.label)} ${moment.shownSet}"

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
      .addPart("title", Status.TextPart(title(moment)))
      .addPart("time", timer)
      .build()
  }

  companion object {
    const val ID = 1
  }
}
