---
co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
tags: [festivar, map-and-ar]
area: Map and AR
---
# AR layout and areas

The controls drawn over the camera of the [[AR view]]: the filter by kind, what the anchor stands at, the buttons that add, realign and turn the layout, the card of the selected object, and the choice of the area. Every user of the AR view can look, filter, anchor and change area. Only a member with `CAN_EDIT_EVENT` (`ArUiState.canEditLayout`), called an editor here, can add or delete objects and create, rename or delete areas: the layout has no permission of its own.

## Behaviour

### Layout controls

`ArLayoutOverlay` is shown once the ground is found, and not over the message of a failure or of an event that is gone. At the top:

1. Filter chips, one for each kind that at least one object of the area has ("Stage", "Tent", "Table", "Bar", "Barrier", "Other"). Several can be selected; with none, every kind is shown. A kind whose last object is gone leaves the filter.
2. Notices, each a line of text that screen readers announce, after an icon they skip, except the loading mark:
   - the tracking problem, if any;
   - "The compass is unsure. Move the phone in a figure of eight.", only while the anchor can be placed;
   - a progress mark ("Loading the objects" for screen readers) until the objects are read or failed to be;
   - "No objects yet." and, for an editor, "Place the anchor to add the first object." or, once it is placed, "You can add the first object.";
   - "The direction could not be read. Turn the layout by hand.", when the anchor was placed without a heading;
   - "The objects could not be loaded.";
   - "That could not be saved. Try again.", until another add, delete or area change starts;
   - "Object added." or "Object deleted.", for 3 seconds (`CHANGE_SHOWN_MILLIS`).

At the bottom:

