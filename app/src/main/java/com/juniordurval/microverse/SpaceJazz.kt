package com.juniordurval.microverse

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Banda sonora generativa: jazz espacial tranquilo que se compone mientras
 * juegas. Piano electrico, contrabajo, escobillas, vibrafono y un colchon de
 * sintetizador, todo sintetizado aqui mismo. No hay grabaciones ni archivos:
 * la musica es original del juego y no tiene derechos de terceros.
 *
 * No depende de Android para poder escucharse y probarse fuera del telefono.
 * La salida es estereo intercalado (izquierda, derecha, izquierda, ...).
 */
class SpaceJazz(private val sr: Int, seed: Int = 17) {

    class Chord(val root: Int, val voicing: IntArray, val scale: IntArray)

    class Mood(
        val bpm: Float,
        /** Cuantos tiempos dura cada acorde. */
        val beatsPerChord: Int,
        val chords: Array<Chord>,
        /** 0..1: presencia de la bateria con escobillas. */
        val drums: Float,
        /** Bajo caminante (negras) o a dos tiempos (blancas). */
        val walk: Boolean,
        /** 0..1: cuanto toca el vibrafono. */
        val melody: Float,
        /** 0..1: colchon de sintetizador, el sonido del espacio. */
        val pad: Float,
        /** 0..1: destellos agudos con mucha reverberacion. */
        val sparkle: Float,
        /** Cola de la reverberacion: 0.78 sala, 0.88 catedral. */
        val room: Float
    )

    companion object {
        private val MAJ9 = intArrayOf(4, 7, 11, 14)
        private val MIN9 = intArrayOf(3, 7, 10, 14)
        private val DOM13 = intArrayOf(4, 10, 14, 21)
        private val DOM7B9 = intArrayOf(4, 10, 13, 19)
        private val LYD = intArrayOf(4, 11, 14, 18)
        private val AUG7 = intArrayOf(4, 8, 10, 14)
        private val SUS = intArrayOf(5, 10, 14, 19)

        private val P_MAJ = intArrayOf(0, 2, 4, 7, 9)
        private val P_MIN = intArrayOf(0, 3, 5, 7, 10)
        private val P_DOM = intArrayOf(0, 2, 4, 7, 9, 10)
        private val P_LYD = intArrayOf(0, 2, 4, 6, 7, 11)

        // Notas: C=0, C#=1, D=2 ... B=11
        private fun maj9(r: Int) = Chord(r, MAJ9, P_MAJ)
        private fun min9(r: Int) = Chord(r, MIN9, P_MIN)
        private fun dom13(r: Int) = Chord(r, DOM13, P_DOM)
        private fun dom7b9(r: Int) = Chord(r, DOM7B9, P_DOM)
        private fun lyd(r: Int) = Chord(r, LYD, P_LYD)
        private fun aug7(r: Int) = Chord(r, AUG7, P_DOM)
        private fun sus(r: Int) = Chord(r, SUS, P_DOM)

        /** Una por region, en el mismo orden que [Regions.ALL], y la del menu al final. */
        val MOODS = arrayOf(
            // Cinturon de asteroides: el clasico ii-V-I, sereno y con swing
            Mood(84f, 4, arrayOf(min9(2), dom13(7), maj9(0), dom7b9(9)),
                drums = 0.8f, walk = true, melody = 0.5f, pad = 0.3f, sparkle = 0.12f, room = 0.80f),
            // Nebulosa azul: flotante, acordes que bajan como gas que se asienta
            Mood(70f, 8, arrayOf(lyd(5), min9(4), min9(2), maj9(0)),
                drums = 0.45f, walk = false, melody = 0.42f, pad = 0.75f, sparkle = 0.5f, room = 0.86f),
            // Zona volcanica: menor, mas pulso, algo de tension
            Mood(88f, 4, arrayOf(min9(0), min9(5), maj9(8), aug7(7)),
                drums = 1f, walk = true, melody = 0.55f, pad = 0.22f, sparkle = 0.05f, room = 0.78f),
            // Jardin cosmico: calido, luminoso
            Mood(76f, 4, arrayOf(maj9(3), maj9(8), min9(5), dom13(10)),
                drums = 0.7f, walk = true, melody = 0.6f, pad = 0.45f, sparkle = 0.28f, room = 0.82f),
            // Vacio infinito: casi sin pulso, mucho espacio entre las notas
            Mood(60f, 8, arrayOf(min9(9), lyd(5), min9(2), sus(4)),
                drums = 0.18f, walk = false, melody = 0.3f, pad = 1f, sparkle = 0.75f, room = 0.88f),
            // Menu: el bar de la estacion espacial antes de despegar
            Mood(72f, 4, arrayOf(maj9(10), min9(7), maj9(3), dom13(5)),
                drums = 0.55f, walk = false, melody = 0.5f, pad = 0.5f, sparkle = 0.3f, room = 0.83f)
        )
        const val MENU = 5

        private const val EP = 0
        private const val BASS = 1
        private const val VIBES = 2
        private const val PAD = 3
        private const val RIDE = 4
        private const val BRUSH = 5
        private const val KICK = 6
        private const val SPARK = 7

        private const val TABLE = 4096
        private val SINE = FloatArray(TABLE + 1) { sin(2.0 * PI * it / TABLE).toFloat() }

        fun midiToHz(m: Float): Float = 440f * 2f.pow((m - 69f) / 12f)
    }

