// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.Manifest.permission.CAMERA
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeView
import com.journeyapps.barcodescanner.DefaultDecoderFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import nl.pe1mew.thingsmapper.ui.CodeCamera
import nl.pe1mew.thingsmapper.ui.PhoneRights

/** Reads QR codes, on the phone itself. Of its permission too Android tells no change, so there is [look]. */
internal class PhoneCamera(
    private val context: Context,
    private val questions: Questions,
    private val rights: PhoneRights,
) : CodeCamera {
    private val mutableIsAllowed = MutableStateFlow(read())
    override val isAllowed: StateFlow<Boolean> = mutableIsAllowed.asStateFlow()

    private fun read() = context.checkSelfPermission(CAMERA) == PERMISSION_GRANTED

    fun look() {
        mutableIsAllowed.value = read()
    }

    override suspend fun ask() {
        questions.permissions.ask(arrayOf(CAMERA))
        look()
    }

    override fun openAppSettings() = rights.openAppSettings()

    @Composable
    override fun Picture(
        modifier: Modifier,
        onCode: (String) -> Unit,
    ) {
        val context = LocalContext.current
        val latest by rememberUpdatedState(onCode)
        val view =
            remember(context) {
                BarcodeView(context).apply {
                    // The other kind of view lies under the window, where the app cannot draw around it
                    isUseTextureView = true
                    decoderFactory = DefaultDecoderFactory(listOf(BarcodeFormat.QR_CODE))
                    decodeContinuous { code -> code.text?.let { latest(it) } }
                }
            }
        // Another app gets the camera as soon as this one is not in front
        LifecycleResumeEffect(view) {
            view.resume()
            onPauseOrDispose { view.pause() }
        }
        AndroidView({ view }, modifier)
    }
}
