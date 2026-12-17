// Co-authored-by: Gemini
// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.chat

import android.content.ContentResolver
import android.net.Uri
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.android.festivar.R
import com.android.festivar.model.audio.Audio
import com.android.festivar.model.audio.AudioRepository
import com.android.festivar.model.audio.PendingRecording
import com.android.festivar.model.audio.PlayerState
import com.android.festivar.model.audio.RecorderState
import com.android.festivar.model.chat.CHAT_MESSAGE_MAX_LENGTH
import com.android.festivar.model.chat.Chat
import com.android.festivar.model.chat.ChatDocumentFullException
import com.android.festivar.model.chat.ChatMessage
import com.android.festivar.model.chat.ChatRepository
import com.android.festivar.model.chat.MessageContent
import com.android.festivar.model.datarepository.DataRepository
import com.android.festivar.model.event.Event
import com.android.festivar.model.event.EventsRepository
import com.android.festivar.model.event.role.Permission
import com.android.festivar.model.images.StoredImage
import com.android.festivar.model.user.User
import com.android.festivar.model.user.UsersRepository
import com.android.festivar.model.voicenote.VoiceNote
import com.android.festivar.ui.task.details.VoiceNotePlayback
import com.android.festivar.ui.task.details.VoiceNoteServices
import com.android.festivar.ui.voicenote.VoiceNoteUiState
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.Clock
import java.time.Duration
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val LOG_TAG = "ChatViewModel"
private const val MAX_CHAT_IMAGE_SIZE_BYTES = 10L * 1024L * 1024L

/** Time between two polls for new messages while the chat is open. */
private val PollInterval = 3.seconds

private class ChatImageTooLargeException : IOException()

private class ChatUnavailableException : Exception()

/**
 * UI state of the chat screen.
 *
 * @property chat The loaded chat, or `null` until loaded or once it is unavailable.
 * @property authors The members of the chat and the authors of its messages, by their user ID. A
 *   user who no longer exists is not in it.
 * @property isLoading Whether the chat is being loaded for the first time.
 * @property isSending Whether a text or an image is being sent, or a message deleted. A voice
 *   message being sent is in [VoiceNoteUiState] instead.
 * @property errorMsg The string resource of the latest chat action failure, or `null`.
 * @property isMember Whether the current user is a member of the chat.
 * @property canAccessChat Whether the user may see the chat. `true` until a read of the chat proves
 *   otherwise.
 * @property isChatUnavailable Whether the chat or its event no longer exists, or the user may no
 *   longer see the chat; the screen is then left.
 * @property messageDraft The text typed and not sent yet.
 * @property retryImageSend Whether the last failure is an image that can be sent again.
 */
data class ChatUiState(
    val chat: Chat? = null,
    val authors: Map<String, User> = emptyMap(),
    val isLoading: Boolean = true,
    val isSending: Boolean = false,
    @param:StringRes val errorMsg: Int? = null,
    val isMember: Boolean = false,
    val canAccessChat: Boolean = true,
    val isChatUnavailable: Boolean = false,
    val messageDraft: String = "",
    val retryImageSend: Boolean = false,
) {
  /**
   * Whether messages can be sent: the chat is loaded and accessible, nothing is being sent, and the
   * user is a member of the chat, or the chat lists no member.
   */
  val canSend: Boolean
    get() =
        chat != null &&
            canAccessChat &&
            !isLoading &&
            !isSending &&
            (chat.members.isEmpty() || isMember)

  /** Whether the current error has a safe retry action. */
  val canRetry: Boolean
    get() {
      val err = errorMsg ?: return false
      return !isChatUnavailable &&
          err != R.string.chat_document_full &&
          err != R.string.chat_empty_message &&
          err != R.string.chat_image_too_large
    }
}

/**
 * ViewModel for the chat screen.
 *
 * Loads the chat with its members and authors, refreshes it while the screen is shown, sends text,
 * image and voice messages, deletes those of the user, and plays the voice messages. The right of
 * the user to see the chat is read again before each load, refresh, deletion and sending, except
 * for a voice message.
 *
 * @param eventId Unique identifier of the event that owns the chat. Must not be blank.
 * @param chatId Unique identifier of the chat. Must not be blank.
 * @param dataRepository Gives the repositories of the chats, the events, the users and the images.
 *   It must have one for the chats.
 * @property currentUserId Unique identifier of the signed-in user. Must not be blank.
 * @param clock Clock used for timestamping new text and image messages.
 * @param ioDispatcher Dispatcher on which the picked image is copied to a file.
 * @param voiceNoteServices Records, stores and plays the voice messages, or `null` if they can be
 *   neither recorded nor played.
 */
