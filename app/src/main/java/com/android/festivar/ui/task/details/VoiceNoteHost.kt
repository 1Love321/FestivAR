// Co-authored-by: Copilot App
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.task.details

import com.android.festivar.model.task.Task
import kotlinx.coroutines.flow.StateFlow

/**
 * What the voice note logic needs from the Task details screen: the task it shows and the way to
 * save a change to it. Saving goes through the screen so that the voice note and the other actions
 * (take, give back, mark done, delete) never save at the same time. The voice note workflow stays
 * separate from the ViewModel's other actions and uses this interface to share their save gate
 * without depending directly on the ViewModel.
 */
internal interface VoiceNoteHost {
  /** The state of the screen: the task shown, and whether it is loading or saving. */
  val state: StateFlow<TaskDetailsUiState>

  /**
   * Reserves the screen for a save, if [allowed] and a task is shown.
   *
   * @param allowed Tells from the state of the screen whether the action may run.
   * @return The task shown, or `null`, reserving nothing, if the action must not run.
   */
  fun startSaving(allowed: (TaskDetailsUiState) -> Boolean): Task?

  /**
   * Stores the new version of the task of the screen. Besides the exception below, it throws those
   * of [com.android.festivar.model.task.TasksRepository.editTask] when the task cannot be saved.
   *
   * @param updated The new version of the task.
   * @throws NoSuchElementException If the task was deleted; the screen then says so.
   */
  suspend fun saveTask(updated: Task)

  /**
   * Ends the save started by [startSaving].
   *
   * @param updated The task to show now, or `null` if it did not change.
   * @param failed Whether the screen shows its save error.
   */
  fun finishSaving(updated: Task?, failed: Boolean = false)
}