1. Before the anchor is placed, and while realigning: a panel with the hint of the place to stand at ("Stand where the event is pinned on the map, then tap the ground at your feet." or "Stand at <name>, as close to its middle as you can, then tap the ground at your feet."). When the area has objects, it also has the title "You are standing at", a chip "Event location" and one chip per object. While realigning it has a "Cancel" button, which keeps the anchor where it is.
2. While an object is added: "Tap the ground where it goes." with "Cancel".
3. Once the anchor is placed: "Add" (editors only, not while adding or realigning), "Realign" (not while realigning), and two round buttons "Turn the layout left" and "Turn the layout right", 5 degrees each (`LAYOUT_NUDGE_DEGREES`).
4. The card of the selected object: its name, then its width and depth ("6 × 4 m", at most one decimal, written as the phone's language does). Editors get a delete button, which asks "Delete <name>?" / "It is removed for everyone at this event."

Adding an object: the "Add an object" dialog asks for a kind (`STAGE` selected first) and a name of at most 40 characters; a blank name shows "Give the object a name." The next tap on the ground stores the object there, in the area shown, with the default size of its kind and turned the way the anchor faces. No screen moves, resizes, turns or renames an object.

### Areas

`ArAreaPicker` is also shown while the ground is looked for.

1. A pill shows the name of the area, "Main area" for the default one. It is drawn only when the event has areas or the user is an editor. It opens a menu with "Main area" first, then the areas in the order of their names, the one shown marked with a check.
2. Choosing another area shows its objects only. The anchor, the turn by hand, the selection, the adding and the reference are dropped, since each area is anchored on its own. The ground stays known, so the next tap places the anchor.
3. Editors have "New area" at the end of the menu, and a rename and a delete button on each stored area. "Main area" cannot be renamed or deleted.
4. A name has at most 40 characters, is not blank ("Give the area a name.") and is not the name of another area, ignoring case and spaces at the ends ("Another area already has this name."). A new area is shown as soon as it is stored.
5. Deleting an area also deletes its objects. The confirmation says how many ("Its 3 objects are deleted with it, for everyone at this event."), or "It has no objects. It is removed for everyone at this event." A user who stands in it goes back to the default area.
6. When the area shown is deleted by someone else, the default area is shown with "This area was deleted. You are back in the main area." for 3 seconds.

Every write reads the event again first: a user who can no longer edit writes nothing and gets the "could not be saved" line, and an event that is gone sets `isGone`. A write asked for while another runs is ignored.

## Screen

`app/src/main/java/com/android/festivar/ui/ar/ArLayoutOverlay.kt`
- `ArLayoutOverlay(state: ArUiState, actions: ArLayoutActions, modifier)`: keeps only whether its dialogs are open and what is typed in them.
- `ArLayoutActions`: the callbacks `onKindToggled`, `onAddRequested(kind, name)`, `onAddCancelled`, `onDeleteSelected`, `onAnchorReferenceChosen(objectId)`, `onHeadingNudged(degrees)`, `onRealignRequested`, `onRealignCancelled`, `onChangeShown`, and `areas: ArAreaActions`.
- `ArTrackingNotice(problem)`, also used by `ArOverlay` while scanning, and `ArNotice(icon, text, tag)`, also used by `ArAreaPicker` (both internal).
- Helpers (internal): `PlacedObjectKind.labelRes()`, `ArTrackingProblem.messageRes()`, `formatMeters(meters, locale)`, `kindsWithObjects(objects)`, `objectNameToAdd(input)`.
- Test tags: `ArLayoutTestTags`, with the functions `kindChip(kind)`, `addKind(kind)` and `anchorObject(objectId)`.
- Shared components used: `FilterChip`, `FestivarConfirmDialog` (see [[Shared components]]).

`app/src/main/java/com/android/festivar/ui/ar/ArAreaPicker.kt`
- `ArAreaPicker(state, actions: ArAreaActions, modifier)`: the pill, its menu, and the name and delete dialogs.
- `ArAreaActions`: `onAreaChosen(areaId)`, `onAreaCreated(name)`, `onAreaRenamed(areaId, name)`, `onAreaDeleted(areaId)`, `onAreaRemovedShown`.
- Test tags: `ArAreaTestTags`, with the functions `area(areaId)`, `rename(areaId)` and `delete(areaId)`.

## ViewModel

The functions of `ArViewModel` (see [[AR view]]) behind these controls:
- `onKindToggled(kind)`, `onObjectTapped(objectId)` (a second tap unselects), `onHeadingNudged(deltaDegrees)`.
- `onAnchorReferenceChosen(objectId)`, `null` for the origin: ignored for an unknown object, and once the anchor is placed unless realigning.
- `onRealignRequested()` (also cancels an adding), `onRealignCancelled()`.
- `onAddRequested(kind, name)`: only for an editor with a placed anchor. `onAddCancelled()`. `onGroundTapped(x, z)`: stores the object at the position given by `toPlanPosition`.
- `onDeleteSelected()`, `onChangeShown()`.
- `onAreaChosen(areaId)`, `null` for the default area, `onAreaCreated(name)`, `onAreaRenamed(areaId, name)`, `onAreaDeleted(areaId)`, `onAreaRemovedShown()`. The three writes go through `DataRepository.addArea`, `renameArea` and `deleteArea`.

A refused write sets `writeFailed` and ends the adding. A failed one sets `writeFailed` and keeps the adding, so the user can tap again. Names of areas are checked by `ArUiState.areaNameError`, which returns `AreaNameError.BLANK`, `TOO_LONG`, `TAKEN` or `null`.

## Model

`PlacedObject`, `SiteArea` and their repositories: see [[Placed objects and site areas]]. Default sizes and the conversion of a tap to a position on the plan: see [[AR placement and compass]].

## Files

- `app/src/main/java/com/android/festivar/ui/ar/ArLayoutOverlay.kt`
- `app/src/main/java/com/android/festivar/ui/ar/ArAreaPicker.kt`
- `app/src/main/java/com/android/festivar/ui/ar/ArViewModel.kt`
- `app/src/main/res/values/strings_ar.xml`, `app/src/main/res/values-fr/strings_ar.xml`

## Related

- [[Map and AR]]
- [[AR view]]
- [[AR placement and compass]]
- [[Placed objects and site areas]]
- [[Event roles]]
- [[Shared components]]
