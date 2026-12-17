---
co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
tags: [festivar, tasks]
area: Tasks
---
# Offline task actions

A user can take a task, give it back, mark it done and create one without a connection. The action is kept on the phone, shown at once, and done again on the server when the connection comes back, if it is still possible. The queue that keeps and sends the changes is described in [[Offline changes]]; this note covers what is specific to tasks.

## Behaviour

1. The user acts on [[Task details]] or [[Create task]] while offline. The action is first checked on the data the phone has: a full task, for example, fails at once as it does online.
2. The action is kept as a pending change and the call returns as if it were done.
3. Offline, the task, its event and the user are read with the waiting actions applied, so every screen shows the result.
4. On reconnect the actions are sent in the order they were made, each one on the latest data of the server:

| Action | Already done on the server | Checks before it is done |
|---|---|---|
| `TAKE` | the user is already assigned | still a member whose role has `CAN_TAKE_TASK`; the task is neither done nor full |
| `GIVE_BACK` | the user is not assigned | none |
| `MARK_DONE` | the task is already done | still a member, and `Event.canMarkTaskDone` |
| `CREATE` | the task already exists | still a member whose role has `CAN_CREATE_TASK`; every assignee has a role that can hold tasks |

5. An action already done counts as sent. An action that is no longer possible is refused: it is dropped and logged, and no screen tells the user. So is an action whose task, event or user no longer exists. If the server cannot be reached, the action waits for the next try.

**Order.** An action is also kept online while another action or an edit of the same task waits, or while an edit or the creation of its event waits. Marking done writes only the task, so it does not wait for the event.

**Edits.** An edit of a task is not an action: `TaskRepositoryFirebase.editTask` keeps it and an `EditReplayer` sends it, only if nobody changed the task meanwhile (see [[Tasks model]]). It neither writes nor compares the fields of `TASK_ACTION_FIELDS` (`assignees`, `takenAt`, `completed`), which only the actions change, so an action does not make an edit refused.

**Not possible offline.** Deleting a task (`DataRepository.deleteTask` throws `IOException`), and recording, sending or deleting its voice note ([[Task voice note]]).

## Model

`TaskAction` (`model/task/TaskAction.kt`): `data class TaskAction(type: TaskActionType, taskId: String, userId: String, task: Map<String, Any?>? = null)`.
- `task` holds the stored fields of the task, for a `CREATE` only; anything else throws `IllegalArgumentException`.
- `toPendingChange()`: a `PendingChange` of kind `ACTION` in the collection `TASK_ACTIONS_COLLECTION` (`"task-actions"`, which is not a Firestore collection). Each action has its own random id, so two actions on one task are never merged.
- `TaskAction.fromPendingChange(change)`: throws `IllegalArgumentException` if the change does not keep a task action.
- `PendingChangesStore.isActionWaitingOn(taskId)`: whether an action on the task waits.

`WaitingTaskActions.kt` applies the waiting actions to what is read:
- `PendingChangesStore.waitingTaskActions()`: the waiting actions, in order.
- `Task.withTaskActions(actions, userOf)`: adds or removes the assignee, or completes the task. A take of a full task is not shown. A take kept offline has no `takenAt`, so the people sheet shows no time for it.
- `User.withTaskActions(actions)`: the same for `User.tasksAssigned`, for the user who acts and the assignees of a created task.

`DataRepository.addTask`, `joinTask`, `quitTask` and `markTaskDone` decide with the private `keptForLater(action, eventId)` whether to keep the action. With a null `DataRepository.pendingChanges` they always write at once.

`TaskActionReplayer(data, readStoredTask)` sends the actions with the same `DataRepository` functions. `PendingChangesSyncProvider` builds it with repositories that ignore the waiting changes, since it would otherwise read its own action as already done. After an action is done, it reads the task, its event and its users again, so that the cache of the phone holds them as written.

## Files

- `app/src/main/java/com/android/festivar/model/task/TaskAction.kt`
- `app/src/main/java/com/android/festivar/model/task/TaskActionReplayer.kt`
- `app/src/main/java/com/android/festivar/model/task/WaitingTaskActions.kt`
- `app/src/main/java/com/android/festivar/model/task/TaskRepositoryFirebase.kt`
- `app/src/main/java/com/android/festivar/model/datarepository/DataRepository.kt` (`keptForLater`)
- `app/src/main/java/com/android/festivar/model/offline/PendingChangesSyncProvider.kt` (wiring)

## Related

- [[Tasks]], [[Tasks model]], [[Task details]], [[Create task]], [[Edit task]]
- [[Offline changes]], [[Cross-repository operations]]
