---
co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
tags: [festivar, data-repository]
area: Data repository
---
# Offline changes

How the app works without a connection: what it reads from the phone, how a change made offline is kept, and how it is sent on reconnect. The code is in `model/offline`, `model/connectivity`, `model/firestore` and `model/storage`. The changes proper to one area are described in the notes of that area.

## Behaviour

1. Offline, the repositories read the Firestore cache. Data that was never loaded throws `NotCachedException`.
2. A change that may wait is checked on the data the phone has, then added to the `PendingChangesStore`, which is also written to a file. The caller returns at once, without the server.
3. Until it is sent, the repositories read the stored data with the waiting change applied, so the screens show it at once.
4. Each time the app is online, the `PendingChangesSync` sends the waiting changes in the order they were made.
5. Each change is either applied or refused. A refused change is logged, removed from the store and added to `PendingChangesSync.refused`. No screen reads `refused`, so the user is not told.

A change is also kept while the app is online if it must go behind a waiting one, for example an edit of a task that has an action waiting. The sync sends it at once.

The other changes need the connection: deletions, joining and leaving an event, creating a chat (see [[Cross-repository operations]]), changing the announcements of an event or the areas and objects of its site, and uploading a file.

## What can wait

| Collection of the change | Kind | What it holds | Sent by | Details |
|---|---|---|---|---|
| `tasks`, `events`, `users`, `chats` | `EDIT` | The edited document | `EditReplayer` | below |
| `task-actions` | `ACTION` | `TaskAction`: take, give back, mark done, create | `TaskActionReplayer` | [[Offline task actions]] |
| `event-creations` | `ACTION` | A new event | `EventCreationReplayer` | [[Offline event changes]] |
| `member-actions` | `ACTION` | `MemberAction`: kick, change role | `MemberActionReplayer` | [[Offline event changes]] |
| `chat-messages` | `ACTION` | `WaitingMessage`: a message and its chat | `ChatMessageReplayer` | [[Chat model]] |

The last four names are not Firestore collections.

## Model

### `PendingChange`

| Field | Type | Meaning |
|---|---|---|
| `id` | `String` | Identifies the change in the store. |
| `collection` | `String` | Where the change belongs, as in the table above. It chooses the replayer. |
| `documentId` | `String` | The changed document. An action on a task or a member and a message each use their own `id`, so they are never merged. An event creation uses the `eventId`. |
| `kind` | `PendingChangeKind` | `CREATE`, `EDIT` or `ACTION`. No production code builds a `CREATE`. |
| `data` | `Map<String, Any?>` | The data to write. Only strings, numbers, booleans, null, lists and maps. |
| `baseData` | `Map<String, Any?>?` | For an `EDIT`, the document as the phone had it. `null` by default. |

### `PendingChangesStore(file: File? = null, ioDispatcher = Dispatchers.IO)`

- `changes: StateFlow<List<PendingChange>>`: the waiting changes, in order. `isWaiting(collection, documentId)` tells whether a document has one.
- `add(change)`: a document has at most one change waiting. A later one replaces only the `data` of the waiting one, which keeps its place, its kind and its `baseData`.
- `remove(change)`: forgets a refused change. `markApplied(change)`: forgets a written one. If a later change was merged into it while it was sent, it stays. After `markApplied` it becomes an `EDIT` whose `baseData` is the data just written.
- The writes are serialized by a `Mutex`. With a `file`, the changes are stored in it as JSON: the JSON is written to `<name>.next`, which then replaces the file in one move. Without one, they are kept in memory only.
- A value that cannot be kept in JSON throws `IllegalArgumentException`. After a restart, a number with no decimal part is read back as a `Long`.
- The file is read when the store is created. If it cannot be read, the error is logged and the store starts empty.

`PendingChangesStoreProvider` holds the one store of the app. `init(context)` builds it on `pending_changes.json` in the files folder of the app. `store` is the one that was set, else the one built by `init`, else one kept in memory. `reset()` undoes an assignment.

### `PendingChangesSync(store, connectivity, replayers, scope)`

- `start()` collects `isOnline` and `changes` together. It sends the waiting changes when the app starts online, when the connection comes back, and when a change is added online.
- For each change it calls the replayer of its `collection`. A collection without a replayer is logged and skipped.
- `ReplayResult.Applied` calls `store.markApplied`; `ReplayResult.Refused(reason)` calls `store.remove` and adds a `RefusedChange(change, reason)` to `refused`.
- If a replayer throws, the server is considered out of reach: the sync stops there, so that the next changes are not sent before this one. All are tried again at the next change kept or the next reconnect.
- `forgetRefused(change)` removes a change from `refused`. Nothing in `app/src/main` calls it.

`PendingChangesSyncProvider.start(connectivity, ...)` starts the one sync of the app, in its own scope on `Dispatchers.Default`. Later calls return the same sync. `replayersOf(db)` builds the eight replayers: four `EditReplayer`s and the four action replayers. The action replayers share a `DataRepositoryFirebase` whose store is empty and which is always online, so an action is written at once and does not read itself as already done.

### The replayers

`PendingChangeReplayer` has a `collection` and `replay(change): ReplayResult`, which throws when the server cannot be reached.

**`EditReplayer(db, collection, actionFields, what)`** writes an edit in a transaction, only if nobody changed the document since the phone had it:

1. The document no longer exists: refused.
2. The server already has the data: applied, without a write.
3. The document differs from `baseData`: refused.
4. Otherwise the fields are updated.

The `actionFields` are neither compared nor written, because they change only through the actions:

