package com.juniordurval.microverse

/**
 * Identificadores de AdMob.
 *
 * Ahora mismo son los de PRUEBA que publica Google. Nunca se desarrolla contra
 * los anuncios reales: tocar tus propios anuncios es motivo de expulsion de
 * AdMob y de perder la cuenta.
 *
 * Para pasar a produccion solo hay que cambiar [TEST] a false, pegar los tres
 * identificadores de abajo y actualizar el APPLICATION_ID del AndroidManifest.
 */
object AdIds {

    const val TEST = true

    private const val TEST_BANNER = "ca-app-pub-3940256099942544/6300978111"
    private const val TEST_INTERSTITIAL = "ca-app-pub-3940256099942544/1033173712"
    private const val TEST_REWARDED = "ca-app-pub-3940256099942544/5224354917"

    // --- Pegar aqui los reales cuando la app este dada de alta en AdMob ---
    private const val REAL_BANNER = ""
    private const val REAL_INTERSTITIAL = ""
    private const val REAL_REWARDED = ""

    val banner: String get() = if (TEST || REAL_BANNER.isEmpty()) TEST_BANNER else REAL_BANNER
    val interstitial: String get() = if (TEST || REAL_INTERSTITIAL.isEmpty()) TEST_INTERSTITIAL else REAL_INTERSTITIAL
    val rewarded: String get() = if (TEST || REAL_REWARDED.isEmpty()) TEST_REWARDED else REAL_REWARDED
}
