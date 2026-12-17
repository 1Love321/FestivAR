// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.voicenote

import com.android.festivar.model.audio.PendingRecording
import com.android.festivar.model.audio.PlayerState
import com.android.festivar.model.audio.RecorderState
import com.android.festivar.model.voicenote.VoiceNote
import java.time.Duration

/**
 * Everything the voice note section of a task shows. The chat uses it too, for its record bar and
 * for the player of its voice messages.
 *
 * There is no `errorMsg` on purpose. The errors are a closed set that call for different actions
 * (retry the sending, retry the playback, open the settings), so the state names them with flags,
 * and the section picks the localized text and the action of each one. A message string could not
 * tell the section which action to offer, and would put UI text in the state.
 *
 * @property note The voice note of the task, or `null` if it has none. Always `null` in the chat.
 * @property canManage Whether the current user can record and delete: whoever may edit the task,
 *   and everybody in the chat. The other users can only listen.
 * @property recorder What the recorder is doing, to show the timer. It is [RecorderState.Failed]
 *   after a recording that could not start or be finished, or that failed while it was made, read
 *   by [recordingFailed].
 * @property pending The recording that waits to be sent or is being sent, or `null` if there is
 *   none.
 * @property player What the player is doing.
 * @property sendFailed Whether the last recording could not be sent: its upload failed, or saving
 *   it in the task or in the chat did.
 * @property micDenied Whether the microphone permission is refused, so the user cannot record.
 * @property showDeleteConfirm Whether the dialog asking to confirm the deletion is open.
 * @property position How far the player is, whatever note it plays. The screen reads
 *   [playedPosition].
 */
data class VoiceNoteUiState(
    val note: VoiceNote? = null,
    val canManage: Boolean = false,
    val recorder: RecorderState = RecorderState.Idle,
    val pending: PendingRecording? = null,
    val player: PlayerState = PlayerState.Idle,
    val sendFailed: Boolean = false,
    val micDenied: Boolean = false,
    val showDeleteConfirm: Boolean = false,
    val position: Duration = Duration.ZERO,
) {
  /**
   * Whether the section has something to show: a note to everybody, or the empty state to a user
   * who can record.
   */
  val isVisible: Boolean
    get() = note != null || canManage

  /** Whether the delete dialog is shown: only a user who manages an existing note can delete it. */
  val showDeleteDialog: Boolean
    get() = canManage && note != null && showDeleteConfirm

  /** Whether the record bar is shown: to a user who can record, while there is no note. */
  val showRecordBar: Boolean
    get() = canManage && note == null

  /**
   * Whether the dialog to send or cancel the recording is shown: while a recording waits for the
   * user who made it.
   */
  val showSendDialog: Boolean
    get() = showRecordBar && waiting != null

  /** The recording that waits for the user to send it, or `null` if there is none. */
  val waiting: PendingRecording.Waiting?
    get() = pending as? PendingRecording.Waiting

  /** The recording being uploaded, or `null` if there is none: the record bar is greyed out. */
  val sending: PendingRecording.Sending?
    get() = pending as? PendingRecording.Sending

  /**
   * Whether the record button works: it does not once the microphone permission is refused, nor
   * while a recording is being sent. The button only exists inside the record bar, so
   * [showRecordBar] already decides who can see it; this only decides if the shown button is
   * enabled. The record bar also greys it out offline, which the screen knows and this state does
   * not.
   */
  val recordEnabled: Boolean
    get() = !micDenied && sending == null

  /**
   * Whether the user is recording right now. Unlike [isPlaying], the recorder is not tied to a note
   * (the player is told which file it plays, the recorder is not), so there is nothing to compare.
   */
  val isRecording: Boolean
    get() = recorder is RecorderState.Recording

  /** The time recorded so far, zero when not recording. */
  val elapsed: Duration
    get() = (recorder as? RecorderState.Recording)?.elapsed ?: Duration.ZERO

  /** Whether the note of the task is playing. */
  val isPlaying: Boolean
    get() = isPlaying(note?.audioUrl)

  /** Whether the note of the task is paused. */
  val isPaused: Boolean
    get() = playerIs<PlayerState.Paused>(note?.audioUrl) { it.audioUrl }

  /** How far the note was played, or `null` if it is neither playing nor paused. */
  val playedPosition: Duration?
    get() = playedPosition(note?.audioUrl)

  /** Whether the note of the task could not be played. */
  val playbackFailed: Boolean
    get() = playerIs<PlayerState.Failed>(note?.audioUrl) { it.audioUrl }

  /**
   * The URL of the audio that could not be played, or `null` if the last playback did not fail. The
   * chat, which has no [note], reads it instead of [playbackFailed].
   */
  val failedAudioUrl: String?
    get() = (player as? PlayerState.Failed)?.audioUrl

  /**
   * Whether the last recording failed: it could not start or be finished, or the recorder failed
   * while recording. Nothing is kept of it. It ends when a new recording starts. Dismissing the
   * notice ends it only for a recording that could not start or be finished: a recorder that failed
   * while recording stays in [RecorderState.Failed].
   */
  val recordingFailed: Boolean
    get() = recorder is RecorderState.Failed

  /**
   * Tells whether an audio is playing. The chat, which has many voice messages and no [note], asks
   * it for each message.
   *
   * @param audioUrl The URL of the audio, or `null` for a message without audio.
   * @return Whether it is playing; always `false` for `null`.
   */
  fun isPlaying(audioUrl: String?): Boolean =
      playerIs<PlayerState.Playing>(audioUrl) { it.audioUrl }

  /**
   * Tells how far an audio was played.
   *
   * @param audioUrl The URL of the audio, or `null` if there is none.
   * @return The time played, or `null` if the audio is neither playing nor paused, or if there is
   *   none.
   */
  fun playedPosition(audioUrl: String?): Duration? = position.takeIf {
    isPlaying(audioUrl) || playerIs<PlayerState.Paused>(audioUrl) { it.audioUrl }
  }

  /**
   * Whether there is an audio at [audioUrl] and the player is in the state [S] for it. [urlOf]
   * reads the URL of that state, as [PlayerState] has none in common.
   */
  private inline fun <reified S : PlayerState> playerIs(
      audioUrl: String?,
      urlOf: (S) -> String,
  ): Boolean = audioUrl != null && (player as? S)?.let(urlOf) == audioUrl
}

