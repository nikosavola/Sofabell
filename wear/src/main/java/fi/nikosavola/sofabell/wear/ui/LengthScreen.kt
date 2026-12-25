package fi.nikosavola.sofabell.wear.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.PickerGroup
import androidx.wear.compose.material3.PickerState
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.rememberPickerState
import fi.nikosavola.sofabell.core.R
import fi.nikosavola.sofabell.cue.Rumble
import fi.nikosavola.sofabell.timer.Interval
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.SECONDS_STEP
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.wear.R as WearR
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val MINUTES = 0
private const val SECONDS = 1

/** Minutes and seconds, turned by finger or with the crown, and a way to the vibration. */
@Composable
fun LengthScreen(
  phase: Phase,
  interval: Interval,
  onRumble: () -> Unit,
  onDone: (Duration) -> Unit,
  modifier: Modifier = Modifier,
) {
  val length = interval.length
  val minutes =
    rememberPickerState(
      initialNumberOfOptions = 60,
      initiallySelectedIndex = length.inWholeMinutes.toInt(),
    )
  val seconds =
    rememberPickerState(
      initialNumberOfOptions = 60 / SECONDS_STEP,
      initiallySelectedIndex = (length.inWholeSeconds % 60).toInt() / SECONDS_STEP,
    )
  val colors = phase.watchColors
  // No time of day, to leave the room to the digits.
  ScreenScaffold(modifier, timeText = {}) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
      RumbleButton(phase, interval.rumble, onRumble)
      Box(Modifier.weight(1f), Alignment.Center) {
        LengthPickers(phase, minutes, seconds, colors.onBlack)
      }
      EdgeButton(
        onClick = {
          val picked =
            minutes.selectedOptionIndex.minutes +
              (seconds.selectedOptionIndex * SECONDS_STEP).seconds
          onDone(picked.coerceAtLeast(SECONDS_STEP.seconds))
        },
        buttonSize = EdgeButtonSize.Small,
        colors = ButtonDefaults.buttonColors(colors.fill, colors.onFill),
      ) {
        Icon(painterResource(R.drawable.ic_check), stringResource(R.string.done))
      }
    }
  }
}

/** Shows which timer this is and how it vibrates at its end. */
@Composable
private fun RumbleButton(phase: Phase, rumble: Rumble, onClick: () -> Unit) {
  val colors = phase.watchColors
  val label = stringResource(WearR.string.change_vibration, stringResource(rumble.label))
  Box(
    Modifier.size(RUMBLE_WIDTH, 48.dp)
      .clickable(
        interactionSource = null,
        indication = null,
        role = Role.Button,
        onClick = onClick,
      )
      .semantics { contentDescription = label },
    Alignment.BottomCenter,
  ) {
    Row(
      Modifier.fillMaxWidth()
        .height(36.dp)
        .background(colors.onBlack.copy(alpha = 0.22f), CircleShape)
        .padding(horizontal = 12.dp),
      Arrangement.spacedBy(8.dp),
      Alignment.CenterVertically,
    ) {
      Icon(painterResource(phase.icon), null, Modifier.size(22.dp), tint = colors.onBlack)
      RumbleWave(rumble, colors.onBlack, Modifier.weight(1f).height(16.dp))
    }
  }
}

@Composable
private fun LengthPickers(
  phase: Phase,
  minutes: PickerState,
  seconds: PickerState,
  selectedColor: Color,
) {
  // The one that the crown turns. A length is more often changed by seconds than by minutes.
  var selected by rememberSaveable { mutableIntStateOf(SECONDS) }
  val style = MaterialTheme.typography.numeralMedium.copy(fontWeight = FontWeight.Black)
  val isWork = phase == Phase.WORK
  val minutesLabel = stringResource(if (isWork) R.string.work_minutes else R.string.rest_minutes)
  val secondsLabel = stringResource(if (isWork) R.string.work_seconds else R.string.rest_seconds)
  PickerGroup(
    selectedPickerState = if (selected == MINUTES) minutes else seconds,
    autoCenter = false,
  ) {
    PickerGroupItem(
      pickerState = minutes,
      selected = selected == MINUTES,
      onSelected = { selected = MINUTES },
      modifier = Modifier.width(PICKER_WIDTH).heightIn(max = PICKER_HEIGHT).fillMaxHeight(),
      contentDescription = { "$minutesLabel, ${minutes.selectedOptionIndex}" },
    ) { option, isSelected ->
      Digits("$option", style, if (isSelected) selectedColor else Color.White)
    }
    Text(":", Modifier.clearAndSetSemantics {}, style = style)
    PickerGroupItem(
      pickerState = seconds,
      selected = selected == SECONDS,
      onSelected = { selected = SECONDS },
      modifier = Modifier.width(PICKER_WIDTH).heightIn(max = PICKER_HEIGHT).fillMaxHeight(),
      contentDescription = { "$secondsLabel, ${seconds.selectedOptionIndex * SECONDS_STEP}" },
    ) { option, isSelected ->
      Digits(
        twoDigits(option * SECONDS_STEP),
        style,
        if (isSelected) selectedColor else Color.White,
      )
    }
  }
}

private val PICKER_WIDTH = 64.dp
private val PICKER_HEIGHT = 92.dp
private val RUMBLE_WIDTH = 92.dp

@Composable
private fun Digits(text: String, style: TextStyle, color: Color) {
  Text(
    text,
    color = color,
    maxLines = 1,
    style = style,
  )
}

private fun twoDigits(number: Int) = String.format(Locale.getDefault(), "%02d", number)
