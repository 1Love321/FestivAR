---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, data-repository]
area: Data repository
---
# Cross-repository operations

<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->

The `DataRepository` interface implements seventeen public `suspend` methods. Most change several repositories in one call, so that events, tasks, users, chats and the site of an event stay consistent with each other (for example, a member of an event always lists that event in `User.joinedEvents`). They are default methods of the interface, shared by `DataRepositoryFirebase` and `DataRepositoryLocal`. They read first, compute every new value, then write step by step and undo the completed writes if a later one fails.

## The two phases

The operations that write several times follow the same structure:

1. **Read and compute.** It reads the current objects from the repositories and builds every new version with the model's own functions (`event.addTask`, `user.addJoinedEvent`, `task.addAssignee`, ...). A rule broken at this point (an unknown id, a full or completed task, a user who is already a member) throws before anything is written.
2. **Write with an undo list.** It creates `val undoProcess = ArrayDeque<suspend () -> Unit>()`. After each successful write it adds, at the front, a lambda that restores the previous state. If a write throws an `Exception`, the `catch` block calls `rollback(undoProcess, e)` and then rethrows `e`.

### `rollback`

`rollback(undoProcess, cause)` is a private method of the interface.

- It runs inside `withContext(NonCancellable)`, so the undos run even if the calling coroutine was cancelled.
- It runs every undo, in list order (last write first), and collects the failures with `runCatching`; one failed undo does not stop the others.
- If every undo succeeded, it returns and the operation rethrows the original exception.
- If at least one undo failed, it throws `DataInconsistencyException("Operation failed and could not be fully undone", cause)`, with each undo failure added as a suppressed exception. In that case the original exception is not rethrown directly; it is the `cause`.

`DataInconsistencyException` extends `IllegalStateException`. Outside this package, only `model/offline/ActionReplay.kt` refers to it by name.

### Limits stated in the code

- The undo is not a transaction. It writes back the versions read in phase 1, so a change made by someone else between the read and the undo can be overwritten.
- If an undo fails, the stored data stays inconsistent.
- Only `Exception` is caught. A cancellation that arrives during a write is a `CancellationException`, which is an `Exception`, so it also triggers the rollback before being rethrown.

## Operations

"Callers" lists the calls found in `app/src/main/.../ui`. The replayers of [[Offline changes]] also call `addTask`, `createEvent`, `kickMember`, `changeRole`, `joinTask`, `quitTask` and `markTaskDone`.

