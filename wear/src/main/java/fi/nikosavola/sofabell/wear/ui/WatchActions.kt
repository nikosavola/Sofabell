package fi.nikosavola.sofabell.wear.ui

import androidx.compose.runtime.Immutable
import fi.nikosavola.sofabell.cue.Rumble
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.TimerButton
import kotlin.time.Duration

@Immutable
data class WatchActions(
  val onLengthChange: (Phase, Duration) -> Unit = { _, _ -> },
  val onRumbleChange: (Phase, Rumble) -> Unit = { _, _ -> },
  val onSoundChange: (Boolean) -> Unit = {},
  val onDimmedTimeChange: (Boolean) -> Unit = {},
  val onStart: () -> Unit = {},
  val onPress: (TimerButton) -> Unit = {},
)
