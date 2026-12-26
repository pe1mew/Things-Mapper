// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import nl.pe1mew.thingsmapper.core.FieldProblem
import nl.pe1mew.thingsmapper.core.KeyAnswer
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.NetworkServerType
import nl.pe1mew.thingsmapper.core.NoPositionReason
import nl.pe1mew.thingsmapper.core.NodePosition
import nl.pe1mew.thingsmapper.core.ParseError
import nl.pe1mew.thingsmapper.core.ParseResult
import nl.pe1mew.thingsmapper.core.Profile
import nl.pe1mew.thingsmapper.core.ProfileField
import nl.pe1mew.thingsmapper.core.TransportProblem
import nl.pe1mew.thingsmapper.ui.resources.Res
import nl.pe1mew.thingsmapper.ui.resources.badge_chirpstack
import nl.pe1mew.thingsmapper.ui.resources.badge_chirpstack_proxy
import nl.pe1mew.thingsmapper.ui.resources.badge_tts
import nl.pe1mew.thingsmapper.ui.resources.badge_tts_proxy
import nl.pe1mew.thingsmapper.ui.resources.field_application
import nl.pe1mew.thingsmapper.ui.resources.field_ca
import nl.pe1mew.thingsmapper.ui.resources.field_host
import nl.pe1mew.thingsmapper.ui.resources.field_key
import nl.pe1mew.thingsmapper.ui.resources.field_network_name
import nl.pe1mew.thingsmapper.ui.resources.field_nodes
import nl.pe1mew.thingsmapper.ui.resources.field_password
import nl.pe1mew.thingsmapper.ui.resources.field_port
import nl.pe1mew.thingsmapper.ui.resources.field_tenant
import nl.pe1mew.thingsmapper.ui.resources.field_tls
import nl.pe1mew.thingsmapper.ui.resources.field_topic
import nl.pe1mew.thingsmapper.ui.resources.field_topic_prefix
import nl.pe1mew.thingsmapper.ui.resources.field_username
import nl.pe1mew.thingsmapper.ui.resources.key_asking
import nl.pe1mew.thingsmapper.ui.resources.key_does_not_read
import nl.pe1mew.thingsmapper.ui.resources.key_expired
import nl.pe1mew.thingsmapper.ui.resources.key_no_answer
import nl.pe1mew.thingsmapper.ui.resources.key_other_owner
import nl.pe1mew.thingsmapper.ui.resources.key_reads
import nl.pe1mew.thingsmapper.ui.resources.key_unknown
import nl.pe1mew.thingsmapper.ui.resources.nodes_all
import nl.pe1mew.thingsmapper.ui.resources.nodes_many
import nl.pe1mew.thingsmapper.ui.resources.nodes_none
import nl.pe1mew.thingsmapper.ui.resources.nodes_one
import nl.pe1mew.thingsmapper.ui.resources.offer_chirpstack
import nl.pe1mew.thingsmapper.ui.resources.offer_chirpstack_help
import nl.pe1mew.thingsmapper.ui.resources.offer_tts
import nl.pe1mew.thingsmapper.ui.resources.offer_tts_help
import nl.pe1mew.thingsmapper.ui.resources.position_last
import nl.pe1mew.thingsmapper.ui.resources.position_no_fields
import nl.pe1mew.thingsmapper.ui.resources.position_no_fix
import nl.pe1mew.thingsmapper.ui.resources.position_not_decoded
import nl.pe1mew.thingsmapper.ui.resources.position_satellites
import nl.pe1mew.thingsmapper.ui.resources.problem_eui
import nl.pe1mew.thingsmapper.ui.resources.problem_host
import nl.pe1mew.thingsmapper.ui.resources.problem_id
import nl.pe1mew.thingsmapper.ui.resources.problem_key_characters
import nl.pe1mew.thingsmapper.ui.resources.problem_key_dots
import nl.pe1mew.thingsmapper.ui.resources.problem_key_length
import nl.pe1mew.thingsmapper.ui.resources.problem_key_prefix
import nl.pe1mew.thingsmapper.ui.resources.problem_key_space
import nl.pe1mew.thingsmapper.ui.resources.problem_port
import nl.pe1mew.thingsmapper.ui.resources.problem_uuid
import nl.pe1mew.thingsmapper.ui.resources.test_certificate
import nl.pe1mew.thingsmapper.ui.resources.test_lost
import nl.pe1mew.thingsmapper.ui.resources.test_no_proxy
import nl.pe1mew.thingsmapper.ui.resources.test_no_right
import nl.pe1mew.thingsmapper.ui.resources.test_not_encrypted
import nl.pe1mew.thingsmapper.ui.resources.test_not_found
import nl.pe1mew.thingsmapper.ui.resources.test_refused
import nl.pe1mew.thingsmapper.ui.resources.test_timeout
import nl.pe1mew.thingsmapper.ui.resources.test_tls
import nl.pe1mew.thingsmapper.ui.resources.test_unavailable
import nl.pe1mew.thingsmapper.ui.resources.test_unreachable
import nl.pe1mew.thingsmapper.ui.resources.test_unreadable
import nl.pe1mew.thingsmapper.ui.resources.test_unreadable_v3
import nl.pe1mew.thingsmapper.ui.resources.type_chirpstack
import nl.pe1mew.thingsmapper.ui.resources.type_chirpstack_proxy
import nl.pe1mew.thingsmapper.ui.resources.type_tts
import nl.pe1mew.thingsmapper.ui.resources.type_tts_proxy
import org.jetbrains.compose.resources.StringResource