    // ------------------------------------------------------------------
    // Voces
    // ------------------------------------------------------------------

    private class Voice {
        var active = false
        var kind = 0
        var freq = 0f
        var phase = 0f
        var phase2 = 0f
        var t = 0
        var vel = 0f
        var panL = 1f
        var panR = 1f
        var send = 0f
        var released = false
        var relAt = 0
        var relTime = 0.1f
        var env = 0f
        var lp = 0f
        var lp2 = 0f
    }

    private val voices = Array(40) { Voice() }
    private val rnd = Random(seed)
    private var noiseState = 0x2545F491

    private fun sine(phase: Float): Float {
        val x = phase * TABLE
        val fl = kotlin.math.floor(x)
        // La mascara mantiene el indice dentro de la tabla pase lo que pase
        val i = fl.toInt() and (TABLE - 1)
        val f = x - fl
        return SINE[i] + (SINE[i + 1] - SINE[i]) * f
    }

    private fun noise(): Float {
        var x = noiseState
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        noiseState = x
        return (x and 0xFFFF) / 32768f - 1f
    }

    private fun start(kind: Int, freq: Float, vel: Float, pan: Float, send: Float): Voice {
        var v: Voice? = null
        for (c in voices) if (!c.active) { v = c; break }
        if (v == null) {
            // Sin huecos: se roba la voz mas vieja
            var oldest = voices[0]
            for (c in voices) if (c.t > oldest.t) oldest = c
            v = oldest
        }
        v.active = true
        v.kind = kind
        v.freq = freq
        v.phase = rnd.nextFloat()
        v.phase2 = 0f
        v.t = 0
        v.vel = vel
        val p = pan.coerceIn(-1f, 1f)
        v.panL = if (p > 0f) 1f - p * 0.8f else 1f
        v.panR = if (p < 0f) 1f + p * 0.8f else 1f
        v.send = send
        v.released = false
        v.relAt = 0
        v.relTime = 0.1f
        v.env = 0f
        v.lp = 0f
        v.lp2 = 0f
        return v
    }

    private fun releaseKind(kind: Int, time: Float) {
        for (v in voices) {
            if (v.active && v.kind == kind && !v.released) {
                v.released = true
                v.relAt = v.t
                v.relTime = time
            }
        }
    }

    // ------------------------------------------------------------------
    // Composicion
    // ------------------------------------------------------------------

