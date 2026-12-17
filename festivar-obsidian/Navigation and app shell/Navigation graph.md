---
co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
tags: [festivar, navigation-and-app-shell]
area: Navigation and app shell
---
<!-- Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Navigation graph

The app uses Navigation Compose with string routes. There is one `NavHost`, in the private `FestivARContent` that `FestivAR` draws, and one flat graph: the six feature "graphs" are `NavGraphBuilder` extension functions that add `composable` destinations directly to the root graph, not nested `navigation { }` graphs. Route names come from the enum `AppScreens`, and each screen gets its navigation callbacks from a small `*Navigator` class that wraps the `NavHostController`.

## `AppScreens`

`AppScreens` is an enum with 29 entries: `Login`, `ForgotPassword`, `SignUp`, `TaskOverview`, `EventsOverview`, `Profile`, `JoinEvent`, `EventDetails`, `EditEvent`, `EventMap`, `EventLocation`, `CreateEvent`, `CreateTask`, `CreateAnnouncement`, `AnnouncementDetails`, `EditAnnouncement`, `AnnouncementFeed`, `TaskDetails`, `EditTask`, `TaskMap`, `TaskLocation`, `MyTasks`, `ChatsOverview`, `Chat`, `CreateChat`, `EditChat`, `ChatDetails`, `MyChats`, `Ar`.

- A route without arguments is the entry's `name` (for example `"Login"`).
- A route with arguments is built by a function of the companion object, for example `AppScreens.eventDetails(eventId)` returns `"EventDetails/$eventId"`. The route pattern with placeholders is written again in the feature graph (`"${AppScreens.EventDetails.name}/{eventId}"`).
- `AppScreens.taskDetails(taskId, from = TaskOrigin.EVENT)` returns `"TaskDetails/$taskId?from=${from.name}"`. `TaskOrigin` (`EVENT`, `MY_TASKS`) says where the details were opened from and is read only by the bottom bar (see [[Bottom bar]]).
- `AppScreens.ar(eventId, title)` returns `"Ar/$eventId?title=<encoded title>"`. The title is encoded with `URLEncoder.encode(title, "UTF-8")` and each `+` is replaced by `%20`.
- All 29 entries have a destination with a real screen.

## How the graphs are registered

```
NavHost(navController, startDestination, Modifier.padding(padding)) {
  authGraph(navController, credentialManager, dataRepository)
  eventGraph(navController, dataRepository)
  taskGraph(navController, dataRepository, voiceNoteServices)
  announcementGraph(navController, dataRepository)
  chatGraph(navController, dataRepository, voiceNoteServices)
  profileGraph(navController, dataRepository)
}
```

Each function lives in `navigation/<feature>/<Feature>NavGraph.kt`. `taskGraph` and `chatGraph` declare their third parameter as `voiceNoteServices: () -> VoiceNoteServices? = { null }`; `FestivAR` always passes its own factory. Inside a destination the pattern is mostly the same:

1. Read and validate the route arguments from `backStackEntry.arguments`.
2. Create the `*Navigator` for the screen. `Chat` has no navigator class: its callbacks are lambdas written in the graph.
3. Wrap the screen in `RequireSignedIn(navController, dataRepository) { firebaseUser -> ... }` (not in `authGraph`); see [[App startup]].
4. Create the ViewModel with `viewModel { SomeViewModel(..., dataRepository) }`, passing the `DataRepository` and the `firebaseUser.uid`. This is the only way ViewModels receive the [[Data repository]]. The three ViewModels of `authGraph` receive only the `DataRepository`, and the `Ar` destination creates no ViewModel itself: it passes the `eventId`, the user id and the `DataRepository` to `ArRoute`, whose default arguments create them. `TaskDetailsViewModel` and `ChatViewModel` also receive `voiceNoteServices()`. `EventsOverviewViewModel` and `CreateEventViewModel` also receive `isAnonymous = { dataRepository.authRepository.currentUser?.isAnonymous == true }`.
5. Call the screen composable with the ViewModel and the navigator's callbacks.

