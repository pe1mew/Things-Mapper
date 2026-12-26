// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.pe1mew.thingsmapper.ui.LocationRight
import nl.pe1mew.thingsmapper.ui.PhoneRights
import nl.pe1mew.thingsmapper.ui.Rights

/** The permissions of the app; Android tells no change of them, so the activity calls [look] when it shows again. */
internal class AndroidRights(
    private val context: Context,
    private val questions: Questions,
) : PhoneRights {
    /** Android shows its window no more. It only tells so after a question. */
    private var isBlocked = false
    private var wasRefused = false
    private val mutableRights = MutableStateFlow(read())
    override val rights: StateFlow<Rights> = mutableRights.asStateFlow()

    fun look() {
        mutableRights.value = read()
    }

    private fun has(permission: String) = context.checkSelfPermission(permission) == PERMISSION_GRANTED

    private fun read(): Rights {
        val location =
            when {
                has(ACCESS_FINE_LOCATION) -> LocationRight.PRECISE
                isBlocked -> LocationRight.BLOCKED
                has(ACCESS_COARSE_LOCATION) -> LocationRight.APPROXIMATE
                wasRefused -> LocationRight.REFUSED
                else -> LocationRight.OPEN
            }
        val manager = context.getSystemService(LocationManager::class.java)
        val asksForNotifications = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
        return Rights(
            location,
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER),
            asksForNotifications && !has(POST_NOTIFICATIONS),
        )
    }

    /** Both in one question: Android 12 and later refuse the precise one alone. */
    override suspend fun askLocation() {
        questions.permissions.ask(arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION))
        wasRefused = !has(ACCESS_FINE_LOCATION)
        val canAskAgain = questions.withActivity { it.shouldShowRequestPermissionRationale(ACCESS_FINE_LOCATION) }
        isBlocked = wasRefused && canAskAgain == false
        look()
    }

    override suspend fun askNotifications(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        questions.permissions.ask(arrayOf(POST_NOTIFICATIONS))
        look()
        return has(POST_NOTIFICATIONS)
    }

    override fun openAppSettings() {
        val app = Uri.fromParts("package", context.packageName, null)
        questions.show(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
    }

    override fun openLocationSettings() {
        questions.show(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }
}
