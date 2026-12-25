package fi.nikosavola.sofabell.timer

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.PendingIntentCompat
import fi.nikosavola.sofabell.SofabellApp

enum class TimerAction {
  TOGGLE_PAUSE,
  SKIP,
  STOP;

  fun pendingIntent(context: Context): PendingIntent {
    val intent = Intent(context, TimerActionReceiver::class.java).setAction(name)
    return checkNotNull(PendingIntentCompat.getBroadcast(context, 0, intent, 0, false))
  }
}

/** Handles the notification's buttons. */
class TimerActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val timer = (context.applicationContext as SofabellApp).timer
    when (TimerAction.entries.find { it.name == intent.action }) {
      TimerAction.TOGGLE_PAUSE -> timer.togglePause()
      TimerAction.SKIP -> timer.skip()
      TimerAction.STOP -> timer.stop()
      null -> Unit
    }
  }
}
