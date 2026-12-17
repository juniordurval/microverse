package com.juniordurval.microverse

import android.graphics.Color
import kotlin.random.Random

/**
 * Regla aleatoria que cambia las reglas de una partida entera. Es la pieza que
 * hace que dos partidas seguidas no se parezcan: no añade contenido nuevo,
 * reconfigura el que ya hay.
 */
enum class Mutator(
    val title: String,
    val desc: String,
    val color: Int
) {
    NINGUNO("Universo estable", "Sin alteraciones.", Color.rgb(150, 155, 180)),

    FRAGIL(
        "Cascara fina",
        "Recibes el doble de dano, pero ganas el doble de cristal.",
        Color.rgb(242, 86, 72)
    ),
    VELOZ(
        "Universo acelerado",
        "Todo se mueve un 45% mas rapido. Tu tambien.",
        Color.rgb(245, 195, 59)
    ),
    HAMBRE(
        "Hambre voraz",
        "Te enfrias tres veces mas rapido, pero todo alimenta el doble.",
        Color.rgb(255, 140, 60)
    ),
    VETA(
        "Veta rica",
        "El universo esta sembrado de cristal y casi sin polvo.",
        Color.rgb(181, 105, 245)
    ),
    ENJAMBRE(
        "Enjambre",
        "El doble de planetas rivales, y llegan antes.",
        Color.rgb(255, 104, 96)
    ),
    DILUVIO(
        "Diluvio cosmico",
        "Cae de todo sin parar: recursos y meteoritos por igual.",
        Color.rgb(59, 163, 242)
    ),
    OSCURIDAD(
        "Oscuridad",
        "Ves mucho menos. La brujula es tu unica guia.",
        Color.rgb(120, 110, 190)
    ),
    COLOSO(
        "Coloso",
        "Empiezas cuatro veces mas grande, pero nada pequeno te alimenta.",
        Color.rgb(178, 182, 196)
    );

    companion object {
        /** Una de cada cinco partidas sale limpia; el resto, alterada. */
        fun roll(rnd: Random): Mutator {
            if (rnd.nextFloat() < 0.2f) return NINGUNO
            val list = values().filter { it != NINGUNO }
            return list[rnd.nextInt(list.size)]
        }
    }
}
