// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.offline

/** What a change made offline does, so that its rule is applied on reconnect. */
enum class PendingChangeKind {
  /**
   * A new document. The app makes no change of this kind: a task or an event created offline is
   * kept as an [ACTION].
   */
  CREATE,

  /**
   * A change of a stored document: it is sent only if the document has not changed since, apart
   * from the fields only the actions change (see [EditReplayer]).
   */
  EDIT,

  /**
   * An action, such as taking a task: on reconnect it is done again on the latest data of the
   * server, only if it is still possible.
   */
  ACTION,
}

/**
 * A change made offline, kept on the phone until it is sent.
 *
 * The data holds only values that can be kept in JSON: strings, numbers, booleans, null, lists and
 * maps of them. After a restart, a number with no decimal part is read back as a [Long], even if it
 * was a [Double] such as 2.0, and any other as a [Double].
 *
 * @property id Identifies the change in the store.
 * @property collection The Firestore collection of the changed document, or for an
 *   [PendingChangeKind.ACTION] the name its replayer goes by, which is not a Firestore collection.
 * @property documentId The identifier of the changed document, or for an [PendingChangeKind.ACTION]
 *   one that keeps it apart: the store merges the changes with the same collection and document.
 * @property kind What the change does.
 * @property data The data to write.
 * @property baseData The document as the phone had it when the change was made, to tell on
 *   reconnect whether someone else changed it since; null for the other kinds than
 *   [PendingChangeKind.EDIT].
 */
data class PendingChange(
    val id: String,
    val collection: String,
    val documentId: String,
    val kind: PendingChangeKind,
    val data: Map<String, Any?>,
    val baseData: Map<String, Any?>? = null,
)
