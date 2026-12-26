// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

import android.annotation.TargetApi
import android.content.Context
import android.location.Location
import android.location.altitude.AltitudeConverter
import android.os.Build
import java.io.IOException

/** The height above sea level, which a phone does not give by itself (document 13 §5). */
internal class PhoneHeight(
    context: Context,
) {
    private var separation: Double? = null
    private val ofAndroid =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) HeightOfAndroid(context) else null

    /** Every [sentence] of the receiver. */
    fun read(sentence: String) {
        geoidalSeparation(sentence)?.let { separation = it }
    }

    /** Null when it cannot be told. Android may read a file for it. */
    fun of(location: Location): Double? =
        when {
            !location.hasAltitude() -> null
            ofAndroid != null -> ofAndroid.of(location)
            else -> separation?.let { location.altitude - it }
        }
}

/**
 * From Android 14 on. A class of its own: a field of a type that an older phone does not have stops the app there
 * once R8 has merged the class that holds it with another one, because it then looks at the type before the version.
 */
@TargetApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
private class HeightOfAndroid(
    private val context: Context,
) {
    private val converter = AltitudeConverter()

    fun of(location: Location): Double? =
        try {
            converter.addMslAltitudeToLocation(context, location)
            location.mslAltitudeMeters.takeIf { location.hasMslAltitude() }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            // A place or a height that is none
            null
        }
}
