package fi.nikosavola.kellotus.ui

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
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import fi.nikosavola.kellotus.MainActivity
import fi.nikosavola.kellotus.timer.Phase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

private const val READABLE_CONTRAST = 4.5f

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

  @Test
  fun `the privacy policy opens in the browser`() {
    control("Privacy policy").performClick()
    val opened = shadowOf(rule.activity).nextStartedActivity
    assertEquals("https://nikosavola.github.io/Kellotus/privacy.html", opened.dataString)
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