ViewModels are scoped to their back stack entry. Some destinations also pass a `key` that contains the user id (`EventDetails`, `EventMap`, `EventLocation`, `TaskOverview`, `TaskDetails`, `TaskLocation`, `MyTasks`, `MyChats`, `AnnouncementDetails`, `ChatDetails`, `CreateChat`, `EditChat`), so that a different signed-in user gets a new ViewModel. The key of `TaskMap` is the `taskId` only. The key of the three event destinations is `"$eventId:$uid"`, built by `eventScreenKey(eventId, uid)` in `EventNavGraph.kt`.

No destination declares a deep link.

## Route table

All arguments are `NavType.StringType`. "Gate" says whether the destination is wrapped in `RequireSignedIn`.

| Route pattern | Arguments | Screen (ViewModel) | Graph | Gate | Who navigates there |
|---|---|---|---|---|---|
| `Login` | none | `LoginScreen` (`LoginViewModel`) | `authGraph` | no | Start destination when nobody is signed in; `RequireSignedIn` when the user becomes null (with the unexpected sign-out flag in its saved state, see [[Signed-in gate]]); `ProfileNavigator.onSignedOut`; `TaskDetailsNavigator.onSignedOut`; pops back from `SignUp` and `ForgotPassword` |
| `SignUp` | none | `SignUpScreen` (`SignUpViewModel`) | `authGraph` | no | `LoginNavigator.onSignUpClick` |
| `ForgotPassword` | none | `ForgotPasswordScreen` (`ForgotPasswordViewModel`) | `authGraph` | no | `LoginNavigator.onForgotPasswordClick` |
| `EventsOverview` | none | `EventsOverviewScreen` (`EventsOverviewViewModel`) | `eventGraph` | yes | Start destination when signed in; `LoginNavigator.onSignedIn`; `SignUpNavigator.onSignUpSuccess`; Events tab (`BottomBarNavigator`). The graph reads `EVENTS_OVERVIEW_NOTICE_KEY` from this entry's saved state as a flow and passes it to the screen as `notice`; `onNoticeDismissed` sets it back to null, as does leaving the overview for another screen, while a rotation keeps it |
| `CreateEvent` | none | `CreateEventScreen` (`CreateEventViewModel`) | `eventGraph` | yes | `EventsOverviewNavigator.onAddEvent` |
| `JoinEvent` | none | `JoinEventScreen` (`JoinEventViewModel`) | `eventGraph` | yes | `EventsOverviewNavigator.onJoinEvent` |
| `EventDetails/{eventId}` | `eventId` | `EventDetailsScreen` (`EventDetailsViewModel`) | `eventGraph` | yes | `EventsOverviewNavigator.onSelectEvent`; `JoinEventNavigator.onOpenEvent`; `CreateEventNavigator.onCreated` |
| `EditEvent/{eventId}` | `eventId` | `EditEventScreen` (`EditEventViewModel`) | `eventGraph` | yes | `EventDetailsNavigator.onEdit` |
| `EventMap/{eventId}` | `eventId` | `EventMapScreen` (`EventMapViewModel`) | `eventGraph` | yes | `EventDetailsNavigator.onMapClicked` |
| `EventLocation/{eventId}` | `eventId` | `EventLocationScreen` (`EventLocationViewModel`) | `eventGraph` | yes | `EventDetailsNavigator.onSetPositionClicked` |
| `Ar/{eventId}?title={title}` | `eventId`; `title`, default `""` | `ArRoute` (no ViewModel created in the graph) | `eventGraph` | yes | `EventDetailsNavigator.onArClicked` |
| `TaskOverview/{eventId}` | `eventId` | `TaskOverviewScreen` (`TaskOverviewViewModel`) | `taskGraph` | yes | `EventDetailsNavigator.onTasksButtonClicked` |
| `CreateTask/{eventId}` | `eventId` | `CreateTaskScreen` (`CreateTaskViewModel`) | `taskGraph` | yes | `TaskOverviewNavigator.onAddTask` |
| `TaskDetails/{taskId}?from={from}` | `taskId`; `from`, default `TaskOrigin.EVENT.name` | `TaskDetailsScreen` (`TaskDetailsViewModel`) | `taskGraph` | yes | `TaskOverviewNavigator.onOpenTask` (default `from`); `CreateTaskNavigator.onTaskCreated` (default `from`); `EventMapsNavigator.onOpenTask` (default `from`); `MyTasksNavigator.onOpenTask` (`from=MY_TASKS`). The graph reads `TASK_SAVED_KEY` from this entry's saved state as a flow and passes it to the screen as `taskSaved`; `onTaskSavedShown` sets it back to false as the notice starts, so the activity being recreated or a return to the details does not show it again |
| `EditTask/{taskId}` | `taskId` | `EditTaskScreen` (`EditTaskViewModel`) | `taskGraph` | yes | `TaskDetailsNavigator.onEdit` |
| `TaskMap/{taskId}` | `taskId` | `TaskMapScreen` (`TaskMapViewModel`) | `taskGraph` | yes | `TaskDetailsNavigator.onMapClicked` |
| `TaskLocation/{taskId}` | `taskId` | `TaskLocationScreen` (`TaskLocationViewModel`) | `taskGraph` | yes | `TaskDetailsNavigator.onPinLocation` ("Pin it") |
| `MyTasks` | none | `MyTasksScreen` (`MyTasksViewModel`) | `taskGraph` | yes | My tasks tab (`BottomBarNavigator`) |
| `AnnouncementFeed/{eventId}` | `eventId` | `AnnouncementFeedScreen` (`AnnouncementFeedViewModel`) | `announcementGraph` | yes | `EventDetailsNavigator.onAnnouncementsClicked`. Reads the publish notice (`backStackNotice<AnnouncementFeedNotice>`) |
| `CreateAnnouncement/{eventId}` | `eventId` | `CreateAnnouncementScreen` (`CreateAnnouncementViewModel`) | `announcementGraph` | yes | `AnnouncementFeedNavigator.onAddAnnouncement`. `CreateAnnouncementNavigator.onPublished` hands `AnnouncementFeedNotice.PUBLISHED` to the feed |
| `AnnouncementDetails/{eventId}/{announcementId}` | `eventId`, `announcementId` | `AnnouncementDetailsScreen` (`AnnouncementDetailsViewModel`) | `announcementGraph` | yes | `AnnouncementFeedNavigator.onSelectAnnouncement`. Reads the saved notice (`backStackNotice<AnnouncementDetailsNotice>`) |
| `EditAnnouncement/{eventId}/{announcementId}` | `eventId`, `announcementId` | `EditAnnouncementScreen` (`EditAnnouncementViewModel`) | `announcementGraph` | yes | `AnnouncementDetailsNavigator.onEdit` |
| `ChatsOverview/{eventId}` | `eventId` | `ChatsOverviewScreen` (`ChatsOverviewViewModel`; reads the `chatsOverviewNotice` notice with `backStackNotice`) | `chatGraph` | yes | `EventDetailsNavigator.onChatsClicked`; `MyChatsNavigator.onSelectEvent` |
| `Chat/{eventId}/{chatId}` | `eventId`, `chatId` | `ChatScreen` (`ChatViewModel`) | `chatGraph` | yes | `ChatsOverviewNavigator.onSelectChat` |
| `ChatDetails/{eventId}/{chatId}` | `eventId`, `chatId` | `ChatDetailsScreen` (`ChatDetailsViewModel`) | `chatGraph` | yes | the `onOpenChatDetails` lambda of the `Chat` destination |
| `EditChat/{chatId}` | `chatId` | `EditChatScreen` (`EditChatViewModel`) | `chatGraph` | yes | `ChatDetailsNavigator.onEditChat` |
| `CreateChat/{eventId}` | `eventId` | `CreateChatScreen` (`CreateChatViewModel`) | `chatGraph` | yes | `ChatsOverviewNavigator.onCreateChat` |
| `MyChats` | none | `MyChatsScreen` (`MyChatsViewModel`) | `chatGraph` | yes | My chats tab (`BottomBarNavigator`) |
| `Profile` | none | `ProfileScreen` (`ProfileViewModel`) | `profileGraph` | yes | Profile tab (`BottomBarNavigator`) |

