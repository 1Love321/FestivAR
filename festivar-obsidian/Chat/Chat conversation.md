---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, chat]
area: Chat
---
<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Chat conversation

The conversation screen shows the messages of one chat, grouped by day, and lets the user send text messages, images and voice messages, and delete their own messages. A user can open the chat only if they are in `event.roles` with `Permission.CAN_SEE_CHAT`, the chat is listed in `event.chatIds`, and it is the general chat or they are in `Chat.members`. Sending is allowed when the chat has no members stored (the case of the general chat of an event) or when the user is in `Chat.members`.

## Behaviour

1. The screen is opened by tapping a row of [[Chats overview]].
2. On every `ON_RESUME` the screen calls `loadChat()`; on every `ON_PAUSE` it calls `stopPolling()`.
3. **Loading.** Until the chat is loaded for the first time, a centred spinner is shown. Later reloads keep the messages on screen.
4. **Top bar.** It shows the stored chat name (`Chat.name`), or "General" (`chat_default_title`) before the chat is loaded, a back arrow, and an info button ("Chat details") that opens [[Chat details]].
5. **Empty chat.** A loaded chat without messages shows "No messages yet. Start the conversation!" (`chat_empty`).
6. **Messages.** Messages are grouped by the local date of `sentAt` (in the zone stored with the message). Each group starts with a centred header: "TODAY" (`chat_today`) for today's date, otherwise the date formatted `EEE d MMM` in upper case. Under it, one row per message, oldest first:
   - A message of the signed-in user is aligned to the end, in a `primaryContainer` bubble, with the avatar after the bubble. Its author label is "You" (`chat_author_you`).
   - A message of someone else is aligned to the start, in a `surfaceContainerLow` bubble, with the avatar before it. Its author label is the author's first name (`User.name`), or the raw `authorId` if the user was not found.
   - Above the bubble, "`<author>` · `<HH:mm>`" in upper case.
   - The avatar is shown only if the author's `User` was loaded.
   - A text message shows its text. A message with an image shows the image and, if any, the caption below it: see [[Chat image attachments]].
   - A `MessageContent.Voice` message shows the shared `VoiceNotePlayer` (play or pause button, waveform, duration) without a bubble. Only the message that plays or is paused shows how far it was played. Tapping or dragging the waveform moves to that position. A playback that fails shows "Couldn't play this voice note. Check your connection." above the messages, with a "Retry" that plays that message again; it goes away once a voice message plays, or if the message is deleted. See [[Voice notes and audio]].
7. **Updates.** After a successful load, the ViewModel polls the chat every 3 seconds while the screen is resumed and replaces the shown chat when it differs. A failed poll shows "Could not refresh the chat. Try again." (`chat_refresh_failed`) unless another error is shown; the next poll that succeeds clears it. There is no Firestore listener.
8. **Input bar.** At the bottom: an image button (`chat_attach_image`), a microphone button (`voice_note_record`), a single-line text field with the placeholder "Type a message…" (`chat_input_placeholder`), and a send icon inside the field. Under the field, a counter shows the length out of 1000 (`CHAT_MESSAGE_MAX_LENGTH`); longer text is cut. The text field is enabled when `canSend` is true; the image and microphone buttons also need a connection. The send icon is enabled when `canSend` is true and the text is not blank or an image is selected; with an image selected it also needs a connection.
9. **Sending text.** Tapping send calls `sendMessage(MessageContent.Text(text))` with the trimmed text. The field is cleared once the message is stored, and keeps its text after a failure. While the message is being sent, the text field, the image button, the microphone button and the send icon are all disabled (the field and the buttons follow `canSend`, which is false during a send; the image removal follows `isSending`), and they are enabled again when the send ends, also after a failure. On success the message is added to the list and the chat is fetched again from the repository.
10. **Voice message.** The microphone button replaces the input bar with the shared `VoiceNoteRecordBar` ("Hold to record"). The first press asks for the microphone permission if it is missing. Holding the button records and releasing it stops; the dialog "Send this voice message?" (`chat_voice_send_title`) then offers "Send", greyed out offline, and "Cancel", which drops the recording. After a send or a cancel the input bar comes back. System back leaves the voice mode and drops a recording that runs or waits. After a failed send the bar stays, with "Voice note not sent. Check your connection." and "Retry", which uploads the same recording again; system back drops the recording and brings the input bar back. See [[Recording a voice note]] for the bar and its notices.
11. **Deleting a message.** Holding one of my messages highlights it, fades the others and replaces the input bar with `ChatDeleteSheet`: "Delete this message?", "It is removed for everyone in the chat. This cannot be undone.", "Keep it" and "Delete". A tap in the list or system back keeps the message. Screen readers get the same through the action "Delete message" (`chat_delete_message`). Deleting a voice message also deletes its audio file. Messages cannot be edited.
12. **Errors.** An error is shown as a red line at the top of the body with the compact shared `RetryButton` ("Retry", `action_retry`):
    - load failure: "Could not load the chat. Try again." (`chat_load_failed`) if no chat was ever loaded; the body below the error is then empty and sending is disabled. With a chat already shown, it is "Could not refresh the chat. Try again.". Retry loads again.
    - send failure: "Could not send the message. Try again." (`chat_send_failed`). Retry sends the failed message again, with the same id (`retry()` uses `lastFailedMessage`).
    - full chat: "This chat is full. Ask an organizer to create a new chat." (`chat_document_full`), when the chat document reached the size limit of Firestore.
    - deletion failure: "Could not delete the message. Try again." (`chat_delete_message_failed`). Retry deletes the message again.
    - With an image still selected in the input bar, Retry sends the image again instead: see [[Chat image attachments]].
    - Offline, Retry is greyed out for a deletion error or while an image is selected; it comes back by itself once online. Retry of any other error stays active (a load reads the cache, a text send is queued).