class ChatViewModel(
    private val eventId: String,
    private val chatId: String,
    private val dataRepository: DataRepository,
    val currentUserId: String,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val voiceNoteServices: VoiceNoteServices? = null,
) : ViewModel() {

  private val chatRepository: ChatRepository =
      dataRepository.chatRepository
          ?: throw IllegalStateException("Chat repository is not configured.")
  private val usersRepository: UsersRepository = dataRepository.usersRepository
  private val eventsRepository: EventsRepository = dataRepository.eventsRepository
  private val imageStorage = dataRepository.imageStorage
  private val recorder = voiceNoteServices?.recorder
  private val player = voiceNoteServices?.player

  private val _recorderState = recorder?.state ?: MutableStateFlow(RecorderState.Idle)
  private val _playerState = player?.state ?: MutableStateFlow(PlayerState.Idle)
  private val _pendingRecording = MutableStateFlow<PendingRecording?>(null)
  private val _micDenied = MutableStateFlow(false)
  private val _recordingFailed = MutableStateFlow(false)
  private val _sendFailed = MutableStateFlow(false)

  private var heldAudio: Audio? = null
  private var activeAudioUrl: String? = null
  private val voicePlayback = voiceNoteServices?.let {
    VoiceNotePlayback(it.player) { activeAudioUrl }
  }

  /**
   * The state of the voice bar and of the player: the recording made, waiting or being sent, and
   * how far the voice message that plays is.
   */
  val voiceNoteUiState: StateFlow<VoiceNoteUiState> =
      combine(
              combine(_recorderState, _pendingRecording, _playerState) { r, p, pl ->
                Triple(r, p, pl)
              },
              combine(_micDenied, _recordingFailed, _sendFailed) { m, rf, sf -> Triple(m, rf, sf) },
          ) { t1, t2 ->
            VoiceNoteUiState(
                note = null,
                canManage = true,
                recorder = if (t2.second) RecorderState.Failed else t1.first,
                pending = t1.second,
                player = t1.third,
                sendFailed = t2.third,
                micDenied = t2.first,
                showDeleteConfirm = false,
            )
          }
          // How far the player is, so that the voice message that plays shows its progress.
          .combine(voicePlayback?.position ?: flowOf(Duration.ZERO)) { uiState, position ->
            uiState.copy(position = position)
          }
          .stateIn(viewModelScope, SharingStarted.Eagerly, VoiceNoteUiState())

  /**
   * Starts recording a voice message, and drops a recording that could not be sent. Does nothing
   * while a recording runs, waits or is being sent, or without voice note services. A failure shows
   * in [voiceNoteUiState].
   */
  fun startRecording() {
    if (_pendingRecording.value != null || _recorderState.value is RecorderState.Recording) return
    val rec = recorder ?: return
    try {
      rec.start()
      _recordingFailed.value = false
      _sendFailed.value = false
      dropHeldAudio()
    } catch (e: Exception) {
      Log.e(LOG_TAG, "Error starting voice recording", e)
      _recordingFailed.value = true
    }
  }

  /**
   * Stops the recording, which then waits for [confirmSendVoice] or [cancelSendVoice]. Does nothing
   * if nothing is being recorded. A failure shows in [voiceNoteUiState].
   */
  fun finishRecording() {
    if (_recorderState.value !is RecorderState.Recording) return
    val rec = recorder ?: return
    try {
      val audio = rec.stop()
      heldAudio = audio
      _pendingRecording.value = PendingRecording.Waiting(audio.duration, audio.waveform)
    } catch (e: Exception) {
      Log.e(LOG_TAG, "Error finishing voice recording", e)
      _recordingFailed.value = true
    }
  }

  /**
   * Uploads the recording and sends it as a voice message. Does nothing without a recording. After
   * a failure, the uploaded file is deleted and the recording is kept for [retryVoice].
   */
  fun confirmSendVoice() {
    val audio = heldAudio ?: return
    val services = voiceNoteServices ?: return
    val storage = services.storage
    val newId = services.newId()
    val now = services.now()

    _pendingRecording.value = PendingRecording.Sending(audio.duration)
    _sendFailed.value = false

    viewModelScope.launch {
      var url: String? = null
      try {
        url = storage.upload(audio, chatId, subFolder = "chat")
        val voiceNote =
            VoiceNote(
                id = newId,
                audioUrl = url,
                duration = audio.duration,
                createdAt = now,
                waveform = audio.waveform,
            )
        val messageContent = MessageContent.Voice(voiceNote)
        val messageId = chatRepository.getNewUid()
        val message =
            ChatMessage(
                messageId = messageId,
                authorId = currentUserId,
                sentAt = now,
                content = messageContent,
            )
        chatRepository.addMessage(chatId, message)
        val currentChat = _uiState.value.chat
        if (currentChat != null) {
          val updatedChat = currentChat.addMessage(message)
          _uiState.update { it.copy(chat = updatedChat) }
        }
        dropHeldAudio()
        _pendingRecording.value = null
      } catch (e: CancellationException) {
        cancelCleanupUploadedVoice(url, storage)
        throw e
      } catch (e: Exception) {
        Log.e(LOG_TAG, "Error sending voice message", e)
        url?.let { uploadedUrl ->
          withContext(NonCancellable) {
            try {
              storage.delete(uploadedUrl)
            } catch (e: Exception) {
              Log.w(LOG_TAG, "Failed to delete uploaded audio during send failure: $uploadedUrl", e)
            }
          }
        }
        _pendingRecording.value = null
        _sendFailed.value = true
      }
    }
  }

  private suspend fun cancelCleanupUploadedVoice(url: String?, storage: AudioRepository) {
    url?.let { uploadedUrl ->
      withContext(NonCancellable) {
        try {
          storage.delete(uploadedUrl)
        } catch (e: Exception) {
          Log.w(LOG_TAG, "Failed to delete uploaded audio during cancellation: $uploadedUrl", e)
        }
      }
    }
    _pendingRecording.value = null
    dropHeldAudio()
  }

  /** Drops the recording that waits to be sent. Does nothing once it is being sent. */
  fun cancelSendVoice() {
    if (_pendingRecording.value is PendingRecording.Waiting) {
      dropHeldAudio()
      _pendingRecording.value = null
    }
  }

  /**
   * Sends the recording again if its sending failed, or starts a new one if the recording failed.
   */
  fun retryVoice() {
    if (_sendFailed.value) {
      _sendFailed.value = false
      confirmSendVoice()
    } else if (_recordingFailed.value) {
      _recordingFailed.value = false
      startRecording()
    }
  }

  /** Clears the failure of the recording, and cancels a recording that runs. */
  fun dismissRecordingFailed() {
    _recordingFailed.value = false
    recorder?.cancel()
  }

  /**
   * Keeps whether the app may use the microphone.
   *
   * @param granted Whether the microphone permission is granted.
   */
  fun onMicPermissionResult(granted: Boolean) {
    _micDenied.value = !granted
  }

  /**
   * Plays a voice message, or pauses or resumes it if it is the one in the player.
   *
   * @param audioUrl The URL of the audio of the voice message.
   */
  fun togglePlay(audioUrl: String) {
    activeAudioUrl = audioUrl
    voicePlayback?.toggle()
  }

  /**
   * Moves a voice message to a position. A message that is neither playing nor paused is loaded
   * paused there, so that its play button plays it from there.
   *
   * @param audioUrl The URL of the audio of the voice message.
   * @param position The position to move to, from the start of the message.
   */
  fun seekTo(audioUrl: String, position: Duration) {
    activeAudioUrl = audioUrl
    voicePlayback?.seekTo(position)
  }

  private fun dropHeldAudio() {
    val file =
        heldAudio?.file
            ?: run {
              heldAudio = null
              return
            }
    if (file.exists() && !file.delete()) {
      Log.w(LOG_TAG, "Could not delete temporary recording file")
    }
    heldAudio = null
  }

  init {
    require(eventId.isNotBlank()) { "eventId must not be blank" }
    require(chatId.isNotBlank()) { "chatId must not be blank" }
    require(currentUserId.isNotBlank()) { "currentUserId must not be blank" }
  }

  private val _uiState = MutableStateFlow(ChatUiState())
  /** The state of the conversation, read by the screen. */
  val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

  private var loadJob: Job? = null
  private var pollJob: Job? = null
  private var lastFailedMessage: ChatMessage? = null
  private var lastFailedDeleteMessageId: String? = null

  /**
   * Loads the chat and the user profiles of its members and message authors, then starts polling.
   * Does nothing while a message is being sent or deleted, or while a load runs.
   */
  fun loadChat() {
    if (_uiState.value.isSending || loadJob?.isActive == true) return
    loadJob = viewModelScope.launch {
      _uiState.update { it.copy(isLoading = (_uiState.value.chat == null)) }
      try {
        val chat = getAuthorizedChat()
        val userIds = (chat.members + chat.messages.map { it.authorId }).distinct()
        val authorsMap = usersRepository.getAuthorsSkippingMissing(userIds, LOG_TAG)
        val isMember = chat.members.contains(currentUserId)

        lastFailedMessage = null
        _uiState.update {
          it.copy(
              chat = chat,
              authors = authorsMap,
              isLoading = false,
              errorMsg = null,
              isMember = isMember,
              canAccessChat = true,
              isChatUnavailable = false,
              retryImageSend = false,
          )
        }
        startPolling()
      } catch (e: ChatUnavailableException) {
        closeUnavailableChat()
      } catch (e: NoSuchElementException) {
        closeUnavailableChat()
      } catch (e: CancellationException) {
        _uiState.update { it.copy(isLoading = false) }
        throw e
      } catch (e: Exception) {
        Log.e(LOG_TAG, "Error loading chat $chatId", e)
        _uiState.update {
          it.copy(
              isLoading = false,
              errorMsg =
                  if (it.chat == null) R.string.chat_load_failed else R.string.chat_refresh_failed,
          )
        }
      }
    }
  }

  private suspend fun getAuthorizedChat(): Chat {
    val event = eventsRepository.getEvent(eventId)
    if (!hasChatAccess(event)) throw ChatUnavailableException()
    val chat = chatRepository.getChat(chatId)
    if (
        chat.eventId != eventId ||
            chatId !in event.chatIds ||
            (chatId != eventId && currentUserId !in chat.members)
    ) {
      throw ChatUnavailableException()
    }
    return chat
  }

  private fun hasChatAccess(event: Event): Boolean =
      currentUserId in event.roles && event.canAct(currentUserId, Permission.CAN_SEE_CHAT)

  private fun closeUnavailableChat() {
    lastFailedMessage = null
    lastFailedDeleteMessageId = null
    _uiState.update {
      it.copy(
          chat = null,
          authors = emptyMap(),
          isLoading = false,
          isSending = false,
          errorMsg = R.string.chat_access_lost,
          isMember = false,
          canAccessChat = false,
          isChatUnavailable = true,
          retryImageSend = false,
      )
    }
  }

  /**
   * Starts reading the chat again periodically, until [stopPolling] or until it is unavailable.
   * Does nothing if it already runs.
   */
  fun startPolling() {
    if (pollJob?.isActive == true) return
    pollJob = viewModelScope.launch {
      while (!_uiState.value.isChatUnavailable) {
        delay(PollInterval)
        pollChatUpdate()
      }
    }
  }

  private suspend fun pollChatUpdate() {
    if (!canPollChatUpdate()) return
    try {
      val chat = getAuthorizedChat()
      val userIds = (chat.members + chat.messages.map { it.authorId }).distinct()
      val authorsMap = usersRepository.getAuthorsSkippingMissing(userIds, LOG_TAG)
      val isMember = chat.members.contains(currentUserId)

      _uiState.update { state -> reducePollSuccessState(state, chat, authorsMap, isMember) }
    } catch (e: ChatUnavailableException) {
      closeUnavailableChat()
    } catch (e: NoSuchElementException) {
      closeUnavailableChat()
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(LOG_TAG, "Error refreshing chat $chatId", e)
      _uiState.update { state -> reducePollFailureState(state) }
    }
  }

  private fun canPollChatUpdate(): Boolean {
    val state = _uiState.value
    return !state.isSending && !state.isChatUnavailable
  }

  private fun reducePollSuccessState(
      state: ChatUiState,
      chat: Chat,
      authorsMap: Map<String, User>,
      isMember: Boolean,
  ): ChatUiState {
    if (state.isSending) return state
    val needsUpdate = state.chat != chat || state.errorMsg == R.string.chat_refresh_failed
    if (!needsUpdate) return state
    val updatedErrorMsg =
        if (state.errorMsg == R.string.chat_refresh_failed) null else state.errorMsg
    return state.copy(
        chat = chat,
        authors = authorsMap,
        isMember = isMember,
        canAccessChat = true,
        errorMsg = updatedErrorMsg,
    )
  }

  private fun reducePollFailureState(state: ChatUiState): ChatUiState {
    if (state.isSending || state.isChatUnavailable) return state
    val hasOtherError = state.errorMsg != null && state.errorMsg != R.string.chat_refresh_failed
    if (hasOtherError) return state
    return state.copy(errorMsg = R.string.chat_refresh_failed)
  }

  /** Stops periodic polling. */
  fun stopPolling() {
    pollJob?.cancel()
    pollJob = null
  }

  override fun onCleared() {
    stopPolling()
    recorder?.cancel()
    dropHeldAudio()
    voicePlayback?.release()
  }

  /**
   * Sends the last failed message again, or else retries the last failed deletion, or else loads
   * the chat. An image whose upload failed is not kept here: the screen calls [sendImageMessage]
   * again.
   */
  fun retry() {
    val failed = lastFailedMessage
    val failedDelete = lastFailedDeleteMessageId
    when {
      failed != null -> sendMessage(failed)
      failedDelete != null -> deleteMessage(failedDelete)
      else -> loadChat()
    }
  }

  /**
   * Updates the message draft.
   *
   * @param text The new draft, cut after [CHAT_MESSAGE_MAX_LENGTH] characters.
   */
  fun updateMessageDraft(text: String) {
    _uiState.update { it.copy(messageDraft = text.take(CHAT_MESSAGE_MAX_LENGTH)) }
  }

  /**
   * Sends a message. A blank text is refused with an error, and nothing is sent while
   * [ChatUiState.canSend] is `false`.
   *
   * Generates one message ID before the write, so retries use the same ID.
   *
   * @param content The content of the message. A text is trimmed and cut after
   *   [CHAT_MESSAGE_MAX_LENGTH] characters.
   */
  fun sendMessage(content: MessageContent) {
    val normalizedContent =
        when (content) {
          is MessageContent.Text -> {
            if (content.imageUrl == null && content.text.isBlank()) {
              _uiState.update { it.copy(errorMsg = R.string.chat_empty_message) }
              return
            }
            content.copy(text = content.text.trim().take(CHAT_MESSAGE_MAX_LENGTH))
          }
          is MessageContent.Voice -> content
        }
    val message =
        ChatMessage(
            messageId = chatRepository.getNewUid(),
            authorId = currentUserId,
            sentAt = ZonedDateTime.now(clock),
            content = normalizedContent,
        )
    sendMessage(message)
  }

  private fun sendMessage(message: ChatMessage) {
    if (!beginSending()) return
    lastFailedMessage = null
    lastFailedDeleteMessageId = null
    viewModelScope.launch { performMessageSend(message) }
  }

  private suspend fun performMessageSend(message: ChatMessage) {
    var alreadyStored: Chat? = null
    try {
      getAuthorizedChat()
      chatRepository.addMessage(chatId, message)
    } catch (e: ChatDocumentFullException) {
      lastFailedMessage = message
      _uiState.update { it.copy(isSending = false, errorMsg = R.string.chat_document_full) }
      return
    } catch (e: ChatUnavailableException) {
      closeUnavailableChat()
      return
    } catch (e: NoSuchElementException) {
      closeUnavailableChat()
      return
    } catch (e: CancellationException) {
      _uiState.update { it.copy(isSending = false) }
      throw e
    } catch (e: Exception) {
      Log.e(LOG_TAG, "Error sending message to chat $chatId", e)
      val verifiedChat = verifyUnconfirmedMessageSent(message) ?: return
      alreadyStored = verifiedChat
    }

    lastFailedMessage = null
    completeMessageSend(message, alreadyStored)
  }

  private suspend fun verifyUnconfirmedMessageSent(message: ChatMessage): Chat? {
    var isClosed = false
    val storedChat =
        verifyMessageSentOnServer(
            messageId = message.messageId,
            onCloseChat = {
              closeUnavailableChat()
              isClosed = true
            },
            onCancelled = { _uiState.update { it.copy(isSending = false) } },
        )
    if (isClosed) return null
    if (storedChat?.messages?.any { it.messageId == message.messageId } != true) {
      lastFailedMessage = message
      _uiState.update { it.copy(isSending = false, errorMsg = R.string.chat_send_failed) }
      return null
    }
    return storedChat
  }

  private suspend fun verifyMessageSentOnServer(
      messageId: String,
      onCloseChat: () -> Unit,
      onCancelled: () -> Unit,
  ): Chat? {
    return try {
      getAuthorizedChat()
    } catch (e: ChatUnavailableException) {
      onCloseChat()
      null
    } catch (e: NoSuchElementException) {
      onCloseChat()
      null
    } catch (e: CancellationException) {
      onCancelled()
      throw e
    } catch (refreshError: Exception) {
      Log.w(LOG_TAG, "Could not verify message $messageId after send failure", refreshError)
      null
    }
  }

  private suspend fun completeMessageSend(
      message: ChatMessage,
      alreadyStored: Chat? = null,
  ) {
    val state = _uiState.value
    val currentChat = state.chat
    if (currentChat == null) {
      closeUnavailableChat()
      return
    }
    val optimisticChat =
        alreadyStored
            ?: if (currentChat.messages.any { it.messageId == message.messageId }) currentChat
            else currentChat.addMessage(message)
    val sentText = (message.content as? MessageContent.Text)?.text
    _uiState.update {
      it.copy(
          chat = optimisticChat,
          isMember = currentUserId in optimisticChat.members,
          messageDraft =
              if (sentText != null && it.messageDraft.trim() == sentText) "" else it.messageDraft,
      )
    }

    try {
      val refreshedChat = alreadyStored ?: getAuthorizedChat()
      val userIds = (refreshedChat.members + refreshedChat.messages.map { it.authorId }).distinct()
      val authors = usersRepository.getAuthorsSkippingMissing(userIds, LOG_TAG)
      _uiState.update {
        it.copy(
            chat = refreshedChat,
            authors = authors,
            isSending = false,
            isMember = currentUserId in refreshedChat.members,
            canAccessChat = true,
            errorMsg = null,
        )
      }
    } catch (e: ChatUnavailableException) {
      closeUnavailableChat()
    } catch (e: NoSuchElementException) {
      closeUnavailableChat()
    } catch (e: CancellationException) {
      _uiState.update { it.copy(isSending = false) }
      throw e
    } catch (e: Exception) {
      Log.w(LOG_TAG, "Error refreshing chat $chatId after sending message", e)
      _uiState.update { it.copy(isSending = false, errorMsg = R.string.chat_refresh_failed) }
    }
  }

  private fun beginSending(): Boolean {
    while (true) {
      val state = _uiState.value
      if (!state.canSend) return false
      if (
          _uiState.compareAndSet(
              state,
              state.copy(isSending = true, errorMsg = null, retryImageSend = false),
          )
      ) {
        return true
      }
    }
  }

  /**
   * Deletes a message authored by the signed-in user. Does nothing for any other message, or while
   * [ChatUiState.canSend] is `false`.
   *
   * @param messageId The unique identifier of the message.
   */
  fun deleteMessage(messageId: String) {
    if (!canDeleteMessage(messageId) || !beginSending()) return
    lastFailedMessage = null
    lastFailedDeleteMessageId = null
    viewModelScope.launch { performMessageDeletion(messageId) }
  }

  private fun canDeleteMessage(messageId: String): Boolean {
    val state = _uiState.value
    val chat = state.chat ?: return false
    val message = chat.messages.firstOrNull { it.messageId == messageId } ?: return false
    return state.canAccessChat && message.authorId == currentUserId
  }

  private suspend fun performMessageDeletion(messageId: String) {
    try {
      val authorizedChat = getAuthorizedChat()
      if (authorizedChat.messages.none { it.messageId == messageId }) {
        removeDeletedMessage(messageId)
        return
      }
      dataRepository.deleteMessage(chatId, messageId)
      removeDeletedMessage(messageId)
    } catch (e: ChatUnavailableException) {
      closeUnavailableChat()
    } catch (e: NoSuchElementException) {
      closeUnavailableChat()
    } catch (e: CancellationException) {
      _uiState.update { it.copy(isSending = false) }
      throw e
    } catch (e: Exception) {
      Log.e(LOG_TAG, "Error deleting message $messageId from chat $chatId", e)
      handleDeleteMessageFailure(messageId)
    }
  }

  private suspend fun handleDeleteMessageFailure(messageId: String) {
    var isClosed = false
    val messageWasDeleted =
        verifyMessageDeletedOnServer(
            messageId = messageId,
            onCloseChat = {
              closeUnavailableChat()
              isClosed = true
            },
            onCancelled = { _uiState.update { it.copy(isSending = false) } },
        )
    if (isClosed) return
    if (messageWasDeleted) {
      removeDeletedMessage(messageId)
      return
    }
    lastFailedDeleteMessageId = messageId
    _uiState.update { it.copy(isSending = false, errorMsg = R.string.chat_delete_message_failed) }
  }

  private suspend fun verifyMessageDeletedOnServer(
      messageId: String,
      onCloseChat: () -> Unit,
      onCancelled: () -> Unit,
  ): Boolean {
    return try {
      getAuthorizedChat().messages.none { it.messageId == messageId }
    } catch (e: ChatUnavailableException) {
      onCloseChat()
      false
    } catch (e: NoSuchElementException) {
      onCloseChat()
      false
    } catch (e: CancellationException) {
      onCancelled()
      throw e
    } catch (refreshError: Exception) {
      Log.w(LOG_TAG, "Could not verify deletion of message $messageId", refreshError)
      false
    }
  }

  private fun removeDeletedMessage(messageId: String) {
    lastFailedDeleteMessageId = null
    _uiState.update { current ->
      val currentChat = current.chat
      current.copy(
          chat =
              currentChat?.let { currentValue ->
                if (currentValue.messages.any { it.messageId == messageId }) {
                  currentValue.deleteMessage(messageId)
                } else {
                  currentValue
                }
              },
          isSending = false,
          errorMsg = null,
      )
    }
  }

  /** Clears [ChatUiState.errorMsg] without discarding a retryable action. */
  fun clearError() {
    _uiState.update { it.copy(errorMsg = null, retryImageSend = false) }
  }

  /**
   * Uploads an image and sends it as a message. The image is refused above 10 MiB. The uploaded
   * image is deleted if the message is not sent, but kept when it cannot be known whether it was.
   * Does nothing while [ChatUiState.canSend] is `false`.
   *
   * @param uri Where the picked image is.
   * @param contentResolver Reads the image and its type from [uri].
   * @param cacheDir Folder where the image is copied before the upload. The copy is deleted at the
   *   end.
   * @param text The caption, trimmed and cut after [CHAT_MESSAGE_MAX_LENGTH] characters, or an
   *   empty text for none.
   */
  fun sendImageMessage(
      uri: Uri,
      contentResolver: ContentResolver,
      cacheDir: File,
      text: String = "",
  ) {
    if (!beginSending()) return
    lastFailedMessage = null
    lastFailedDeleteMessageId = null
    viewModelScope.launch {
      var tempFile: File? = null
      var uploadedImageUrl: String? = null
      try {
        getAuthorizedChat()
        val (storedImage, file) = prepareStoredImage(uri, contentResolver, cacheDir)
        tempFile = file
        uploadedImageUrl = imageStorage.upload(storedImage, "chat")

        val posted = postImageMessage(uploadedImageUrl, text) { uploadedImageUrl = null }
        if (posted) {
          uploadedImageUrl = null
        }
      } catch (e: ChatDocumentFullException) {
        handleImageSendException(uploadedImageUrl, R.string.chat_document_full)
      } catch (e: ChatUnavailableException) {
        uploadedImageUrl?.let { deleteUploadedImage(it) }
        closeUnavailableChat()
      } catch (e: NoSuchElementException) {
        uploadedImageUrl?.let { deleteUploadedImage(it) }
        closeUnavailableChat()
      } catch (e: ChatImageTooLargeException) {
        _uiState.update { it.copy(isSending = false, errorMsg = R.string.chat_image_too_large) }
      } catch (e: CancellationException) {
        uploadedImageUrl?.let { deleteUploadedImage(it) }
        _uiState.update { it.copy(isSending = false) }
        throw e
      } catch (e: Exception) {
        Log.e(LOG_TAG, "Error sending image message to chat $chatId", e)
        handleImageSendException(uploadedImageUrl, R.string.chat_send_failed, retryImageSend = true)
      } finally {
        deleteTempFile(tempFile)
      }
    }
  }

  private suspend fun prepareStoredImage(
      uri: Uri,
      contentResolver: ContentResolver,
      cacheDir: File,
  ): Pair<StoredImage, File> =
      withContext(ioDispatcher) {
        val mimeType =
            contentResolver.getType(uri)?.lowercase(Locale.ROOT)
                ?: throw IOException("Unable to determine selected image type.")
        if (!mimeType.startsWith("image/")) {
          throw IOException("Selected file is not an image.")
        }
        val extension =
            MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType)
                ?: throw IOException("Unsupported selected image type.")

        val file = File.createTempFile("chat_image_", ".$extension", cacheDir)
        try {
          val inputStream =
              contentResolver.openInputStream(uri)
                  ?: throw IOException("Unable to read selected image.")
          inputStream.use { input ->
            file.outputStream().use { output -> copyImageWithSizeLimit(input, output) }
          }
          Pair(StoredImage(file, mimeType), file)
        } catch (e: Exception) {
          deleteTempFile(file)
          throw e
        }
      }

  private suspend fun postImageMessage(
      uploadedImageUrl: String,
      text: String,
      onUnconfirmedNullChat: () -> Unit,
  ): Boolean {
    val messageId = chatRepository.getNewUid()
    val messageContent =
        MessageContent.Text(
            text = text.trim().take(CHAT_MESSAGE_MAX_LENGTH),
            imageUrl = uploadedImageUrl,
        )
    val message =
        ChatMessage(
            messageId = messageId,
            authorId = currentUserId,
            sentAt = ZonedDateTime.now(clock),
            content = messageContent,
        )
    try {
      getAuthorizedChat()
      chatRepository.addMessage(chatId, message)
    } catch (e: ChatDocumentFullException) {
      throw e
    } catch (e: ChatUnavailableException) {
      throw e
    } catch (e: NoSuchElementException) {
      throw e
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      return verifyAndHandleUnconfirmedImageMessage(message, e, onUnconfirmedNullChat)
    }
    completeMessageSend(message)
    return true
  }

  private suspend fun verifyAndHandleUnconfirmedImageMessage(
      message: ChatMessage,
      originalException: Exception,
      onUnconfirmedNullChat: () -> Unit,
  ): Boolean {
    val storedChat =
        try {
          getAuthorizedChat()
        } catch (e: ChatUnavailableException) {
          throw e
        } catch (e: NoSuchElementException) {
          throw e
        } catch (e: CancellationException) {
          throw e
        } catch (refreshError: Exception) {
          Log.w(
              LOG_TAG,
              "Could not verify image message ${message.messageId} after send failure",
              refreshError,
          )
          null
        }
    if (storedChat == null) {
      lastFailedMessage = message
      onUnconfirmedNullChat()
      _uiState.update { it.copy(isSending = false, errorMsg = R.string.chat_send_failed) }
      return false
    }
    if (storedChat.messages.none { it.messageId == message.messageId }) {
      throw originalException
    }
    completeMessageSend(message)
    return true
  }

  private suspend fun handleImageSendException(
      uploadedImageUrl: String?,
      errorResId: Int,
      retryImageSend: Boolean = false,
  ) {
    uploadedImageUrl?.let { deleteUploadedImage(it) }
    _uiState.update {
      it.copy(
          isSending = false,
          errorMsg = errorResId,
          retryImageSend = retryImageSend,
      )
    }
  }

  private suspend fun deleteTempFile(file: File?) {
    file?.let {
      withContext(NonCancellable + ioDispatcher) {
        if (it.exists() && !it.delete()) {
          Log.w(LOG_TAG, "Could not delete temporary chat image file")
        }
      }
    }
  }

  private suspend fun deleteUploadedImage(imageUrl: String) {
    try {
      withContext(NonCancellable) { imageStorage.delete(imageUrl) }
    } catch (e: Exception) {
      Log.e(LOG_TAG, "Could not delete orphaned chat image", e)
    }
  }

  private fun copyImageWithSizeLimit(input: InputStream, output: OutputStream) {
    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
    var copiedBytes = 0L
    while (true) {
      val bytesRead = input.read(buffer)
      if (bytesRead < 0) return
      if (copiedBytes + bytesRead > MAX_CHAT_IMAGE_SIZE_BYTES) {
        throw ChatImageTooLargeException()
      }
      output.write(buffer, 0, bytesRead)
      copiedBytes += bytesRead
    }
  }
}
