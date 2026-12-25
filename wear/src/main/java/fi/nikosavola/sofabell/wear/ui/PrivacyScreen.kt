package fi.nikosavola.sofabell.wear.ui

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.Text
import fi.nikosavola.sofabell.wear.R

/** In words, because Google Play wants the policy in the app and a watch often has no browser. */
@Composable
fun PrivacyScreen(modifier: Modifier = Modifier) {
  val list = rememberTransformingLazyColumnState()
  ScreenScaffold(
    list,
    modifier,
    contentPadding = PaddingValues(horizontal = 26.dp, vertical = 44.dp),
  ) { padding ->
    TransformingLazyColumn(state = list, contentPadding = padding) {
      item {
        Text(
          stringResource(R.string.privacy_text),
          Modifier.fillMaxWidth(),
          textAlign = TextAlign.Center,
          style = MaterialTheme.typography.bodyMedium,
        )
      }
    }
  }
}
