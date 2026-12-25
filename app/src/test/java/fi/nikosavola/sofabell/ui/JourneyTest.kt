package fi.nikosavola.sofabell.ui

import android.Manifest
import android.os.Build
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.isOff
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import fi.nikosavola.sofabell.MainActivity
import fi.nikosavola.sofabell.SofabellApp
import java.io.File
import java.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock

/**
 * What people open the app to do, with the taps and swipes it may cost. The storyboards are saved
 * to build/journeys, to look at.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class JourneyTest(
  private val window: String,
  private val qualifiers: String,
  private val fontScale: Float,
) {
  companion object {
    @JvmStatic
    @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
    fun windows(): List<Array<Any>> =
      listOf(
        arrayOf("phone", "w411dp-h914dp-port-notnight-420dpi", 1f),
        arrayOf("small-font2", "w320dp-h533dp-port-notnight-xhdpi", 2f),
      )
  }

  @get:Rule(order = 0)
  val environment: ExternalResource =
    object : ExternalResource() {
      override fun before() {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
        shadowOf(RuntimeEnvironment.getApplication())
          .grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
      }
    }

  @get:Rule(order = 1) val rule = createAndroidComposeRule<MainActivity>()

  private val journey by lazy { Journey(rule, File("build/journeys/$window")) }
  private val app = ApplicationProvider.getApplicationContext<SofabellApp>()

  @Before
  fun waitForPlan() {
    journey.await(Regex("^Start$"))
  }

  /** With the time it takes to reach for the next button. */
  private fun start() {
    journey.tap(Regex("^Start$"))
    ShadowSystemClock.advanceBy(Duration.ofMillis(500))
  }

  private fun finish(name: String, taps: Int, swipes: Int = 0) {
    journey.finish(name)
    assertEquals("taps", taps, journey.taps)
    assertEquals("swipes", swipes, journey.swipes)
  }

  @Test
  fun `start the usual sets`() {
    journey.tap(Regex("^Start$"))
    journey.await(Regex("^Pause$"))
    finish("start", taps = 1)
  }

  @Test
  fun `a double tap on start only starts`() {
    // On Android 11 the test itself lets half a second pass between two taps.
    assumeTrue(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
    journey.tap(Regex("^Start$"))
    journey.tap(Regex("^Pause$"))
    journey.await(Regex("^Pause$"))
    ShadowSystemClock.advanceBy(Duration.ofSeconds(1))
    journey.tap(Regex("^Pause$"))
    journey.await(Regex("^Resume$"))
    finish("double-tap", taps = 3)
  }

  @Test
  fun `start without getting ready just this once`() {
    start()
    journey.awaitSign(Regex("^Get ready$"))
    journey.tap(Regex("^Skip"))
    journey.awaitSign(Regex("^Set$"))
    finish("start-at-once", taps = 2)
  }

  @OptIn(ExperimentalTestApi::class)
  @Test
  fun `never get ready`() {
    journey.tap(Regex("^5 seconds to get ready$"))
    rule.waitUntilExactlyOneExists(isOff())
    journey.tap(Regex("^Start$"))
    journey.awaitSign(Regex("^Set$"))
    finish("never-get-ready", taps = 2)
  }

  @Test
  fun `do sets of 30 seconds with two minutes of rest`() {
    journey.spin(Regex("^Seconds"), upper = true, to = 30)
    journey.spin(Regex("^Minutes"), upper = false, to = 2)
    journey.spin(Regex("^Seconds"), upper = false, to = 0)
    journey.tap(Regex("^Start$"))
    journey.await(Regex("^Pause$"))
    finish("set-times", taps = 1, swipes = 6)
    val plan = app.timer.session.value?.plan
    assertEquals(30.seconds, plan?.work?.length)
    assertEquals(2.minutes, plan?.rest?.length)
  }

  @Test
  fun `end the rest with a horn`() {
    journey.tap(Regex("^Sound after rest: Whistle"))
    journey.tap(Regex("^Horn"))
    journey.tap(Regex("^Done"))
    journey.await(Regex("^Sound after rest: Horn"))
    finish("choose-sound", taps = 3)
  }

  @Test
  fun `take a break and go on`() {
    start()
    journey.tap(Regex("^Pause$"))
    journey.tap(Regex("^Resume$"))
    journey.await(Regex("^Pause$"))
    finish("pause", taps = 3)
  }

  @Test
  fun `finish a set early`() {
    journey.tap(Regex("^Start$"))
    ShadowSystemClock.advanceBy(Duration.ofSeconds(6))
    journey.tap(Regex("^Skip"))
    journey.awaitSign(Regex("^Rest$"))
    finish("skip", taps = 2)
  }

  @Test
  fun `end the workout`() {
    start()
    journey.tap(Regex("^Pause$"))
    journey.tap(Regex("^Stop$"))
    journey.await(Regex("^Start$"))
    finish("stop", taps = 3)
  }
}
