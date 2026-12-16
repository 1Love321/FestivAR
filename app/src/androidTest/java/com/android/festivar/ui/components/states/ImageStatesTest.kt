// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.states

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.festivar.ui.theme.AppTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val STATE = "imageState"

/** The size given to a state, so that it has room to be seen. */
private val StateSize = 48.dp

@RunWith(AndroidJUnit4::class)
class ImageStatesTest {
  @get:Rule val composeTestRule = createComposeRule()

  private val state
    get() = composeTestRule.onNodeWithTag(STATE)

  private fun setState(content: @Composable () -> Unit) {
    composeTestRule.setContent { AppTheme { content() } }
  }

  private fun redraw(draws: () -> Unit) {
    draws()
    composeTestRule.waitForIdle()
  }

  /** Whether at least one pixel of the node is drawn in exactly this color. */
  private fun SemanticsNodeInteraction.drawsColor(color: Color): Boolean =
      captureToImage().toPixelMap().buffer.any { it == color.toArgb() }

  /** Breaks if the loading state is not drawn in the color of the theme when it has no color. */
  @Test
  fun loading_withoutAColor_isDrawnInTheThemeColor() {
    var themeColor = Color.Unspecified
    setState {
      themeColor = MaterialTheme.colorScheme.onSurfaceVariant
      Box(Modifier.testTag(STATE)) { ImageLoading() }
    }

    assertTrue(state.drawsColor(themeColor))
  }

  /** Breaks if the loading state is not drawn in the color it is given. */
  @Test
  fun loading_withAColor_isDrawnInThatColor() {
    setState { ImageLoading(Modifier.size(StateSize).testTag(STATE), color = Color.Red) }

    assertTrue(state.drawsColor(Color.Red))
  }

  /** Breaks if the loading state ignores the modifier it is given. */
  @Test
  fun loading_withAModifier_hasItsSize() {
    setState { ImageLoading(Modifier.size(StateSize).testTag(STATE)) }

    state.assertWidthIsEqualTo(StateSize).assertHeightIsEqualTo(StateSize)
  }

  /** Breaks if the loading state keeps its old color when the color it is given changes. */
  @Test
  fun loading_whenItsColorChanges_isDrawnInTheNewColor() {
    var color by mutableStateOf(Color.Red)
    setState { ImageLoading(Modifier.size(StateSize).testTag(STATE), color = color) }

    redraw { color = Color.Blue }

    assertTrue(state.drawsColor(Color.Blue))
    assertFalse(state.drawsColor(Color.Red))
  }

  /**
   * Breaks if the loading state loses its color when its parent draws again with the same inputs.
   */
  @Test
  fun loading_whenItsParentDrawsAgain_keepsItsColor() {
    var draws by mutableIntStateOf(0)
    setState {
      draws.let { Box { ImageLoading(Modifier.size(StateSize).testTag(STATE), color = Color.Red) } }
    }

    redraw { draws++ }

    assertTrue(state.drawsColor(Color.Red))
  }

  /** Breaks if the failure state is not drawn in the color of the theme when it has no color. */
  @Test
  fun failure_withoutAColor_isDrawnInTheThemeColor() {
    var themeColor = Color.Unspecified
    setState {
      themeColor = MaterialTheme.colorScheme.onSurfaceVariant
      Box(Modifier.testTag(STATE)) { ImageFailure() }
    }

    assertTrue(state.drawsColor(themeColor))
  }

  /** Breaks if the failure state is not drawn in the color it is given. */
  @Test
  fun failure_withAColor_isDrawnInThatColor() {
    setState { ImageFailure(Modifier.size(StateSize).testTag(STATE), color = Color.Red) }

    assertTrue(state.drawsColor(Color.Red))
  }

  /** Breaks if the failure state ignores the modifier it is given. */
  @Test
  fun failure_withAModifier_hasItsSize() {
    setState { ImageFailure(Modifier.size(StateSize).testTag(STATE)) }

    state.assertWidthIsEqualTo(StateSize).assertHeightIsEqualTo(StateSize)
  }

  /** Breaks if the failure state keeps its old color when the color it is given changes. */
  @Test
  fun failure_whenItsColorChanges_isDrawnInTheNewColor() {
    var color by mutableStateOf(Color.Red)
    setState { ImageFailure(Modifier.size(StateSize).testTag(STATE), color = color) }

    redraw { color = Color.Blue }

    assertTrue(state.drawsColor(Color.Blue))
    assertFalse(state.drawsColor(Color.Red))
  }

  /**
   * Breaks if the failure state loses its color when its parent draws again with the same inputs.
   */
  @Test
  fun failure_whenItsParentDrawsAgain_keepsItsColor() {
    var draws by mutableIntStateOf(0)
    setState {
      draws.let { Box { ImageFailure(Modifier.size(StateSize).testTag(STATE), color = Color.Red) } }
    }

    redraw { draws++ }

    assertTrue(state.drawsColor(Color.Red))
  }
}
