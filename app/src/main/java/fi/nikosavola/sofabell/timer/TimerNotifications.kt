package fi.nikosavola.sofabell.timer

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.graphics.drawable.Icon
import android.os.Build
import android.text.format.DateUtils
import androidx.annotation.DrawableRes
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationCompat.Action
import androidx.core.app.NotificationCompat.Metric
import androidx.core.app.NotificationCompat.Metric.TimeDifference
import androidx.core.app.NotificationCompat.MetricStyle
import androidx.core.app.NotificationCompat.ProgressStyle
import androidx.core.app.NotificationCompat.ProgressStyle.Segment
import androidx.core.app.NotificationCompat.SEMANTIC_STYLE_CAUTION
import androidx.core.app.NotificationCompat.SEMANTIC_STYLE_INFO
import androidx.core.app.NotificationManagerCompat
import androidx.core.graphics.drawable.IconCompat
import fi.nikosavola.sofabell.MainActivity
import fi.nikosavola.sofabell.R
import fi.nikosavola.sofabell.core.R as CoreR
import fi.nikosavola.sofabell.ui.label
import fi.nikosavola.sofabell.ui.screenColors
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.toJavaDuration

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

  /** Whether the Live Update has a bar, which stands still between two notifications. */
  val hasBar: Boolean = hasLiveUpdates && Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN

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
    val builder =
      base(session, moment)
        .setRequestPromotedOngoing(true)
        .setColor(moment.phase.screenColors(isPaused = false).background.toArgb())
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
      // Without setUsesChronometer, because the header would then have the time a second time.
      builder.setStyle(times(session, moment)).setShowWhen(false)
    } else {
      builder
        .setLargeIcon(Icon.createWithResource(context, moment.badge))
        .setStyle(progress(session.plan, moment))
        .showTime(session, moment, now)
    }
    val (main, side) = session.buttons
    builder.addAction(main.toAction(Action.EMPHASIS_PRIMARY))
    builder.addAction(side.toAction(Action.EMPHASIS_SECONDARY))
    return builder.build()
  }

  private fun NotificationCompat.Builder.showTime(session: Session, moment: Moment, now: Duration) {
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

  /** The time left, and the length of what comes after it. The system counts down by itself. */
  @RequiresApi(Build.VERSION_CODES.CINNAMON_BUN)
  private fun times(session: Session, moment: Moment): MetricStyle {
    val format = TimeDifference.FORMAT_CHRONOMETER
    val left =
      if (session.isPaused) {
        TimeDifference.forPausedTimer((moment.remaining + ROUND_UP).toJavaDuration(), format)
      } else {
        TimeDifference.forTimer((moment.endsAt + ROUND_UP).inWholeMilliseconds, format)
      }
    val next = if (moment.phase == Phase.WORK) Phase.REST else Phase.WORK
    val nextName = context.getString(next.label)
    val nextLabel = if (next == Phase.WORK) "$nextName ${moment.set + 1}" else nextName
    val nextLength =
      TimeDifference.forPausedTimer(session.plan[next].length.toJavaDuration(), format)
    return MetricStyle()
      .addMetric(Metric(left, context.getString(R.string.time_left), moment.phase.semanticStyle))
      .addMetric(Metric(nextLength, nextLabel, next.semanticStyle))
  }

  /** The set and the rest after it as one bar, with the badge moving along. */
  private fun progress(plan: Plan, moment: Moment): ProgressStyle {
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
      .setProgressTrackerIcon(IconCompat.createWithResource(context, moment.badge))
  }

  private fun TimerButton.toAction(emphasis: Int) =
    Action.Builder(icon, context.getString(label), pendingIntent(context))
      .setStyleHint(Action.STYLE_ICON_ONLY)
      .setEmphasisHint(emphasis)
      .build()
}

@get:DrawableRes
private val Moment.badge: Int
  get() =
    when {
      isRunUp -> R.drawable.badge_ready
      phase == Phase.WORK -> R.drawable.badge_work
      else -> R.drawable.badge_rest
    }

/** Android shows caution in orange and info in blue, the colours of the app. */
private val Phase.semanticStyle: Int
  get() =
    when (this) {
      Phase.WORK -> SEMANTIC_STYLE_CAUTION
      Phase.REST -> SEMANTIC_STYLE_INFO
    }
