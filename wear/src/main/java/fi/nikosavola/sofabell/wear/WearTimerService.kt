package fi.nikosavola.sofabell.wear

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.SessionService

/** Shows the running timer on the watch face. */
class WearTimerService : SessionService() {
  private val app by lazy { application as WearApp }
  private val ongoing by lazy { OngoingTimer(this) }

  override fun firstNotification(session: Session?) = ongoing.build(session, app.timer.now())

  override fun onPhase(session: Session, byItself: Boolean) = ongoing.show(session, app.timer.now())

  companion object {
    /** Call with the app on screen. */
    fun start(context: Context) {
      ContextCompat.startForegroundService(context, Intent(context, WearTimerService::class.java))
    }
  }
}
