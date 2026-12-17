---
co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
tags: [festivar, map-and-ar]
area: Map and AR
---
# Placed objects and site areas

The stored layout of an event: the objects placed on its site (`PlacedObject`, for example a stage or a tent) and the areas that split the site (`SiteArea`, for example a hall or a courtyard). Only the [[AR view]] shows and changes them; the maps do not draw them.

## Data classes

`PlacedObject(objectId, eventId, name, kind: PlacedObjectKind, position: LocalPosition, widthMeters, depthMeters, heightMeters, rotationDegrees, areaId: String? = null)` in `model/map/placedobject/PlacedObject.kt`
- `position` is the centre of the object, in metres from the origin of the site. `rotationDegrees` is clockwise from north. `areaId` is `null` for the default area.
- `init` throws `IllegalArgumentException` unless the ids and the name are not blank, the name has at most 40 characters (`PLACED_OBJECT_NAME_MAX_LENGTH`), each size is finite, above 0 and at most 100 m (`PLACED_OBJECT_MAX_SIZE_METERS`), the rotation is in `[0, 360)`, and `areaId` is `null` or not blank.
- `toMap()`: one field per property, the position as `x` and `y`, the kind by its name, and `areaId` only when there is one.
- `PlacedObject.fromMap(map)`: an unknown kind becomes `OTHER`, a missing `areaId` is the default area, and the rotation is normalized. A missing field or a wrong type throws `IllegalArgumentException`.

`PlacedObjectKind`: `STAGE`, `TENT`, `TABLE`, `BAR`, `BARRIER`, `OTHER`.

`SiteArea(areaId, eventId, name)` in `model/map/area/SiteArea.kt`
- `init`: nothing blank, and a name of at most 40 characters (`SITE_AREA_NAME_MAX_LENGTH`).
- `nameKey`, from the function `areaNameKey(name)`: the name trimmed and in lower case, by which two areas are compared.
- `toMap()` / `SiteArea.fromMap(map)`: the fields `areaId`, `eventId`, `name`.
- The default area ("Main area" on the screen) is not stored.

## Repository interfaces

`PlacedObjectsRepository`
- `getNewId()`, `getObjects(eventId)`, `observeObjects(eventId): Flow<List<PlacedObject>>`.
- `addObject(obj)`: `IllegalArgumentException` when the event already has an object with that id.
- `deleteObject(eventId, objectId)`: `NoSuchElementException` when it does not exist.

`SiteAreasRepository`
- `getNewId()`, `getAreas(eventId)`, `observeAreas(eventId): Flow<List<SiteArea>>`.
- `addArea(area)`, `renameArea(eventId, areaId, name)`, `deleteArea(eventId, areaId)`, with the same exceptions. It does not check that names differ, nor delete the objects of an area: `DataRepository` does both.

The lists are in no particular order. `getObjects` and `getAreas` throw `NotCachedException` when the app is offline and the list was never loaded.

## Implementations

`PlacedObjectsRepositoryFirebase(db)` and `SiteAreasRepositoryFirebase(db)`
- Documents: `mapContents/{eventId}/objects/{objectId}` and `mapContents/{eventId}/areas/{areaId}`.
- Ids are random UUIDs. Adding, renaming and deleting each run in a Firestore transaction.
- The `observe` flows use a snapshot listener, removed when the collection stops, and emit only when the list changed. An error of the listener ends the flow with that error.
- A document that cannot be read is logged and skipped.

`PlacedObjectsRepositoryLocal` and `SiteAreasRepositoryLocal` keep everything in memory. They are the defaults of `DataRepositoryLocal`.

Firestore rules (`firestore.rules`, `mapContents/{eventId}/{kind}/{itemId}`): reading needs the rank `STAFF` or more; creating, updating and deleting need `STAFF_MANAGER` or more. A written document must carry the id of the event, its own id and a name that is not blank, of at most 40 characters.

## Operations of `DataRepository`

`DataRepository` holds both repositories as nullable properties, `placedObjectsRepository` and `siteAreasRepository` (see [[Data repository]]).
- `addArea(area)` and `renameArea(eventId, areaId, name)` throw `IllegalArgumentException` when another area of the event has the same `nameKey`. Two phones adding the same name at the same moment can still both succeed.
- `deleteArea(eventId, areaId)` deletes the objects of the area, then the area. If a write fails, the objects already deleted are put back.
- The three throw `IllegalStateException` without an areas repository.
- Deleting an event also deletes its objects and its areas, before the event document.

## Providers / dependency injection

`PlacedObjectsRepositoryProvider` and `SiteAreasRepositoryProvider`: `repository` is the Firestore one unless another was set, and `reset()` goes back to it. They are the defaults of `DataRepositoryFirebase`.

## Files

- `app/src/main/java/com/android/festivar/model/map/placedobject/` (`PlacedObject.kt`, `PlacedObjectKind.kt`, `PlacedObjectsRepository.kt`, `PlacedObjectsRepositoryFirebase.kt`, `PlacedObjectsRepositoryLocal.kt`, `PlacedObjectsRepositoryProvider.kt`)
- `app/src/main/java/com/android/festivar/model/map/area/` (`SiteArea.kt`, `SiteAreasRepository.kt`, `SiteAreasRepositoryFirebase.kt`, `SiteAreasRepositoryLocal.kt`, `SiteAreasRepositoryProvider.kt`)
- `app/src/main/java/com/android/festivar/model/datarepository/DataRepository.kt`

## Related

- [[Map and AR]]
- [[AR view]]
- [[AR layout and areas]]
- [[AR placement and compass]]
- [[Map geometry]]
- [[Data repository]]
- [[Event roles]]
