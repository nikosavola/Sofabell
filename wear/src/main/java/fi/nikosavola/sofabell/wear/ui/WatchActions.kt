package fi.nikosavola.sofabell.wear.ui

import androidx.compose.runtime.Immutable
import fi.nikosavola.sofabell.timer.Phase
import kotlin.time.Duration

@Immutable
data class WatchActions(
  val onLengthChange: (Phase, Duration) -> Unit = { _, _ -> },
  val onStart: () -> Unit = {},
  val onTogglePause: () -> Unit = {},
  val onSkip: () -> Unit = {},
  val onStop: () -> Unit = {},
)
