// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.layout

import androidx.compose.material3.IconButtonDefaults
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.android.festivar.ui.theme.AppTheme
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FestivarBackButtonTest {
  @get:Rule val composeTestRule = createComposeRule()

  /**
   * Breaks if the back button drops the colours it is given, so the disc behind the arrow
   * disappears.
   */
  @Test
  fun givenColoursAreDrawnBehindTheArrow() {
    composeTestRule.setContent {
      AppTheme {
        FestivarBackButton(
            onBack = {},
            contentDescription = "Back",
            modifier = Modifier.testTag("backButton"),
            colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Red),
        )
      }
    }

    val image = composeTestRule.onNodeWithTag("backButton").captureToImage().toPixelMap()
    val actual = image[image.width / 2, image.height / 5].convert(ColorSpaces.Srgb)
    val gap = maxOf(abs(1f - actual.red), abs(actual.green), abs(actual.blue))
    assertTrue("Expected red but was $actual", gap < 0.03f)
  }
}
