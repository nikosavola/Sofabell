package fi.nikosavola.sofabell.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeWithVelocity
import java.io.File
import kotlin.math.abs
import kotlin.math.sign

private const val AWAIT_MILLIS = 5_000L
private const val MAX_SWIPES = 30
private const val CAPTION_HEIGHT = 44
private const val GAP = 12
private const val COLUMNS = 6

// How far a thumb moves in one swipe without the hand shifting.
private const val THUMB_REACH_DP = 200f
private const val VISIBLE_ROWS = 3

/** What a screen reader would say for this element. */
internal fun SemanticsNode.spokenLabel(): String? =
  config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()?.takeIf {
    it.isNotBlank()
  }

internal fun SemanticsNode.tree(): List<SemanticsNode> =
  listOf(this) + children.flatMap { it.tree() }

internal fun ComposeTestRule.drawScreen(): Bitmap {
  val view = (onNode(isRoot()).fetchSemanticsNode().root as ViewRootForTest).view.rootView
  val image = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
  runOnUiThread { view.draw(Canvas(image)) }
  return image
}

/**
 * Carries out one task the way a user would, finding the controls by their spoken label. It counts
 * the taps and swipes and keeps a frame before each one, marked with where the finger lands.
 * [finish] saves the frames as a storyboard.
 */
internal class Journey(private val rule: ComposeTestRule, private val dir: File) {
  var taps = 0
    private set

  var swipes = 0
    private set

  private val frames = mutableListOf<Pair<Bitmap, String>>()

  /** Waits until a label matches, and returns its place on the screen. */
  fun await(label: Regex): Rect {
    rule.waitUntil("$label is on screen", AWAIT_MILLIS) { find(label).isNotEmpty() }
    return find(label).first().boundsInRoot
  }

  /** Waits until something matches that can't be tapped. */
  fun awaitSign(label: Regex) {
    rule.waitUntil("$label is on screen", AWAIT_MILLIS) {
      rule.onNode(isRoot()).fetchSemanticsNode().tree().any {
        it.spokenLabel()?.let(label::containsMatchIn) == true
      }
    }
  }

  fun tap(label: Regex) {
    val at = await(label).center
    record("${++taps}. tap ${label.pattern.filter { it.isLetter() || it == ' ' }}", at)
    rule.onNode(isRoot()).performTouchInput { click(at) }
    rule.waitForIdle()
  }

  /** Swipes the wheel of the upper or lower timer until it shows [to]. */
  fun spin(label: Regex, upper: Boolean, to: Int) {
    repeat(MAX_SWIPES) {
      val wheel = find(label).let { if (upper) it.first() else it.last() }
      val now = wheel.config[SemanticsProperties.StateDescription].toInt()
      if (now == to) return
      val range = wheel.config[SemanticsProperties.ProgressBarRangeInfo]
      val options = range.steps + 2
      val step = range.range.endInclusive.toInt() / (options - 1)
      // The wheel goes around, so there is a shorter way.
      val rows = (to - now) / step
      val shortest = if (abs(rows) > options / 2) rows - options * rows.sign else rows
      // The wheel's own density is scaled.
      val density = rule.onNode(isRoot()).fetchSemanticsNode().layoutInfo.density.density
      val reach = minOf(THUMB_REACH_DP * density, wheel.size.height * 0.9f)
      val distance = (shortest * wheel.size.height.toFloat() / VISIBLE_ROWS).coerceIn(-reach, reach)
      val from = wheel.boundsInRoot.center + Offset(0f, distance / 2)
      record("${++swipes}. swipe, $now to $to", from)
      rule.onNode(isRoot()).performTouchInput {
        // The finger stops before it lets go, so the wheel stays where it was dragged.
        swipeWithVelocity(from, from - Offset(0f, distance), endVelocity = 0f)
      }
      rule.waitForIdle()
    }
    error("$label does not reach $to: ${frames.map { it.second }}")
  }

  fun finish(name: String) {
    rule.waitForIdle()
    record("done: $taps taps, $swipes swipes", null)
    val (width, height) = frames.first().first.let { it.width to it.height }
    val rowHeight = height + CAPTION_HEIGHT + GAP
    val rows = Math.ceilDiv(frames.size, COLUMNS)
    val board =
      Bitmap.createBitmap(
        minOf(frames.size, COLUMNS) * (width + GAP) + GAP,
        rows * rowHeight + GAP,
        Bitmap.Config.ARGB_8888,
      )
    val canvas = Canvas(board)
    canvas.drawColor(Color.DKGRAY)
    val text = Paint(Paint.ANTI_ALIAS_FLAG)
    text.color = Color.WHITE
    text.textSize = width / 18f
    text.typeface = Typeface.DEFAULT_BOLD
    frames.forEachIndexed { index, (image, caption) ->
      val x = (GAP + index % COLUMNS * (width + GAP)).toFloat()
      val y = (GAP + index / COLUMNS * rowHeight).toFloat()
      canvas.drawBitmap(image, x, y, null)
      canvas.drawText(caption, x, y + height + CAPTION_HEIGHT * 0.75f, text)
    }
    dir.mkdirs()
    File(dir, "$name.png").outputStream().use { board.compress(Bitmap.CompressFormat.PNG, 100, it) }
  }

  private fun find(label: Regex): List<SemanticsNode> =
    rule.onNode(isRoot()).fetchSemanticsNode().tree().filter {
      it.spokenLabel()?.let(label::containsMatchIn) == true &&
        (SemanticsActions.OnClick in it.config || SemanticsActions.SetProgress in it.config)
    }

  private fun record(caption: String, touch: Offset?) {
    val image = rule.drawScreen()
    if (touch != null) {
      val paint = Paint(Paint.ANTI_ALIAS_FLAG)
      paint.color = Color.argb(150, 0, 230, 255)
      Canvas(image).drawCircle(touch.x, touch.y, image.width * 0.05f, paint)
    }
    frames += image to caption
  }
}