13. **Losing access.** When a load, a poll, a send or a deletion finds that the user may no longer open the chat, or that the chat or its event no longer exists, the messages disappear, "You no longer have access to this chat." (`chat_access_lost`) is shown, polling stops, and the screen calls `onBack` after 1.5 seconds.
14. **Sending not allowed.** If the chat has a non-empty member list that does not contain the user (possible only for a general chat with stored members), the text field, the buttons and the send icon are disabled. No message explains why.
15. **Leaving.** The back arrow and system back call `onBack`. With a text typed or an image selected, they first ask "Leave this chat and lose your unsent message?" with "Leave" and "Stay".

When the messages change, `ChatMessagesList` scrolls to the newest message with `listState.animateScrollToItem(lastIndex)` (counting the date headers), unless a message is held, so an arriving message does not scroll the held one away. When a message is held, the list scrolls so that it stays visible above the sheet. When a playback fails, it scrolls the same way so that the message that failed, or the held one if any, stays visible under the error. If that message was already off the screen, the list does not move.

## Offline

- The chat is read from the cache. If it was never loaded on the phone, the load failure is shown.
- A text message can be sent: it is kept on the phone, shown at once like any other message, with no mark that it waits, and sent on reconnect in the order written. If it is refused then (the author can no longer write in the chat, or the chat is full or gone), it disappears from the chat and nothing tells the user. See Offline in [[Chat model]].
- An image or a voice message cannot be sent: the image and microphone buttons are disabled, and an image already selected stays but cannot be sent.
- Holding one of my messages still opens the delete sheet. "Delete" is greyed out with "Needs a connection." (`offline_needs_server`, `OfflineReason.NEEDS_SERVER`) under it, and comes back by itself once online. "Keep it" always works. Deleting is a Firestore transaction, so it needs the server.

## Screen

File `app/src/main/java/com/android/festivar/ui/chat/ChatScreen.kt`.

