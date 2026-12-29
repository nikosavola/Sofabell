package fi.nikosavola.sofabell.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import fi.nikosavola.sofabell.timer.Phase

/**
 * Orange for the set and blue for the rest, wherever they appear. The colours are fixed, not taken
 * from the wallpaper, because the phase has to be readable from across the gym.
 */
@Composable
fun SofabellTheme(isDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
  MaterialExpressiveTheme(
    colorScheme = if (isDark) darkScheme else lightScheme,
    motionScheme = MotionScheme.expressive(),
    typography = typography,
    content = content,
  )
}

@Immutable
data class PhaseColors(
  val strong: Color,
  val onStrong: Color,
  val container: Color,
  val onContainer: Color,
  val running: ScreenColors,
  val paused: ScreenColors,
) {
  fun screen(isPaused: Boolean): ScreenColors = if (isPaused) paused else running
}

/** For a whole screen in the colour of its phase. */
@Immutable data class ScreenColors(val background: Color, val content: Color)

/** The colours of the light theme, for the notification. */
fun Phase.screenColors(isPaused: Boolean): ScreenColors =
  with(lightScheme) {
    when (this@screenColors) {
      Phase.WORK if isPaused -> ScreenColors(primaryContainer, onPrimaryContainer)
      Phase.WORK -> ScreenColors(primary, onPrimary)
      Phase.REST if isPaused -> ScreenColors(tertiaryContainer, onTertiaryContainer)
      Phase.REST -> ScreenColors(tertiary, onTertiary)
    }
  }

/** Vivid by day and deep in the dark while running, and faded in both while paused. */
@Composable
@ReadOnlyComposable
private fun phaseColors(strong: Color, onStrong: Color, container: Color, onContainer: Color) =
  if (MaterialTheme.colorScheme === darkScheme) {
    PhaseColors(
      strong,
      onStrong,
      container,
      onContainer,
      running = ScreenColors(container, onContainer),
      paused = ScreenColors(MaterialTheme.colorScheme.surface, strong),
    )
  } else {
    PhaseColors(
      strong,
      onStrong,
      container,
      onContainer,
      running = ScreenColors(strong, onStrong),
      paused = ScreenColors(container, onContainer),
    )
  }

val Phase.colors: PhaseColors
  @Composable
  @ReadOnlyComposable
  get() =
    with(MaterialTheme.colorScheme) {
      when (this@colors) {
        Phase.WORK -> phaseColors(primary, onPrimary, primaryContainer, onPrimaryContainer)
        Phase.REST -> phaseColors(tertiary, onTertiary, tertiaryContainer, onTertiaryContainer)
      }
    }

// Heavy digits, for the wheels, the countdown and the set number.
private val typography =
  with(Typography()) {
    copy(
      displayMedium = displayMedium.copy(fontWeight = FontWeight.Black),
      displayLargeEmphasized = displayLargeEmphasized.copy(fontWeight = FontWeight.Black),
      displaySmallEmphasized = displaySmallEmphasized.copy(fontWeight = FontWeight.Black),
    )
  }

// Tonal palettes of #FF4D00 for primary and #0077FF for tertiary, with neutrals tinted by the
// primary. White on the two strong colours has a contrast of just over 4.5, so don't lighten them.
private val lightScheme =
  lightColorScheme(
    primary = Color(0xFFD53E00),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFB59E),
    onPrimaryContainer = Color(0xFF3A0B00),
    inversePrimary = Color(0xFFFFB59E),
    secondary = Color(0xFF6E5A54),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF9DCD5),
    onSecondaryContainer = Color(0xFF271813),
    tertiary = Color(0xFF0070F0),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFAEC6FF),
    onTertiaryContainer = Color(0xFF001A42),
    background = Color(0xFFFFF8F6),
    onBackground = Color(0xFF231917),
    surface = Color(0xFFFFF8F6),
    onSurface = Color(0xFF231917),
    surfaceVariant = Color(0xFFF9DCD5),
    onSurfaceVariant = Color(0xFF55423D),
  )

private val darkScheme =
  darkColorScheme(
    primary = Color(0xFFFF8B67),
    onPrimary = Color(0xFF3A0B00),
    primaryContainer = Color(0xFF852400),
    onPrimaryContainer = Color(0xFFFFDBD0),
    inversePrimary = Color(0xFFAE3200),
    secondary = Color(0xFFDCC1B9),
    onSecondary = Color(0xFF3D2C27),
    secondaryContainer = Color(0xFF55423D),
    onSecondaryContainer = Color(0xFFF9DCD5),
    tertiary = Color(0xFF82AAFF),
    onTertiary = Color(0xFF001A42),
    tertiaryContainer = Color(0xFF004396),
    onTertiaryContainer = Color(0xFFD8E2FF),
    background = Color(0xFF1A110F),
    onBackground = Color(0xFFF1DFDA),
    surface = Color(0xFF1A110F),
    onSurface = Color(0xFFF1DFDA),
    surfaceVariant = Color(0xFF55423D),
    onSurfaceVariant = Color(0xFFDCC1B9),
  )
