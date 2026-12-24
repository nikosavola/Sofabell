package fi.nikosavola.kellotus.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.Metric
import androidx.core.app.NotificationCompat.Metric.TimeDifference
import androidx.core.app.NotificationCompat.MetricStyle
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.PendingIntentCompat
import fi.nikosavola.kellotus.MainActivity
import fi.nikosavola.kellotus.R
import fi.nikosavola.kellotus.ui.clockText
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.toJavaDuration

private const val CHANNEL_ID = "timer"

// Notification buttons and metrics need text. Emoji read the same everywhere, and TalkBack names
// them in the phone's own language.
private const val WORK_EMOJI = "\uD83C\uDFCB\uFE0F"
private const val REST_EMOJI = "\uD83D\uDECB\uFE0F"
private const val PAUSE_EMOJI = "\u23F8\uFE0F"
private const val PLAY_EMOJI = "\u25B6\uFE0F"
private const val SKIP_EMOJI = "\u23ED\uFE0F"
private const val STOP_EMOJI = "\u23F9\uFE0F"

// The system rounds its countdowns down. With this they show the same second as the app.
private val ROUND_UP = 999.milliseconds

/** The ongoing notification, shown as a countdown in the status bar where Android supports it. */
class TimerNotifications(private val context: Context) {
  private val manager = NotificationManagerCompat.from(context)

  init {
    // High importance is what lets it pop up at the top of the screen. The cues are the sound.
    val channel =
      NotificationChannel(
        CHANNEL_ID,
        context.getString(R.string.channel_timer),
        NotificationManager.IMPORTANCE_HIGH,
      )
    channel.setSound(null, null)
    channel.enableVibration(false)
    channel.setShowBadge(false)
    manager.createNotificationChannel(channel)
  }

  // Without the permission the call does nothing, and the timer works the same.
  @SuppressLint("MissingPermission")
  fun show(session: Session, now: Duration, quiet: Boolean) {
    manager.notify(ID, build(session, now, quiet))
  }

  /** A [quiet] notification does not pop up over the screen. */
  fun build(session: Session?, now: Duration, quiet: Boolean): Notification {
    val builder =
      NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_exercise)
        .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setContentTitle(WORK_EMOJI)
        .setContentIntent(openApp())
        .setOngoing(true)
        .setRequestPromotedOngoing(true)
        .setSilent(quiet)
    if (session != null) builder.describe(session, session.momentAt(now), now)
    return builder.build()
  }

  private fun NotificationCompat.Builder.describe(
    session: Session,
    moment: Moment,
    now: Duration,
  ) {
    val isWork = moment.phase == Phase.WORK
    // All that the status bar shows next to the time.
    setSmallIcon(
      when {
        session.isPaused -> R.drawable.ic_pause
        isWork -> R.drawable.ic_exercise
        else -> R.drawable.ic_chair
      },
    )
    val phase = if (isWork) WORK_EMOJI else REST_EMOJI
    val set = "#${moment.set}"
    setContentTitle("$phase $set")
    setColor(context.getColor(if (isWork) R.color.brand else R.color.rest))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
      setContentTitle(phase)
      setShowWhen(false)
      setStyle(metrics(session, moment, set))
    } else if (session.isPaused) {
      setContentText(clockText(moment.remaining))
      setShortCriticalText(clockText(moment.remaining))
      setShowWhen(false)
    } else {
      setWhen(System.currentTimeMillis() + (moment.endsAt - now + ROUND_UP).inWholeMilliseconds)
      setUsesChronometer(true)
      setChronometerCountDown(true)
    }
    // The same buttons in the same places as in the app.
    if (session.isPaused) {
      addAction(R.drawable.ic_play_arrow, PLAY_EMOJI, TimerAction.TOGGLE_PAUSE)
      addAction(R.drawable.ic_stop, STOP_EMOJI, TimerAction.STOP)
    } else {
      addAction(R.drawable.ic_pause, PAUSE_EMOJI, TimerAction.TOGGLE_PAUSE)
      addAction(R.drawable.ic_skip_next, SKIP_EMOJI, TimerAction.SKIP)
    }
  }

  @RequiresApi(Build.VERSION_CODES.CINNAMON_BUN)
  private fun metrics(session: Session, moment: Moment, label: String): MetricStyle {
    val format = TimeDifference.FORMAT_CHRONOMETER
    val countdown =
      if (session.isPaused) {
        TimeDifference.forPausedTimer((moment.remaining + ROUND_UP).toJavaDuration(), format)
      } else {
        TimeDifference.forTimer((moment.endsAt + ROUND_UP).inWholeMilliseconds, format)
      }
    return MetricStyle().addMetric(Metric(countdown, label))
  }

  private fun NotificationCompat.Builder.addAction(
    @DrawableRes icon: Int,
    title: String,
    action: TimerAction,
  ) {
    addAction(icon, title, action.pendingIntent(context))
  }

  private fun openApp(): PendingIntent? =
    PendingIntentCompat.getActivity(context, 0, MainActivity.intent(context), 0, false)

  companion object {
    const val ID = 1
  }
}
