package com.juniordurval.microverse

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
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
                pickBestVoice(engine)
                try {
                    // Tono natural y ritmo pausado: un tripulante hablando,
                    // no una maquina leyendo.
                    engine.setPitch(1.0f)
                    engine.setSpeechRate(0.88f)
                } catch (t: Throwable) {
                }
                available = true
            }
        } catch (t: Throwable) {
            available = false
        }
    }

    /**
     * Busca la mejor voz española instalada en el telefono. La diferencia entre
     * la voz por defecto y la de mayor calidad es enorme, y no cuesta nada.
     */
    private fun pickBestVoice(engine: TextToSpeech) {
        try {
            val all: Set<Voice> = engine.voices ?: return
            val spanish = all.filter {
                val lang = it.locale?.language ?: ""
                lang.equals("es", true) && !it.isNetworkConnectionRequired
            }
            val pool = if (spanish.isNotEmpty()) spanish else all.filter {
                (it.locale?.language ?: "").equals("es", true)
            }
            if (pool.isEmpty()) return

            // Mejor calidad; a igualdad, la que no sea "low quality" ni de red
            val best = pool.maxByOrNull { v ->
                var score = v.quality
                if (v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == true) {
                    score -= 1000
                }
                if (v.isNetworkConnectionRequired) score -= 50
                score
            } ?: return
            engine.voice = best
        } catch (t: Throwable) {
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
        if (!urgent && now - lastSpoke < 4200L) return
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

/**
 * La voz de NUCLEO. Copiloto del planeta: lleva despierta mas tiempo del que
 * puede recordar, ha visto nacer y apagarse mundos, y habla despacio. No hace
 * chistes. Observa, acompaña y, sobre todo, sugiere que hacer a continuacion.
 */
object Lines {

    val inicio = arrayOf(
        "Otro comienzo. He perdido la cuenta de cuantos llevo.",
        "Estas hecho del polvo de algo que ya existio. Vamos a ver en que te conviertes.",
        "El universo no te esperaba. Aun asi, aqui estamos.",
        "Despierto contigo. Es lo unico que se hacer."
    )

    val evolucion = mapOf(
        Stage.PROTOPLANETA to "El agua ha encontrado donde quedarse. Ya no eres solo piedra.",
        Stage.PLANETA_VIVO to "Algo respira en tu superficie. No sabe que existes.",
        Stage.EVOLUCIONADO to "Se han encendido luces ahi abajo. Alguien mira el cielo esta noche.",
        Stage.MUNDO_COSMICO to "Tienes anillos. Dentro de mil años alguien los vera desde muy lejos."
    )

    val hambre = arrayOf(
        "El nucleo se enfria. Todo lo que se enfria termina quieto.",
        "Necesitamos masa. El vacio no perdona la quietud.",
        "Estamos encogiendo. Lo noto antes que tu."
    )

    val golpe = arrayOf(
        "Hemos perdido corteza. Se puede recuperar.",
        "Impacto. Sigo aqui.",
        "Eso nos ha quitado años."
    )

    val muerte = arrayOf(
        "Se apaga. Lo que fuimos solo queda en mi registro.",
        "Nos deshacemos. Lo recordare por los dos.",
        "Nada de esto permanecera. Nunca permanece."
    )

    val renacer = "Te he vuelto a montar. No desperdicies esta vez."
    val supernova = "Esa estrella va a morir. Sal del circulo."
    val supervivencia = "La onda nos paso de largo. Hoy no."
    val mision = "Hecho. Queda menos de lo que habia."
    val frontera = "No tenemos masa para cruzar. El vacio tambien pone condiciones."

    fun region(name: String) = "$name. Aqui las reglas son otras."
    fun hito(name: String) = "$name. Llevaba mucho tiempo en silencio."
}

/**
 * El copiloto mira el estado de la partida y dice lo unico util que se puede
 * decir en ese momento. Es lo que hace que el universo se sienta infinito: no
 * hay un guion, hay una lectura de lo que esta pasando.
 */
object Copilot {

    fun hito(name: String, dist: Int) =
        "Senal a $dist unidades. $name. Merece el viaje."

    fun frontera(region: String, falta: Int) =
        "Para entrar en $region nos faltan $falta de masa."

    fun fronteraLista(region: String) =
        "Ya tenemos masa para $region. La frontera esta abierta."

    fun mision(titulo: String, falta: Int) =
        "$titulo. Faltan $falta."

    fun rivalMayor(name: String) =
        "$name nos supera en tamano. Evitalo hasta que crezcamos."

    fun rivalMenor(name: String) =
        "$name es mas pequeno que nosotros. Podemos devorarlo."

    fun rumbo(tipo: String) =
        "Vamos camino de un mundo $tipo. Sigue absorbiendo lo mismo."

    fun rumboCerca(recurso: String, tipo: String) =
        "Un poco mas de $recurso y seremos un mundo $tipo."

    fun cristal(n: Int) =
        "Llevamos $n de cristal. Eso sobrevive a tu muerte: gastalo arriba."

    fun combo(n: Int) =
        "$n seguidas. Mientras no te toquen, todo vale mas."

    fun region(name: String) =
        "Estamos en $name. Lo que aparece aqui no aparece en otro sitio."

    /** Que esperar de cada zona del universo. */
    private val regiones = mapOf(
        "Cinturon de asteroides" to "Roca y polvo. Aqui casi nada puede hacernos daño todavia.",
        "Nebulosa azul" to "Hay corrientes que empujan, y mas agua que en ningun otro sitio.",
        "Zona volcanica" to "Energia por todas partes. Y los meteoritos vienen con ella.",
        "Jardin cosmico" to "Esto estuvo vivo. Parte sigue estandolo.",
        "Vacio infinito" to "Aqui no hay nada. Por eso lo poco que hay vale tanto."
    )

    fun zona(name: String) = regiones[name] ?: "Zona desconocida. Vamos con cuidado."

    /** Como va el planeta y que le falta. */
    fun estado(nombre: String, agua: Int, energia: Int, vida: Int, cristal: Int): String {
        val quien = if (nombre.isEmpty()) "Tu planeta" else nombre
        val min = minOf(agua, energia, vida)
        val falta = when (min) {
            agua -> "agua: los oceanos estan secos"
            energia -> "energia: no podremos impulsarnos"
            else -> "vida: la superficie esta desierta"
        }
        val fuerte = when (maxOf(agua, energia, vida)) {
            agua -> "agua de sobra"
            energia -> "energia de sobra"
            else -> "vida de sobra"
        }
        return "$quien tiene $fuerte, pero le falta $falta."
    }

    fun mejora(nombre: String) =
        "${if (nombre.isEmpty()) "Nuestro mundo" else nombre} va bien. Sigue asi."

    /** Observaciones sin utilidad, solo para que el silencio no pese. */
    val ambiente = arrayOf(
        "Todo lo que absorbes fue antes otra cosa.",
        "He visto encenderse estrellas en este borde. Ninguna sigue ahi.",
        "El polvo que comes es mas viejo que cualquier recuerdo mio.",
        "Hay mundos ahi fuera que nunca vamos a alcanzar. Esta bien.",
        "El vacio no esta vacio. Solo esta lejos de todo.",
        "Giramos. Es lo unico que no hemos dejado de hacer.",
        "Algun dia dejaras de crecer. Todavia no.",
        "Cada cosa que te tragas deja de existir por separado. Ahora es tuya.",
        "Mido el tiempo en vueltas. Llevamos muchas.",
        "No recuerdo el primer planeta que acompañe. Recuerdo que se apago."
    )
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
