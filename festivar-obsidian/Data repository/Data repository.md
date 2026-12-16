---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, data-repository]
area: Data repository
---
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Data repository

`DataRepository` is the single object through which the ViewModels reach the stored data (`ArEntryViewModel` is the exception: it receives only the `eventsRepository`). It is an interface that holds the feature repositories (authentication, tasks, events, users, chats, placed objects, site areas, image and audio storage) as properties, and it implements, as default methods, the operations that must change several repositories together, such as creating an event or joining a task. There are two implementations, `DataRepositoryFirebase` for the app and `DataRepositoryLocal` for in-memory use. One instance is created in the root composable `FestivAR` and passed down through the navigation graphs into each ViewModel constructor.

## What it holds

| Property | Type | Used for |
|---|---|---|
| `authRepository` | `AuthRepository` | Current user, sign-in, sign-up, sign-out. See [[Authentication]]. |
| `tasksRepository` | `TasksRepository` | Stored `Task`s. See [[Tasks]]. |
| `eventsRepository` | `EventsRepository` | Stored `Event`s. Announcements are part of the event model (`model/event/announcement`), so there is no separate announcements repository. See [[Events]], [[Announcements]]. |
| `usersRepository` | `UsersRepository` | Stored `User`s. See [[Profile and users]]. |
| `chatRepository` | `ChatRepository?` | Stored chats. Nullable: the chat operations throw `IllegalStateException` when it is null, and `createEvent` / `deleteEvent` skip the chat part. See [[Chat]]. |
| `imageStorage` | `ImageStorage` | Uploaded images: chat images (sub-folder `"chat"`, `ChatViewModel`), profile pictures (`"pfp"`, `ProfileViewModel`) and event images (`"events"`, `EventImageHandler`, built by `CreateEventViewModel` and `EditEventViewModel`). |
| `audioRepository` | `AudioRepository` | Audio files. `DataRepository` uses it only to delete the files of voice notes and voice messages. See [[Voice notes and audio]]. |
| `placedObjectsRepository` | `PlacedObjectsRepository?` | Objects placed on the site of an event. When null, the operations skip the objects. See [[Placed objects and site areas]]. |
| `siteAreasRepository` | `SiteAreasRepository?` | Areas of the site of an event. When null, `addArea`, `renameArea` and `deleteArea` throw `IllegalStateException`, and `deleteEvent` skips the areas. See [[Placed objects and site areas]]. |
| `pendingChanges` | `PendingChangesStore?` | Where the changes made offline wait until they are sent; null to always write at once. See [[Offline changes]]. |

It also has `isOnline(): Boolean`, which tells whether the writes can be done at once. `ProfileViewModel` reads it too.

Not part of `DataRepository`: the recorder, the player and the audio storage that record, play and upload voice notes (given to the task and chat graphs through `VoiceNoteServices`, see [[Voice notes and audio]]) and the location search (`LocationRepositoryProvider`, see [[Map and AR]]), which the create and edit event and task ViewModels take as a constructor parameter, with the provider's repository as default.

ViewModels use the properties for reads and for writes that touch one repository (for example `dataRepository.eventsRepository`), and the methods of `DataRepository` itself for writes that span several. The methods are described in [[Cross-repository operations]].

## Implementations

### `DataRepositoryFirebase`

The implementation used by the app. All constructor parameters have defaults:

| Parameter | Default |
|---|---|
| `authRepository` | `AuthRepositoryFirebase()` |
| `tasksRepository` | `TasksRepositoryProvider.repository` |
| `eventsRepository` | `EventsRepositoryProvider.repository` |
| `usersRepository` | `UsersRepositoryProvider.repository` |
| `chatRepository` | `ChatRepositoryProvider.repository` |
| `imageStorage` | `null` |
| `placedObjectsRepository` | `PlacedObjectsRepositoryProvider.repository` |
| `siteAreasRepository` | `SiteAreasRepositoryProvider.repository` |
| `audioRepository` | `AudioRepositoryProvider.repository` |
| `pendingChangesStore` | `{ PendingChangesStoreProvider.store }` |
| `online` | `{ ConnectivityRepositoryProvider.repository.isOnline.value }` |

