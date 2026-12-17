// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
package com.android.festivar.navigation.announcement

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.android.festivar.model.datarepository.DataRepository
import com.android.festivar.navigation.AppScreens
import com.android.festivar.navigation.RequireSignedIn
import com.android.festivar.navigation.backStackNotice
import com.android.festivar.navigation.popBackStackWithNotice
import com.android.festivar.ui.announcement.create.CreateAnnouncementScreen
import com.android.festivar.ui.announcement.create.CreateAnnouncementViewModel
import com.android.festivar.ui.announcement.details.AnnouncementDetailsNotice
import com.android.festivar.ui.announcement.details.AnnouncementDetailsScreen
import com.android.festivar.ui.announcement.details.AnnouncementDetailsViewModel
import com.android.festivar.ui.announcement.edit.EditAnnouncementScreen
import com.android.festivar.ui.announcement.edit.EditAnnouncementViewModel
import com.android.festivar.ui.announcement.feed.AnnouncementFeedNotice
import com.android.festivar.ui.announcement.feed.AnnouncementFeedScreen
import com.android.festivar.ui.announcement.feed.AnnouncementFeedViewModel

/** Key, in the saved state of the feed, of the notice the screen in front of it hands back. */
private const val ANNOUNCEMENT_FEED_NOTICE_KEY = "announcementFeedNotice"

private const val EVENT_ID_REQUIRED = "eventId argument is required"

/**
 * Adds the destinations of the announcement feature: the feed, the details, the creation and the
 * edit.
 *
 * @param navController The controller the screens navigate with.
 * @param dataRepository Gives the signed-in user and the repositories of the view models.
 */
