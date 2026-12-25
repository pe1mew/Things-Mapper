// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Where [app] is, or else was last (FDS-12.3): the difference of a drive is only minutes of the sun. */
private class LastPlace(
    private val app: Mapper,
) {
    private var stored: Place? = null

    suspend fun get(): Place? =
        when (val state = app.position.state.value) {
            is PositionState.Current -> Place(state.fix.lat, state.fix.lon)
            is PositionState.Stale -> Place(state.fix.lat, state.fix.lon)
            is PositionState.NoSource, PositionState.Searching -> ofMeasurement()
        }

    /** The store is asked only as long as nothing is known. */
    private suspend fun ofMeasurement(): Place? {
        val packet = app.last.value?.measurement
        val newest = packet?.position?.let { Place(it.lat, it.lon) }
        val measurements = app.stores.session.measurements
        stored = newest ?: stored ?: measurements.newestPlace()
        return stored
    }
}

/** The sun at the place of [app], on the time scale of its fixes. */
public fun sunThemeOf(app: Mapper): SunTheme = SunTheme(app.settings, LastPlace(app)::get) { app.position.now() }
