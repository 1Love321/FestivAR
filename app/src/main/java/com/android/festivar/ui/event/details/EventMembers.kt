// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import com.android.festivar.model.event.Event
import com.android.festivar.model.user.User

/**
 * Sorts the members of the event by role.
 *
 * @return The members from the highest role to the lowest, keeping their order within a role.
 */
internal fun Event.membersByRole(): List<User> = members.sortedByDescending {
  roleOf(it.uid).ordinal
}

/**
 * Counts the tasks of the event a member is assigned to.
 *
 * @param userId The [User.uid] of the member.
 * @return The number of tasks, completed ones included.
 */
internal fun Event.tasksOf(userId: String): Int = tasks.count { task ->
  task.assignees.any { it.uid == userId }
}
