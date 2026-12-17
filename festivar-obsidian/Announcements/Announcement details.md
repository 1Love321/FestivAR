---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, announcements]
area: Announcements
---
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
# Announcement details

One announcement in full: priority, title, date, end of the event, author, description and links. Every member whose role has `CAN_SEE_ANNOUNCEMENT` can read it. A member who can edit the announcement (role with `CAN_EDIT_ANNOUNCEMENT`, or the author with `CAN_EDIT_OWN_ANNOUNCEMENT`) also gets the edit button and the "Pin to top" / "Unpin from top" button. A user who is not a member of the event is sent back.

## Behaviour

1. The screen opens when a row of the [[Announcement feed]] is tapped.
2. The screen calls `viewModel.load()` on every `ON_RESUME`, so the details are read when the screen opens and again when the user comes back from [[Edit announcement]].
3. While the first load runs, a spinner is shown. A reload keeps the details already shown, with the pull-to-refresh indicator. Pulling the page down reloads it too.
4. Once loaded, the screen shows from top to bottom:
   - the priority pill ("Info", "Warning" or "Urgent");
   - the title;
   - the date and time of `updatedAt`, as "Sat 17 Oct, 14:02". They are shown in the time zone stored with the announcement: this screen does not convert them to the device's zone (the feed does);
   - "Until <date>, <time>", with the end date of the event;
   - "Posted by <name surname>". When the author's account no longer exists, "Posted by Unknown author". When the author exists but has a blank name and surname, the line is not shown;
   - the section "Description" with the content, if it is not blank;
   - the section "Links" ("Link" when there is only one) with one row per link, if there are any. A link is shown without its `https://` or `http://` prefix, on one line.
5. Tapping a link opens it with the system's URI handler. If nothing can open it, or the link is invalid, the failure is only logged and nothing is shown.
6. The edit button (pencil, content description "Edit announcement") in the top bar is shown only when the user can edit. It opens [[Edit announcement]].
7. The bottom button is shown only when an announcement is loaded and the user can pin. It reads "Pin to top" or "Unpin from top". It is disabled while a load or a pin save runs, or while the app is offline. Tapping it:
   - reads the event again and checks the user's permission again;
   - if the user may no longer pin, nothing is written, "Unable to update the announcement." is shown and the button disappears;
   - if the stored announcement differs from the one shown (edited or pinned by someone else meanwhile), nothing is written, the latest version is shown with "Unable to update the announcement.", and the user can tap again;
   - otherwise the pinned state is saved and the button text switches;
   - if the save fails, "Unable to update the announcement." is shown.
8. Back from [[Edit announcement]] after "Save changes", the details show a `NoticeSnackbar` "Changes saved." with "Dismiss" until the user dismisses it or opens another screen. Leaving the edit without saving shows nothing.
9. There is no delete action on this screen.

Errors:
- A failed load (network, missing event, missing announcement, or the author lookup failing with anything other than "user not found") shows "Unable to load the announcement." in the error colour with a "Retry" button: in place of the page if nothing was loaded yet, else on a line above the details, which stay.
- A pin error is shown at the top of the page, above the priority pill, until the next tap on the pin button. A successful load clears the load error but keeps a pin error.

Permissions: computed at each successful load, and again before each pin change. A user who is not in `event.roles`, or whose role lacks `CAN_SEE_ANNOUNCEMENT`, gets no announcement in the state and the screen calls `onBack`. `canSeeAnnouncement` is `true` until a load says otherwise.

Offline, the edit button is disabled (no message) and the pin button is disabled with "Needs a connection." under it (`OnlineOnly`, `NEEDS_SERVER`); the cached details stay readable. When the connection comes back, `load()` runs once, not at the first composition.

## Screen

File `ui/announcement/details/AnnouncementDetailsScreen.kt`.

