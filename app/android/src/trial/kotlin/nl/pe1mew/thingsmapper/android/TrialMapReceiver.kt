// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import nl.pe1mew.thingsmapper.core.Secret
import nl.pe1mew.thingsmapper.map.BaseMap
import nl.pe1mew.thingsmapper.map.MapSettings
import nl.pe1mew.thingsmapper.map.OwnMap
import nl.pe1mew.thingsmapper.map.OwnMapStore

/**
 * Only in the trial: the map comes from `tools/map-trial/tile-server.py` on the computer at the cable from then on,
 * because no trial may load a public server. Before the window opens for the first time:
 *
 *     adb reverse tcp:8099 tcp:8099
 *     adb shell am broadcast -n nl.pe1mew.thingsmapper.trial/nl.pe1mew.thingsmapper.android.TrialMapReceiver
 */
internal class TrialMapReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val app = context.applicationContext as ThingsMapperApplication
        val port = intent.getIntExtra("port", PORT)
        val waiting = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            val mapper = (app.started.first { it !is Started.Busy } as? Started.Ready)?.shell?.mapper
            if (mapper != null) {
                val address = Secret("http://127.0.0.1:$port/{z}/{x}/{y}.png")
                OwnMapStore(mapper.settings, mapper.secrets).save(OwnMap(address, "Trial", acceptsHttp = true))
                mapper.settings.set(MapSettings.baseMap, BaseMap.OWN)
                Log.i("ThingsMapper", "the map comes from port $port of the computer")
            }
            waiting.finish()
        }
    }

    private companion object {
        const val PORT = 8099
    }
}
