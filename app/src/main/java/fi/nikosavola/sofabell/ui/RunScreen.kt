package fi.nikosavola.sofabell.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.keepScreenOn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Session
import kotlin.time.Duration

private val RING_WIDTH = 16.dp
private val RING_WAVELENGTH = 56.dp
private val CONTROL_HEIGHT = 104.dp
private val CONTROL_ICON_SIZE = 48.dp
private val MAX_CONTROLS_WIDTH = 480.dp
private const val SIDE_WEIGHT = 1f
private const val MAIN_WEIGHT = 2f

// Shares of the ring's diameter.
private const val ICON_FRACTION = 0.16f
private const val TEXT_FRACTION = 0.68f
private const val TEXT_HEIGHT_FRACTION = 0.4f
private const val MAX_TEXT_FRACTION = 0.5f
private const val SET_FRACTION = 0.15f

private val MIN_TEXT_SIZE = 8.sp

/** The current timer in its own colour, big enough to read from the bench. */
@Composable
fun RunScreen(
  session: Session,
  now: () -> Duration,
  actions: SofabellActions,
  modifier: Modifier = Modifier,
) {
  val time by rememberTime(session, now)
  val phase by remember(session) { derivedStateOf { session.momentAt(time).phase } }
  val colors = phase.colors.screen(session.isPaused)
  CompositionLocalProvider(LocalContentColor provides colors.content) {
    BoxWithConstraints(
      modifier
        .fillMaxSize()
        .risingSet(session) { time }
        .then(if (session.isPaused) Modifier else Modifier.keepScreenOn())
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .padding(16.dp),
    ) {
      val ring: @Composable (Modifier) -> Unit = {
        Box(it, Alignment.Center) { TimerRing(session, { time }, Modifier.aspectRatio(1f)) }
      }
      if (maxWidth > maxHeight) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(24.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          ring(Modifier.weight(1f).fillMaxHeight())
          Box(Modifier.weight(1f), Alignment.Center) { Controls(session.isPaused, colors, actions) }
        }
      } else {
        Column(
          verticalArrangement = Arrangement.spacedBy(16.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          ring(Modifier.weight(1f).fillMaxWidth())
          Controls(session.isPaused, colors, actions)
        }
      }
    }
  }
}

/**
 * The colour of the set rises over that of the rest in the last seconds before a set, and sinks
 * again after it.
 */
@Composable
private fun Modifier.risingSet(session: Session, time: () -> Duration): Modifier {
  val rest by animatedBackground(Phase.REST, session.isPaused)
  val work by animatedBackground(Phase.WORK, session.isPaused)
  val isWork by
    remember(session) { derivedStateOf { session.momentAt(time()).phase == Phase.WORK } }
  val sinking by
    animateFloatAsState(if (isWork) 1f else 0f, MaterialTheme.motionScheme.slowSpatialSpec())
  return drawBehind {
    val moment = session.momentAt(time())
    val level = if (moment.phase == Phase.WORK) 1f else maxOf(sinking, moment.runUp)
    drawRect(rest)
    drawRect(work, topLeft = Offset(0f, size.height * (1 - level)))
  }
}

@Composable
private fun animatedBackground(phase: Phase, isPaused: Boolean): State<Color> =
  animateColorAsState(
    phase.colors.screen(isPaused).background,
    MaterialTheme.motionScheme.slowEffectsSpec(),
  )

/** The clock, updated every frame while the session runs. */
@Composable
private fun rememberTime(session: Session, now: () -> Duration): State<Duration> {
  // Starting over with each session keeps its first frame from showing the time before it.
  val time = remember(session) { mutableStateOf(now()) }
  LaunchedEffect(session, now) {
    while (!session.isPaused) withInfiniteAnimationFrameMillis { time.value = now() }
  }
  return time
}

/** A wavy ring for the set and a calm one for the rest, emptying as the time runs out. */
@Composable
private fun TimerRing(session: Session, time: () -> Duration, modifier: Modifier = Modifier) {
  val stroke = with(LocalDensity.current) { Stroke(RING_WIDTH.toPx(), cap = StrokeCap.Round) }
  val color = LocalContentColor.current
  BoxWithConstraints(modifier, Alignment.Center) {
    CircularWavyProgressIndicator(
      progress = { session.momentAt(time()).fractionLeft },
      color = color,
      trackColor = color.copy(alpha = 0.25f),
      stroke = stroke,
      trackStroke = stroke,
      amplitude = {
        if (session.momentAt(time()).phase == Phase.WORK && !session.isPaused) 1f else 0f
      },
      wavelength = RING_WAVELENGTH,
      // The countdown says the same once a second, and this would announce every frame.
      modifier = Modifier.fillMaxSize().clearAndSetSemantics {},
    )
    Countdown(session, time, ringSize = maxWidth)
  }
}

