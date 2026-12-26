// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.map.OwnMapProblem
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.base_map
import nl.pe1mew.thingsmapper.ui.resources.clear
import nl.pe1mew.thingsmapper.ui.resources.follow_rotation
import nl.pe1mew.thingsmapper.ui.resources.follow_rotation_help
import nl.pe1mew.thingsmapper.ui.resources.highest_zoom
import nl.pe1mew.thingsmapper.ui.resources.layer_gateways
import nl.pe1mew.thingsmapper.ui.resources.layer_legend
import nl.pe1mew.thingsmapper.ui.resources.layer_lines
import nl.pe1mew.thingsmapper.ui.resources.layer_points
import nl.pe1mew.thingsmapper.ui.resources.layer_track
import nl.pe1mew.thingsmapper.ui.resources.layer_track_help
import nl.pe1mew.thingsmapper.ui.resources.lowest_zoom
import nl.pe1mew.thingsmapper.ui.resources.map_cache
import nl.pe1mew.thingsmapper.ui.resources.map_cache_empty
import nl.pe1mew.thingsmapper.ui.resources.map_cache_little
import nl.pe1mew.thingsmapper.ui.resources.map_cache_size
import nl.pe1mew.thingsmapper.ui.resources.megabytes
import nl.pe1mew.thingsmapper.ui.resources.on_the_map
import nl.pe1mew.thingsmapper.ui.resources.own_map_address
import nl.pe1mew.thingsmapper.ui.resources.own_map_address_help
import nl.pe1mew.thingsmapper.ui.resources.own_map_credit
import nl.pe1mew.thingsmapper.ui.resources.own_map_credit_help
import nl.pe1mew.thingsmapper.ui.resources.own_map_none
import nl.pe1mew.thingsmapper.ui.resources.own_map_set
import nl.pe1mew.thingsmapper.ui.resources.own_map_source
import nl.pe1mew.thingsmapper.ui.resources.own_map_terms
import nl.pe1mew.thingsmapper.ui.resources.own_map_terms_help
import nl.pe1mew.thingsmapper.ui.resources.own_map_text
import nl.pe1mew.thingsmapper.ui.resources.problem_address
import nl.pe1mew.thingsmapper.ui.resources.problem_places
import nl.pe1mew.thingsmapper.ui.resources.problem_zooms
import nl.pe1mew.thingsmapper.ui.resources.same_as_layers
import nl.pe1mew.thingsmapper.ui.resources.save
import nl.pe1mew.thingsmapper.ui.resources.subdomains
import nl.pe1mew.thingsmapper.ui.resources.subdomains_help
import org.jetbrains.compose.resources.stringResource

/** The choices of the sheet *Map layers* again, with the source of the user's own map and the room for tiles. */
@Composable
internal fun MapPage(parts: SettingsParts) =
    SettingsPageOf(parts) {
        val values = parts.values
        val ownMap = { parts.on(SettingsEvent.Open(SettingsPage.OWN_MAP)) }
        GroupTitle(stringResource(Res.string.base_map))
        BaseMapRow(values[MapSettings.baseMap]) { chosen ->
            if (chosen == BaseMap.OWN && values[MapSettings.own].isEmpty()) {
                ownMap()
            } else {
                parts.on(SettingsEvent.Change(MapSettings.baseMap, chosen))
            }
        }
        if (values.isShown(MapSettings.own)) {
            val state = if (values[MapSettings.own].isEmpty()) Res.string.own_map_none else Res.string.own_map_set
            PageRow(stringResource(Res.string.own_map_source), stringResource(state), onClick = ownMap)
        }
        GroupTitle(stringResource(Res.string.on_the_map))
        Note(stringResource(Res.string.same_as_layers))
        with(MapSettings) {
            FlagRow(parts, points, stringResource(Res.string.layer_points))
            FlagRow(parts, lines, stringResource(Res.string.layer_lines))
            FlagRow(parts, track, stringResource(Res.string.layer_track), stringResource(Res.string.layer_track_help))
            FlagRow(parts, gateways, stringResource(Res.string.layer_gateways))
            FlagRow(parts, legend, stringResource(Res.string.layer_legend))
        }
        if (LocalIsPhone.current) {
            val help = stringResource(Res.string.follow_rotation_help)
            FlagRow(parts, MapSettings.turns, stringResource(Res.string.follow_rotation), help)
        }
        Cache(parts)
    }

@Composable
private fun Cache(parts: SettingsParts) {
    GroupTitle(stringResource(Res.string.map_cache))
    val unit = { size: Int -> phrase(Res.string.megabytes, phrase(size)) }
    val usual = parts.facts.usualCache
    val sizes = listOf(0 to unit(usual)) + (cacheSizes - usual).map { it to unit(it) }
    val most = stringResource(Res.string.map_cache_size)
    NumberRow(parts, MapSettings.cacheSize, most, sizes, unit)
    val bytes = parts.facts.tiles ?: return
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text(megabytes(bytes).text(), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        if (bytes > 0) Link(stringResource(Res.string.clear)) { parts.on(SettingsEvent.ClearTiles) }
    }
}

private fun megabytes(bytes: Long): Phrase =
    when (bytes) {
        0L -> phrase(Res.string.map_cache_empty)
        in 1L..<MB -> phrase(Res.string.map_cache_little)
        else -> phrase(Res.string.megabytes, phrase((bytes / MB).toInt()))
    }

/** The address of a map on the web and what its owner asks for (FDS-8.2). It names no service (REQ-C-013). */
@Composable
internal fun OwnMapPage(
    parts: SettingsParts,
    form: OwnMapForm,
) {
    val foot: @Composable ColumnScope.() -> Unit = {
        PageButtons {
            PageButton(stringResource(Res.string.save), isMain = true, form.canSave) { parts.on(SettingsEvent.Save) }
        }
    }
    val problems = form.map.problems()
    SettingsPageOf(parts, foot) {
        Note(stringResource(Res.string.own_map_text))
        val wrong =
            when {
                form.address.text.isBlank() -> null
                OwnMapProblem.ADDRESS in problems -> Res.string.problem_address
                OwnMapProblem.PLACES in problems -> Res.string.problem_places
                else -> null
            }
        CheckedSecret(form.address, stringResource(Res.string.own_map_address), wrong, Res.string.own_map_address_help)
        if (form.usesSubdomains) {
            val help = stringResource(Res.string.subdomains_help)
            val look = FieldLook(help, OwnMapProblem.SUBDOMAINS in problems)
            PlainField(form.subdomains, stringResource(Res.string.subdomains), look = look)
        }
        val credit = FieldLook(stringResource(Res.string.own_map_credit_help), keyboard = KeyboardOptions.Default)
        PlainField(form.attribution, stringResource(Res.string.own_map_credit), look = credit)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            val isWrong = OwnMapProblem.ZOOMS in problems
            val help = stringResource(Res.string.problem_zooms).takeIf { isWrong }
            val look = FieldLook(help, isWrong, KeyboardOptions(keyboardType = KeyboardType.Number))
            PlainField(form.lowest, stringResource(Res.string.lowest_zoom), Modifier.weight(1f), look)
            PlainField(form.highest, stringResource(Res.string.highest_zoom), Modifier.weight(1f), look)
        }
        val terms = stringResource(Res.string.own_map_terms)
        SwitchRow(terms, stringResource(Res.string.own_map_terms_help), form.hasAccepted) { form.hasAccepted = it }
    }
}

private const val MB = 1_000_000L

/** In MB. */
private val cacheSizes = listOf(100, 200, 500, 1000, 2000)
