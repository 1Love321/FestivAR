---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, events]
area: Events
---

<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Event details

The event details screen is the page of one event. Every member sees its image (when it has one), title, status, dates, location, description, join code with its share button, and the link to its announcements. What else is shown depends on the member's role: the task count, the "See tasks" button and the task pins and task count pill of the map card (`CAN_SEE_TASK`), the "Chats" row (`CAN_SEE_CHAT`), the "AR view" row (`CAN_SEE_AR`), the members list (`CAN_SEE_MEMBERS`), the "Edit event" menu item and the invitation to set a missing position (`CAN_EDIT_EVENT`), "Delete event" (`CAN_DELETE_EVENT`, owner only), "Leave event" (every member but the owner), and changing a member's role or kicking a member (see [[Event roles]]). A user who is not a member of the event, or whose event cannot be found, is sent back to the overview, which says why.

## Behaviour

- Reached by tapping a card on [[Events overview]], or after joining or opening an event on [[Join event]], or right after creating an event on [[Create event]].
- The event is loaded each time the screen reaches `ON_RESUME` (`fetchEvent()`), and when the user swipes the page down, so changes made on other screens or by other people show up. The screen does not reload when the connection comes back (resume or swipe do).
  - Until the first load ends, a progress indicator is shown in the middle of the screen.
  - A reload keeps the event shown, with the swipe indicator at the top, until its result arrives.
  - If the first load fails, the error "Something wrong happened while fetching the event. Please try again" is shown in the middle with "Retry".
  - If a reload fails, the event and its actions stay, with the same error and "Retry" above them. The error goes away at the next successful load, or when a change of role or a kick is saved.
  - If the loaded event does not list the current user in `roles` (for example they were kicked), the state is reset to `isKicked = true` and the screen calls `onKicked`, which returns to the overview with the notice "You are no longer a member of this event.".
  - If the event no longer exists (`getEvent` throws `NoSuchElementException`, for example because it was deleted on another phone), the state is reset to `isGone = true` and the screen calls `onEventGone`, which returns to the overview with the notice "This event cannot be found. It may have been deleted.". An event that exists but lists a task or a member without a document is damaged, not deleted: its load fails like any other.
- Content, top to bottom:
  1. Top bar: a back arrow and, when no deletion is running and the menu has an item, a "More event actions" menu. Its items: "Edit event" if the user can edit the event; then one red item: "Delete event" if the user can delete it and nothing is being updated or deleted, else "Leave event" (with the `Logout` icon) if the user can leave it and nothing is being updated or deleted, else none. A member who cannot edit, such as a visitor, gets a menu with "Leave event" only; the owner never sees "Leave event".
  2. Image of the event, when `event.imageUrl` is not blank (`EventImageCard`): as wide as the screen, directly under the top bar, 180 dp high and cropped. While it loads it shows a spinner, and when it cannot be loaded a warning, on a grey background; the rest of the page stays usable. Tapping a loaded or loading image opens it full screen on the background of the theme (light or dark), drawn behind the system bars, with a close button (and back) to return; a failed image does not open. Without an image nothing is drawn and the title keeps its usual space under the top bar. The full screen state survives a recreation of the activity.
  3. Title with a status pill: "Open", or "Closed" when `event.closed`.
  4. Subtitle: the days and the start and end times (for example "Fri 16 Oct, 10:00 to Sun 18 Oct, 18:00"), then " · " and the location name when there is a location.
  5. Description, when not blank.
  6. Open tasks card (with `CAN_SEE_TASK`): the number of tasks that are not completed, "of <total>", and "tasks still open".
  7. Join code row: the label "JOIN CODE", the code from `joinCodeOf(event)`, and a share button ("Share the join code"). The code is selectable so it can be copied. The share button opens the Android share sheet with the text "Join this event on FestivAR with the code <code>", so the member picks the app to send it with (WhatsApp, mail, SMS...). Every member sees the button.
  8. Links card: "Announcements"; "Chats" (with `CAN_SEE_CHAT`); "AR view" (with `CAN_SEE_AR`; greyed out while offline: alpha 0.38, not clickable, no message, as the AR screens need a connection, see [[AR entry checks]]); and the "Members" row (with `CAN_SEE_MEMBERS`).
  9. Map card centred on the event location with the event pin, only when the event has a location. With `CAN_SEE_TASK` it also shows a pin, without title, for each task that has a location, pins that would overlap being drawn as one. Tapping the card opens the full-screen map of the event ([[Event and task maps]]). Without a location, a member with `CAN_EDIT_EVENT` sees instead a card "Put the event on the map" with a "Set position" button, which opens the position screen of the event (see [[Event and task maps]]). Other members see neither card.
  10. Bottom bar (with `CAN_SEE_TASK`): the "See tasks" button.
