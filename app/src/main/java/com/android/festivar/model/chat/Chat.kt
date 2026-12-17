// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Gemini <noreply@google.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.chat

import com.android.festivar.model.voicenote.VoiceNote
import java.time.ZonedDateTime
import java.time.format.DateTimeParseException

/** Maximum number of characters in the name of a [Chat]. */
const val CHAT_NAME_MAX_LENGTH = 80
/**
 * Maximum number of characters in the text of a message, so that it is safe to store in Firestore.
 * The chat screen and its ViewModel apply it, not the model.
 */
const val CHAT_MESSAGE_MAX_LENGTH = 1000
/** Name of a [Chat] created without one, as the general chat of an event is. */
const val DEFAULT_CHAT_NAME = "General"

/**
 * Represents a conversation between members of an event. The general chat of an event is the one
 * whose [chatId] is the [eventId].
 *
 * A [Chat] is immutable: [addMessage], [deleteMessage], [addMember] and [removeMember] return a new
 * [Chat] instead.
 *
 * Every new version goes through the `init` block, so the rules below always hold:
 * - [chatId] is not blank;
 * - [eventId] is not blank;
 * - [name] is not blank and has at most [CHAT_NAME_MAX_LENGTH] characters;
 * - [members] contains no blank or duplicate user identifiers;
 * - a message is in the chat at most once, identified by its [ChatMessage.messageId] (no
 *   duplicates);
 * - [messages] are sorted by [ChatMessage.sentAt], oldest first.
 *
 * @property chatId Unique identifier of the chat.
 * @property eventId Unique identifier of the event the chat belongs to.
 * @property name Name of the chat.
 * @property messages Messages of the chat, oldest first.
 * @property members Unique identifiers of the users who belong to the chat. The general chat does
 *   not need them: every member of the event who may see the chats has access to it.
 */
data class Chat(
    val chatId: String,
    val eventId: String,
    val name: String = DEFAULT_CHAT_NAME,
    val messages: List<ChatMessage> = emptyList(),
    val members: List<String> = emptyList(),
) {
  init {
    require(chatId.isNotBlank()) { "The chatId cannot be empty." }
    require(eventId.isNotBlank()) { "The eventId cannot be empty." }
    require(name.isNotBlank()) { "The chat name cannot be empty." }
    require(name.length <= CHAT_NAME_MAX_LENGTH) {
      "The chat name cannot exceed $CHAT_NAME_MAX_LENGTH characters."
    }
    require(members.all { it.isNotBlank() }) { "The userId cannot be empty." }
    require(members.distinct().size == members.size) { "A user is registered twice." }
    require(messages.map { it.messageId }.distinct().size == messages.size) {
      "A messageId is duplicated."
    }
    require(messages.zipWithNext().all { (older, newer) -> !newer.sentAt.isBefore(older.sentAt) }) {
      "The messages must be sorted oldest first."
    }
  }

  /**
   * Inserts a message in the chat at the place given by its sent time.
   *
   * @param message The message to add.
   * @return The [Chat] with [message] added to it.
   * @throws IllegalArgumentException If a message of the chat already has its identifier.
   */
  fun addMessage(message: ChatMessage): Chat {
    require(messages.none { it.messageId == message.messageId }) { "A messageId is duplicated." }

    val insertAt =
        messages
            .indexOfFirst { it.sentAt.isAfter(message.sentAt) }
            .let { index -> if (index == -1) messages.size else index }
    val updatedMessages = messages.toMutableList().apply { add(insertAt, message) }
    return copy(messages = updatedMessages)
  }

  /**
   * Deletes a message from the chat.
   *
   * @param messageId The unique identifier of the message to delete.
   * @return The [Chat] without the message.
   * @throws IllegalArgumentException If no message of the chat has this identifier.
   */
  fun deleteMessage(messageId: String): Chat {
    require(messages.any { it.messageId == messageId }) { "The messageId is unknown." }
    return copy(messages = messages.filterNot { it.messageId == messageId })
  }

  /**
   * Adds a user to the members of the chat.
   *
   * @param userId The unique identifier of the user to add.
   * @return The [Chat] with the user added to its members.
   * @throws IllegalArgumentException If [userId] is blank or already a member.
   */
  fun addMember(userId: String): Chat {
    require(userId.isNotBlank()) { "The userId cannot be empty." }
    require(members.none { it == userId }) { "This user is already registered in the chat." }
    return copy(members = members + userId)
  }

  /**
   * Removes a user from the members of the chat.
   *
   * @param userId The unique identifier of the member to remove.
   * @return The [Chat] without the user in its members.
   * @throws IllegalArgumentException If [userId] is not a member.
   */
  fun removeMember(userId: String): Chat {
    require(members.any { it == userId }) { "This user is not registered in the chat." }
    return copy(members = members.filterNot { it == userId })
  }
}

