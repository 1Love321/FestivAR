// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.map.area

import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore

/**
 * Provides a single instance of the [SiteAreasRepository] in the app. `repository` is mutable for
 * testing purposes.
 */
object SiteAreasRepositoryProvider {
  private val firebaseRepository: SiteAreasRepository by lazy {
    SiteAreasRepositoryFirebase(Firebase.firestore)
  }

  @Volatile private var override: SiteAreasRepository? = null

  /**
   * The repository in use: the Firestore one unless another was set. Setting one never builds the
   * Firestore repository.
   */
  var repository: SiteAreasRepository
    get() = override ?: firebaseRepository
    set(value) {
      override = value
    }

  /** Goes back to the Firestore-backed repository. Tests call it to undo an assignment. */
  fun reset() {
    override = null
  }
}