- Deleting: "Delete event" opens the dialog "Delete <title>?" / "Its tasks, structures and team go with it. This cannot be undone." with "Delete" and "Keep it". Confirming calls `deleteEvent()`. On success the screen calls `onEventDeleted` and returns to the overview. On failure the event stays and a snackbar shows "Unable to delete the event. Please try again.". While offline, "Delete event" is greyed out and says "Delete needs a connection, so that everyone knows at once." (`OfflineReason.DELETE`).
- Leaving: "Leave event" opens the dialog "Leave <title>?" / "You lose your role and your tasks in this event. You can join again with the join code, as a visitor." with "Leave" and "Stay". Confirming calls `leaveEvent()`. On success the screen calls `onEventLeft` and returns to the overview without a notice. On failure the event stays and a snackbar shows "Could not leave the event. Please try again.". While offline, "Leave event" is greyed out and says "Leaving needs a connection, so that everyone knows at once." (`OfflineReason.LEAVE`).
- Members:
  - The "Members" row is a `PeopleRow` given the members, the title "Members" and the subtitle "<n> member(s)". Tapping it opens a bottom sheet titled "Members" with the subtitle "<n> members · <event title>". Members are listed from the highest role to the lowest, grouped under "Owner", "Admins", "Staff managers", "Team leads", "Staff", "Visitors". Each row shows a role badge and "<n> task(s)", the number of event tasks the member is assigned to.
  - Tapping a member opens a dialog with their role badge, their task count, and the actions the current user may take on them: "Change role" and/or "Kick". Both are disabled while a change is being saved. A member with no allowed action gets a dialog without actions.
  - "Change role" opens a picker titled "Change the role of <first name>" listing the roles the current user can give, highest first, with the member's present role marked "Current". Under the roles, the link "Learn what each role can do" opens `ROLES_URL` in the browser; nothing happens, but a log, when no app can open it. Picking one opens the confirmation "Make <first name> <role>?" / "<full name> will get the permissions of this role in <event title>." with "Change role" and "Cancel". If the role cannot hold tasks (`Role.canHoldTasks`, only false for "Visitor"), the message ends with "and lose its tasks." instead, since `DataRepository.changeRole` then unassigns the member from the tasks of the event. Confirming calls `changeRole(userId, newRole)` and closes the dialogs.
  - "Kick" opens the confirmation "Kick <full name>?" / "They leave <event title> and lose its tasks. They can join again with the join code." with "Kick" and "Cancel". Confirming calls `kickMember(userId)` and closes the dialogs.
  - When the first name and the surname are both empty, the user id is shown instead.
  - If the selected member is no longer in the event after a reload, their dialogs close.
  - A failed role change shows the snackbar "Could not change the role. Please try again."; a failed kick shows "Could not kick this member. Please try again.". The snackbar has a "Dismiss" action that clears the error.
- Offline, the event is read from the phone, with the changes still waiting. Changing a role and kicking a member work: the change is kept, shown at once, and sent on reconnect (see [[Offline event changes]]). An event never loaded gives the load error.
- Not offered by the app: closing an event and transferring its ownership.

## Screen

Files in `ui/event/details/`.

