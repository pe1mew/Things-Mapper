// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** A switch or setting of the uploads that the user changes. */
public sealed interface UploadChange {
    /** The consent for ttnmapper.org (REQ-F-081). */
    public data class Consent(
        val isOn: Boolean,
    ) : UploadChange

    /** *Contribute to ttnmapper.org* of a profile. */
    public data class Contribute(
        val profile: ProfileId,
        val isOn: Boolean,
    ) : UploadChange

    /** *Send to my server* of a profile. */
    public data class SendToCustom(
        val profile: ProfileId,
        val isOn: Boolean,
    ) : UploadChange

    public data class CustomEndpointOn(
        val isOn: Boolean,
    ) : UploadChange

    public data class Format(
        val format: PayloadFormat,
    ) : UploadChange

    /** *Send measurements that fail the upload check*, only for the custom endpoint (FDS-10.5). */
    public data class SendFailing(
        val isOn: Boolean,
    ) : UploadChange

    public data class WifiOnly(
        val isOn: Boolean,
    ) : UploadChange
}

/** What the user decides about uploads, with what it means for the queue (FDS-10.1, FDS-10.2). */
public class UploadChoices(
    private val rules: UploadRules,
    private val settings: SettingsStore,
    private val profiles: ProfileStore,
    private val outbox: OutboxStore,
    private val workers: UploadWorkers,
) {
    /** How many measurements will not be sent after the [change]; from 1 on the app asks first. */
    public suspend fun givesUp(change: UploadChange): Int = scope(change)?.let { outbox.wouldDiscard(it) } ?: 0

    /** Makes the [change]; what waited for an upload that is switched off is given up. */
    public suspend fun make(change: UploadChange) {
        val scope = scope(change)
        // First the switch and then the queue, so that nothing new comes in between
        when (change) {
            is UploadChange.Consent -> settings.set(UploadSettings.consent, change.isOn)
            is UploadChange.Contribute -> profiles.update(change.profile) { it.copy(contribute = change.isOn) }
            is UploadChange.SendToCustom -> profiles.update(change.profile) { it.copy(sendToCustom = change.isOn) }
            is UploadChange.CustomEndpointOn -> settings.set(UploadSettings.customEnabled, change.isOn)
            is UploadChange.Format -> settings.set(UploadSettings.customFormat, change.format)
            is UploadChange.SendFailing -> settings.set(UploadSettings.sendFailingCheck, change.isOn)
            is UploadChange.WifiOnly -> settings.set(UploadSettings.wifiOnly, change.isOn)
        }
        scope?.let { outbox.discard(it) }
        if (change is UploadChange.SendFailing && !change.isOn) outbox.withhold(TargetId.CUSTOM)
        workers.wake()
    }

    /** *Discard* in the detail of the Upload indicator: empties the queue and leaves the target on. */
    public suspend fun discard(target: TargetId): Int =
        outbox.discard(DiscardScope.Switch(target)).also { workers.wake() }

    /** *Retry now* while [session] runs. */
    public suspend fun retryNow(
        target: TargetId,
        session: SessionId,
    ) {
        outbox.release(session, setOf(target), again - OutboxState.DISCARDED)
        workers.retryNow(target)
    }

    /** The number behind *Upload again* for a stopped session; it is offered from 1 on. */
    public suspend fun againCount(summary: SessionSummary): Int =
        summary.uploads
            .filterKeys { rules.isOn(it, summary.session) }
            .values
            .sumOf { counts -> again.sumOf { counts[it] ?: 0 } }
            .toInt()

    /** *Upload again*: only the user starts it, never the app by itself. */
    public suspend fun uploadAgain(session: Session): Int =
        outbox
            .release(session.id, rules.targets.filter { rules.isOn(it, session) }.toSet(), again)
            .also { workers.wake() }

    private fun scope(change: UploadChange): DiscardScope? =
        when (change) {
            is UploadChange.Consent -> {
                DiscardScope.Switch(TargetId.TTNMAPPER).unless(change.isOn)
            }

            is UploadChange.CustomEndpointOn -> {
                DiscardScope.Switch(TargetId.CUSTOM).unless(change.isOn)
            }

            is UploadChange.Contribute -> {
                DiscardScope.Switch(TargetId.TTNMAPPER, change.profile).unless(change.isOn)
            }

            is UploadChange.SendToCustom -> {
                DiscardScope.Switch(TargetId.CUSTOM, change.profile).unless(change.isOn)
            }

            is UploadChange.Format -> {
                rules
                    .networks(
                        change.format,
                    )?.let { DiscardScope.OtherNetworks(TargetId.CUSTOM, it) }
            }

            is UploadChange.SendFailing, is UploadChange.WifiOnly -> {
                null
            }
        }

    private fun DiscardScope.unless(isOn: Boolean) = takeUnless { isOn }

    private companion object {
        val again = setOf(OutboxState.DISCARDED, OutboxState.EXPIRED, OutboxState.REJECTED)
    }
}
