package com.juniordurval.microverse

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import java.util.Locale

/**
 * La voz de LIRA, la oficial de navegacion. Usa el motor de voz que el propio
 * Android trae instalado, pero elige la voz mas natural disponible en espanol
 * y habla a ritmo de conversacion. Todo lo que dice tambien queda escrito en
 * pantalla, para quien juega sin sonido.
 */
class Narrator(context: Context, private val prefs: Prefs) {

    private var tts: TextToSpeech? = null
    @Volatile private var available = false
    private var lastSpoke = 0L
    private var counter = 0
    private var pending: String? = null
    @Volatile private var speaking = 0

    /** Lo ultimo que dijo, para el subtitulo. */
    @Volatile var caption = ""; private set
    @Volatile var captionAt = 0L; private set

    /** Se llama al empezar y terminar de hablar: la musica se aparta. */
    var onSpeaking: ((Boolean) -> Unit)? = null

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status != TextToSpeech.SUCCESS) return@TextToSpeech
                val engine = tts ?: return@TextToSpeech
                if (!pickVoice(engine)) return@TextToSpeech
                try {
                    // Ritmo de conversacion: ni robot grave ni locutor acelerado
                    engine.setPitch(1.04f)
                    engine.setSpeechRate(1.0f)
                } catch (t: Throwable) {
                }
                try {
                    engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            speaking++
                            onSpeaking?.invoke(true)
                        }

                        override fun onDone(utteranceId: String?) = finished()

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) = finished()

                        override fun onStop(utteranceId: String?, interrupted: Boolean) = finished()
                    })
                } catch (t: Throwable) {
                }
                available = true
                pending?.let { say(it, true) }
                pending = null
            }
        } catch (t: Throwable) {
            available = false
        }
    }

    private fun finished() {
        speaking = (speaking - 1).coerceAtLeast(0)
        if (speaking == 0) onSpeaking?.invoke(false)
    }

    /**
     * Busca la voz en espanol de mas calidad que funcione sin conexion.
     * Prefiere el espanol latinoamericano y cae al de Espana si no hay otro.
     */
    private fun pickVoice(engine: TextToSpeech): Boolean {
        val best: Voice? = try {
            engine.voices
                ?.filter { v ->
                    v.locale.language == "es" &&
                        !v.isNetworkConnectionRequired &&
                        v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) != true
                }
                ?.maxByOrNull { v ->
                    val country = when (v.locale.country) {
                        "US", "MX", "419", "CO", "AR", "CL", "PE", "VE", "DO", "HN" -> 60
                        "ES" -> 20
                        else -> 40
                    }
                    v.quality + country - v.latency / 10
                }
        } catch (t: Throwable) {
            null
        }
        if (best != null) {
            try {
                if (engine.setVoice(best) == TextToSpeech.SUCCESS) return true
            } catch (t: Throwable) {
            }
        }
        for (loc in arrayOf(Locale("es", "US"), Locale("es", "MX"), Locale("es", "ES"), Locale("es"))) {
            val r = try { engine.setLanguage(loc) } catch (t: Throwable) { TextToSpeech.LANG_NOT_SUPPORTED }
            if (r != TextToSpeech.LANG_MISSING_DATA && r != TextToSpeech.LANG_NOT_SUPPORTED) return true
        }
        return false
    }

    /**
     * @param urgent corta lo que se este diciendo. Para avisos que no pueden
     *               esperar, como la supernova.
     */
    fun say(line: String, urgent: Boolean = false) {
        if (line.isEmpty()) return
        val now = System.currentTimeMillis()
        // Sin este freno, la tripulacion no se callaria nunca
        if (!urgent && now - lastSpoke < 4200L) return
        lastSpoke = now
        caption = line
        captionAt = now
        if (!prefs.voiceOn) return
        if (!available) {
            pending = line
            return
        }
        val engine = tts ?: return
        try {
            counter++
            engine.speak(
                line,
                if (urgent) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD,
                null,
                "mv$counter"
            )
        } catch (t: Throwable) {
        }
    }

    /** Segundos que lleva el subtitulo en pantalla. */
    fun captionAge(): Float = (System.currentTimeMillis() - captionAt) / 1000f

    /** Cuanto debe quedarse el subtitulo: lo que tarda en leerse. */
    fun captionLife(): Float = 3f + caption.length * 0.062f

    fun clearCaption() {
        caption = ""
    }

    fun stop() {
        try { tts?.stop() } catch (t: Throwable) { }
        speaking = 0
        onSpeaking?.invoke(false)
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (t: Throwable) {
        }
        tts = null
        available = false
    }
}

/** Los rivales dejan de ser bolas y pasan a tener nombre. */
object Rivals {

    val names = arrayOf(
        "Korvax", "Tharn", "Ombra", "Velkir",
        "Draas", "Nyx", "Zepho", "Morvan"
    )

    private val taunts = arrayOf(
        "Este sector es mio.",
        "Apartate.",
        "Te he visto crecer. Ya no creces mas.",
        "Esa masa me pertenece.",
        "No eres el unico aqui."
    )

    fun name(i: Int): String = names[((i % names.size) + names.size) % names.size]

    fun taunt(i: Int): String = taunts[((i % taunts.size) + taunts.size) % taunts.size]
}

/** Cada hito tiene quien lo guarde, y algo que decir. */
object Guardians {

    private val lore = mapOf(
        "Nucleo de la primera roca" to "La primera piedra que giro aqui. Todo empezo con ella.",
        "Estacion abandonada Kalix" to "Kalix dejo de responder hace seiscientos anos.",
        "La estrella moribunda" to "Una gigante roja. Asi terminara nuestro Sol.",
        "El arbol de mundos" to "Planetas unidos por puentes de gas y polvo.",
        "Corazon del Devorador" to "Un agujero negro supermasivo. El borde de lo explorable."
    )

    fun lineFor(landmark: String): String = lore[landmark] ?: "Algo antiguo duerme aqui."
}
