// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.announcement

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Test

class CreateAnnouncementNavigatorTest {
  private val navController = mockk<NavHostController>(relaxed = true)
  private val backStackEntry = mockk<NavBackStackEntry>()
  private val navigator = CreateAnnouncementNavigator(navController, backStackEntry)

  /** Breaks if back or a published announcement does not pop the form back to the feed. */
  @Test
  fun backAndPublishPopTheFormWhenItIsOnTop() {
    every { navController.currentBackStackEntry } returns backStackEntry

    navigator.onBack()
    navigator.onPublished()

    verify(exactly = 2) { navController.popBackStack() }
  }

  /**
   * Breaks if a tap or a publish during the exit transition, when the form is no longer on top,
   * pops the feed too.
   */
  @Test
  fun backAndPublishDoNothingOnceTheFormIsNoLongerOnTop() {
    every { navController.currentBackStackEntry } returns mockk()

    navigator.onBack()
    navigator.onPublished()

    verify(exactly = 0) { navController.popBackStack() }
  }
}
