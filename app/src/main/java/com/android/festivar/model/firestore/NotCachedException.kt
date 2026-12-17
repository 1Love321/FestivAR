// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.firestore

/**
 * Thrown when the server cannot be reached and the asked data was never loaded, so it is not in the
 * cache: the read fails, so that the screen shows an error instead of loading endlessly.
 *
 * @param message What could not be read.
 */
class NotCachedException(message: String) : Exception(message)
