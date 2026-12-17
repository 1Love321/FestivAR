---
co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
tags: [festivar, shared-components]
area: Shared components
---
<!-- Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Shared components

The shared components are the Compose building blocks in `app/src/main/java/com/android/festivar/ui/components` that several feature screens reuse: form fields, date and time pickers, dialogs, bars and separators, user avatars and lists, state and empty-state views, offline notices, and task rows. They hold no data of their own: the caller passes the values and the callbacks, and a component keeps at most small UI state such as which picker or menu is open. A component that has test tags of its own keeps them in a `...TestTags` object in the same file, except four components that take them as a parameter, so that each form passes its own: `FormBarTags`, `DiscardDialogTags`, `LocationSearchTags` and `DatesAndTimesFieldTags`, whose defaults are in `DatesAndTimesTestTags`. The `ui/components/map` subfolder is documented under [[Map and AR]], and `ui/components/chat` under [[Chat]].

## Components

### Files directly in `ui/components`

| Component | Purpose | Note |
|---|---|---|
| `StatusPill` | 24dp pill showing a status label in one of eleven styles | [[Status pill and retry button]] |
| `PillStyle` | Enum of the eleven pill looks (`OUTLINED`, `PLAIN`, `LIME`, `INK`, `MUTED`, `AMBER`, `ERROR`, `BLUE`, `YELLOW`, `ORANGE`, `RED`) | [[Status pill and retry button]] |
| `RetryButton` | Filled "Retry" button that runs a failed action again, such as a load | [[Status pill and retry button]] |
| `FestivarPrimaryButton` | Full-width 52dp primary button with a disabled state and a loading spinner | [[Status pill and retry button]] |
| `Wordmark` | The "FestivAR" wordmark: "Festiv", then "AR" on a rounded box | [[Wordmark]] |

### `datetime`

| Component | Purpose | Note |
|---|---|---|
| `DateTimeRange` | Start and end date and time picked in a form, each part optional | [[Date and time components]] |
| `START_OF_DAY`, `END_OF_DAY` | Default times (00:00 and 23:59) for a date without a time | [[Date and time components]] |
| `startAt`, `endAt`, `endTimePickerInitial` | The start and the end of a range in a zone, and the time the End time picker opens on | [[Date and time components]] |
| `endDateError` | Validates the end of a range against its start and the current time | [[Date and time components]] |
| `FestivarDatesAndTimes` | Dates field plus Start time and End time fields, opening the pickers | [[Date and time components]] |
| `DatesAndTimesFieldTags` | Test tags a screen gives to the fields of `FestivarDatesAndTimes` | [[Date and time components]] |
| `FestivarDateRangePickerDialog` | Full-screen calendar to pick a first and a last day | [[Date and time components]] |
| `LocalDate.toPickerMillis`, `Long.toPickerDate` | Internal conversions between a date and the UTC milliseconds of the date picker | [[Date and time components]] |
| `FestivarTimePickerDialog` | 24-hour time picker dialog | [[Date and time components]] |
| `formatDate`, `formatDateWithYear`, `formatWeekday`, `formatDay`, `formatTime` | Format a date or a time for display | [[Date and time components]] |
| `formatDateRange`, `formatEventDate`, `formatEventDateAndLocation` | Format a range of days, and an event's days with its location | [[Date and time components]] |
| `formatEventDateTime`, `formatEventDateTimeAndLocation` | Format an event's days and times, and the same with its location | [[Date and time components]] |

### `dialogs`

| Component | Purpose | Note |
|---|---|---|
| `FestivarConfirmDialog` | Alert dialog asking the user to confirm an action | [[Dialogs]] |
| `FestivarDiscardDialog` | Confirm dialog with the fixed "Discard" and "Keep editing" buttons | [[Dialogs]] |
| `MemberDialog` | Dialog showing one member with a badge, a text and action buttons | [[Dialogs]] |
| `MemberDialogAction` | One button of a `MemberDialog` | [[Dialogs]] |
| `OptionPickerDialog` | Dialog to pick one option of a list, with the current one marked | [[Dialogs]] |
| `DialogSurface`, `DialogCloseButton`, `DialogButton` | Internal card, close button and text button of the dialogs | [[Dialogs]] |

### `forms`

