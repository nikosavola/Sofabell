package fi.nikosavola.sofabell.timer

import android.app.PendingIntent
import android.content.Context
import android.text.format.DateUtils
import androidx.core.app.NotificationCompat
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.label
import fi.nikosavola.sofabell.ui.shownSet
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

const val TIMER_NOTIFICATION_ID = 1
const val TIMER_CHANNEL_ID = "timer"

/** The system rounds its countdowns down. With this they show the same second as the app. */
val ROUND_UP = 999.milliseconds

/** A stopped countdown, written the way the system writes a running one. */
fun countdownText(remaining: Duration): String =
  DateUtils.formatElapsedTime((remaining + ROUND_UP).inWholeSeconds)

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

/** The time left, which the system counts down by itself unless the timer is paused. */
fun NotificationCompat.Builder.showTime(session: Session, moment: Moment, now: Duration) {
  if (session.isPaused) {
    setContentText(countdownText(moment.remaining))
    setShortCriticalText(countdownText(moment.remaining))
    setShowWhen(false)
  } else {
    val left = moment.endsAt - now + ROUND_UP
    setWhen(System.currentTimeMillis() + left.inWholeMilliseconds)
    setUsesChronometer(true)
    setChronometerCountDown(true)
  }
}
