package com.juniordurval.microverse

import kotlin.math.pow

/**
 * Mejoras permanentes que se compran con cristal cosmico entre partidas.
 * Son la razon para volver a jugar: cada partida deja al planeta mas fuerte
 * para la siguiente.
 */
enum class Upgrade(
    val id: String,
    val title: String,
    val desc: String,
    val maxLevel: Int,
    private val baseCost: Int
) {
    GRAVEDAD("grav", "Campo gravitacional", "Atrae recursos desde mas lejos", 5, 8),
    VELOCIDAD("vel", "Propulsion", "El planeta se mueve mas rapido", 5, 7),
    ESCUDO("esc", "Escudo reforzado", "Dura mas y cuesta menos energia", 4, 10),
    NUCLEO("nuc", "Nucleo denso", "Empiezas la partida mas grande", 4, 12),
    RENACER("ren", "Renacer", "Vuelves a la vida al ser destruido", 2, 28);

    fun cost(level: Int): Int = (baseCost * 1.85.pow(level.toDouble())).toInt()

    /** Texto del efecto actual, para la tienda. */
    fun effect(level: Int): String = when (this) {
        GRAVEDAD -> "+" + (level * 9) + "% de alcance"
        VELOCIDAD -> "+" + (level * 7) + "% de velocidad"
        ESCUDO -> (6 + level * 2) + " s  ·  " + (14 - level * 2) + " de energia"
        NUCLEO -> "masa inicial x" + String.format("%.1f", 1f + level * 0.55f)
        RENACER -> if (level == 0) "sin renacimientos" else level.toString() + " por partida"
    }
}