    @Volatile private var requestedMood = MENU
    private var mood = MOODS[MENU]
    private var moodIndex = MENU
    private var chordIndex = -1
    private var eighth = 0
    private var samplesToNext = 0
    private var offbeatNext = false
    private var compPattern = intArrayOf(0)
    private var lastBass = 40
    private var melodyNote = 76
    private var phraseLeft = 0
    private var restLeft = 4

    private var gain = 0f
    private var fadingOut = false
    @Volatile private var duckTarget = 1f
    private var duck = 1f
    private var started = false

    /** Cambia la musica a la de una region (0..4) o a la del menu. */
    fun setMood(index: Int) {
        requestedMood = index.coerceIn(0, MOODS.size - 1)
    }

    /** Baja la musica mientras habla la tripulacion. */
    fun setDucked(ducked: Boolean) {
        duckTarget = if (ducked) 0.42f else 1f
    }

    private val chord: Chord get() = mood.chords[chordIndex.coerceAtLeast(0) % mood.chords.size]

    private fun nextChord(): Chord = mood.chords[(chordIndex + 1) % mood.chords.size]

    private fun bassMidi(pc: Int): Int = 40 + Math.floorMod(pc - 4, 12)

    /** Coloca la nota dentro de una franja comoda para que los acordes no salten. */
    private fun fold(n: Int, lo: Int, hi: Int): Int {
        var x = n
        while (x < lo) x += 12
        while (x >= hi) x -= 12
        return x
    }

    private fun beatSamples(): Float = sr * 60f / mood.bpm

    private val patterns = arrayOf(
        intArrayOf(0),
        intArrayOf(0, 5),
        intArrayOf(0, 3),
        intArrayOf(1, 4),
        intArrayOf(0, 7),
        intArrayOf(3, 6),
        intArrayOf(0, 3, 6)
    )

    private fun onEighth() {
        val perChord = mood.beatsPerChord * 2
        val pos = eighth % perChord
        val inBar = eighth % 8
        val onBeat = eighth % 2 == 0

        if (pos == 0) {
            chordIndex++
            compPattern = patterns[rnd.nextInt(patterns.size)]
            playPad()
        }

        // Piano electrico: comping con aire
        if (compPattern.contains(inBar) && rnd.nextFloat() < 0.9f) {
            releaseKind(EP, 0.12f)
            val c = chord
            val vel = 0.55f + rnd.nextFloat() * 0.3f
            for ((i, iv) in c.voicing.withIndex()) {
                val n = fold(c.root + iv, 53, 70)
                val pan = -0.35f + i * 0.22f
                start(EP, midiToHz(n.toFloat()), vel, pan, 0.35f)
            }
        }

        // Contrabajo
        val bassBeat = if (mood.walk) onBeat else (inBar == 0 || inBar == 4)
        if (bassBeat) playBass(pos, perChord)

        // Bateria con escobillas
        val d = mood.drums
        if (d > 0.05f) {
            val beat = inBar / 2
            if (onBeat && rnd.nextFloat() < 0.55f + d * 0.45f) {
                start(RIDE, 0f, 0.5f * d * (0.8f + rnd.nextFloat() * 0.3f), 0.35f, 0.2f)
            }
            if (!onBeat && (beat == 1 || beat == 3) && rnd.nextFloat() < 0.4f + d * 0.6f) {
                start(RIDE, 0f, 0.32f * d, 0.35f, 0.2f)
            }
            if (onBeat && (beat == 1 || beat == 3)) {
                start(BRUSH, 0f, 0.55f * d, -0.2f, 0.25f)
            }
            if (inBar == 0 && rnd.nextFloat() < 0.5f + d * 0.4f) {
                start(KICK, 0f, 0.55f * d, 0f, 0.05f)
            }
            if (inBar == 5 && rnd.nextFloat() < 0.18f * d) {
                start(KICK, 0f, 0.35f * d, 0f, 0.05f)
            }
        }

        playMelody()

        if (rnd.nextFloat() < mood.sparkle * 0.05f) {
            val c = chord
            val deg = c.scale[rnd.nextInt(c.scale.size)]
            val n = fold(c.root + deg, 84, 96)
            start(SPARK, midiToHz(n.toFloat()), 0.22f + rnd.nextFloat() * 0.12f, rnd.nextFloat() * 2f - 1f, 0.9f)
        }
    }

