// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.announcement

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.android.festivar.navigation.AppScreens
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Test

class AnnouncementDetailsNavigatorTest {
  private val navController = mockk<NavHostController>(relaxed = true)
  private val entry = mockk<NavBackStackEntry>()
  private val navigator = AnnouncementDetailsNavigator(navController, entry)

  /** Breaks if back from the announcement details does not pop them while they are on top. */
  @Test
  fun backClickPopsBackStack() {
    every { navController.currentBackStackEntry } returns entry

    navigator.onBack()

    verify { navController.popBackStack() }
  }

  /**
   * Breaks if back or edit still act once the details are no longer on top: a tap during the exit
   * transition then pops the screen behind too, and a second tap on edit opens the edit twice.
   */
  @Test
  fun backAndEditDoNothingOnceTheDetailsAreNoLongerOnTop() {
    every { navController.currentBackStackEntry } returns mockk()

    navigator.onBack()
    navigator.onEdit("event-123", "announcement-456")

    verify(exactly = 0) { navController.popBackStack() }
    verify(exactly = 0) { navController.navigate(any<String>()) }
  }

  /** Breaks if the details route does not hold the event id then the announcement id. */
  @Test
  fun detailsRouteIncludesEventAndAnnouncementIds() {
    assertEquals(
        "AnnouncementDetails/event-123/announcement-456",
        AppScreens.announcementDetails("event-123", "announcement-456"),
    )
  }

  /**
   * Breaks if edit opens another route than the edit of this announcement of this event (for
   * example with the two ids swapped).
   */
  @Test
  fun editOpensTheEditOfTheAnnouncement() {
    every { navController.currentBackStackEntry } returns entry

    navigator.onEdit("event-123", "announcement-456")

    verify { navController.navigate("EditAnnouncement/event-123/announcement-456") }
  }
}
