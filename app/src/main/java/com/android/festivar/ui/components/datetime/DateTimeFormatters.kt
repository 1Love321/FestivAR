// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Copilot App
package com.android.festivar.ui.components.datetime

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.android.festivar.R
import com.android.festivar.model.event.Event
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun formatter(pattern: String): DateTimeFormatter =
    DateTimeFormatter.ofPattern(pattern, Locale.getDefault())

/**
 * Formats a date the way the forms show it, e.g. `Sat 17 Oct`.
 *
 * @param date The date to format.
 * @return The formatted date, in the language of the user.
 */
fun formatDate(date: LocalDate): String = date.format(formatter("EEE d MMM"))

/**
 * Formats a date with its year, e.g. `Sat 17 Oct 2026`.
 *
 * @param date The date to format.
 * @return The formatted date, in the language of the user.
 */
fun formatDateWithYear(date: LocalDate): String = date.format(formatter("EEE d MMM yyyy"))

/**
 * Formats only the day of the week of a date, e.g. `Sat`.
 *
 * @param date The date to format.
 * @return The short name of the day, in the language of the user.
 */
fun formatWeekday(date: LocalDate): String = date.format(formatter("EEE"))

/**
 * Formats a date without its month, e.g. `Sat 17`, for a range ending in the same month.
 *
 * @param date The date to format.
 * @return The formatted date, in the language of the user.
 */
fun formatDay(date: LocalDate): String = date.format(formatter("EEE d"))

/**
 * Formats the first and the last day of a range, omitting repeated month and year information where
 * possible, e.g. `Fri 16 to Sun 18 Oct`.
 *
 * For ranges spanning different years, the year is included for both dates.
 *
 * @param start The first day.
 * @param end The last day.
 * @param join The word between the two days in the language of the user, with a placeholder for
 *   each day, e.g. `%1$s to %2$s` (`R.string.date_range_join`).
 * @return The two days joined by [join], or the day alone when they are the same.
 */
fun formatDateRange(start: LocalDate, end: LocalDate, join: String): String =
    when {
      start == end -> formatDate(start)
      start.year == end.year && start.month == end.month ->
          join.format(formatDay(start), formatDate(end))
      start.year == end.year -> join.format(formatDate(start), formatDate(end))
      else -> join.format(formatDateWithYear(start), formatDateWithYear(end))
    }

/**
 * Formats the days of an event with [formatDateRange].
 *
 * @param event The event whose days are formatted.
 * @param join The word between the two days, as in [formatDateRange].
 * @return The days of the event, without its times.
 */
fun formatEventDate(event: Event, join: String): String =
    formatDateRange(event.startDate.toLocalDate(), event.endDate.toLocalDate(), join)

/**
 * Formats the days and the location of an event on one line, e.g. "Fri 16 to Sun 18 Oct · Parc de
 * Vidy". The days come from [formatEventDate].
 *
 * @param event The event to describe.
 * @return The days and the name of the location, or the days alone for an event without a location.
 */
@Composable
fun formatEventDateAndLocation(event: Event): String {
  val dates = formatEventDate(event, stringResource(R.string.date_range_join))
  val name = event.location?.name ?: return dates
  return stringResource(R.string.event_dates_location, dates, name)
}

/**
 * Formats the days and start/end times of an event, e.g. "Fri 16 Oct, 10:00 to 18:00" for a one-day
 * event or "Fri 16 Oct, 10:00 to Sun 18 Oct, 18:00" for a multi-day event. The years are added only
 * when the two days are in different years.
 *
 * @param event The event whose days and times are formatted.
 * @param join The word between the start and the end of a multi-day event, as in [formatDateRange].
 * @param rangeFormat How the two times of a one-day event are joined, with a placeholder for each
 *   time (`R.string.details_time_range`).
 * @return The days and times on one line.
 */
fun formatEventDateTime(event: Event, join: String, rangeFormat: String): String {
  val start = event.startDate
  val end = event.endDate
  val startDate = start.toLocalDate()
  val endDate = end.toLocalDate()
  val startTime = formatTime(start.toLocalTime())
  val endTime = formatTime(end.toLocalTime())

  return if (startDate == endDate) {
    "${formatDate(startDate)}, ${rangeFormat.format(startTime, endTime)}"
  } else {
    val startDateText =
        if (startDate.year == endDate.year) formatDate(startDate) else formatDateWithYear(startDate)
    val endDateText =
        if (startDate.year == endDate.year) formatDate(endDate) else formatDateWithYear(endDate)
    join.format("$startDateText, $startTime", "$endDateText, $endTime")
  }
}

/**
 * Formats the days, start/end times, and the location of an event on one line, e.g. "Fri 16 Oct,
 * 10:00 to Sun 18 Oct, 18:00 · Parc de Vidy".
 *
 * @param event The event to describe.
 * @return The days, the times and the name of the location, or only the days and times for an event
 *   without a location.
 */
@Composable
fun formatEventDateTimeAndLocation(event: Event): String {
  val datesAndTimes =
      formatEventDateTime(
          event,
          stringResource(R.string.date_range_join),
          stringResource(R.string.details_time_range),
      )
  val name = event.location?.name ?: return datesAndTimes
  return stringResource(R.string.event_dates_location, datesAndTimes, name)
}

/**
 * Formats a time the way the forms show it, e.g. `09:30`.
 *
 * @param time The time to format.
 * @return The time on a 24-hour clock.
 */
fun formatTime(time: LocalTime): String = time.format(formatter("HH:mm"))
