// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.core.Dbm
import nl.pe1mew.thingsmapper.core.EpochNanos
import nl.pe1mew.thingsmapper.core.Eui
import nl.pe1mew.thingsmapper.core.Gateway
import nl.pe1mew.thingsmapper.core.InstallationId
import nl.pe1mew.thingsmapper.core.ProfileId
import nl.pe1mew.thingsmapper.core.Session
import nl.pe1mew.thingsmapper.core.SessionEnd
import nl.pe1mew.thingsmapper.core.SessionId
import nl.pe1mew.thingsmapper.data.db.Gateway as GatewayRow
import nl.pe1mew.thingsmapper.data.db.Session as SessionRow

internal fun Session.toRow() =
    SessionRow(
        id = id.value,
        profile_id = profileId?.value,
        profile_name = profileName,
        installation_id = installationId.value,
        platform = platform,
        app_version = appVersion,
        user_agent = userAgent,
        started_at = startedAt.value,
        ended_at = endedAt?.value,
        ended_by = endedBy?.name,
        imported = imported.toLong(),
        experiment = experimentName,
        flags = 0,
    )

internal fun SessionRow.toModel() =
    Session(
        id = SessionId(id),
        profileId = profile_id?.let(::ProfileId),
        profileName = profile_name,
        installationId = InstallationId(installation_id),
        platform = platform,
        appVersion = app_version,
        userAgent = user_agent,
        startedAt = EpochNanos(started_at),
        endedAt = ended_at?.let(::EpochNanos),
        endedBy = ended_by?.let(SessionEnd::valueOf),
        imported = imported != 0L,
        experimentName = experiment,
    )

internal fun Gateway.toRow() =
    GatewayRow(
        // Part of the key, where SQL would take every null for another one
        network_id = networkId.orEmpty(),
        gateway_id = gatewayId,
        eui = eui?.value,
        description = description,
        lat = location?.lat,
        lon = location?.lon,
        alt = location?.alt,
        accuracy = location?.accuracyM,
        location_source = location?.source,
        moved = moved.toLong(),
        first_seen = firstSeen.value,
        last_seen = lastSeen.value,
        receptions = receptions,
        best_level = bestLevel?.value,
    )

internal fun GatewayRow.toModel() =
    Gateway(
        networkId = network_id.ifEmpty { null },
        gatewayId = gateway_id,
        eui = eui?.let(Eui::parse),
        description = description,
        location = gatewayLocation(lat, lon)?.copy(alt = alt, accuracyM = accuracy, source = location_source),
        moved = moved != 0L,
        firstSeen = EpochNanos(first_seen),
        lastSeen = EpochNanos(last_seen),
        receptions = receptions,
        bestLevel = best_level?.let(::Dbm),
    )
