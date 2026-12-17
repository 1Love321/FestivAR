// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.announcement

import androidx.annotation.StringRes
import com.android.festivar.R
import com.android.festivar.model.event.announcement.AnnouncementPriority
import com.android.festivar.ui.components.PillStyle

/**
 * Gives the name of a priority, e.g. for the chips and the pills.
 *
 * @param priority The priority to name.
 * @return The string resource of the name.
 */
@StringRes
fun announcementPriorityLabelRes(priority: AnnouncementPriority): Int =
    when (priority) {
      AnnouncementPriority.INFO -> R.string.create_announcement_priority_info
      AnnouncementPriority.WARNING -> R.string.create_announcement_priority_warning
      AnnouncementPriority.URGENT -> R.string.create_announcement_priority_urgent
    }

/**
 * Gives the look of the pill of a priority: red when urgent, amber for a warning, grey for info.
 *
 * @param priority The priority shown by the pill.
 * @return The style of the pill.
 */
fun announcementPriorityPillStyle(priority: AnnouncementPriority): PillStyle =
    when (priority) {
      AnnouncementPriority.INFO -> PillStyle.MUTED
      AnnouncementPriority.WARNING -> PillStyle.AMBER
      AnnouncementPriority.URGENT -> PillStyle.ERROR
    }