- `EventDetailsScreen(viewModel, onBack, onTasksButtonClicked, onAnnouncementsClicked, onChatsClicked, onEditClicked, modifier, onMapClicked, onSetPositionClicked, onEventDeleted, onKicked, onArClicked: (title: String) -> Unit, onEventGone, onEventLeft)` in `EventDetailsScreen.kt`: collects `uiState`, fetches on `ON_RESUME`, and calls the latest `onEventDeleted` / `onKicked` / `onEventGone` / `onEventLeft` (through `rememberUpdatedState`) when `isDeleted` / `isKicked` / `isGone` / `hasLeft` become true. It builds `EventDetailsActions` and draws the private `EventDetailsContent`.
- `EventDetailsActions`: `onBack`, `onTasksButtonClicked`, `onAnnouncementsClicked`, `onChatsClicked`, `onMapClicked`, `onSetPositionClicked`, `onArClicked`, `onEditClicked`, `onDeleteEvent`, `onChangeRole(userId, newRole)`, `onKick(userId)`, `onErrorShown`, `onRefresh` (`fetchEvent`), `onLeaveEvent` (`leaveEvent`).
- `EventDetailsContent` (private): `Scaffold` with `EventDetailsTopBar`, `EventDetailsBottomBar`, a `NoticeSnackbar` host (shown when an event is loaded and `errorMsg` is set), and the body: a `RefreshableStateList` (see [[Refreshable state list]]) given `isLoading`, `hasNoItems = event == null`, the fetch error when `hasLoadError`, `onRefresh` and `contentPadding` (the page padding while there is no event, none once it is shown, so that the image reaches the edges of the screen), which shows `EventInfo` as its only item with `page(event)`. It holds `showDeleteConfirmation` and `showLeaveConfirmation` in `rememberSaveable` and draws the delete and leave `FestivarConfirmDialog`s. `EventDetailsTopBar` builds the menu with `EditDeleteMenu` (`showEdit` only with `canEditEvent`; the red `DeleteMenuItem` is Delete, else Leave with its own icon).
- `EventInfo`, `EventContent` (the sections under the image, with the margins of the page), `OpenTasksStat`, `JoinCodeRow`, `EventLinks`, `EventLinkRow(..., enabled = true)` (private) draw the sections above.
- `EventImageCard(imageUrl)` (internal, in `EventImageCard.kt`): the image of the page and its private `FullScreenImage` dialog (`Dialog` with `decorFitsSystemWindows = false`, the theme background, status bar icons that contrast with it, a spinner, warning and close button in `onSurface`, the close button under the status bar). It draws nothing for a blank url, keeps `isFullScreen` in `rememberSaveable`, and is not clickable while the warning is shown. It labels the tap "Open the image full screen". The click is on a `Box` around the `GlideImage`, not on the image itself: a click modifier that changes on the image restarts its load, and a failed image would then load again and again, the warning and the spinner taking turns.
- `shareJoinCodeIntent(text)` (internal): a chooser around a plain text `Intent.ACTION_SEND` holding `text`. `JoinCodeRow` starts it with `LocalContext.current`; the ViewModel takes no part in sharing.
- `MembersEntry(event, state, actions, startOpen = false)` in `EventDetailsMembers.kt`: the `PeopleRow`, the `UserListBottomSheet`, and the private `MemberActions`, which switches between `MemberDialog`, `OptionPickerDialog` and two `FestivarConfirmDialog`s. The private `RolesLink` is the footer of the picker. State held with `rememberSaveable`: `showMembers`, `selectedId`, and per member `pickingRole`, `pendingRole`, `confirmingKick`.
- `EventMembers.kt`: `Event.membersByRole()` sorts members by descending `Role.ordinal`; `Event.tasksOf(userId)` counts the tasks whose `assignees` contain the user.
- `RoleDisplay.kt`: `Role.labelRes()`, `Role.categoryRes()`, `Role.pillStyle()` (owner `INK`; admin and staff manager `LIME`; team lead `MUTED`; staff and visitor `OUTLINED`), `RoleBadge(role)` and `roleTag(role)` for the list rows.
- `EventLocationCard.kt`: `EventLocationCard(location, taskPins, taskCount, onClick)` draws a clickable `MapCard` of height `DetailMapCardHeight` with one `MapPin` of kind `MapPinKind.EVENT` and the task pins built by `eventTaskPins` (`ui/event/map`), and, unless `taskCount` is `null`, a pill with the number of tasks on the map; `eventMapPin(location)` builds the event pin data, an internal `EventMapPin(kind, position)`.
- Shared components: `StatusPill`, `PillStyle` (`ui/components`); `formatEventDateTimeAndLocation` (`ui/components/datetime`); `FestivarConfirmDialog`, `MemberDialog`, `MemberDialogAction`, `OptionPickerDialog` (`ui/components/dialogs`); `EditDeleteMenu`, `DeleteMenuItem`, `Hairline` (`ui/components/layout`); `EmptyStateCard`, `NoticeSnackbar`, `ImageLoading`, `ImageFailure` (`ui/components/states`); `PeopleRow`, `UserListBottomSheet`, `UserTag` (`ui/components/people`); `MapCard`, `MapPin`, `MapPinKind` (`ui/components/map`).
- Test tags: `EventDetailsScreenTestTags`, among them `EVENT_IMAGE`, `EVENT_IMAGE_LOADING`, `EVENT_IMAGE_FAILED`, `FULL_SCREEN_IMAGE`, `CLOSE_IMAGE_BUTTON`, `ROLES_LINK`, `LEAVE_MENU_ITEM`, `LEAVE_DIALOG`, `LEAVE_CONFIRM_BUTTON` and `LEAVE_DISMISS_BUTTON`. The loading, error and retry tags are those of [[Refreshable state list]].