| Component | Purpose | Note |
|---|---|---|
| `FestivarTextField` | Outlined text field with a length limit and an optional counter | [[Form components]] |
| `DEFAULT_MAX_LENGTH`, `LONG_TEXT_MAX_LENGTH`, `CREDENTIAL_MAX_LENGTH` | Length limits of `FestivarTextField` (80, 500, 320) | [[Form components]] |
| `limitEdit` | Internal function that cuts an edit to the length limit | [[Form components]] |
| `FestivarPickerField` | Read-only field that calls back on tap, to open a picker | [[Form components]] |
| `FestivarFieldError` | Error line shown under a field | [[Form components]] |
| `FieldError`, `fieldErrorMessageRes` | Enum of form errors and its mapping to messages | [[Form components]] |
| `FestivarFieldWithError` | A field with the message of its `FieldError` under it | [[Form components]] |
| `FestivarStepper` | Number between a minus and a plus button, optionally typeable | [[Form components]] |
| `FestivarChipSelector`, `OptionLabelRes` | Titled single-choice row of chips for an enum | [[Form components]] |
| `FormTopBar`, `FormSaveBar`, `FormBarTags`, `Modifier.formColumn` | The top bar, the save bar, their test tags and the scrolling column of a form | [[Form components]] |
| `FormBackHandling`, `FormDiscard`, `DiscardDialogTags`, `FormDiscardDialog` | Back handling of a form: nothing while it saves, a discard dialog when something would be lost | [[Form back handling]] |
| `SavingBackHandler` | Blocks system back only while a save runs, for a screen with no back of its own | [[Form back handling]] |

### `layout`

| Component | Purpose | Note |
|---|---|---|
| `BottomNavigationBar` | The app's bottom bar with four tabs and a nested sub-screen icon | [[Layout components]] |
| `NavigationTab`, `NavigationSubScreen` | Enums of the tabs and of the sub-screens shown in the bar | [[Layout components]] |
| `FixedBottomBar` | Bar pinned above the system navigation bar, holding stacked content | [[Layout components]] |
| `EditDeleteMenu`, `DeleteMenuItem` | "More actions" button with an edit item and an optional red delete item | [[Layout components]] |
| `SectionLabel` | Section title in capitals | [[Layout components]] |
| `Hairline` | 1dp horizontal rule | [[Layout components]] |
| `OrSeparator` | Divider with "or" in the middle | [[Layout components]] |
| `FestivarBackButton` | Top-bar back arrow, with optional button colours | [[Layout components]] |
| `FestivarSheet` | Sheet at the bottom of a screen, without a scrim | [[Layout components]] |
| `Modifier.floatingShadow` | Soft drop shadow for floating buttons and sheets | [[Layout components]] |
| `ScreenSidePadding` | The side margin of a screen, 20dp | [[Layout components]] |

### `offline` and `actions`

| Component | Purpose | Note |
|---|---|---|
| `LocalIsOnline` | Whether the app is online, for any composable | [[Offline components]] |
| `OnlineOnly`, `OfflineReason` | Greys out what needs a connection and says why | [[Offline components]] |
| `OfflineBanner` | Band that says "You are offline" | [[Offline components]] |
| `ActionGuard`, `rememberActionGuard` | Stops a double tap from running an action twice | [[Offline components]] |

### `people`

| Component | Purpose | Note |
|---|---|---|
| `Avatar` | Round avatar: profile picture, initials or person icon | [[People components]] |
| `initials` | Internal function computing the initials of a `User` | [[People components]] |
| `PeopleCard` | Clickable card with avatars, a title and a count | [[People components]] |
| `PeopleRow` | The content of `PeopleCard` without its background | [[People components]] |
| `PeopleStack` | Two overlapping avatars and a "+N" circle | [[People components]] |
| `peopleCount` | "1 person" / "N people" plural | [[People components]] |
| `UserList` | Scrollable list of users with optional categories, texts and tags | [[People components]] |
| `defaultUserListName` | Public function: the name and surname of a user, the default name line of `UserList` | [[People components]] |
| `UserListBottomSheet` | `UserList` in a modal bottom sheet | [[People components]] |
| `UserTag`, `MAX_TAGS_PER_USER` | A tag pill of a user row, and the limit of three per user | [[People components]] |
| `categorize`, `UserCategory` | Internal function and class that split the users of `UserList` into categories | [[People components]] |