/**
 * Represents one message of a [Chat].
 *
 * Every message goes through the `init` block, so the rules below always hold:
 * - [messageId] is not blank;
 * - [authorId] is not blank.
 *
 * @property messageId Unique identifier of the message.
 * @property authorId Unique identifier of the user who wrote the message.
 * @property sentAt Time at which the message was sent.
 * @property content What the message carries: a text, an image or a voice note.
 */
data class ChatMessage(
    val messageId: String,
    val authorId: String,
    val sentAt: ZonedDateTime,
    val content: MessageContent,
) {
  init {
    require(messageId.isNotBlank()) { "The messageId cannot be empty." }
    require(authorId.isNotBlank()) { "The authorId cannot be empty." }
  }

  /**
   * Converts the message to the map stored in the database, read back by [fromMap].
   *
   * @return The fields of the message, by their name in the database.
   */
  fun toMap(): Map<String, Any> =
      mapOf(
          "messageId" to messageId,
          "authorId" to authorId,
          "sentAt" to sentAt.toString(),
      ) +
          when (val value = content) {
            is MessageContent.Text ->
                mapOf(
                    "type" to if (value.imageUrl != null) "IMAGE" else "TEXT",
                    "text" to value.text,
                    "imageUrl" to (value.imageUrl ?: ""),
                )
            is MessageContent.Voice ->
                mapOf(
                    "type" to "VOICE",
                    "voiceNote" to value.voiceNote.toMap(),
                )
          }

  companion object {
    /**
     * Rebuilds a message from a map written by [toMap]. An image is also read from the first item
     * of an `imageUrls` list.
     *
     * @param map The stored fields of the message, by their name.
     * @return The message stored in [map].
     * @throws IllegalArgumentException If a field is missing or invalid.
     */
    fun fromMap(map: Map<*, *>): ChatMessage {
      fun <T> field(name: String, value: T?): T =
          requireNotNull(value) { "Invalid chat message data: '$name' is missing or invalid." }

      fun stringField(name: String): String {
        val value = field(name, map[name] as? String)
        require(value.isNotBlank()) { "Invalid chat message data: '$name' is missing or invalid." }
        return value
      }

      val messageId = stringField("messageId")
      val authorId = stringField("authorId")
      val sentAtString = stringField("sentAt")
      val sentAt =
          try {
            ZonedDateTime.parse(sentAtString)
          } catch (e: DateTimeParseException) {
            throw IllegalArgumentException(
                "Invalid chat message data: bad sentAt '$sentAtString'.",
                e,
            )
          }

      val type = stringField("type")
      val content: MessageContent =
          when (type) {
            "TEXT",
            "IMAGE" -> {
              val text =
                  when (type) {
                    "TEXT" -> stringField("text")
                    else -> (map["text"] as? String) ?: ""
                  }
              val imageUrl =
                  map["imageUrl"]?.let { value ->
                    require(value is String) {
                      "Invalid chat message data: 'imageUrl' is missing or invalid."
                    }
                    value.ifBlank { null }
                  } ?: (map["imageUrls"] as? List<*>)?.firstOrNull() as? String
              MessageContent.Text(text, imageUrl)
            }
            "VOICE" -> {
              val voiceNote = field("voiceNote", map["voiceNote"] as? Map<*, *>)
              MessageContent.Voice(VoiceNote.fromMap(voiceNote))
            }
            else -> throw IllegalArgumentException("Invalid chat message data: bad type '$type'.")
          }

      return ChatMessage(messageId, authorId, sentAt, content)
    }
  }
}

/** Content carried by a chat message. */
sealed interface MessageContent {
  /**
   * Text of a message, an image, or an image with a caption.
   *
   * Every text goes through the `init` block, so the rule below always holds:
   * - [text] is not blank, unless there is an [imageUrl].
   *
   * @property text Text of the message, or the caption of its image. Empty for an image without
   *   caption.
   * @property imageUrl URL of the image, or `null` for a message without image.
   */
  data class Text(
      val text: String,
      val imageUrl: String? = null,
  ) : MessageContent {
    init {
      require(text.isNotBlank() || imageUrl != null) { "The text cannot be empty." }
    }
  }

  /**
   * Voice content backed by an existing voice note.
   *
   * @property voiceNote Recorded voice note attached to the message.
   */
  data class Voice(val voiceNote: VoiceNote) : MessageContent
}