- `ChatScreen(viewModel, modifier, onBack, onOpenChatDetails, chatTitle = stringResource(R.string.chat_default_title), launchPhotoPicker = null)`: collects `viewModel.uiState` and `viewModel.voiceNoteUiState` with `collectAsStateWithLifecycle`, wires the two lifecycle effects and the effect that leaves when `isChatUnavailable`, computes the title (`uiState.chat?.name?.ifBlank { chatTitle } ?: chatTitle`) and renders `ChatContent` with the functions of the ViewModel. `launchPhotoPicker` replaces the system picker in tests.
- `rememberChatVoiceCallbacks(...)` (internal): the `VoiceNoteCallbacks` of the record bar. It asks for the microphone permission on a press while it is missing, reads it again on `ON_RESUME` if it was refused, and opens the settings of the app.
- `ChatContent(state, currentUserId, modifier, chatTitle, onBack, onOpenChatDetails, onSendMessage, onSendImageMessage, onTogglePlay, onSeek, onRetry, clockToday = LocalDate.now(), launchPhotoPicker, messageDraft, onMessageDraftChange, onDeleteMessage, voiceNoteState, voiceNoteCallbacks)`: a `Scaffold` with a `TopAppBar` (bold title, back arrow, info button), a bottom bar (`ChatDeleteSheet` while a message is held, else the voice bar, else `ChatInputBar`), and a column with `ChatErrorMessage` then `ChatBodyContent`. State held here: `selectedImageUri` and `heldMessageId` (saved over rotation), `pendingImageSend`, `isVoiceRecordingMode`, `showLeaveConfirmation`, and the draft only when `messageDraft` is `null`.
- `ChatDeleteSheet(onConfirm, onKeep)` in `ui/chat/ChatDeleteSheet.kt`: the sheet shown when a message is held. "Delete" is wrapped in `OnlineOnly`, which follows `LocalIsOnline`, so it is greyed out offline.
- Private composables: `ChatErrorMessage`, `ChatBodyContent` (spinner, empty text or list), `ChatMessagesList` (a `LazyColumn`; messages grouped with `groupBy { it.sentAt.toLocalDate() }`, keys `"date_$date"` and `messageId`), `ChatInputBar`.
- `ChatMessageRow(message, authorName, authorUser, isCurrentUser, formattedTime, modifier, onHold, isPlaying, onTogglePlay, position, onSeek)` in `ui/chat/ChatMessageRow.kt` draws one message, using the private `MessageContentColumn`. `onHold` is `null` for a message the user may not delete. `ImageChatMessageRow` in the same file takes the first six parameters and only calls `ChatMessageRow`; it is used only by previews.
- Shared components used: `Avatar` (`ui/components/people`), `formatDate` and `formatTime` (`ui/components/datetime`), `FestivarBackButton` and `FixedBottomBar` (`ui/components/layout`), `FestivarSheet`, `FestivarConfirmDialog`, `RetryButton`, `rememberActionGuard` (a second tap on send does nothing), `OnlineOnly`. See [[Shared components]]. Images are drawn with Glide's `GlideImage`.
- Test tags: `ChatScreenTestTags` (`SCREEN`, `BACK_BUTTON`, `TITLE`, `LOADING`, `ERROR`, `MESSAGE_LIST`, `INPUT_FIELD`, `SEND_BUTTON`, `ATTACH_IMAGE_BUTTON`, `EMPTY_CHAT`, `DETAILS_BUTTON`, `dateHeader(dateString)`), `ChatDeleteSheetTestTags` (`CONFIRM`, `KEEP`) and `ChatMessageTestTags` (`MESSAGE_ROW`, `MESSAGE_TEXT`, `MESSAGE_IMAGE`, `MESSAGE_IMAGE_FAILURE`, `AUTHOR_TIME`, `AVATAR`, `FULL_SCREEN_IMAGE`, `CLOSE_IMAGE_BUTTON`).
- Previews: `ChatScreenPreview`, `ChatDeleteSheetPreview`, `IncomingMessagePreview`, `OutgoingMessagePreview`, `IncomingImageMessagePreview`, `OutgoingImageMessagePreview`.

## ViewModel

`ChatViewModel(eventId: String, chatId: String, dataRepository: DataRepository, currentUserId: String, clock: Clock = Clock.systemDefaultZone(), ioDispatcher: CoroutineDispatcher = Dispatchers.IO, voiceNoteServices: VoiceNoteServices? = null)` in `ui/chat/ChatViewModel.kt`. `currentUserId` is public and read by the screen.

It takes `dataRepository.chatRepository` (`ChatRepository`), `dataRepository.usersRepository` (`UsersRepository`), `dataRepository.eventsRepository` (`EventsRepository`) and `dataRepository.imageStorage` (`ImageStorage`). The constructor throws `IllegalStateException("Chat repository is not configured.")` if `chatRepository` is `null`, and `IllegalArgumentException` if `eventId`, `chatId` or `currentUserId` is blank. Without `voiceNoteServices`, nothing can be recorded or played.

