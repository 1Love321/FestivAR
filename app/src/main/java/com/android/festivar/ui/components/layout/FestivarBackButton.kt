// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
package com.android.festivar.ui.components.layout

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Shared back button for screens that keep a top-back action.
 *
 * @param onBack Called when the button is tapped.
 * @param contentDescription What a screen reader says for the button.
 * @param modifier Applied to the button, e.g. to give it a test tag.
 * @param enabled Whether the button can be tapped.
 * @param colors The container and content colours of the button, the Material defaults when not
 *   given. Pass a container colour to draw a disc behind the arrow.
 */
@Composable
fun FestivarBackButton(
    onBack: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
) {
  IconButton(onClick = onBack, modifier = modifier, enabled = enabled, colors = colors) {
    Icon(
        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = contentDescription,
    )
  }
}