/**
 * What the user can do in the voice note section.
 *
 * No callback has a default value, so a caller that forgets one does not compile instead of getting
 * a button that silently does nothing. Previews and tests that do not care about the actions use
 * [NoOp].
 *
 * @property onTogglePlay Plays the note, or pauses/resumes it.
 * @property onSeek Moves the note to a position, when the user taps or drags the waveform.
 * @property onDelete Asks to confirm the deletion, when the user taps the trash.
 * @property onConfirmDelete Deletes the note, once the user confirms.
 * @property onDismissDelete Keeps the note and closes the dialog.
 * @property onRecordStart Starts recording, when the user presses the record button, or asks for
 *   the microphone permission instead while it is not granted.
 * @property onRecordRelease Stops the recording, which then waits to be sent, when the user
 *   releases the button or the gesture is interrupted (the finger is lost, the button is disabled).
 * @property onConfirmSend Sends the waiting recording, once the user confirms.
 * @property onCancelSend Drops the waiting recording instead of sending it. In the chat, it also
 *   drops the one that could not be sent.
 * @property onDismissRecordingFailed Dismisses the notice of a recording that failed.
 * @property onRetry Tries again the last failed action (sending or playing).
 * @property onOpenSettings Opens the settings of the app to turn the microphone on.
 */
class VoiceNoteCallbacks(
    val onTogglePlay: () -> Unit,
    val onSeek: (Duration) -> Unit,
    val onDelete: () -> Unit,
    val onConfirmDelete: () -> Unit,
    val onDismissDelete: () -> Unit,
    val onRecordStart: () -> Unit,
    val onRecordRelease: () -> Unit,
    val onConfirmSend: () -> Unit,
    val onCancelSend: () -> Unit,
    val onDismissRecordingFailed: () -> Unit,
    val onRetry: () -> Unit,
    val onOpenSettings: () -> Unit,
) {
  companion object {
    /** Callbacks that do nothing, only for previews and tests, never for a real screen. */
    val NoOp =
        VoiceNoteCallbacks(
            onTogglePlay = {},
            onSeek = {},
            onDelete = {},
            onConfirmDelete = {},
            onDismissDelete = {},
            onRecordStart = {},
            onRecordRelease = {},
            onConfirmSend = {},
            onCancelSend = {},
            onDismissRecordingFailed = {},
            onRetry = {},
            onOpenSettings = {},
        )
  }
}
