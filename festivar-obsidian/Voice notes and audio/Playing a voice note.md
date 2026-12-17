---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, voice-notes-and-audio]
area: Voice notes and audio
---
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Playing a voice note

Every user who can see a task can listen to its voice note on the Task details screen: one button plays, pauses and resumes it. No permission beyond seeing the task is needed. The chat plays its voice messages with the same player card (see [[Chat conversation]]); this note covers the voice note of a task.

## Behaviour

**Where it appears.** When the task has a voice note, the page shows the "Voice note" section between the task body and the map card:
1. the section label "Voice note";
2. an author line: "You · %s" when the current user may manage the note (`canManage`), otherwise "%1$s · %2$s" with the name of the task's owner and the date. The date comes from `formatRecordedAt`: it is converted to the device's time zone and written as "Today, 09:12" for the current day, "Sat 17 Oct, 09:12" for another day of the current year, and "Fri 17 Oct 2025, 09:12" for another year;
3. a player card: a round play/pause button, a waveform, the duration (`m:ss`, or `h:mm:ss` from one hour), and a trash button for a user who may manage the note (see [[Deleting a voice note]]).

When the task has no note, a user who cannot manage it sees no section at all (`isVisible` is false).

**The owner name.** `TaskDetailsViewModel.ownerNameOf` reads the owner from `UsersRepository.getUser(task.ownerId)` as `"name surname"` only when the task has a note and the current user is not `task.ownerId`. If that read fails, the name is blank and the line starts with " · ". The `VoiceNote` has no author field: the note is always credited to the task's owner, or to "You" for anyone who may manage it.

**Play, pause, resume.** Tapping the button calls `VoiceNotePlayback.toggle()`:
- nothing playing (or a failed or other note): `VoicePlayer.play(url)` with the task's `voiceNote.audioUrl`;
- this note is playing: `VoicePlayer.pause()`;
- this note is paused: `VoicePlayer.resume()`, which continues from the same position.

The button shows the pause icon (content description "Pause the voice note") only while `PlayerState.Playing` holds this note's URL, and the play icon ("Play the voice note") otherwise, including while paused. The pause icon appears as soon as the button is tapped, while the audio is still loading, because the player has no separate loading state. When the note ends, the player returns to `Idle` and the next tap plays it from the start.

**Waveform and progress.** The waveform shows `VoiceNote.waveform`, resampled to as many bars as the width allows; a note without bars shows a flat line. A round thumb marks how far the note was played, and the bars already played have a stronger color. While the note plays or is paused, the time elapsed replaces the duration.

**Seeking.** The user taps or drags the waveform. The thumb and the time follow the finger, and the note moves when the finger is lifted. A long press, or a gesture the page takes to scroll, does not move it. A note that plays keeps playing and a paused note stays paused. A note that is neither is loaded paused at that position, so the next tap on the button plays it from there.

**Download and caching.** The audio is not downloaded to a file and not cached by the app. `AndroidVoicePlayer` hands the Firebase Storage download URL to a `MediaPlayer` (`setDataSource` + `prepareAsync`), which streams it. Every `play` creates a new `MediaPlayer` and loads the URL again. The note's metadata (URL, duration, date, waveform) comes with the task document.

**Errors.** Playback fails when the URL cannot be loaded (`IOException` or `RuntimeException` from `setDataSource`/`prepareAsync`), when the `MediaPlayer` reports an error, when it refuses a pause/resume/seek, or when the note is not ready 10 seconds after loading started. The state becomes `PlayerState.Failed(audioUrl)` and the cause is only logged. When the failed URL is this task's note (`playbackFailed`), a notice appears in the fixed bottom bar, above the task's buttons: "Couldn't play this voice note. Check your connection." with a "Retry" action. Retry calls `VoiceNoteController.retry()`, which plays the note again (unless a failed send is pending, in which case it resends that; both cannot occur together on the screen, because the record bar exists only without a note). The notice is visible to every user, not only to the one who may manage the note.

**Offline.** There is no offline handling beyond the above: without a connection the load fails or times out and the notice is shown.

