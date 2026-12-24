package fi.nikosavola.kellotus.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.background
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
import fi.nikosavola.kellotus.R
import fi.nikosavola.kellotus.timer.Phase
import fi.nikosavola.kellotus.timer.Session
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
private const val SET_FRACTION = 0.15f

/** The current timer in its own colour, big enough to read from the bench. */
@Composable
fun RunScreen(
  session: Session,
  now: () -> Duration,
  actions: KellotusActions,
  modifier: Modifier = Modifier,
) {
  val time by rememberTime(session, now)
  val phase by remember(session) { derivedStateOf { session.momentAt(time).phase } }
  val colors = phase.colors.run { if (session.isPaused) paused else running }
  val background by
    animateColorAsState(colors.background, MaterialTheme.motionScheme.slowEffectsSpec())
  CompositionLocalProvider(LocalContentColor provides colors.content) {
    BoxWithConstraints(
      modifier
        .fillMaxSize()
        .background(background)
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
  val phase by remember(session) { derivedStateOf { session.momentAt(time()).phase } }
  val set by remember(session) { derivedStateOf { session.momentAt(time()).set } }
  val text by remember(session) { derivedStateOf { clockText(session.momentAt(time()).remaining) } }
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Icon(
      painterResource(phase.icon),
      stringResource(phase.label),
      Modifier.size(ringSize * ICON_FRACTION).semantics { liveRegion = LiveRegionMode.Polite },
    )
    BasicText(
      text,
      Modifier.width(ringSize * TEXT_FRACTION),
      style =
        MaterialTheme.typography.displayLargeEmphasized.copy(
          color = LocalContentColor.current,
          fontFeatureSettings = "tnum",
          textAlign = TextAlign.Center,
          lineHeight = 1.em,
        ),
      maxLines = 1,
      autoSize = TextAutoSize.StepBased(minFontSize = 24.sp, maxFontSize = 200.sp),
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
  actions: KellotusActions,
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
