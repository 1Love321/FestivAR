// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.offline

import android.util.Log
import com.android.festivar.model.datarepository.DataInconsistencyException
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException

/**
 * Sends the action kept by [change]: read with [read], done with [apply], then read back with
 * [refreshCache] once written. An action that cannot be read or fails is refused, unless the server
 * is out of reach or aborted the write: it then throws, so that the action is sent later.
 *
 * @param tag The tag of the logs.
 * @param change The change that keeps the action.
 * @param gone What may no longer exist, to tell why the action is refused.
 * @param read Reads the action from the change; it throws an [IllegalArgumentException] if the
 *   change keeps none.
 * @param apply Does the action on the latest data of the server.
 * @param refreshCache Reads back from the server what the action wrote. Its failure is only logged.
 * @return Whether the action was written or refused.
 * @throws FirebaseFirestoreException If the server is out of reach or aborted the write.
 * @throws com.android.festivar.model.firestore.NotCachedException If the server is out of reach and
 *   [apply] reads data that the phone does not have.
 */
suspend fun <A> replayAction(
    tag: String,
    change: PendingChange,
    gone: String,
    read: (PendingChange) -> A,
    apply: suspend (A) -> ReplayResult,
    refreshCache: suspend (A) -> Unit,
): ReplayResult {
  val action =
      try {
        read(change)
      } catch (e: IllegalArgumentException) {
        Log.e(tag, "The action ${change.id} cannot be read", e)
        return ReplayResult.Refused("The action cannot be read: ${e.message}")
      }
  val result =
      try {
        apply(action)
      } catch (e: FirebaseFirestoreException) {
        when (e.code) {
          FirebaseFirestoreException.Code.UNAVAILABLE,
          FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
          FirebaseFirestoreException.Code.ABORTED -> throw e
          else -> ReplayResult.Refused("The action could not be written: ${e.code}.")
        }
      } catch (e: DataInconsistencyException) {
        Log.e(tag, "The action ${change.id} was written in part", e)
        ReplayResult.Refused("The action was written in part.")
      } catch (e: NoSuchElementException) {
        ReplayResult.Refused("$gone no longer exists: ${e.message}")
      } catch (e: IllegalArgumentException) {
        ReplayResult.Refused("The action is no longer possible: ${e.message}")
      } catch (e: IllegalStateException) {
        ReplayResult.Refused("The action is no longer possible: ${e.message}")
      }
  if (result == ReplayResult.Applied) {
    // The action is written already, so a failure here changes nothing.
    try {
      refreshCache(action)
    } catch (e: Exception) {
      if (e is CancellationException) throw e
      Log.w(tag, "What the action ${change.id} wrote could not be read back", e)
    }
  }
  return result
}