## ViewModel

`EventDetailsViewModel` in `ui/event/details/EventDetailsViewModel.kt`.

Constructor: `dataRepository: DataRepository`, `eventId: String`, `currentUserId: String`. It uses `dataRepository.eventsRepository`, `dataRepository.deleteEvent`, `dataRepository.changeRole`, `dataRepository.kickMember` and `dataRepository.quitEvent`.

`EventDetailsUIState`:

| Field | Meaning |
|---|---|
| `event: Event?` | The loaded event, `null` until a load succeeds. A failed reload keeps it. |
| `permissions: EventDetailsPermissions` | What the current user can do; everything false or empty until loaded. |
| `isUpdating` | A role change, a kick or a leave is being saved. Stays true after a successful leave. |
| `errorMsg: Int?` | String resource of the latest failed change or deletion. |
| `isLoading` | The event is being loaded or reloaded. |
| `hasLoadError` | The latest load failed. Cleared by a successful load or a saved change. |
| `isDeleting` | The deletion is running. Stays true after a success. |
| `isDeleted` | The event was deleted from this screen; the screen leaves. |
| `isKicked` | A load found the user is no longer a member; the screen leaves. |
| `isGone` | A load found that the event cannot be found; the screen leaves. |
| `hasLeft` | The user left the event; the screen leaves. |
| `canDelete` (computed) | `permissions.canDeleteEvent && !isUpdating && !isDeleting`. |
| `canLeave` (computed) | `permissions.canLeaveEvent && !isUpdating && !isDeleting`. |

`EventDetailsPermissions`: `canEditEvent`, `canDeleteEvent`, `canSeeMembers`, `canSeeTasks`, `canManageRoles`, `canSeeChats`, `canSeeAr` (each from `event.canAct(currentUserId, <permission>)`), `canLeaveEvent` (`event.ownerId != currentUserId`: every member but the owner), and `members: Map<String, MemberPermissions>` by user id, read through `onMember(userId)` (an unknown member gets no action).

`MemberPermissions`: `assignableRoles: List<Role>` (the roles for which `event.canSetRole(currentUserId, userId, role)` is true, from highest to lowest), `canKick` (`event.canKick(currentUserId, userId)`), and the computed `canChangeRole` (`assignableRoles` not empty).

