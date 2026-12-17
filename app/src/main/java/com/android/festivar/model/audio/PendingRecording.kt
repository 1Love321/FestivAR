// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.audio

import java.time.Duration

/**
 * A recording that is not sent yet, as the screen shows it. It is not a
 * [com.android.festivar.model.voicenote.VoiceNote] yet, because it has no URL. It does not hold the
 * audio file either: whoever stopped the recorder owns the [Audio] and its temporary file. It is
 * first [Waiting] for the user to confirm or cancel, then [Sending].
 */
sealed interface PendingRecording {
  /** The length of the recording, shown while it waits and while it is sent. */
  val duration: Duration

  /**
   * The recording waits for the user to send it or to drop it.
   *
   * @property duration The length of the recording.
   * @property waveform The bars of the recording, empty if its level could not be read.
   */
  data class Waiting(
      override val duration: Duration,
      val waveform: List<Float> = emptyList(),
  ) : PendingRecording

  /**
   * The user confirmed and the recording is being uploaded.
   *
   * @property duration The length of the recording.
   */
  data class Sending(override val duration: Duration) : PendingRecording
}