`SettingsActivity` is not a route: `ProfileNavigator.onSettingsClick` starts it with an `Intent`.

## Argument validation

The checks differ from one destination to the next:

- `EventDetails`, `EditEvent`, `EventMap`, `Ar`: a missing `eventId` becomes `""`, then `require(eventId.isNotBlank())` throws `IllegalArgumentException`. `EventDetails` writes the check inline, `EditEvent`, `EventMap` and `Ar` call `navigation.event.requireEventId`, and `EventMap` and `Ar` read their arguments with the helper `Bundle?.textArgument(name)` (`this?.getString(name).orEmpty()`), defined in `EventNavGraph.kt`. `ArRoute` receives `onOpenMap = null`, so the AR view does not offer the event map.
- `EventLocation`: `requireEventId` is called inside `RequireSignedIn`, so a signed-out user on a blank route still reaches the login.
- `TaskOverview`, `TaskDetails`, `EditTask`, `TaskMap`, `TaskLocation`: `requireNotNull` and `isNotBlank` are checked inside `RequireSignedIn` (inline in `TaskOverview`, by `requireTaskDetailsId` in `TaskDetails`, by `requireTaskId` in the others), so a signed-out user on a blank route still reaches the login.
- `CreateTask`: `requireNotNull` only, no blank check, before `RequireSignedIn`.
- `AnnouncementDetails`, `EditAnnouncement`: `requireAnnouncementArguments` requires both ids to be non-null and non-blank.
- `AnnouncementFeed`, `CreateAnnouncement`: `requireEventId(backStackEntry)` requires non-null only.
- `ChatsOverview`, `Chat`, `ChatDetails`, `CreateChat`: `requireNonBlankChatEventId(requireEventId(backStackEntry))`. `chatGraph` imports `requireEventId` from the `navigation.announcement` package. `Chat`, `ChatDetails`, `EditChat`: `requireChatId` requires a non-null `chatId` only.

