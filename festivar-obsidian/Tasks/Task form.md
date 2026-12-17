---
co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
tags: [festivar, tasks]
area: Tasks
---
<!-- Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com> -->
<!-- Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com> -->
# Task form

The form shared by [[Create task]] and [[Edit task]]: the fields, their validation rules, the setters, the top bar and the discard dialog. It has no route of its own. It lives in `ui/task`, not in the create screen: neither screen uses the other's code, only this form, and the test tags are the one `TaskFormTags` object.

## Behaviour

Fields, from top to bottom:

| Field | Label | Rule |
|---|---|---|
| Title | "Title" | Required. Once the title was edited and is blank, the error "Give the task a title" is shown. Default maximum length of `FestivarTextField` (80). |
| Description | "Description, optional" | Multi-line, at most 500 characters (`LONG_TEXT_MAX_LENGTH`), with a counter. |
| Location | "Location" | A `LocationSearchField`: the typed text is searched on Nominatim and the matches are listed under the field; tapping one stores the place with its coordinates. See [[Location search]]. |
| Dates and times | `FestivarDatesAndTimes` | A date without a time covers the whole day: the start is at 00:00 (`START_OF_DAY`) and the end at 23:59 (`END_OF_DAY`). When an end is set: if it is not strictly after the start, "Ends before it starts"; if it is in the past and the form does not allow the past, "Ends in the past". |
| Priority | "Priority" | Chips "None", "Low", "Medium", "High", "Urgent". Default "None". |
| People needed | "People needed" | A stepper, also typeable, from 1 (`MIN_MAX_ASSIGN`) to 999 (`MAX_MAX_ASSIGN`). The buttons stop at both ends and have the content descriptions "Fewer people" and "More people". An empty or out-of-range typed value is kept as 0 (`NO_PEOPLE`) and shows "Between 1 and 999 people", so the previous number does not stay behind a field that shows something else. The Edit form can show "Fewer than the people already assigned" under it. |
| Estimated time | "Estimated time (minutes)" | Optional. Only digits are kept, at most 9 (`MAX_ESTIMATED_DIGITS`). A value of 0 shows "Enter at least 1 minute"; more than 99,999 (`MAX_ESTIMATED_MINUTES`) shows "At most 99,999 minutes". |

A button at the bottom submits the form. Above it, an error message is shown when there is one: a failed save or, on the create screen, a failed check of the role. While a save runs, the fields are disabled, except that the number of people needed can still be typed (its two buttons are disabled), and the button shows a spinner instead of its text. What is typed then is not part of that save.

Going back, with the system back or the top bar arrow, asks first when the form has unsaved changes: a discard dialog with the title given by the screen ("Discard this task?" on the create screen, "Discard your changes?" on the edit screen). Confirming leaves; dismissing keeps editing.

What `TaskFormState.toTask` saves: the title and the description are trimmed; `startTime` and `endTime` come from the range in the form's zone; `estimatedTime` is the minutes as a `Duration`; `priority` and `maxAssign` are copied. `location` is the place selected in the Location field (`selectedPlace`), with its coordinates, or `null` when the text was typed without picking a place. Picking a place and then changing the text drops the place; the text of a field that loses the focus without a pick is blanked (see [[Location search]]).

## Screen

`ui/task/TaskForm.kt`

- `TaskFormContent(state: TaskFormState, actions: TaskFormActions, labels: TaskFormLabels, canSubmit: Boolean, modifier, isSaving = false, errorMsg: Int? = null, maxAssignError: FieldError? = null, locationSuggestions: LocationSearchState = Idle)`: the stateless form. A `Scaffold` with `TaskFormTopBar`, `TaskFields` in a scrolling column, and the shared `FormSaveBar` with the error and the submit button (see [[Form components]]).
- `TaskFormTags`: the one object of test tags of every field, the top bar, the errors, the submit button, its spinner and the discard dialog. The create and the edit screen use the same tags; the edit screen adds its own (`EditTaskScreenTestTags`).
- `TaskFormActions`: a class of callbacks (`onBack`, `onTitleChange`, `onDescriptionChange`, `onLocationChange`, `onLocationSelect`, `onLocationFocusLost`, `onPriorityChange`, `onMaxAssignDecrease`, `onMaxAssignIncrease`, `onMaxAssignChange`, `onEstimatedMinutesChange`, `onRangeChange`, `onSubmit`), all defaulting to no-ops.
- `taskFormActions(viewModel: TaskFormViewModel, onBack, onSubmit): TaskFormActions`: wires the setters of the ViewModel to the actions.
- `taskDiscard(title, needsConfirmation = { true })` (`internal`): the `FormDiscard` of the task forms, with the task test tags. The screens pass it to the shared `FormBackHandling`, which installs the `BackHandler`, does nothing while a save runs, opens the discard dialog when `needsConfirmation`, or leaves. See [[Form back handling]].
- `TaskFormTopBar(title, onBack)`: the shared `FormTopBar` with the task tags and the content description "Back".
- `TaskFormLabels(title, submit)`: the two string resources that differ between the screens.

`ui/task/TaskFields.kt`

