// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.model.audio

import androidx.core.net.toUri
import java.io.File
import java.io.IOException
import java.time.Duration
import kotlinx.coroutines.flow.StateFlow

/*
 * Contracts between the voice note modules. Each module implements or uses only these types, so
 * the modules never depend on each other's code:
 *
 * - the recorder implements [VoiceRecorder];
 * - the storage implements [AudioRepository];
 * - the player implements [VoicePlayer] for playback, and the UI shows [RecorderState] and
 *   [PlayerState];
 * - the task details view model wires them together with the TasksRepository, and the chat view
 *   model does the same for the voice messages of a chat.
 *
 * To add a voice note to a task (the caller is the task details view model):
 * 1. check the microphone permission, then call [VoiceRecorder.start];
 * 2. call [VoiceRecorder.stop] to get the [Audio] (or [VoiceRecorder.cancel] to drop it), with
 *    [VoiceRecorder.pause] and [VoiceRecorder.resume] available in between;
 * 3. call [AudioRepository.upload] with the task id and the [Audio] to get the audio URL;
 * 4. build a [VoiceNote] with that URL and call [Task.attachVoiceNote];
 * 5. save the returned [Task] with the TasksRepository;
 * 6. delete the temporary [Audio.file]. If the upload or the save failed, keep it to try again, and
 *    delete it once the recording is given up.
 *
 * To remove it: call [Task.removeVoiceNote], save the returned [Task], then call
 * [AudioRepository.delete] with the old audio URL. To listen to it: call [VoicePlayer.play] with
 * the audio URL, [VoicePlayer.pause] and [VoicePlayer.resume] to hold and continue it, and
 * [VoicePlayer.release] when the screen is closed.
 */

/**
 * Represents an audio recording or file in the FestivAR application.
 *
 * The [file] is temporary. Whoever received this [Audio] from [VoiceRecorder.stop] owns it and must
 * delete it once the upload has succeeded or been given up.
 *
 * Every new version goes through the `init` block, so the rules below always hold:
 * - [duration] is positive.
 *
 * @property file The local file handle of the audio recording.
 * @property duration Length of the recording.
 * @property waveform The loudness of the recording as [WAVEFORM_BAR_COUNT] bars between 0 and 1, or
 *   empty when it is not known. Paused time has no bar.
 */
data class Audio(
    val file: File,
    val duration: Duration,
    val waveform: List<Float> = emptyList(),
) {
  val fileName: String
    get() = file.name

  val uri
    get() = file.toUri()

  init {
    require(duration.isPositive) { "The duration must be positive." }
  }
}

/** What a [VoiceRecorder] is doing. */
sealed interface RecorderState {
  /** Not recording. */
  data object Idle : RecorderState

  /**
   * A recording is in progress, even while it is paused.
   *
   * @property elapsed The recorded time, without the time spent paused.
   * @property isPaused Whether the recording is paused. [elapsed] does not change while it is.
   */
  data class Recording(val elapsed: Duration, val isPaused: Boolean = false) : RecorderState

  /** The recording failed by itself and was dropped. [VoiceRecorder.start] can begin a new one. */
  data object Failed : RecorderState
}

/**
 * Thrown when a recording could not be started, paused, resumed or finished (microphone busy, no
 * space, too short...).
 *
 * @param message What could not be done.
 * @param cause The failure of the recorder behind it, or `null` if there is none.
 */
class VoiceRecorderException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Records one voice note at a time. The microphone permission is checked by the caller before
 * [start]; this class only records.
 */
interface VoiceRecorder {
  /** The current state, updated while recording so the screen can show the timer. */
  val state: StateFlow<RecorderState>

  /**
   * Starts recording into a new temporary file. If the recording fails, the recorder deletes that
   * file itself.
   *
   * @throws IllegalStateException If a recording is already running, even if it is paused.
   * @throws VoiceRecorderException If the recording cannot start.
   */
  fun start()

  /**
   * Pauses the recording. If that fails, the recorder drops the recording and deletes its file.
   *
   * @throws IllegalStateException If nothing is being recorded or the recording is already paused.
   * @throws VoiceRecorderException If the recording cannot be paused.
   */
  fun pause()