/** As the first start asks for it; null for a kind that it does not offer. */
internal val NetworkServerType.offer: Pair<StringResource, StringResource>?
    get() =
        when (this) {
            NetworkServerType.TTS_V3 -> Res.string.offer_tts to Res.string.offer_tts_help
            NetworkServerType.CHIRPSTACK_V4 -> Res.string.offer_chirpstack to Res.string.offer_chirpstack_help
            else -> null
        }

internal val NetworkServerType.title: StringResource
    get() =
        when (this) {
            NetworkServerType.TTS_V3 -> Res.string.type_tts
            NetworkServerType.CHIRPSTACK_V4 -> Res.string.type_chirpstack
            NetworkServerType.TTS_V3_PROXY -> Res.string.type_tts_proxy
            NetworkServerType.CHIRPSTACK_V4_PROXY -> Res.string.type_chirpstack_proxy
        }

internal val NetworkServerType.badge: StringResource
    get() =
        when (this) {
            NetworkServerType.TTS_V3 -> Res.string.badge_tts
            NetworkServerType.CHIRPSTACK_V4 -> Res.string.badge_chirpstack
            NetworkServerType.TTS_V3_PROXY -> Res.string.badge_tts_proxy
            NetworkServerType.CHIRPSTACK_V4_PROXY -> Res.string.badge_chirpstack_proxy
        }

/** The secret is a key at The Things Stack and a password at a broker. */
internal fun ProfileField.label(type: NetworkServerType): StringResource =
    when (this) {
        ProfileField.SECRET -> if (type == NetworkServerType.TTS_V3) Res.string.field_key else Res.string.field_password
        else -> labels.getValue(this)
    }

private val labels =
    mapOf(
        ProfileField.HOST to Res.string.field_host,
        ProfileField.PORT to Res.string.field_port,
        ProfileField.TLS to Res.string.field_tls,
        ProfileField.CA_CERTIFICATE to Res.string.field_ca,
        ProfileField.USERNAME to Res.string.field_username,
        ProfileField.APPLICATION_ID to Res.string.field_application,
        ProfileField.TENANT_ID to Res.string.field_tenant,
        ProfileField.DEVICE_IDS to Res.string.field_nodes,
        ProfileField.NETWORK_NAME to Res.string.field_network_name,
        ProfileField.TOPIC_PREFIX to Res.string.field_topic_prefix,
        ProfileField.TOPIC_OVERRIDE to Res.string.field_topic,
    )

/** Null for a field that is only empty: the foot of the form names those. */
internal val FieldProblem.text: StringResource?
    get() =
        when (this) {
            FieldProblem.EMPTY -> null
            FieldProblem.HOST_FORMAT -> Res.string.problem_host
            FieldProblem.PORT_FORMAT -> Res.string.problem_port
            FieldProblem.ID_FORMAT -> Res.string.problem_id
            FieldProblem.UUID_FORMAT -> Res.string.problem_uuid
            FieldProblem.EUI_FORMAT -> Res.string.problem_eui
            FieldProblem.KEY_WITH_SPACE -> Res.string.problem_key_space
            FieldProblem.KEY_PREFIX -> Res.string.problem_key_prefix
            FieldProblem.KEY_DOTS -> Res.string.problem_key_dots
            FieldProblem.KEY_CHARACTERS -> Res.string.problem_key_characters
            FieldProblem.KEY_LENGTH -> Res.string.problem_key_length
        }

