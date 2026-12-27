package fi.nikosavola.sofabell.wear.tile

import android.content.ComponentName
import android.content.Context
import androidx.wear.protolayout.ActionBuilders.LaunchAction
import androidx.wear.protolayout.ActionBuilders.booleanExtra
import androidx.wear.protolayout.ActionBuilders.launchAction
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.TimerButton
import fi.nikosavola.sofabell.wear.EXTRA_START
import fi.nikosavola.sofabell.wear.MainActivity

/** Opens the app. Only from there may the timer start and play sounds. */
internal fun openApp(context: Context, start: Boolean = false): LaunchAction =
  launchAction(
    ComponentName(context, MainActivity::class.java),
    if (start) mapOf(EXTRA_START to booleanExtra(true)) else emptyMap(),
  )

/**
 * The watch can send the last tap again with a later request. The start changes with every button
 * that must not count twice, so an old tap no longer fits.
 */
internal fun TimerButton.clickId(session: Session): String =
  "$name ${session.startedAt.inWholeMilliseconds}"

internal fun pressedButton(clickId: String, session: Session?): TimerButton? = session?.let {
  TimerButton.entries.find { button -> button.clickId(it) == clickId }
}
