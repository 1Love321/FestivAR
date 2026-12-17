// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.components.map

import com.android.festivar.model.map.Location
import com.android.festivar.model.map.geometry.GeoPosition
import com.android.festivar.ui.components.forms.limitEdit

/** Maximum number of characters of the name of a place chosen on the map. */
const val PLACE_NAME_MAX_LENGTH = 200

/**
 * The place being chosen on a position screen: where the user tapped and the name they typed. Each
 * screen keeps one in its UI state.
 *
 * @property position Where the pin is, `null` until the user taps the map.
 * @property name The name as typed, spaces included.
 */
data class LocationChoice(val position: GeoPosition? = null, val name: String = "") {

  /** The location to save, `null` until there is a position and a name which is not blank. */
  val location: Location?
    get() = if (position == null || name.isBlank()) null else Location(name.trim(), position)

  /**
   * Moves the pin. The name is kept.
   *
   * @param position Where the user tapped.
   * @return This choice with the pin on [position].
   */
  fun placeAt(position: GeoPosition): LocationChoice = copy(position = position)

  /**
   * Changes the name of the place.
   *
   * @param name The new text of the name field.
   * @return This choice with that name, where what was typed past [PLACE_NAME_MAX_LENGTH]
   *   characters is cut.
   */
  fun rename(name: String): LocationChoice =
      copy(name = limitEdit(this.name, name, PLACE_NAME_MAX_LENGTH))
}
