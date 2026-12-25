package fi.nikosavola.kellotus.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledIconToggleButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.focused
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.requestFocus
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fi.nikosavola.kellotus.R
import fi.nikosavola.kellotus.cue.Cue
import fi.nikosavola.kellotus.timer.Interval
import fi.nikosavola.kellotus.timer.Phase
import fi.nikosavola.kellotus.timer.Plan
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.drop

private const val SECONDS_PER_MINUTE = 60
private const val SECONDS_STEP = 5
private const val CUE_COLUMNS = 3
private val GAP = 12.dp
private val CARD_PADDING = 16.dp
private val MIN_TARGET = 48.dp
private val MAX_BADGE = 72.dp
private val CUE_GAP = 8.dp
private val MAX_CUE_SIZE = 96.dp

// What the minutes and seconds need next to each other.
private val WHEELS_WIDTH = 184.dp
private val WHEEL_WIDTH = 80.dp
private const val MAX_WHEEL_SCALE = 2f

@get:DrawableRes
val Phase.icon: Int
  get() =
    when (this) {
      Phase.WORK -> R.drawable.ic_exercise
      Phase.REST -> R.drawable.ic_chair
    }

@get:StringRes
val Phase.label: Int
  get() =
    when (this) {
      Phase.WORK -> R.string.work
      Phase.REST -> R.string.rest
    }

/** Both cards have the same controls, so a screen reader has to say which timer one is for. */
private class SetupLabels(
  @param:StringRes val minutes: Int,
  @param:StringRes val seconds: Int,
  @param:StringRes val sound: Int,
)

private val Phase.setupLabels: SetupLabels
  get() =
    when (this) {
      Phase.WORK -> SetupLabels(R.string.work_minutes, R.string.work_seconds, R.string.work_sound)
      Phase.REST -> SetupLabels(R.string.rest_minutes, R.string.rest_seconds, R.string.rest_sound)
    }

/** One card for each timer, and a start button. */
@Composable
fun SetupScreen(plan: Plan, actions: KellotusActions, modifier: Modifier = Modifier) {
  BoxWithConstraints(
    modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(GAP),
  ) {
    val card: @Composable (Phase, Modifier) -> Unit = { phase, cardModifier ->
      IntervalCard(
        phase = phase,
        interval = plan[phase],
        onChange = { actions.onIntervalChange(phase, it) },
        onPreview = actions.onPreview,
        modifier = cardModifier,
      )
    }
    val getReady: @Composable (Modifier) -> Unit = {
      GetReadyButton(plan.getReady, actions.onGetReadyChange, it)
    }
    if (maxWidth > maxHeight) {
      Row(horizontalArrangement = Arrangement.spacedBy(GAP)) {
        card(Phase.WORK, Modifier.weight(1f).fillMaxHeight())
        card(Phase.REST, Modifier.weight(1f).fillMaxHeight())
        Column(
          Modifier.width(96.dp),
          verticalArrangement = Arrangement.spacedBy(CUE_GAP),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          getReady(Modifier.height(72.dp).fillMaxWidth())
          StartButton(actions.onStart, Modifier.weight(1f).fillMaxWidth())
          PrivacyButton(actions.onOpenPrivacy)
        }
      }
    } else {
      Column(verticalArrangement = Arrangement.spacedBy(GAP)) {
        card(Phase.WORK, Modifier.weight(1f).fillMaxWidth())
        card(Phase.REST, Modifier.weight(1f).fillMaxWidth())
        Row(
          Modifier.height(96.dp),
          horizontalArrangement = Arrangement.spacedBy(CUE_GAP),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          getReady(Modifier.width(72.dp).fillMaxHeight())
          StartButton(actions.onStart, Modifier.weight(1f).fillMaxHeight())
          PrivacyButton(actions.onOpenPrivacy)
        }
      }
    }
  }
}

@Composable
private fun StartButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  FilledIconButton(
    onClick = onClick,
    shapes =
      IconButtonDefaults.shapes(
        shape = MaterialTheme.shapes.extraLargeIncreased,
        pressedShape = MaterialTheme.shapes.medium,
      ),
    colors =
      IconButtonDefaults.filledIconButtonColors(
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ),
    modifier = modifier,
  ) {
    Icon(
      painterResource(R.drawable.ic_play_arrow),
      stringResource(R.string.start),
      Modifier.size(56.dp),
    )
  }
}

