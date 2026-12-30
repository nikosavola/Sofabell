package fi.nikosavola.sofabell.tv.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.timer.Interval
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.TimerButton
import fi.nikosavola.sofabell.timer.buttons
import fi.nikosavola.sofabell.ui.RunScreen
import fi.nikosavola.sofabell.ui.ScreenColors
import fi.nikosavola.sofabell.ui.SofabellTheme
import kotlin.time.Duration

/** Some TVs cut off the edges of the picture. */
internal val OVERSCAN = PaddingValues(horizontal = 48.dp, vertical = 28.dp)

@Immutable
data class TvActions(
  val onIntervalChange: (Phase, (Interval) -> Interval) -> Unit = { _, _ -> },
  val onGetReadyChange: (Boolean) -> Unit = {},
  val onPreview: (Cue) -> Unit = {},
  val onStart: () -> Unit = {},
  val onPress: (TimerButton) -> Unit = {},
)

/** The timers to set up, or the running [session]. A null [plan] has not been loaded yet. */
@Composable
fun TvScreen(
  plan: Plan?,
  session: Session?,
  now: () -> Duration,
  actions: TvActions,
  modifier: Modifier = Modifier,
) {
  // A white screen is too much in a dark living room. The strong colours of the running timer have
  // to be told apart from across the room.
  SofabellTheme(isDark = session == null) {
    Surface(modifier) {
      if (session != null) {
        RunScreen(session, now, contentPadding = OVERSCAN) {
          TvControls(session.buttons, it, actions.onPress)
        }
      } else if (plan != null) {
        TvSetupScreen(plan, actions)
      }
    }
  }
}

/** Pause and skip, or resume and stop. */
@Composable
private fun TvControls(
  buttons: Pair<TimerButton, TimerButton>,
  colors: ScreenColors,
  onPress: (TimerButton) -> Unit,
  modifier: Modifier = Modifier,
) {
  val main = remember { FocusRequester() }
  // A pause turns skip into stop, which must not have the focus when the user comes back.
  LaunchedEffect(buttons.first) { main.requestFocus() }
  val resting = ScreenColors(colors.content.copy(alpha = 0.2f), colors.content)
  val focused = ScreenColors(colors.content, colors.background)
  Row(modifier.height(120.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
    TvIconButton(
      icon = buttons.first.icon,
      label = buttons.first.label,
      resting = resting,
      focused = focused,
      onClick = { onPress(buttons.first) },
      modifier = Modifier.weight(2f).focusRequester(main),
      iconSize = 72.dp,
    )
    TvIconButton(
      icon = buttons.second.icon,
      label = buttons.second.label,
      resting = resting,
      focused = focused,
      onClick = { onPress(buttons.second) },
      modifier = Modifier.weight(1f),
      iconSize = 72.dp,
    )
  }
}