There are two different functions named `requireEventId`: `navigation.event.requireEventId(String)` checks non-blank, and `navigation.announcement.requireEventId(String?)` / `requireEventId(NavBackStackEntry)` check non-null.

## Back and "done" behaviour of the navigators

| Navigator | Callback | What it does |
|---|---|---|
| `LoginNavigator` | `onSignedIn` | Navigates to `EventsOverview` and clears the whole back stack (`popUpTo(navController.graph.id) { inclusive = true }`). |
| `LoginNavigator` | `onReturnToLogin` | `popBackStack("Login", inclusive = false)`. Used by `ForgotPassword`. |
| `SignUpNavigator` | `onSignInClick`, `onBackClick` | `popBackStack("Login", inclusive = false)`. |
| `SignUpNavigator` | `onSignUpSuccess` | Navigates to `EventsOverview` and clears the whole back stack. |
| `CreateEventNavigator` | `onBack` | `popBackStack("EventsOverview", inclusive = false)`. The navigator only acts while its entry (`backStackEntry`) is the current one. |
| `CreateEventNavigator` | `onCreated(eventId)` | Navigates to the event details with `popUpTo("EventsOverview")` (not inclusive), so back from the event returns to the overview and skips the form, even one opened twice. The navigator only acts while its entry (`backStackEntry`) is the current one. |
| `EventDetailsNavigator` | `onBack`, `onTasksButtonClicked`, `onAnnouncementsClicked`, `onChatsClicked`, `onMapClicked`, `onSetPositionClicked`, `onEdit`, `onArClicked` | Act only while the details' own entry is the current one (the navigator takes the `backStackEntry`), so a tap during the exit transition does nothing. `onBack` is `popBackStack()`. |
| `EventDetailsNavigator` | `onEventDeleted`, `onEventLeft`, `onKicked`, `onEventGone` | `popBackStack("EventsOverview", inclusive = false)`. `onKicked` and `onEventGone`, only if the pop returned true, also set `EVENTS_OVERVIEW_NOTICE_KEY` in the saved state of the overview entry to `EventsOverviewNotice.REMOVED_FROM_EVENT` or `EventsOverviewNotice.EVENT_GONE`. |
| `EditEventNavigator` | `onBack`, `onSaved` | `popBackStack(AppScreens.eventDetails(eventId), inclusive = false)`. |
| `JoinEventNavigator` | `onOpenEvent` | Navigates to the event details with `popUpTo("JoinEvent") { inclusive = true }`, so back from the event skips the join screen. |
| `EventMapsNavigator`, `ArNavigator`, `TaskOverviewNavigator`, `TaskDetailsNavigator`, `EditTaskNavigator`, `TaskMapsNavigator`, `AnnouncementFeedNavigator`, `CreateAnnouncementNavigator`, `EditAnnouncementNavigator`, `ChatsOverviewNavigator`, `ChatDetailsNavigator`, `CreateChatNavigator`, `EditChatNavigator` | `onBack` (and `onSaved`, `onPublished`, `onChatCreated`, `onChatSaved`) | `popBackStack()` only if `navController.currentBackStackEntry == backStackEntry`. The comments explain why: the back arrow still takes taps during the exit transition, so only the screen's own entry may pop itself, and only once. The same guard is written inline for `Chat`. `TaskLocation` uses the `onBack` of its navigator for `onSaved` too. `EditTaskNavigator.onSaved` (key `TASK_SAVED_KEY`, value `true`), `EditAnnouncementNavigator.onSaved`, `CreateAnnouncementNavigator.onPublished` and `CreateChatNavigator.onChatCreated` pop with `popBackStackWithNotice` under the same guard, to hand a notice to the screen behind. |
| `CreateTaskNavigator` | `onBack`, `onTaskCreated(taskId)` | `onBack`: guarded as above, `popBackStack(AppScreens.taskOverview(eventId), inclusive = false)`, so back from a form opened twice also lands on the overview. `onTaskCreated`: guarded the same way, navigates to `AppScreens.taskDetails(taskId)` with `popUpTo(AppScreens.taskOverview(eventId))` (not inclusive), so back from the details returns to the task overview and no form is left. |
| `ChatsOverviewNavigator` | `onCreateChat`, `onSelectChat` | Navigate only while the overview is the current entry. |
| `TaskOverviewNavigator` | `onOpenTask`, `onAddTask` | Navigate only while the overview is the current entry. |
| `AnnouncementFeedNavigator` | `onAddAnnouncement`, `onSelectAnnouncement` | Navigate only while the feed is the current entry. |
| `ChatDetailsNavigator` | `onEditChat(chatId)` | Navigates to `AppScreens.editChat(chatId)` with `launchSingleTop = true`, only while the details are the current entry. `Chat` opens the details the same way, with an inline lambda. |
| `ChatDetailsNavigator` | `onChatDeleted` | `popBackStack(AppScreens.chatsOverview(eventId), inclusive = false)`, only while the details are the current entry. |
| `MyChatsNavigator` | `onSelectEvent(eventId)` | Navigates to `AppScreens.chatsOverview(eventId)` only while My chats is the current entry. |
| `JoinEventNavigator` | `onBack` | Plain `popBackStack()`, without the guard. |
| `TaskDetailsNavigator` | `onTaskDeleted` | Plain `popBackStack()`, without the guard. |
| `TaskDetailsNavigator` | `onMapClicked`, `onPinLocation` | Navigate to the map and to the position screen of the task with `launchSingleTop = true`. |
| `EventMapsNavigator`, `MyTasksNavigator` | `onOpenTask` | Navigate to the task details with `launchSingleTop = true`. |
| `AnnouncementDetailsNavigator` | `onBack`, `onEdit` | Act only while the details are the current entry, like the guarded navigators above. `onBack` is `popBackStack()`; `onEdit` opens the edit, once even on a double tap. |
| `TaskDetailsNavigator` | `onEdit` | Navigates with `launchSingleTop = true`, so a double tap opens the edit screen once. |
| `EventsOverviewNavigator` | `onSelectEvent`, `onJoinEvent`, `onAddEvent` | Navigate with `launchSingleTop = true`, so a double tap opens one destination. |
| `ProfileNavigator`, `TaskDetailsNavigator` | `onSignedOut` | Navigates to `Login` and clears the whole back stack. |

