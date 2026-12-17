// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.states

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** The size of the spinner of an image that loads. */
private val SpinnerSize = 24.dp

/** The width of the line of that spinner. */
private val SpinnerStrokeWidth = 2.dp

/**
 * A spinner in the middle of the space of an image that loads.
 *
 * @param modifier Gives that space its size and background.
 * @param color The color of the spinner, to show on any background. The theme gives it when null.
 */
@Composable
fun ImageLoading(
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
  Box(modifier, contentAlignment = Alignment.Center) {
    CircularProgressIndicator(
        modifier = Modifier.size(SpinnerSize),
        color = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
        strokeWidth = SpinnerStrokeWidth,
    )
  }
}

/**
 * A warning in the middle of the space of an image that cannot be loaded.
 *
 * @param modifier Gives that space its size and background.
 * @param color The color of the warning, to show on any background. The theme gives it when null.
 */
@Composable
fun ImageFailure(
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
  Box(modifier, contentAlignment = Alignment.Center) {
    Icon(
        imageVector = Icons.Outlined.Warning,
        contentDescription = null,
        tint = color ?: MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
