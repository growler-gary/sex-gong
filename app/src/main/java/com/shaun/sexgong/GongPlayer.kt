package com.shaun.sexgong

import android.content.Context
import android.media.MediaPlayer
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object GongPlayer {
    @Volatile private var player: MediaPlayer? = null

    fun play(context: Context) {
        runCatching {
            player?.release()
            val mp = MediaPlayer.create(context.applicationContext, R.raw.classic_gong)
            player = mp
            mp?.setOnCompletionListener {
                it.release()
                if (player === it) player = null
            }
            mp?.start()
        }
        vibrate(context)
    }

    private fun vibrate(context: Context) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(VibratorManager::class.java)
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(
                    VibrationEffect.createWaveform(longArrayOf(0, 40, 60, 120), -1)
                )
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(200)
            }
        }
    }
}
