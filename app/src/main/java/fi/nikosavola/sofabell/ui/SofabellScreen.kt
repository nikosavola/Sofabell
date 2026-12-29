package fi.nikosavola.sofabell.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.timer.Interval
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.TimerButton
import fi.nikosavola.sofabell.timer.buttons
import kotlin.math.min
import kotlin.time.Duration

private const val INITIAL_SCALE = 0.9f

/** The window of a large tablet. Everything grows with a window that is larger. */
private val LARGE_WINDOW = DpSize(1280.dp, 800.dp)

@Immutable
data class SofabellActions(
  val onIntervalChange: (Phase, (Interval) -> Interval) -> Unit = { _, _ -> },
  val onGetReadyChange: (Boolean) -> Unit = {},
  val onPreview: (Cue) -> Unit = {},
  val onOpenPrivacy: () -> Unit = {},
  val onStart: () -> Unit = {},
  val onPress: (TimerButton) -> Unit = {},
)

/** The timers to set up, or the running [session]. A null [plan] has not been loaded yet. */
@Composable
fun SofabellScreen(
  plan: Plan?,
  session: Session?,
  now: () -> Duration,
  actions: SofabellActions,
  modifier: Modifier = Modifier,
) {
  val enter =
    fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
      scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), INITIAL_SCALE)
  val exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
  CompositionLocalProvider(LocalDensity provides densityForWindow()) {
    Surface(modifier.fillMaxSize()) {
      AnimatedContent(
        targetState = session,
        transitionSpec = { enter togetherWith exit },
        contentKey = { it != null },
      ) { shown ->
        if (shown != null) {
          RunScreen(shown, now) { RunControls(shown.buttons, it, actions.onPress) }
        } else if (plan != null) {
          SetupScreen(plan, actions)
        }
      }
    }
  }
}

@Composable
private fun densityForWindow(): Density {
  val density = LocalDensity.current
  val window = LocalWindowInfo.current.containerDpSize
  val scale = min(window.width / LARGE_WINDOW.width, window.height / LARGE_WINDOW.height)
  return Density(density.density * scale.coerceAtLeast(1f), density.fontScale)
}
