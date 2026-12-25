package fi.nikosavola.sofabell.wear.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.semantics.clearAndSetSemantics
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
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.ui.icon
import java.util.Locale
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

private const val MINUTES = 0
private const val SECONDS = 1

/** As on the phone. */
private const val SECONDS_STEP = 5
private val SHORTEST = 5.seconds

/** Minutes and seconds, turned by finger or with the crown. */
@Composable
fun LengthScreen(
  phase: Phase,
  length: Duration,
  onDone: (Duration) -> Unit,
  modifier: Modifier = Modifier,
) {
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
      Icon(
        painterResource(phase.icon),
        contentDescription = null,
        Modifier.padding(top = 10.dp).size(24.dp),
        tint = colors.onBlack,
      )
      Box(Modifier.weight(1f), Alignment.Center) {
        LengthPickers(phase, minutes, seconds, colors.onBlack)
      }
      EdgeButton(
        onClick = {
          val picked =
            minutes.selectedOptionIndex.minutes +
              (seconds.selectedOptionIndex * SECONDS_STEP).seconds
          onDone(picked.coerceAtLeast(SHORTEST))
        },
        buttonSize = EdgeButtonSize.Small,
        colors = ButtonDefaults.buttonColors(colors.fill, colors.onFill),
      ) {
        Icon(painterResource(R.drawable.ic_check), stringResource(R.string.done))
      }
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
      modifier = Modifier.size(PICKER_WIDTH, PICKER_HEIGHT),
      contentDescription = { "$minutesLabel, ${minutes.selectedOptionIndex}" },
    ) { option, isSelected ->
      Digits("$option", style, if (isSelected) selectedColor else Color.White)
    }
    Text(":", Modifier.clearAndSetSemantics {}, style = style)
    PickerGroupItem(
      pickerState = seconds,
      selected = selected == SECONDS,
      onSelected = { selected = SECONDS },
      modifier = Modifier.size(PICKER_WIDTH, PICKER_HEIGHT),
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
