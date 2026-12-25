package fi.nikosavola.sofabell.timer

import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.label
import fi.nikosavola.sofabell.ui.shownSet

const val TIMER_NOTIFICATION_ID = 1
const val TIMER_CHANNEL_ID = "timer"

/** What the ongoing notification has in both apps. The session is null when it has just ended. */
fun timerNotification(
  context: Context,
  session: Session?,
  moment: Moment?,
  openApp: PendingIntent,
): NotificationCompat.Builder {
  val icon =
    if (session?.isPaused == true) R.drawable.ic_pause else moment?.icon ?: R.drawable.ic_exercise
  return NotificationCompat.Builder(context, TIMER_CHANNEL_ID)
    .setSmallIcon(icon)
    .setContentTitle(moment?.title(context) ?: context.getString(R.string.work))
    .setContentIntent(openApp)
    .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
    .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
    .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
    .setOngoing(true)
    .setSilent(true)
}

fun Moment.title(context: Context): String = "${context.getString(label)} $shownSet"
