package com.juniordurval.microverse

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * NUCLEO: la conciencia del planeta. Habla con la voz que el propio Android
 * trae instalada, asi que da personalidad al juego sin pesar ni un byte y sin
 * depender de un actor de doblaje.
 */
class Narrator(context: Context, private val prefs: Prefs) {

    private var tts: TextToSpeech? = null
    private var available = false
    private var lastSpoke = 0L
    private var counter = 0

    init {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status != TextToSpeech.SUCCESS) return@TextToSpeech
                val engine = tts ?: return@TextToSpeech
                val result = try {
                    engine.setLanguage(Locale("es", "ES"))
                } catch (t: Throwable) {
                    TextToSpeech.LANG_NOT_SUPPORTED
                }
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    val alt = try {
                        engine.setLanguage(Locale("es"))
                    } catch (t: Throwable) {
                        TextToSpeech.LANG_NOT_SUPPORTED
                    }
                    if (alt == TextToSpeech.LANG_MISSING_DATA ||
                        alt == TextToSpeech.LANG_NOT_SUPPORTED
                    ) return@TextToSpeech
                }
                try {
                    engine.setPitch(0.86f)
                    engine.setSpeechRate(1.06f)
                } catch (t: Throwable) {
                }
                available = true
            }
        } catch (t: Throwable) {
            available = false
        }
    }

    /**
     * @param urgent corta lo que se este diciendo. Para avisos que no pueden
     *               esperar, como la supernova.
     */
    fun say(line: String, urgent: Boolean = false) {
        if (!available || !prefs.voiceOn || line.isEmpty()) return
        val now = System.currentTimeMillis()
        // Sin este freno, NUCLEO se vuelve insoportable
        if (!urgent && now - lastSpoke < 3500L) return
        lastSpoke = now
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

    fun stop() {
        try { tts?.stop() } catch (t: Throwable) { }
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

/** Frases de NUCLEO. Secas, cortas y con cierta mala leche. */
object Lines {

    val inicio = arrayOf(
        "Nucleo en linea. A ver cuanto duramos.",
        "Sistemas listos. El universo no lo esta.",
        "Despertando. Otra vez."
    )

    val evolucion = mapOf(
        Stage.PROTOPLANETA to "Protoplaneta. Ya no eres una piedra.",
        Stage.PLANETA_VIVO to "Hay vida en la superficie. Cuidala.",
        Stage.EVOLUCIONADO to "Se han encendido ciudades ahi abajo.",
        Stage.MUNDO_COSMICO to "Mundo cosmico. Ahora el universo te mira a ti."
    )

    val hambre = arrayOf(
        "Nos estamos enfriando.",
        "Necesitamos masa. Ya.",
        "La temperatura del nucleo cae."
    )

    val golpe = arrayOf(
        "Impacto.",
        "Hemos perdido corteza.",
        "Eso ha dolido."
    )

    val muerte = arrayOf(
        "Integridad estructural perdida.",
        "Se acabo. Fue un buen intento.",
        "Nos desarmamos."
    )

    val renacer = "Reconstruyendo. No lo malgastes."
    val supernova = "Supernova. Sal del circulo."
    val mision = "Objetivo cumplido."
    val combo = "Buena racha. No la rompas."
    val frontera = "No tenemos masa para cruzar."

    fun region(name: String) = "Entrando en $name."
    fun hito(name: String) = "Senal detectada. $name."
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
        "La estrella moribunda" to "Lleva mil anos muriendo. No tiene prisa.",
        "El arbol de mundos" to "Algo crecio aqui. Algo enorme.",
        "Corazon del Devorador" to "No deberiamos estar aqui."
    )

    fun lineFor(landmark: String): String = lore[landmark] ?: "Algo antiguo duerme aqui."
}