fun NavGraphBuilder.announcementGraph(
    navController: NavHostController,
    dataRepository: DataRepository,
) {
  composable(
      route = "${AppScreens.AnnouncementDetails.name}/{eventId}/{announcementId}",
      arguments =
          listOf(
              navArgument("eventId") { type = NavType.StringType },
              navArgument("announcementId") { type = NavType.StringType },
          ),
  ) { backStackEntry ->
    val (eventId, announcementId) =
        requireAnnouncementArguments(
            backStackEntry.arguments?.getString("eventId"),
            backStackEntry.arguments?.getString("announcementId"),
        )
    val navigator = AnnouncementDetailsNavigator(navController, backStackEntry)
    val notice =
        backStackNotice<AnnouncementDetailsNotice>(
            navController,
            backStackEntry,
            ANNOUNCEMENT_DETAILS_NOTICE_KEY,
        )
    RequireSignedIn(navController, dataRepository) { firebaseUser ->
      // Keyed by user: the view model knows whether the user may edit, so another sign-in needs a
      // new one.
      AnnouncementDetailsScreen(
          viewModel =
              viewModel(key = "$eventId:$announcementId:${firebaseUser.uid}") {
                AnnouncementDetailsViewModel(
                    eventId,
                    announcementId,
                    firebaseUser.uid,
                    dataRepository,
                )
              },
          onBack = navigator.onBack,
          onEdit = { navigator.onEdit(eventId, announcementId) },
          notice = notice.value,
          onNoticeDismissed = notice.dismiss,
      )
    }
  }
  // Reached through AppScreens.editAnnouncement(eventId, announcementId), from the details of an
  // announcement the user may edit.
  composable(
      route = "${AppScreens.EditAnnouncement.name}/{eventId}/{announcementId}",
      arguments =
          listOf(
              navArgument("eventId") { type = NavType.StringType },
              navArgument("announcementId") { type = NavType.StringType },
          ),
  ) { backStackEntry ->
    val (eventId, announcementId) =
        requireAnnouncementArguments(
            backStackEntry.arguments?.getString("eventId"),
            backStackEntry.arguments?.getString("announcementId"),
        )
    val navigator = EditAnnouncementNavigator(navController, backStackEntry)
    RequireSignedIn(navController, dataRepository) { firebaseUser ->
      // No key needed: the view model is scoped to this back stack entry, which has its own ids.
      EditAnnouncementScreen(
          viewModel =
              viewModel {
                EditAnnouncementViewModel(
                    eventId,
                    announcementId,
                    firebaseUser.uid,
                    dataRepository,
                )
              },
          onBack = navigator.onBack,
          onSaved = navigator.onSaved,
      )
    }
  }
  // Reached through AppScreens.createAnnouncement(eventId). The route carries the id of the event
  // the new announcement belongs to.
  composable(
      route = "${AppScreens.CreateAnnouncement.name}/{eventId}",
      arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
  ) { backStackEntry ->
    val eventId = requireEventId(backStackEntry)
    // Leaving through the back arrow goes back. The arrow still takes taps during the exit
    // transition, so only this entry may pop itself, and only once.
    val leave: () -> Unit = {
      if (navController.currentBackStackEntry == backStackEntry) navController.popBackStack()
    }
    // Publishing goes back the same way, and tells the feed behind.
    val published: () -> Unit = {
      if (navController.currentBackStackEntry == backStackEntry) {
        navController.popBackStackWithNotice(
            ANNOUNCEMENT_FEED_NOTICE_KEY,
            AnnouncementFeedNotice.PUBLISHED,
        )
      }
    }
    RequireSignedIn(navController, dataRepository) { firebaseUser ->
      // No key needed: the view model is scoped to this back stack entry, which has its own
      // eventId.
      CreateAnnouncementScreen(
          viewModel =
              viewModel { CreateAnnouncementViewModel(eventId, firebaseUser.uid, dataRepository) },
          onBack = leave,
          onPublished = published,
      )
    }
  }
  // Reached through AppScreens.announcementFeed(eventId). The route carries the id of the event
  // whose announcements are shown.
  composable(
      route = "${AppScreens.AnnouncementFeed.name}/{eventId}",
      arguments = listOf(navArgument("eventId") { type = NavType.StringType }),
  ) { backStackEntry ->
    val eventId = requireEventId(backStackEntry)
    val navigator = AnnouncementFeedNavigator(navController, backStackEntry)
    val notice =
        backStackNotice<AnnouncementFeedNotice>(
            navController,
            backStackEntry,
            ANNOUNCEMENT_FEED_NOTICE_KEY,
        )
    RequireSignedIn(navController, dataRepository) { firebaseUser ->
      AnnouncementFeedScreen(
          viewModel =
              viewModel { AnnouncementFeedViewModel(eventId, dataRepository, firebaseUser.uid) },
          onBack = navigator.onBack,
          onAddAnnouncement = { navigator.onAddAnnouncement(eventId) },
          onSelectAnnouncement = { announcement ->
            navigator.onSelectAnnouncement(eventId, announcement.announcementId)
          },
          notice = notice.value,
          onNoticeDismissed = notice.dismiss,
      )
    }
  }
}

/**
 * Checks that a route has an event id. A blank one is accepted.
 *
 * @param eventId The event id read from the route, or null when it has none.
 * @return The event id.
 * @throws IllegalArgumentException If [eventId] is null.
 */
internal fun requireEventId(eventId: String?): String =
    requireNotNull(eventId) { EVENT_ID_REQUIRED }

/**
 * Reads the event id in the route of a destination. A blank one is accepted.
 *
 * @param backStackEntry The entry of the destination.
 * @return The event id.
 * @throws IllegalArgumentException If the route has no event id.
 */
internal fun requireEventId(backStackEntry: NavBackStackEntry): String =
    requireEventId(backStackEntry.arguments?.getString("eventId"))

/**
 * Checks the ids in the route of a screen about one announcement, such as its details or its edit.
 *
 * @param eventId The event id read from the route, or null when it has none.
 * @param announcementId The announcement id read from the route, or null when it has none.
 * @return The event id and the announcement id.
 * @throws IllegalArgumentException If either id is missing or blank.
 */
internal fun requireAnnouncementArguments(
    eventId: String?,
    announcementId: String?,
): Pair<String, String> {
  val requiredEventId = requireEventId(eventId)
  val requiredAnnouncementId =
      requireNotNull(announcementId) { "announcementId argument is required" }
  require(requiredEventId.isNotBlank()) { "eventId must not be blank" }
  require(requiredAnnouncementId.isNotBlank()) { "announcementId must not be blank" }
  return requiredEventId to requiredAnnouncementId
}
