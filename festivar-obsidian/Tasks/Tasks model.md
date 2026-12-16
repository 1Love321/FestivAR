---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, tasks]
area: Tasks
---

<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
# Tasks model

<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->

The data layer of the Tasks area: the `Task` data class and its helpers, the `TasksRepository` interface, its Firestore and in-memory implementations, and the provider that hands out the repository. Operations that touch a task together with its event and its users (create, delete, take, give back), and marking a task done, are not here: they are in `DataRepository`, see [[Data repository]].

## Data classes

### `Task` (`model/task/Task.kt`)

An immutable data class. Every change returns a new `Task`.

| Field | Type | Default | Meaning |
|---|---|---|---|
| `taskId` | `String` | required | Unique id of the task. |
| `eventId` | `String` | required | Id of the event the task belongs to. |
| `title` | `String` | required | Name of the task. |
| `description` | `String` | `""` | Free text. |
| `startTime` | `ZonedDateTime?` | `null` | Start, or null when not set. |
| `endTime` | `ZonedDateTime?` | `null` | End, or null when not set. |
| `estimatedTime` | `Duration?` | `null` | Estimated time needed. |
| `location` | `Location?` | `null` | A place on Earth: a name and a `GeoPosition`. |
| `priority` | `Priority` | `Priority.NONE` | Urgency. |
| `maxAssign` | `Int` | `1` | Maximum number of assignees. |
| `assignees` | `List<User>` | empty | Users who took the task. |
| `takenAt` | `Map<String, ZonedDateTime>` | empty | When each assignee took the task, keyed by `User.uid`. |
| `spot` | `TaskSpot?` | `null` | Pin on the site plan, or null. |
| `completed` | `Boolean` | `false` | Whether the task is done. |
| `voiceNote` | `VoiceNote?` | `null` | The single voice note of the task. |
| `ownerId` | `String` | required | `User.uid` of the creator. It is never transferred. |

The `init` block throws `IllegalArgumentException` when one of these rules is broken:

- `taskId`, `eventId`, `title` and `ownerId` are not blank.
- `maxAssign >= 1` and `assignees.size <= maxAssign`.
- No two assignees have the same `uid`.
- Every key of `takenAt` is the `uid` of an assignee.
- `endTime` is not before `startTime` when both are set (equal is allowed).
- `estimatedTime` is not negative.

Methods:

- `attachVoiceNote(note)`: returns a copy holding `note`. Throws `IllegalStateException` if the task already has a voice note.
- `removeVoiceNote()`: returns a copy without the note. Throws `IllegalStateException` if there is none. It does not delete the audio file.
- `complete()`: returns a copy with `completed = true`.
- `addAssignee(user, at = ZonedDateTime.now())`: returns a copy with `user` appended to `assignees` and `user.uid to at` added to `takenAt`. Throws `IllegalStateException` if the task is completed or full, `IllegalArgumentException` if the user is already assigned.
- `removeAssignee(userId)`: returns a copy without that assignee and without their `takenAt` entry. Throws `IllegalArgumentException` if the user is not assigned.

None of these methods checks permissions. The caller does.

### `Priority` (`model/task/Priority.kt`)

Enum: `NONE`, `LOW`, `MEDIUM`, `HIGH`, `URGENT`.

### `TaskSpot` (`model/task/TaskSpot.kt`)

`data class TaskSpot(structureId: String? = null, x: Double? = null, y: Double? = null)`. It is either a structure (`structureId` set, not blank) or a free point (`x` metres east and `y` metres south of the site centre), never both and never neither; the `init` block enforces it. Factories: `TaskSpot.onStructure(structureId)` and `TaskSpot.at(x, y)`.

No screen of the Tasks area sets `spot`. The Edit task form only carries the stored value over.

## Repository interfaces

`TasksRepository` (`model/task/TasksRepository.kt`):

- `fun getNewUid(): String`: returns a new unique task id.
- `suspend fun getAllTasks(eventId: String): List<Task>`: every task whose `eventId` matches. Throws `NotCachedException` when the app is offline and the list was never loaded.
- `suspend fun getTask(taskId: String): Task`: throws `NoSuchElementException` when the task does not exist, `NotCachedException` when the app is offline and the task was never loaded.
- `suspend fun addTask(task: Task)`: throws `IllegalArgumentException` when a task with the same id already exists.
- `suspend fun editTask(taskId: String, newValue: Task)`: replaces the stored task. Throws `IllegalArgumentException` when `newValue.taskId != taskId`, `NoSuchElementException` when the task does not exist, `NotCachedException` when the app is offline and the task was never loaded. Offline, a remote implementation keeps the edit on the phone and returns at once.
- `suspend fun deleteTask(taskId: String)`: throws `NoSuchElementException` when the task does not exist.

The interface documents that remote implementations can throw other exceptions when the storage cannot be reached or holds invalid data.

## Implementations

### `TaskRepositoryFirebase` (`model/task/TaskRepositoryFirebase.kt`)

Constructor: `TaskRepositoryFirebase(db: FirebaseFirestore, pendingChanges: () -> PendingChangesStore, isOnline: () -> Boolean)`. The last two default to the store and the connectivity of the app. Tasks are stored as documents of the top-level collection `tasks` (`TASK_COLLECTION_PATH`), with the task id as document id.

