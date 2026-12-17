// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.chat

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.android.festivar.navigation.AppScreens

/**
 * Navigation out of chat details.
 *
 * @param navController The navigation controller.
 * @param backStackEntry The chat details entry. Nothing happens once it is no longer the current
 *   one.
 * @param eventId The identifier of the event containing the chat.
 */
class ChatDetailsNavigator(
    private val navController: NavHostController,
    private val backStackEntry: NavBackStackEntry,
    private val eventId: String,
) {
  /** Goes back from chat details, only while it is the current destination. */
  val onBack: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) {
      navController.popBackStack()
    }
  }

  /**
   * Opens the edit screen of the chat with the given identifier (part of #954), only while chat
   * details is current.
   */
  val onEditChat: (String) -> Unit = { chatId ->
    if (navController.currentBackStackEntry == backStackEntry) {
      navController.navigate(AppScreens.editChat(chatId)) { launchSingleTop = true }
    }
  }

  /**
   * Returns to the event-specific chats overview once the chat is deleted, only while chat details
   * is current.
   */
  val onChatDeleted: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) {
      navController.popBackStack(AppScreens.chatsOverview(eventId), inclusive = false)
    }
  }
}