- `AnnouncementDetailsScreen(viewModel, modifier, onBack, onEdit, notice, onNoticeDismissed)`: collects the state with `collectAsStateWithLifecycle`, calls `viewModel.load()` in a `LifecycleEventEffect(ON_RESUME)` and again each time `LocalIsOnline` turns back to `true` (a `snapshotFlow` with `drop(1)` and `filter { it }`), calls `onBack()` from a `LaunchedEffect` when `permissions.canSeeAnnouncement` is false, and opens links with `LocalUriHandler` through the private `openAnnouncementLink`, which catches `ActivityNotFoundException`, `IllegalArgumentException`, `SecurityException` and any other `Exception` and logs them.
- `AnnouncementDetailsContent(state, modifier, onBack, onEdit, notice, onNoticeDismissed, onTogglePin, onRefresh, onOpenLink)`: stateless. A `Scaffold` with:
  - `TopAppBar` without a title: the shared `FestivarBackButton` (content description "Back") and, when `permissions.canEditAnnouncement`, the edit `IconButton`, disabled while offline (`enabled = LocalIsOnline.current`);
  - `snackbarHost`: a `NoticeSnackbar` (message from the `AnnouncementDetailsNotice` enum, whose only value is `SAVED`; action `R.string.action_dismiss`; 20 dp horizontal padding) when `notice != null`; Dismiss calls `onNoticeDismissed`. The `Scaffold` places it above the pin bar;
  - bottom bar: an `OutlinedButton`, 52 dp high, when `announcement != null && permissions.canPin`, inside `OnlineOnly` (`OfflineReason.NEEDS_SERVER`, which carries the 16/8 dp padding and shows "Needs a connection." under the button offline), enabled by `state.canTogglePin && online`;
  - a `RefreshableStateList`, which owns the pull-to-refresh, the spinner and the load error with its "Retry" (`errorMessage` is set when `state.hasLoadError`). Its only item is a `page` with the pin error (`state.errorMsg`), if any, then `AnnouncementBody`.
- Private composables: `AnnouncementBody`, `AnnouncementLink` (an "open in new" icon with content description "Open link", and the link text).

Shared components used (see [[Shared components]]): `RefreshableStateList` and `page` (see [[Refreshable state list]]), `StatusPill`, `SectionLabel`, `NoticeSnackbar`, `formatDate`, `formatTime`, `FestivarBackButton`, `OnlineOnly`.

Test tags: `AnnouncementDetailsScreenTestTags` (`BACK_BUTTON`, `EDIT_BUTTON`, `PRIORITY_BADGE`, `TITLE`, `POSTED_AT`, `END_TIME`, `AUTHOR`, `DESCRIPTION`, `PIN_BUTTON`, `ERROR` (the pin error), `NOTICE`, `NOTICE_DISMISS`, `link(url)`). The spinner, the load error and its retry have the tags of `RefreshableListTestTags`.

The composable holds no state of its own.

## ViewModel

`AnnouncementDetailsViewModel(eventId, announcementId, userId, dataRepository)` in `ui/announcement/details/AnnouncementDetailsViewModel.kt`.

- `eventId`, `announcementId`: must not be blank (`init` throws `IllegalArgumentException`).
- `userId: String`: the uid of the signed-in user. The [[Signed-in gate]] closes the screen on sign-out, so it stays the same for the life of the ViewModel; the role is still read again at each load and before saving the pin.
- `dataRepository: DataRepository`: uses `eventsRepository` (`EventsRepository`) and `usersRepository` (`UsersRepository`).

`AnnouncementDetailsUiState`:

| Field | Default | Meaning |
|---|---|---|
| `announcement` | `null` | The announcement shown, or `null` until loaded or when the user may not see it. |
| `authorName` | `null` | "name surname" of the author (blank parts dropped), or `null` if the account no longer exists. |
| `authorNameRes` | `null` | `R.string.announcement_details_user_fetch_failed` ("Unknown author") when `authorName` is `null` after a load. |
| `eventEndTime` | `null` | `Event.endDate` of the event. |
| `isLoading` | `true` | Whether a load runs. |
| `isUpdating` | `false` | Whether the pin state is being saved. |
| `permissions` | `AnnouncementDetailsPermissions()` | `canSeeAnnouncement` (default `true`), `canPin`, `canEditAnnouncement` (default `false`). |
| `errorMsg` | `null` | String resource of the latest pin save failure. |
| `hasLoadError` | `false` | Whether the latest load failed. It stays until a load succeeds. |

Computed: `canTogglePin` = announcement loaded, `permissions.canPin`, not loading and not updating.

Permissions come from the private `Event.permissionsOf(uid, announcement)`: a non-member gets only `canSeeAnnouncement = false`; a member gets `canSeeAnnouncement = canAct(uid, CAN_SEE_ANNOUNCEMENT)`, and `canPin` and `canEditAnnouncement` both equal to `canEditAnnouncement(uid, announcement)`.

