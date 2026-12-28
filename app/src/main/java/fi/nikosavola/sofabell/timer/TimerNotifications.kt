package fi.nikosavola.sofabell.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.text.format.DateUtils
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat.Action
import androidx.core.app.NotificationCompat.ProgressStyle
import androidx.core.app.NotificationCompat.ProgressStyle.Segment
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.IconCompat
import fi.nikosavola.sofabell.MainActivity
import fi.nikosavola.sofabell.R
import fi.nikosavola.sofabell.core.R as CoreR
import fi.nikosavola.sofabell.ui.screenColors
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

internal const val QUIET_CHANNEL_ID = "timer_quiet"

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
class TimerNotifications(
  private val context: Context,
  private val isAppVisible: () -> Boolean,
) {
  private val manager = NotificationManagerCompat.from(context)

  val hasLiveUpdates: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA

  /** False after the user has swiped it away. */
  val isShown: Boolean
    get() = manager.activeNotifications.any { it.id == TIMER_NOTIFICATION_ID }

  init {
    // High importance is what lets it pop up at the top of the screen. The cues are the sound.
    createChannel(
      TIMER_CHANNEL_ID,
      CoreR.string.channel_timer,
      NotificationManager.IMPORTANCE_HIGH,
    )
    // On a Samsung phone a silent notification in the channel above still popped up over the app.
    createChannel(
      QUIET_CHANNEL_ID,
      R.string.channel_timer_quiet,
      NotificationManager.IMPORTANCE_LOW,
    )
  }

  private fun createChannel(id: String, @StringRes name: Int, importance: Int) {
    val channel = NotificationChannel(id, context.getString(name), importance)
    channel.setSound(null, null)
    channel.enableVibration(false)
    channel.setShowBadge(false)
    manager.createNotificationChannel(channel)
  }

  // Without the permission the call does nothing, and the timer works the same.
  @SuppressLint("MissingPermission")
  fun show(notification: Notification) {
    manager.notify(TIMER_NOTIFICATION_ID, notification)
  }

  /** For the status bar and the shade. */
  fun ongoing(session: Session?, now: Duration): Notification =
    when {
      session == null -> base(null, null).build()
      hasLiveUpdates -> liveUpdate(session, now)
      else -> card(session, now, silent = true)
    }

  /** Pops up over other apps if it is not [silent]. */
  fun card(session: Session, now: Duration, silent: Boolean): Notification {
    val moment = session.momentAt(now)
    val views = timerCard(context, session, moment)
    return base(session, moment)
      .setSilent(silent)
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
      base(session, moment)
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

  private fun base(session: Session?, moment: Moment?) =
    timerNotification(context, session, moment, MainActivity.pendingIntent(context))
      .setChannelId(
        if (isAppVisible() && !isAnyChannelOff()) QUIET_CHANNEL_ID else TIMER_CHANNEL_ID,
      )

  /** Android drops updates in a channel that is off, and the last one in the other would stay. */
  private fun isAnyChannelOff() =
    listOf(TIMER_CHANNEL_ID, QUIET_CHANNEL_ID).any {
      manager.getNotificationChannel(it)?.importance == NotificationManager.IMPORTANCE_NONE
    }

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
    Action.Builder(icon, context.getString(label), pendingIntent(context))
      .setStyleHint(Action.STYLE_ICON_ONLY)
      .setEmphasisHint(emphasis)
      .build()
}
