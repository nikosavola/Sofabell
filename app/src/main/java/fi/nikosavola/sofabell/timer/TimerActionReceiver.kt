package fi.nikosavola.sofabell.timer

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.PendingIntentCompat
import fi.nikosavola.sofabell.SofabellApp

internal fun TimerButton.pendingIntent(context: Context): PendingIntent {
  val intent = Intent(context, TimerActionReceiver::class.java).setAction(name)
  return checkNotNull(PendingIntentCompat.getBroadcast(context, 0, intent, 0, false))
}

/** Handles the notification's buttons. */
class TimerActionReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent) {
    val button = TimerButton.entries.find { it.name == intent.action } ?: return
    (context.applicationContext as SofabellApp).timer.press(button)
  }
}
