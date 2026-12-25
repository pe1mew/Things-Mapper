// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.chirpstack

import nl.pe1mew.thingsmapper.core.DetailLevel
import nl.pe1mew.thingsmapper.core.Eui
import nl.pe1mew.thingsmapper.core.FieldProblem
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.ProfileFieldRule
import nl.pe1mew.thingsmapper.core.ProfileFieldSpec

private val uuid = Regex("[0-9a-fA-F]{8}(?:-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}")

/** The form of a ChirpStack v4 profile (FDS-1.3). */
public val chirpStackV4Fields: ProfileFieldSpec =
    ProfileFieldSpec(
        type = NetworkServerType.CHIRPSTACK_V4,
        fields =
            listOf(
                ProfileFieldRule(
                    ProfileField.HOST,
                    DetailLevel.BASIC,
                    required = true,
                    check = ProfileFieldSpec::checkHost,
                ),
                ProfileFieldRule(ProfileField.TLS, DetailLevel.BASIC, default = "true"),
                ProfileFieldRule(
                    ProfileField.PORT,
                    DetailLevel.BASIC,
                    default = ProfileFieldSpec.MQTT_TLS_PORT.toString(),
                    check = ProfileFieldSpec::checkPort,
                ),
                ProfileFieldRule(ProfileField.CA_CERTIFICATE, DetailLevel.ALL),
                ProfileFieldRule(ProfileField.USERNAME, DetailLevel.ALL),
                ProfileFieldRule(ProfileField.SECRET, DetailLevel.BASIC),
                ProfileFieldRule(ProfileField.APPLICATION_ID, DetailLevel.BASIC, required = true) {
                    FieldProblem.UUID_FORMAT.takeUnless { _ -> uuid.matches(it) }
                },
                ProfileFieldRule(ProfileField.DEVICE_IDS, DetailLevel.BASIC) {
                    FieldProblem.EUI_FORMAT.takeIf { _ -> Eui.parse(it) == null }
                },
                ProfileFieldRule(ProfileField.NETWORK_NAME, DetailLevel.BASIC),
                ProfileFieldRule(ProfileField.TOPIC_PREFIX, DetailLevel.ALL),
                ProfileFieldRule(ProfileField.TOPIC_OVERRIDE, DetailLevel.ALL),
            ),
    )
