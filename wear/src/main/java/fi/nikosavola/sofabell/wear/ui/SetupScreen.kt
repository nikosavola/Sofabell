package fi.nikosavola.sofabell.wear.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import fi.nikosavola.sofabell.core.R as CoreR
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.ui.clockText
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.wear.R
import kotlin.time.Duration

/** Clear of the time of day at the top. */
private val TOP_SPACE = 26.dp

/** The length of a set and of a rest, each a tap from being changed, and the start button. */
@Composable
fun SetupScreen(
  plan: Plan,
  onPick: (Phase) -> Unit,
  onStart: () -> Unit,
  modifier: Modifier = Modifier,
) {
  ScreenScaffold(modifier) {
    Column(
      Modifier.fillMaxSize().padding(top = TOP_SPACE),
      verticalArrangement = Arrangement.spacedBy(4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      for (phase in Phase.entries) {
        LengthButton(phase, plan[phase].length, { onPick(phase) }, Modifier.weight(1f))
      }
      EdgeButton(onClick = onStart, buttonSize = EdgeButtonSize.Small) {
        Icon(painterResource(CoreR.drawable.ic_play_arrow), stringResource(CoreR.string.start))
      }
    }
  }
}

@Composable
private fun LengthButton(
  phase: Phase,
  length: Duration,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val time = clockText(length)
  val label =
    when (phase) {
      Phase.WORK -> stringResource(R.string.work_length, time)
      Phase.REST -> stringResource(R.string.rest_length, time)
    }
  Button(
    onClick = onClick,
    colors =
      ButtonDefaults.buttonColors(
        containerColor = phase.watchColors.fill,
        contentColor = phase.watchColors.onFill,
      ),
    modifier =
      modifier.fillMaxWidth(BUTTON_WIDTH).clearAndSetSemantics {
        contentDescription = label
        onClick {
          onClick()
          true
        }
      },
  ) {
    Icon(painterResource(phase.icon), contentDescription = null, Modifier.size(28.dp))
    Box(Modifier.weight(1f), Alignment.Center) {
      Text(
        time,
        maxLines = 1,
        style = MaterialTheme.typography.numeralSmall.copy(fontWeight = FontWeight.Black),
      )
    }
  }
}

private const val BUTTON_WIDTH = 0.74f
