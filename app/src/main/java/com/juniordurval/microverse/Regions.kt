package com.juniordurval.microverse

import android.graphics.Color

/**
 * Las cinco regiones del universo. Cada una cambia el fondo, los pesos de
 * aparicion de objetos y los fenomenos especiales.
 */
class Region(
    val name: String,
    val minLevel: Int,
    /** Distancia al origen a la que empieza este anillo del universo. */
    val innerRadius: Float,
    /** Masa minima para poder cruzar su frontera. */
    val gateMass: Float,
    /** Nombre del hito que esconde en su interior. */
    val landmark: String,
    val skyTop: Int,
    val skyBottom: Int,
    val nebula: Int,
    /** Paleta de la nebulosa: fondo profundo, cuerpo y filamentos encendidos. */
    val neb1: Int,
    val neb2: Int,
    val neb3: Int,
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
            neb1 = Color.rgb(16, 14, 40),
            neb2 = Color.rgb(86, 56, 150),
            neb3 = Color.rgb(226, 158, 110),
            innerRadius = 0f,
            gateMass = 0f,
            landmark = "Nucleo de la primera roca",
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
            neb1 = Color.rgb(8, 24, 64),
            neb2 = Color.rgb(34, 118, 214),
            neb3 = Color.rgb(150, 232, 255),
            innerRadius = 6000f,
            gateMass = 6f,
            landmark = "Estacion abandonada Kalix",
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
            neb1 = Color.rgb(40, 10, 16),
            neb2 = Color.rgb(188, 54, 36),
            neb3 = Color.rgb(255, 196, 86),
            innerRadius = 15000f,
            gateMass = 22f,
            landmark = "La estrella moribunda",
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
            neb1 = Color.rgb(8, 34, 32),
            neb2 = Color.rgb(30, 150, 118),
            neb3 = Color.rgb(176, 246, 150),
            innerRadius = 26000f,
            gateMass = 90f,
            landmark = "El arbol de mundos",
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
            neb1 = Color.rgb(12, 6, 26),
            neb2 = Color.rgb(118, 34, 168),
            neb3 = Color.rgb(226, 150, 255),
            innerRadius = 40000f,
            gateMass = 380f,
            landmark = "Corazon del Devorador",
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

    /** El universo es un mapa: la region depende de donde estes, no de tu nivel. */
    fun indexForDistance(dist: Float): Int {
        var idx = 0
        for (i in ALL.indices) if (dist >= ALL[i].innerRadius) idx = i
        return idx
    }

    fun forDistance(dist: Float): Region = ALL[indexForDistance(dist)]

    /** Distancia a la que empieza la siguiente region, o -1 si ya es la ultima. */
    fun nextFrontier(dist: Float): Float {
        val i = indexForDistance(dist)
        return if (i + 1 < ALL.size) ALL[i + 1].innerRadius else -1f
    }

    fun next(dist: Float): Region? {
        val i = indexForDistance(dist)
        return if (i + 1 < ALL.size) ALL[i + 1] else null
    }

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