  /**
   * Resumes the paused recording. If that fails, the recorder drops the recording and deletes its
   * file.
   *
   * @throws IllegalStateException If no recording is paused.
   * @throws VoiceRecorderException If the recording cannot be resumed.
   */
  fun resume()

  /**
   * Stops the recording, even if it is paused, and returns it with its waveform. The caller then
   * owns the temporary file (see [Audio]). If the recording is unusable, the recorder deletes the
   * file and throws.
   *
   * @return The finished recording, which the caller now owns.
   * @throws IllegalStateException If nothing is being recorded.
   * @throws VoiceRecorderException If the recording is unusable (for example too short).
   */
  fun stop(): Audio

  /**
   * Stops the recording, even if it is paused, and deletes its file. Does nothing if nothing is
   * being recorded.
   */
  fun cancel()
}

/** Storage repository for managing audio recordings in remote storage. */
interface AudioRepository {

  /**
   * Generates a new unique identifier for an audio item.
   *
   * @return The new identifier.
   */
  fun getNewUid(): String

  /**
   * Uploads a recording into remote storage.
   *
   * @param audio The recording to upload. Its file is not deleted.
   * @param taskId The id of the task the recording belongs to, or of the chat for a voice message.
   *   It is part of the path of the file.
   * @param subFolder The folder the file is kept in: `voice-note` for the tasks, by default, and
   *   `chat` for the chats.
   * @return The URL the recording can be played from.
   * @throws IOException If the storage cannot be reached or refuses the file.
   */
  suspend fun upload(audio: Audio, taskId: String, subFolder: String = "voice-note"): String

  /**
   * Deletes an audio file. Deleting a file that does not exist is not an error.
   *
   * @param audioUrl The URL [upload] returned.
   * @throws IOException If the storage cannot be reached or refuses the deletion.
   */
  suspend fun delete(audioUrl: String)
}

/** What a [VoicePlayer] is doing. */
sealed interface PlayerState {
  /** Nothing is playing. */
  data object Idle : PlayerState

  /**
   * A note is playing, or loading before it plays.
   *
   * @property audioUrl The URL of the note.
   */
  data class Playing(val audioUrl: String) : PlayerState

  /**
   * A note is paused: [VoicePlayer.resume] continues it from where it stopped.
   *
   * @property audioUrl The URL of the note.
   */
  data class Paused(val audioUrl: String) : PlayerState

  /**
   * A note could not be played.
   *
   * @property audioUrl The URL of the note.
   */
  data class Failed(val audioUrl: String) : PlayerState
}

/** Plays one voice note at a time. */
interface VoicePlayer {
  /** The current state. [PlayerState.Idle] again when a note ends. */
  val state: StateFlow<PlayerState>

  /**
   * How far into the note the player is, about every 50 to 100 ms while playing. It keeps its value
   * while paused, and is [Duration.ZERO] when the state is [PlayerState.Idle] or
   * [PlayerState.Failed].
   */
  val position: StateFlow<Duration>

  /**
   * Plays a note from its start, stopping any other one.
   *
   * @param audioUrl The URL of the note.
   */
  fun play(audioUrl: String)

  /**
   * Pauses the note and keeps its position: the state becomes [PlayerState.Paused]. Does nothing
   * unless a note is playing.
   */
  fun pause()

  /**
   * Continues a paused note from where it stopped, without loading it again: the state becomes
   * [PlayerState.Playing]. Does nothing unless a note is paused.
   */
  fun resume()

  /**
   * Stops playing, whether the note is playing or paused. The position is lost: [play] starts the
   * note again from the beginning. The state becomes [PlayerState.Idle], even from
   * [PlayerState.Failed].
   */
  fun stop()

  /**
   * Moves the note, whether it is playing or paused; the state does not change. While the note is
   * loading, the position is kept and applied once the note is ready. Does nothing when nothing is
   * playing, or when the length of the note is unknown.
   *
   * @param position Where to move, from the start of the note. It is clamped between the start and
   *   the end of the note.
   */
  fun seekTo(position: Duration)

  /** Frees the underlying player. The instance must not be used afterwards. */
  fun release()
}
