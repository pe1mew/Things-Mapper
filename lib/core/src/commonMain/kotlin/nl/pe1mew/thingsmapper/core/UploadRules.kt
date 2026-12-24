// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first

/** Decides what goes where: the switches of the user and the targets of this build (FDS-10.1). */
public class UploadRules(
    private val ports: List<UploadTargetPort>,
    private val settings: SettingsStore,
    private val profiles: ProfileStore,
    private val endpoint: CustomEndpoint,
) : OutboxPlan {
    /** The upload targets of this build. */
    public val targets: Set<TargetId> = ports.map { it.target }.toSet()

    /** Whether measurements that fail the upload check go to the custom endpoint all the same (FDS-10.5). */
    internal val sendsFailing: Boolean get() = settings.observe(UploadSettings.sendFailingCheck).value

    internal val wifiOnly: StateFlow<Boolean> = settings.observe(UploadSettings.wifiOnly)
    internal val isWifiOnly: Boolean get() = wifiOnly.value

    public fun isOn(target: TargetId): Boolean =
        target in targets &&
            when (target) {
                TargetId.TTNMAPPER -> settings.observe(UploadSettings.consent).value
                TargetId.CUSTOM -> settings.observe(UploadSettings.customEnabled).value
            }

    /** Also with the switch of the profile. A profile that is gone has no switch, so nothing is sent for it. */
    public suspend fun isOn(
        target: TargetId,
        session: Session,
    ): Boolean {
        val profile = session.profileId?.takeIf { isOn(target) && !session.imported }
        return profile != null && profiles.profiles().first().any { it.id == profile && it.sendsTo(target) }
    }

    /** The one that carries a [measurement], in the format that is set now; null when none can. */
    internal fun port(
        target: TargetId,
        measurement: Measurement,
    ): UploadTargetPort? = ports.find { it.target == target && it.isChosen() && it.accepts(measurement) }

    /** What a [format] can carry; see [UploadTargetPort.networks]. */
    internal fun networks(format: PayloadFormat): String? =
        ports.find { it.target == TargetId.CUSTOM && it.format == format }?.networks

    /** Null while the target has no address. */
    internal suspend fun config(target: TargetId): TargetConfig? =
        when (target) {
            TargetId.TTNMAPPER -> ports.firstNotNullOfOrNull { it.address }?.let { TargetConfig(Secret(it)) }
            TargetId.CUSTOM -> endpoint.read()
        }

    override suspend fun itemsFor(
        measurement: Measurement,
        session: Session,
    ): List<OutboxItem> =
        targets.filter { isOn(it, session) }.mapNotNull { target ->
            port(target, measurement)?.let { port ->
                val failed = port.check(measurement) as? CheckResult.Withheld
                val isHeldBack = failed != null && !(target == TargetId.CUSTOM && sendsFailing)
                OutboxItem(
                    measurementId = measurement.id,
                    target = target,
                    state = if (isHeldBack) OutboxState.WITHHELD else OutboxState.PENDING,
                    nextAttemptAt = measurement.receivedAt,
                    checkResult = failed,
                )
            }
        }

    /** The custom endpoint has one format at a time; ttnmapper.org has only one. */
    private fun UploadTargetPort.isChosen() =
        target != TargetId.CUSTOM || format == settings.observe(UploadSettings.customFormat).value

    private fun Profile.sendsTo(target: TargetId) =
        when (target) {
            TargetId.TTNMAPPER -> contribute
            TargetId.CUSTOM -> sendToCustom
        }
}
