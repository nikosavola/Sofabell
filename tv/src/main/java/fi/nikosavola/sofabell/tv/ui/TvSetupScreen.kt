package fi.nikosavola.sofabell.tv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fi.nikosavola.sofabell.core.R as CoreR
import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.timer.Interval
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.SECONDS_STEP
import fi.nikosavola.sofabell.tv.R
import fi.nikosavola.sofabell.ui.ScreenColors
import fi.nikosavola.sofabell.ui.clockText
import fi.nikosavola.sofabell.ui.colors
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.label
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.seconds

/** A held button repeats about 20 times a second, which would race past the wanted time. */
private const val REPEATS_PER_STEP = 3
private val MAX_STEPS = (Interval.MAX_LENGTH.inWholeSeconds / SECONDS_STEP).toInt()

private val Interval.steps: Int
  get() = (length.inWholeSeconds / SECONDS_STEP).toInt()

private fun Interval.withSteps(steps: Int): Interval =
  copy(length = (steps.coerceIn(1, MAX_STEPS) * SECONDS_STEP).seconds)

/**
 * Everything is in one row. So left and right move, and up and down are free to change the times.
 */
@Composable
internal fun TvSetupScreen(plan: Plan, actions: TvActions, modifier: Modifier = Modifier) {
  var showsPrivacy by rememberSaveable { mutableStateOf(false) }
  if (showsPrivacy) {
    BackHandler { showsPrivacy = false }
    PrivacyText(modifier)
    return
  }
  val start = remember { FocusRequester() }
  LaunchedEffect(Unit) { start.requestFocus() }
  val scheme = MaterialTheme.colorScheme
  val quiet = ScreenColors(Color.Transparent, scheme.onSurfaceVariant)
  val focused = ScreenColors(scheme.onSurface, scheme.surface)
  Row(
    modifier.fillMaxSize().padding(OVERSCAN),
    horizontalArrangement = Arrangement.spacedBy(20.dp),
  ) {
    for (phase in Phase.entries) {
      LengthCard(
        phase = phase,
        interval = plan[phase],
        onChange = { actions.onIntervalChange(phase, it) },
        onPreview = actions.onPreview,
        modifier = Modifier.weight(1f),
      )
    }
    TvIconButton(
      icon = if (plan.getReady) CoreR.drawable.ic_timer_5 else CoreR.drawable.ic_timer_5_off,
      label = CoreR.string.get_ready_first,
      resting = quiet,
      focused = focused,
      onClick = { actions.onGetReadyChange(!plan.getReady) },
      modifier = Modifier.width(80.dp),
      iconSize = 48.dp,
    )
    TvIconButton(
      icon = CoreR.drawable.ic_play_arrow,
      label = CoreR.string.start,
      resting = ScreenColors(scheme.primaryContainer, scheme.onPrimaryContainer),
      focused = focused,
      onClick = actions.onStart,
      modifier = Modifier.width(144.dp).focusRequester(start),
      iconSize = 96.dp,
    )
    TvIconButton(
      icon = CoreR.drawable.ic_privacy_tip,
      label = CoreR.string.privacy,
      resting = quiet,
      focused = focused,
      onClick = { showsPrivacy = true },
      modifier = Modifier.width(56.dp),
      iconSize = 24.dp,
    )
  }
}

/** Up and down change the length, and a press goes to the next sound and plays it. */
@Composable
private fun LengthCard(
  phase: Phase,
  interval: Interval,
  onChange: ((Interval) -> Interval) -> Unit,
  onPreview: (Cue) -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = phase.colors
  val name = stringResource(phase.label)
  val sound =
    stringResource(
      when (phase) {
        Phase.WORK -> CoreR.string.work_sound
        Phase.REST -> CoreR.string.rest_sound
      },
      stringResource(interval.cue.label),
    )
  val time = clockText(interval.length)
  TvButton(
    resting = ScreenColors(colors.container, colors.onContainer),
    focused = ScreenColors(colors.strong, colors.onStrong),
    onClick = {
      val next = Cue.entries[(interval.cue.ordinal + 1) % Cue.entries.size]
      onPreview(next)
      onChange { it.copy(cue = next) }
    },
    onClickLabel = sound,
    modifier =
      modifier
        .onKeyEvent {
          val change =
            when (it.key) {
              Key.DirectionUp -> 1
              Key.DirectionDown -> -1
              else -> return@onKeyEvent false
            }
          if (
            it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount % REPEATS_PER_STEP == 0
          ) {
            onChange { old -> old.withSteps(old.steps + change) }
          }
          true
        }
        .semantics {
          contentDescription = name
          stateDescription = time
          progressBarRangeInfo =
            ProgressBarRangeInfo(interval.steps.toFloat(), 1f..MAX_STEPS.toFloat(), MAX_STEPS - 2)
          setProgress {
            onChange { old -> old.withSteps(it.roundToInt()) }
            true
          }
        },
  ) { isFocused ->
    Column(
      Modifier.fillMaxSize().padding(24.dp).clearAndSetSemantics {},
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(painterResource(phase.icon), null, Modifier.size(72.dp))
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        val arrow = Modifier.size(40.dp).alpha(if (isFocused) 1f else 0f)
        Icon(painterResource(R.drawable.ic_expand_less), null, arrow)
        BasicText(
          time,
          style =
            MaterialTheme.typography.displayLargeEmphasized.copy(
              color = LocalContentColor.current,
              fontFeatureSettings = "tnum",
              textAlign = TextAlign.Center,
            ),
          maxLines = 1,
          autoSize = TextAutoSize.StepBased(24.sp, 80.sp),
        )
        Icon(painterResource(R.drawable.ic_expand_less), null, arrow.rotate(180f))
      }
      Icon(painterResource(interval.cue.icon), null, Modifier.size(48.dp))
    }
  }
}

@Composable
private fun PrivacyText(modifier: Modifier = Modifier) {
  Box(modifier.fillMaxSize().padding(OVERSCAN), Alignment.Center) {
    Text(
      stringResource(R.string.privacy_text),
      Modifier.widthIn(max = 640.dp),
      style = MaterialTheme.typography.headlineSmall,
    )
  }
}
