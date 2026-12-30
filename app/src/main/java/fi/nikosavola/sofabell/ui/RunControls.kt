package fi.nikosavola.sofabell.ui

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupScope
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fi.nikosavola.sofabell.timer.TimerButton
import fi.nikosavola.sofabell.timer.buttons

private val CONTROL_HEIGHT = 104.dp
private val CONTROL_ICON_SIZE = 48.dp
private val MAX_CONTROLS_WIDTH = 480.dp
private const val SIDE_WEIGHT = 1f
private const val MAIN_WEIGHT = 2f

/** Pause and skip, or resume and stop. */
@Composable
fun RunControls(
  buttons: Pair<TimerButton, TimerButton>,
  colors: ScreenColors,
  onPress: (TimerButton) -> Unit,
  modifier: Modifier = Modifier,
) {
  val side = ScreenColors(colors.content.copy(alpha = 0.2f), colors.content)
  val main = ScreenColors(colors.content, colors.background)
  ButtonGroup(
    overflowIndicator = {},
    modifier = modifier.widthIn(max = MAX_CONTROLS_WIDTH),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    control(buttons.first, main, MAIN_WEIGHT, onPress)
    control(buttons.second, side, SIDE_WEIGHT, onPress)
  }
}

/** A button that grows while pressed and squeezes its neighbours. */
private fun ButtonGroupScope.control(
  button: TimerButton,
  colors: ScreenColors,
  weight: Float,
  onPress: (TimerButton) -> Unit,
) {
  customItem(
    buttonGroupContent = {
      val interactions = remember { MutableInteractionSource() }
      FilledIconButton(
        onClick = { onPress(button) },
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
        Icon(
          painterResource(button.icon),
          stringResource(button.label),
          Modifier.size(CONTROL_ICON_SIZE),
        )
      }
    },
    menuContent = {},
  )
}
