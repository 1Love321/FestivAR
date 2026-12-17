---
co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
tags: [festivar, map-and-ar]
area: Map and AR
---
# AR placement and compass

The computations behind the [[AR view]], in `model/ar`: reading the compass, working out which way the anchor faces, and converting between the plan of the site and the space around the anchor. No ARCore type appears in the files of this note; `ArSupport.kt`, in the same package, is described in [[Map and AR model]].

## Conventions

- Plan: `LocalPosition` in metres from the origin of the site, `x` east and `y` north; rotations in degrees clockwise from north. The origin is where the event is pinned on the map.
- AR: around the anchor, `x` to its right, `y` up, `z` towards its back, so what is in front has a negative `z`; a yaw is counter-clockwise seen from above.

## Compass

`HeadingSource` in `CompassHeadingSource.kt`
- `headings: Flow<Double>`: the direction the back camera looks, in degrees clockwise from north, in `[0, 360)`, smoothed. Nothing is emitted without the sensor.
- `reliable: Flow<Boolean>`: whether the compass can be trusted; emits nothing by default.

`CompassHeadingSource(context)`: the implementation, over `Sensor.TYPE_ROTATION_VECTOR` with `SENSOR_DELAY_UI`. It needs no permission and keeps only the application context. A listener is registered while a flow is collected.
- Each reading goes through `backCameraHeading(rotationVector)` (internal), which remaps the axes (`AXIS_X`, `AXIS_Z`) so that the azimuth is right for a phone held upright, then through `smoothHeading`. A reading whose first four values are not all finite is skipped.
- `reliable` is `true` when the heading error given by the sensor (its fifth value, in radians) is at most 15 degrees, and emits only when the answer changes. A missing, negative or non-finite error is ignored.
- The heading is magnetic.

`Heading.kt`
- `headingDifference(from, to)`: the signed turn the short way round, in `(-180, 180]`, positive clockwise.
- `smoothHeading(previous, sample, weight)`: a low pass filter, `previous + weight * headingDifference(previous, sample)`, normalized. Without a previous heading it is the sample. The weight must be in `(0, 1]`; the compass uses `DEFAULT_HEADING_WEIGHT = 0.15`.

`magneticDeclinationDegrees(position)` in `Declination.kt` (internal): the declination at a place today, at sea level, from Android's `GeomagneticField`, positive east. A magnetic heading plus this value is a heading from true north.

## Heading of the anchor

`anchorHeadingDegrees(cameraHeadingDegrees, cameraForwardX, cameraForwardZ, anchorForwardX, anchorForwardZ): Double?` in `AnchorHeading.kt`
- The turn of the ARCore world around the vertical is arbitrary, so the heading of the anchor is that of the camera plus the clockwise angle from the forward direction of the camera to that of the anchor. The angle of a direction is `atan2(x, -z)`.
- `null` when a direction is shorter than `MIN_HORIZONTAL_FORWARD_LENGTH` (0.1) on the ground: a camera that looks within about 6 degrees of straight up or down faces no direction.
- Throws `IllegalArgumentException` when a value is not finite.

## Plan to AR and back

`ArPlacement.kt`
- `ArPlacement(x, z, yawDegrees)`: where something sits around the anchor.
- `toArPlacement(position, rotationDegrees, anchorPosition, anchorHeadingDegrees)`: the offset from the anchor is turned by minus the heading with `rotateClockwise`; then `x = turned.x`, `z = -turned.y` and `yawDegrees = normalizeDegrees(anchorHeadingDegrees - rotationDegrees)`. `ArUiState.placements` uses it to draw the objects.
- `toPlanPosition(x, z, anchorPosition, anchorHeadingDegrees)`: the inverse for a position. `ArViewModel.onGroundTapped` uses it to store an object where the ground was tapped.

## Default sizes

`ObjectSize(widthMeters, depthMeters, heightMeters)` and `PlacedObjectKind.defaultSize()` in `DefaultSizes.kt` give the size of a new object:

| Kind | Width | Depth | Height |
| --- | --- | --- | --- |
| `STAGE` | 6 m | 4 m | 1 m |
| `TENT` | 3 m | 3 m | 2.5 m |
| `TABLE` | 1.8 m | 0.8 m | 0.75 m |
| `BAR` | 2 m | 0.6 m | 1.1 m |
| `BARRIER` | 2.5 m | 0.1 m | 1.1 m |
| `OTHER` | 1 m | 1 m | 1 m |

## Files

- `app/src/main/java/com/android/festivar/model/ar/CompassHeadingSource.kt`
- `app/src/main/java/com/android/festivar/model/ar/Heading.kt`
- `app/src/main/java/com/android/festivar/model/ar/Declination.kt`
- `app/src/main/java/com/android/festivar/model/ar/AnchorHeading.kt`
- `app/src/main/java/com/android/festivar/model/ar/ArPlacement.kt`
- `app/src/main/java/com/android/festivar/model/ar/DefaultSizes.kt`

## Related

- [[Map and AR]]
- [[AR view]]
- [[AR layout and areas]]
- [[Placed objects and site areas]]
- [[Map geometry]]
