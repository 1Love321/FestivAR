// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.task

import androidx.annotation.StringRes
import com.android.festivar.R
import com.android.festivar.model.task.Priority
import com.android.festivar.ui.components.PillStyle

/**
 * Names a priority, e.g. on the chips of the form, in the rows of My tasks and on the pill of the
 * details.
 *
 * @param priority The priority to name.
 * @return The string resource of its name.
 */
@StringRes
fun priorityLabelRes(priority: Priority): Int =
    when (priority) {
      Priority.NONE -> R.string.priority_none
      Priority.LOW -> R.string.priority_low
      Priority.MEDIUM -> R.string.priority_medium
      Priority.HIGH -> R.string.priority_high
      Priority.URGENT -> R.string.priority_urgent
    }

/**
 * Gives the look of the pill that shows a priority.
 *
 * @param priority The priority of the task.
 * @return The style of the pill, or `null` for [Priority.NONE], which has no pill.
 */
fun taskPriorityPillStyle(priority: Priority): PillStyle? =
    when (priority) {
      Priority.NONE -> null
      Priority.LOW -> PillStyle.BLUE
      Priority.MEDIUM -> PillStyle.YELLOW
      Priority.HIGH -> PillStyle.ORANGE
      Priority.URGENT -> PillStyle.RED
    }