| Collection | `actionFields` |
|---|---|
| `tasks` | `assignees`, `takenAt`, `completed` (`TASK_ACTION_FIELDS`) |
| `events` | `EVENT_ACTION_FIELDS`, listed in [[Offline event changes]] |
| `users` | `joinedEvents`, `tasksAssigned` (`USER_ACTION_FIELDS`) |
| `chats` | `messages` (`CHAT_ACTION_FIELDS`) |

`sameValues(a, b)` compares numbers by value, and takes a missing key as a null value.

**`replayAction(tag, change, gone, read, apply, refreshCache)`** is shared by the four action replayers. It reads the action, does it again on the latest data of the server, and turns the failures into a result. An action that cannot be read, `NoSuchElementException`, `IllegalArgumentException` and `IllegalStateException` are refused. So is a `DataInconsistencyException`, when the action was written in part.

Both treat a `FirebaseFirestoreException` the same way: `UNAVAILABLE`, `DEADLINE_EXCEEDED` and `ABORTED` are rethrown, so the change is sent later; any other code refuses it. After a change is applied, both read what it wrote back from the server, because a transaction does not update the cache. A failure of this read is only logged.

### Connectivity

`ConnectivityRepository` has one property, `isOnline: StateFlow<Boolean>`.

- `ConnectivityRepositoryAndroid(context, scope)` listens to the default network of the device. A network counts as online only with `NET_CAPABILITY_INTERNET` and `NET_CAPABILITY_VALIDATED`, so a Wi-Fi behind a login page is offline. It stops listening 5 seconds after the last collector left.
- `ConnectivityRepositoryLocal(online = true)` changes only with `setOnline`.
- `ConnectivityRepositoryProvider`: `init(context)` builds the Android one. `repository` is the one that was set, else the Android one, else a local one that is always online. `reset()` undoes an assignment.

### Firestore cache and reads

- `FirestoreCache.init()` turns on the persistent cache of Firestore, limited to 250 MB (`FIRESTORE_CACHE_SIZE_BYTES`), so the data can be read offline after a restart too.
- `getOrThrowIfNotCached()` exists on `Query` and `DocumentReference`. Online it does a plain `get()`. Offline it reads `Source.CACHE` at once instead of waiting for Firestore to find out that it is offline.
- It throws `NotCachedException` for a document that is not cached, and for a query whose result is empty and comes from the cache: Firestore does not tell a query never loaded from one with no match.
- The event, task, user, chat, site area and placed object repositories use it for their one-shot reads. The lookup of an event by join code does not: it always does a plain `get()`.

### File uploads

Files are never kept for later. `StorageRetries.init()` makes an upload, a download URL or a deletion of Firebase Storage fail after 30 seconds of retries (`STORAGE_RETRY_LIMIT_MS`).

## Screen

`FestivAR` collects `isOnline` and provides it to every screen through `LocalIsOnline` (`ui/components/offline/Offline.kt`). The same file holds `OnlineOnly`, which greys out an action while offline and can say why, and `OfflineBanner` ("You are offline"), which no screen uses.

## Startup

1. `FestivARApplication.onCreate` calls `PendingChangesStoreProvider.init`, then, if Firebase is started, `FirestoreCache.init` and `StorageRetries.init`. Firestore refuses a change of its settings once it has been used, so this runs before any read.
2. `MainActivity.onCreate` calls `ConnectivityRepositoryProvider.init`, then, if Firebase is started, `PendingChangesSyncProvider.start`.

The sync runs only while the process of the app does. Changes still waiting when it stops are sent the next time the app is opened online.

## Files

- `app/src/main/java/com/android/festivar/model/offline/ActionReplay.kt`
- `app/src/main/java/com/android/festivar/model/offline/EditReplayer.kt`
- `app/src/main/java/com/android/festivar/model/offline/PendingChange.kt`
- `app/src/main/java/com/android/festivar/model/offline/PendingChangeReplayer.kt`
- `app/src/main/java/com/android/festivar/model/offline/PendingChangesStore.kt`
- `app/src/main/java/com/android/festivar/model/offline/PendingChangesStoreProvider.kt`
- `app/src/main/java/com/android/festivar/model/offline/PendingChangesSync.kt`
- `app/src/main/java/com/android/festivar/model/offline/PendingChangesSyncProvider.kt`
- `app/src/main/java/com/android/festivar/model/connectivity/ConnectivityRepository.kt`
- `app/src/main/java/com/android/festivar/model/connectivity/ConnectivityRepositoryAndroid.kt`
- `app/src/main/java/com/android/festivar/model/connectivity/ConnectivityRepositoryLocal.kt`
- `app/src/main/java/com/android/festivar/model/connectivity/ConnectivityRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/firestore/FirestoreCache.kt`
- `app/src/main/java/com/android/festivar/model/firestore/FirestoreReads.kt`
- `app/src/main/java/com/android/festivar/model/firestore/NotCachedException.kt`
- `app/src/main/java/com/android/festivar/model/storage/StorageRetries.kt`
- `app/src/main/java/com/android/festivar/ui/components/offline/Offline.kt`
- `app/src/main/java/com/android/festivar/FestivARApplication.kt`
- `app/src/main/java/com/android/festivar/MainActivity.kt`

## Related

- [[Data repository]]
- [[Cross-repository operations]]
- [[Offline task actions]]
- [[Offline event changes]]
- [[Events model]]
- [[Chat model]]
- [[Users model]]
- [[Offline components]]
- [[App startup]]
