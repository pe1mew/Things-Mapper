// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

import com.android.build.api.dsl.CompileSdkSpec

/** Sets a version of the catalogue such as `37.2`: the major and the minor API level. */
internal fun CompileSdkSpec.release(version: String) {
    val (major, minor) = version.split('.').map { it.toInt() }
    this.version = release(major) { minorApiLevel = minor }
}
