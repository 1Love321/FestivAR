// Co-authored-by: Copilot App
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.task.details

import com.android.festivar.model.audio.PlayerState
import com.android.festivar.model.audio.VoicePlayer
import java.time.Duration
import kotlinx.coroutines.flow.StateFlow

/**
 * Listening to the voice note of the task: one button plays, pauses and resumes it.
 *
 * @param player Plays the audio.
 * @param noteUrl Where the voice note of the task is, or `null` if the task has none.
 */
internal class VoiceNotePlayback(
    private val player: VoicePlayer,
    private val noteUrl: () -> String?,
) {
  /** What the player is doing. */
  val state: StateFlow<PlayerState>
    get() = player.state

  /** How far into the note the player is. */
  val position: StateFlow<Duration>
    get() = player.position

  /**
   * Plays or resumes the voice note, or pauses it if it is playing. Does nothing if no note exists.
   */
  fun toggle() {
    val url = noteUrl() ?: return
    when (player.state.value) {
      is PlayerState.Playing -> if (isOn(url)) player.pause() else player.play(url)
      is PlayerState.Paused -> if (isOn(url)) player.resume() else player.play(url)
      else -> player.play(url)
    }
  }

  /** Pauses the note if it is playing, so that it resumes where it was. */
  fun pause() {
    if (player.state.value is PlayerState.Playing) player.pause()
  }

  /**
   * Moves the voice note. A note that is neither playing nor paused is loaded paused first, so that
   * it does not start: the play button then plays it from there. Does nothing if no note exists.
   *
   * @param position Where to move, from the start of the note.
   */
  fun seekTo(position: Duration) {
    val url = noteUrl() ?: return
    if (!isOn(url)) {
      player.play(url)
      player.pause()
    }
    player.seekTo(position)
  }

  /**
   * Stops a note if the player is playing it or holding it paused.
   *
   * @param url The URL of the note to stop.
   */
  fun stop(url: String) {
    if (isOn(url)) player.stop()
  }

  /** Frees the player. */
  fun release() = player.release()

  private fun isOn(url: String): Boolean =
      when (val current = player.state.value) {
        is PlayerState.Playing -> current.audioUrl == url
        is PlayerState.Paused -> current.audioUrl == url
        else -> false
      }
}