| Method | Reads | Writes, in order | Callers |
|---|---|---|---|
| `addTask(task)` | the event `task.eventId`; the owner and the assignees (deduplicated) | `tasksRepository.addTask`; `eventsRepository.editEvent` with `event.addTask(task)`; each user with `addAssignedTask(task.taskId)` | `CreateTaskViewModel` |
| `deleteTask(taskId)` | the task; its event; the assignees other than the owner; the owner | the voice note of the task (see below); `tasksRepository.deleteTask`; `editEvent` with `event.removeTask(taskId)`; each assignee with `removeAssignedTask`; the owner | `TaskDetailsViewModel`, `TaskOverviewViewModel` |
| `createEvent(event)` | the users in `event.members` | `eventsRepository.addEvent`; if `chatRepository` is not null, `addChat(Chat(chatId, eventId))` for each id in `event.chatIds`; each member with `addJoinedEvent(event.eventId)` | `CreateEventViewModel` |
| `deleteEvent(eventId)` | the event; `tasksRepository.getAllTasks(eventId)`; the members; the placed objects; the areas | the voice notes of the tasks; `tasksRepository.deleteTask` for each task (not the `deleteTask` of this interface); if `chatRepository` is not null, `chatRepository.getChat` then `chatRepository.deleteChat` for each id in `event.chatIds`; each placed object; each area; `eventsRepository.deleteEvent`; each member updated; the audio files of the deleted chats | `EventDetailsViewModel` |
| `createChat(chat)` | the event `chat.eventId` | `chatRepository.addChat`; `editEvent` with `event.addChatId(chat.chatId)` | `CreateChatViewModel` |
| `deleteChat(chatId)` | the chat; its event | `chatRepository.deleteChat`; `editEvent` with `event.removeChatId(chatId)`; the audio files of its voice messages | `ChatDetailsViewModel` |
| `deleteMessage(chatId, messageId)` | the chat | `chatRepository.deleteMessage`; for a voice message, then `audioRepository.delete` | `ChatViewModel` |
| `addArea(area)` | the areas of the event | `siteAreasRepository.addArea` | `ArViewModel` |
| `renameArea(eventId, areaId, name)` | the areas of the event | `siteAreasRepository.renameArea` | `ArViewModel` |
| `deleteArea(eventId, areaId)` | the areas and the placed objects of the event | `placedObjectsRepository.deleteObject` for each object of the area; `siteAreasRepository.deleteArea` | `ArViewModel` |
| `joinEvent(eventId, userId)` | the event; the user | `editEvent` with `event.addMember(newUser)`; `editUser` with `user.addJoinedEvent(eventId)` | `JoinEventViewModel` (2 call sites) |
| `quitEvent(eventId, userId)` | the event; the user; all tasks of the event; the chats of the event | `editEvent`; `editTask` for each task that changed and `editUser` (through `editTasksAndUser`); `chatRepository.removeMember` for each chat of the event that lists the user | `EventDetailsViewModel.leaveEvent` (a member leaving) |
| `kickMember(eventId, actorId, userId)` | the event, then as `quitEvent` | as `quitEvent`, after the permission check (both call the private `leaveEvent`) | `EventDetailsViewModel` |
| `changeRole(eventId, actorId, userId, newRole)` | the event; if `newRole` loses the task permissions, the user and all tasks of the event | `editEvent` with `event.setRole(...)`; if `newRole` loses the task permissions, also `editTask` for each task that changed and `editUser` (through `editTasksAndUser`) | `EventDetailsViewModel` |
| `joinTask(taskId, userId)` | the task; the user; the task's event | `editEvent`; `editTask`; `editUser` (through `changeAssignment`) | `TaskDetailsViewModel` |
| `quitTask(taskId, userId)` | the task; the user; the task's event | `editEvent`; `editTask`; `editUser` (through `changeAssignment`) | `TaskDetailsViewModel` |
| `markTaskDone(taskId, userId)` | the task | `editTask` with `task.complete()`, unless the task is already done | `TaskDetailsViewModel` |

Three private helpers do the repeated writes:

- `editUsers(users, newUsers, undoProcess)` writes each new user and registers its undo.
- `editTasksAndUser(tasks, newTasks, user, newUser, undoProcess)` writes each task that differs from its current version, then the user (always, even when unchanged), and registers each undo. It has no `try` of its own: the caller writes the event first and runs `rollback`. Used by `leaveEvent` and `changeRole`.
- `changeAssignment(event, newEvent, task, newTask, user, newUser)` writes event, task and user for `joinTask` and `quitTask` with its own undo list.

## Offline and waiting changes

`isOnline()` and `pendingChanges` decide whether an operation is written at once (see [[Offline changes]]). With a null `pendingChanges`, nothing is ever kept for later.

| Operations | When they are kept or refused |
|---|---|
| `addTask`, `joinTask`, `quitTask` | Kept as a `TaskAction` when offline, or while an action or an edit of the task, or an edit or the creation of its event, waits. |
| `markTaskDone` | Kept as a `TaskAction` when offline, or while an action or an edit of the task waits. It writes only the task, so a change of the event does not hold it back. |
| `createEvent`, `kickMember`, `changeRole` | Kept when offline; a kick or a role change is also kept behind some waiting changes. See [[Offline event changes]]. |
| `deleteTask`, `deleteEvent`, `deleteChat`, `deleteMessage` of a voice message | Throw `IOException("Deleting needs a connection.")` when offline (`checkOnline`). |
| `deleteTask`, `createChat`, `deleteChat`, `joinEvent`, `quitEvent` | With a store, throw `IllegalStateException` while an edit or the creation of the event waits (`checkEventCanBeWritten`). Offline, `createChat`, `joinEvent` and `quitEvent` throw it too. |

