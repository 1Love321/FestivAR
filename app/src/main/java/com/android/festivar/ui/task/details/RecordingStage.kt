// Co-authored-by: Copilot App
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.task.details

import com.android.festivar.model.audio.Audio
import com.android.festivar.model.audio.PendingRecording

/**
 * What became of the last recording of the user, from the press of the record button to the saved
 * note. There is one stage at a time, so the screen cannot be, for example, sending a recording
 * that was just dropped.
 */
internal sealed interface RecordingStage {
  /**
   * No recording is held: none was made, one is still running (only the state of the recorder tells
   * it), or the last one is saved or dropped.
   */
  data object Idle : RecordingStage

  /** The recording could not be started or finished. */
  data object Failed : RecordingStage

  /** A recording that is made and not saved yet, kept in the temporary file of [audio]. */
  sealed interface Held : RecordingStage {
    val audio: Audio
  }

  /**
   * The user released the button: the recording waits to be sent or dropped.
   *
   * @property audio The recording, with its temporary file.
   */
  data class Waiting(override val audio: Audio) : Held

  /**
   * The user confirmed: the recording is being uploaded.
   *
   * @property audio The recording, with its temporary file.
   */
  data class Sending(override val audio: Audio) : Held

  /**
   * The recording could not be sent, and is kept for another try.
   *
   * @property audio The recording, with its temporary file.
   */
  data class SendFailed(override val audio: Audio) : Held
}

/** The recording as the section shows it while it waits or is sent, `null` in any other stage. */
internal val RecordingStage.pending: PendingRecording?
  get() =
      when (this) {
        is RecordingStage.Waiting -> PendingRecording.Waiting(audio.duration, audio.waveform)
        is RecordingStage.Sending -> PendingRecording.Sending(audio.duration)
        else -> null
      }
