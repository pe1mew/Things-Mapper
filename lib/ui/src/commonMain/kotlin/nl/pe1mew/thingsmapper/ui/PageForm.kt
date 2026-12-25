// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import nl.pe1mew.thingsmapper.core.EndpointAuth
import nl.pe1mew.thingsmapper.core.EndpointInput
import nl.pe1mew.thingsmapper.core.EndpointProblem
import nl.pe1mew.thingsmapper.core.FixedPosition
import nl.pe1mew.thingsmapper.core.HttpHeader
import nl.pe1mew.thingsmapper.core.MappingSettings
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.ReceiverSettings
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.map.OwnMap
import nl.pe1mew.thingsmapper.map.OwnMapProblem
import nl.pe1mew.thingsmapper.ui.resources.subdomains

/** What is typed on a page of the settings. It stays in the memory of the app, like [ProfileForm]. */
internal sealed interface PageForm {
    /** Whether something would be lost. */
    val isChanged: Boolean
}

private fun TextFieldState.words(): String = text.toString().trim()

/** The fixed position and the name of the experiment. */
@Stable
internal class MappingForm(
    values: SettingValues,
) : PageForm {
    private val start = with(ReceiverSettings) { listOf(latitude, longitude, altitude).map { values[it].words() } }
    val latitude = TextFieldState(start[0])
    val longitude = TextFieldState(start[1])

    /** Above sea level. */
    val altitude = TextFieldState(start[2])
    val experiment = TextFieldState(values[MappingSettings.experimentName])

    /** The user has tapped *Fixed position* and not yet said which. */
    var isPlacing by mutableStateOf(false)

    private val texts get() = listOf(latitude, longitude, altitude).map { it.words() }

    /** Null while it is none. */
    val place: FixedPosition? by derivedStateOf {
        val lat = latitude.words().toNumber()
        val lon = longitude.words().toNumber()
        val height = altitude.words()
        val isPlace = lat != null && lon != null && FixedPosition.isValid(lat, lon)
        if (isPlace && (height.isEmpty() || height.toNumber() != null)) {
            FixedPosition(lat, lon, height.toNumber())
        } else {
            null
        }
    }

    override val isChanged: Boolean get() = texts != start

    fun moveTo(
        lat: Double,
        lon: Double,
    ) {
        latitude.fill(degrees(lat))
        longitude.fill(degrees(lon))
    }

    private companion object {
        fun Double?.words() = this?.toString().orEmpty()

        /** Also with the decimal comma of many countries. */
        fun String.toNumber(): Double? = replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }
    }
}

/** A header of the custom endpoint. */
@Stable
internal class HeaderRow(
    name: String = "",
    value: String = "",
) {
    val name = TextFieldState(name)
    val value = TextFieldState(value)
    val isEmpty: Boolean get() = name.words().isEmpty() && value.text.isEmpty()
}

/** The custom endpoint. Its parts are saved together, so that nothing goes to a new address with the old key. */
@Stable
internal class ServerForm(
    private val start: EndpointInput,
    private val formatAtStart: PayloadFormat,
) : PageForm {
    val url = TextFieldState(start.url.reveal())
    var auth by mutableStateOf(start.auth)
    val credentials = TextFieldState(start.credentials?.reveal().orEmpty())
    var format by mutableStateOf(formatAtStart)
    val headers = start.headers.map { HeaderRow(it.name, it.value.reveal()) }.toMutableStateList()

    val input: EndpointInput by derivedStateOf {
        EndpointInput(
            url = Secret(url.words()),
            auth = auth,
            credentials = Secret(credentials.text.toString()).takeIf { auth != EndpointAuth.NONE },
            headers =
                headers.filterNot { it.isEmpty }.map {
                    HttpHeader(it.name.words(), Secret(it.value.text.toString()))
                },
            // What the user has accepted counts for that address only
            insecureAcknowledged = start.insecureAcknowledged && url.words() == start.url.reveal(),
        )
    }

    override val isChanged: Boolean get() = input != start || format != formatAtStart

    val canSave: Boolean get() = isChanged && (input.problems() - EndpointProblem.NOT_ENCRYPTED).isEmpty()
}

/** The map of the user's own choice. */
@Stable
internal class OwnMapForm(
    private val start: OwnMap?,
) : PageForm {
    val address = TextFieldState(start?.address?.reveal().orEmpty())
    val attribution = TextFieldState(start?.attribution.orEmpty())
    val lowest = TextFieldState("${start?.zooms?.first ?: 0}")
    val highest = TextFieldState("${start?.zooms?.last ?: OwnMap.USUAL_MAX_ZOOM}")
    val subdomains = TextFieldState(start?.subdomains?.joinToString(",") ?: "a,b,c")

    /** Whoever owns the map allows this use of it (REQ-F-069). */
    var hasAccepted by mutableStateOf(start != null)

    val usesSubdomains: Boolean get() = "{s}" in address.text

    val map: OwnMap by derivedStateOf {
        val text = address.words()
        val names = subdomains.words().split(',').map { it.trim() }
        OwnMap(
            address = Secret(text),
            attribution = attribution.words(),
            zooms = (lowest.words().toIntOrNull() ?: -1)..(highest.words().toIntOrNull() ?: -1),
            subdomains = if (usesSubdomains) names.filter { it.isNotEmpty() } else emptyList(),
            acceptsHttp = start?.acceptsHttp == true && text == start.address.reveal(),
        )
    }

    private val first = map

    override val isChanged: Boolean get() = map != first

    val canSave: Boolean
        get() = hasAccepted && (map.problems() - OwnMapProblem.NOT_ENCRYPTED).isEmpty()
}
