// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** The helper that hands a notice to the screen behind a form, and the screen that reads it. */
@RunWith(AndroidJUnit4::class)
@Config(qualifiers = "en-rUS-w412dp-h915dp")
class BackStackNoticeTest {
  @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

  private lateinit var navController: NavHostController

  private fun showGraph(restoration: StateRestorationTester? = null) {
    val content: @androidx.compose.runtime.Composable () -> Unit = {
      val controller = rememberNavController()
      navController = controller
      NavHost(navController = controller, startDestination = "behind") {
        composable("behind") { entry ->
          val notice = backStackNotice<String>(controller, entry, KEY)
          Text(notice.value ?: NO_NOTICE)
        }
        composable("front") { Text("front") }
      }
    }
    if (restoration != null) restoration.setContent(content)
    else composeTestRule.setContent(content)
  }

  private fun openFrontThenGoBackWithNotice() {
    composeTestRule.runOnIdle { navController.navigate("front") }
    composeTestRule.waitForIdle()
    composeTestRule.runOnIdle { navController.popBackStackWithNotice(KEY, NOTICE) }
    composeTestRule.waitForIdle()
  }

  /**
   * Breaks if a notice left undismissed is still shown when the user comes back from another
   * screen.
   */
  @Test
  fun aNoticeIsForgottenOnceAnotherScreenIsInFront() {
    showGraph()
    openFrontThenGoBackWithNotice()
    composeTestRule.onNodeWithText(NOTICE).assertIsDisplayed()

    composeTestRule.runOnIdle { navController.navigate("front") }
    composeTestRule.waitForIdle()
    composeTestRule.runOnIdle { navController.popBackStack() }
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText(NO_NOTICE).assertIsDisplayed()
  }

  /**
   * Breaks if a notice is forgotten when its screen is disposed while still the current entry, as
   * on a rotation.
   */
  @Test
  fun aNoticeIsKeptWhenItsScreenIsRebuiltWhileOnTop() {
    val restoration = StateRestorationTester(composeTestRule)
    showGraph(restoration)
    openFrontThenGoBackWithNotice()
    composeTestRule.onNodeWithText(NOTICE).assertIsDisplayed()

    restoration.emulateSavedInstanceStateRestore()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText(NOTICE).assertIsDisplayed()
  }

  /** Breaks if a pop that did not happen still hands the notice to the entry on top. */
  @Test
  fun nothingIsHandedWhenNothingWasPopped() {
    val handle = SavedStateHandle()
    val top = mockk<NavBackStackEntry> { every { savedStateHandle } returns handle }
    val controller =
        mockk<NavHostController> {
          every { popBackStack() } returns false
          every { currentBackStackEntry } returns top
        }

    controller.popBackStackWithNotice(KEY, NOTICE)

    assertFalse(handle.contains(KEY))
  }

  /** Breaks if a pop that leaves no entry behind crashes instead of handing nothing. */
  @Test
  fun aPopThatEmptiesTheBackStackHandsNothing() {
    val controller =
        mockk<NavHostController> {
          every { popBackStack() } returns true
          every { currentBackStackEntry } returns null
        }

    controller.popBackStackWithNotice(KEY, NOTICE)

    verify { controller.currentBackStackEntry }
  }

  private companion object {
    const val KEY = "testNotice"
    const val NOTICE = "Saved."
    const val NO_NOTICE = "no notice"
  }
}
