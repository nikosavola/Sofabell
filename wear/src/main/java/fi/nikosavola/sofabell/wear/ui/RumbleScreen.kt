package fi.nikosavola.sofabell.wear.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.IconButton
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import fi.nikosavola.sofabell.core.R as CoreR
import fi.nikosavola.sofabell.cue.Rumble
import fi.nikosavola.sofabell.timer.Phase
import fi.nikosavola.sofabell.ui.icon
import fi.nikosavola.sofabell.ui.label
import fi.nikosavola.sofabell.wear.R

private val WAVE_HEIGHT = 22.dp

/** The vibration at the end of the set or the rest. A tap picks one and lets it be felt. */
@Composable
fun RumbleScreen(
  phase: Phase,
  picked: Rumble,
  hasSound: Boolean,
  showsDimmedTime: Boolean,
  onPick: (Rumble) -> Unit,
  onSoundChange: (Boolean) -> Unit,
  onDimmedTimeChange: (Boolean) -> Unit,
  onPrivacy: () -> Unit,
  onDone: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val colors = phase.watchColors
  val list = rememberTransformingLazyColumnState()
  val transformation = rememberTransformationSpec()
  ScreenScaffold(
    scrollState = list,
    edgeButton = {
      EdgeButton(
        onClick = onDone,
        buttonSize = EdgeButtonSize.Small,
        colors = ButtonDefaults.buttonColors(colors.fill, colors.onFill),
      ) {
        Icon(painterResource(CoreR.drawable.ic_check), stringResource(CoreR.string.done))
      }
    },
    modifier = modifier,
    contentPadding = PaddingValues(start = 14.dp, top = 10.dp, end = 14.dp),
    timeText = {},
  ) { padding ->
    TransformingLazyColumn(
      state = list,
      contentPadding = padding,
      verticalArrangement = Arrangement.spacedBy(6.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      item { Header(phase, Modifier.padding(bottom = 4.dp)) }
      items(Rumble.entries) { rumble ->
        val isPicked = rumble == picked
        val label = stringResource(rumble.label)
        Button(
          onClick = { onPick(rumble) },
          colors = pillColors(isPicked, colors),
          transformation = SurfaceTransformation(transformation),
          modifier =
            Modifier.fillMaxWidth().transformedHeight(this, transformation).semantics {
              contentDescription = label
              role = Role.RadioButton
              selected = isPicked
            },
        ) {
          val color = if (isPicked) colors.onFill else colors.onBlack
          if (rumble == Rumble.OFF) {
            PillIcon(R.drawable.ic_vibration_off, color)
          } else {
            RumbleWave(
              rumble,
              color,
              Modifier.fillMaxWidth().height(WAVE_HEIGHT).align(Alignment.CenterVertically),
            )
          }
        }
      }
      item {
        SwitchPill(
          hasSound,
          onSoundChange,
          R.string.sound,
          if (hasSound) R.drawable.ic_volume_up else R.drawable.ic_volume_off,
          colors,
          SurfaceTransformation(transformation),
          Modifier.transformedHeight(this, transformation).padding(top = 10.dp),
        )
      }
      item {
        SwitchPill(
          showsDimmedTime,
          onDimmedTimeChange,
          R.string.dimmed_time,
          if (showsDimmedTime) R.drawable.ic_dimmed_time else R.drawable.ic_dimmed_time_off,
          colors,
          SurfaceTransformation(transformation),
          Modifier.transformedHeight(this, transformation),
        )
      }
      item {
        IconButton(onPrivacy) {
          Icon(
            painterResource(CoreR.drawable.ic_privacy_tip),
            stringResource(CoreR.string.privacy),
            tint = quietColor,
          )
        }
      }
    }
  }
}

/** A setting for both timers. */
@Composable
private fun SwitchPill(
  isOn: Boolean,
  onChange: (Boolean) -> Unit,
  @StringRes label: Int,
  @DrawableRes icon: Int,
  colors: WatchColors,
  transformation: SurfaceTransformation,
  modifier: Modifier = Modifier,
) {
  val name = stringResource(label)
  Button(
    onClick = { onChange(!isOn) },
    colors = pillColors(isOn, colors),
    transformation = transformation,
    modifier =
      Modifier.fillMaxWidth().then(modifier).semantics {
        contentDescription = name
        role = Role.Switch
        toggleableState = ToggleableState(isOn)
      },
  ) {
    PillIcon(icon, if (isOn) colors.onFill else colors.onBlack)
  }
}

@Composable
private fun pillColors(isOn: Boolean, colors: WatchColors) =
  ButtonDefaults.buttonColors(
    containerColor = if (isOn) colors.fill else colors.onBlack.copy(alpha = 0.18f),
  )

@Composable
private fun PillIcon(icon: Int, color: Color) {
  Row(Modifier.fillMaxWidth(), Arrangement.Center) {
    Icon(painterResource(icon), contentDescription = null, Modifier.size(24.dp), tint = color)
  }
}

@Composable
private fun Header(phase: Phase, modifier: Modifier = Modifier) {
  val tint = phase.watchColors.onBlack
  Row(modifier, Arrangement.spacedBy(4.dp)) {
    Icon(painterResource(phase.icon), stringResource(phase.label), Modifier.size(24.dp), tint)
    Icon(painterResource(R.drawable.ic_vibration), null, Modifier.size(24.dp), tint)
  }
}
