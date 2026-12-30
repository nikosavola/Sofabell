package fi.nikosavola.sofabell.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Enough to never reach an end. */
private const val ENDLESS_ROWS = 100_000
private const val WHEEL_LIMIT = 60
private val ROW_HEIGHT = 52.dp
internal val WHEEL_HEIGHT = ROW_HEIGHT * 3
private val FOCUS_BORDER = 3.dp

/** A wheel with every [step]th number below 60, starting over after the last one if it [loops]. */
@Stable
internal class WheelState(val list: LazyListState, val step: Int, loops: Boolean) {
  val options = WHEEL_LIMIT / step
  val rows = if (loops) ENDLESS_ROWS else options

  /** The number in the middle. */
  val value by derivedStateOf { numberAt(middleRow) }

  private val middleRow: Int
    get() =
      with(list.layoutInfo) {
        val middle = (viewportStartOffset + viewportEndOffset) / 2
        visibleItemsInfo.minByOrNull { abs(it.offset + it.size / 2 - middle) }?.index
      } ?: list.firstVisibleItemIndex

  fun numberAt(row: Int): Int = row % options * step

  suspend fun spinTo(number: Int) {
    list.animateScrollToItem(middleRow + (number - value) / step)
  }

  /** The row that is [offset] away from the middle, or null past the ends. */
  fun rowAt(offset: Int): Int? = (middleRow + offset).takeIf { it in 0 until rows }
}

@Composable
internal fun rememberWheelState(number: Int, step: Int, loops: Boolean): WheelState {
  val options = WHEEL_LIMIT / step
  val firstRow = if (loops) ENDLESS_ROWS / 2 / options * options else 0
  val list = rememberLazyListState(firstRow + number / step)
  return remember(list, step, loops) { WheelState(list, step, loops) }
}

/**
 * Looks like Material's ScrollField, which stops after every row. This one keeps its momentum, so a
 * flick reaches the far numbers.
 */
@Composable
internal fun Wheel(
  state: WheelState,
  label: String,
  colors: PhaseColors,
  modifier: Modifier = Modifier,
) {
  val haptics = LocalHapticFeedback.current
  LaunchedEffect(state, haptics) {
    snapshotFlow { state.value }
      .drop(1)
      .collect { haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
  }
  val scope = rememberCoroutineScope()
  var isFocused by remember { mutableStateOf(false) }
  BoxWithConstraints(
    modifier
      .onKeyEvent { event ->
        val row = event.rowsToTurn()?.let(state::rowAt)
        if (row != null) scope.launch { state.list.animateScrollToItem(row) }
        // At the ends the arrow moves on to the next control.
        row != null
      }
      .onFocusChanged { isFocused = it.isFocused }
      // Before the semantics, which would otherwise clear its focus actions.
      .focusable()
      .clearAndSetSemantics {
        contentDescription = label
        stateDescription = state.value.toString()
        progressBarRangeInfo =
          ProgressBarRangeInfo(
            current = state.value.toFloat(),
            range = 0f..(WHEEL_LIMIT - state.step).toFloat(),
            steps = state.options - 2,
          )
        setProgress {
          scope.launch { state.spinTo((it / state.step).roundToInt() * state.step) }
          true
        }
      }
      .border(
        FOCUS_BORDER,
        if (isFocused) colors.onContainer else Color.Transparent,
        MaterialTheme.shapes.large,
      ),
  ) {
    LazyColumn(
      state = state.list,
      contentPadding = PaddingValues(vertical = ((maxHeight - ROW_HEIGHT) / 2).coerceAtLeast(0.dp)),
      flingBehavior = rememberSnapFlingBehavior(state.list),
    ) {
      items(state.rows) { row ->
        WheelRow(state.numberAt(row), selected = state.numberAt(row) == state.value, colors) {
          scope.launch { state.list.animateScrollToItem(row) }
        }
      }
    }
  }
}

/** The arrow keys turn the wheel by one row, like the picker in Android's own dialogs. */
private fun KeyEvent.rowsToTurn(): Int? =
  when (key) {
    Key.DirectionDown if type == KeyEventType.KeyDown -> 1
    Key.DirectionUp if type == KeyEventType.KeyDown -> -1
    else -> null
  }

@Composable
private fun WheelRow(number: Int, selected: Boolean, colors: PhaseColors, onClick: () -> Unit) {
  Box(
    Modifier.fillMaxWidth()
      .height(ROW_HEIGHT)
      // The whole wheel takes the focus of a keyboard.
      .focusProperties { canFocus = false }
      .clickable(interactionSource = null, indication = null, onClick = onClick)
      // The digits in the middle are taller than a row.
      .wrapContentHeight(unbounded = true),
    contentAlignment = Alignment.Center,
  ) {
    ScrollFieldDefaults.Item(
      index = number,
      selected = selected,
      colors =
        ScrollFieldDefaults.colors(
          containerColor = Color.Transparent,
          contentColor = colors.onContainer.copy(alpha = 0.6f),
          selectedContentColor = colors.onContainer,
        ),
    )
  }
}
