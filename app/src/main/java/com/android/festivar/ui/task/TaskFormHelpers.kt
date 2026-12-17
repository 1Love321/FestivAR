// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
package com.android.festivar.ui.task

import com.android.festivar.model.map.Location
import com.android.festivar.model.map.LocationRepository
import com.android.festivar.model.task.Priority
import com.android.festivar.model.task.Task
import com.android.festivar.ui.components.datetime.DateTimeRange
import com.android.festivar.ui.components.datetime.END_OF_DAY
import com.android.festivar.ui.components.datetime.START_OF_DAY
import com.android.festivar.ui.components.datetime.endAt
import com.android.festivar.ui.components.datetime.endDateError
import com.android.festivar.ui.components.datetime.startAt
import com.android.festivar.ui.components.forms.FieldError
import com.android.festivar.ui.components.map.LocationFormViewModel
import java.time.Duration
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Everything the user typed in a task form, plus the rules that decide whether it can be turned
 * into a [Task]. It is a plain immutable value, so these rules are testable without any UI.
 *
 * A date picked without a time covers the whole day: the start is at [START_OF_DAY] and the end at
 * [END_OF_DAY]. So a start on Saturday at 09:30 and an end date of Saturday is a valid task.
 *
 * @property title The title as typed.
 * @property description The description as typed.
 * @property query The text of the location field.
 * @property selectedPlace The place with a position that [query] names, or `null` for a text
 *   without one.
 * @property range The days and times the task starts and ends.
 * @property priority The selected priority.
 * @property maxAssign How many people the task needs, or [NO_PEOPLE] while the field is empty or
 *   holds a number out of range.
 * @property estimatedMinutes The estimated time in minutes, kept as typed (digits only) so that an
 *   empty field stays empty.
 * @property titleEdited Whether the title was edited, so that an empty one is reported.
 * @property zone The time zone of the picked dates and times; the one of the device by default.
 * @property allowPast Whether days that are over can be picked and an end in the past is accepted,
 *   as when editing a task that may have ended. A new task is refused both.
 */
data class TaskFormState(
    val title: String = "",
    val description: String = "",
    val query: String = "",
    val selectedPlace: Location? = null,
    val range: DateTimeRange = DateTimeRange(),
    val priority: Priority = Priority.NONE,
    val maxAssign: Int = MIN_MAX_ASSIGN,
    val estimatedMinutes: String = "",
    val titleEdited: Boolean = false,
    val zone: ZoneId = ZoneId.systemDefault(),
    val allowPast: Boolean = false,
) {
  /** When the task starts, in [zone], or `null` while no start date is picked. */
  val startDateTime: ZonedDateTime?
    get() = range.startAt(zone)

  /** When the task ends, in [zone], or `null` while no end date is picked. */
  val endDateTime: ZonedDateTime?
    get() = range.endAt(zone)

  /**
   * The title error. It only appears once the title has been edited, so that an untouched form does
   * not start with an error.
   */
  val titleError: FieldError?
    get() = if (titleEdited && title.isBlank()) FieldError.EMPTY_TITLE else null

  /** The error shown under the times, or `null`. See [endDateError]. */
  val endDateError: FieldError?
    get() = endDateError(range, zone, allowPast = allowPast)

  /**
   * The error shown under the estimated time field, or `null`. It is optional, so empty is fine,
   * but a duration of zero minutes is not, and neither is one above [MAX_ESTIMATED_MINUTES].
   */
  val estimatedTimeError: FieldError?
    get() {
      if (estimatedMinutes.isEmpty()) return null
      val minutes = estimatedMinutes.toIntOrNull() ?: 0
      return when {
        minutes < 1 -> FieldError.INVALID_ESTIMATED_TIME
        minutes > MAX_ESTIMATED_MINUTES -> FieldError.TOO_LONG_ESTIMATED_TIME
        else -> null
      }
    }

  /**
   * The error shown under the people needed, or `null`. The number is out of [MIN_MAX_ASSIGN] to
   * [MAX_MAX_ASSIGN] when the typed text is ([NO_PEOPLE]), or when a task loaded for editing
   * already was.
   */
  val maxAssignError: FieldError?
    get() =
        if (maxAssign in MIN_MAX_ASSIGN..MAX_MAX_ASSIGN) null else FieldError.PEOPLE_OUT_OF_RANGE

  /**
   * Whether the form differs from an empty one, so that leaving the creation of a task would lose
   * something. Keep it in sync with the form fields: a field missing here is lost without asking.
   */
  val hasChanges: Boolean
    get() =
        title.isNotEmpty() ||
            description.isNotEmpty() ||
            query.isNotEmpty() ||
            range != DateTimeRange() ||
            priority != Priority.NONE ||
            maxAssign != MIN_MAX_ASSIGN ||
            estimatedMinutes.isNotEmpty()

  /** Whether it has a title and no field error; each screen adds its own conditions. */
  internal val isValid: Boolean
    get() =
        title.isNotBlank() &&
            endDateError == null &&
            estimatedTimeError == null &&
            maxAssignError == null

  /**
   * Builds the [Task] described by this form.
   *
   * @param taskId The id given to the task.
   * @param eventId The id of the event the task belongs to.
   * @param ownerId The uid of the owner of the task: the user creating it, or the owner it already
   *   has when it is edited.
   * @return The task, with trimmed texts, no assignee and not completed.
   * @throws IllegalArgumentException If the form is not valid: blank title, a time error (an end
   *   not after the start, or already in the past unless [allowPast]), a wrong estimated time or a
   *   number of people out of range. The `init` block of [Task] throws the same exception if an id
   *   is blank, once the form is known to be valid.
   */
  fun toTask(taskId: String, eventId: String, ownerId: String): Task {
    require(isValid) { "The form is not valid." }
    return Task(
        taskId = taskId,
        eventId = eventId,
        title = title.trim(),
        description = description.trim(),
        location = selectedPlace,
        startTime = startDateTime,
        endTime = endDateTime,
        estimatedTime = estimatedMinutes.toIntOrNull()?.let { Duration.ofMinutes(it.toLong()) },
        priority = priority,
        maxAssign = maxAssign,
        ownerId = ownerId,
    )
  }
}