- `TaskFields(state, actions, modifier, maxAssignError, enabled, locationSuggestions, locationSuggestionTags = taskLocationTags)`: the fields, one below the other. `taskLocationTags` maps `TaskFormTags.LOCATION_RESULT`, `LOCATION_ATTRIBUTION`, `LOCATION_NO_RESULT` and `LOCATION_ERROR` into a `LocationSearchTags`.

`ui/task/TaskPriorityUi.kt`: `priorityLabelRes(priority)` maps a `Priority` to its string resource. `taskPriorityPillStyle(priority)` gives the `PillStyle` of the priority pill: `BLUE` for low, `YELLOW` for medium, `ORANGE` for high, `RED` for urgent, null for none. `priorityLabelRes` is also used by [[My tasks]], by [[Task details]] (with `taskPriorityPillStyle`) and by the preview of `FestivarChipSelector` in `ui/components/forms/ChipSelector.kt`.

`ui/task/TaskSearch.kt`: `Task.matchesQuery(query)`, the search rule of the task lists (title or location name contains the trimmed query, ignoring case). It is not part of the form.

`ui/task/TaskAvailability.kt`: `Task.isAssignedTo(userId)`, `Task.isFull` and `Task.isOpen` (neither completed nor full), used by [[Tasks overview]] and the map of an event. They are not part of the form either.

Shared components used: `FormTopBar`, `FormSaveBar`, `FestivarTextField`, `FestivarFieldWithError`, `FestivarChipSelector`, `FestivarStepper`, `FestivarDatesAndTimes` with `DatesAndTimesFieldTags`, `LocationSearchField` (see [[Shared components]]).

## ViewModel

`TaskFormViewModel(locationRepository: LocationRepository)` in `ui/task/TaskFormHelpers.kt`: the abstract base of `CreateTaskViewModel` and `EditTaskViewModel`. It extends `LocationFormViewModel`, so it already has `locationSuggestions`, `updateLocation(text)`, `selectLocation(place)` and `onLocationFocusLost()` (see [[Location search]]). The subclass owns its state and says in the protected `edit(change: (TaskFormState) -> TaskFormState)` how a change reaches it, and when it is ignored (for example once the task is created or saved). The base implements `setLocation(query, selectedPlace)` with `edit`.

Setters:

- `updateTitle(title)`: sets the title and `titleEdited = true`.
- `updateDescription(description)`, `updatePriority(priority)`.
- `incrementMaxAssign()` (not above `MAX_MAX_ASSIGN`), `decrementMaxAssign()` (not below `MIN_MAX_ASSIGN`), `updateMaxAssign(text)` (an integer from `MIN_MAX_ASSIGN` to `MAX_MAX_ASSIGN`, otherwise `NO_PEOPLE`).
- `updateEstimatedMinutes(text)`: keeps the digits, at most `MAX_ESTIMATED_DIGITS`.
- `updateRange(range: DateTimeRange)`.

`TaskFormState` (`ui/task/TaskFormHelpers.kt`), the plain immutable value of the fields and their rules:

- `title`, `description`: strings, default `""`.
- `query: String = ""`: the text of the Location field.
- `selectedPlace: Location? = null`: the place that `query` names, with its position, or null for a text without one.
- `range: DateTimeRange = DateTimeRange()`.
- `priority: Priority = Priority.NONE`.
- `maxAssign: Int = MIN_MAX_ASSIGN`.
- `estimatedMinutes: String = ""`: kept as typed.
- `titleEdited: Boolean = false`.
- `zone: ZoneId = ZoneId.systemDefault()`.
- `allowPast: Boolean = false`: whether past days can be picked and an end in the past is accepted.
- Derived: `startDateTime`, `endDateTime`, `titleError`, `endDateError`, `estimatedTimeError`, `maxAssignError`, `hasChanges` (a typed or picked value differs from its default), `isValid` (title not blank and no date, estimated time or people error).
- `toTask(taskId, eventId, ownerId): Task`: throws `IllegalArgumentException` if the form is not valid, or (from the `init` block of `Task`) if `taskId`, `eventId` or `ownerId` is blank.

The state of each screen wraps it: `CreateTaskUiState` (see [[Create task]]) and `EditTaskUiState` (see [[Edit task]]) add what is saved, the role check and the error.

## Model

Builds a `Task` (see [[Tasks model]]). Uses `Priority`, `DateTimeRange`, `FieldError`, `Location`.

## Files

- `app/src/main/java/com/android/festivar/ui/task/TaskForm.kt` (`TaskFormTags`, `TaskFormContent`, `TaskFormActions`)
- `app/src/main/java/com/android/festivar/ui/task/TaskFields.kt` (`TaskFields`, `taskLocationTags`)
- `app/src/main/java/com/android/festivar/ui/task/TaskFormHelpers.kt` (`TaskFormState`, `TaskFormViewModel`, `MIN_MAX_ASSIGN`, `MAX_MAX_ASSIGN`, `NO_PEOPLE`, `MAX_ESTIMATED_DIGITS`, `MAX_ESTIMATED_MINUTES`)
- `app/src/main/java/com/android/festivar/ui/task/TaskPriorityUi.kt`
- `app/src/main/java/com/android/festivar/ui/task/TaskSearch.kt`
- `app/src/main/java/com/android/festivar/ui/task/TaskAvailability.kt`

## Related

- [[Create task]], [[Edit task]], [[Tasks model]], [[Tasks]]
- [[Location search]], [[Shared components]]
