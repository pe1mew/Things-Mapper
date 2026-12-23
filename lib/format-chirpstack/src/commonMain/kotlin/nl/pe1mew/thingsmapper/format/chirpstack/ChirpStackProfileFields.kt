// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.chirpstack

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
                ProfileFieldRule(ProfileField.HOST, required = true, check = ProfileFieldSpec::checkHost),
                ProfileFieldRule(ProfileField.TLS, default = "true"),
                ProfileFieldRule(ProfileField.PORT, default = ProfileFieldSpec.MQTT_TLS_PORT.toString()),
                ProfileFieldRule(ProfileField.CA_CERTIFICATE),
                ProfileFieldRule(ProfileField.USERNAME),
                ProfileFieldRule(ProfileField.SECRET),
                ProfileFieldRule(ProfileField.APPLICATION_ID, required = true) {
                    FieldProblem.UUID_FORMAT.takeUnless { _ -> uuid.matches(it) }
                },
                ProfileFieldRule(ProfileField.DEVICE_IDS) {
                    FieldProblem.EUI_FORMAT.takeIf { _ -> Eui.parse(it) == null }
                },
                ProfileFieldRule(ProfileField.NETWORK_NAME),
                ProfileFieldRule(ProfileField.TOPIC_PREFIX),
                ProfileFieldRule(ProfileField.TOPIC_OVERRIDE),
            ),
    )