    private fun playPad() {
        if (mood.pad < 0.05f) return
        releaseKind(PAD, 2.2f)
        val c = chord
        val notes = intArrayOf(
            fold(c.root, 48, 60),
            fold(c.root + c.voicing[1], 55, 67),
            fold(c.root + c.voicing[3], 62, 74)
        )
        for ((i, n) in notes.withIndex()) {
            start(PAD, midiToHz(n.toFloat()), 0.32f * mood.pad, -0.6f + i * 0.6f, 0.7f)
        }
    }

    private fun playBass(pos: Int, perChord: Int) {
        val c = chord
        val root = bassMidi(c.root)
        val beatsLeft = (perChord - pos) / 2
        val target = when {
            pos == 0 -> root
            beatsLeft == 1 && mood.walk -> {
                // Nota de aproximacion: medio tono hacia la raiz que viene
                val next = bassMidi(nextChord().root)
                if (rnd.nextBoolean()) next - 1 else next + 1
            }
            else -> {
                val opts = intArrayOf(0, c.voicing[0], 7, c.voicing[2] % 12, 12)
                root + opts[rnd.nextInt(opts.size)]
            }
        }
        lastBass = target
        releaseKind(BASS, 0.06f)
        start(BASS, midiToHz(target.toFloat()), 0.85f + rnd.nextFloat() * 0.15f, 0f, 0.08f)
    }

    private fun playMelody() {
        if (restLeft > 0) {
            if (eighth % 8 == 7) restLeft--
            return
        }
        if (phraseLeft <= 0) {
            phraseLeft = 4 + rnd.nextInt(6)
        }
        val chance = 0.22f + mood.melody * 0.45f
        if (rnd.nextFloat() > chance) return
        val c = chord
        // Busca la nota de la escala mas cercana a la anterior y da un paso
        val cands = IntArray(c.scale.size * 3)
        var k = 0
        for (oct in 0..2) for (deg in c.scale) {
            cands[k++] = c.root + deg + 60 + oct * 12
        }
        var best = 0
        for (i in 1 until k) if (abs(cands[i] - melodyNote) < abs(cands[best] - melodyNote)) best = i
        val step = when (rnd.nextInt(6)) {
            0 -> -2; 1, 2 -> -1; 3, 4 -> 1; else -> 2
        }
        var idx = (best + step).coerceIn(0, k - 1)
        if (cands[idx] < 67) idx = (idx + 2).coerceAtMost(k - 1)
        if (cands[idx] > 86) idx = (idx - 3).coerceAtLeast(0)
        melodyNote = cands[idx]
        releaseKind(VIBES, 0.5f)
        start(VIBES, midiToHz(melodyNote.toFloat()), 0.35f + rnd.nextFloat() * 0.2f, 0.4f, 0.5f)
        phraseLeft--
        if (phraseLeft <= 0) restLeft = 1 + rnd.nextInt(3)
    }

    // ------------------------------------------------------------------
    // Reverberacion (Freeverb simplificado) y salida
    // ------------------------------------------------------------------

    private inner class Comb(len: Int) {
        val buf = FloatArray(len)
        var i = 0
        var store = 0f
        fun process(x: Float, fb: Float, damp: Float): Float {
            val y = buf[i]
            store = y * (1f - damp) + store * damp
            buf[i] = x + store * fb
            if (++i >= buf.size) i = 0
            return y
        }
    }

    private inner class AllPass(len: Int) {
        val buf = FloatArray(len)
        var i = 0
        fun process(x: Float): Float {
            val b = buf[i]
            val y = -x + b
            buf[i] = x + b * 0.5f
            if (++i >= buf.size) i = 0
            return y
        }
    }