Public functions:
- `load()`: returns at once if a pin save is running or a load is already active. Otherwise launches in `viewModelScope`: sets `isLoading = true`; reads the event with `eventsRepository.getEvent(eventId)`; finds the announcement (a missing one throws `NoSuchElementException`, handled as a load failure); reads the author with `usersRepository.getUser(authorId)`, where only `NoSuchElementException` gives a `null` name; computes the permissions; updates the state with `hasLoadError = false`; `errorMsg` is kept. On any other exception: logs, sets `isLoading = false` and `hasLoadError = true`. `CancellationException` is rethrown.
- `togglePin()`: atomically sets `isUpdating = true` and clears the error if `canTogglePin` (`getAndUpdate`), otherwise returns. Then launches in `viewModelScope`: reads the event again, finds the announcement, recomputes the permissions. If `canPin` is false, or the stored announcement is not equal to the one shown: updates the permissions, shows the stored announcement (dropped if the user may no longer see it), sets `errorMsg = R.string.announcement_details_save_failed`. Otherwise calls `eventsRepository.setAnnouncementPinned(eventId, announcementId, !pinned)` and stores the returned announcement. On an exception: `isUpdating = false` and the save error. On cancellation: `isUpdating = false`, then rethrow.

State is exposed as `uiState: StateFlow<AnnouncementDetailsUiState>`.

## Model

- `EventsRepository.getEvent(eventId)`: the event, its `announcements`, `roles` and `endDate`.
- `EventsRepository.setAnnouncementPinned(eventId, announcementId, pinned)`: saves the pin and returns the updated announcement. Pinning does not change `updatedAt`.
- `UsersRepository.getUser(uId)`: the author's `name` and `surname` (see [[Profile and users]]). Throws `NoSuchElementException` when the user does not exist.
- `Event.canEditAnnouncement` from `EventPermissionHandler.kt`.
- See [[Announcements model]] for the storage.

## Navigation

- Route: `AnnouncementDetails/{eventId}/{announcementId}` (`AppScreens.announcementDetails(eventId, announcementId)`), two required string arguments. `requireAnnouncementArguments` throws `IllegalArgumentException` when one is missing or blank.
- Reached from [[Announcement feed]] (`AnnouncementFeedNavigator.onSelectAnnouncement`).
- Wrapped in `RequireSignedIn` (see [[Authentication]]). The ViewModel is keyed by `"$eventId:$announcementId:${firebaseUser.uid}"`, so another signed-in user gets a new ViewModel.
- `AnnouncementDetailsNavigator(navController, backStackEntry)`:
  - `onBack`: `navController.popBackStack()` only while the details are the current entry, so a second tap during the exit transition, or a tap after the screen left by itself, does nothing.
  - `onEdit(eventId, announcementId)`: navigates to `AppScreens.editAnnouncement(eventId, announcementId)` only while the details are the current entry, so a double tap opens the edit once and a tap during the exit transition opens nothing.
- The destination reads the notice with `backStackNotice<AnnouncementDetailsNotice>` under `ANNOUNCEMENT_DETAILS_NOTICE_KEY` (`"announcementDetailsNotice"`, in `EditAnnouncementNavigator.kt`) and passes `notice` and `onNoticeDismissed` to the screen (see [[Navigation graph]]).

## Files

- `app/src/main/java/com/android/festivar/ui/announcement/details/AnnouncementDetailsScreen.kt`
- `app/src/main/java/com/android/festivar/ui/announcement/details/AnnouncementDetailsViewModel.kt`
- `app/src/main/java/com/android/festivar/navigation/announcement/AnnouncementDetailsNavigator.kt`
- `app/src/main/java/com/android/festivar/navigation/announcement/AnnouncementNavGraph.kt`
- `app/src/main/java/com/android/festivar/ui/announcement/AnnouncementPriorityUi.kt`
- `app/src/main/res/values/strings_announcement_details.xml`
- `app/src/main/res/values/strings_edit_announcement.xml` (`edit_announcement`, the content description of the edit button)
- `app/src/main/res/values-fr/strings_announcement_details.xml` (French)

## Related

- [[Announcement feed]]
- [[Edit announcement]]
- [[Announcements model]]
- [[Announcements]]
- [[Profile and users]], [[Events]], [[Shared components]]
