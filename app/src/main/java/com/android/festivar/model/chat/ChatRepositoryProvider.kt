// Co-authored-by: Copilot <223556219+Copilot@users.noreply.github.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.chat

import com.google.firebase.Firebase
import com.google.firebase.firestore.firestore

/**
 * Provides a single instance of the [ChatRepository] in the app. `repository` is mutable for
 * testing purposes.
 */
object ChatRepositoryProvider {
  private val firebaseRepository: ChatRepository by lazy {
    ChatRepositoryFirebase(Firebase.firestore)
  }

  @Volatile private var override: ChatRepository? = null

  /** The chat repository: the Firestore one, unless another was set, e.g. by a test. */
  var repository: ChatRepository
    get() = override ?: firebaseRepository
    set(value) {
      override = value
    }

  /** Makes [repository] the Firestore one again. */
  fun reset() {
    override = null
  }
}
