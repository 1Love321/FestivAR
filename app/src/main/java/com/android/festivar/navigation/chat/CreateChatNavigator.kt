// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.chat

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import com.android.festivar.navigation.popBackStackWithNotice
import com.android.festivar.ui.chat.overview.ChatsOverviewNotice

/** Key, in the saved state of the chats overview, of the notice the form hands back once done. */
internal const val CHATS_OVERVIEW_NOTICE_KEY = "chatsOverviewNotice"

/**
 * Navigation out of a create-chat screen.
 *
 * @param navController The navigation controller.
 * @param backStackEntry The entry of the create-chat screen, the only one that may be popped.
 */
class CreateChatNavigator(
    private val navController: NavHostController,
    private val backStackEntry: NavBackStackEntry,
) {
  /** Pops this screen only while it is the current destination. */
  val onBack: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) navController.popBackStack()
  }

  /** Returns to the previous screen after chat creation, which says that the chat was created. */
  val onChatCreated: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) {
      navController.popBackStackWithNotice(
          CHATS_OVERVIEW_NOTICE_KEY,
          ChatsOverviewNotice.CHAT_CREATED,
      )
    }
  }
}
