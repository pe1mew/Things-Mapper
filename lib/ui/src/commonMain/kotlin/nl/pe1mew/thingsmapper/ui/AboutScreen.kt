// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import nl.pe1mew.thingsmapper.core.AppInfo
import nl.pe1mew.thingsmapper.core.Mapper
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.approximate
import nl.pe1mew.thingsmapper.ui.resources.free_software
import nl.pe1mew.thingsmapper.ui.resources.free_software_text
import nl.pe1mew.thingsmapper.ui.resources.libraries
import nl.pe1mew.thingsmapper.ui.resources.libraries_help
import nl.pe1mew.thingsmapper.ui.resources.libraries_text
import nl.pe1mew.thingsmapper.ui.resources.licence_apache
import nl.pe1mew.thingsmapper.ui.resources.licence_bsd_2
import nl.pe1mew.thingsmapper.ui.resources.licence_bsd_3
import nl.pe1mew.thingsmapper.ui.resources.licence_gpl
import nl.pe1mew.thingsmapper.ui.resources.licence_mit
import nl.pe1mew.thingsmapper.ui.resources.licence_mit_0
import nl.pe1mew.thingsmapper.ui.resources.origin
import nl.pe1mew.thingsmapper.ui.resources.play_services
import nl.pe1mew.thingsmapper.ui.resources.privacy
import nl.pe1mew.thingsmapper.ui.resources.privacy_approximate_text
import nl.pe1mew.thingsmapper.ui.resources.privacy_google_text
import nl.pe1mew.thingsmapper.ui.resources.privacy_help
import nl.pe1mew.thingsmapper.ui.resources.privacy_kept
import nl.pe1mew.thingsmapper.ui.resources.privacy_kept_text
import nl.pe1mew.thingsmapper.ui.resources.privacy_map
import nl.pe1mew.thingsmapper.ui.resources.privacy_map_text
import nl.pe1mew.thingsmapper.ui.resources.privacy_network
import nl.pe1mew.thingsmapper.ui.resources.privacy_network_text
import nl.pe1mew.thingsmapper.ui.resources.privacy_nothing_else
import nl.pe1mew.thingsmapper.ui.resources.privacy_nothing_else_text
import nl.pe1mew.thingsmapper.ui.resources.privacy_own
import nl.pe1mew.thingsmapper.ui.resources.privacy_own_text
import nl.pe1mew.thingsmapper.ui.resources.privacy_public_text
import nl.pe1mew.thingsmapper.ui.resources.public_map
import nl.pe1mew.thingsmapper.ui.resources.read_licence
import nl.pe1mew.thingsmapper.ui.resources.report_problem
import nl.pe1mew.thingsmapper.ui.resources.report_problem_help
import nl.pe1mew.thingsmapper.ui.resources.screen_about
import nl.pe1mew.thingsmapper.ui.resources.source_code
import nl.pe1mew.thingsmapper.ui.resources.version
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** SCR-11 and the pages behind it, which all read without a connection. */
internal enum class AboutPage(
    val title: StringResource,
    val parent: AboutPage? = null,
    /** The SPDX identifier of the licence that it shows. */
    val licence: String? = null,
) {
    MAIN(Res.string.screen_about),
    PRIVACY(Res.string.privacy, MAIN),
    LIBRARIES(Res.string.libraries, MAIN),
    GPL_3(Res.string.licence_gpl, MAIN, "GPL-3.0-only"), // no text
    APACHE_2(Res.string.licence_apache, LIBRARIES, "Apache-2.0"), // no text
    MIT(Res.string.licence_mit, LIBRARIES, "MIT"), // no text
    MIT_0(Res.string.licence_mit_0, LIBRARIES, "MIT-0"), // no text
    BSD_2(Res.string.licence_bsd_2, LIBRARIES, "BSD-2-Clause"), // no text
    BSD_3(Res.string.licence_bsd_3, LIBRARIES, "BSD-3-Clause"), // no text
}

@Immutable
internal class AboutParts(
    val app: AppInfo,
    val facts: SettingsFacts,
    val place: ScreenPlace,
    /** Null where there is no place to save a report. */
    val onReport: (() -> Unit)?,
) {
    val isKiosk: Boolean get() = place.layout == AppLayout.KIOSK
}

@Composable
internal fun AboutScreen(
    parts: AboutParts,
    first: AboutPage = AboutPage.MAIN,
) {
    var page by rememberSaveable { mutableStateOf(first) }
    val back = { page.parent?.let { page = it } ?: parts.place.onOpen(Screen.SETTINGS) }
    BackCloses(true, back)
    val title = stringResource(page.title)
    val room = parts.place.room
    val licence = page.licence
    when {
        licence != null -> {
            LicencePage(title, licence, room, back)
        }

        page == AboutPage.PRIVACY -> {
            PrivacyPage(title, parts, back)
        }

        page == AboutPage.LIBRARIES -> {
            LibrariesPage(title, parts, back) { page = it }
        }

        else -> {
            // The frame of the kiosk has the title already
            Page(title.takeUnless { parts.isKiosk }, room, back.takeUnless { parts.isKiosk }) {
                MainPage(parts) { page = it }
            }
        }
    }
}

