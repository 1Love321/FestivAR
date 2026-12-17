// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.offline

/** What happened to a change sent on reconnect. */
sealed interface ReplayResult {
  /** The change was written. */
  data object Applied : ReplayResult

  /**
   * The change will not be sent again: the document changed or was deleted, or the change is no
   * longer possible. Nothing was written, unless an action failed halfway and could not be undone.
   *
   * @property reason Why, for the logs.
   */
  data class Refused(val reason: String) : ReplayResult
}

/**
 * Sends the changes made offline of one collection, each with its rule. The rules are in the
 * replayers, so that the sync knows none of them.
 */
interface PendingChangeReplayer {
  /** The [PendingChange.collection] of the changes this sends. */
  val collection: String

  /**
   * Sends [change] with its rule. A change that can never be written is [ReplayResult.Refused].
   *
   * @param change The change to send.
   * @return Whether the change was written or refused.
   * @throws Exception If the server cannot be reached: the change is sent again later.
   */
  suspend fun replay(change: PendingChange): ReplayResult
}
