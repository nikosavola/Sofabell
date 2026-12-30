package fi.nikosavola.sofabell.wear

import android.app.PendingIntent
import fi.nikosavola.sofabell.AssistantHost
import fi.nikosavola.sofabell.TimerApp
import fi.nikosavola.sofabell.wear.tile.TimerTileService
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

class WearApp : TimerApp(vibrateOnTicks = true), AssistantHost {
  override fun onCreate() {
    super.onCreate()
    scope.launch {
      combine(planStore.plan.filterNotNull(), timer.session, ::Pair).drop(1).collect {
        TimerTileService.update(this@WearApp)
      }
    }
  }

  override fun startTimerService() = WearTimerService.start(this)

  override fun openTimer(): PendingIntent = MainActivity.pendingIntent(this)
}