- The class itself contains no Firebase call except for the image storage. The Firestore-backed repositories come from the per-feature providers.
- `imageStorage` is a property with a getter: it returns the instance passed to the constructor, or, when none was passed, `ImageStorageFirebase(Firebase.storage.reference)`. In that case a new `ImageStorageFirebase` is built on every read of the property, and `Firebase.storage` is only touched when the property is read.
- `pendingChangesStore` and `online` are functions, called each time `pendingChanges` or `isOnline()` is read.

### `DataRepositoryLocal`

Keeps its data in memory. Its KDoc says it is meant for tests and previews.

| Parameter | Default |
|---|---|
| `authRepository` | none, must be given |
| `tasksRepository` | `TasksRepositoryLocal()` |
| `eventsRepository` | `EventsRepositoryLocal()` |
| `usersRepository` | `UsersRepositoryLocal()` |
| `chatRepository` | `ChatRepositoryLocal()` |
| `imageStorage` | `ImageStorageLocal()` |
| `placedObjectsRepository` | `PlacedObjectsRepositoryLocal()` |
| `siteAreasRepository` | `SiteAreasRepositoryLocal()` |
| `audioRepository` | `AudioRepositoryLocal()` |
| `pendingChanges` | `null` |
| `online` | `{ true }` |

All local repositories start empty. `app/src/main` contains no in-memory `AuthRepository`, which is why `authRepository` has no default. Nothing in `app/src/main` constructs a `DataRepositoryLocal`.

Both implementations only supply the properties and `isOnline()`. The cross-repository methods are default methods of the interface, so they behave the same with both.

## How it is provided to ViewModels

1. `FestivAR` (in `MainActivity.kt`) has the parameter `dataRepository: DataRepository = remember { DataRepositoryFirebase() }`. `MainActivity` calls `FestivAR()` without arguments, so the app uses one `DataRepositoryFirebase` for the lifetime of the composition.
2. `FestivAR` passes it to the six feature graphs: `authGraph`, `eventGraph`, `taskGraph`, `announcementGraph`, `chatGraph`, `profileGraph`.
3. Each destination creates its ViewModel with `viewModel { SomeViewModel(..., dataRepository) }`. Every ViewModel in `ui/` except `ArEntryViewModel` (which takes an `EventsRepository`) takes `dataRepository: DataRepository` as a constructor parameter, without a default value, and reads the repositories it needs from it (for example `private val eventsRepository: EventsRepository = dataRepository.eventsRepository`).
4. `RequireSignedIn` also receives it and uses `dataRepository.authRepository` for the sign-in gate (see [[App startup]]).

No ViewModel or screen imports a repository implementation or a provider for these repositories. There is no dependency injection framework.

### `DataRepositoryProvider`

`DataRepositoryProvider` is an `object` with the same shape as the per-feature providers: a lazy `DataRepositoryFirebase()`, a `@Volatile` `override`, a `repository` property whose getter returns `override ?: firebaseRepository`, and `reset()`. **Nothing in `app/src/main` reads it.** `FestivAR` creates its own `DataRepositoryFirebase()` instead, so assigning `DataRepositoryProvider.repository` has no effect on the running app.

### The old per-feature providers still exist

These `object`s are still in `app/src/main` next to `DataRepository`:

| Provider | Default repository | Read in `app/src/main` by |
|---|---|---|
| `EventsRepositoryProvider` | `EventRepositoryFirebase(Firebase.firestore)` | default argument of `DataRepositoryFirebase` |
| `TasksRepositoryProvider` | `TaskRepositoryFirebase(Firebase.firestore)` | default argument of `DataRepositoryFirebase` |
| `UsersRepositoryProvider` | `UsersRepositoryFirebase(Firebase.firestore)` | default arguments of `DataRepositoryFirebase` and of `AuthRepositoryFirebase` |
| `ChatRepositoryProvider` | `ChatRepositoryFirebase(Firebase.firestore)` | default argument of `DataRepositoryFirebase` |
| `PlacedObjectsRepositoryProvider` | `PlacedObjectsRepositoryFirebase(Firebase.firestore)` | default argument of `DataRepositoryFirebase` |
| `SiteAreasRepositoryProvider` | `SiteAreasRepositoryFirebase(Firebase.firestore)` | default argument of `DataRepositoryFirebase` |
| `AudioRepositoryProvider` | `AudioStorageFirebase()` | default argument of `DataRepositoryFirebase` |
| `LocationRepositoryProvider` | `NominatimLocationRepository(OkHttpClient())` | `ui/components/map/LocationSearch.kt` and `FormLocationSearch.kt`, and the default `locationRepository` argument of `CreateEventViewModel`, `EditEventViewModel`, `CreateTaskViewModel` and `EditTaskViewModel` (not through `DataRepository`) |

