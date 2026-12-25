package fi.nikosavola.sofabell.wear.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import fi.nikosavola.sofabell.timer.Phase

/** The buttons have the colours of the phone app. [onBlack] is lighter, for the ring and icons. */
@Immutable data class WatchColors(val fill: Color, val onFill: Color, val onBlack: Color)

internal val workColors = WatchColors(Color(0xFFD53E00), Color.White, Color(0xFFFF6B35))
internal val restColors = WatchColors(Color(0xFF0070F0), Color.White, Color(0xFF5C9DFF))

val Phase.watchColors: WatchColors
  get() =
    when (this) {
      Phase.WORK -> workColors
      Phase.REST -> restColors
    }

/** For what matters less, and for a dimmed screen. */
internal val quietColor = Color(0xFFC4C7C5)
