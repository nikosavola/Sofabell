package fi.nikosavola.kellotus.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import fi.nikosavola.kellotus.cue.Cue
import fi.nikosavola.kellotus.timer.Interval
import fi.nikosavola.kellotus.timer.Phase
import fi.nikosavola.kellotus.timer.Plan
import fi.nikosavola.kellotus.timer.Session
import kotlin.time.Duration

private const val INITIAL_SCALE = 0.9f

@Immutable
data class KellotusActions(
  val onIntervalChange: (Phase, (Interval) -> Interval) -> Unit = { _, _ -> },
  val onGetReadyChange: (Boolean) -> Unit = {},
  val onPreview: (Cue) -> Unit = {},
  val onOpenPrivacy: () -> Unit = {},
  val onStart: () -> Unit = {},
  val onTogglePause: () -> Unit = {},
  val onSkip: () -> Unit = {},
  val onStop: () -> Unit = {},
)

/** The timers to set up, or the running [session]. A null [plan] has not been loaded yet. */
@Composable
fun KellotusScreen(
  plan: Plan?,
  session: Session?,
  now: () -> Duration,
  actions: KellotusActions,
  modifier: Modifier = Modifier,
) {
  val enter =
    fadeIn(MaterialTheme.motionScheme.defaultEffectsSpec()) +
      scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), INITIAL_SCALE)
  val exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
  Surface(modifier.fillMaxSize()) {
    AnimatedContent(
      targetState = session,
      transitionSpec = { enter togetherWith exit },
      contentKey = { it != null },
    ) { shown ->
      if (shown != null) {
        RunScreen(shown, now, actions)
      } else if (plan != null) {
        SetupScreen(plan, actions)
      }
    }
  }
}