Functions:

- `fetchEvent()`: does nothing while updating or deleting. Cancels the previous load, sets `isLoading`, clears `errorMsg`, calls `eventsRepository.getEvent(eventId)`, then `ensureActive()`. Sets `isKicked`, or the event with its permissions and no `hasLoadError`. A `NoSuchElementException`, which `getEvent` throws only for the event itself, resets the state (after `ensureActive()`) to exactly `EventDetailsUIState(isGone = true)`; a listed task or member without a document gives an `IllegalStateException`, handled as any other failure. Any other failure (after another `ensureActive()`) keeps the event and permissions and sets `hasLoadError`.
- `deleteEvent()`: atomically sets `isDeleting` if `canDelete` (`getAndUpdate`), cancels the load in progress, then calls `dataRepository.deleteEvent(eventId)`. Success sets `isDeleted`. A failure resets `isDeleting` and sets `R.string.event_details_delete_error`.
- `changeRole(userId, newRole)`: calls `dataRepository.changeRole(eventId, currentUserId, userId, newRole)`, then reads the event again. Error message: `R.string.event_details_change_role_failed`.
- `kickMember(userId)`: calls `dataRepository.kickMember(eventId, currentUserId, userId)`, then reads the event again. Error message: `R.string.event_details_kick_failed`.
- `leaveEvent()`: does nothing unless `permissions.canLeaveEvent` (so nothing for the owner or before the event loads). Otherwise it goes through `save`: `dataRepository.quitEvent(eventId, currentUserId)`, then `hasLeft = true` with `isUpdating` left true. Error message: `R.string.event_details_leave_failed`.
- `clearError()`: sets `errorMsg = null`.
- Private `save(failedMsg, applyAndResult)`: shared by the two changes and the leave. Requires a loaded event and no running change or deletion, cancels the load in progress, sets `isUpdating` and turns `isLoading` off, then shows the returned event with recomputed permissions and no `hasLoadError`, or sets `hasLeft` when the block returns `null` (the user is out of the event), or shows the error. The cancelled load is not restarted.

All work runs in `viewModelScope`; the state is a `MutableStateFlow`.

## Model

- `Event` fields read: `title`, `closed`, `description`, `location`, `tasks` (`completed`, `assignees`), `members`, `roles`, `eventId`. Functions: `roleOf`, `canAct`, `setRole`, and the extensions `canSetRole`, `canKick`. See [[Events model]] and [[Event roles]].
- `EventsRepository.getEvent`.
- `DataRepository.quitEvent(eventId, userId)`: removes the user from the event (members and roles), from its chats and from the assignees of its tasks, and the event and its tasks from the user. Throws `NoSuchElementException`, `IllegalArgumentException` (not a member, the owner, or a user whose `joinedEvents` does not list the event), `IllegalStateException` (offline, or a change of the event, of one of their tasks or of a chat, or one of their messages, still waits to be sent) or `DataInconsistencyException`.
- `DataRepository.deleteEvent(eventId)`: deletes the tasks of the event with their voice notes, the chats listed in `chatIds` when a chat repository is configured (a chat that does not exist is skipped), the objects placed on its site, the areas of the site and the event itself, then removes the event from `User.joinedEvents` of each member and its tasks from their `User.tasksAssigned`. The audio files of the voice messages of the chats are deleted last; one that cannot be deleted is only logged. Throws `NoSuchElementException` (the event does not exist), `IllegalStateException` (it lists a task or a member that does not exist, or a change of a task with a voice note still waits to be sent), `IOException` (offline, or a voice note could not be removed), `IllegalArgumentException` or `DataInconsistencyException`.
- `DataRepository.changeRole(eventId, actorId, userId, newRole)`: checks `Event.canSetRole` (through `Event.setRole`) before any write. If `newRole` cannot hold tasks (a demotion to `VISITOR`), it also removes the member from the assignees of every task of the event and those tasks from their `User.tasksAssigned`; tasks they own stay theirs. Otherwise only the role is written.
- `DataRepository.kickMember(eventId, actorId, userId)`: checks `Event.canKick` before any write, then does the same cleanup as `quitEvent`: it removes the member from the event (members and roles), from its chats and from the assignees of each of its tasks, and the event and its tasks from the user. Its KDoc says the Firestore rules check the permission again on the server. In `firestore.rules`, `isLeave` requires an `ADMIN` or above, with a role above the one of the kicked member.
- See [[Data repository]].

