// SPDX-License-Identifier: GPL-3.0-only
// Additional permission: see license.md (GPLv3 section 7)

package nl.pe1mew.thingsmapper.android

import android.annotation.TargetApi
import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import nl.pe1mew.thingsmapper.core.PacketCue

/** The sound and the vibration for a packet (TDS-9.1). Android gives them the volume of its own small sounds. */
internal class PhoneCue(
    private val context: Context,
) : PacketCue {
    private val audio = context.getSystemService(AudioManager::class.java)
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            VibratorOfAndroid12.of(context)
        } else {
            context.getSystemService(Vibrator::class.java)
        }
    override val canVibrate = vibrator?.hasVibrator() == true

    /** Made at the first sound: most users never want one. */
    private val pool by lazy {
        SoundPool
            .Builder()
            .setAudioAttributes(attributes(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION))
            .build()
            .apply { setOnLoadCompleteListener { _, _, status -> if (status == 0) play() } }
    }
    private var sample = 0

    /** Not on a phone that is silent or in a call; music goes on below it. */
    @Synchronized
    override fun sound() {
        if (audio.ringerMode != AudioManager.RINGER_MODE_NORMAL || audio.mode != AudioManager.MODE_NORMAL) return
        // It sounds for the first time once it is read
        if (sample == 0) sample = pool.load(context, R.raw.packet, 1) else play()
    }

    private fun play() {
        pool.play(sample, 1f, 1f, 1, 0, 1f)
    }

    override fun vibrate() {
        if (audio.ringerMode == AudioManager.RINGER_MODE_SILENT) return
        val effect = VibrationEffect.createOneShot(VIBRATION_MS, VibrationEffect.DEFAULT_AMPLITUDE)
        // As a notification: Android lets no other vibration through while the screen is off
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            VibrationOfAndroid13.start(vibrator, effect)
        } else {
            @Suppress("DEPRECATION") // The new way came with Android 13
            vibrator?.vibrate(effect, attributes(AudioAttributes.USAGE_NOTIFICATION))
        }
    }

    private fun attributes(usage: Int) =
        AudioAttributes
            .Builder()
            .setUsage(usage)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private companion object {
        const val VIBRATION_MS = 80L
    }
}

// Classes that an older Android does not have stand apart, or the shrinker mixes them with the others
@TargetApi(Build.VERSION_CODES.S)
private object VibratorOfAndroid12 {
    fun of(context: Context): Vibrator? = context.getSystemService(VibratorManager::class.java)?.defaultVibrator
}

@TargetApi(Build.VERSION_CODES.TIRAMISU)
private object VibrationOfAndroid13 {
    fun start(
        vibrator: Vibrator?,
        effect: VibrationEffect,
    ) {
        vibrator?.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
    }
}
