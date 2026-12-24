// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.target.custom.v3

import nl.pe1mew.thingsmapper.core.CheckResult
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpRequest
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.Session
import nl.pe1mew.thingsmapper.core.SuccessRule
import nl.pe1mew.thingsmapper.core.TargetConfig
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadResult
import nl.pe1mew.thingsmapper.core.UploadTargetPort
import nl.pe1mew.thingsmapper.core.headersFor
import nl.pe1mew.thingsmapper.format.ingress.v4.IngressCheck
import nl.pe1mew.thingsmapper.format.ingress.v4.IngressPayloadBuilder

internal object UplinkMessageTarget : UploadTargetPort {
    override val target: TargetId = TargetId.CUSTOM
    override val format: PayloadFormat = PayloadFormat.TTS_UPLINK
    override val networks: String = NETWORKS
    override val address: String? = null

    /** The verdict of the `/android/v4` payload, whatever the format (FDS-10.5). */
    override fun check(measurement: Measurement): CheckResult =
        IngressCheck.evaluate(IngressPayloadBuilder.values(measurement))

    override fun build(
        measurement: Measurement,
        session: Session,
        config: TargetConfig,
    ): HttpRequest =
        HttpRequest(
            url = config.url,
            headers = config.headersFor(session),
            contentType = "application/json",
            body = UplinkMessagePayloadBuilder.build(measurement).toString(),
        )

    override fun classify(answer: HttpAnswer): UploadResult = SuccessRule.classify(answer, alwaysConfirms = false)
}
