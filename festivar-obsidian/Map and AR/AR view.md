---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, map-and-ar]
area: Map and AR
---
<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# AR view

The AR view of an event shows the camera, draws the horizontal planes ARCore detects, and lets the user place one anchor (a small ball) by tapping the ground. The objects placed on the site of the event are then drawn around it as boxes of their real size, turned with the compass. A member with `CAN_SEE_AR` reaches it from the "AR view" row of the event details, after the [[AR entry checks]]; a member with `CAN_EDIT_EVENT` can also add and delete objects and manage the areas. This note covers the session, the anchor, the camera and the ViewModel; the controls over the camera are in [[AR layout and areas]].

## Behaviour

1. The screen stacks, bottom to top: the camera (`ArCamera`), a full-screen message when the event is gone or the session failed, and the overlay (`ArOverlay`).
2. **Scanning** (`ArPhase.SCANNING`, the start): top row with a round back button and a pill showing the event title (one line, ellipsis) and the step "Scanning"; a dark hint in the middle, "Move your phone slowly to scan the ground", with a `Sync` icon; a bottom sheet titled "Looking for the ground" with body "Point the camera at the ground and move the phone slowly from side to side." The area picker is already under the top row.
3. **Ground found** (`PLANE_FOUND`): when a frame's updated planes contain one that is `TrackingState.TRACKING` and `Plane.Type.HORIZONTAL_UPWARD_FACING`, the camera reports it once per session, and once more if the session runs again after a failure. The pill reads "Ground found", the middle hint gives way to the layout controls, the sheet reads "Ground found" / "Tap the ground at your feet." Before tapping, the user says what they stand at: the place where the event is pinned (the default) or one of the objects.
4. **Anchor placed** (`ANCHOR_PLACED`): a single tap is stored and tested on the next frame (`frame.hitTest(x, y)`); the first hit that lies inside a tracked upward-facing horizontal plane (not a feature point, depth point or instant placement point) becomes an ARCore anchor. A ball of radius 0.05 m in `brandLime` (a fixed lime, not the theme's primary, which is ink in the light theme and would be lost over the camera feed) is drawn on it, raised by its radius so it rests on the ground. The pill reads "Anchor placed", the sheet "Anchor placed" / "The layout is drawn around you. Realign places the anchor again." A tap that meets no ground does nothing. A tap can place the anchor even while the overlay still says "Scanning", since the phase goes straight to `ANCHOR_PLACED`.
5. **Objects**: each visible object of the area shown is a lime box of its width, height and depth, resting on the ground, with its name 0.3 m above it, turned towards the camera. The box has an opacity of 0.35, or 0.7 when the object is selected. Long names get a smaller font so that they fit the label (`objectLabelFontSize`).
6. **What a tap does** (`GroundTap`): `PLACE_ANCHOR` before the anchor is placed or while realigning, `ADD_OBJECT` while an object is being added (only if the anchor is tracked), otherwise `NONE`, so a stray tap does not move the layout. A tap on a box or its name selects the object, or unselects it, only in the `NONE` case; otherwise the tap goes through to the ground.
7. **Direction**: the anchor heading is the compass heading of the camera at the tap, carried over to the anchor and corrected by the magnetic declination at the event's location (see [[AR placement and compass]]). Without a compass reading, or with the phone pointing straight down, the heading is unknown: the layout is drawn with heading 0 and a line asks the user to turn it by hand.
8. **Lost tracking**: while ARCore's camera is `PAUSED` with a reason, a line says what to do ("You are moving too fast. Slow down.", "It is too dark here. Find more light.", and so on). It is also shown while scanning. It leaves when tracking is back.
9. The sheet title is a polite live region, so a screen reader announces the step when it changes.
10. **Failure**: when the session cannot be created, fails, or ARCore reports an availability problem, a full-screen message on the plain background covers the camera: icon `ErrorOutline`, title "AR is not working", body "The AR view could not run. If another app is using the camera, close it, then try again.", button "Retry". The pill, area picker, hint, controls and sheet are hidden; only the back arrow stays. Taps on the message do not reach the camera. The anchor, the pending tap, the "ground seen" flag and the last tracking problem are dropped.
11. **Retry** calls `viewModel.onRetry()` (state back to scanning) and `onCheckAgain()`. In `ArRoute` that increments a saved `attempt` counter and calls `entry.retry()`: the entry checks run again (so removed AR services or a withdrawn camera get their own screen), and `key(attempt)` rebuilds the `ArScreen` so a new AR view is created even when ARCore answers at once.
12. **Resume**: when SceneView resumes the same session by itself (for instance once another app released the camera), `onSessionResumed` clears the failure and scanning starts over.
13. **Pause**: a pending tap is dropped when the session pauses, so it is not placed when frames come back. It is also dropped on every `onARCoreAvailability` callback, with or without a problem.
14. **Event gone**: when the event is found to exist no more, `ArGoneMessage` covers the camera: icon `EventBusy`, "This event no longer exists" / "It was deleted, so its objects can no longer be shown or changed here.", button "Close" which leaves the AR view. It wins over the failure message.
15. The orientation of the screen is locked while `ArScreen` is shown and given back when it leaves, because a rotation would rebuild the activity and lose the anchor.
16. Back arrow: calls `onBack` (pops the AR entry).

Sensors: the camera, through ARCore, and the rotation vector sensor, for the compass. ARCore's motion tracking uses the phone's inertial sensors internally; this code reads no gyroscope, accelerometer or GPS itself and uses no geospatial anchors: the user says where they stand. Plane finding mode is `Config.PlaneFindingMode.HORIZONTAL`.

## Screen

`app/src/main/java/com/android/festivar/ui/ar/ArScreen.kt`
- `ArRoute(eventId, userId, dataRepository, title, onBack, onOpenMap: (() -> Unit)?, modifier, entry: ArEntryViewModel = arEntryViewModel(...), viewModel: ArViewModel = arViewModel(...), camera: @Composable (ArViewModel) -> Unit = { ArCamera(it) })`: `ArEntryRoute` with `onNotNow = onBack` and, as `ready`, `key(attempt) { ArScreen(...) }`. State held: `attempt` (`rememberSaveable` int).
- `arViewModel(eventId, userId, dataRepository)` (internal): builds the `ArViewModel` with `CompassHeadingSource(applicationContext)` and `::magneticDeclinationDegrees`.
- `ArScreen(title, onBack, onCheckAgain, viewModel, modifier, camera)`: locks the orientation, collects `uiState`, builds the `ArLayoutActions` and calls `ArScreenContent`; `onRetry` = `viewModel.onRetry()` then `onCheckAgain()`.
- `ArScreenContent(state: ArUiState, title, onBack, onRetry, actions: ArLayoutActions, modifier, camera: @Composable () -> Unit)`: the stateless stack.
- `ArOverlay(state, title, onBack, actions)`: a column. Top row padded for the safe drawing insets (top and horizontal) with a 48 dp `FestivarBackButton` on a round surface (content description "Back") and, when `state.showsHint`, `ArTitlePill`; then `ArAreaPicker`; then, in the room left, the tracking notice and `ArScanningHint` while scanning, or `ArLayoutOverlay` after it; `ArSheet` at the bottom (top corners rounded 28 dp, drag-handle bar, title and body, padded for the bottom and horizontal insets).
- `ArFailedMessage(onRetry)`: reuses `ArEntryMessage` from [[AR entry checks]] plus the shared `RetryButton`.
- Previews (internal): `ArOverlayScanningPreview`, `ArOverlayPlacedPreview`, `ArFailedPreview`.
- `ArScreenTestTags`: `BACK` `"arScreenBack"`, `TITLE_PILL` `"arScreenTitlePill"`, `STATE_PILL` `"arScreenStatePill"`, `HINT` `"arScreenHint"`, `SHEET_TITLE` `"arScreenSheetTitle"`, `SHEET_BODY` `"arScreenSheetBody"`, `FAILED_TITLE` `"arScreenFailedTitle"`, `TRY_AGAIN` `"arScreenTryAgain"`.

`app/src/main/java/com/android/festivar/ui/ar/ArGoneMessage.kt`: `ArGoneMessage(onClose)`, with the tags `ArGoneTestTags.TITLE` `"arGoneTitle"` and `CLOSE` `"arGoneClose"`.

`app/src/main/java/com/android/festivar/ui/ar/ArCamera.kt`
- `ArCamera(viewModel: ArViewModel)` (internal) collects the state and forwards it with the callbacks to a private `ArCamera(groundTap, compassHeadingDegrees, placements, showsAnchor, onSessionStarted, onSessionResumed, onPlaneFound, onAnchorPlaced, onGroundTapped, onObjectTapped, onTrackingChanged, onSessionFailed)`.
- It is the only code that talks to the AR session: an `ARSceneView` (SceneView library `io.github.sceneview:arsceneview`) with `planeRenderer = true`, `arCoreAvailabilityOverlay = null` (the app draws its own failure message), an `onGestureListener` whose `onSingleTapUp` selects a box or stores the tap, and an `AnchorNode` with a `SphereNode` child, then a `CubeNode` and a `TextNode` for each placement. The content is wrapped in `key(anchor)` so it is rebuilt under the new node when the anchor moves, and each object in `key(objectId)`.
- State held: `anchor: Anchor?` (compose state), `pendingTap: AtomicReference<Offset?>`, `groundSeen: AtomicBoolean`, `trackingProblem: AtomicReference<ArTrackingProblem?>`. `onSessionCreated` resets all four and calls `onSessionStarted`; `onSessionFailure` and a non-null `onARCoreAvailability` problem reset them and call `onSessionFailed`. The anchor is drawn only while `showsAnchor`, so it leaves when the user changes area.
- Tracking reasons: `EXCESSIVE_MOTION` to `MOVING_TOO_FAST`, `INSUFFICIENT_LIGHT` to `TOO_DARK`, `INSUFFICIENT_FEATURES` to `TOO_FEW_DETAILS`, `CAMERA_UNAVAILABLE` to `CAMERA_BUSY`, `BAD_STATE` to `OTHER`, `NONE` to no problem.
- The file cannot run without a real AR session and is excluded from Sonar coverage (`sonar.coverage.exclusions = **/ui/ar/ArCamera.kt` in `app/build.gradle.kts`).

`app/src/main/java/com/android/festivar/ui/ar/ArObjectLabel.kt`: `objectLabelFontSize(name)` (internal): 48 px, reduced so that the bold name fits in 480 px of the 512 px label.

## ViewModel

`ArViewModel(eventId, userId, dataRepository: DataRepository, headingSource: HeadingSource, declinationDegrees: (GeoPosition) -> Double = { 0.0 })` in `app/src/main/java/com/android/festivar/ui/ar/ArViewModel.kt`: no ARCore import; a `MutableStateFlow<ArUiState>` exposed as `uiState`.

While something collects `uiState`, it reads the event and follows the objects (`observeObjects`), the areas (`observeAreas`) and the compass (`headings`, `reliable`). This stops when nothing collects.
- The event gives `canEditLayout` (a member with `CAN_EDIT_EVENT`) and the declination at its location (0 without one). A new declination also corrects an anchor already placed. A failed read keeps what was known; `NoSuchElementException` sets `isGone`.
- Each change of the objects after the first read reads the event again, since a deleted event loses its objects one by one. When the objects cannot be read, the list is empty and `objectsUnavailable` is set.
- When the areas cannot be read, the areas known stay.

`ArUiState`:
- Session: `phase: ArPhase` (`SCANNING`, `PLANE_FOUND`, `ANCHOR_PLACED`), `failed`, `trackingProblem: ArTrackingProblem?`, `isGone`.
- Objects: `eventObjects` (every area), `objects` (the area shown), `objectsLoaded`, `objectsUnavailable`, `kindFilter` (empty for every kind), `selectedObjectId`.
- Anchor: `anchorReferenceId` (the object the user stands at, `null` for the origin of the site), `anchorPlanPosition` (where the placed anchor stands on the plan, kept even if the reference is deleted), `anchorHeadingDegrees`, `headingOffsetDegrees` (the turn by hand), `compassHeadingDegrees`, `compassUnreliable`, `declinationDegrees` (internal), `realigning`.
- Editing: `canEditLayout`, `addingKind`, `writeFailed`, `lastChange: ArChange?` (`ADDED`, `DELETED`).
- Areas: `areas`, `selectedAreaId` (`null` for the default area), `areaRemoved`.
- Computed: `showsHint` (`!failed && !isGone`), `anchorPlaced`, `visibleObjects`, `anchorReference`, `canChooseAnchorReference` (no anchor yet, or realigning), `selectedArea`, `selectedObject`, `headingUnknown`, `effectiveHeadingDegrees` (anchor heading, 0 when unknown, plus the offset), `placements` (empty before the anchor is placed), `groundTap`, and the functions `objectCountIn(areaId)` and `areaNameError(input, areaId)`.

Session functions (each one a state update):
- `onSessionStarted()`, `onRetry()`: back to scanning, without anchor heading, adding, realigning, tracking problem or failure. The objects, the filter and the area stay. The turn by hand stays only until the next `onAnchorPlaced`, which sets it back to 0 because the anchor heading is gone.
- `onPlaneFound()`: `SCANNING` becomes `PLANE_FOUND`; ignored after a failure or when the phase is already past scanning.
- `onAnchorPlaced(anchorHeadingDegrees)`: phase becomes `ANCHOR_PLACED`, the heading is stored with the declination added, the anchor takes the plan position of the reference and the realigning ends. The turn by hand is kept only when both the previous and the new anchor have a heading. Ignored after a failure.
- `onSessionFailed()`: as `onSessionStarted`, with `failed = true`.
- `onSessionResumed()`: as `onSessionStarted`, only if `failed`.
- `onTrackingChanged(problem)`: ignored after a failure.

The functions of the layout controls and of the areas are described in [[AR layout and areas]].

## Model

The anchor exists only in the running ARCore session and is lost with it. The objects and the areas are stored in Firestore: see [[Placed objects and site areas]]. `ArAvailability` and `ArSupport` belong to the entry checks; see [[Map and AR model]].

## Navigation

- Destination: `composable` with route `"${AppScreens.Ar.name}/{eventId}?title={title}"` in `eventGraph` (`app/src/main/java/com/android/festivar/navigation/event/EventNavGraph.kt`). Arguments: `eventId` (string, checked by `requireEventId`), `title` (string, default `""`).
- Built by `AppScreens.ar(eventId, title)`, which URL-encodes the title (`URLEncoder.encode(title, "UTF-8")` with `+` replaced by `%20`).
- Reached from `EventDetailsNavigator.onArClicked(eventId, title)`, called by the "AR view" row of the event details with the event's title.
- Wrapped in `RequireSignedIn`. Content: `ArRoute(eventId, userId = firebaseUser.uid, dataRepository, title, onBack = navigator.onBack, onOpenMap = null)`.
- `ArNavigator.onBack` pops the back stack only when the current entry is the AR entry itself, so a second tap during the exit transition does not also close the event details.

## Files

- `app/src/main/java/com/android/festivar/ui/ar/ArScreen.kt`
- `app/src/main/java/com/android/festivar/ui/ar/ArCamera.kt`
- `app/src/main/java/com/android/festivar/ui/ar/ArViewModel.kt`
- `app/src/main/java/com/android/festivar/ui/ar/ArGoneMessage.kt`, `ArObjectLabel.kt`
- `app/src/main/res/values/strings_ar.xml`, `app/src/main/res/values-fr/strings_ar.xml`
- Navigation: `app/src/main/java/com/android/festivar/navigation/event/EventNavGraph.kt`, `app/src/main/java/com/android/festivar/navigation/event/ArNavigator.kt`, `app/src/main/java/com/android/festivar/navigation/AppScreens.kt`

## Related

- [[Map and AR]]
- [[AR entry checks]]
- [[AR layout and areas]]
- [[AR placement and compass]]
- [[Placed objects and site areas]]
- [[Map and AR model]]
- [[Map geometry]]
- [[Events]]
- [[Event roles]]
- [[Navigation and app shell]]
