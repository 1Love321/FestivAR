// Co-authored-by: Claude Fable 5.2 <noreply@anthropic.com>
// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.map.geometry

import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MapGeometryTest {

  private val lausanne = GeoPosition(46.5191, 6.5668)
  private val millimetre = 1e-3

  private fun at(x: Double, y: Double) = LocalPosition(x, y)

  private fun assertPosition(expected: LocalPosition, actual: LocalPosition, delta: Double = 1e-9) {
    assertEquals(expected.x, actual.x, delta)
    assertEquals(expected.y, actual.y, delta)
  }

  // ---------------------------------------------------------------------------------------------
  // toLocal
  // ---------------------------------------------------------------------------------------------

  /** Breaks if the origin is not the zero of the local coordinates. */
  @Test
  fun theOriginIsAtZero() {
    assertPosition(at(0.0, 0.0), toLocal(lausanne, lausanne))
  }

  /** Breaks if y points south, or latitude and longitude are swapped. */
  @Test
  fun northIsPositiveYAndEastIsPositiveX() {
    val north = toLocal(lausanne, GeoPosition(lausanne.latitude + 0.001, lausanne.longitude))
    val east = toLocal(lausanne, GeoPosition(lausanne.latitude, lausanne.longitude + 0.001))

    assertEquals(0.0, north.x, millimetre)
    assertTrue(north.y > 0)
    assertTrue(east.x > 0)
    assertEquals(0.0, east.y, millimetre)
  }

  /**
   * Breaks if the cosine of the latitude is dropped, or degrees are taken for radians: a thousandth
   * of a degree is 111.19 m of latitude anywhere, and 76.52 m of longitude at Lausanne.
   */
  @Test
  fun aThousandthOfADegreeHasTheRightLength() {
    val north = toLocal(lausanne, GeoPosition(lausanne.latitude + 0.001, lausanne.longitude))
    val east = toLocal(lausanne, GeoPosition(lausanne.latitude, lausanne.longitude + 0.001))

    assertEquals(111.19, north.y, 0.01)
    assertEquals(76.52, east.x, 0.01)
  }

  /**
   * Breaks if the longitudes are not subtracted the short way round: 100 m east of 179.9995 is on
   * the other side of the antimeridian.
   */
  @Test
  fun aSiteAcrossTheAntimeridianIsConverted() {
    val origin = GeoPosition(0.0, 179.9995)

    val east = GeoPosition(0.0, -179.999600678)

    assertPosition(at(100.0, 0.0), toLocal(origin, east), delta = 1e-3)
    assertPosition(at(-100.0, 0.0), toLocal(east, origin), delta = 1e-3)
  }

  // ---------------------------------------------------------------------------------------------
  // rotateClockwise
  // ---------------------------------------------------------------------------------------------

  /** Breaks if a quarter turn does not bring the north to the east and the east to the south. */
  @Test
  fun aQuarterTurnBringsTheNorthToTheEast() {
    assertPosition(at(5.0, 0.0), rotateClockwise(at(0.0, 5.0), 90.0))
    assertPosition(at(0.0, -5.0), rotateClockwise(at(5.0, 0.0), 90.0))
  }

  /** Breaks if the turn goes counter-clockwise: a negative angle is the one that does. */
  @Test
  fun aNegativeAngleTurnsTheOtherWay() {
    assertPosition(at(-5.0, 0.0), rotateClockwise(at(0.0, 5.0), -90.0))
    assertPosition(at(3.0, 4.0), rotateClockwise(rotateClockwise(at(3.0, 4.0), 37.0), -37.0))
  }

  /** Breaks if an angle beyond a full turn is not the same turn as the angle within it. */
  @Test
  fun anAngleBeyondAFullTurnIsTheSameTurn() {
    val within = rotateClockwise(at(2.0, 6.0), 80.0)

    assertPosition(within, rotateClockwise(at(2.0, 6.0), 440.0))
    assertPosition(within, rotateClockwise(at(2.0, 6.0), -280.0))
  }

  /** Breaks if a turn moves the origin, or changes the distance of a point to it. */
  @Test
  fun aTurnKeepsTheOriginAndTheDistanceToIt() {
    assertPosition(at(0.0, 0.0), rotateClockwise(at(0.0, 0.0), 123.0))
    val turned = rotateClockwise(at(3.0, 4.0), 123.0)
    assertEquals(5.0, hypot(turned.x, turned.y), 1e-9)
  }

  /** Breaks if a turn by an angle that is not a number gives a position instead of an error. */
  @Test
  fun aTurnByAnAngleThatIsNotFiniteIsRefused() {
    for (angle in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
      val exception =
          assertThrows(IllegalArgumentException::class.java) {
            rotateClockwise(at(1.0, 2.0), angle)
          }
      assertEquals("The angle must be finite.", exception.message)
    }
  }

  // ---------------------------------------------------------------------------------------------
  // normalizeDegrees
  // ---------------------------------------------------------------------------------------------

  /** Breaks if a negative angle stays negative, or a full turn is not brought back to 0. */
  @Test
  fun degreesAreBroughtBackWithinOneTurn() {
    assertEquals(0.0, normalizeDegrees(0.0), 0.0)
    assertEquals(0.0, normalizeDegrees(360.0), 0.0)
    assertEquals(90.0, normalizeDegrees(450.0), 0.0)
    assertEquals(270.0, normalizeDegrees(-90.0), 0.0)
    assertEquals(359.5, normalizeDegrees(-720.5), 1e-9)
  }

  /** Breaks if an angle that is not a number is passed on as NaN instead of being refused. */
  @Test
  fun anAngleThatIsNotFiniteIsRefused() {
    for (angle in listOf(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY)) {
      val exception = assertThrows(IllegalArgumentException::class.java) { normalizeDegrees(angle) }
      assertEquals("The angle must be finite.", exception.message)
    }
  }
}
