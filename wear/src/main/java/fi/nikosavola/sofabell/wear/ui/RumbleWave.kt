package fi.nikosavola.sofabell.wear.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fi.nikosavola.sofabell.cue.Rumble

/** As long as the longest of them, so that they can be compared. */
private val SHOWN_MILLIS =
  Rumble.entries.flatMap { it.pulses }.maxOf { it.startMillis + it.millis }.toFloat()
private val REST_HEIGHT = 3.dp

/** The rhythm of a vibration, drawn as one bar for each buzz, as high as it is strong. */
@Composable
fun RumbleWave(rumble: Rumble, color: Color, modifier: Modifier = Modifier) {
  Canvas(modifier) {
    val line = REST_HEIGHT.toPx()
    if (rumble.pulses.isEmpty()) {
      drawLine(color, Offset(0f, center.y), Offset(size.width, center.y), line)
      return@Canvas
    }
    val length = rumble.pulses.last().run { startMillis + millis } / SHOWN_MILLIS * size.width
    val start = (size.width - length) / 2
    for (pulse in rumble.pulses) {
      val bar =
        Size(pulse.millis / SHOWN_MILLIS * size.width, maxOf(pulse.strength * size.height, line))
      drawRoundRect(
        color,
        topLeft =
          Offset(
            start + pulse.startMillis / SHOWN_MILLIS * size.width,
            center.y - bar.height / 2,
          ),
        size = bar,
        cornerRadius = CornerRadius(bar.minDimension / 2),
      )
    }
  }
}
