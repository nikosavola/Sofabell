package fi.nikosavola.sofabell.ui

import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher.Companion.expectValue
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyNotDefined
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasRequestFocusAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.platform.app.InstrumentationRegistry
import fi.nikosavola.sofabell.MainActivity
import fi.nikosavola.sofabell.timer.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val READABLE_CONTRAST = 4.5f
private const val TAB_PRESSES = 9

@RunWith(RobolectricTestRunner::class)
class SetupScreenTest {
  @get:Rule val rule = createAndroidComposeRule<MainActivity>()

  private fun control(label: String) = rule.onNodeWithContentDescription(label)

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun `arrow keys turn a wheel and leave it at its end`() {
    val minutes = control("Minutes of rest")
    minutes.requestFocus()
    minutes.performKeyInput { pressKey(Key.DirectionDown) }
    minutes.assert(hasStateDescription("2"))
    repeat(2) { minutes.performKeyInput { pressKey(Key.DirectionUp) } }
    minutes.assert(hasStateDescription("0")).assertIsFocused()
    minutes.performKeyInput { pressKey(Key.DirectionUp) }
    minutes.assert(hasStateDescription("0")).assertIsNotFocused()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun `tab reaches every control in reading order`() {
    // Buttons only take the focus while a keyboard is in use, not after a touch.
    InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
    rule.activityRule.scenario.recreate()
    val labels = SemanticsProperties.ContentDescription
    val controls = rule.onAllNodes(hasRequestFocusAction()).fetchSemanticsNodes()
    control("Privacy policy").requestFocus()
    val reached =
      List(TAB_PRESSES) {
        rule.onRoot().performKeyInput { pressKey(Key.Tab) }
        rule.onNode(isFocused()).fetchSemanticsNode().config[labels].single()
      }
    assertEquals(
      listOf(
        "Sound after set: Bell",
        "Minutes of set",
        "Seconds of set",
        "Sound after rest: Whistle",
        "Minutes of rest",
        "Seconds of rest",
        "5 seconds to get ready",
        "Start",
        "Privacy policy",
      ),
      reached,
    )
    assertEquals(controls.size, reached.size)
  }

  @Test
  @Config(qualifiers = "w220dp-h280dp-port")
  fun `the smallest window still has every wheel`() {
    for (wheel in
      listOf("Minutes of set", "Seconds of set", "Minutes of rest", "Seconds of rest")) {
      control(wheel).assertExists()
    }
  }

  @Test
  fun `sounds are a choice of one and the button for them is no checkbox`() {
    control("Sound after set: Bell")
      .assert(expectValue(SemanticsProperties.Role, Role.Button))
      .assert(keyNotDefined(SemanticsProperties.ToggleableState))
      .performClick()
    control("Horn").assert(expectValue(SemanticsProperties.Role, Role.RadioButton))
    control("Done").performClick()
    control("Sound after set: Bell").assertExists()
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun `getting ready is a switch that keeps its state`() {
    val getReady = control("5 seconds to get ready")
    getReady.assertIsOn().performClick()
    rule.waitUntilExactlyOneExists(isOff())
    rule.activityRule.scenario.recreate()
    getReady.assertIsOff()
  }

  @Test
  fun `the privacy policy opens in the browser`() {
    control("Privacy policy").performClick()
    val opened = shadowOf(rule.activity).nextStartedActivity
    assertEquals("https://nikosavola.github.io/Sofabell/privacy.html", opened.dataString)
  }

  @Test
  fun `small text is readable on the colours of both timers`() {
    for (phase in Phase.entries) {
      for (isPaused in listOf(false, true)) {
        val (background, content) = phase.screenColors(isPaused)
        val (dark, light) = listOf(background.luminance(), content.luminance()).sorted()
        val contrast = (light + 0.05f) / (dark + 0.05f)
        assertTrue("$phase, paused $isPaused: $contrast", contrast >= READABLE_CONTRAST)
      }
    }
  }
}
