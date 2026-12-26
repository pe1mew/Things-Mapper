// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import nl.pe1mew.thingsmapper.ui.StartFailed
import nl.pe1mew.thingsmapper.ui.ThingsMapperApp

/** The only window of the app; everything that lasts longer is in the [ThingsMapperApplication]. */
internal class MainActivity : ComponentActivity() {
    private val app get() = application as ThingsMapperApplication

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        app.questions.attach(this)
        enableEdgeToEdge()
        setContent {
            val started by app.started.collectAsState()
            when (val now = started) {
                // The window has the colour of the page already
                Started.Busy -> {}

                is Started.Ready -> {
                    ThingsMapperApp(now.shell, isSystemInDarkTheme(), Modifier.fillMaxSize(), ::matchBars)
                }

                is Started.Failed -> {
                    StartFailed(now.reason, isSystemInDarkTheme())
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The user may come from the settings of the phone
        app.rights.look()
        app.camera?.look()
    }

    override fun onDestroy() {
        app.questions.detach(this)
        super.onDestroy()
    }

    /** The page may be dark while the phone is light, as on a drive at night (04 GUI design, section 7). */
    private fun matchBars(isDark: Boolean) {
        val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { isDark }
        enableEdgeToEdge(style, style)
    }
}
