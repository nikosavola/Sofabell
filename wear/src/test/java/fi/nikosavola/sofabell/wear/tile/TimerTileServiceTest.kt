package fi.nikosavola.sofabell.wear.tile

import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DeviceParametersBuilders.SCREEN_SHAPE_ROUND
import androidx.wear.protolayout.StateBuilders.State
import androidx.wear.protolayout.expression.VersionBuilders.VersionInfo
import androidx.wear.protolayout.proto.StateProto
import androidx.wear.tiles.RequestBuilders.ResourcesRequest
import androidx.wear.tiles.RequestBuilders.TileRequest
import androidx.wear.tiles.TileBuilders.Tile
import androidx.wear.tiles.testing.TestTileClient
import fi.nikosavola.sofabell.core.R as CoreR
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.TimerButton
import fi.nikosavola.sofabell.wear.WearApp
import java.util.concurrent.Future
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class TimerTileServiceTest {
  private val app = ApplicationProvider.getApplicationContext<WearApp>()
  private val client = TestTileClient(TimerTileService(), Runnable::run)
  private val plan = Plan.DEFAULT.copy(getReady = false)

  @After fun stop() = app.timer.stop()

  /** A small watch with Wear OS 6, which asks for the tile and its icons one after the other. */
  private val device =
    DeviceParameters.Builder()
      .setScreenWidthDp(192)
      .setScreenHeightDp(192)
      .setScreenDensity(2f)
      .setScreenShape(SCREEN_SHAPE_ROUND)
      .setRendererSchemaVersion(VersionInfo.Builder().setMajor(1).setMinor(500).build())
      .build()

  /** The tile as the watch shows it after a tap on [clickId], or after an update without one. */
  private fun request(clickId: String = ""): Tile {
    // The library has no builder for this, as only the watch sets it.
    val state = State.fromProto(StateProto.State.newBuilder().setLastClickableId(clickId).build())
    val request =
      TileRequest.Builder().setDeviceConfiguration(device).setCurrentState(state).build()
    return client.requestTile(request).await()
  }

  private fun <T> Future<T>.await(): T {
    while (!isDone) {
      shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(10)
    }
    return get()
  }

  private val Tile.content
    get() = tileTimeline?.timelineEntries?.single()?.layout.toString()

  private fun press(button: TimerButton): String {
    val clickId = button.clickId(checkNotNull(app.timer.session.value))
    request(clickId)
    return clickId
  }

  @Test
  fun `the saved times are on the tile with a button that starts the timer`() {
    val content = request().content
    assertTrue(content, "0:45" in content)
    assertTrue(content, "1:30" in content)
    assertTrue(content, "start" in content)
  }

  @Test
  fun `the watch gets the icons it asks for`() {
    val request =
      ResourcesRequest.Builder()
        .setDeviceConfiguration(device)
        .setVersion(request().resourcesVersion)
        .build()
    val icons = client.requestTileResourcesAsync(request).await().idToImageMapping.values
    assertEquals(
      setOf(CoreR.drawable.ic_exercise, CoreR.drawable.ic_chair, CoreR.drawable.ic_play_arrow),
      icons.map { it.androidResourceByResId?.resourceId }.toSet(),
    )
  }

  @Test
  fun `the running timer is paused, resumed and stopped from the tile`() {
    app.timer.start(plan)
    press(TimerButton.PAUSE)
    assertTrue(checkNotNull(app.timer.session.value).isPaused)
    press(TimerButton.RESUME)
    assertFalse(checkNotNull(app.timer.session.value).isPaused)
    press(TimerButton.PAUSE)
    press(TimerButton.STOP)
    assertNull(app.timer.session.value)
    assertTrue("0:45" in request().content)
  }

  @Test
  fun `a tap that the watch sends again does not skip twice`() {
    app.timer.start(plan)
    val clickId = press(TimerButton.SKIP)
    val skipped = app.timer.session.value
    request(clickId)
    assertNotNull(skipped)
    assertEquals(skipped, app.timer.session.value)
  }

  @Test
  fun `a running timer is looked at again in case the app is gone`() {
    assertEquals(0, request().freshnessIntervalMillis)
    app.timer.start(plan)
    assertEquals(60_000, request().freshnessIntervalMillis)
  }
}
