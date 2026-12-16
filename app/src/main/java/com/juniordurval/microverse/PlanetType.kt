package com.juniordurval.microverse

import android.graphics.Color

/**
 * En que clase de mundo se esta convirtiendo el planeta. Lo decide el recurso
 * que mas ha absorbido el jugador, asi que dos partidas con el mismo nivel
 * pueden terminar en planetas completamente distintos.
 */
enum class PlanetType(
    val title: String,
    val desc: String,
    val power: String,
    val tint: Int
) {
    ROCOSO(
        "Rocoso",
        "Un mundo joven todavia sin rumbo definido.",
        "Sin poder: absorbe de todo para decidir su destino.",
        Color.rgb(150, 132, 118)
    ),
    OCEANICO(
        "Oceanico",
        "Oceanos de horizonte a horizonte.",
        "Aguanta el doble de tiempo sin comer antes de enfriarse.",
        Color.rgb(59, 163, 242)
    ),
    ARDIENTE(
        "Ardiente",
        "Corteza fundida y tormentas de plasma.",
        "El impulso cuesta la mitad y dura mas.",
        Color.rgb(242, 126, 58)
    ),
    VIVIENTE(
        "Viviente",
        "Selvas, fauna y ecosistemas completos.",
        "El combo tarda mucho mas en romperse.",
        Color.rgb(69, 217, 106)
    ),
    CRISTALINO(
        "Cristalino",
        "Estructuras de cristal cosmico puro.",
        "Cada cristal que absorbes cuenta doble.",
        Color.rgb(181, 105, 245)
    ),
    METALICO(
        "Metalico",
        "Nucleo ferroso, denso y equilibrado.",
        "Recibe un 30% menos de dano en cada impacto.",
        Color.rgb(178, 182, 196)
    ),
    HELADO(
        "Helado",
        "Un mundo de hielo nacido en la nebulosa azul.",
        "Congela y frena los meteoritos que entran en tu orbita.",
        Color.rgb(150, 225, 255)
    ),
    VACIO(
        "Del Vacio",
        "Materia oscura condensada en el vacio infinito.",
        "Los agujeros negros apenas pueden contigo.",
        Color.rgb(140, 70, 200)
    );

    val isLegendary: Boolean get() = this == HELADO || this == VACIO

    companion object {
        /** Decide el tipo segun los recursos acumulados y la region alcanzada. */
        fun of(level: Int, regionIndex: Int, water: Int, energy: Int, life: Int, crystal: Int): PlanetType {
            if (level < Stage.PROTOPLANETA.minLevel) return ROCOSO

            val w = water
            val e = energy
            val l = life
            val c = crystal * 4
            val total = w + e + l + c
            if (total < 24) return ROCOSO

            val top = maxOf(w, e, l, c)
            val share = top.toFloat() / total

            // Mundos legendarios: piden region y dominio claro
            if (regionIndex >= 4 && c == top && share > 0.34f) return VACIO
            if (regionIndex >= 1 && w == top && share > 0.42f && e < w / 3) return HELADO

            if (share < 0.38f) return METALICO
            return when (top) {
                c -> CRISTALINO
                w -> OCEANICO
                e -> ARDIENTE
                else -> VIVIENTE
            }
        }

        /** Hacia que mundo apunta el planeta si sigue absorbiendo igual. */
        fun nextHint(current: PlanetType, water: Int, energy: Int, life: Int, crystal: Int): String = when {
            current != ROCOSO && current != METALICO -> "Sigue asi y se consolidara"
            crystal * 4 >= maxOf(water, energy, life) -> "Apunta a Cristalino"
            water >= maxOf(energy, life) -> "Apunta a Oceanico"
            energy >= life -> "Apunta a Ardiente"
            else -> "Apunta a Viviente"
        }
    }
}
