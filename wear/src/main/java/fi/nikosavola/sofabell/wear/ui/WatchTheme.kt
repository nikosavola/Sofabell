package fi.nikosavola.sofabell.wear.ui

import androidx.compose.runtime.Composable
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.MotionScheme

private val colorScheme =
  ColorScheme(
    primary = workColors.fill,
    onPrimary = workColors.onFill,
    tertiary = restColors.fill,
    onTertiary = restColors.onFill,
  )

@Composable
fun WatchTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = colorScheme,
    motionScheme = MotionScheme.expressive(),
    content = content,
  )
}
