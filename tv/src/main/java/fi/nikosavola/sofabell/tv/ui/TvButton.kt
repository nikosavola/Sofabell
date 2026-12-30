package fi.nikosavola.sofabell.tv.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fi.nikosavola.sofabell.ui.ScreenColors

private const val FOCUSED_SCALE = 1.06f

/** Swaps its colours and grows while the remote is on it, to be seen from across the room. */
@Composable
internal fun TvButton(
  resting: ScreenColors,
  focused: ScreenColors,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  onClickLabel: String? = null,
  content: @Composable BoxScope.(isFocused: Boolean) -> Unit,
) {
  val interactions = remember { MutableInteractionSource() }
  val isFocused by interactions.collectIsFocusedAsState()
  val colors = if (isFocused) focused else resting
  val motion = MaterialTheme.motionScheme
  val scale by animateFloatAsState(if (isFocused) FOCUSED_SCALE else 1f, motion.fastSpatialSpec())
  val background by animateColorAsState(colors.background, motion.fastEffectsSpec())
  CompositionLocalProvider(LocalContentColor provides colors.content) {
    Box(
      modifier
        .fillMaxHeight()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(MaterialTheme.shapes.extraLargeIncreased)
        .drawBehind { drawRect(background) }
        .clickable(
          interactionSource = interactions,
          indication = null,
          onClickLabel = onClickLabel,
          role = Role.Button,
          onClick = onClick,
        ),
      Alignment.Center,
    ) {
      content(isFocused)
    }
  }
}

@Composable
internal fun TvIconButton(
  @DrawableRes icon: Int,
  @StringRes label: Int,
  resting: ScreenColors,
  focused: ScreenColors,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  iconSize: Dp = 56.dp,
) {
  TvButton(resting, focused, onClick, modifier) {
    Icon(painterResource(icon), stringResource(label), Modifier.size(iconSize))
  }
}