/** Turns the countdown before the first set on and off. */
@Composable
private fun GetReadyButton(
  isOn: Boolean,
  onChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  FilledTonalIconToggleButton(
    checked = isOn,
    onCheckedChange = onChange,
    shapes =
      IconButtonDefaults.toggleableShapes(
        shape = MaterialTheme.shapes.extraLargeIncreased,
        pressedShape = MaterialTheme.shapes.medium,
        checkedShape = MaterialTheme.shapes.extraLargeIncreased,
      ),
    colors =
      IconButtonDefaults.filledTonalIconToggleButtonColors(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        checkedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        checkedContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
      ),
    modifier = modifier,
  ) {
    Icon(
      painterResource(if (isOn) R.drawable.ic_timer_5 else R.drawable.ic_timer_5_off),
      stringResource(R.string.get_ready_first),
      Modifier.size(40.dp),
    )
  }
}

/** Google Play wants the policy to be within reach in the app too. */
@Composable
private fun PrivacyButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
  IconButton(onClick, modifier.size(MIN_TARGET)) {
    Icon(
      painterResource(R.drawable.ic_privacy_tip),
      stringResource(R.string.privacy),
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

/** The length of one timer, which swaps places with the sounds while one is being chosen. */
@Composable
private fun IntervalCard(
  phase: Phase,
  interval: Interval,
  onChange: ((Interval) -> Interval) -> Unit,
  onPreview: (Cue) -> Unit,
  modifier: Modifier = Modifier,
) {
  var choosingCue by rememberSaveable { mutableStateOf(false) }
  BackHandler(choosingCue) { choosingCue = false }
  val colors = phase.colors
  Surface(
    modifier,
    shape = MaterialTheme.shapes.extraLargeIncreased,
    color = colors.container,
    contentColor = colors.onContainer,
  ) {
    Row(
      Modifier.padding(CARD_PADDING),
      horizontalArrangement = Arrangement.spacedBy(CUE_GAP),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      PhaseColumn(phase, interval.cue, choosingCue, onChoosingChange = { choosingCue = it })
      AnimatedContent(choosingCue, Modifier.weight(1f), contentAlignment = Alignment.Center) {
        if (it) {
          CueGrid(interval.cue, colors) { cue ->
            onPreview(cue)
            onChange { old -> old.copy(cue = cue) }
          }
        } else {
          LengthWheels(phase, interval.length) { length ->
            onChange { old -> old.copy(length = length) }
          }
        }
      }
    }
  }
}

/** What the card is for, and the button that opens its sounds. */
@Composable
private fun PhaseColumn(
  phase: Phase,
  cue: Cue,
  choosingCue: Boolean,
  onChoosingChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier.fillMaxHeight()) {
    val size = ((maxHeight - GAP) / 2).coerceIn(MIN_TARGET, MAX_BADGE)
    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
      PhaseBadge(phase, Modifier.size(size))
      CueButton(phase, cue, choosingCue, onChoosingChange, Modifier.size(size))
    }
  }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PhaseBadge(phase: Phase, modifier: Modifier = Modifier) {
  Surface(
    modifier.semantics { heading() },
    shape =
      (if (phase == Phase.WORK) MaterialShapes.Cookie9Sided else MaterialShapes.Circle).toShape(),
    color = phase.colors.strong,
    contentColor = phase.colors.onStrong,
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(painterResource(phase.icon), stringResource(phase.label), Modifier.fillMaxSize(0.56f))
    }
  }
}

@Composable
private fun CueButton(
  phase: Phase,
  cue: Cue,
  choosing: Boolean,
  onChoosingChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val label =
    if (choosing) {
      stringResource(R.string.done)
    } else {
      stringResource(phase.setupLabels.sound, stringResource(cue.label))
    }
  val focusRequester = remember { FocusRequester() }
  var isFocused by remember { mutableStateOf(false) }
  FilledIconToggleButton(
    checked = choosing,
    onCheckedChange = onChoosingChange,
    shapes = IconButtonDefaults.toggleableShapes(),
    colors = toggleColors(phase.colors),
    // It looks like a toggle, but "Done, checked" would make no sense to a screen reader. Clearing
    // that takes the focus with it, so the focus is set here too.
    modifier =
      modifier
        .focusRequester(focusRequester)
        .onFocusChanged { isFocused = it.isFocused }
        .clearAndSetSemantics {
          contentDescription = label
          role = Role.Button
          focused = isFocused
          requestFocus { focusRequester.requestFocus() }
          onClick {
            onChoosingChange(!choosing)
            true
          }
        },
  ) {
    val icon = if (choosing) R.drawable.ic_check else cue.icon
    Icon(painterResource(icon), contentDescription = null, Modifier.size(32.dp))
  }
}

