package fi.nikosavola.sofabell.wear.tile

import android.content.Context
import androidx.wear.protolayout.TimelineBuilders.Timeline
import androidx.wear.protolayout.material3.MaterialScope
import androidx.wear.tiles.Material3TileService
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.TileService
import androidx.wear.tiles.tile
import fi.nikosavola.sofabell.wear.WearApp
import java.time.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.toJavaDuration
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

/** Without the app, nobody would tell the tile that the timer is gone. */
private val RUNNING_FRESHNESS = 1.minutes

/**
 * Any text. Without one, version 1.6.2 of the library leaves out the icons on Wear OS 6 and older.
 */
private const val RESOURCES_VERSION = "icons"

/** Next to the watch face: the two times with a start button, or the running timer. */
class TimerTileService : Material3TileService(allowDynamicTheme = false) {
  private val app by lazy { application as WearApp }

  override suspend fun MaterialScope.tileResponse(requestParams: TileRequest): Tile {
    val timer = app.timer
    pressedButton(requestParams.currentState.lastClickableId, timer.session.value)
      ?.let(timer::press)
    val session = timer.session.value
    val layout =
      if (session == null) {
        setupTile(app.planStore.plan.filterNotNull().first())
      } else {
        val bootedAt = Instant.now() - timer.now().toJavaDuration()
        runTile(session, timer.now(), bootedAt)
      }
    return tile(
      timeline = Timeline.fromLayoutElement(layout),
      freshness = session?.let { RUNNING_FRESHNESS },
      resourcesVersion = RESOURCES_VERSION,
    )
  }

  companion object {
    fun update(context: Context) {
      TileService.getUpdater(context).requestUpdate(TimerTileService::class.java)
    }
  }
}
