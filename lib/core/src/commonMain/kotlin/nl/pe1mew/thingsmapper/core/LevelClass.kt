// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** The classes of the ttnmapper.org legend with their colours (REQ-F-040); [rgb] is `0xRRGGBB`. */
public enum class LevelClass(
    public val rgb: Int,
    /** The class begins above this level, in dBm. */
    public val above: Double,
) {
    RED(rgb = 0xFF0000, above = -100.0),
    ORANGE(rgb = 0xFF7F00, above = -105.0),
    YELLOW(rgb = 0xFFFF00, above = -110.0),
    GREEN(rgb = 0x00FF00, above = -115.0),
    CYAN(rgb = 0x00FFFF, above = -120.0),
    BLUE(rgb = 0x0000FF, above = -140.0),

    /** Black: −140 dBm and below, or no level known. */
    UNKNOWN(rgb = 0x000000, above = Double.NEGATIVE_INFINITY),
    ;

    public companion object {
        public fun of(level: Dbm?): LevelClass =
            entries.firstOrNull { level != null && level.value > it.above } ?: UNKNOWN
    }
}
