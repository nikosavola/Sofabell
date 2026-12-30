package fi.nikosavola.sofabell.tv.ui

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.pressKey
import androidx.test.platform.app.InstrumentationRegistry
import fi.nikosavola.sofabell.cue.Cue
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.Session
import fi.nikosavola.sofabell.timer.TimerButton
import java.io.File
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val keys =
  mapOf(
    "left" to Key.DirectionLeft,
    "right" to Key.DirectionRight,
    "up" to Key.DirectionUp,
    "down" to Key.DirectionDown,
    "ok" to Key.DirectionCenter,
  )

/** Uses the app with the keys of a remote only. The frames are in build/screen-sweep. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w960dp-h540dp-land-television-notnight-xhdpi")
class TvScreenTest {
  @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

  private var plan by mutableStateOf(Plan.DEFAULT)
  private var session by mutableStateOf<Session?>(null)
  private var now by mutableStateOf(0.seconds)
  private val previews = mutableListOf<Cue>()

  private fun show() {
    // Nothing can have the focus in touch mode, which a TV never is in.
    InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
    rule.activityRule.scenario.recreate()
    val actions =
      TvActions(
        onIntervalChange = { phase, change -> plan = plan.with(phase, change(plan[phase])) },
        onGetReadyChange = { plan = plan.copy(getReady = it) },
        onPreview = { previews += it },
        onStart = { session = Session(plan, startedAt = now) },
        onPress = {
          session =
            when (it) {
              TimerButton.PAUSE -> session?.pause(now)
              TimerButton.RESUME -> session?.resume(now)
              TimerButton.SKIP -> session?.skip(now)
              TimerButton.STOP -> null
            }
        },
      )
    rule.setContent { TvScreen(plan, session, { now }, actions) }
    rule.waitForIdle()
  }

  @Test
  fun `a workout from setting up to stopping`() {
    show()
    rule.onNodeWithContentDescription("Start").assertIsFocused()
    save("setup")
    press("left left")
    rule.onNodeWithContentDescription("Rest").assertIsFocused()
    press("up up")
    assertEquals(100.seconds, plan.rest.length)
    save("setup-rest")
    press("left down")
    assertEquals(40.seconds, plan.work.length)
    save("setup-set")
    press("right right right ok")
    rule.onNodeWithContentDescription("Pause").assertIsFocused()
    now = 11.seconds
    save("set")
    press("right ok")
    now = 12.seconds
    save("rest")
    assertEquals(Phase.REST, session?.momentAt(now)?.phase)
    press("left ok")
    rule.onNodeWithContentDescription("Resume").assertIsFocused()
    save("rest-paused")
    press("right ok")
    assertNull(session)
    rule.onNodeWithContentDescription("Start").assertIsFocused()
  }

  @Test
  fun `pausing with the remote leaves the focus on resume and not on stop`() {
    show()
    press("ok right")
    rule.onNodeWithContentDescription("Skip").assertIsFocused()
    session = session?.pause(now)
    rule.waitForIdle()
    rule.onNodeWithContentDescription("Resume").assertIsFocused()
  }

  @Test
  fun `a press on a card plays and saves the next sound`() {
    show()
    press("left left ok")
    assertEquals(listOf(Cue.HORN), previews)
    assertEquals(Cue.HORN, plan.rest.cue)
  }

  @Test
  fun `the times stop at the shortest and the longest`() {
    plan =
      plan.copy(
        work = plan.work.copy(length = 10.seconds),
        rest = plan.rest.copy(length = 59.minutes + 50.seconds),
      )
    show()
    press("left left up up")
    assertEquals(59.minutes + 55.seconds, plan.rest.length)
    save("setup-long")
    press("left down down")
    assertEquals(5.seconds, plan.work.length)
  }

  @Test
  fun `holding a button goes on changing the time`() {
    show()
    press("left left")
    rule.onNode(isRoot()).performKeyInput {
      keyDown(Key.DirectionUp)
      advanceEventTime(1_000)
      keyUp(Key.DirectionUp)
    }
    rule.waitForIdle()
    assertTrue("${plan.rest.length}", plan.rest.length in 100.seconds..120.seconds)
  }

  @Test
  fun `a screen reader can set the time`() {
    show()
    rule.onNodeWithContentDescription("Set").performSemanticsAction(SemanticsActions.SetProgress) {
      it(12f)
    }
    assertEquals(60.seconds, plan.work.length)
  }

  @Test
  fun `getting ready can be turned off`() {
    show()
    press("left ok")
    assertFalse(plan.getReady)
    save("setup-at-once")
  }

  @Test
  fun `the privacy policy`() {
    show()
    press("right ok")
    rule.onNodeWithText("Sofabell collects no data", substring = true).assertExists()
    save("privacy")
  }

  private fun press(buttons: String) {
    for (button in buttons.split(" ")) {
      rule.onNode(isRoot()).performKeyInput { pressKey(keys.getValue(button)) }
      rule.waitForIdle()
    }
  }

  private fun save(name: String) {
    rule.waitForIdle()
    val dir = File("build/screen-sweep").apply { mkdirs() }
    File(dir, "$name.png").outputStream().use {
      rule
        .onNode(isRoot())
        .captureToImage()
        .asAndroidBitmap()
        .compress(Bitmap.CompressFormat.PNG, 100, it)
    }
  }
}