`ChatUiState`:

| Field | Meaning |
|---|---|
| `chat: Chat? = null` | The loaded chat. |
| `authors: Map<String, User> = emptyMap()` | Users by uid, for the members and the message authors. |
| `isLoading: Boolean = true` | The first load is running. |
| `isSending: Boolean = false` | A text or an image is being sent, or a message deleted. A voice message being sent is in `voiceNoteUiState`. |
| `errorMsg: Int? = null` | String resource of the last load, refresh, send or deletion failure. |
| `isMember: Boolean = false` | `currentUserId` is in `chat.members`. |
| `canAccessChat: Boolean = true` | `false` once the access is lost. |
| `isChatUnavailable: Boolean = false` | The access is lost or the chat is gone; the screen leaves. |
| `messageDraft: String = ""` | The text typed, at most 1000 characters. |
| `retryImageSend: Boolean = false` | The last image send failed and can be tried again. The screen does not read it. |
| `canSend` (computed) | `chat != null && canAccessChat && !isLoading && !isSending && (chat.members.isEmpty() \|\| isMember)`. |

Functions:

- `loadChat()`: returns if a message is being sent or deleted or a load is already running. Sets `isLoading` to `true` only when no chat is loaded yet. Reads the chat with the private `getAuthorizedChat()`, then the users with `getAuthorsSkippingMissing` (`ui/chat/ChatFetch.kt`; a user who no longer exists is left out) for the distinct ids of the members and the message authors. On success it clears `lastFailedMessage`, updates `chat`, `authors`, `isMember`, sets `isLoading = false`, `errorMsg = null`, and calls `startPolling()`. A `CancellationException` is rethrown; any other exception is logged and sets `isLoading = false` and `errorMsg` (`chat_load_failed`, or `chat_refresh_failed` with a chat already shown).
- `getAuthorizedChat()` (private): reads the event, then the chat, and throws the private `ChatUnavailableException` if the user may not open it (the conditions at the top of this note) or if the chat belongs to another event. Wherever it is called, this exception and a `NoSuchElementException` lead to `closeUnavailableChat()`, which clears the chat and sets `isChatUnavailable = true` and `errorMsg = R.string.chat_access_lost`.
- `startPolling()`: if no poll job is active, launches a loop in `viewModelScope` that waits 3 seconds and runs the private `pollChatUpdate()`, until the chat is unavailable. That function skips its turn while `isSending`, reads the chat and its users, and updates the state only when the chat differs from the shown one or a refresh error is shown. A failure sets `chat_refresh_failed`, unless another error is shown.
- `stopPolling()`: cancels the poll job. Also called from `onCleared()`, which also cancels a recording, deletes its file and releases the player.
- `retry()`: resends `lastFailedMessage` if there is one, otherwise deletes `lastFailedDeleteMessageId` again with `deleteMessage` if there is one, otherwise calls `loadChat()`.
- `updateMessageDraft(text)`: sets `messageDraft`, cut to 1000 characters.
- `sendMessage(content: MessageContent)`: trims a text and cuts it to 1000 characters (a blank text without image only sets `errorMsg = R.string.chat_empty_message`), builds `ChatMessage(messageId = chatRepository.getNewUid(), authorId = currentUserId, sentAt = ZonedDateTime.now(clock), content)`, and returns if `canSend` is false. It then sets `isSending = true`, `errorMsg = null`, clears the last failed message and deletion, checks the access with `getAuthorizedChat()` and calls `chatRepository.addMessage(chatId, message)`.
  - On a `ChatDocumentFullException`: stores the message in `lastFailedMessage` and sets `errorMsg = R.string.chat_document_full`.
  - On another failure: reads the chat again; if it holds the message, the send counts as a success. Otherwise stores the message in `lastFailedMessage`, sets `isSending = false`, `errorMsg = R.string.chat_send_failed`.
  - On success (`completeMessageSend`): adds the message to the chat in the state and clears the draft if it is the text just sent. Then it reads the chat and its users again, replaces `chat`, `authors` and `isMember` and sets `isSending = false`; a failure of this refresh sets `errorMsg = R.string.chat_refresh_failed`.
  - Cancellation resets `isSending` and is rethrown.
