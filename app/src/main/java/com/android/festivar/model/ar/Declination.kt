// Co-authored-by: Claude Opus 5.5 <noreply@anthropic.com>
package com.android.festivar.model.ar

import android.hardware.GeomagneticField
import com.android.festivar.model.map.geometry.GeoPosition

/** The altitude the declination is computed at, sea level, in metres. */
private const val SEA_LEVEL_ALTITUDE_METERS = 0f

/**
 * Computes the magnetic declination of a place today, at sea level: how far magnetic north lies
 * from true north there. A compass heading plus this value is a heading from true north.
 *
 * @param position The place, on Earth.
 * @return The declination in degrees, positive when magnetic north lies east of true north.
 */
internal fun magneticDeclinationDegrees(position: GeoPosition): Double =
    GeomagneticField(
            position.latitude.toFloat(),
            position.longitude.toFloat(),
            SEA_LEVEL_ALTITUDE_METERS,
            System.currentTimeMillis(),
        )
        .declination
        .toDouble()