    private val scaleR = sr / 44100f
    private val combsL = intArrayOf(1116, 1188, 1277, 1356).map { Comb((it * scaleR).toInt()) }
    private val combsR = intArrayOf(1139, 1211, 1300, 1379).map { Comb((it * scaleR).toInt()) }
    private val apL = intArrayOf(556, 441).map { AllPass((it * scaleR).toInt()) }
    private val apR = intArrayOf(579, 464).map { AllPass((it * scaleR).toInt()) }

    private var toneL = 0f
    private var toneR = 0f
    private var dcInL = 0f
    private var dcInR = 0f
    private var dcOutL = 0f
    private var dcOutR = 0f
    private var tremPhase = 0f

    private fun voiceSample(v: Voice): Float {
        val t = v.t.toFloat() / sr
        val inc = v.freq / sr
        var s: Float
        var env: Float
        when (v.kind) {
            EP -> {
                // Piano electrico por FM: el golpe brillante se apaga y queda la campana
                val index = 1.5f * v.vel * exp(-t / 0.2f) + 0.22f
                v.phase2 += inc
                v.phase += inc
                s = sine(v.phase + index * sine(v.phase2) * 0.16f)
                s += 0.12f * v.vel * exp(-t / 0.04f) * sine(v.phase * 7f)
                env = (t / 0.004f).coerceAtMost(1f) * exp(-t / 2.2f) * v.vel * 0.24f
            }
            BASS -> {
                v.phase += inc
                s = sine(v.phase) + 0.45f * sine(v.phase * 2f) + 0.16f * sine(v.phase * 3f)
                env = (t / 0.008f).coerceAtMost(1f) * exp(-t / 0.75f) * v.vel * 0.34f
            }
            VIBES -> {
                v.phase += inc
                s = sine(v.phase) + 0.25f * exp(-t / 0.3f) * sine(v.phase * 4f)
                val motor = 1f - 0.28f * (0.5f + 0.5f * sine(t * 5.4f))
                env = (t / 0.003f).coerceAtMost(1f) * exp(-t / 1.5f) * motor * v.vel * 0.26f
            }
            PAD -> {
                v.phase += inc
                v.phase2 += inc * 1.0045f
                s = 0.5f * (sine(v.phase) + sine(v.phase2)) + 0.18f * sine(v.phase * 2f + 0.25f)
                val lfo = 0.75f + 0.25f * sine(t * 0.13f + v.freq * 0.01f)
                env = (t / 1.8f).coerceAtMost(1f) * lfo * v.vel * 0.22f
            }
            RIDE -> {
                // Platillo: ruido agudo con un brillo metalico encima
                val n = noise()
                v.lp += (n - v.lp) * 0.45f
                val hp = n - v.lp
                v.phase += 3170f / sr
                v.phase2 += 4730f / sr
                val metal = sine(v.phase) * sine(v.phase2)
                s = hp * 0.7f + metal * 0.35f
                env = exp(-t / 0.26f) * (t / 0.002f).coerceAtMost(1f) * v.vel * 0.14f
            }
            BRUSH -> {
                val n = noise()
                v.lp += (n - v.lp) * 0.3f
                v.lp2 += (v.lp - v.lp2) * 0.08f
                s = v.lp - v.lp2
                env = (t / 0.03f).coerceAtMost(1f) * exp(-t / 0.13f) * v.vel * 0.5f
            }
            KICK -> {
                val f = 48f + 70f * exp(-t / 0.03f)
                v.phase += f / sr
                s = sine(v.phase)
                env = (t / 0.002f).coerceAtMost(1f) * exp(-t / 0.16f) * v.vel * 0.5f
            }
            else -> {
                v.phase += inc
                s = sine(v.phase) + 0.3f * sine(v.phase * 2.003f)
                env = (t / 0.01f).coerceAtMost(1f) * exp(-t / 2.4f) * v.vel * 0.16f
            }
        }
        if (v.released) {
            val rt = (v.t - v.relAt).toFloat() / sr
            env *= exp(-rt / v.relTime)
            if (rt > v.relTime * 7f) v.active = false
        }
        if (t > 14f) v.active = false
        if (v.phase > 1f) v.phase -= v.phase.toInt()
        if (v.phase2 > 1f) v.phase2 -= v.phase2.toInt()
        v.env = env
        v.t++
        return s * env
    }

