// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.announcement

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.android.festivar.navigation.popBackStackWithNotice
import com.android.festivar.ui.announcement.details.AnnouncementDetailsNotice

/** Key, in the saved state of the details, of the notice the edit hands back once saved. */
internal const val ANNOUNCEMENT_DETAILS_NOTICE_KEY = "announcementDetailsNotice"

/**
 * Where the edit announcement screen can go: back to the details, whether the edit was saved or
 * not.
 *
 * @param navController The controller used to navigate.
 * @param backStackEntry The edit's own entry, the only one [onBack] and [onSaved] may pop.
 */
class EditAnnouncementNavigator(
    private val navController: NavHostController,
    private val backStackEntry: NavBackStackEntry,
) {
  // The arrow still takes taps during the exit transition, so only this entry may pop itself, and
  // only once.
  private val backToDetails: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) navController.popBackStack()
  }

  val onBack: () -> Unit = backToDetails

  /**
   * The details reload on resume, so they show the edit on return, and they say that it was saved.
   */
  val onSaved: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) {
      navController.popBackStackWithNotice(
          ANNOUNCEMENT_DETAILS_NOTICE_KEY,
          AnnouncementDetailsNotice.SAVED,
      )
    }
  }
}
