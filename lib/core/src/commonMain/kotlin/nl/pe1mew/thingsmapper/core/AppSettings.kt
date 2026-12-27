// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** The screens of the first start, in their order (FDS-12.1). */
public enum class OnboardingStep {
    WELCOME,
    YOUR_DATA,

    /** Where the nodes send their data. */
    NETWORK,

    /** The key or the login. */
    SERVER,

    /** Which nodes are heard. */
    LISTEN,

    /** The permissions of a phone, or the source of the position on a computer. */
    RIGHTS,

    /** The application itself. */
    DONE,
}

/** The settings of the app as a whole. */
public object AppSettings {
    /** *Show all settings* (REQ-F-197). */
    public val showAll: SettingKey<Boolean> = SettingKey.flag("app.showAll", DetailLevel.BASIC, default = false)

    /** Such as `nl`; empty follows the system. */
    public val language: SettingKey<String> = SettingKey.text("app.language", DetailLevel.BASIC, default = "")

    /** The id of the active profile (FDS-1.6). */
    public val activeProfile: SettingKey<String> = SettingKey.text("app.activeProfile", DetailLevel.BASIC, default = "")

    /** The user has closed the warning that the secrets stand in a file (TDS-5.4); no choice of the user. */
    public val knowsPlainSecrets: SettingKey<Boolean> =
        SettingKey.flag("app.knowsPlainSecrets", DetailLevel.ALL, default = false)

    /** A phone asks only once whether the app may show notifications (FDS-12.1); no choice of the user. */
    public val askedNotifications: SettingKey<Boolean> =
        SettingKey.flag("app.askedNotifications", DetailLevel.ALL, default = false)

    /** How far the user has come in the steps of the first start (FDS-12.1); no choice of the user. */
    public val onboarding: SettingKey<OnboardingStep> =
        SettingKey.choice("app.onboarding", DetailLevel.ALL, OnboardingStep.WELCOME, OnboardingStep.entries)

    /** What the user has filled in there and no server has accepted yet; never a key or a password. */
    public val onboardingDraft: SettingKey<String> =
        SettingKey.text("app.onboardingDraft", DetailLevel.ALL, default = "")

    /** The id of the session whose interruption was told last (FDS-2.5); no choice of the user. */
    internal val toldInterruption: SettingKey<String> =
        SettingKey.text("app.toldInterruption", DetailLevel.ALL, default = "")
    public val logLevel: SettingKey<LogLevel> =
        SettingKey.choice("log.level", DetailLevel.ALL, LogLevel.INFO, LogLevel.entries)

    /** From this size of the database on the app warns, in MB (FDS-6.3). */
    public val storageLimit: SettingKey<Int> = SettingKey.number("storage.limitMb", DetailLevel.ALL, default = 1024)
}

/** The settings of the group *Mapping* (FDS-12.2). */
public object MappingSettings {
    /** In seconds. */
    public val freshnessWindow: SettingKey<Int> =
        SettingKey.number("position.freshnessWindow", DetailLevel.ALL, default = 10)

    /** In seconds. */
    public val liveThreshold: SettingKey<Int> =
        SettingKey.number("position.liveThreshold", DetailLevel.ALL, default = 10)

    /** In metres: a position that may be further off than this gets a warning (FDS-4.4). */
    public val accuracyWarning: SettingKey<Int> =
        SettingKey.number("position.accuracyWarning", DetailLevel.ALL, default = 10)
    public val mergeDuplicates: SettingKey<Boolean> =
        SettingKey.flag("mapping.mergeDuplicates", DetailLevel.ALL, default = false)

    /** For the next session only, unless the provisioning file sets it (REQ-F-046). */
    public val isExperiment: SettingKey<Boolean> =
        SettingKey.flag(
            "mapping.experiment",
            DetailLevel.BASIC,
            default = false,
        )

    /** Empty stands for the default name. */
    public val experimentName: SettingKey<String> =
        SettingKey.text(
            "mapping.experimentName",
            DetailLevel.BASIC,
            default = "",
        )

    /** What a session asks for with every message; a value out of its range counts as the nearest one in it. */
    public fun read(settings: SettingsStore): SessionSettings =
        SessionSettings(
            position =
                PositionSettings(
                    freshnessWindow =
                        settings.read(freshnessWindow, PositionSettings.FRESHNESS_WINDOW),
                    liveThreshold =
                        settings.read(liveThreshold, PositionSettings.LIVE_THRESHOLD),
                ),
            mergeDuplicates = settings.observe(mergeDuplicates).value,
        )

    private fun SettingsStore.read(
        seconds: SettingKey<Int>,
        allowed: ClosedRange<Duration>,
    ) = observe(seconds).value.seconds.coerceIn(allowed)
}

/** Where the position of the app comes from (FDS-4.1). */
public object ReceiverSettings {
    /** The id of the module of the source, [MANUAL] for the fixed position, or empty while nothing is chosen. */
    public val source: SettingKey<String> = SettingKey.text("position.source", DetailLevel.BASIC, default = "")
    public val port: SettingKey<String> = SettingKey.text("position.port", DetailLevel.BASIC, default = "")
    public val baud: SettingKey<Int> = SettingKey.number("position.baud", DetailLevel.BASIC, default = 9600)
    public val latitude: SettingKey<Double?> = SettingKey.decimal("position.latitude", DetailLevel.BASIC)
    public val longitude: SettingKey<Double?> = SettingKey.decimal("position.longitude", DetailLevel.BASIC)

    /** Above mean sea level, in metres. */
    public val altitude: SettingKey<Double?> = SettingKey.decimal("position.altitude", DetailLevel.BASIC)

    /** Whether the map shows about where the user is while the receiver of the phone searches. */
    public val approximate: SettingKey<Boolean> =
        SettingKey.flag("position.approximate", DetailLevel.BASIC, default = false)

    public const val MANUAL: String = "manual"
}
