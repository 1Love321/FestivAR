// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize

/** The most an image can be zoomed in. */
internal const val MAX_ZOOM = 4f

/** How much a double tap zooms in. */
internal const val DOUBLE_TAP_ZOOM = 2f

/**
 * How an image is zoomed and moved in the space showing it.
 *
 * @property scale how much the image is enlarged, from 1 to [MAX_ZOOM].
 * @property offset how far its center is moved, in pixels.
 */
internal data class Zoom(val scale: Float = 1f, val offset: Offset = Offset.Zero) {
  /**
   * The zoom after a pinch and a drag. The image cannot be moved further than the edges of the
   * space of size [size], so not at all when it is not zoomed.
   *
   * @param zoom the factor of the pinch.
   * @param pan the distance of the drag.
   * @param size the size of the space showing the image.
   */
  fun transformedBy(zoom: Float, pan: Offset, size: IntSize): Zoom {
    val newScale = (scale * zoom).coerceIn(1f, MAX_ZOOM)
    val maxX = size.width * (newScale - 1f) / 2f
    val maxY = size.height * (newScale - 1f) / 2f
    // 0f - max, not -max: that is -0.0 without zoom, which an Offset does not take for 0.
    val moved = offset + pan
    return Zoom(
        newScale,
        Offset(moved.x.coerceIn(0f - maxX, maxX), moved.y.coerceIn(0f - maxY, maxY)),
    )
  }

  /** The zoom after a double tap: zoomed in, or back to the whole image if it already was. */
  fun toggled(): Zoom = if (scale > 1f) Zoom() else Zoom(DOUBLE_TAP_ZOOM)
}