Tab navigation is described in [[Bottom bar]].

## `BackStackNotice.kt`

`navigation/BackStackNotice.kt` is the helper for a notice that a form leaves on the screen behind it. `NavHostController.popBackStackWithNotice(key, notice)` calls `popBackStack()` and, only if it returned true, sets `notice` under `key` in the saved state of the entry now on top (nothing when no entry is left). `backStackNotice<T>(navController, backStackEntry, key)` is the reading side: it returns a `BackStackNotice<T>` with the current `value` (from `savedStateHandle.getStateFlow(key, null)`) and a `dismiss` that sets the key to null. A `DisposableEffect` clears the key on dispose only when the entry is no longer the current one, so a notice left undismissed is gone when the user comes back from another screen, while a rotation (which also disposes the screen) keeps it. The effect and `dismiss` are built by two private, non-composable functions (`forgetOnceCovered`, `forget`): a lambda written inside the composable would be remembered keyed on the parameters it captures, and Compose would add branches that no test can reach. The helper is used by the announcement feed, the announcement details and the chats overview. The edit task form uses its writing side only (`TASK_SAVED_KEY`, declared in `EditTaskNavigator.kt` and read in `TaskNavGraph.kt`): its notice leaves on its own after a few seconds, so the details clear the flag as it starts instead of when it is dismissed. The events overview notice (`EVENTS_OVERVIEW_NOTICE_KEY`, declared in `EventDetailsNavigator.kt` and read in `EventNavGraph.kt`) has the same body written inline and does not use the helper yet.

