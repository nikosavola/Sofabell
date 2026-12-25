package fi.nikosavola.sofabell.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.Session
import kotlin.time.Duration

private const val SETUP = "setup"

/** The running timer, or the two times with a screen on top to change one of them. */
@Composable
fun WatchScreen(plan: Plan?, session: Session?, now: () -> Duration, actions: WatchActions) {
  AppScaffold {
    if (session != null) {
      // Swiping it away leaves the app, with the timer running.
      RunScreen(session, now, actions)
    } else if (plan != null) {
      Setup(plan, actions)
    }
  }
}

@Composable
private fun Setup(plan: Plan, actions: WatchActions) {
  // The host keeps the lambdas of its first composition.
  val currentPlan by rememberUpdatedState(plan)
  val currentActions by rememberUpdatedState(actions)
  val navigation = rememberSwipeDismissableNavController()
  SwipeDismissableNavHost(navigation, startDestination = SETUP) {
    composable(SETUP) {
      SetupScreen(
        currentPlan,
        onPick = { navigation.navigate(it.name) },
        onStart = { currentActions.onStart() },
      )
    }
    for (phase in Phase.entries) {
      composable(phase.name) {
        LengthScreen(
          phase,
          currentPlan[phase].length,
          onDone = {
            currentActions.onLengthChange(phase, it)
            navigation.popBackStack()
          },
        )
      }
    }
  }
}