- A kept operation is first checked on the data the phone has, so a broken rule still throws at once. It then returns normally without writing anything.
- `quitEvent` also throws `IllegalStateException` while a change of a task the user is assigned to, an edit of a chat of the event, or a message of the user to one of its chats waits.
- `deleteTask` and `deleteEvent` also throw `IllegalStateException` while a change of a task with a voice note waits: its audio file would be deleted before the change is sent.
- The area operations and `deleteMessage` of another message have no check of their own.

## Details and rules per operation

### `addTask`
- Does not check that the owner and the assignees are members of the event; the KDoc makes the caller responsible.
- Throws `NoSuchElementException` if the event, the owner or an assignee does not exist, and `IllegalArgumentException` if the task already exists, is already in the event, or is already in a user's `tasksAssigned`.

### `deleteTask`
- The voice note is removed first (`removeVoiceNotes`): the task is stored without it, then its audio file is deleted, under `NonCancellable`. If the file cannot be deleted, the task gets its voice note back and the failure is thrown. It goes first because the deletion of a file cannot be undone, and because the storage rules read the task and its event. If a later step fails, the task is put back without its voice note.
- The owner is handled separately from the other assignees: if the owner no longer lists the task in `tasksAssigned` (for example after `quitTask` or `quitEvent`), the owner is left unchanged. The owner is still written back with `editUser`, even when unchanged.
- An assignee who is not the owner and does not list the task makes `removeAssignedTask` throw `IllegalArgumentException`.

### `createEvent`
- Starts with `require(event.tasks.isEmpty())`: an event is created without tasks, and tasks are added afterwards with `addTask`.
- The chats created for `event.chatIds` contain only `chatId` and `eventId`; the other `Chat` fields keep their defaults.

### `deleteEvent`
- The voice notes of the tasks are removed first, one task after the other, as in `deleteTask`. A failure there leaves the tasks handled before without their voice note.
- The event is deleted after its tasks, chats, objects and areas, because the Firestore rules read the role of the member in the event to let them delete these.
- Once everything else is written, the audio files of the voice messages of the deleted chats are deleted (`deleteVoiceMessageFiles`). A file that cannot be deleted is logged and left in the storage.
- For each member it removes every task of the event that the member lists in `tasksAssigned`, then removes the event from `joinedEvents`.
- Only members are updated. A user who is assigned to one of the tasks without being a member keeps the deleted task in `tasksAssigned` (stated in the KDoc).
- A chat id of the event that has no stored chat is skipped: `NoSuchElementException` from `getChat` is caught, with the comment that events stored before `chatIds` existed may have no linked chat. The same `try` also contains the `deleteChat` call, so a `NoSuchElementException` thrown there is skipped in the same way.

### `createChat` and `deleteChat`
- Both throw `IllegalStateException("Chat repository is not configured.")` when `chatRepository` is null.
- `createChat` requires every id in `chat.members` to be a member of the event, otherwise `IllegalArgumentException("Every chat member must belong to its event.")`. `event.addChatId` also throws `IllegalArgumentException` when the chat id is blank or already linked to the event.
- `deleteChat` throws `IllegalArgumentException` when the event does not list the chat id (`event.removeChatId`).
- `deleteChat` deletes the audio files of the voice messages last, as `deleteEvent` does.

### `deleteMessage`
- Throws `IllegalStateException` when `chatRepository` is null.
- For a voice message, the message is deleted first, then its audio file, under `NonCancellable`. If the file cannot be deleted, the message is put back and the failure is thrown. Any other message only goes through `chatRepository.deleteMessage`.

### `addArea`, `renameArea` and `deleteArea`
- All three throw `IllegalStateException("No areas repository is configured.")` when `siteAreasRepository` is null.
- `addArea` and `renameArea` refuse a name that another area of the event has, compared by `SiteArea.nameKey`, with `IllegalArgumentException`. The check reads the stored areas before the write, so two phones adding the same name at the same moment can both succeed.
- `deleteArea` throws `NoSuchElementException` before any write if the event has no such area. The objects of the area are deleted before it, and put back if a write fails.

### `joinEvent`
- The member added to the event is the new version of the user, the one that already lists the event.
- Throws `IllegalArgumentException` if the user is already a member or already lists the event in `joinedEvents`.

