---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, map-and-ar]
area: Map and AR
---

<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Map and AR

This area holds the shared Google map composables (a map card with a pin on the details screens of an event and of a task, and the full-screen maps it opens), the search of a place by name through Nominatim for the location field of the forms, and the AR view of an event (ARCore through SceneView: ground detection, one anchor placed by a tap, and the objects of the site drawn around it). Its model is the named place `Location`, the objects and areas of a site (`PlacedObject`, `SiteArea`), the coordinate types `GeoPosition` and `LocalPosition`, a library of pure geometry functions, the compass, and the check of whether the phone can run AR.

State of the code today: the maps show the stored `Location` of an event and of its tasks, and the position screens of an event and of a task place it by a tap (opened by "Pin it" on the task details and by "Set position" on the event details). No code reads the GPS, and the app requests no location permission. The AR view reads the compass (rotation vector sensor), which needs no permission: the only permission this area asks the user for is the camera. The objects of a site are shown and edited in the AR view only, not on the maps.

## Notes

- [[Event and task maps]]: `FestivarMap`, `MapCard`, `MapPin` and `FullScreenMap`, the map cards of the event and task details, the full-screen maps of an event and of a task, and the position screens.
- [[Location search]]: the location field with suggestions (`LocationSearchField`, `LocationSearch`, `FormLocationSearch`) and the Nominatim search behind it.
- [[AR entry checks]]: the screens before AR: role of the user, ARCore availability, install of Google Play Services for AR, camera permission.
- [[AR view]]: the camera screen: scanning for the ground, placing the anchor, drawing the objects, failure and retry.
- [[AR layout and areas]]: the controls over the camera: filter, add, delete, realign and turn, and the choice of the area.
- [[AR placement and compass]]: the compass heading, the heading of the anchor, and the conversion between the plan of the site and AR.
- [[Placed objects and site areas]]: `PlacedObject`, `SiteArea` and their repositories.
- [[Map and AR model]]: `Location`, `LocationRepository`, `NominatimLocationRepository`, `LocationRepositoryProvider`, `ArSupport`, and how a location is stored in Firestore.
- [[Map geometry]]: `GeoPosition`, `LocalPosition` and the formulas (projection, rotation, angles).

## Other areas

- [[Events]]: the event details screen shows the map card and the "AR view" row; the event forms hold the location field.
- [[Tasks]]: the task details screen shows the task map card.
- [[Navigation and app shell]]: the `Ar` route.
- [[Shared components]]: `FestivarTextField`, `FixedBottomBar`.
