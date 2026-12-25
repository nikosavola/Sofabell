package fi.nikosavola.sofabell.wear.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.navigation.NavController
import androidx.wear.compose.material3.AppScaffold
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.Session
import kotlin.time.Duration

private const val SETUP = "setup"
private const val PRIVACY = "privacy"

private fun rumbleRoute(phase: Phase) = "${phase.name}/rumble"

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
        onPick = { navigation.open(it.name) },
        onStart = { currentActions.onStart() },
      )
    }
    for (phase in Phase.entries) {
      composable(phase.name) {
        LengthScreen(
          phase,
          currentPlan[phase],
          onRumble = { navigation.open(rumbleRoute(phase)) },
          onDone = {
            currentActions.onLengthChange(phase, it)
            navigation.popBackStack(SETUP, inclusive = false)
          },
        )
      }
      composable(rumbleRoute(phase)) {
        RumbleScreen(
          phase,
          currentPlan[phase].rumble,
          currentPlan.hasSound,
          currentPlan.showsDimmedTime,
          onPick = { currentActions.onRumbleChange(phase, it) },
          onSoundChange = { currentActions.onSoundChange(it) },
          onDimmedTimeChange = { currentActions.onDimmedTimeChange(it) },
          onPrivacy = { navigation.open(PRIVACY) },
          onDone = { navigation.popBackStack(phase.name, inclusive = false) },
        )
      }
    }
    composable(PRIVACY) { PrivacyScreen() }
  }
}

// These and the targets of the way back keep a double tap from counting twice.
private fun NavController.open(route: String) = navigate(route) { launchSingleTop = true }
