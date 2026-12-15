package com.juniordurval.microverse

import android.graphics.Color

/**
 * Las cinco regiones del universo. Cada una cambia el fondo, los pesos de
 * aparicion de objetos y los fenomenos especiales.
 */
class Region(
    val name: String,
    val minLevel: Int,
    val skyTop: Int,
    val skyBottom: Int,
    val nebula: Int,
    val starDensity: Float,
    /** Pesos: dust, water, energy, life, crystal, asteroid, meteor, comet, star, blackhole */
    val weights: IntArray,
    val currentStrength: Float,
    val targetEntities: Int
)

object Regions {

    val ALL = listOf(
        Region(
            name = "Cinturon de asteroides",
            minLevel = 1,
            skyTop = Color.rgb(12, 14, 28),
            skyBottom = Color.rgb(26, 22, 38),
            nebula = Color.argb(40, 120, 110, 180),
            starDensity = 1.0f,
            weights = intArrayOf(40, 12, 12, 10, 2, 18, 5, 2, 0, 0),
            currentStrength = 0f,
            targetEntities = 42
        ),
        Region(
            name = "Nebulosa azul",
            minLevel = 9,
            skyTop = Color.rgb(8, 20, 46),
            skyBottom = Color.rgb(16, 38, 72),
            nebula = Color.argb(54, 70, 140, 230),
            starDensity = 1.2f,
            weights = intArrayOf(30, 22, 16, 10, 3, 12, 7, 4, 1, 0),
            currentStrength = 26f,
            targetEntities = 46
        ),
        Region(
            name = "Zona volcanica",
            minLevel = 19,
            skyTop = Color.rgb(34, 12, 10),
            skyBottom = Color.rgb(58, 24, 14),
            nebula = Color.argb(58, 220, 90, 40),
            starDensity = 0.7f,
            weights = intArrayOf(26, 8, 26, 6, 3, 14, 14, 3, 2, 0),
            currentStrength = 10f,
            targetEntities = 50
        ),
        Region(
            name = "Jardin cosmico",
            minLevel = 31,
            skyTop = Color.rgb(10, 30, 24),
            skyBottom = Color.rgb(18, 52, 40),
            nebula = Color.argb(50, 70, 210, 140),
            starDensity = 1.1f,
            weights = intArrayOf(24, 14, 12, 26, 4, 10, 8, 4, 2, 1),
            currentStrength = 16f,
            targetEntities = 54
        ),
        Region(
            name = "Vacio infinito",
            minLevel = 46,
            skyTop = Color.rgb(6, 4, 14),
            skyBottom = Color.rgb(14, 8, 26),
            nebula = Color.argb(46, 140, 70, 200),
            starDensity = 0.5f,
            weights = intArrayOf(20, 10, 14, 8, 8, 10, 12, 5, 4, 6),
            currentStrength = 34f,
            targetEntities = 58
        )
    )

    fun indexForLevel(level: Int): Int {
        var idx = 0
        for (i in ALL.indices) if (level >= ALL[i].minLevel) idx = i
        return idx
    }

    fun forLevel(level: Int): Region {
        var found = ALL[0]
        for (r in ALL) if (level >= r.minLevel) found = r
        return found
    }
}

/** Las cinco etapas de evolucion del planeta. */
enum class Stage(val title: String, val minLevel: Int) {
    ASTEROIDE("Asteroide", 1),
    PROTOPLANETA("Protoplaneta", 6),
    PLANETA_VIVO("Planeta vivo", 16),
    EVOLUCIONADO("Planeta evolucionado", 31),
    MUNDO_COSMICO("Mundo cosmico", 51);

    companion object {
        fun forLevel(level: Int): Stage {
            var s = ASTEROIDE
            for (v in values()) if (level >= v.minLevel) s = v
            return s
        }
    }
}
