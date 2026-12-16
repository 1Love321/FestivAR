// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.chat

import com.android.festivar.model.chat.CHAT_NAME_MAX_LENGTH
import com.android.festivar.model.event.Event
import com.android.festivar.model.event.role.Permission
import com.android.festivar.model.user.User
import com.android.festivar.ui.components.forms.FieldError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/**
 * Name field shared by create and edit chat forms.
 *
 * @property name The name as typed. The saved value is [trimmedName].
 * @property nameEdited Whether the user has edited the field.
 */
data class ChatFormState(
    val name: String = "",
    val nameEdited: Boolean = false,
) {
  /** The name error, shown only after the user edits the field. */
  val nameError: FieldError?
    get() =
        when {
          !nameEdited -> null
          trimmedName.isEmpty() -> FieldError.EMPTY_CHAT_NAME
          trimmedName.length > CHAT_NAME_MAX_LENGTH -> FieldError.TOO_LONG_CHAT_NAME
          else -> null
        }

  /** Whether the name can be saved. */
  val isValid: Boolean
    get() = trimmedName.isNotEmpty() && trimmedName.length <= CHAT_NAME_MAX_LENGTH

  /** The name without surrounding whitespace. */
  val trimmedName: String
    get() = name.trim()
}

/** The name setter shared by create and edit chat ViewModels. */
interface ChatFormEditor {
  /**
   * Applies a change to the form. The ViewModel decides when edits are allowed.
   *
   * @param change Gives the new form from the current one.
   */
  fun applyEdit(change: (ChatFormState) -> ChatFormState)

  /**
   * Sets the name and marks it as edited.
   *
   * @param name The name as typed.
   */
  fun updateName(name: String) = applyEdit { it.copy(name = name, nameEdited = true) }
}

/** Common state and validation rules shared by create-chat and edit-chat forms. */
interface ChatFormUiState {
  /** The event of the chat, or `null` until it is loaded. */
  val event: Event?
  /** The name field as the user filled it. */
  val form: ChatFormState
  /** The members of the event, who can be added to the chat. */
  val members: List<User>
  /** Selected IDs exclude the current user, who is included automatically. */
  val selectedMemberIds: List<String>
  /** The uid of the signed-in user. */
  val currentUserId: String
  /** Whether the form is loading what it needs. */
  val isLoading: Boolean
  /** Whether the chat is being saved. */
  val isSaving: Boolean
  /** Whether the chat was saved; the screen is then left. */
  val isSaved: Boolean
  /**
   * Whether the user may create and edit chats in the event, or `null` until it is known. The
   * screen is left when it is `false`.
   */
  val isAuthorized: Boolean?
  /** Whether leaving the form would lose something, so that the screen asks first. */
  val needsDiscardConfirmation: Boolean

  /** Total selected members, including the current user. */
  val selectedMemberCount: Int
    get() = selectedMemberIds.size + if (currentUserId.isNotBlank()) 1 else 0

  /**
   * Whether the form can be saved now: the event is loaded, the user may manage its chats, the name
   * is valid, at least one other event member is selected, and nothing is loading, being saved or
   * already saved.
   */
  val canSubmit: Boolean
    get() {
      val eventMemberIds = members.mapTo(mutableSetOf()) { it.uid }
      return event != null &&
          isAuthorized == true &&
          form.isValid &&
          currentUserId in eventMemberIds &&
          selectedMemberIds.isNotEmpty() &&
          selectedMemberIds.all { it != currentUserId && it in eventMemberIds } &&
          !isLoading &&
          !isSaving &&
          !isSaved
    }

  /** Whether the form can still be changed: not while the chat is being saved, nor after. */
  val isEditable: Boolean
    get() = !isSaving && !isSaved
}

/**
 * Applies a form change to this state. Does nothing once the form is no longer editable.
 *
 * @param change Gives the new form from the current one.
 * @param copyState Gives the state with the new form in it.
 */
internal fun <T : ChatFormUiState> MutableStateFlow<T>.applyChatFormEdit(
    change: (ChatFormState) -> ChatFormState,
    copyState: (T, ChatFormState) -> T,
) {
  update { state -> if (!state.isEditable) state else copyState(state, change(state.form)) }
}

/**
 * Selects or deselects an event member in this state. Does nothing once the form is no longer
 * editable, or if the user cannot be toggled.
 *
 * @param userId The uid of the event member.
 * @param copyState Gives the state with the new selected uids in it.
 */
internal fun <T : ChatFormUiState> MutableStateFlow<T>.toggleChatMember(
    userId: String,
    copyState: (T, List<String>) -> T,
) {
  update { state ->
    if (!state.isEditable) {
      state
    } else {
      val selected = state.toggleMember(userId) ?: return@update state
      copyState(state, selected)
    }
  }
}

/**
 * Tells whether a user may create and edit the chats of this event.
 *
 * @param userId The uid of the user.
 * @return `true` if the user is a member of the event whose role has [Permission.CAN_CREATE_CHAT],
 *   `false` otherwise.
 */
internal fun Event.canManageChat(userId: String): Boolean =
    userId in roles && canAct(userId, Permission.CAN_CREATE_CHAT)

/**
 * Selects a member of the event, or deselects them if they are selected.
 *
 * @param userId The uid of the member to toggle.
 * @return The updated selection, or `null` if the user cannot be toggled: the event is not loaded,
 *   or they are the current user or not a member of the event.
 */
internal fun ChatFormUiState.toggleMember(userId: String): List<String>? {
  if (event == null || userId == currentUserId || members.none { it.uid == userId }) {
    return null
  }
  return if (userId in selectedMemberIds) selectedMemberIds - userId else selectedMemberIds + userId
}

/**
 * Gives the members to save in the chat.
 *
 * @param members The members of the event.
 * @param currentUserId The uid of the current user, included without being selected.
 * @param selectedMemberIds The uids of the other members selected.
 * @return The uids of the current user and of the selected members, in the order of [members]. A
 *   uid that is not in [members] is left out.
 */
internal fun selectedChatMemberIds(
    members: List<User>,
    currentUserId: String,
    selectedMemberIds: List<String>,
): List<String> =
    members
        .asSequence()
        .map { it.uid }
        .filter { it == currentUserId || it in selectedMemberIds }
        .toList()
