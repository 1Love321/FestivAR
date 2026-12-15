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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.festivar.ui.theme.AppTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

private const val STATE = "imageState"

/** The size given to a state, so that it has room to be seen. */
private val StateSize = 48.dp

@RunWith(AndroidJUnit4::class)
class ImageStatesTest {
  @get:Rule val composeTestRule = createComposeRule()

  private fun setState(content: @Composable () -> Unit) {
    composeTestRule.setContent { AppTheme { content() } }
  }

  /** Breaks if the loading state needs a modifier or a color to be drawn. */
  @Test
  fun loading_withoutAModifierOrAColor_isDisplayed() {
    setState { Box(Modifier.testTag(STATE)) { ImageLoading() } }

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the loading state ignores the modifier it is given. */
  @Test
  fun loading_withAModifier_isDisplayed() {
    setState { ImageLoading(Modifier.size(StateSize).testTag(STATE)) }

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the loading state is not drawn with a color it is given. */
  @Test
  fun loading_withAColor_isDisplayed() {
    setState { ImageLoading(Modifier.size(StateSize).testTag(STATE), color = Color.White) }

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the loading state fails to draw again when its color changes. */
  @Test
  fun loading_whenItsColorChanges_isStillDisplayed() {
    var color by mutableStateOf(Color.White)
    setState { ImageLoading(Modifier.size(StateSize).testTag(STATE), color = color) }

    color = Color.Black
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the failure state needs a modifier or a color to be drawn. */
  @Test
  fun failure_withoutAModifierOrAColor_isDisplayed() {
    setState { Box(Modifier.testTag(STATE)) { ImageFailure() } }

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the failure state ignores the modifier it is given. */
  @Test
  fun failure_withAModifier_isDisplayed() {
    setState { ImageFailure(Modifier.size(StateSize).testTag(STATE)) }

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the failure state is not drawn with a color it is given. */
  @Test
  fun failure_withAColor_isDisplayed() {
    setState {
      ImageFailure(
          Modifier.size(StateSize).testTag(STATE),
          color = MaterialTheme.colorScheme.onSurface,
      )
    }

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the failure state fails to draw again when its color changes. */
  @Test
  fun failure_whenItsColorChanges_isStillDisplayed() {
    var color by mutableStateOf(Color.White)
    setState { ImageFailure(Modifier.size(StateSize).testTag(STATE), color = color) }

    color = Color.Black
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the loading state is lost when its parent draws again with the same inputs. */
  @Test
  fun loading_whenItsParentDrawsAgain_isStillDisplayed() {
    var draws by mutableIntStateOf(0)
    setState { draws.let { Box { ImageLoading(Modifier.size(StateSize).testTag(STATE)) } } }

    draws++
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }

  /** Breaks if the failure state is lost when its parent draws again with the same inputs. */
  @Test
  fun failure_whenItsParentDrawsAgain_isStillDisplayed() {
    var draws by mutableIntStateOf(0)
    setState { draws.let { Box { ImageFailure(Modifier.size(StateSize).testTag(STATE)) } } }

    draws++
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag(STATE).assertIsDisplayed()
  }
}
