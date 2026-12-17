// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.event

/**
 * The most characters a join code has. An id with fewer than six letters and digits yields a
 * shorter code, which the six character join form can never match, so its event cannot be joined by
 * code.
 */
const val JOIN_CODE_LENGTH = 6

/**
 * Gives the code an organizer shares: the first six letters or digits of the event id, uppercased.
 * Two events may share a code; the join screen then lists both and the person picks one.
 *
 * @param event The event to join.
 * @return Its join code, of at most [JOIN_CODE_LENGTH] characters.
 */
fun joinCodeOf(event: Event): String =
    event.eventId.filter { it.isLetterOrDigit() }.take(JOIN_CODE_LENGTH).uppercase()
