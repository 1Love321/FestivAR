// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.event

import com.android.festivar.model.event.role.Role
import com.android.festivar.model.offline.PendingChange
import com.android.festivar.model.offline.PendingChangeKind
import com.android.festivar.model.offline.PendingChangesStore
import java.util.UUID

/** The collection of the pending changes that hold a [MemberAction]. It is not a Firestore one. */
const val MEMBER_ACTIONS_COLLECTION = "member-actions"

/** What a [MemberAction] does. */
enum class MemberActionType {
  /** The actor kicks the member out of the event. */
  KICK,

  /** The actor gives the member a new role. */
  CHANGE_ROLE,
}

/**
 * An action on a member made offline, done again on the latest server data once back online.
 *
 * Every new version goes through the `init` block, so the rules below always hold:
 * - [role] is set for a [MemberActionType.CHANGE_ROLE], and `null` for any other [type].
 *
 * @property type What the action does.
 * @property eventId The identifier of the event it is done in.
 * @property actorId The identifier of the member who does it.
 * @property userId The identifier of the member it is done on.
 * @property role The role the member gets, for a [MemberActionType.CHANGE_ROLE] only.
 */
data class MemberAction(
    val type: MemberActionType,
    val eventId: String,
    val actorId: String,
    val userId: String,
    val role: Role? = null,
) {
  init {
    require((type == MemberActionType.CHANGE_ROLE) == (role != null)) {
      "Only a change of role holds the role."
    }
  }

  /**
   * Makes the pending change that keeps this action, under its own document id so that two actions
   * are never merged.
   *
   * @return The change to keep.
   */
  fun toPendingChange(): PendingChange {
    val id = UUID.randomUUID().toString()
    return PendingChange(
        id = id,
        collection = MEMBER_ACTIONS_COLLECTION,
        documentId = id,
        kind = PendingChangeKind.ACTION,
        data =
            mapOf(
                TYPE to type.name,
                EVENT_ID to eventId,
                ACTOR_ID to actorId,
                USER_ID to userId,
                ROLE to role?.name,
            ),
    )
  }

  companion object {
    private const val TYPE = "type"
    private const val EVENT_ID = "eventId"
    private const val ACTOR_ID = "actorId"
    private const val USER_ID = "userId"
    private const val ROLE = "role"

    /**
     * Reads the action kept by a pending change.
     *
     * @param change The change made by [toPendingChange].
     * @return The action it keeps.
     * @throws IllegalArgumentException If [change] does not keep a valid action on a member.
     */
    fun fromPendingChange(change: PendingChange): MemberAction {
      require(
          change.collection == MEMBER_ACTIONS_COLLECTION && change.kind == PendingChangeKind.ACTION
      ) {
        "The change ${change.id} is not an action on a member."
      }
      val data = change.data
      fun field(key: String) =
          requireNotNull(data[key] as? String) { "The action ${change.id} has no $key." }
      val role = data[ROLE]
      require(role == null || role is String) { "The action ${change.id} has an invalid role." }
      return MemberAction(
          type = MemberActionType.valueOf(field(TYPE)),
          eventId = field(EVENT_ID),
          actorId = field(ACTOR_ID),
          userId = field(USER_ID),
          role = (role as String?)?.let { Role.valueOf(it) },
      )
    }
  }
}

/**
 * Reads the actions on members still waiting to be sent.
 *
 * @return The actions, in the order they were made.
 * @throws IllegalArgumentException If one of them is invalid.
 */
fun PendingChangesStore.waitingMemberActions(): List<MemberAction> =
    changes.value
        .filter { it.collection == MEMBER_ACTIONS_COLLECTION }
        .map { MemberAction.fromPendingChange(it) }

/**
 * Tells whether an action on a member of an event still waits to be sent.
 *
 * @param eventId The identifier of the event.
 * @return `true` if at least one action waits, `false` otherwise.
 */
fun PendingChangesStore.isMemberActionWaitingOn(eventId: String): Boolean =
    changes.value.any {
      it.collection == MEMBER_ACTIONS_COLLECTION && it.data["eventId"] == eventId
    }