Each one builds its default repository lazily, holds a `@Volatile` `override`, and offers `repository` (get and set) and `reset()`. There is no provider for `AuthRepository` or `ImageStorage`. `PendingChangesStoreProvider` and `ConnectivityRepositoryProvider` work differently, since they need a `Context`: see [[Offline changes]].

Because `DataRepositoryFirebase` reads the repository providers in its default arguments, the provider values are captured when the `DataRepositoryFirebase` is constructed. A provider that is assigned afterwards does not change an existing `DataRepositoryFirebase`.

`AuthRepositoryFirebase` takes its own `usersRepository` from `UsersRepositoryProvider.repository`. With the defaults this is the same instance as `DataRepositoryFirebase.usersRepository`; when `DataRepositoryFirebase` is built with an explicit `usersRepository` but the default `authRepository`, the two differ.

## How it can be replaced (production side)

The production code offers these seams, without any test-only code in `app/src/main`:

- `FestivAR(dataRepository = ...)`: the whole app UI runs on the given `DataRepository`. `startDestinationOverride`, `credentialManager`, `voiceNoteServices` and `connectivity` are replaceable in the same way.
- ViewModel constructors: each takes a `DataRepository`, so a ViewModel can be built directly with a `DataRepositoryLocal` or any other implementation.
- `DataRepositoryLocal(authRepository, ...)`: each repository can be replaced individually; its KDoc gives the example of a repository that fails on purpose to exercise the rollback.
- `DataRepositoryFirebase(...)`: each repository can also be passed explicitly.
- The per-feature providers: assigning `XRepositoryProvider.repository` before a `DataRepositoryFirebase()` is created makes that instance use the assigned repository, and never builds the Firestore one; `reset()` undoes it.
- `DataRepositoryProvider.repository` can be assigned, but, as said above, the app does not read it.

## Offline and caching behaviour

- `DataRepository` keeps no cache of its own. Firestore keeps the data it read on the disk, and the repositories read it from there when the app is offline.
- Offline, some operations are checked on the data the phone has, then kept in `pendingChanges` and sent on reconnect; the others need the connection. [[Cross-repository operations]] says which, and [[Offline changes]] describes the cache, the queue and the sync. [[Offline event changes]] covers the events and their members.
- `DataRepositoryLocal` holds everything in memory and loses it when the object is discarded.
- The multi-step writes are not atomic: see the limits in [[Cross-repository operations]].

## Files

- `app/src/main/java/com/android/festivar/model/datarepository/DataRepository.kt`
- `app/src/main/java/com/android/festivar/model/datarepository/DataRepositoryFirebase.kt`
- `app/src/main/java/com/android/festivar/model/datarepository/DataRepositoryLocal.kt`
- `app/src/main/java/com/android/festivar/model/datarepository/DataRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/images/ImageStorage.kt` (`ImageStorage`, `ImageStorageLocal`)
- `app/src/main/java/com/android/festivar/model/images/ImageStorageFirebase.kt`
- `app/src/main/java/com/android/festivar/MainActivity.kt`
- `app/src/main/java/com/android/festivar/model/event/EventsRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/task/TasksRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/user/UsersRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/chat/ChatRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/map/LocationRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/map/placedobject/PlacedObjectsRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/map/area/SiteAreasRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/audio/AudioRepositoryProvider.kt`
- `app/src/main/java/com/android/festivar/model/authentication/AuthRepositoryFirebase.kt`

## Related

- [[Cross-repository operations]]
- [[Offline changes]]
- [[Offline event changes]]
- [[Security rules]]
- [[Navigation and app shell]]
- [[Authentication]]
- [[Events]]
- [[Announcements]]
- [[Tasks]]
- [[Chat]]
- [[Profile and users]]
- [[Voice notes and audio]]
- [[Map and AR]]
