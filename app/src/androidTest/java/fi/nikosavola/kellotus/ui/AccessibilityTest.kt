package fi.nikosavola.kellotus.ui

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.accessibility.enableAccessibilityChecks
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.tryPerformAccessibilityChecks
import com.google.android.apps.common.testing.accessibility.framework.AccessibilityCheckResult.AccessibilityCheckResultType
import com.google.android.apps.common.testing.accessibility.framework.integrations.espresso.AccessibilityValidator
import fi.nikosavola.kellotus.timer.Plan
import fi.nikosavola.kellotus.timer.Session
import kotlin.time.Duration.Companion.seconds
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * The checks of Google's Accessibility Scanner, on every screen in both themes. They cover labels,
 * tap targets, contrast and the reading order, and need a device with Android 14 or newer.
 */
class AccessibilityTest {
  @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

  private val plan = Plan.DEFAULT
  private var isDark by mutableStateOf(false)
  private var session by mutableStateOf<Session?>(null)

  @Before
  fun show() {
    rule.enableAccessibilityChecks(
      AccessibilityValidator()
        .setRunChecksFromRootView(true)
        .setThrowExceptionFor(AccessibilityCheckResultType.WARNING),
    )
    rule.setContent {
      val night = if (isDark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
      val configuration = Configuration(LocalConfiguration.current).apply { uiMode = night }
      CompositionLocalProvider(LocalConfiguration provides configuration) {
        KellotusTheme { KellotusScreen(plan, session, { 11.seconds }, KellotusActions()) }
      }
    }
  }

  private fun checkBothThemes() {
    for (dark in listOf(false, true)) {
      isDark = dark
      rule.waitForIdle()
      rule.onRoot().tryPerformAccessibilityChecks()
    }
  }

  @Test fun setup() = checkBothThemes()

  @Test
  fun sounds() {
    rule.onNodeWithContentDescription("Sound after set: Bell").performClick()
    checkBothThemes()
  }

  @Test
  fun set() {
    session = Session(plan, startedAt = 0.seconds)
    checkBothThemes()
  }

  @Test
  fun rest() {
    session = Session(plan, startedAt = -plan.work.length)
    checkBothThemes()
  }

  @Test
  fun gettingReady() {
    session = Session(plan, startedAt = 12.seconds)
    checkBothThemes()
  }

  @Test
  fun paused() {
    session = Session(plan, startedAt = 0.seconds).pause(11.seconds)
    checkBothThemes()
  }
}
