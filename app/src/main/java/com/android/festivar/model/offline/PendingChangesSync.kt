// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.offline

import android.util.Log
import com.android.festivar.model.connectivity.ConnectivityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "PendingChangesSync"

/**
 * A change that was not written on reconnect.
 *
 * @property change The change, as it was kept.
 * @property reason Why it was not written.
 */
data class RefusedChange(val change: PendingChange, val reason: String)

/**
 * Sends the changes made offline each time the app is online: when the connection comes back while
 * the app is open, when the app starts online, and when a change is kept while online.
 *
 * The changes are sent in the order they were made. When the server cannot be reached, the sync
 * stops at the change it could not send, so that the later ones are not sent before it: they are
 * all sent again at the next change kept or the next reconnect.
 *
 * @param store The changes still waiting.
 * @param connectivity Says when the app is online.
 * @param replayers Sends the changes of each collection.
 * @param scope Where the sync runs, as long as the app does.
 */
class PendingChangesSync(
    private val store: PendingChangesStore,
    private val connectivity: ConnectivityRepository,
    replayers: List<PendingChangeReplayer>,
    private val scope: CoroutineScope,
) {
  private val replayers = replayers.associateBy { it.collection }

  private val _refused = MutableStateFlow<List<RefusedChange>>(emptyList())

  /**
   * The changes not written, until they are forgotten with [forgetRefused]. They are kept, so that
   * a change refused before anyone reads them is not lost. No screen reads them: telling the user
   * is left to the sync status of the offline mode (#1295).
   */
  val refused: StateFlow<List<RefusedChange>> = _refused.asStateFlow()

  /**
   * Forgets a refused change, once the user was told it was not written.
   *
   * @param change The refused change to forget.
   */
  fun forgetRefused(change: RefusedChange) {
    _refused.update { it - change }
  }

  /**
   * Starts sending the changes each time the app is online, at once if it already is, and each time
   * the changes waiting change while it is online: a change kept while online is sent at once, and
   * not at the next reconnect.
   *
   * While the changes are sent, their changes are conflated, so that they are sent once more at
   * most. After a server that cannot be reached, the changes waiting do not change: they are sent
   * again at the next change or the next reconnect, not in a loop.
   *
   * @return The job of the sync, which runs until it is cancelled.
   */
  fun start(): Job = scope.launch {
    combine(connectivity.isOnline, store.changes) { online, changes ->
          if (online) changes else emptyList()
        }
        .filter { it.isNotEmpty() }
        .conflate()
        .collect { replayAll() }
  }

  /** Sends the changes waiting, in order, until the server cannot be reached. */
  private suspend fun replayAll() {
    for (change in store.changes.value) {
      val replayer = replayers[change.collection]
      if (replayer == null) {
        // A collection nothing sends yet: its changes wait, and do not hold back the others.
        Log.e(TAG, "No replayer for the collection '${change.collection}'")
        continue
      }
      val result =
          try {
            replayer.replay(change)
          } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.w(TAG, "The change ${change.id} could not be sent, the sync stops", e)
            return
          }
      when (result) {
        ReplayResult.Applied -> store.markApplied(change)
        is ReplayResult.Refused -> {
          store.remove(change)
          Log.w(TAG, "The change ${change.id} was refused: ${result.reason}")
          _refused.update { it + RefusedChange(change, result.reason) }
        }
      }
    }
  }
}
