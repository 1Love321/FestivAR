// Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
package com.android.festivar.model.map

/** Finds places from what a user typed. */
fun interface LocationRepository {

  /**
   * Searches the places that match a text.
   *
   * @param query What the user typed.
   * @return The places found, the most relevant first, empty when nothing matches or when [query]
   *   is blank.
   * @throws java.io.IOException If the search service cannot be reached or answers with an error.
   */
  suspend fun search(query: String): List<Location>
}
