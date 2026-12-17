package com.juniordurval.microverse

import android.graphics.Color

/**
 * Estelas: lo unico que se vende sin tocar el equilibrio del juego. No dan
 * ventaja, dan identidad, y por eso son lo que se puede cobrar sin que nadie
 * se queje.
 */
enum class Trail(
    val id: String,
    val title: String,
    val desc: String,
    val price: Int,
    val colorA: Int,
    val colorB: Int,
    val width: Float,
    val sparkle: Boolean
) {
    NINGUNA("none", "Sin estela", "El vacio detras de ti.", 0,
        Color.TRANSPARENT, Color.TRANSPARENT, 0f, false),

    POLVO("dust", "Polvo estelar", "Un rastro tenue de particulas.", 0,
        Color.rgb(200, 196, 214), Color.rgb(120, 118, 140), 0.55f, false),

    OCEANO("ocean", "Corriente", "Agua que no termina de caer.", 40,
        Color.rgb(90, 200, 255), Color.rgb(28, 90, 180), 0.75f, false),

    FUEGO("fire", "Ascua", "Dejas el espacio ardiendo.", 60,
        Color.rgb(255, 210, 90), Color.rgb(220, 70, 30), 0.85f, true),

    AURORA("aurora", "Aurora", "Cintas verdes que ondulan.", 90,
        Color.rgb(120, 255, 170), Color.rgb(30, 140, 200), 0.95f, false),

    CRISTAL("crystal", "Prisma", "Esquirlas de cristal suspendidas.", 130,
        Color.rgb(220, 160, 255), Color.rgb(120, 60, 200), 0.8f, true),

    VACIO("void", "Grieta", "El espacio se rompe a tu paso.", 200,
        Color.rgb(190, 120, 255), Color.rgb(20, 8, 40), 1.1f, true),

    SOLAR("solar", "Corona solar", "Plasma blanco que ciega.", 320,
        Color.rgb(255, 255, 240), Color.rgb(255, 170, 40), 1.25f, true);

    val free: Boolean get() = price == 0
}
