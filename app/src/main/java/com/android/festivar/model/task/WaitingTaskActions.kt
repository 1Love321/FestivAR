// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.task

import com.android.festivar.model.offline.PendingChangesStore
import com.android.festivar.model.user.User

/**
 * The fields of a stored task that the [TaskAction]s change. An edit kept in the pending changes
 * neither writes nor compares them: they then change only through the actions, which are done again
 * on the latest data of the server. So an edit made after an action on the same task is not refused
 * for the change the action made. An edit made online writes the whole task, these fields included,
 * as [TasksRepository.editTask] is given it.
 */
val TASK_ACTION_FIELDS = setOf("assignees", "takenAt", "completed")

/**
 * Reads the [TaskAction]s still waiting in this store.
 *
 * @return The actions, in the order they were made.
 * @throws IllegalArgumentException If a kept action cannot be read.
 */
fun PendingChangesStore.waitingTaskActions(): List<TaskAction> =
    changes.value
        .filter { it.collection == TASK_ACTIONS_COLLECTION }
        .map { TaskAction.fromPendingChange(it) }

/**
 * Applies the waiting actions to this task, so that an action made offline is shown at once. A take
 * of a task that became full is not shown: it is refused on reconnect. Any other take adds the
 * user, unless they are already assigned, without a time in [Task.takenAt].
 *
 * @param actions The waiting actions, in the order they were made; those on other tasks are
 *   ignored.
 * @param userOf Reads the user who takes the task.
 * @return The task with the actions applied.
 */
suspend fun Task.withTaskActions(
    actions: List<TaskAction>,
    userOf: suspend (String) -> User,
): Task {
  var task = this
  for (action in actions.filter { it.taskId == taskId }) {
    val uid = action.userId
    val assigned = task.assignees.any { it.uid == uid }
    task =
        when (action.type) {
          TaskActionType.TAKE ->
              if (assigned || task.assignees.size >= task.maxAssign) task
              else task.copy(assignees = task.assignees + userOf(uid))
          TaskActionType.GIVE_BACK ->
              task.copy(
                  assignees = task.assignees.filterNot { it.uid == uid },
                  takenAt = task.takenAt - uid,
              )
          TaskActionType.MARK_DONE -> task.copy(completed = true)
          TaskActionType.CREATE -> task
        }
  }
  return task
}

/**
 * Applies the waiting actions to the [User.tasksAssigned] of this user: a task they take or create,
 * or that is created with them assigned, is listed, and a task they give back is not.
 *
 * @param actions The waiting actions of every user, in the order they were made.
 * @return The user with the actions applied to [User.tasksAssigned].
 */
fun User.withTaskActions(actions: List<TaskAction>): User {
  var tasks = tasksAssigned
  for (action in actions) {
    // A creation also concerns its assignees; the other actions hold no task, so no assignees.
    if (action.userId != uid && uid !in assigneesOf(action)) continue
    tasks =
        when (action.type) {
          TaskActionType.TAKE,
          TaskActionType.CREATE -> if (action.taskId in tasks) tasks else tasks + action.taskId
          TaskActionType.GIVE_BACK -> tasks - action.taskId
          TaskActionType.MARK_DONE -> tasks
        }
  }
  return if (tasks == tasksAssigned) this else copy(tasksAssigned = tasks)
}

/** The uids of the users assigned to the task created by [action]; none for another action. */
private fun assigneesOf(action: TaskAction): List<String> =
    (action.task?.get("assignees") as? List<*>).orEmpty().filterIsInstance<String>()
