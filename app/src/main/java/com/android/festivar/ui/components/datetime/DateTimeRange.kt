// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
package com.android.festivar.ui.components.datetime

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * The start and end picked in a form. Any part may still be unset.
 *
 * @property startDate The first day, or null while none is picked.
 * @property startTime The time of the start, or null while none is picked.
 * @property endDate The last day, or null while none is picked.
 * @property endTime The time of the end, or null while none is picked.
 */
data class DateTimeRange(
    val startDate: LocalDate? = null,
    val startTime: LocalTime? = null,
    val endDate: LocalDate? = null,
    val endTime: LocalTime? = null,
)

/** Default start time when a date is selected without an explicit time. */
val START_OF_DAY: LocalTime = LocalTime.MIDNIGHT

/** Default end time when a date is selected without an explicit time. */
val END_OF_DAY: LocalTime = LocalTime.of(23, 59)

/**
 * Gives the start of the range. A date without a time starts at [START_OF_DAY].
 *
 * @param zone The time zone the date and the time are read in.
 * @return The start in [zone], or null without a start date.
 */
fun DateTimeRange.startAt(zone: ZoneId): ZonedDateTime? =
    startDate?.atTime(startTime ?: START_OF_DAY)?.atZone(zone)

/**
 * Gives the end of the range. A date without a time ends at [END_OF_DAY].
 *
 * @param zone The time zone the date and the time are read in.
 * @return The end in [zone], or null without an end date.
 */
fun DateTimeRange.endAt(zone: ZoneId): ZonedDateTime? =
    endDate?.atTime(endTime ?: END_OF_DAY)?.atZone(zone)

/**
 * Gives the time the End time picker opens on: the end time when there is one. Without it, the
 * start time when the end is on the start day (or no end day is chosen yet), since the end is then
 * close to it. When the end is on another day, the start time says nothing about it.
 *
 * @return The time to open on, or null when the picker opens on its own default.
 */
fun DateTimeRange.endTimePickerInitial(): LocalTime? {
  val endsOnAnotherDay = endDate != null && endDate != startDate
  return endTime ?: startTime.takeUnless { endsOnAnotherDay }
}