    /**
     * Llena [out] con [frames] muestras estereo intercaladas.
     * Se llama desde el hilo de audio, nunca desde el del juego.
     */
    fun render(out: ShortArray, frames: Int) {
        if (!started) {
            started = true
            moodIndex = requestedMood
            mood = MOODS[moodIndex]
            samplesToNext = 0
        }
        val room = mood.room
        for (i in 0 until frames) {
            // Cambio de ambiente: se apaga, cambia de tema y vuelve a entrar
            if (requestedMood != moodIndex && !fadingOut) fadingOut = true
            if (fadingOut) {
                gain -= 1f / (sr * 1.2f)
                if (gain <= 0f) {
                    gain = 0f
                    fadingOut = false
                    moodIndex = requestedMood
                    mood = MOODS[moodIndex]
                    chordIndex = -1
                    eighth = 0
                    samplesToNext = 0
                    offbeatNext = false
                    restLeft = 2
                    releaseKind(PAD, 1.5f)
                    releaseKind(EP, 0.3f)
                }
            } else if (gain < 1f) {
                gain = (gain + 1f / (sr * 2.5f)).coerceAtMost(1f)
            }
            duck += (duckTarget - duck) * 0.0004f

            if (!fadingOut) {
                if (samplesToNext <= 0) {
                    onEighth()
                    // Swing: la corchea de tiempo dura mas que la de contratiempo
                    val beat = beatSamples()
                    samplesToNext += (if (eighth % 2 == 0) beat * 0.64f else beat * 0.36f).toInt()
                    eighth++
                }
                samplesToNext--
            }

            var dl = 0f
            var dr = 0f
            var wet = 0f
            tremPhase += 4.2f / sr
            if (tremPhase > 1f) tremPhase -= 1f
            val trem = sine(tremPhase)
            for (v in voices) {
                if (!v.active) continue
                val s = voiceSample(v)
                var l = s * v.panL
                var r = s * v.panR
                if (v.kind == EP) {
                    // El tremolo estereo del piano electrico
                    l *= 1f - 0.22f * (0.5f + 0.5f * trem)
                    r *= 1f - 0.22f * (0.5f - 0.5f * trem)
                }
                dl += l
                dr += r
                wet += s * v.send
            }

            val input = wet * 0.05f
            var rl = 0f
            var rr = 0f
            for (c in combsL) rl += c.process(input, room, 0.3f)
            for (c in combsR) rr += c.process(input, room, 0.3f)
            for (a in apL) rl = a.process(rl)
            for (a in apR) rr = a.process(rr)

            var l = (dl + rl * 0.9f) * gain * duck
            var r = (dr + rr * 0.9f) * gain * duck
            // Calidez: un filtro suave quita el filo digital
            toneL += (l - toneL) * 0.62f
            toneR += (r - toneR) * 0.62f
            // Quita la componente continua para no empujar el altavoz
            dcOutL = toneL - dcInL + 0.995f * dcOutL
            dcInL = toneL
            dcOutR = toneR - dcInR + 0.995f * dcOutR
            dcInR = toneR
            l = soft(dcOutL * 0.9f)
            r = soft(dcOutR * 0.9f)
            out[i * 2] = (l * 32000f).toInt().coerceIn(-32767, 32767).toShort()
            out[i * 2 + 1] = (r * 32000f).toInt().coerceIn(-32767, 32767).toShort()
        }
    }

    /** Saturacion suave: nunca recorta de golpe. */
    private fun soft(x: Float): Float {
        val c = x.coerceIn(-3f, 3f)
        return c * (27f + c * c) / (27f + 9f * c * c)
    }
}
