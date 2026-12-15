// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController

/**
 * Pops the top entry, then hands [notice] to the entry now on top, under [key] in its saved state.
 * Nothing is handed when nothing was popped.
 */
internal fun NavHostController.popBackStackWithNotice(key: String, notice: Any) {
  if (popBackStack()) currentBackStackEntry?.savedStateHandle?.set(key, notice)
}

/** A notice handed to a destination, and how to forget it. */
internal class BackStackNotice<T>(val value: T?, val dismiss: () -> Unit)

/**
 * The notice handed to [backStackEntry] under [key]. Forgotten once dismissed or once another
 * screen is in front; a rotation keeps it.
 */
@Composable
internal fun <T> backStackNotice(
    navController: NavHostController,
    backStackEntry: NavBackStackEntry,
    key: String,
): BackStackNotice<T> {
  val savedState = backStackEntry.savedStateHandle
  val notice by savedState.getStateFlow<T?>(key, null).collectAsState()
  // Forgotten once another screen is in front, so the notice is not there again on the way back.
  // A rotation disposes this too, but the entry is then still the current one and keeps it.
  DisposableEffect(backStackEntry) {
    onDispose {
      if (navController.currentBackStackEntry != backStackEntry) {
        savedState[key] = null
      }
    }
  }
  return BackStackNotice(notice) { savedState[key] = null }
}
