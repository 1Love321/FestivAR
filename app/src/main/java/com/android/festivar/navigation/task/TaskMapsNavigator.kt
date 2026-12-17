// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.task

import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController

/**
 * Where the full-screen maps of a task, its map and its position screen, can go: back to where they
 * were opened from.
 *
 * @param navController The controller of the app's navigation.
 * @param backStackEntry The entry of the map itself, the only one [onBack] may pop.
 */
class TaskMapsNavigator(
    private val navController: NavHostController,
    private val backStackEntry: NavBackStackEntry,
) {
  // The map stays on screen while it leaves: a second tap must not close the details too.
  val onBack: () -> Unit = {
    if (navController.currentBackStackEntry == backStackEntry) navController.popBackStack()
  }
}
