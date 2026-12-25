// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.CheckResult
import nl.pe1mew.thingsmapper.core.HttpAnswer
import nl.pe1mew.thingsmapper.core.HttpRequest
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.Measurement
import nl.pe1mew.thingsmapper.core.PayloadFormat
import nl.pe1mew.thingsmapper.core.Session
import nl.pe1mew.thingsmapper.core.SuccessRule
import nl.pe1mew.thingsmapper.core.TargetConfig
import nl.pe1mew.thingsmapper.core.TargetId
import nl.pe1mew.thingsmapper.core.UploadResult
import nl.pe1mew.thingsmapper.core.UploadTargetModule
import nl.pe1mew.thingsmapper.core.UploadTargetPort

/** Sends the id of a measurement to a server that is not there; every measurement passes its check. */
public class ScriptedTarget(
    override val target: TargetId,
    override val networks: String? = null,
    override val format: PayloadFormat = PayloadFormat.INGRESS_V4,
) : UploadTargetPort,
    UploadTargetModule {
    override val id: InterfaceId =
        InterfaceId("target-fake-${target.name}-${format.name}".lowercase().replace('_', '-'))
    override val port: UploadTargetPort get() = this
    override val address: String? = "https://ttnmapper.test/up".takeIf { target == TargetId.TTNMAPPER }

    override fun check(measurement: Measurement): CheckResult = CheckResult.Pass

    override fun build(
        measurement: Measurement,
        session: Session,
        config: TargetConfig,
    ): HttpRequest = HttpRequest(config.url, config.headers, "text/plain", measurement.id.value)

    override fun classify(answer: HttpAnswer): UploadResult = SuccessRule.classify(answer, target == TargetId.TTNMAPPER)
}
