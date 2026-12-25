package fi.nikosavola.sofabell.wear

import android.app.PendingIntent
import fi.nikosavola.sofabell.TimerApp

class WearApp : TimerApp(vibrateOnTicks = true) {
  override fun startTimerService() = WearTimerService.start(this)

  override fun openTimer(): PendingIntent = MainActivity.pendingIntent(this)
}
