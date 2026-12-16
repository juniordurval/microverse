package com.juniordurval.microverse

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Efectos de sonido sintetizados en tiempo de ejecucion: el juego no necesita
 * archivos de audio, lo que mantiene el APK muy liviano.
 */
class Sfx(private val prefs: Prefs) {

    private companion object {
        const val SR = 22050
    }

    private class Voice(val track: AudioTrack)

    private val voices = HashMap<String, Voice>()
    private var available = true
    private val rnd = Random(7)
    private var absorbIndex = 0
    private var pitchStep = 0

    fun prepare() {
        if (!available) return
        try {
            // Escala ascendente: cuanto mas largo el combo, mas agudo suena
            for (i in 0 until 8) {
                val base = 520f * 1.09f.pow(i.toFloat())
                put("absorb$i", sweep(base, base * 1.6f, 0.10f, 0.33f))
            }
            put("rare", sweep(780f, 1560f, 0.26f, 0.40f))
            put("level", arp(floatArrayOf(523f, 659f, 784f), 0.28f))
            put("evolve", arp(floatArrayOf(392f, 523f, 659f, 988f), 0.62f))
            put("impact", noise(0.30f, 0.55f))
            put("death", sweep(420f, 90f, 0.75f, 0.45f))
            put("boost", sweep(260f, 640f, 0.22f, 0.30f))
            put("shield", arp(floatArrayOf(330f, 440f), 0.30f))
            put("break", noise(0.20f, 0.40f))
        } catch (t: Throwable) {
            available = false
        }
    }

    private fun put(key: String, data: ShortArray) {
        val bytes = data.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SR)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        track.write(data, 0, data.size)
        track.setVolume(0.55f)
        voices[key] = Voice(track)
    }

    private fun play(key: String) {
        if (!available || !prefs.soundOn) return
        val v = voices[key] ?: return
        try {
            v.track.stop()
            v.track.reloadStaticData()
            v.track.play()
        } catch (t: Throwable) {
            // Un fallo de audio nunca debe interrumpir la partida.
        }
    }

    // --- Generadores ---

    private fun sweep(f0: Float, f1: Float, dur: Float, decay: Float): ShortArray {
        val n = (SR * dur).toInt()
        val out = ShortArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val f = f0 + (f1 - f0) * t
            phase += 2.0 * PI * f / SR
            val env = exp(-t / decay) * (1f - t * 0.1f)
            val s = sin(phase) * env * 0.8
            out[i] = (s * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun arp(freqs: FloatArray, dur: Float): ShortArray {
        val n = (SR * dur).toInt()
        val out = ShortArray(n)
        val seg = n / freqs.size
        var phase = 0.0
        for (i in 0 until n) {
            val idx = (i / seg).coerceAtMost(freqs.size - 1)
            val f = freqs[idx]
            phase += 2.0 * PI * f / SR
            val local = (i % seg).toFloat() / seg
            val env = exp(-local / 0.3f)
            val s = (sin(phase) * 0.7 + sin(phase * 2.0) * 0.18) * env
            out[i] = (s * Short.MAX_VALUE * 0.8).toInt().toShort()
        }
        return out
    }

    private fun noise(dur: Float, decay: Float): ShortArray {
        val n = (SR * dur).toInt()
        val out = ShortArray(n)
        var low = 0.0
        for (i in 0 until n) {
            val t = i.toFloat() / n
            val white = rnd.nextDouble() * 2.0 - 1.0
            low += (white - low) * 0.12
            val env = exp(-t / decay)
            out[i] = (low * env * Short.MAX_VALUE * 0.9).toInt().toShort()
        }
        return out
    }

    // --- API del juego ---

    /** @param combo cadena actual: sube el tono para que la racha se oiga. */
    fun absorb(kind: Kind, combo: Int) {
        when (kind) {
            Kind.CRYSTAL, Kind.STAR, Kind.COMET, Kind.CHEST, Kind.RIVAL -> play("rare")
            else -> {
                pitchStep = (combo / 4).coerceIn(0, 7)
                play("absorb$pitchStep")
                absorbIndex = pitchStep
            }
        }
    }

    fun levelUp() = play("level")
    fun evolve() = play("evolve")
    fun impact() = play("impact")
    fun death() = play("death")
    fun boost() = play("boost")
    fun shield() = play("shield")
    fun shieldBreak() = play("break")

    fun release() {
        for (v in voices.values) {
            try { v.track.release() } catch (t: Throwable) { }
        }
        voices.clear()
    }
}
