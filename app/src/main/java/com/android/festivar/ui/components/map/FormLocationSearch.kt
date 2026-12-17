// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.map

import com.android.festivar.model.map.Location
import com.android.festivar.model.map.LocationRepository
import com.android.festivar.model.map.LocationRepositoryProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow

/**
 * The search behind the location field of a form, plus the text of that field in the form. It is
 * the one owner of the rule that what the user types in the field is a chosen place or nothing, so
 * the ViewModels only wire it to their state and read the chosen place from [selected] instead of
 * keeping a copy.
 *
 * It owns a [LocationSearch], and tells the form the new text of the field through [setText].
 *
 * @param scope Where the searches run, the `viewModelScope`.
 * @param repository Where places are searched.
 * @param setText Sets the text of the location field in the form state.
 */
internal class FormLocationSearch(
    scope: CoroutineScope,
    repository: LocationRepository = LocationRepositoryProvider.repository,
    private val setText: (String) -> Unit,
) {
  private val search = LocationSearch(scope, repository)

  /** The place the form was [seed]ed with, whose name is the stored text of the field. */
  private var seededLocation: Location? = null

  /**
   * `true` once the user typed in the field since the form was created or [seed]ed: the text may
   * then name no place. An untyped text is the stored one and is never blanked.
   */
  private var typed = false

  /** What the location field shows below the text. */
  val state: StateFlow<LocationSearchState>
    get() = search.state

  /**
   * The place the user chose, `null` until one is chosen or after the text is edited. Spaces added
   * or removed at the ends of the text do not forget it, as in [LocationSearch.onQueryChange].
   *
   * A [seed]ed place is chosen until the text is edited. To know the place to save, use
   * [locationFor], which also restores the stored place when the text is typed back.
   */
  val selected: StateFlow<Location?>
    get() = search.selected

  /**
   * Finds the place to save for the text of the field.
   *
   * @param text The text of the field.
   * @return The place the user [selected], else the [seed]ed one while [text] still is its name
   *   (spaces at its ends do not count), else `null` since a text typed by hand has no position.
   */
  fun locationFor(text: String): Location? =
      selected.value ?: seededLocation?.takeIf { text.trim() == it.name.trim() }

  /**
   * Sets the text of the field and searches the places that match it. Forgets the chosen place,
   * unless only spaces at the ends of the text changed.
   *
   * @param text What the user typed.
   */
  fun onQueryChange(text: String) {
    typed = true
    search.onQueryChange(text)
    setText(text)
  }

  /**
   * Chooses a place among those found: the text becomes its name.
   *
   * @param location The chosen place.
   */
  fun select(location: Location) {
    search.select(location)
    setText(location.name)
  }

  /**
   * Called when the field loses the focus: a text that the user typed without choosing a place is
   * blanked, so the form holds a chosen place or nothing. A chosen place stays, and so does a text
   * the user did not type in, or typed back to the name of the [seed]ed place: stored data is never
   * erased by focusing the field.
   */
  fun onFocusLost() {
    if (!typed) return
    if (selected.value == null) locationFor(search.query.value)?.let(search::select)
    search.onFocusLost()
    setText(search.query.value)
  }

  /**
   * Starts the form from stored data. The stored text of the field is the name of the place; the
   * form sets the text itself when it loads the data, so this does not call [setText], and the text
   * is kept as it is until the user types or chooses. Calling it again forgets what the user did
   * since.
   *
   * @param location The stored place, `null` for a form stored without one.
   */
  fun seed(location: Location?) {
    seededLocation = location
    typed = false
    if (location != null) search.select(location) else search.onQueryChange("")
  }
}
