// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import androidx.annotation.StringRes
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.android.festivar.R
import com.android.festivar.model.event.role.Role
import com.android.festivar.ui.components.PillStyle
import com.android.festivar.ui.components.StatusPill
import com.android.festivar.ui.components.people.UserTag

/**
 * Gives the name of the [Role], shown in its badge.
 *
 * @return The string resource of the name, e.g. "Team lead".
 */
@StringRes
internal fun Role.labelRes(): Int =
    when (this) {
      Role.OWNER -> R.string.event_details_role_owner
      Role.ADMIN -> R.string.event_details_role_admin
      Role.STAFF_MANAGER -> R.string.event_details_role_staff_manager
      Role.TEAM_LEAD -> R.string.event_details_role_team_lead
      Role.STAFF -> R.string.event_details_role_staff
      Role.VISITOR -> R.string.event_details_role_visitor
    }

/**
 * Gives the name of the category of the members with this [Role].
 *
 * @return The string resource of the name, e.g. "Team leads".
 */
@StringRes
internal fun Role.categoryRes(): Int =
    when (this) {
      Role.OWNER -> R.string.event_details_category_owner
      Role.ADMIN -> R.string.event_details_category_admin
      Role.STAFF_MANAGER -> R.string.event_details_category_staff_manager
      Role.TEAM_LEAD -> R.string.event_details_category_team_lead
      Role.STAFF -> R.string.event_details_category_staff
      Role.VISITOR -> R.string.event_details_category_visitor
    }

/**
 * Gives the style of the badge of this [Role], darker for the higher roles as in the design.
 *
 * @return The style of the pill.
 */
internal fun Role.pillStyle(): PillStyle =
    when (this) {
      Role.OWNER -> PillStyle.INK
      Role.ADMIN,
      Role.STAFF_MANAGER -> PillStyle.LIME
      Role.TEAM_LEAD -> PillStyle.MUTED
      Role.STAFF,
      Role.VISITOR -> PillStyle.OUTLINED
    }

/**
 * The badge of a role, as a [StatusPill].
 *
 * @param role The role to show.
 */
@Composable
internal fun RoleBadge(role: Role) {
  StatusPill(label = stringResource(role.labelRes()), style = role.pillStyle())
}

/**
 * Makes the badge of a role in a row of the members list, with the colors of its [RoleBadge].
 *
 * @param role The role to show.
 * @return The tag, with the name of the role.
 */
@Composable
internal fun roleTag(role: Role): UserTag {
  val colors = MaterialTheme.colorScheme
  val (container, content) =
      when (role.pillStyle()) {
        PillStyle.INK -> colors.secondaryContainer to colors.onSecondaryContainer
        PillStyle.LIME -> colors.primaryContainer to colors.onPrimaryContainer
        PillStyle.MUTED -> colors.surfaceContainerHigh to colors.onSurface
        else -> colors.surfaceContainerLowest to colors.onSurface
      }
  return UserTag(stringResource(role.labelRes()), container, content)
}
