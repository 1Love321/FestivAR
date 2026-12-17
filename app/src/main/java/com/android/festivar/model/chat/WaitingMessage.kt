// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.chat

import com.android.festivar.model.offline.PendingChange
import com.android.festivar.model.offline.PendingChangeKind
import com.android.festivar.model.offline.PendingChangesStore
import java.util.UUID

/** The collection of the pending changes that keep a [WaitingMessage], not a Firestore one. */
const val CHAT_MESSAGES_COLLECTION = "chat-messages"

/**
 * Represents a message sent offline, which waits for the app to be online. The messages are then
 * sent in the order they were written.
 *
 * @property chatId Unique identifier of the chat it is sent to.
 * @property message The message, with its identifier, author and time of sending.
 */
data class WaitingMessage(val chatId: String, val message: ChatMessage) {

  /**
   * Converts this message to a pending change. Each one has its own document id, so that two
   * messages are never merged.
   *
   * @return The pending change that keeps this message.
   */
  fun toPendingChange(): PendingChange {
    val id = UUID.randomUUID().toString()
    return PendingChange(
        id = id,
        collection = CHAT_MESSAGES_COLLECTION,
        documentId = id,
        kind = PendingChangeKind.ACTION,
        data = mapOf(CHAT_ID to chatId, MESSAGE to message.toMap()),
    )
  }

  companion object {
    private const val CHAT_ID = "chatId"
    private const val MESSAGE = "message"

    /**
     * Rebuilds a message from the pending change made by [toPendingChange].
     *
     * @param change The pending change that keeps the message.
     * @return The message kept by [change].
     * @throws IllegalArgumentException If [change] keeps no message, or a malformed one.
     */
    fun fromPendingChange(change: PendingChange): WaitingMessage {
      require(
          change.collection == CHAT_MESSAGES_COLLECTION && change.kind == PendingChangeKind.ACTION
      ) {
        "The change ${change.id} is not a message."
      }
      val chatId =
          requireNotNull(change.data[CHAT_ID] as? String) {
            "The message ${change.id} has no chat."
          }
      val message =
          requireNotNull(change.data[MESSAGE] as? Map<*, *>) {
            "The message ${change.id} has no content."
          }
      return WaitingMessage(chatId, ChatMessage.fromMap(message))
    }
  }
}

/**
 * Gives the messages sent offline to a chat that still wait to be sent.
 *
 * @param chatId The unique identifier of the chat.
 * @return The waiting messages, in the order they were sent.
 */
fun PendingChangesStore.waitingMessages(chatId: String): List<ChatMessage> =
    changes.value
        .filter { it.collection == CHAT_MESSAGES_COLLECTION && it.data["chatId"] == chatId }
        .map { WaitingMessage.fromPendingChange(it).message }