/** The line under the key, and what its colour says (FDS-1.2). */
internal fun KeyStatus.words(): Pair<Phrase, Tone>? {
    val server = Phrase.Verbatim(host)
    return when (this) {
        is KeyStatus.Asking -> phrase(Res.string.key_asking, server) to Tone.NEUTRAL
        is KeyStatus.MayAsk -> null
        is KeyStatus.Answered -> answer.words(server)
    }
}

private fun KeyAnswer.words(server: Phrase): Pair<Phrase, Tone> =
    when (this) {
        is KeyAnswer.Application -> {
            val name = Phrase.Verbatim(fields[ProfileField.APPLICATION_ID].orEmpty())
            if (canReadUplinks) {
                phrase(Res.string.key_reads, name) to Tone.OK
            } else {
                phrase(Res.string.key_does_not_read, name) to Tone.WARN
            }
        }

        KeyAnswer.OtherOwner -> {
            phrase(Res.string.key_other_owner) to Tone.WARN
        }

        KeyAnswer.Expired -> {
            phrase(Res.string.key_expired) to Tone.WARN
        }

        KeyAnswer.Unknown -> {
            phrase(Res.string.key_unknown, server) to Tone.WARN
        }

        KeyAnswer.NoAnswer -> {
            phrase(Res.string.key_no_answer, server) to Tone.WARN
        }
    }

/** Why the test of the connection failed (FDS-1.4). */
internal fun LinkError.words(): Phrase =
    when (this) {
        is LinkError.Transport -> {
            phrase(problem.text)
        }

        is LinkError.Certificate -> {
            phrase(Res.string.test_certificate, Phrase.Verbatim(subject), Phrase.Verbatim(issuer))
        }

        LinkError.NotAuthorised -> {
            phrase(Res.string.test_refused)
        }

        LinkError.SubscriptionRefused -> {
            phrase(Res.string.test_no_right)
        }

        LinkError.PlaintextNotAcknowledged -> {
            phrase(Res.string.test_not_encrypted)
        }

        LinkError.NoAnswer -> {
            phrase(Res.string.test_no_proxy)
        }
    }

private val TransportProblem.text: StringResource
    get() =
        when (this) {
            TransportProblem.HOST_NOT_FOUND -> Res.string.test_not_found
            TransportProblem.UNREACHABLE -> Res.string.test_unreachable
            TransportProblem.TIMEOUT -> Res.string.test_timeout
            TransportProblem.TLS -> Res.string.test_tls
            TransportProblem.SERVER_UNAVAILABLE -> Res.string.test_unavailable
            TransportProblem.LOST -> Res.string.test_lost
        }

internal fun ParseResult.Error.words(): Phrase =
    phrase(if (reason == ParseError.CHIRPSTACK_V3) Res.string.test_unreadable_v3 else Res.string.test_unreadable)

/** How many nodes a session maps. */
internal val Profile.nodes: Phrase
    get() =
        when {
            allNodes -> phrase(Res.string.nodes_all)
            deviceIds.isEmpty() -> phrase(Res.string.nodes_none)
            else -> counted(deviceIds.size, Res.string.nodes_one, Res.string.nodes_many)
        }

/** The only plural form that English and Dutch have. */
internal fun counted(
    count: Int,
    one: StringResource,
    many: StringResource,
): Phrase = if (count == 1) phrase(one) else phrase(many, phrase(count))

/** What the last message of a node held. */
internal val NodePosition.words: Phrase
    get() =
        when (this) {
            is NodePosition.Found -> {
                val place = phrase(Res.string.position_last, coordinates(lat, lon))
                joined(listOfNotNull(place, satellites?.let { phrase(Res.string.position_satellites, phrase(it)) }))
            }

            is NodePosition.Missing -> {
                phrase(
                    when (reason) {
                        NoPositionReason.NOT_DECODED -> Res.string.position_not_decoded
                        NoPositionReason.NO_FIELDS -> Res.string.position_no_fields
                        NoPositionReason.NO_FIX -> Res.string.position_no_fix
                    },
                )
            }
        }
