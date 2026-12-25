package fi.nikosavola.sofabell.wear.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.wear.compose.foundation.AmbientMode
import androidx.wear.compose.foundation.AmbientModeManager
import androidx.wear.compose.foundation.LocalAmbientModeManager
import fi.nikosavola.sofabell.cue.Rumble
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.ui.clockText
import java.io.File
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.awaitCancellation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

private const val MIN_TARGET_DP = 48f

/**
 * Opens every screen on a small and a large round watch and checks that the texts are inside the
 * circle and the controls big enough and named. The frames are in build/screen-sweep.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class WatchSweepTest(private val watch: String, private val size: Int, private val font: Float) {
  companion object {
    @JvmStatic
    @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
    fun watches(): List<Array<Any>> =
      listOf(
        arrayOf("small", 192, 1f),
        arrayOf("small-large-text", 192, 1.24f),
        arrayOf("large", 227, 1f),
      )
  }

  private class FakeAmbient : AmbientModeManager {
    override var currentAmbientMode: AmbientMode by mutableStateOf(AmbientMode.Interactive)

    override suspend fun withAmbientTick(block: () -> Unit) = awaitCancellation()
  }

  @get:Rule(order = 0)
  val environment: ExternalResource =
    object : ExternalResource() {
      override fun before() {
        RuntimeEnvironment.setQualifiers("w${size}dp-h${size}dp-small-notlong-round-watch-xhdpi")
        RuntimeEnvironment.setFontScale(font)
      }
    }

  @get:Rule(order = 1) val rule = createAndroidComposeRule<ComponentActivity>()

  private val ambient = FakeAmbient()
  private var plan by
    mutableStateOf(Plan.DEFAULT.run { copy(rest = rest.copy(length = 12.minutes + 30.seconds)) })
  private var session by mutableStateOf<Session?>(null)
  private var now by mutableStateOf(0.seconds)

  private fun show() {
    val actions =
      WatchActions(
        onLengthChange = { phase, length ->
          plan = plan.with(phase, plan[phase].copy(length = length))
        },
        onRumbleChange = { phase, rumble ->
          plan = plan.with(phase, plan[phase].copy(rumble = rumble))
        },
        onSoundChange = { plan = plan.copy(hasSound = it) },
        onDimmedTimeChange = { plan = plan.copy(showsDimmedTime = it) },
        onStart = { session = Session(plan, startedAt = now + 5.seconds) },
      )
    rule.setContent {
      CompositionLocalProvider(LocalAmbientModeManager provides ambient) {
        WatchTheme { WatchScreen(plan, session, { now }, actions) }
      }
    }
  }

  @Test
  fun `a time is changed and the timer started`() {
    show()
    check("setup")
    rule.onNodeWithContentDescription("Rest, 12:30").performClick()
    check("length")
    rule.onNodeWithContentDescription("Seconds of rest, 30").performTouchInput {
      swipe(center, topCenter, durationMillis = 400)
    }
    rule.onNodeWithContentDescription("Done").performClick()
    rule.waitForIdle()
    val length = plan.rest.length
    assertNotEquals(12.minutes + 30.seconds, length)
    rule.onNodeWithContentDescription("Rest, ${clockText(length)}").assertExists()
    rule.onNodeWithContentDescription("Start").performClick()
    assertShows("5", "#1")
  }

  @Test
  fun `the vibration of a set is picked and the sound turned off`() {
    show()
    rule.onNodeWithContentDescription("Set, 0:45").performClick()
    rule.onNodeWithContentDescription("Change the vibration, Long vibration").performClick()
    check("rumble", isList = true)
    rule.onNodeWithContentDescription("Long vibration").assertIsSelected()
    rule.onNodeWithContentDescription("Two vibrations").performClick()
    rule.onNodeWithContentDescription("Two vibrations").assertIsSelected()
    assertEquals(Rumble.DOUBLE, plan.work.rumble)
    assertEquals(Rumble.TRIPLE, plan.rest.rumble)
    val end = Rumble.entries.size + 3
    for ((name, row) in listOf("Sound" to end - 2, "Time on the dimmed screen" to end - 1)) {
      rule.onNode(hasScrollToIndexAction()).performScrollToIndex(row)
      rule.onNodeWithContentDescription(name).performClick()
    }
    check("switches", isList = true)
    rule.onNode(hasScrollToIndexAction()).performScrollToIndex(end)
    check("rumble-end", isList = true)
    assertFalse(plan.hasSound)
    assertFalse(plan.showsDimmedTime)
    rule.onNodeWithContentDescription("Privacy policy").performClick()
    rule.onNode(hasText("no internet permission", substring = true)).assertExists()
    save("privacy")
    rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
    rule.waitForIdle()
    rule.onNodeWithContentDescription("Done").performClick()
    rule.onNodeWithContentDescription("Change the vibration, Two vibrations").assertExists()
  }

  @Test
  fun `getting ready`() {
    session = Session(plan, startedAt = 2.seconds)
    show()
    check("get-ready")
    assertShows("2", "#1")
  }

  @Test
  fun `running and paused`() {
    val running = Session(plan, startedAt = 0.seconds)
    session = running
    now = 500.milliseconds
    show()
    check("work-burst")
    session = running.copy(startedAt = (-10.5).seconds)
    check("work")
    assertShows("0:34", "#1")
    session = running.pause(30.seconds)
    check("work-paused")
    assertShows("0:15", "#1")
    rule.onNodeWithContentDescription("Stop").assertExists()
    session = running.copy(startedAt = -(plan.work.length + plan.rest.length) * 11)
    now = 100.seconds
    check("rest")
    assertShows("11:35", "#12")
    // A test runs no endless animations, so only another session shows another time.
    session = session?.copy(startedAt = -(plan.work.length + plan.rest.length) * 11 - 693.seconds)
    check("rest-last")
    assertShows("2", "#13")
  }

  @Test
  fun `a dimmed watch goes on counting the seconds`() {
    session = Session(plan, startedAt = 0.seconds)
    now = 100.seconds
    ambient.currentAmbientMode = AmbientMode.Ambient(false, false)
    show()
    check("dimmed")
    rule.onNodeWithContentDescription("Pause").assertDoesNotExist()
    assertShows("11:35", "#1")
    now = 101.seconds
    rule.mainClock.advanceTimeBy(1_000)
    assertShows("11:34", "#1")
  }

  @Test
  fun `a dimmed watch can show the minutes only`() {
    plan = plan.copy(showsDimmedTime = false)
    session = Session(plan, startedAt = 0.seconds)
    now = 100.seconds
    ambient.currentAmbientMode = AmbientMode.Ambient(false, false)
    show()
    check("dimmed-minutes")
    rule.onNodeWithContentDescription("Pause").assertDoesNotExist()
    assertShows("11:--", "#1")
  }

  private fun assertShows(vararg texts: String) {
    rule.waitForIdle()
    val shown = nodes().flatMap { it.config.getOrElse(SemanticsProperties.Text) { emptyList() } }
    assertEquals(texts.toList(), shown.map { it.text })
  }

  /** The first and the last row on the screen of an [isList] can be cut off. */
  private fun check(screen: String, isList: Boolean = false) {
    rule.waitForIdle()
    save(screen)
    val problems = mutableListOf<String>()
    for (node in nodes(unmerged = false)) {
      val density = node.layoutInfo.density.density
      val name =
        node.config.getOrElse(SemanticsProperties.ContentDescription) { emptyList() }.joinToString()
      if (SemanticsActions.OnClick in node.config) {
        val box = node.boundsInRoot
        if (name.isEmpty()) problems += "a control has no name"
        if (!isList && minOf(box.width, box.height) / density < MIN_TARGET_DP) {
          problems +=
            "$name is ${(box.width / density).roundToInt()}x${(box.height / density).roundToInt()}dp"
        }
      }
    }
    for (node in nodes()) {
      val density = node.layoutInfo.density.density
      val text = node.config.getOrElse(SemanticsProperties.Text) { emptyList() }.joinToString()
      if (text.isNotEmpty() && !isInCircle(node.boundsInRoot, size * density / 2)) {
        problems += "\"$text\" is outside of the circle"
      }
    }
    assertEquals(screen, "", problems.joinToString("\n"))
  }

  private fun isInCircle(box: Rect, radius: Float): Boolean {
    val center = Offset(radius, radius)
    return listOf(box.topLeft, box.topRight, box.bottomLeft, box.bottomRight).all {
      (it - center).getDistance() <= radius
    }
  }

  private fun nodes(unmerged: Boolean = true): List<SemanticsNode> {
    fun SemanticsNode.tree(): List<SemanticsNode> = listOf(this) + children.flatMap { it.tree() }
    return rule.onNode(isRoot(), unmerged).fetchSemanticsNode().tree()
  }

  private fun save(name: String) {
    val dir = File("build/screen-sweep/$watch").apply { mkdirs() }
    File(dir, "$name.png").outputStream().use {
      val image = rule.onNode(isRoot()).captureToImage().asAndroidBitmap()
      image.compress(Bitmap.CompressFormat.PNG, 100, it)
    }
  }
}
