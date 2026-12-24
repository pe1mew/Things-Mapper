// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.data

import nl.pe1mew.thingsmapper.testing.Storage

internal fun LocalDatabase.storage() = Storage(sessions, measurements, fixes, outbox, targets, profiles, events)