- `getNewUid()` returns `UUID.randomUUID().toString()`.
- `getAllTasks(eventId)` queries `whereEqualTo("eventId", eventId)` and maps each document. Offline, it adds the tasks of the event created offline. An empty result read from the cache counts as never loaded and throws `NotCachedException`, unless the event itself was created offline and still waits: the stored list is then empty.
- `getTask` returns a task created offline from its waiting creation. Otherwise it reads the document and throws `NoSuchElementException` if it does not exist.
- `addTask`, `editTask` and `deleteTask` each run a Firestore transaction that first reads the document: `addTask` fails with `IllegalArgumentException` if it exists and otherwise calls `set`; `editTask` throws `NoSuchElementException` if it is missing and otherwise calls `update` with the full field map; `deleteTask` throws `NoSuchElementException` if it is missing and otherwise deletes it.
- `editTask` does not write at once when the app is offline, or when an edit or an action of the same task still waits: it keeps the edit in the pending changes, with the task as the phone has it (`baseData`), and returns. The edit is sent on reconnect by an `EditReplayer`, only if nobody changed the task since (see [[Offline changes]]).
- `readStoredTask(id, fields)` (internal) rebuilds a task from its stored fields, without the waiting changes. `TaskActionReplayer` uses it.

Every task is read as its waiting edit leaves it and, offline only, as the waiting actions leave it too (see [[Offline task actions]]).

All reads are one-shot calls, through `getOrThrowIfNotCached`: from the server online, from the cache offline. There is no snapshot listener, so nothing in this repository updates in real time.

Field mapping (`Task.toStoredData()` / `dataToTask`):

| Firestore field | Written as | Read back |
|---|---|---|
| `taskId` | string | string, falls back to the document id |
| `eventId` | string | required, else `IllegalStateException` "Task '…' has missing eventId" |
| `title` | string | required, same error |
| `description` | string | `""` when missing |
| `startTime`, `endTime` | `ZonedDateTime.toString()` or null | `ZonedDateTime.parse` |
| `estimatedTime` | nanoseconds (`Duration.toNanos()`) or null | `Duration.ofNanos` |
| `location` | `Location.toMap()` or null | `readStoredLocation`, which returns null for a plain string and throws `IllegalArgumentException` for invalid data |
| `priority` | enum name | `Priority.valueOf`, `NONE` when missing |
| `maxAssign` | number | `1` when missing |
| `assignees` | list of user uids | each uid is loaded with `UsersRepositoryFirebase.getUser(uid)`; a non-string entry throws `IllegalArgumentException` |
| `takenAt` | map uid to `ZonedDateTime.toString()` | parsed; invalid entries throw `IllegalArgumentException` |
| `spot` | map `structureId`, `x`, `y`, or null | `TaskSpot`, null when the field is missing |
| `completed` | boolean | `false` when missing |
| `ownerId` | string | required; a document without it is an error |
| `voiceNote` | `VoiceNote.toMap()` or null | `VoiceNote.fromMap`; invalid data throws `IllegalArgumentException` naming the task |

Because assignees are stored as uids, reading one task reads one user document per assignee. The repository creates its own `UsersRepositoryFirebase` lazily; it does not take a `UsersRepository` as a dependency.

### `TasksRepositoryLocal` (`model/task/TasksRepositoryLocal.kt`)

An in-memory `MutableList<Task>`, used by `DataRepositoryLocal`. `getNewUid()` returns a counter starting at `"0"`. The other methods follow the interface contract: `addTask` throws `IllegalArgumentException` on a duplicate id, `editTask` throws `IllegalArgumentException` on an id mismatch, and `getTask`, `editTask` and `deleteTask` throw `NoSuchElementException` for an unknown id. Nothing is persisted.

## Providers / dependency injection

`TasksRepositoryProvider` (`model/task/TasksRepositoryProvider.kt`) is an object with a mutable `repository` property. Reading it returns the override if one was set, otherwise a lazily built `TaskRepositoryFirebase(Firebase.firestore)`. `reset()` drops the override. The override is `@Volatile`.

`DataRepositoryFirebase` takes `TasksRepositoryProvider.repository` as the default of its `tasksRepository`; `DataRepositoryLocal` takes a `TasksRepositoryLocal()`. The ViewModels of this area never use the provider: they receive a `DataRepository` and read `dataRepository.tasksRepository`.

The cross-repository operations the Tasks screens call on `DataRepository`:

- `addTask(task)`: stores the task, adds it to its event, and adds its id to `User.tasksAssigned` of the owner and of each assignee. Rolls back on failure.
- `deleteTask(taskId)`: first removes the voice note of the task and its audio file, then deletes the task, removes it from its event and from `User.tasksAssigned` of the owner and assignees. Offline it throws `IOException`.
- `joinTask(taskId, userId)`: `task.addAssignee(user)`, updates the event, and adds the task to the user's `tasksAssigned` if missing.
- `quitTask(taskId, userId)`: `task.removeAssignee(userId)`, updates the event, and removes the task from the user's `tasksAssigned`.
- `markTaskDone(taskId, userId)`: saves `task.complete()` of the latest stored task with `editTask`, unless it is already done. The event and the users are not written.

Offline, all of these except `deleteTask` are kept and done again on reconnect, see [[Offline task actions]].

An event document stores only the ids of its tasks (field `tasks`).

## Files

- `app/src/main/java/com/android/festivar/model/task/Task.kt`
- `app/src/main/java/com/android/festivar/model/task/Priority.kt`
- `app/src/main/java/com/android/festivar/model/task/TaskSpot.kt`
- `app/src/main/java/com/android/festivar/model/task/TasksRepository.kt`
- `app/src/main/java/com/android/festivar/model/task/TaskRepositoryFirebase.kt`
- `app/src/main/java/com/android/festivar/model/task/TasksRepositoryLocal.kt`
- `app/src/main/java/com/android/festivar/model/task/TasksRepositoryProvider.kt`

## Related

- [[Tasks]], [[Offline task actions]], [[Offline changes]]
- [[Tasks overview]], [[Task details]], [[Create task]], [[Edit task]], [[My tasks]], [[Task voice note]]
- [[Data repository]], [[Events]], [[Profile and users]], [[Voice notes and audio]], [[Map and AR]]
