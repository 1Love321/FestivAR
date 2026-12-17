// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.ar

import com.android.festivar.model.map.geometry.normalizeDegrees

/**
 * How far each new compass sample moves the smoothed heading, as a share of the turn between them.
 * A smaller value gives a steadier heading that follows a real turn more slowly; a larger value
 * follows a turn faster but lets more of the sensor's jitter through. 1 turns the smoothing off.
 */
const val DEFAULT_HEADING_WEIGHT = 0.15

/** Half a turn, in degrees. */
private const val HALF_TURN_DEGREES = 180.0

/** A full turn, in degrees. */
private const val FULL_TURN_DEGREES = 360.0

/**
 * Measures the turn between two headings, the short way round: from 350 to 10 is 20, from 10 to 350
 * is -20.
 *
 * @param from The heading the turn starts at, any finite number of degrees.
 * @param to The heading the turn ends at, any finite number of degrees.
 * @return The turn in degrees, within -180 (excluded) and 180 (included). A positive turn is
 *   clockwise, as on a compass.
 * @throws IllegalArgumentException If the difference of the headings is not finite.
 */
fun headingDifference(from: Double, to: Double): Double {
  val clockwise = normalizeDegrees(to - from)
  return if (clockwise > HALF_TURN_DEGREES) clockwise - FULL_TURN_DEGREES else clockwise
}

/**
 * Moves the smoothed heading of the compass towards a new sample, the short way round: a low pass
 * filter. Smoothing 350 towards 10 passes through north, never through 180.
 *
 * @param previous The smoothed heading so far, in degrees, or `null` when there is none.
 * @param sample The new heading of the compass, in degrees.
 * @param weight The share of the turn between them to make, above 0 and at most 1.
 * @return The new smoothed heading, within 0 (included) and 360 (excluded): [sample] itself without
 *   a [previous] one.
 * @throws IllegalArgumentException If [weight] is out of its range, or if a heading is not finite.
 */
fun smoothHeading(previous: Double?, sample: Double, weight: Double): Double {
  require(weight > 0.0 && weight <= 1.0) { "The weight must be above 0 and at most 1." }
  if (previous == null) return normalizeDegrees(sample)
  return normalizeDegrees(previous + weight * headingDifference(previous, sample))
}
