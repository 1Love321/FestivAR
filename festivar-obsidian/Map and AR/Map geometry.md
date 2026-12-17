---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, map-and-ar]
area: Map and AR
---
<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Map geometry

Pure Kotlin coordinate types and functions in `model/map/geometry`: no Android, Firebase or Google Maps type appears there. The design is that a site has one origin, a `GeoPosition`, and everything placed on the site is a `LocalPosition` in metres from that origin (x east, y north). Rotations are in degrees, clockwise from north, as on a compass.

What production code uses today: `GeoPosition` (inside `Location`, built by `NominatimLocationRepository`, and as the parameter type of the map composables), `EPFL_LOCATION` (the previews of the map composables, and where the position screens start without another location, see [[Event and task maps]]), `toLocal` (`groupTaskPins`, which groups the task pins of the maps of an event, see [[Event and task maps]]), `LocalPosition` (the position of a `PlacedObject`, see [[Placed objects and site areas]]), `rotateClockwise` (`groupTaskPins` and the placement of the objects in AR, see [[AR placement and compass]]) and `normalizeDegrees` (the headings of the AR view and the rotation of a `PlacedObject`).

## Data classes

`GeoPosition(latitude: Double, longitude: Double)` in `GeoPosition.kt`
- Degrees; latitude positive to the north, longitude positive to the east.
- `init` throws `IllegalArgumentException` unless both are finite, `latitude in -90.0..90.0` and `longitude in -180.0..180.0`.
- `toMap()`: `{"latitude": latitude, "longitude": longitude}`.
- `GeoPosition.fromMap(map)`: both values must be a `Number` ("The latitude must be a number." / "The longitude must be a number."), converted with `toDouble()`, then the `init` rules apply.

`LocalPosition(x: Double, y: Double)` in `LocalPosition.kt`
- Metres from the site origin: `x` east (negative west), `y` north (negative south). `init` requires both finite.

`EPFL_LOCATION = GeoPosition(46.5191, 6.5668)` in `MapCenter.kt`: a default location for the previews and tests of the map. The map of `EventLocationViewModel` starts there, and that of `TaskLocationViewModel` when the event of the task has no location.

## Functions

### Coordinates (`MapGeometry.kt`)

Earth radius: `EARTH_RADIUS_METERS = 6 371 000` (sphere).

`toLocal(origin, position): LocalPosition`, an equirectangular projection (flat Earth around the origin):
- `x = radians(wrapLongitude(position.longitude - origin.longitude)) * cos(radians(origin.latitude)) * R`
- `y = radians(position.latitude - origin.latitude) * R`
- The longitude difference is taken the short way round, so a site may lie across the antimeridian. The error grows with the square of the distance: about 3 cm at 1 km and under a metre at 5 km at the latitude of Lausanne. Not meant for an origin near a pole.

`normalizeDegrees(degrees)`: `((degrees % 360) + 360) % 360`, in `[0, 360)`. Requires a finite value ("The angle must be finite.").

`rotateClockwise(point, degrees): LocalPosition`: the point turned around the origin, clockwise seen from above. `x = point.x * cos + point.y * sin`, `y = -point.x * sin + point.y * cos`. A negative angle turns the other way. Requires a finite angle.

`wrapLongitude(degrees)` (private): a value already in `-180.0..180.0` is returned unchanged; otherwise `normalizeDegrees(degrees + 180) - 180`.

## Repository interfaces

None. This package is pure computation.

## Implementations

None. Only `GeoPosition.toMap` / `fromMap` define a stored shape (`latitude`, `longitude`), used inside `Location` (see [[Map and AR model]]).

## Providers / dependency injection

None.

## Files

- `app/src/main/java/com/android/festivar/model/map/geometry/GeoPosition.kt`
- `app/src/main/java/com/android/festivar/model/map/geometry/LocalPosition.kt`
- `app/src/main/java/com/android/festivar/model/map/geometry/MapCenter.kt`
- `app/src/main/java/com/android/festivar/model/map/geometry/MapGeometry.kt`

## Related

- [[Map and AR]]
- [[Map and AR model]]
- [[Event and task maps]]
- [[AR placement and compass]]
- [[Placed objects and site areas]]
- [[AR view]]
