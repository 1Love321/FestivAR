// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** The corner radius of the button. */
private val ButtonCornerRadius = 12.dp

/** The vertical padding of the button content. */
private val ButtonVerticalPadding = 12.dp

/** The height of the button. */
private val ButtonHeight = 52.dp

/** The size of the loading spinner. */
private val LoadingIndicatorSize = 16.dp

/** The stroke width of the loading spinner. */
private val LoadingIndicatorStrokeWidth = 2.dp

/**
 * Shared primary action button with loading and disabled states.
 *
 * @param text The label of the button, replaced by a spinner while [isLoading].
 * @param onClick Called when the button is tapped.
 * @param modifier Applied to the button, e.g. to give it a test tag.
 * @param enabled Whether the button can be tapped. [isLoading] does not change it: the caller turns
 *   it off.
 * @param isLoading Whether the spinner is shown instead of the label.
 * @param loadingIndicatorModifier Applied to the spinner, e.g. to give it a test tag.
 * @param colors The container and content colours of the button in each state, the Material
 *   defaults when not given.
 * @param loadingIndicatorColor The colour of the spinner shown while [isLoading], `onPrimary` when
 *   not given.
 */
@Composable
fun FestivarPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    loadingIndicatorModifier: Modifier = Modifier,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    loadingIndicatorColor: Color = MaterialTheme.colorScheme.onPrimary,
) {
  Button(
      onClick = onClick,
      enabled = enabled,
      shape = RoundedCornerShape(ButtonCornerRadius),
      colors = colors,
      contentPadding = PaddingValues(vertical = ButtonVerticalPadding),
      modifier = modifier.fillMaxWidth().height(ButtonHeight),
  ) {
    if (isLoading) {
      CircularProgressIndicator(
          modifier = Modifier.size(LoadingIndicatorSize).then(loadingIndicatorModifier),
          color = loadingIndicatorColor,
          strokeWidth = LoadingIndicatorStrokeWidth,
      )
    } else {
      Text(
          text = text,
          textAlign = TextAlign.Center,
          style = MaterialTheme.typography.labelLarge,
      )
    }
  }
}
