// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Fable 5.1 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.navigation

import com.android.festivar.ui.components.layout.NavigationSubScreen
import com.android.festivar.ui.components.layout.NavigationTab

/**
 * What the bottom bar shows for one destination.
 *
 * @property selectedTab The tab that is highlighted.
 * @property subScreen The sub-screen the tab is nested under, or null on the start screen of the
 *   tab.
 */
data class BottomBarState(
    val selectedTab: NavigationTab,
    val subScreen: NavigationSubScreen? = null,
)

/**
 * Gives what the bottom bar shows on a destination.
 *
 * @param route The route pattern of the destination, as `NavDestination.route` gives it, e.g.
 *   "TaskDetails/{taskId}?from={from}"; null before the first destination.
 * @param from The name of the [TaskOrigin] in the arguments of the task details, null on the other
 *   screens. Only [TaskOrigin.MY_TASKS] selects My tasks; anything else selects Events.
 * @return The state of the bar, or null when the screen shows no bar (forms, maps, AR,
 *   announcements, the chats of an event, authentication, unknown routes).
 */
fun bottomBarStateFor(route: String?, from: String?): BottomBarState? {
  val name = route?.substringBefore('/')?.substringBefore('?')
  return when (AppScreens.entries.firstOrNull { it.name == name }) {
    AppScreens.EventsOverview -> BottomBarState(NavigationTab.EVENTS)
    AppScreens.EventDetails ->
        BottomBarState(NavigationTab.EVENTS, NavigationSubScreen.EVENT_DETAILS)
    AppScreens.TaskOverview -> BottomBarState(NavigationTab.EVENTS, NavigationSubScreen.EVENT_TASKS)
    AppScreens.TaskDetails ->
        BottomBarState(
            if (from == TaskOrigin.MY_TASKS.name) NavigationTab.MY_TASKS else NavigationTab.EVENTS,
            NavigationSubScreen.TASK_DETAILS,
        )
    AppScreens.MyTasks -> BottomBarState(NavigationTab.MY_TASKS)
    AppScreens.MyChats -> BottomBarState(NavigationTab.MY_CHATS)
    AppScreens.Profile -> BottomBarState(NavigationTab.PROFILE)
    // Forms, authentication and any screen not listed above show no bar.
    else -> null
  }
}
