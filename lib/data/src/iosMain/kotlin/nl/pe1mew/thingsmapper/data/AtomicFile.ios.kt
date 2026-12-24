// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import okio.Path

/** The container of an app is closed to every other app. */
internal actual fun keepPrivate(file: Path) = Unit

/** iOS writes the names in a folder by itself. */
internal actual fun syncFolder(folder: Path) = Unit