/** The most digits of the estimated time: 9 digits is always below `Int.MAX_VALUE`. */
internal const val MAX_ESTIMATED_DIGITS = 9

/**
 * The longest estimated time, in minutes: about 69 days. Without a limit the time could leave the
 * range of the nanoseconds it is stored in, and the save would fail with no reason given.
 *
 * The number is also written in the text `field_error_too_long_estimated_time`, in English and in
 * French: change the three together.
 */
const val MAX_ESTIMATED_MINUTES = 99_999

/** The fewest people a task can need, and the number of people a new task starts with. */
const val MIN_MAX_ASSIGN = 1

/**
 * The number of people of a form whose field is empty or holds a number out of range. It is below
 * [MIN_MAX_ASSIGN], so the form reports it as an error and cannot be saved.
 */
const val NO_PEOPLE = MIN_MAX_ASSIGN - 1

/**
 * The most people a task can need. Without a limit the number could leave the range of `Int`.
 *
 * The number is also written in the text `field_error_people_out_of_range`, in English and in
 * French: change the three together.
 */
const val MAX_MAX_ASSIGN = 999

/**
 * What the create and edit task ViewModels share: the setters of the form and, from
 * [LocationFormViewModel], its location field. A subclass owns the state and says in [edit] how a
 * change reaches it.
 *
 * @param locationRepository Where the places suggested for the location are searched.
 */
abstract class TaskFormViewModel(locationRepository: LocationRepository) :
    LocationFormViewModel(locationRepository) {
  /**
   * Applies a change to the form of the screen, or ignores it once the form takes no change.
   *
   * @param change Gives the new form from the current one.
   */
  protected abstract fun edit(change: (TaskFormState) -> TaskFormState)

  override fun setLocation(query: String, selectedPlace: Location?) = edit {
    it.copy(query = query, selectedPlace = selectedPlace)
  }

  /**
   * Sets the title and marks it as edited, so that an empty title is reported.
   *
   * @param title The new title.
   */
  fun updateTitle(title: String) = edit { it.copy(title = title, titleEdited = true) }

  /**
   * Sets the description.
   *
   * @param description The new description.
   */
  fun updateDescription(description: String) = edit { it.copy(description = description) }

  /**
   * Sets the priority.
   *
   * @param priority The new priority.
   */
  fun updatePriority(priority: Priority) = edit { it.copy(priority = priority) }

  /** Adds one to the number of people the task needs, up to [MAX_MAX_ASSIGN]. */
  fun incrementMaxAssign() = edit {
    it.copy(maxAssign = (it.maxAssign + 1).coerceAtMost(MAX_MAX_ASSIGN))
  }

  /** Removes one from the number of people the task needs, down to [MIN_MAX_ASSIGN]. */
  fun decrementMaxAssign() = edit {
    it.copy(maxAssign = (it.maxAssign - 1).coerceAtLeast(MIN_MAX_ASSIGN))
  }

  /**
   * Sets the number of people the task needs from a typed text. An empty text, or a number outside
   * [MIN_MAX_ASSIGN] to [MAX_MAX_ASSIGN], sets [NO_PEOPLE], which the form reports as an error: the
   * previous number does not stay behind a field that shows something else.
   *
   * @param text The typed digits.
   */
  fun updateMaxAssign(text: String) {
    val people = text.toIntOrNull()?.takeIf { it in MIN_MAX_ASSIGN..MAX_MAX_ASSIGN } ?: NO_PEOPLE
    edit { it.copy(maxAssign = people) }
  }

  /**
   * Sets the estimated time, in minutes. Anything but digits is dropped, and at most
   * [MAX_ESTIMATED_DIGITS] digits are kept, so that the number always fits in an `Int`.
   *
   * @param text The typed text.
   */
  fun updateEstimatedMinutes(text: String) = edit {
    it.copy(estimatedMinutes = text.filter(Char::isDigit).take(MAX_ESTIMATED_DIGITS))
  }

  /**
   * Sets the days and times the task starts and ends, all at once.
   *
   * @param range The new days and times.
   */
  fun updateRange(range: DateTimeRange) = edit { it.copy(range = range) }
}
