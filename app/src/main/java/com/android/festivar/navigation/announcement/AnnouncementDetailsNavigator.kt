// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.announcement

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.android.festivar.navigation.AppScreens

/**
 * Where the announcement details can go: back to what opened them, or to the edit.
 *
 * @param navController The controller used to navigate.
 * @param backStackEntry The details' own entry. Going back and opening the edit act only while it
 *   is the current one, since taps still arrive during the exit transition.
 */
class AnnouncementDetailsNavigator(
    private val navController: NavHostController,
    private val backStackEntry: NavBackStackEntry,
) {
  /** Runs [action] only while this entry is the current destination. */
  private fun whileCurrent(action: () -> Unit) {
    if (navController.currentBackStackEntry == backStackEntry) action()
  }

  /** Pops the details, once even if the arrow is tapped twice. */
  val onBack: () -> Unit = { whileCurrent { navController.popBackStack() } }

  /**
   * Opens the edit of the announcement, once even if the edit button is tapped twice: the edit is
   * then the current entry.
   */
  val onEdit: (eventId: String, announcementId: String) -> Unit = { eventId, announcementId ->
    whileCurrent { navController.navigate(AppScreens.editAnnouncement(eventId, announcementId)) }
  }
}