**Leaving the screen.** When the screen is no longer seen (`ON_STOP`), `VoiceNoteController.onLeave()` pauses the note, which resumes where it was on the next tap. `TaskDetailsViewModel.onCleared()` calls `VoiceNoteController.release()`, which calls `VoicePlayer.release()` and stops any playback. Deleting the note also stops it if it is playing or paused.

**Without services.** If `TaskDetailsViewModel` was built without `VoiceNoteServices`, the section still shows the note, but the play button does nothing. The app's `FestivAR` composable always provides them.

## Screen

- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNoteSection.kt`
  - `VoiceNoteSection(state, callbacks, ownerName, modifier, clock = Clock.systemDefaultZone())`: returns unless `state.isVisible`; a `Column` with `SectionLabel` and then `VoiceNoteRow` (note present) or `EmptyVoiceNote`. It also hosts the delete and send dialogs.
  - `VoiceNoteRow`: the author line (tag `VOICE_NOTE_AUTHOR`) and `VoiceNotePlayer` with the note's duration and waveform, `state.isPlaying`, `state.playedPosition`, `callbacks.onTogglePlay`, `callbacks.onSeek`, and `VoiceNoteDeleteButton` as `trailing` when `state.canManage`.
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNotePlayer.kt`
  - `VoiceNotePlayer(duration, isPlaying, onTogglePlay, modifier, enabled = true, waveform = emptyList(), position = null, onSeek = {}, trailing = null)`: a `Row` on a `surfaceContainerLow` card with `shapes.medium` and a thin `outline` border; a 40dp `FilledIconButton` (`PlayButton`, tag `VOICE_NOTE_PLAY`), the `VoiceWaveform` taking the free width, the duration text (tag `VOICE_NOTE_DURATION`) and the optional trailing action. The end padding is 8dp with a trailing action and 14dp without. The button uses `primaryContainer` and `onPrimaryContainer`, also when disabled. A disabled card has no thumb and cannot be sought in; this is used for a recording that waits to be sent.
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceWaveform.kt`
  - `VoiceWaveform(bars, modifier, progress = 0f, showThumb = false, isPressed = false)`: a 22dp high `Canvas` of 3dp bars with 3dp gaps, `onSurface` once played and `onSurfaceVariant` before. The thumb (`voiceNoteThumb`) has a radius of 6dp, 9dp while held.
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNoteNotices.kt`
  - `ColumnScope.VoiceNotePlaybackNotice(state, callbacks)`: shows `ErrorNotice` (shared `NoticeSnackbar`) when `state.playbackFailed`, through `PlaybackFailedNotice(onRetry)`, tags `PLAYBACK_ERROR` and `PLAYBACK_RETRY`. The chat draws `PlaybackFailedNotice` itself, from `failedAudioUrl`.
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNoteFormat.kt`: `formatVoiceDuration(duration)` (seconds rounded down, negative counts as zero) and `formatRecordedAt(createdAt, clock, todayLabel)`.
- Host: `TaskDetailsContent` calls `VoiceNoteSection(voiceNote, voiceNoteCallbacks, state.ownerName)` in the scrolling column, and `VoiceNotePlaybackNotice` first in the `FixedBottomBar`.

Shared components used: `SectionLabel`, `FixedBottomBar` (`ui/components/layout`), `NoticeSnackbar` (`ui/components/states`), and the date formatters `formatDate`, `formatDateWithYear`, `formatTime` (`ui/components/datetime`). See [[Shared components]].

Callbacks used: `onTogglePlay`, `onSeek`, `onRetry`. The only state held in these composables is where the finger holds the waveform; everything else comes from `VoiceNoteUiState`.

## ViewModel

`TaskDetailsViewModel.voiceNote` is the `VoiceNoteController` described in [[Recording a voice note]]. For playback:
- `VoiceNoteController.togglePlay()` → `VoiceNotePlayback.toggle()`.
- `VoiceNoteController.seekTo(position)` → `VoiceNotePlayback.seekTo(position)`.
- `VoiceNoteController.retry()` → `VoiceNotePlayback.toggle()` when no send has failed.
- `VoiceNoteUiState.player` is the `VoicePlayer.state` flow and `VoiceNoteUiState.position` the `VoicePlayer.position` flow, combined into `uiState`. Derived for the task's note: `isPlaying`, `isPaused`, `playbackFailed` and `playedPosition` (the position while playing or paused, else `null`). They share one private check, `playerIs`: there is an audio URL and the player is in the given state for that URL. `isPlaying(audioUrl)` and `playedPosition(audioUrl)` answer the same for any URL; the chat, which has no `note`, calls them for each message, and a `null` URL (a text message) never counts as playing. The chat also reads `failedAudioUrl`, the URL of the audio that could not be played, or `null`.

`VoiceNotePlayback` (`ui/task/details/VoiceNotePlayback.kt`), constructed with the `VoicePlayer` and a lambda returning the current note URL from the host state:
- `state`: the player's `StateFlow<PlayerState>`.
- `position`: the player's `StateFlow<Duration>`.
- `toggle()`: described above; does nothing when the task has no note.
- `pause()`: pauses only a playing note.
- `seekTo(position)`: described above; does nothing when the task has no note.
- `stop(url)`: calls `player.stop()` only if the player is playing or holding paused that URL.
- `release()`: `player.release()`.

## Model

`PlayerState` (sealed): `Idle`, `Playing(audioUrl)`, `Paused(audioUrl)`, `Failed(audioUrl)`.

State machine of `AndroidVoicePlayer`:

| From | Event | To |
|---|---|---|
| any | `play(url)` | `Playing(url)` (the previous `MediaPlayer` is released; loading starts) |
| `Playing` | `pause()` | `Paused` (position read once more and kept) |
| `Paused` | `resume()` | `Playing` |
| `Playing` | note ends | `Idle` (position reset to zero) |
| any | `stop()` / `release()` | `Idle` (position reset to zero) |
| `Playing` / `Paused` | load error, `MediaPlayer` error, refused action, 10 s load timeout | `Failed(url)` |

While the note is loading, `pause()` and `resume()` only change the state; the prepared listener starts the audio only if the state is still `Playing` when the note is ready. A `seekTo` made while loading is kept and applied then. One `MediaPlayer` exists per note and is released when the note ends, fails or is replaced. The audio attributes are `CONTENT_TYPE_SPEECH` and `USAGE_MEDIA`; audio focus is not requested. Full contract in [[Voice notes and audio model]].

Read rule in `storage.rules`: any signed-in user may read `audio/voice-note/{taskId}/{file}` as long as the document `tasks/{taskId}` exists.

## Navigation

No route of its own: part of the Task details destination `"${AppScreens.TaskDetails.name}/{taskId}?from={from}"`. See [[Tasks]].

## Files

- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNoteSection.kt`
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNotePlayer.kt`
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceWaveform.kt`
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNoteNotices.kt`
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNoteFormat.kt`
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNoteUiState.kt`
- `app/src/main/java/com/android/festivar/ui/voicenote/VoiceNoteTestTags.kt`
- `app/src/main/java/com/android/festivar/ui/task/details/VoiceNotePlayback.kt`
- `app/src/main/java/com/android/festivar/ui/task/details/VoiceNoteController.kt`
- `app/src/main/java/com/android/festivar/ui/task/details/TaskDetailsScreen.kt` (host)
- `app/src/main/java/com/android/festivar/ui/task/details/TaskDetailsViewModel.kt` (`ownerNameOf`, `onCleared`)
- `app/src/main/java/com/android/festivar/model/audio/AndroidVoicePlayer.kt`
- `app/src/main/java/com/android/festivar/model/audio/AudioContracts.kt`
- `app/src/main/java/com/android/festivar/model/voicenote/VoiceNote.kt`
- `app/src/main/res/values/strings_voice_notes.xml`, `app/src/main/res/values/strings_voice_note_record.xml` (the playback error text)
- `storage.rules` (read rule)

## Related

- [[Voice notes and audio]]
- [[Recording a voice note]]
- [[Deleting a voice note]]
- [[Voice notes and audio model]]
- [[Tasks]]
- [[Chat]]
- [[Shared components]]