## Navigation

- Route: `"EventDetails/{eventId}"` (`AppScreens.eventDetails(eventId)`), one string argument that must not be blank. The ViewModel is keyed by `"$eventId:${firebaseUser.uid}"`, so another sign-in gets a new ViewModel.
- `EventDetailsNavigator`:
  - Built as `EventDetailsNavigator(navController, backStackEntry)`. `onBack` and every opening below act only while the details entry is still the current one, so a second tap during the exit transition neither pops the overview nor stacks a screen twice.
  - `onBack`: `popBackStack()`.
  - `onEventDeleted`, `onEventLeft`: `popBackStack(AppScreens.EventsOverview.name, inclusive = false)`, no notice.
  - `onKicked`, `onEventGone`: the same pop, then, if it succeeded, set `EVENTS_OVERVIEW_NOTICE_KEY` in the saved state of the entry now current with `EventsOverviewNotice.REMOVED_FROM_EVENT` or `EVENT_GONE`. The overview reads it and shows the notice ([[Events overview]]).
  - `onTasksButtonClicked(eventId)`: `AppScreens.taskOverview(eventId)` ([[Tasks]]).
  - `onAnnouncementsClicked(eventId)`: `AppScreens.announcementFeed(eventId)` ([[Announcements]]).
  - `onChatsClicked(eventId)`: `AppScreens.chatsOverview(eventId)` ([[Chat]]).
  - `onMapClicked(eventId)`: `AppScreens.eventMap(eventId)` ([[Event and task maps]]).
  - `onSetPositionClicked(eventId)`: `AppScreens.eventLocation(eventId)`, only while the details are the current entry ([[Event and task maps]]).
  - `onEdit(eventId)`: `AppScreens.editEvent(eventId)` ([[Edit event]]).
  - `onArClicked(eventId, title)`: `AppScreens.ar(eventId, title)`.
- The AR destination is also registered in `eventGraph`: route `"Ar/{eventId}?title={title}"` with `title` defaulting to `""` (the title is URL-encoded by `AppScreens.ar`). It draws `ArRoute(eventId, userId, dataRepository, title, onBack, onOpenMap = null)`; no map is offered from there. `ArNavigator.onBack` pops only if the AR entry is still the current one, so a second tap during the exit transition does not also close the event details. The AR screen itself is described in [[AR view]].

## Files

- `app/src/main/java/com/android/festivar/ui/event/details/EventDetailsScreen.kt`
- `app/src/main/java/com/android/festivar/ui/event/details/EventDetailsViewModel.kt`
- `app/src/main/java/com/android/festivar/ui/event/details/EventImageCard.kt`
- `app/src/main/java/com/android/festivar/ui/event/details/EventDetailsMembers.kt`
- `app/src/main/java/com/android/festivar/ui/event/details/EventMembers.kt`
- `app/src/main/java/com/android/festivar/ui/event/details/EventLocationCard.kt`
- `app/src/main/java/com/android/festivar/ui/event/details/RoleDisplay.kt`
- `app/src/main/java/com/android/festivar/navigation/event/EventDetailsNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/event/ArNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/event/EventNavGraph.kt`
- `app/src/main/res/values/strings_event_details.xml`

## Related

- [[Events]]
- [[Event roles]], [[Edit event]], [[Join event]], [[Events overview]]
- [[Events model]], [[Offline event changes]]
- [[Tasks]], [[Announcements]], [[Chat]], [[Map and AR]], [[Data repository]], [[Shared components]]
