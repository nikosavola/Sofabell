package fi.nikosavola.sofabell.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.text.format.DateUtils
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.Action
import androidx.core.app.NotificationCompat.ProgressStyle
import androidx.core.app.NotificationCompat.ProgressStyle.Segment
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.IconCompat
import fi.nikosavola.sofabell.MainActivity
import fi.nikosavola.sofabell.R
import fi.nikosavola.sofabell.core.R as CoreR
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.label
import fi.nikosavola.sofabell.ui.screenColors
import fi.nikosavola.sofabell.ui.shownSet
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

private const val CHANNEL_ID = "timer"

/** The system rounds its countdowns down. With this they show the same second as the app. */
internal val ROUND_UP = 999.milliseconds

/** A stopped countdown, written the way the system writes a running one. */
internal fun countdownText(remaining: Duration): String =
  DateUtils.formatElapsedTime((remaining + ROUND_UP).inWholeSeconds)

/**
 * The ongoing notification, in two looks. The card has the colours of the app and pops up over
 * other apps. The Live Update has the countdown in the status bar, which Android only gives to its
 * own plain layouts.
 */
class TimerNotifications(private val context: Context) {
  private val manager = NotificationManagerCompat.from(context)

  val hasLiveUpdates: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

  /** False after the user has swiped it away. */
  val isShown: Boolean
    get() = manager.activeNotifications.any { it.id == ID }

  init {
    // High importance is what lets it pop up at the top of the screen. The cues are the sound.
    val channel =
      NotificationChannel(
        CHANNEL_ID,
        context.getString(CoreR.string.channel_timer),
        NotificationManager.IMPORTANCE_HIGH,
      )
    channel.setSound(null, null)
    channel.enableVibration(false)
    channel.setShowBadge(false)
    manager.createNotificationChannel(channel)
  }

  // Without the permission the call does nothing, and the timer works the same.
  @SuppressLint("MissingPermission")
  fun show(notification: Notification) {
    manager.notify(ID, notification)
  }

  /** For the status bar and the shade. */
  fun ongoing(session: Session?, now: Duration): Notification =
    when {
      session == null -> base(silent = true).build()
      hasLiveUpdates -> liveUpdate(session, now)
      else -> card(session, now, silent = true)
    }

  /** Pops up over other apps if it is not [silent]. */
  fun card(session: Session, now: Duration, silent: Boolean): Notification {
    val moment = session.momentAt(now)
    val views = timerCard(context, session, moment)
    return base(silent)
      .describe(session, moment)
      .setColor(moment.phase.screenColors(session.isPaused).background.toArgb())
      .setColorized(true)
      .setShowWhen(false)
      .setCustomContentView(views)
      .setCustomHeadsUpContentView(views)
      .setCustomBigContentView(views)
      .build()
  }

  internal fun liveUpdate(session: Session, now: Duration): Notification {
    val moment = session.momentAt(now)
    val badge =
      when {
        moment.isRunUp -> R.drawable.badge_ready
        moment.phase == Phase.WORK -> R.drawable.badge_work
        else -> R.drawable.badge_rest
      }
    val builder =
      base(silent = true)
        .describe(session, moment)
        .setRequestPromotedOngoing(true)
        .setColor(moment.phase.screenColors(isPaused = false).background.toArgb())
        .setLargeIcon(Icon.createWithResource(context, badge))
        .setStyle(progress(session.plan, moment, badge))
    if (session.isPaused) {
      builder
        .setContentText(countdownText(moment.remaining))
        .setShortCriticalText(countdownText(moment.remaining))
        .setShowWhen(false)
    } else {
      val left = moment.endsAt - now + ROUND_UP
      builder
        .setWhen(System.currentTimeMillis() + left.inWholeMilliseconds)
        .setUsesChronometer(true)
        .setChronometerCountDown(true)
    }
    val (main, side) = session.buttons
    builder.addAction(main.toAction(Action.EMPHASIS_PRIMARY))
    builder.addAction(side.toAction(Action.EMPHASIS_SECONDARY))
    return builder.build()
  }

  private fun base(silent: Boolean) =
    NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(CoreR.drawable.ic_exercise)
      .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
      .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
      .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
      .setContentTitle(context.getString(CoreR.string.work))
      .setContentIntent(MainActivity.pendingIntent(context))
      .setOngoing(true)
      .setSilent(silent)

  private fun NotificationCompat.Builder.describe(session: Session, moment: Moment) =
    setContentTitle("${context.getString(moment.label)} ${moment.shownSet}")
      // All that the status bar shows next to the time.
      .setSmallIcon(if (session.isPaused) CoreR.drawable.ic_pause else moment.icon)

  /** The set and the rest after it as one bar, with the [badge] moving along. */
  private fun progress(plan: Plan, moment: Moment, badge: Int): ProgressStyle {
    val done = moment.length - moment.remaining
    val progress =
      when {
        moment.isLeadIn -> Duration.ZERO
        moment.phase == Phase.WORK -> done
        else -> plan.work.length + done
      }
    return ProgressStyle()
      .setProgressSegments(
        Phase.entries.map {
          Segment(plan[it].length.inWholeSeconds.toInt())
            .setColor(it.screenColors(isPaused = false).background.toArgb())
        },
      )
      .setProgress(progress.inWholeSeconds.toInt())
      .setProgressTrackerIcon(IconCompat.createWithResource(context, badge))
  }

  private fun TimerButton.toAction(emphasis: Int) =
    Action.Builder(icon, context.getString(label), action.pendingIntent(context))
      .setStyleHint(Action.STYLE_ICON_ONLY)
      .setEmphasisHint(emphasis)
      .build()

  companion object {
    const val ID = 1
  }
}
