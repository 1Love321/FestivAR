// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.voicenote

import com.android.festivar.ui.components.datetime.formatDate
import com.android.festivar.ui.components.datetime.formatDateWithYear
import com.android.festivar.ui.components.datetime.formatTime
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.util.Locale

/** The number of seconds in an hour. */
private const val SECONDS_PER_HOUR = 3600

/** The number of seconds in a minute. */
private const val SECONDS_PER_MINUTE = 60

/**
 * Writes the [Duration] of a note (the length shown by the player, the timer of the recorder) as
 * the text the screens display.
 *
 * The format is "minutes:seconds", like "0:14" or "12:05". From one hour on it becomes
 * "hours:minutes:seconds", like "1:01:01", so the minutes never go over 59. There is no maximum
 * length for a voice note, so every duration is accepted. Seconds are rounded down and a negative
 * duration counts as zero.
 *
 * @param duration The length to write.
 * @return The text of [duration].
 */
internal fun formatVoiceDuration(duration: Duration): String {
  val totalSeconds = if (duration.isNegative) 0L else duration.seconds
  val hours = totalSeconds / SECONDS_PER_HOUR
  val minutes = totalSeconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE
  val seconds = totalSeconds % SECONDS_PER_MINUTE
  return if (hours > 0) {
    String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
  } else {
    String.format(Locale.ROOT, "%d:%02d", minutes, seconds)
  }
}

/**
 * Writes the date and the time at which a note was recorded, like "Sat 17 Oct, 09:12". The date is
 * replaced by [todayLabel] ("Today, 09:12") for a note recorded on the current day. The year is
 * only added when it is not the current year, like "Fri 17 Oct 2025, 09:12", since a note of this
 * year does not need it.
 *
 * @param createdAt When the note was recorded, in any time zone.
 * @param clock Gives the current day and the time zone of the text, the one of the device.
 * @param todayLabel The word that replaces the date of the current day, like "Today".
 * @return The date and the time, joined by a comma.
 */
internal fun formatRecordedAt(
    createdAt: ZonedDateTime,
    clock: Clock,
    todayLabel: String,
): String {
  val local = createdAt.withZoneSameInstant(clock.zone)
  val today = LocalDate.now(clock)
  val date = local.toLocalDate()
  val day =
      when {
        date == today -> todayLabel
        date.year == today.year -> formatDate(date)
        else -> formatDateWithYear(date)
      }
  return "$day, ${formatTime(local.toLocalTime())}"
}
