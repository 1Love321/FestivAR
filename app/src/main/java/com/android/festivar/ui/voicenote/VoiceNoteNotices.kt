// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.voicenote

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.android.festivar.R
import com.android.festivar.model.audio.PlayerState
import com.android.festivar.ui.components.layout.FixedBottomBar
import com.android.festivar.ui.components.offline.LocalIsOnline
import com.android.festivar.ui.components.states.InfoNote
import com.android.festivar.ui.components.states.InfoNoteButton
import com.android.festivar.ui.components.states.NoticeSnackbar
import com.android.festivar.ui.theme.AppTheme

/**
 * An error of a voice note, shown with the shared snackbar and its action (a Retry by default).
 *
 * @param message The string resource of the error.
 * @param onAction Called when the button is tapped.
 * @param tag The test tag of the notice.
 * @param actionTag The test tag of its button.
 * @param actionLabel The string resource of the text of the button.
 * @param actionEnabled Whether the button can be tapped.
 */
@Composable
internal fun ErrorNotice(
    @StringRes message: Int,
    onAction: () -> Unit,
    tag: String,
    actionTag: String,
    @StringRes actionLabel: Int = R.string.action_retry,
    actionEnabled: Boolean = true,
) {
  NoticeSnackbar(
      message = stringResource(message),
      actionLabel = stringResource(actionLabel),
      onAction = onAction,
      modifier = Modifier.testTag(tag),
      actionModifier = Modifier.testTag(actionTag),
      actionEnabled = actionEnabled,
  )
}

/**
 * The notices above the record bar: the failed send (with a Retry), the failed recording (with a
 * Dismiss), and the information that the microphone is off (with a button to the settings).
 *
 * @param state What the voice note section shows.
 * @param callbacks Where the taps on the buttons of the notices are reported.
 */
@Composable
internal fun ColumnScope.VoiceNoteOwnerNotices(
    state: VoiceNoteUiState,
    callbacks: VoiceNoteCallbacks,
) {
  if (state.sendFailed) {
    ErrorNotice(
        message = R.string.voice_note_send_failed,
        onAction = callbacks.onRetry,
        tag = VoiceNoteRecordTestTags.SEND_ERROR,
        actionTag = VoiceNoteRecordTestTags.SEND_RETRY,
        // Offline, the recording cannot be uploaded: it is kept until back online.
        actionEnabled = LocalIsOnline.current,
    )
  }
  if (state.recordingFailed) {
    ErrorNotice(
        message = R.string.voice_note_recording_failed,
        onAction = callbacks.onDismissRecordingFailed,
        tag = VoiceNoteRecordTestTags.RECORDING_ERROR,
        actionTag = VoiceNoteRecordTestTags.RECORDING_ERROR_DISMISS,
        actionLabel = R.string.action_dismiss,
    )
  }
  if (state.micDenied) {
    InfoNote(
        message = stringResource(R.string.voice_note_mic_denied),
        modifier = Modifier.testTag(VoiceNoteRecordTestTags.MIC_DENIED),
        action = {
          InfoNoteButton(
              stringResource(R.string.action_open_settings),
              onClick = callbacks.onOpenSettings,
              modifier = Modifier.testTag(VoiceNoteRecordTestTags.OPEN_SETTINGS),
          )
        },
    )
  }
}

/**
 * The notice of a failed playback. It is not part of the record bar: a note exists, so the bar is
 * hidden, and everybody can listen, so everybody must see it. The design ("notice (fixed)") puts it
 * just above the buttons of the task. Like [VoiceNoteOwnerNotices] it has no bar and no padding of
 * its own: the screen puts it in the [FixedBottomBar] it shares with those buttons.
 *
 * @param state What the voice note section shows; nothing is drawn unless the playback of its note
 *   failed. The chat, whose state has no note, uses [PlaybackFailedNotice] instead.
 * @param callbacks Where the tap on Retry is reported.
 */
@Composable
fun ColumnScope.VoiceNotePlaybackNotice(state: VoiceNoteUiState, callbacks: VoiceNoteCallbacks) {
  if (!state.playbackFailed) return
  PlaybackFailedNotice(onRetry = callbacks.onRetry)
}

/**
 * The error of a voice note that could not be played, with a Retry.
 *
 * @param onRetry Called when the user taps Retry, to play the voice note again.
 */
@Composable
fun PlaybackFailedNotice(onRetry: () -> Unit) {
  ErrorNotice(
      message = R.string.voice_note_playback_failed,
      onAction = onRetry,
      tag = VoiceNoteRecordTestTags.PLAYBACK_ERROR,
      actionTag = VoiceNoteRecordTestTags.PLAYBACK_RETRY,
  )
}

@Preview(showBackground = true)
@Composable
internal fun VoiceNotePlaybackFailedPreview() {
  AppTheme {
    FixedBottomBar {
      VoiceNotePlaybackNotice(
          VoiceNoteUiState(note = previewNote, player = PlayerState.Failed(previewNote.audioUrl)),
          previewCallbacks,
      )
    }
  }
}
