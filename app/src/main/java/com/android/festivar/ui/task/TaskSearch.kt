// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.task

import com.android.festivar.model.task.Task

/**
 * Tells whether this task answers a search. My tasks uses it; the task overview follows the same
 * rule with its own code.
 *
 * @param query The text typed in the search field.
 * @return Whether the title or the name of the location contains the trimmed [query], ignoring
 *   case. A blank query matches every task.
 */
fun Task.matchesQuery(query: String): Boolean {
  val trimmed = query.trim()
  return trimmed.isEmpty() ||
      title.contains(trimmed, ignoreCase = true) ||
      location?.name.orEmpty().contains(trimmed, ignoreCase = true)
}
