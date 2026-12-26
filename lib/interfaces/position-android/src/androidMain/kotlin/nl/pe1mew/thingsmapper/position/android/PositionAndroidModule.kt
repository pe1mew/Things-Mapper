// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.position.android

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import nl.pe1mew.thingsmapper.core.InterfaceDeps
import nl.pe1mew.thingsmapper.core.InterfaceId
import nl.pe1mew.thingsmapper.core.PositionLabel
import nl.pe1mew.thingsmapper.core.PositionSource
import nl.pe1mew.thingsmapper.core.PositionSourceModule
import nl.pe1mew.thingsmapper.core.ReceiverPort

/** The receiver in the phone, through Android itself and without a service of Google (TDS-3.29). */
public object PositionAndroidModule : PositionSourceModule {
    override val id: InterfaceId = InterfaceId("position-android")
    override val label: PositionLabel = PositionLabel.GPS

    @Volatile
    internal var context: Context? = null

    override fun source(
        port: ReceiverPort?,
        deps: InterfaceDeps,
    ): PositionSource = LocationManagerSource(checkNotNull(context) { "Android has not started the app yet" })
}

/** Android makes it before anything else of the app. It offers no content. */
internal class ContextGiver : ContentProvider() {
    override fun onCreate(): Boolean {
        PositionAndroidModule.context = context?.applicationContext
        return true
    }

    override fun query(
        uri: Uri,
        projection: Array<String>?,
        selection: String?,
        selectionArgs: Array<String>?,
        sortOrder: String?,
    ) = null

    override fun getType(uri: Uri) = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ) = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<String>?,
    ) = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<String>?,
    ) = 0
}
