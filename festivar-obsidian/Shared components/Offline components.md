---
co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
tags: [festivar, shared-components]
area: Shared components
---
# Offline components

The `ui/components/offline` package tells the screens whether the app is online, and greys out what needs a connection with a message that says why. `ui/components/actions` holds a small guard that stops a double tap from running an action twice. What happens to a change made offline is described in [[Offline changes]].

## LocalIsOnline

`val LocalIsOnline = compositionLocalOf { true }` says whether the app is online. `FestivAR` provides it once, around the whole app, from `ConnectivityRepository.isOnline` (see [[App startup]]). It is true by default, so previews and tests show the normal screens.

The screens read it to grey out an action, or to load again when the app comes back online. The note of each screen says what it does offline.

Read directly in:

- `ui/announcement/details/AnnouncementDetailsScreen.kt`, `ui/announcement/feed/AnnouncementFeedScreen.kt` ([[Announcements]])
- `ui/authentication/forgotpassword/ForgotPasswordScreen.kt`, `ui/authentication/login/LoginScreen.kt`, `ui/authentication/signup/SignUpScreen.kt` ([[Authentication]])
- `ui/chat/ChatScreen.kt`, `ui/chat/details/ChatDetailsScreen.kt`, `ui/chat/mychats/MyChatsScreen.kt`, `ui/chat/overview/ChatsOverviewScreen.kt` ([[Chat]])
- `ui/event/EventImage.kt`, `ui/event/details/EventDetailsScreen.kt`, `ui/event/join/JoinEventScreen.kt`, `ui/event/overview/EventsOverviewScreen.kt` ([[Events]])
- `ui/profile/ProfileScreen.kt` ([[Profile screen]])
- `ui/voicenote/VoiceNoteNotices.kt`, `VoiceNotePlayer.kt`, `VoiceNoteRecordBar.kt`, `VoiceNoteSection.kt` ([[Voice notes and audio]])
- `EditDeleteMenu` ([[Layout components]]), for its red item

## OfflineReason

Enum of the messages shown under a greyed out action. `message` is a string resource.

| Value | Message | Used in |
|---|---|---|
| `DELETE` | "Delete needs a connection, so that everyone knows at once." (`offline_delete_disabled`) | the default of `DeleteMenuItem.offlineReason` ([[Layout components]]) |
| `LEAVE` | "Leaving needs a connection, so that everyone knows at once." (`offline_leave_disabled`) | "Leave event" in [[Event details]] |
| `NEEDS_SERVER` | "Needs a connection." (`offline_needs_server`) | every use of `OnlineOnly` |

## OnlineOnly

- A column that draws `content(enabled)`, where `enabled` says whether the app is online. While the app is offline, the message of `reason` is shown 4dp under it, in `bodySmall` and `onSurfaceVariant`. The component disables nothing itself: `content` must use `enabled`.
- Parameters:
  - `modifier: Modifier = Modifier`: applied to the column.
  - `reason: OfflineReason? = null`: the message shown offline; none if `null`.
  - `isOnline: Boolean? = null`: whether the app is online; `null` follows `LocalIsOnline`.
  - `content: @Composable (enabled: Boolean) -> Unit`: the control.
- Used in: `ui/announcement/AnnouncementFormUi.kt`, `ui/announcement/details/AnnouncementDetailsScreen.kt` ([[Announcements]]); `ui/authentication/forgotpassword/ForgotPasswordScreen.kt`, `ui/authentication/login/LoginScreen.kt`, `ui/authentication/signup/SignUpScreen.kt` ([[Authentication]]); `ui/chat/ChatDeleteSheet.kt` ([[Chat conversation]]); `ui/event/join/JoinEventScreen.kt`, `ui/event/overview/EventsOverviewScreen.kt` ([[Events]]).

## OfflineBanner

- A full-width band in `secondaryContainer` with an 18dp `CloudOff` icon and "You are offline" (`offline_banner`) in `labelLarge`. It appears while the app is offline and leaves when the connection comes back (`AnimatedVisibility`).
- Parameters: `modifier: Modifier = Modifier`, `isOnline: Boolean? = null` (`null` follows `LocalIsOnline`).
- Used in: only the preview of its file. No screen shows it.

## Test tags

`OfflineTestTags`: `BANNER = "OfflineBanner"` on the band, and `reason(reason) = "OfflineReason_${reason.name}"` on the message of `OnlineOnly` and on the message of the red item of `EditDeleteMenu`.

## ActionGuard

- `ActionGuard` runs an action once: `run(action)` does nothing after the first call, until `reset()`.
- `@Composable rememberActionGuard(isRunning: Boolean, action: () -> Unit): () -> Unit` gives the click action of a button that starts something long. It does nothing while `isRunning`, and otherwise runs `action` once, so a second tap before `isRunning` turns true is ignored. The guard opens again when `isRunning` goes back to false.
- Because the guard opens on that change only, an `action` that never makes `isRunning` true leaves the button blocked.
- Used in: `ui/authentication/login/LoginScreen.kt`, `ui/authentication/signup/SignUpScreen.kt` ([[Authentication]]); `ui/chat/ChatScreen.kt`, to send a message ([[Chat conversation]]); `ui/profile/ProfileScreen.kt`, to save ([[Profile screen]]).

## Files

- `app/src/main/java/com/android/festivar/ui/components/offline/Offline.kt`: `LocalIsOnline`, `OfflineTestTags`, `OfflineReason`, `OnlineOnly`, `OfflineBanner`, one preview.
- `app/src/main/java/com/android/festivar/ui/components/actions/ActionGuard.kt`: `ActionGuard`, `rememberActionGuard`.

## Related

- [[Shared components]]
- [[Offline changes]] (what is kept and sent later)
- [[App startup]] (where `LocalIsOnline` is provided)
- [[Layout components]] (`EditDeleteMenu`)
