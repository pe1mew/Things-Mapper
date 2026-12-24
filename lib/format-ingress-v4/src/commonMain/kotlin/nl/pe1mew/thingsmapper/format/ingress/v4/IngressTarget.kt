// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.format.ingress.v4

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

/** A target that takes the `/android/v4` payload: ttnmapper.org or the user's own server. */
public class IngressTarget private constructor(
    override val target: TargetId,
    override val networks: String?,
    override val address: String?,
) : UploadTargetPort {
    override val format: PayloadFormat get() = PayloadFormat.INGRESS_V4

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
            body = IngressPayloadBuilder.build(measurement, session).toString(),
        )

    /** ttnmapper.org always answers with its own JSON (doc 09 §8); anything else did not come from it. */
    override fun classify(answer: HttpAnswer): UploadResult =
        SuccessRule.classify(answer, alwaysConfirms = target == TargetId.TTNMAPPER)

    public companion object {
        public const val TTNMAPPER_URL: String = "https://integrations.ttnmapper.org/android/v4/"

        /** ttnmapper.org for the networks whose ids start with [networks]; [address] is another one in tests only. */
        public fun ttnMapper(
            networks: String,
            address: String = TTNMAPPER_URL,
        ): IngressTarget = IngressTarget(TargetId.TTNMAPPER, networks, address)

        public fun custom(): IngressTarget = IngressTarget(TargetId.CUSTOM, networks = null, address = null)
    }
}
