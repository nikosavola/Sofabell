package fi.nikosavola.sofabell.wear.ui

import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
import androidx.wear.compose.foundation.LocalReduceMotion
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
import fi.nikosavola.sofabell.timer.TimerButton
import fi.nikosavola.sofabell.timer.buttons
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.label
import fi.nikosavola.sofabell.ui.secondsLeft
import fi.nikosavola.sofabell.ui.shownSet
import fi.nikosavola.sofabell.ui.timeText
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

private val RING_WIDTH = 8.dp
private val DIMMED_RING_WIDTH = 4.dp
private val DIMMED_BORDER = 1.5.dp
private const val TIDE_ALPHA = 0.45f
private val BURST_HOLD = 350.milliseconds
private val BURST_OPENING = 650.milliseconds
private val DIGITS_HEIGHT = 58.dp
private val DIGITS_SIZE = 50.dp
private val BUTTON_WIDTH = 60.dp
private val BUTTON_HEIGHT = 48.dp

private enum class Look {
  BRIGHT,

  /** Outlines and digits on black, which cost little and don't burn in. */
  DIMMED,

  /** As little as possible, for a longer battery life. */
  MINUTES,
}

/** The current timer, with a ring that empties along the edge of the watch. */
@Composable
fun RunScreen(
  session: Session,
  now: () -> Duration,
  actions: WatchActions,
  modifier: Modifier = Modifier,
) {
  val isAmbient = LocalAmbientModeManager.current?.currentAmbientMode is AmbientMode.Ambient
  val look =
    when {
      !isAmbient -> Look.BRIGHT
      session.plan.showsDimmedTime -> Look.DIMMED
      else -> Look.MINUTES
    }
  val time by rememberTime(session, now, look)
  // No time of day, because the ring takes the edge.
  ScreenScaffold(modifier, timeText = {}) {
    if (look != Look.MINUTES) TimerRing(session, look) { time }
    Column(
      Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.Center,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Countdown(session, look) { time }
      // The space stays without the buttons, so that nothing moves.
      Box(Modifier.height(BUTTON_HEIGHT)) {
        when (look) {
          Look.BRIGHT -> Controls(session, actions) { time }
          Look.DIMMED -> DimmedControls(session) { time }
          Look.MINUTES -> Unit
        }
      }
      SetNumber(session) { time }
    }
  }
}

/** The clock. It moves every frame, and on a dimmed screen only when the text on it changes. */
@Composable
private fun rememberTime(
  session: Session,
  now: () -> Duration,
  look: Look,
): State<Duration> {
  // Starting over with each session keeps its first frame from showing the time before it.
  val time = remember(session) { mutableStateOf(now()) }
  LaunchedEffect(session, now, look) {
    while (!session.isPaused) {
      if (look == Look.BRIGHT) {
        withInfiniteAnimationFrameMillis { time.value = now() }
      } else {
        time.value = now()
        // The minutes also follow the tick of the system below.
        val left = session.momentAt(time.value).remaining
        delay(if (look == Look.DIMMED) left - (left.secondsLeft - 1).seconds else left)
      }
    }
  }
  LocalAmbientModeManager.current?.AmbientTickEffect { time.value = now() }
  return time
}

/** Already that of the set in the last seconds before it. */
private val Moment.colors: WatchColors
  get() = (if (isRunUp) Phase.WORK else phase).watchColors

/** From 1 down to 0 while the colour of a new timer opens up from a full screen to the ring. */
private fun Session.burst(moment: Moment): Float {
  if (isPaused || moment.isLeadIn) return 0f
  val elapsed = moment.length - moment.remaining
  val left = 1 - ((elapsed - BURST_HOLD) / BURST_OPENING).toFloat().coerceIn(0f, 1f)
  return left * left
}

/**
 * Drawn here because the indicator of the library animates to every new value, and stands still
 * when the value changes in every frame.
 */