@Composable
private fun MainPage(
    parts: AboutParts,
    onOpen: (AboutPage) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        AppIcon(Modifier.size(64.dp).clip(RoundedCornerShape(14.dp)))
        Column {
            Text("Things Mapper", style = MaterialTheme.typography.titleLarge) // no text
            Note(stringResource(Res.string.version, parts.app.version))
        }
    }
    Installation(parts.facts.installation, canCopy = !parts.isKiosk)
    HorizontalDivider(color = LocalColours.current.outline)
    PageRow(stringResource(Res.string.privacy), stringResource(Res.string.privacy_help)) { onOpen(AboutPage.PRIVACY) }
    parts.onReport?.let {
        PageRow(stringResource(Res.string.report_problem), stringResource(Res.string.report_problem_help), onClick = it)
    }
    OutsideRow(stringResource(Res.string.source_code), SOURCE_CODE, parts.isKiosk)
    PageRow(stringResource(Res.string.libraries), stringResource(Res.string.libraries_help)) {
        onOpen(AboutPage.LIBRARIES)
    }
    HorizontalDivider(color = LocalColours.current.outline)
    // These stand here and not behind a row: the licence asks for it (GPLv3, section 5 d)
    Text(stringResource(Res.string.free_software), style = MaterialTheme.typography.titleSmall)
    Text(stringResource(Res.string.free_software_text), style = MaterialTheme.typography.bodyMedium)
    Text(stringResource(Res.string.origin), style = MaterialTheme.typography.bodyMedium)
    Link(stringResource(Res.string.read_licence)) { onOpen(AboutPage.GPL_3) }
}

/** Opens in the browser; without one, as on the kiosk, a phone can take the address over from the screen. */
@Composable
private fun OutsideRow(
    title: String,
    address: String,
    isKiosk: Boolean,
) {
    val browser = LocalUriHandler.current
    var isShown by remember { mutableStateOf(false) }
    PageRow(title, address.substringAfter("://"), end = Symbol.OUTSIDE) {
        // Whatever the system has to say about it, the address itself helps
        isShown = isKiosk || runCatching { browser.openUri(address) }.isFailure
    }
    if (!isShown) return
    Sheet(title, { isShown = false }) {
        Text(address, style = MaterialTheme.typography.bodyLarge)
        val code = remember(address) { qrCode(address) }
        code?.let { QrPicture(it, address, Modifier.size(CODE).align(Alignment.CenterHorizontally)) }
    }
}

@Composable
private fun PrivacyPage(
    title: String,
    parts: AboutParts,
    onBack: () -> Unit,
) = Page(title, parts.place.room, onBack) { PrivacyText(parts.facts) }

/** What it says depends on the targets and the sources of this build. */
@Composable
internal fun PrivacyText(facts: SettingsFacts) {
    val sections =
        listOfNotNull(
            Res.string.privacy_kept to Res.string.privacy_kept_text,
            Res.string.privacy_network to Res.string.privacy_network_text,
            (Res.string.public_map to Res.string.privacy_public_text)
                .takeIf { TargetId.TTNMAPPER in facts.targets },
            (Res.string.privacy_own to Res.string.privacy_own_text).takeIf { TargetId.CUSTOM in facts.targets },
            Res.string.privacy_map to Res.string.privacy_map_text,
            (Res.string.play_services to Res.string.privacy_google_text).takeIf {
                PositionLabel.FUSED in facts.sources.values
            },
            (Res.string.approximate to Res.string.privacy_approximate_text).takeIf { facts.canApproximate },
            Res.string.privacy_nothing_else to Res.string.privacy_nothing_else_text,
        )
    for ((name, text) in sections) {
        GroupTitle(stringResource(name))
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun LibrariesPage(
    title: String,
    parts: AboutParts,
    onBack: () -> Unit,
    onOpen: (AboutPage) -> Unit,
) {
    val libraries by produceState(emptyList<Library>()) {
        val hasPlay = PositionLabel.FUSED in parts.facts.sources.values
        value = Library.read(readFile("libraries.txt")).filter { it.isOn(parts.app.platform, hasPlay) } // no text
    }
    LongPage(title, parts.place.room, onBack) {
        item { Note(stringResource(Res.string.libraries_text)) }
        items(libraries) { library ->
            val words = "${library.holder}\n${library.licence}"
            val page = library.page
            if (page == null) {
                Column(Modifier.padding(vertical = 6.dp)) {
                    Text(library.name, style = MaterialTheme.typography.bodyLarge)
                    Note(words)
                }
            } else {
                PageRow(library.name, words) { onOpen(page) }
            }
        }
    }
}

/** The text of a [licence] as its makers wrote it, so in English; of the app itself with its additional permission. */
@Composable
private fun LicencePage(
    title: String,
    licence: String,
    room: PaddingValues,
    onBack: () -> Unit,
) {
    val isOwn = licence == AboutPage.GPL_3.licence
    val text by produceState(emptyList<String>(), licence) {
        // The makers of the app allow more than its licence does
        val names = listOfNotNull("additional-permission".takeIf { isOwn }, licence) // no text
        value = names.flatMap { paragraphs(readFile("licences/$it.txt")) } // no text
    }
    LongPage(title, room, onBack) {
        items(text) { Text(it, style = MaterialTheme.typography.bodyMedium) }
    }
}

private const val SOURCE_CODE = "https://github.com/pe1mew/Things-Mapper" // no text
private val CODE = 240.dp
