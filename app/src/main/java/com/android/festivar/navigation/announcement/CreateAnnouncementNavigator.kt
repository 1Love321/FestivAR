// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.announcement

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.android.festivar.navigation.popBackStackWithNotice
import com.android.festivar.ui.announcement.feed.AnnouncementFeedNotice

/** Key, in the saved state of the feed, of the notice the screen in front of it hands back. */
internal const val ANNOUNCEMENT_FEED_NOTICE_KEY = "announcementFeedNotice"

/**
 * Where the create announcement screen can go: back to the feed, whether the announcement was
 * published or not.
 *
 * @param navController The controller used to navigate.
 * @param backStackEntry The form's own entry, the only one [onBack] and [onPublished] may pop.
 */
class CreateAnnouncementNavigator(
    private val navController: NavHostController,
    private val backStackEntry: NavBackStackEntry,
) {
  // Leaving through the back arrow goes back. The arrow still takes taps during the exit
  // transition, so only this entry may pop itself, and only once.
  val onBack: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) navController.popBackStack()
  }

  /** Publishing goes back the same way, and tells the feed behind. */
  val onPublished: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) {
      navController.popBackStackWithNotice(
          ANNOUNCEMENT_FEED_NOTICE_KEY,
          AnnouncementFeedNotice.PUBLISHED,
      )
    }
  }
}
