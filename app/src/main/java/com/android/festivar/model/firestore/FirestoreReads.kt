// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.firestore

import com.android.festivar.model.connectivity.ConnectivityRepositoryProvider
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await

/**
 * Whether the app is online, as the shared
 * [com.android.festivar.model.connectivity.ConnectivityRepository] says.
 */
private fun appIsOnline(): Boolean = ConnectivityRepositoryProvider.repository.isOnline.value

/**
 * Reads the query, from the cache when offline.
 *
 * Offline, it reads the cache at once: a plain read first waits for Firestore to find out it is
 * offline, up to 10 s each time, which made the screens load for minutes.
 *
 * Offline, Firestore answers a query never loaded with an empty result, as for a query with no
 * match: an empty result from the cache is taken as not cached. Online, Firestore also answers from
 * the cache when it cannot reach the server, and an empty result is then taken the same way.
 *
 * @param isOnline Whether the app is online; reads the shared connectivity by default.
 * @return The result of the query, never an empty one from the cache.
 * @throws NotCachedException If the server is not reached and the cache has no match for the query.
 */
suspend fun Query.getOrThrowIfNotCached(isOnline: () -> Boolean = ::appIsOnline): QuerySnapshot {
  val snapshot = (if (isOnline()) get() else get(Source.CACHE)).await()
  if (snapshot.isEmpty && snapshot.metadata.isFromCache) {
    throw NotCachedException("No cached data for this query.")
  }
  return snapshot
}

/**
 * Reads the document, from the cache when offline.
 *
 * Offline, it reads the cache at once, for the same reason as [Query.getOrThrowIfNotCached].
 *
 * @param isOnline Whether the app is online; reads the shared connectivity by default.
 * @return The document, which may not exist.
 * @throws NotCachedException If the server is not reached and the document was never loaded.
 */
suspend fun DocumentReference.getOrThrowIfNotCached(
    isOnline: () -> Boolean = ::appIsOnline
): DocumentSnapshot =
    try {
      (if (isOnline()) get() else get(Source.CACHE)).await()
    } catch (e: FirebaseFirestoreException) {
      // A document that is not in the cache fails as unavailable, offline or read from the cache.
      if (e.code == FirebaseFirestoreException.Code.UNAVAILABLE) {
        throw NotCachedException("Document '$path' is not cached.")
      }
      throw e
    }
