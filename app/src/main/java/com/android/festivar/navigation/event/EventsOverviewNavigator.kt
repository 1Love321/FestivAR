// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation.event

import androidx.navigation.NavHostController
import com.android.festivar.model.event.Event
import com.android.festivar.navigation.AppScreens

/**
 * Where the Events overview can go: the details of an event, or the screens that join or create
 * one.
 *
 * @param navController The controller that moves between the screens.
 */
class EventsOverviewNavigator(private val navController: NavHostController) {
  val onSelectEvent: (Event) -> Unit = { event ->
    navController.navigate(AppScreens.eventDetails(event.eventId)) { launchSingleTop = true }
  }

  val onJoinEvent: () -> Unit = {
    navController.navigate(AppScreens.JoinEvent.name) { launchSingleTop = true }
  }

  val onAddEvent: () -> Unit = {
    navController.navigate(AppScreens.CreateEvent.name) { launchSingleTop = true }
  }
}