### `quitEvent`
- Removes the user from the assignees of every task of the event that lists them.
- The event's `tasks` keep their order, each replaced by its new version (`event.withNewVersionsOf(newTasks)`), then the member is removed with `removeMember(userId)`. The order matters: `getAllTasks` returns the tasks in the order of their ids, and `firestore.rules` refuses a write that reorders `tasks` along with a change of `members` or `roles`.
- The user is then removed from every chat of the event that lists them.
- The member leaves the event before its private chats, so `firestore.rules` lets someone still listed in the `members` of a chat read it, even once out of the event.
- The user stays the owner of the tasks they created (`Task.ownerId` is not changed), but those tasks are removed from the user's `tasksAssigned` if listed.
- Throws `IllegalArgumentException` if the user is not a member of the event, is its owner, or does not list the event in `joinedEvents` (from the model functions).

### `kickMember`
- Reads the event and checks `event.canKick(actorId, userId)` before any write; otherwise `IllegalArgumentException("This member cannot kick this user.")`. The KDoc says the actor's role must have the permission to kick and be strictly above the role of the kicked member, and that the Firestore rules check it again on the server: in `firestore.rules`, `isLeave` requires an `ADMIN` or above, with a role above the one of the kicked member.
- Then it does the same cleanup as `quitEvent`, through `leaveEvent`, with the event it already read. The user and the chats are read only once the kick is known to be written at once, since the phone may not have them offline.

### `changeRole`
- Reads the event and calls `event.setRole(actorId, userId, newRole)` before any write. `setRole` requires `canSetRole`, otherwise `IllegalArgumentException("This member cannot give this role to this user.")`. The Firestore rules check it again on the server (`isRoleChange` in `firestore.rules`).
- If `newRole.canHoldTasks` is true, so it has both `CAN_SEE_TASK` and `CAN_TAKE_TASK` (a promotion, or a change between staff roles), only the event is written, with the new role. No task or user is read or written.
- If `newRole` lacks one of them (today only `VISITOR`; both are checked in case the roles change), it then reads `tasksRepository.getAllTasks(eventId)` and the user, and:
  - removes the user from the assignees of every task that lists them, in `tasksRepository` and in the event (`withNewVersionsOf(newTasks)`, which keeps their order, as in `quitEvent`);
  - removes from the user's `tasksAssigned` only the tasks they were assigned to. A task they own without being assigned stays listed, but My Tasks does not show it, since it only shows the tasks the user is assigned to;
  - never changes `Task.ownerId`.
- Writes the event, then the tasks and the user through `editTasksAndUser`. A failed write undoes the earlier ones, including the role change, with `rollback`.
- Unlike `quitEvent`, the member stays in the event and keeps the event in `joinedEvents`.

### `joinTask` and `quitTask`
- `joinTask` calls `task.addAssignee(user)`. It throws `IllegalStateException` if the task is completed or full and `IllegalArgumentException` if the user is already assigned. If the user already lists the task (for example its owner), `tasksAssigned` is left unchanged. It does not check that the user is a member of the event.
- `quitTask` removes the user from the assignees and the task from `tasksAssigned`, even if the user is the task's owner. It throws `IllegalArgumentException` if the user is not assigned or does not list the task.
- Both replace the task inside `event.tasks` with the new version (`event.tasks.map { if (it.taskId == taskId) newTask else it }`), so the `Event` in memory and `EventsRepositoryLocal` hold the new version of the task. In Firestore there is no copy to update: the event document stores only the ids of its tasks (`"tasks" to event.tasks.map { it.taskId }` in `EventRepositoryFirebase`), and each task is read again from `tasks`.

### `markTaskDone`
- Reads the latest stored task and changes only `completed`. A task already done is not written again.
- Does not check that the user may mark the task done; the KDoc makes the caller responsible.

## Files

- `app/src/main/java/com/android/festivar/model/datarepository/DataRepository.kt`

## Related

- [[Data repository]]
- [[Offline changes]]
- [[Offline event changes]]
- [[Offline task actions]]
- [[Placed objects and site areas]]
- [[Security rules]]
- [[Events]]
- [[Tasks]]
- [[Chat]]
- [[Profile and users]]
