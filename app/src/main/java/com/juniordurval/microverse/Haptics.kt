package com.juniordurval.microverse

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Vibracion. Es la mitad del tacto en un movil: absorber algo grande, recibir
 * un golpe o evolucionar tienen que sentirse en la mano, no solo verse.
 */
class Haptics(context: Context, private val prefs: Prefs) {

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            mgr?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (t: Throwable) {
        null
    }

    private val available: Boolean = vibrator?.hasVibrator() ?: false

    private fun buzz(ms: Long, amplitude: Int) {
        if (!available || !prefs.vibrationOn) return
        val v = vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(ms, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(ms)
            }
        } catch (t: Throwable) {
            // La vibracion nunca debe interrumpir la partida.
        }
    }

    /** Absorber algo pequeno: casi imperceptible. */
    fun tick() = buzz(8L, 50)

    /** Absorber algo grande o un rival. */
    fun pop() = buzz(18L, 120)

    /** Subir de nivel. */
    fun levelUp() = buzz(28L, 160)

    /** Evolucionar de etapa o encontrar un hito. */
    fun big() = buzz(55L, 210)

    /** Recibir un impacto. */
    fun hit() = buzz(45L, 255)

    /** Morir. */
    fun death() {
        if (!available || !prefs.vibrationOn) return
        val v = vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(
                    VibrationEffect.createWaveform(
                        longArrayOf(0, 70, 60, 140), intArrayOf(0, 200, 0, 255), -1
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(longArrayOf(0, 70, 60, 140), -1)
            }
        } catch (t: Throwable) {
        }
    }
}
