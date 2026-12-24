// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.testing

import nl.pe1mew.thingsmapper.core.Clock
import nl.pe1mew.thingsmapper.core.EpochNanos

/** A clock that stands still until a test moves it. */
public class TestClock(
    public var time: EpochNanos = EXAMPLE_START,
) : Clock {
    override fun now(): EpochNanos = time

    override fun monotonicNanos(): Long = time.value
}
