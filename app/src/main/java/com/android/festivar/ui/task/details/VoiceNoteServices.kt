// Co-authored-by: Copilot App
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.task.details

import android.util.Log
import com.android.festivar.model.audio.AudioRepository
import com.android.festivar.model.audio.VoicePlayer
import com.android.festivar.model.audio.VoiceRecorder
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

private const val LOG_TAG = "VoiceNoteServices"

/**
 * Everything the voice note of a task, or the voice messages of a chat, need to be recorded, kept
 * and played. A screen gets all of them or none: without them nobody can record or delete a note,
 * and none can be played.
 *
 * @property recorder Records the voice note.
 * @property storage Keeps the audio file of the voice note.
 * @property player Plays the voice note.
 * @property newId Creates the id of a new voice note.
 * @property now Gives the time stored as the creation time of a voice note, read when it is sent.
 */
class VoiceNoteServices(
    val recorder: VoiceRecorder,
    val storage: AudioRepository,
    val player: VoicePlayer,
    val newId: () -> String = { UUID.randomUUID().toString() },
    val now: () -> ZonedDateTime = { ZonedDateTime.now() },
) {
  /**
   * Removes an audio file from the storage. A file that cannot be removed is logged.
   *
   * @param url The URL of the file.
   */
  internal suspend fun deleteAudioQuietly(url: String) {
    try {
      storage.delete(url)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(LOG_TAG, "Could not delete the audio file $url", e)
    }
  }
}
