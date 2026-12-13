// Co-authored-by: Claude Sonnet 5.5 <noreply@anthropic.com>
package com.android.festivar.ui.event.details

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Test

class ZoomTest {
  private val size = IntSize(100, 200)

  /** Breaks if a pinch can shrink the image below its size or enlarge it past the limit. */
  @Test
  fun aPinchStaysWithinTheZoomLimits() {
    assertEquals(1f, Zoom().transformedBy(0.5f, Offset.Zero, size).scale)
    assertEquals(MAX_ZOOM, Zoom().transformedBy(100f, Offset.Zero, size).scale)
  }

  /** Breaks if an image that is not zoomed can be dragged. */
  @Test
  fun anImageNotZoomedCannotBeDragged() {
    assertEquals(Zoom(), Zoom().transformedBy(1f, Offset(30f, -40f), size))
  }

  /** Breaks if a zoomed image does not follow a drag, or goes past its edges. */
  @Test
  fun aZoomedImageIsDraggedUpToItsEdges() {
    val zoomed = Zoom(scale = 2f)

    assertEquals(Offset(20f, -30f), zoomed.transformedBy(1f, Offset(20f, -30f), size).offset)
    assertEquals(Offset(50f, -100f), zoomed.transformedBy(1f, Offset(500f, -500f), size).offset)
  }

  /** Breaks if zooming out leaves the image moved away from the center. */
  @Test
  fun zoomingOutBringsTheImageBack() {
    val zoomed = Zoom(scale = 2f, offset = Offset(50f, 100f))

    assertEquals(Zoom(), zoomed.transformedBy(0.5f, Offset.Zero, size))
  }

  /** Breaks if a double tap does not zoom in, or does not go back to the whole image. */
  @Test
  fun aDoubleTapZoomsInThenOut() {
    assertEquals(Zoom(DOUBLE_TAP_ZOOM), Zoom().toggled())
    assertEquals(Zoom(), Zoom(3f, Offset(10f, 10f)).toggled())
  }
}