@Composable
private fun Countdown(session: Session, time: () -> Duration, ringSize: Dp) {
  val icon by remember(session) { derivedStateOf { session.momentAt(time()).icon } }
  val label by remember(session) { derivedStateOf { session.momentAt(time()).label } }
  val set by remember(session) { derivedStateOf { session.momentAt(time()).shownSet } }
  val text by
    remember(session) {
      derivedStateOf {
        session.momentAt(time()).run {
          if (isRunUp) secondsText(remaining) else clockText(remaining)
        }
      }
    }
  // A lone digit has the width to outgrow the ring.
  val maxTextSize = with(LocalDensity.current) { (ringSize * MAX_TEXT_FRACTION).toSp() }
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Icon(
      painterResource(icon),
      stringResource(label),
      Modifier.size(ringSize * ICON_FRACTION).semantics { liveRegion = LiveRegionMode.Polite },
    )
    BasicText(
      text,
      // The line is taller than its digits. With a fixed height, nothing around them moves either.
      Modifier.width(ringSize * TEXT_FRACTION)
        .height(ringSize * TEXT_HEIGHT_FRACTION)
        .wrapContentHeight(unbounded = true),
      style =
        MaterialTheme.typography.displayLargeEmphasized.copy(
          color = LocalContentColor.current,
          fontFeatureSettings = "tnum",
          textAlign = TextAlign.Center,
          lineHeight = 1.em,
        ),
      maxLines = 1,
      autoSize = TextAutoSize.StepBased(MIN_TEXT_SIZE, maxTextSize),
    )
    val setLabel = stringResource(R.string.set_number, set)
    Text(
      "#$set",
      Modifier.semantics { contentDescription = setLabel },
      style =
        MaterialTheme.typography.displaySmallEmphasized.copy(
          fontSize = with(LocalDensity.current) { (ringSize * SET_FRACTION).toSp() },
          lineHeight = 1.em,
        ),
    )
  }
}

/**
 * Pause and skip, or resume and stop. Only a paused workout can be stopped, so a stray tap never
 * loses the set count.
 */
@Composable
private fun Controls(
  isPaused: Boolean,
  colors: ScreenColors,
  actions: SofabellActions,
  modifier: Modifier = Modifier,
) {
  val pause = stringResource(if (isPaused) R.string.resume else R.string.pause)
  val stop = stringResource(R.string.stop)
  val skip = stringResource(R.string.skip)
  val side = ScreenColors(colors.content.copy(alpha = 0.2f), colors.content)
  val main = ScreenColors(colors.content, colors.background)
  ButtonGroup(
    overflowIndicator = {},
    modifier = modifier.widthIn(max = MAX_CONTROLS_WIDTH),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (isPaused) {
      control(R.drawable.ic_play_arrow, pause, main, MAIN_WEIGHT, actions.onTogglePause)
      control(R.drawable.ic_stop, stop, side, SIDE_WEIGHT, actions.onStop)
    } else {
      control(R.drawable.ic_pause, pause, main, MAIN_WEIGHT, actions.onTogglePause)
      control(R.drawable.ic_skip_next, skip, side, SIDE_WEIGHT, actions.onSkip)
    }
  }
}

/** A button that grows while pressed and squeezes its neighbours. */
private fun ButtonGroupScope.control(
  @DrawableRes icon: Int,
  label: String,
  colors: ScreenColors,
  weight: Float,
  onClick: () -> Unit,
) {
  customItem(
    buttonGroupContent = {
      val interactions = remember { MutableInteractionSource() }
      FilledIconButton(
        onClick = onClick,
        shapes =
          IconButtonDefaults.shapes(
            shape = MaterialTheme.shapes.extraLargeIncreased,
            pressedShape = MaterialTheme.shapes.large,
          ),
        colors =
          IconButtonDefaults.filledIconButtonColors(
            containerColor = colors.background,
            contentColor = colors.content,
          ),
        interactionSource = interactions,
        modifier = Modifier.weight(weight).height(CONTROL_HEIGHT).animateWidth(interactions),
      ) {
        Icon(painterResource(icon), label, Modifier.size(CONTROL_ICON_SIZE))
      }
    },
    menuContent = {},
  )
}