@Composable
private fun toggleColors(colors: PhaseColors) =
  IconButtonDefaults.filledIconToggleButtonColors(
    containerColor = colors.onContainer.copy(alpha = 0.12f),
    contentColor = colors.onContainer,
    checkedContainerColor = colors.strong,
    checkedContentColor = colors.onStrong,
  )

/** Tapping a sound plays it and picks it. */
@Composable
private fun CueGrid(selected: Cue, colors: PhaseColors, onSelect: (Cue) -> Unit) {
  BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) {
    val rows = Cue.entries.chunked(CUE_COLUMNS)
    val size =
      minOf(
          (maxWidth - CUE_GAP * (CUE_COLUMNS - 1)) / CUE_COLUMNS,
          (maxHeight - CUE_GAP * (rows.size - 1)) / rows.size,
        )
        .coerceIn(MIN_TARGET, MAX_CUE_SIZE)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(CUE_GAP)) {
      for (cues in rows) CueRow(cues, selected, colors, size, onSelect)
    }
  }
}

@Composable
private fun CueRow(
  cues: List<Cue>,
  selected: Cue,
  colors: PhaseColors,
  size: Dp,
  onSelect: (Cue) -> Unit,
) {
  Row(horizontalArrangement = Arrangement.spacedBy(CUE_GAP)) {
    for (cue in cues) {
      FilledIconToggleButton(
        checked = cue == selected,
        onCheckedChange = { onSelect(cue) },
        shapes = IconButtonDefaults.toggleableShapes(),
        colors = toggleColors(colors),
        modifier = Modifier.size(size).semantics { role = Role.RadioButton },
      ) {
        Icon(painterResource(cue.icon), stringResource(cue.label), Modifier.size(size / 2))
      }
    }
  }
}

/** Minutes and seconds to spin. They keep their own position and only start from [length]. */
@Composable
private fun LengthWheels(phase: Phase, length: Duration, onChange: (Duration) -> Unit) {
  val initial = rememberSaveable { length.inWholeSeconds.toInt() }
  // From 0 straight to 59 minutes would only ever be a slip.
  val minutes = rememberWheelState(initial / SECONDS_PER_MINUTE, step = 1, loops = false)
  val seconds = rememberWheelState(initial % SECONDS_PER_MINUTE, SECONDS_STEP, loops = true)
  val currentOnChange by rememberUpdatedState(onChange)

  LaunchedEffect(minutes, seconds) {
    snapshotFlow { minutes.value.minutes + seconds.value.seconds }
      .drop(1)
      .collect { if (it >= Interval.MIN_LENGTH) currentOnChange(it) }
  }
  LaunchedEffect(minutes, seconds) {
    snapshotFlow {
      minutes.value + seconds.value == 0 &&
        !minutes.list.isScrollInProgress &&
        !seconds.list.isScrollInProgress
    }
      .collect { stoppedAtZero -> if (stoppedAtZero) seconds.spinTo(SECONDS_STEP) }
  }

  val colors = phase.colors
  val labels = phase.setupLabels
  val wheelSize = Modifier.width(WHEEL_WIDTH).heightIn(max = WHEEL_HEIGHT)
  ScaledToFit {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Wheel(minutes, stringResource(labels.minutes), colors, wheelSize)
      Text(
        ":",
        style = MaterialTheme.typography.displayLargeEmphasized,
        color = colors.onContainer,
      )
      Wheel(seconds, stringResource(labels.seconds), colors, wheelSize)
    }
  }
}

/** Enlarges the wheels to fill the card, since their rows have a fixed height. */
@Composable
private fun ScaledToFit(content: @Composable () -> Unit) {
  BoxWithConstraints(Modifier.fillMaxSize(), Alignment.Center) {
    val scale =
      minOf(maxWidth / WHEELS_WIDTH, maxHeight / WHEEL_HEIGHT).coerceIn(1f, MAX_WHEEL_SCALE)
    val density = LocalDensity.current
    CompositionLocalProvider(
      LocalDensity provides Density(density.density * scale, density.fontScale),
      content = content,
    )
  }
}
