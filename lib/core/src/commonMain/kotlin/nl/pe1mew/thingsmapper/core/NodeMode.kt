// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.core

/** Whose position the measurements of a node take (FDS-4.6, REQ-F-190). */
public enum class PositionMode {
    APP,
    NODE,
}

/** The position mode of a node and who chose it. */
public data class NodeMode(
    val mode: PositionMode,
    /** By the user or a profile file; such a mode never changes by itself. */
    val setByUser: Boolean,
) {
    public companion object {
        /**
         * The mode of a node after an uplink that says [position]; null while nothing has decided it.
         *
         * The first decoded payload decides. After that only a mode `APP` that the app chose
         * changes, at the first valid position, because a tracker may leave its position out
         * until it has a fix. It never changes back, or a tracker that loses its fix would jump
         * to the place of the phone.
         */
        public fun after(
            known: NodeMode?,
            position: NodePosition,
        ): NodeMode? =
            when {
                known == null -> first(position)
                known.setByUser || known.mode == PositionMode.NODE -> known
                position is NodePosition.Found -> NodeMode(PositionMode.NODE, setByUser = false)
                else -> known
            }

        /** Until a mode is set the node counts as one without GPS, as most mapping nodes are. */
        public fun effective(known: NodeMode?): PositionMode = known?.mode ?: PositionMode.APP

        private fun first(position: NodePosition): NodeMode? {
            val mode =
                when (position) {
                    is NodePosition.Found -> {
                        PositionMode.NODE
                    }

                    is NodePosition.Missing -> {
                        when (position.reason) {
                            NoPositionReason.NOT_DECODED -> null
                            NoPositionReason.NO_FIELDS -> PositionMode.APP
                            NoPositionReason.NO_FIX -> PositionMode.NODE
                        }
                    }
                }
            return mode?.let { NodeMode(it, setByUser = false) }
        }
    }
}
