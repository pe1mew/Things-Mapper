// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.phone.position

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.net.Uri

/** That of the app, for the modules, which Android itself does not make. */
public object PhoneContext {
    @Volatile
    internal var given: Context? = null

    public val current: Context get() = checkNotNull(given) { "Android has not started the app yet" }
}

/** Android makes it before anything else of the app. It offers no content. */
internal class ContextGiver : ContentProvider() {
    override fun onCreate(): Boolean {
        PhoneContext.given = context?.applicationContext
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
