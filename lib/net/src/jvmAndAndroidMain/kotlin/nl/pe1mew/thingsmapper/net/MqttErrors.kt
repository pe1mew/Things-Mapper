// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.net

import com.hivemq.client.mqtt.mqtt3.exceptions.Mqtt3ConnAckException
import com.hivemq.client.mqtt.mqtt3.exceptions.Mqtt3SubAckException
import com.hivemq.client.mqtt.mqtt3.message.connect.connack.Mqtt3ConnAckReturnCode
import nl.pe1mew.thingsmapper.core.LinkError
import nl.pe1mew.thingsmapper.core.TransportProblem
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.nio.channels.UnresolvedAddressException
import java.security.cert.X509Certificate
import java.util.concurrent.TimeoutException
import javax.net.ssl.SSLException

private val refusals =
    setOf(Mqtt3ConnAckReturnCode.BAD_USER_NAME_OR_PASSWORD, Mqtt3ConnAckReturnCode.NOT_AUTHORIZED)

private fun Throwable.causes() = generateSequence(this) { it.cause }.take(MOST_CAUSES)

/** What trying again does not change; null for all else. */
internal fun terminal(e: Throwable): LinkError.Terminal? =
    e.causes().firstNotNullOfOrNull {
        when (it) {
            is Mqtt3ConnAckException -> LinkError.NotAuthorised.takeIf { _ -> it.mqttMessage.returnCode in refusals }
            is Mqtt3SubAckException -> LinkError.SubscriptionRefused
            else -> null
        }
    }

internal fun transient(
    e: Throwable,
    rejected: X509Certificate?,
): LinkError.Transient {
    val message = e.causes().last().run { message ?: toString() }
    return if (rejected != null) {
        LinkError.Certificate(rejected.subjectX500Principal.name, rejected.issuerX500Principal.name)
    } else {
        LinkError.Transport(e.causes().firstNotNullOfOrNull(::problem) ?: TransportProblem.LOST, message)
    }
}

private fun problem(e: Throwable): TransportProblem? =
    when {
        // The library and netty have exceptions of their own for a timeout, and only their words say so
        timedOut.containsMatchIn(e.message.orEmpty()) -> TransportProblem.TIMEOUT

        else -> problemOf(e)
    }

private val timedOut = Regex("timed? ?out", RegexOption.IGNORE_CASE)

private fun problemOf(e: Throwable): TransportProblem? =
    when (e) {
        is Mqtt3ConnAckException -> TransportProblem.SERVER_UNAVAILABLE
        is UnknownHostException, is UnresolvedAddressException -> TransportProblem.HOST_NOT_FOUND
        is SocketTimeoutException, is TimeoutException -> TransportProblem.TIMEOUT
        is SSLException -> TransportProblem.TLS
        is ConnectException, is NoRouteToHostException -> TransportProblem.UNREACHABLE
        is SocketException -> TransportProblem.LOST
        else -> null
    }

private const val MOST_CAUSES = 10