### `states`

| Component | Purpose | Note |
|---|---|---|
| `EmptyState` | Icon, title, subtitle and optional actions for a screen with nothing to show | [[State components]] |
| `EmptyStateCard` | Dashed card with a button, for something that does not exist yet | [[State components]] |
| `FilterChip` | Filter chip with an optional count | [[State components]] |
| `ImageLoading`, `ImageFailure` | Spinner and warning for an image that loads or fails | [[State components]] |
| `InfoNote`, `InfoNoteButton` | Muted information card and the outlined button placed under it | [[State components]] |
| `NoticeSnackbar` | Snackbar-like notice with one action, in the inverse colours of the theme, placed by the caller | [[State components]] |
| `RefreshableStateList` | Pull-to-refresh list with loading, error, empty and filter-empty states | [[Refreshable state list]] |
| `page`, `FilterEmptyMessage`, `TouchingRowsSpacing` | Helpers of `RefreshableStateList` | [[Refreshable state list]] |

### `tasks`

| Component | Purpose | Note |
|---|---|---|
| `TaskRow` | One task in a list: pin, title, subtitle, time and progress | [[Task components]] |
| `TaskPin` | The pin of a task, by `PinKind`: a bare pennant, or a pennant or check mark on a chip (mine, taken, done) | [[Task components]] |
| `PinKind` | Enum `STRUCTURE`, `MINE`, `TAKEN`, `DONE` holding a spoken description; `TaskPin` picks the drawing and colours from it | [[Task components]] |

### `chat`

| Component | Purpose | Note |
|---|---|---|
| `ChatRow` | One row of a list of chats | [[Chats overview]], [[My chats]] |

### `map`

| Component | Purpose | Note |
|---|---|---|
| `ui/components/map` (`FestivarMap.kt`, `FormLocationSearch.kt`, `FullScreenMap.kt`, `LocationSearch.kt`, `LocationSearchField.kt`, `LocationSearchPreviews.kt`, `LocationSuggestions.kt`, `MapCard.kt`, `MapPin.kt`, `MapStateScreens.kt`, `LocationChoice.kt`, `LocationScreen.kt`, `LocationFormViewModel.kt`, `LocationViewModel.kt`) | Map and location search components, documented in another area | [[Map and AR]] |

## Test tag objects

| Object | Component | Note |
|---|---|---|
| `RetryButtonTestTags` | `RetryButton` | [[Status pill and retry button]] |
| `DatesAndTimesTestTags` | `FestivarDatesAndTimes` (defaults) | [[Date and time components]] |
| `DateRangePickerTestTags` | `FestivarDateRangePickerDialog` | [[Date and time components]] |
| `MemberDialogTestTags` | `MemberDialog` | [[Dialogs]] |
| `OptionPickerDialogTestTags` | `OptionPickerDialog` | [[Dialogs]] |
| `FestivarTextFieldTestTags` | `FestivarTextField` (counter) | [[Form components]] |
| `BottomNavigationBarTestTags` | `BottomNavigationBar` | [[Layout components]] |
| `FestivarSheetTestTags` | `FestivarSheet` | [[Layout components]] |
| `OfflineTestTags` | `OnlineOnly`, `OfflineBanner`, `EditDeleteMenu` | [[Offline components]] |
| `ChatRowTestTags` | `ChatRow` | [[Chats overview]] |
| `AvatarTestTags` | `Avatar` | [[People components]] |
| `PeopleCardTestTags` | `PeopleRow`, `PeopleStack` | [[People components]] |
| `UserListTestTags` | `UserList` | [[People components]] |
| `EmptyStateTestTags` | `EmptyState` | [[State components]] |
| `EmptyStateCardTestTags` | `EmptyStateCard` | [[State components]] |
| `RefreshableListTestTags` | `RefreshableStateList` | [[Refreshable state list]] |

Components without an object in this list take their tags, if any, from the caller, through a `modifier` or explicit tag parameters.

## Related

- [[Map and AR]] (the `ui/components/map` components)
- [[Navigation and app shell]] (drives `BottomNavigationBar` and provides `LocalIsOnline`)
- [[Events]], [[Tasks]], [[Announcements]], [[Chat]], [[Authentication]], [[Profile and users]], [[Voice notes and audio]] (the screens that use these components)