- `sendImageMessage(uri, contentResolver, cacheDir, text = "")`: see [[Chat image attachments]].
- `deleteMessage(messageId)`: returns unless the message is in the chat, its author is the current user and `canSend` is true. Sets `isSending = true`, checks the access and calls `DataRepository.deleteMessage(chatId, messageId)`, then removes the message from the state. A message already gone counts as deleted. On a failure it reads the chat again to see whether the message is gone; if not, it keeps the id in `lastFailedDeleteMessageId` and sets `errorMsg = R.string.chat_delete_message_failed`.
- `startRecording()`, `finishRecording()`, `cancelSendVoice()`, `retryVoice()`, `dismissRecordingFailed()`, `onMicPermissionResult(granted)`: the recording, held in the ViewModel until it is sent or dropped.
- `confirmSendVoice()`: uploads the recording with `AudioRepository.upload(audio, chatId, subFolder = "chat")` (`audio/chat/<chatId>/` in Firebase Storage), then calls `chatRepository.addMessage` with a `MessageContent.Voice` and adds the message to the state. It does not check the access first. On a failure or a cancellation the uploaded file is deleted; after a failure the recording is kept for the retry.
- `togglePlay(audioUrl)` and `seekTo(audioUrl, position)`: play, pause or move the voice message at this URL, through `VoiceNotePlayback`.

State is exposed as `StateFlow<ChatUiState>` from a `MutableStateFlow`. `voiceNoteUiState: StateFlow<VoiceNoteUiState>` combines the states of the recorder, the recording waiting or being sent, and the player; its `note` is always `null`. Jobs: `loadJob`, `pollJob`.

## Model

- `Chat`, `ChatMessage`, `MessageContent.Text`, `MessageContent.Voice`: see [[Chat model]].
- `ChatRepository.getChat(chatId)` (throws `NoSuchElementException` if missing), `ChatRepository.getNewUid()`, `ChatRepository.addMessage(chatId, message)` (throws `NoSuchElementException` if the chat is missing, `IllegalArgumentException` if the message id is already used, `ChatDocumentFullException` if the chat document is full).
- `DataRepository.deleteMessage(chatId, messageId)`: deletes the message and, for a voice message, its audio file. See [[Data repository]].
- `EventsRepository.getEvent(eventId)`, `Event.roles`, `Event.canAct` and `Event.chatIds` decide the access. See [[Events]].
- `UsersRepository.getUser(uid)`: see [[Profile and users]]. The author name and avatar come from these stored users.

## Navigation

- Route `"${AppScreens.Chat.name}/{eventId}/{chatId}"`, built with `AppScreens.chat(eventId, chatId)`. Arguments `eventId` (string, must not be blank) and `chatId` (string); a missing `chatId` throws `IllegalArgumentException("chatId argument is required")` (`requireChatId`).
- Declared in `chatGraph`, wrapped in `RequireSignedIn`; the ViewModel is created with `ChatViewModel(eventId, chatId, dataRepository, firebaseUser.uid, voiceNoteServices = voiceNoteServices())`, where `voiceNoteServices` is a parameter of `chatGraph` given by `MainActivity`.
- Reached from `ChatsOverviewNavigator.onSelectChat`.
- `onBack` pops the back stack only while this screen's entry is the current one. `onOpenChatDetails` navigates to `AppScreens.chatDetails(eventId, chatId)` under the same condition.

## Files

- `app/src/main/java/com/android/festivar/ui/chat/ChatScreen.kt`
- `app/src/main/java/com/android/festivar/ui/chat/ChatMessageRow.kt`
- `app/src/main/java/com/android/festivar/ui/chat/ChatDeleteSheet.kt`
- `app/src/main/java/com/android/festivar/ui/chat/ChatViewModel.kt`
- `app/src/main/java/com/android/festivar/ui/chat/ChatFetch.kt`
- `app/src/main/java/com/android/festivar/navigation/chat/ChatNavGraph.kt`
- `app/src/main/res/values/strings_chat.xml`

## Related

- [[Chat]]
- [[Chats overview]]
- [[Chat image attachments]]
- [[Chat details]]
- [[Chat model]]
- [[Offline changes]]
- [[Events]]
- [[Voice notes and audio]]
- [[Profile and users]]
- [[Shared components]]
- [[Navigation and app shell]]
- [[Data repository]]