## A detail in `taskGraph`

The `TaskDetails` destination builds the `User` it gives to `TaskDetailsViewModel` from the `FirebaseUser`: `User(uid = firebaseUser.uid, name = firebaseUser.displayName.orEmpty(), email = firebaseUser.email.orEmpty())`. This is the only place in the navigation code that reads `FirebaseUser.displayName`.

## Files

- `app/src/main/java/com/android/festivar/navigation/AppScreens.kt`
- `app/src/main/java/com/android/festivar/navigation/RequireSignedIn.kt`
- `app/src/main/java/com/android/festivar/navigation/BackStackNotice.kt`
- `app/src/main/java/com/android/festivar/navigation/authentication/AuthNavGraph.kt`, `LoginNavigator.kt`, `SignUpNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/event/EventNavGraph.kt`, `EventsOverviewNavigator.kt`, `EventDetailsNavigator.kt`, `CreateEventNavigator.kt`, `EditEventNavigator.kt`, `JoinEventNavigator.kt`, `EventMapsNavigator.kt`, `ArNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/task/TaskNavGraph.kt`, `CreateTaskNavigator.kt`, `TaskOverviewNavigator.kt`, `TaskDetailsNavigator.kt`, `EditTaskNavigator.kt`, `TaskMapsNavigator.kt`, `MyTasksNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/announcement/AnnouncementNavGraph.kt`, `AnnouncementFeedNavigator.kt`, `AnnouncementDetailsNavigator.kt`, `CreateAnnouncementNavigator.kt`, `EditAnnouncementNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/chat/ChatNavGraph.kt`, `ChatsOverviewNavigator.kt`, `ChatDetailsNavigator.kt`, `CreateChatNavigator.kt`, `EditChatNavigator.kt`, `MyChatsNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/profile/ProfileNavGraph.kt`, `ProfileNavigator.kt`
- `app/src/main/java/com/android/festivar/MainActivity.kt`

## Related

- [[Navigation and app shell]]
- [[App startup]]
- [[Bottom bar]]
- [[Data repository]]
- [[Authentication]]
- [[Events]]
- [[Tasks]]
- [[Announcements]]
- [[Chat]]
- [[Map and AR]]
- [[Profile and users]]
