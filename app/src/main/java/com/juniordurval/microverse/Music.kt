package com.juniordurval.microverse

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process

/**
 * Reproduce la banda sonora de [SpaceJazz] en su propio hilo. La musica se
 * compone al vuelo, asi que no hay archivos de audio en el APK.
 */
class Music(private val prefs: Prefs) {

    private companion object {
        const val SR = 22050
        const val BLOCK = 512
    }

    private val engine = SpaceJazz(SR, (System.nanoTime() and 0xffff).toInt())
    private var track: AudioTrack? = null
    private var thread: Thread? = null
    @Volatile private var running = false
    @Volatile private var available = true

    /** 0..4 son las regiones, [SpaceJazz.MENU] el menu. */
    fun setMood(index: Int) {
        engine.setMood(index)
        if (prefs.musicOn) play() else stop()
    }

    /** La musica se aparta cuando habla la tripulacion. */
    fun duck(on: Boolean) = engine.setDucked(on)

    private fun play() {
        if (running || !available) return
        val t = track ?: try {
            val min = AudioTrack.getMinBufferSize(
                SR, AudioFormat.CHANNEL_OUT_STEREO, AudioFormat.ENCODING_PCM_16BIT
            )
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SR)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(min, BLOCK * 4) * 4)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
                .also {
                    it.setVolume(0.42f)
                    track = it
                }
        } catch (e: Throwable) {
            available = false
            return
        }
        running = true
        try { t.play() } catch (e: Throwable) { running = false; return }
        thread = Thread({
            try { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO) } catch (e: Throwable) { }
            val buf = ShortArray(BLOCK * 2)
            // Un fallo de audio nunca debe cerrar el juego
            try {
                while (running) {
                    engine.render(buf, BLOCK)
                    if (t.write(buf, 0, buf.size) < 0) break
                }
            } catch (e: Throwable) {
                available = false
            }
        }, "microverse-music").also { it.start() }
    }

    fun stop() {
        if (!running) return
        running = false
        try { thread?.join(400) } catch (e: InterruptedException) { }
        thread = null
        try {
            track?.pause()
            track?.flush()
        } catch (e: Throwable) {
        }
    }

    fun release() {
        stop()
        try { track?.release() } catch (e: Throwable) { }
        track = null
    }
}
