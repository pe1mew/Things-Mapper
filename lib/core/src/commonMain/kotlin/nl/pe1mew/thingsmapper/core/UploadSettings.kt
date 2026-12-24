// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** The settings of the uploads; the names stand in the settings file (TDS-5.3). */
public object UploadSettings {
    /** Uploads to ttnmapper.org: nothing goes there before the user has said yes (REQ-F-081). */
    public val consent: SettingKey<Boolean> = SettingKey.flag("upload.consent", default = false)
    public val wifiOnly: SettingKey<Boolean> = SettingKey.flag("upload.wifiOnly", default = false)

    public val customEnabled: SettingKey<Boolean> = SettingKey.flag("upload.custom.enabled", default = false)
    public val customFormat: SettingKey<PayloadFormat> =
        SettingKey.choice("upload.custom.format", PayloadFormat.INGRESS_V4, PayloadFormat.entries)

    /** The override of the upload check (FDS-10.5). */
    public val sendFailingCheck: SettingKey<Boolean> =
        SettingKey.flag("upload.custom.sendFailingCheck", default = false)

    internal val auth = SettingKey.choice("upload.custom.auth", EndpointAuth.NONE, EndpointAuth.entries)

    /** The names of the headers, with a comma between them; their values are secrets. */
    internal val headers = SettingKey.text("upload.custom.headers", default = "")
    internal val insecureAcknowledged = SettingKey.flag("upload.custom.insecureAcknowledged", default = false)
}

/** What the `Authorization` header of the custom endpoint holds (FDS-10.4). */
public enum class EndpointAuth {
    NONE,

    /** The secret is the token. */
    BEARER,

    /** The secret is `user:password`. */
    BASIC,
}
