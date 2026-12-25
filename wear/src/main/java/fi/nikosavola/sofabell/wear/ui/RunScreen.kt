package fi.nikosavola.sofabell.wear.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.AmbientTickEffect
import androidx.wear.compose.foundation.LocalAmbientModeManager
import androidx.wear.compose.material3.FilledIconButton
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButtonColors
import androidx.wear.compose.material3.IconButtonDefaults
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.timer.Moment
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.ui.clockText
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.label
import fi.nikosavola.sofabell.ui.secondsText
import fi.nikosavola.sofabell.ui.shownSet
import kotlin.time.Duration
import kotlinx.coroutines.delay

private val RING_WIDTH = 8.dp
private val DIGITS_HEIGHT = 58.dp
private val DIGITS_SIZE = 50.dp
private val AMBIENT_COLOR = Color(0xFFC4C7C5)
private val BUTTON_WIDTH = 60.dp
private val BUTTON_HEIGHT = 48.dp

/** The current timer, with a ring that empties along the edge of the watch. */
@Composable
fun RunScreen(
  session: Session,
  now: () -> Duration,
  actions: WatchActions,
  modifier: Modifier = Modifier,
) {
  val isAmbient = LocalAmbientModeManager.current?.currentAmbientMode is AmbientMode.Ambient
  val time by rememberTime(session, now, isAmbient)
  // No time of day, because the ring takes the edge.
  ScreenScaffold(modifier, timeText = {}) {
    if (!isAmbient) TimerRing(session) { time }
    Column(
      Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Countdown(session, isAmbient) { time }
      // The space stays on a dimmed screen, so that nothing moves.
      Box(Modifier.height(BUTTON_HEIGHT)) { if (!isAmbient) Controls(session, actions) { time } }
      SetNumber(session) { time }
    }
  }
}

/** The clock. It moves every frame, or once a minute and between the timers on a dimmed screen. */
@Composable
private fun rememberTime(
  session: Session,
  now: () -> Duration,
  isAmbient: Boolean,
): State<Duration> {
  // Starting over with each session keeps its first frame from showing the time before it.
  val time = remember(session) { mutableStateOf(now()) }
  LaunchedEffect(session, now, isAmbient) {
    while (!session.isPaused) {
      if (isAmbient) {
        time.value = now()
        delay(session.momentAt(now()).remaining)
      } else {
        withInfiniteAnimationFrameMillis { time.value = now() }
      }
    }
  }
  LocalAmbientModeManager.current?.AmbientTickEffect { time.value = now() }
  return time
}

/** Already that of the set in the last seconds before it. */
private val Moment.ringColor: Color
  get() = (if (runUp > 0f) Phase.WORK else phase).watchColors.onBlack

/**
 * Drawn here because the indicator of the library animates to every new value, and stands still
 * when the value changes in every frame.
 */
@Composable
private fun TimerRing(session: Session, time: () -> Duration) {
  Canvas(Modifier.fillMaxSize().padding(2.dp)) {
    val moment = session.momentAt(time())
    val width = RING_WIDTH.toPx()
    val radius = (size.minDimension - width) / 2
    drawCircle(moment.ringColor.copy(alpha = 0.25f), radius, style = Stroke(width))
    drawArc(
      moment.ringColor,
      startAngle = -90f,
      sweepAngle = 360f * moment.fractionLeft,
      useCenter = false,
      topLeft = Offset(center.x - radius, center.y - radius),
      size = Size(radius * 2, radius * 2),
      style = Stroke(width, cap = StrokeCap.Round),
    )
  }
}

@Composable
private fun Countdown(session: Session, isAmbient: Boolean, time: () -> Duration) {
  val icon by remember(session) { derivedStateOf { session.momentAt(time()).icon } }
  val label by remember(session) { derivedStateOf { session.momentAt(time()).label } }
  val color by remember(session) { derivedStateOf { session.momentAt(time()).ringColor } }
  val text by
    remember(session, isAmbient) {
      derivedStateOf {
        val moment = session.momentAt(time())
        when {
          // Seconds would stand still there, and be wrong.
          isAmbient && !session.isPaused -> "${moment.remaining.inWholeMinutes}:--"
          moment.isRunUp -> secondsText(moment.remaining)
          else -> clockText(moment.remaining)
        }
      }
    }
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Icon(painterResource(icon), stringResource(label), Modifier.size(24.dp), tint = color)
    // The digits are large at any text size, and have to fit between the icon and the buttons.
    val digits = with(LocalDensity.current) { DIGITS_SIZE.toSp() }
    Box(Modifier.height(DIGITS_HEIGHT), Alignment.Center) {
      Text(
        text,
        color = if (isAmbient) AMBIENT_COLOR else Color.White,
        maxLines = 1,
        style =
          MaterialTheme.typography.numeralLarge.copy(
            fontSize = digits,
            lineHeight = digits,
            fontWeight = FontWeight.Black,
          ),
      )
    }
  }
}

/** Pause and skip while running, resume and stop while paused, as on the phone. */
@Composable
private fun Controls(session: Session, actions: WatchActions, time: () -> Duration) {
  val phase by remember(session) { derivedStateOf { session.momentAt(time()).phase } }
  val colors = phase.watchColors
  val quiet =
    IconButtonDefaults.filledIconButtonColors(colors.onBlack.copy(alpha = 0.3f), Color.White)
  val strong = IconButtonDefaults.filledIconButtonColors(colors.fill, colors.onFill)
  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    if (session.isPaused) {
      Control(R.drawable.ic_play_arrow, R.string.resume, strong, actions.onTogglePause)
      Control(R.drawable.ic_stop, R.string.stop, quiet, actions.onStop)
    } else {
      Control(R.drawable.ic_pause, R.string.pause, strong, actions.onTogglePause)
      Control(R.drawable.ic_skip_next, R.string.skip, quiet, actions.onSkip)
    }
  }
}

@Composable
private fun Control(
  @DrawableRes icon: Int,
  @StringRes label: Int,
  colors: IconButtonColors,
  onClick: () -> Unit,
) {
  FilledIconButton(
    onClick = onClick,
    colors = colors,
    shapes = IconButtonDefaults.animatedShapes(),
    modifier = Modifier.size(BUTTON_WIDTH, BUTTON_HEIGHT),
  ) {
    Icon(painterResource(icon), stringResource(label), Modifier.size(28.dp))
  }
}

@Composable
private fun SetNumber(session: Session, time: () -> Duration) {
  val set by remember(session) { derivedStateOf { session.momentAt(time()).shownSet } }
  val label = stringResource(R.string.set_number, set)
  Text(
    "#$set",
    Modifier.padding(top = 4.dp).semantics { contentDescription = label },
    color = AMBIENT_COLOR,
    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
  )
}
