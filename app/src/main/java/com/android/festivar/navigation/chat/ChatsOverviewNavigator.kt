// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
package com.android.festivar.navigation.chat

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.android.festivar.navigation.AppScreens

/**
 * Navigation out of the chats overview.
 *
 * @param navController The navigation controller.
 * @param backStackEntry The overview's own entry. Nothing happens once it is no longer the current
 *   one.
 * @param eventId The identifier of the event whose chats are shown.
 */
class ChatsOverviewNavigator(
    private val navController: NavHostController,
    private val backStackEntry: NavBackStackEntry,
    private val eventId: String,
) {
  /**
   * Goes back from the overview. The arrow still takes taps during the exit transition, so only
   * this entry may pop itself, and only once.
   */
  val onBack: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) navController.popBackStack()
  }

  /**
   * Opens chat creation for the event with the given identifier, only while this overview is the
   * current destination.
   */
  val onCreateChat: (String) -> Unit = { eventId ->
    if (navController.currentBackStackEntry == backStackEntry) {
      navController.navigate(AppScreens.createChat(eventId))
    }
  }

  /**
   * Opens the chat with the given identifier, only while this overview is the current destination.
   */
  val onSelectChat: (String) -> Unit = { chatId ->
    if (navController.currentBackStackEntry == backStackEntry) {
      navController.navigate(AppScreens.chat(eventId, chatId))
    }
  }
}