@Composable
private fun TimerRing(session: Session, look: Look, time: () -> Duration) {
  val isStill = look != Look.BRIGHT || LocalReduceMotion.current
  Canvas(Modifier.fillMaxSize().padding(2.dp)) {
    val moment = session.momentAt(time())
    val colors = moment.colors
    val width = RING_WIDTH.toPx()
    val stroke = if (look == Look.DIMMED) DIMMED_RING_WIDTH.toPx() else width
    val radius = (size.minDimension - width) / 2
    val inside = Path().apply { addOval(Rect(center, size.minDimension / 2)) }
    clipPath(inside) {
      val height = if (look == Look.DIMMED) 0f else size.height * moment.runUp
      drawRect(colors.fill, Offset(0f, size.height - height), alpha = TIDE_ALPHA)
    }
    drawCircle(colors.onBlack.copy(alpha = 0.25f), radius, style = Stroke(stroke))
    val burst = if (isStill) 0f else session.burst(moment)
    if (burst > 0f) {
      val band = size.minDimension / 2 * burst
      drawCircle(colors.fill, size.minDimension / 2 - band / 2, style = Stroke(band))
    }
    drawArc(
      colors.onBlack,
      startAngle = -90f,
      sweepAngle = 360f * moment.fractionLeft,
      useCenter = false,
      topLeft = Offset(center.x - radius, center.y - radius),
      size = Size(radius * 2, radius * 2),
      style = Stroke(stroke, cap = StrokeCap.Round),
    )
  }
}

@Composable
private fun Countdown(session: Session, look: Look, time: () -> Duration) {
  val hasBurst = look == Look.BRIGHT && !LocalReduceMotion.current
  val icon by remember(session) { derivedStateOf { session.momentAt(time()).icon } }
  val label by remember(session) { derivedStateOf { session.momentAt(time()).label } }
  val color by
    remember(session, hasBurst) {
      derivedStateOf {
        val moment = session.momentAt(time())
        // White over the burst, which has nearly the same colour as the icon.
        if (hasBurst && session.burst(moment) > 0f) Color.White else moment.colors.onBlack
      }
    }
  val text by
    remember(session, look) {
      derivedStateOf {
        val moment = session.momentAt(time())
        val hidesSeconds = look == Look.MINUTES && !session.isPaused
        if (hidesSeconds) "${moment.remaining.inWholeMinutes}:--" else moment.timeText
      }
    }
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Icon(painterResource(icon), stringResource(label), Modifier.size(24.dp), tint = color)
    // The digits are large at any text size, and have to fit between the icon and the buttons.
    val digits = with(LocalDensity.current) { DIGITS_SIZE.toSp() }
    Box(Modifier.height(DIGITS_HEIGHT), Alignment.Center) {
      Text(
        text,
        color = if (look == Look.MINUTES) quietColor else Color.White,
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

/** Pause and skip, or resume and stop. */
@Composable
private fun Controls(session: Session, actions: WatchActions, time: () -> Duration) {
  val colors by remember(session) { derivedStateOf { session.momentAt(time()).colors } }
  val quiet =
    IconButtonDefaults.filledIconButtonColors(colors.onBlack.copy(alpha = 0.3f), Color.White)
  val strong = IconButtonDefaults.filledIconButtonColors(colors.fill, colors.onFill)
  val (main, side) = session.buttons
  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    Control(main, strong, actions.onPress)
    Control(side, quiet, actions.onPress)
  }
}

/** Only a picture of them, as the first touch wakes the watch. */
@Composable
private fun DimmedControls(session: Session, time: () -> Duration) {
  val color by remember(session) { derivedStateOf { session.momentAt(time()).colors.onBlack } }
  val (main, side) = session.buttons
  Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
    for (button in listOf(main, side)) {
      Box(
        Modifier.size(BUTTON_WIDTH, BUTTON_HEIGHT).border(DIMMED_BORDER, color, CircleShape),
        Alignment.Center,
      ) {
        Icon(painterResource(button.icon), null, Modifier.size(28.dp), tint = color)
      }
    }
  }
}

@Composable
private fun Control(
  button: TimerButton,
  colors: IconButtonColors,
  onPress: (TimerButton) -> Unit,
) {
  FilledIconButton(
    onClick = { onPress(button) },
    colors = colors,
    shapes = IconButtonDefaults.animatedShapes(),
    modifier = Modifier.size(BUTTON_WIDTH, BUTTON_HEIGHT),
  ) {
    Icon(painterResource(button.icon), stringResource(button.label), Modifier.size(28.dp))
  }
}

@Composable
private fun SetNumber(session: Session, time: () -> Duration) {
  val set by remember(session) { derivedStateOf { session.momentAt(time()).shownSet } }
  val label = stringResource(R.string.set_number, set)
  Text(
    "#$set",
    Modifier.padding(top = 4.dp).semantics { contentDescription = label },
    color = quietColor,
    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
  )
}
