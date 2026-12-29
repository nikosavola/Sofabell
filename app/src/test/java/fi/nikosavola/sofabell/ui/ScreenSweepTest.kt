package fi.nikosavola.sofabell.ui

import android.graphics.Bitmap
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import fi.nikosavola.sofabell.timer.Plan
import fi.nikosavola.sofabell.timer.Session
import java.io.File
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

private const val MIN_TARGET_DP = 48f
private const val MIN_SIDE_MARGIN_DP = 8f

/**
 * Opens every screen at several window and text sizes and checks for cut text, small tap targets,
 * controls without a spoken label of their own and controls that overlap. Every screen is saved to
 * build/screen-sweep, to look at.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenSweepTest(
  private val window: String,
  private val qualifiers: String,
  private val fontScale: Float,
) {
  companion object {
    @JvmStatic
    @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
    fun windows(): List<Array<Any>> =
      listOf(
        arrayOf("small", "w320dp-h533dp-port-notnight-xhdpi", 1f),
        arrayOf("small-font2", "w320dp-h533dp-port-notnight-xhdpi", 2f),
        arrayOf("phone", "w411dp-h914dp-port-notnight-420dpi", 1f),
        arrayOf("phone-dark", "w411dp-h914dp-port-night-xhdpi", 1.3f),
        arrayOf("split", "w411dp-h420dp-port-notnight-xhdpi", 1f),
        arrayOf("landscape", "w800dp-h360dp-land-notnight-xhdpi", 1f),
        arrayOf("tablet", "w1280dp-h800dp-land-notnight-xhdpi", 1f),
        // The sizes that Android Auto wants to be tested, all dark as the screen of a car often is.
        arrayOf("car", "w800dp-h480dp-land-night-mdpi", 1f),
        arrayOf("car-wide", "w1920dp-h484dp-land-night-mdpi", 1f),
        arrayOf("car-tall", "w1042dp-h1080dp-port-night-mdpi", 1f),
        // The panel of Android XR as it opens, and the smallest and largest the user can make it.
        arrayOf("xr", "w1024dp-h720dp-land-night-xhdpi", 1f),
        arrayOf("xr-small", "w385dp-h595dp-port-night-xhdpi", 1f),
        arrayOf("xr-large", "w2560dp-h1800dp-land-night-mdpi", 1f),
      )
  }

  @get:Rule(order = 0)
  val environment: ExternalResource =
    object : ExternalResource() {
      override fun before() {
        RuntimeEnvironment.setQualifiers(qualifiers)
        RuntimeEnvironment.setFontScale(fontScale)
      }
    }

  @get:Rule(order = 1) val rule = createComposeRule()

  private val problems = sortedSetOf<String>()
  private var plan by
    mutableStateOf(Plan.DEFAULT.run { copy(rest = rest.copy(length = 12.minutes + 30.seconds)) })
  private var session by mutableStateOf<Session?>(null)
  private var now by mutableStateOf(0.seconds)

  private fun show() {
    rule.setContent { SofabellTheme { SofabellScreen(plan, session, { now }, SofabellActions()) } }
  }

  @Test
  fun `setting up`() {
    show()
    check("setup")
    rule.onNodeWithContentDescription("Sound after set: Bell").performClick()
    check("setup-sounds")
    plan = plan.copy(getReady = false)
    check("setup-at-once")
  }

  @Test
  fun `getting ready`() {
    session = Session(plan, startedAt = 5.seconds)
    show()
    check("get-ready")
    session = Session(plan, startedAt = 1_800.milliseconds)
    check("get-ready-last")
    session = Session(plan, startedAt = 5.seconds).pause(4.seconds)
    check("get-ready-paused")
    session = Session(plan, startedAt = 1_800.milliseconds - plan.run { work.length + rest.length })
    check("rest-last")
  }

  @Test
  fun `running and paused`() {
    val running = Session(plan, startedAt = 0.seconds)
    session = running
    now = 11.seconds
    show()
    check("work")
    session = running.pause(30.seconds)
    check("work-paused")
    session = running.copy(startedAt = -(plan.work.length + plan.rest.length) * 11)
    now = 100.seconds
    check("rest")
  }

  private fun check(screen: String) {
    rule.waitForIdle()
    save(screen)
    val texts = nodes(unmerged = true).filter { SemanticsActions.GetTextLayoutResult in it.config }
    texts.forEach { checkText(screen, it) }
    val controls = nodes().filter { it.isControl() }
    controls.forEach { checkControl(screen, it) }
    controls
      .groupBy { it.spokenLabel() }
      .filterValues { it.size > 1 }
      .keys
      .forEach { problems += "$screen: \"$it\" is the label of several controls" }
    for ((index, one) in controls.withIndex()) {
      controls
        .drop(index + 1)
        .filter { it.boundsInRoot.overlaps(one.boundsInRoot) }
        .forEach {
          problems += "$screen: \"${one.spokenLabel()}\" overlaps \"${it.spokenLabel()}\""
        }
    }
    assertEquals("", problems.joinToString("\n"))
  }

  private fun nodes(unmerged: Boolean = false) =
    rule.onNode(isRoot(), unmerged).fetchSemanticsNode().tree()

  private fun SemanticsNode.isControl() =
    SemanticsActions.OnClick in config || SemanticsActions.SetProgress in config

  private fun checkText(screen: String, node: SemanticsNode) {
    val layouts = mutableListOf<TextLayoutResult>()
    node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
    val layout = layouts.singleOrNull() ?: return
    val text = layout.layoutInput.text.text
    val tooWide =
      (0 until layout.lineCount).any {
        layout.isLineEllipsized(it) ||
          layout.getLineRight(it) - layout.getLineLeft(it) > layout.size.width + 1
      }
    if (tooWide || layout.didOverflowHeight) problems += "$screen: \"$text\" is cut off"
    val density = node.layoutInfo.density.density
    val rootWidth = rule.onNode(isRoot()).fetchSemanticsNode().size.width
    val margin = minOf(node.boundsInRoot.left, rootWidth - node.boundsInRoot.right) / density
    if (margin < MIN_SIDE_MARGIN_DP) {
      problems += "$screen: \"$text\" is ${margin.roundToInt()}dp from the side"
    }
  }

  private fun checkControl(screen: String, node: SemanticsNode) {
    val label = node.spokenLabel()
    if (label == null) problems += "$screen: a control has no spoken label (${node.config})"
    val density = node.layoutInfo.density.density
    val size = node.boundsInRoot
    if (minOf(size.width, size.height) / density < MIN_TARGET_DP) {
      problems +=
        "$screen: \"$label\" is ${(size.width / density).roundToInt()}x" +
          "${(size.height / density).roundToInt()}dp"
    }
  }

  private fun save(name: String) {
    val dir = File("build/screen-sweep/$window").apply { mkdirs() }
    File(dir, "$name.png").outputStream().use {
      rule.drawScreen().compress(Bitmap.CompressFormat.PNG, 100, it)
    }
  }
}
