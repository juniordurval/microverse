package com.juniordurval.microverse

import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Rasgos del planeta en coordenadas normalizadas (circulo unitario).
 * Se generan una sola vez por partida para que el planeta mantenga su
 * identidad visual mientras crece.
 */
class PlanetSkin(rnd: Random) {

    var craterX = FloatArray(0); private set
    var craterY = FloatArray(0); private set
    var craterR = FloatArray(0); private set

    var landX = FloatArray(0); private set
    var landY = FloatArray(0); private set
    var landR = FloatArray(0); private set

    var cityX = FloatArray(0); private set
    var cityY = FloatArray(0); private set

    var moonCount = 0; private set
    var moonOrbit = FloatArray(0); private set
    var moonPhase = FloatArray(0); private set
    var moonSize = FloatArray(0); private set
    var moonSpeed = FloatArray(0); private set

    var ringTilt = 0f; private set
    var hueShift = 0f; private set

    /** Silueta irregular de la etapa asteroide: nunca dos planetas iguales. */
    var silhouette = FloatArray(0); private set

    /** Cordilleras: angulo, distancia al centro y tamano, en coordenadas normalizadas. */
    var ridgeA = FloatArray(0); private set
    var ridgeD = FloatArray(0); private set
    var ridgeS = FloatArray(0); private set

    init { regenerate(rnd) }

    fun regenerate(rnd: Random) {
        val craters = 7 + rnd.nextInt(5)
        craterX = FloatArray(craters); craterY = FloatArray(craters); craterR = FloatArray(craters)
        for (i in 0 until craters) {
            val a = rnd.nextFloat() * 6.2832f
            val d = rnd.nextFloat().let { it * it } * 0.78f
            craterX[i] = cos(a) * d
            craterY[i] = sin(a) * d
            craterR[i] = 0.07f + rnd.nextFloat() * 0.16f
        }

        val lands = 4 + rnd.nextInt(4)
        landX = FloatArray(lands); landY = FloatArray(lands); landR = FloatArray(lands)
        for (i in 0 until lands) {
            val a = rnd.nextFloat() * 6.2832f
            val d = rnd.nextFloat() * 0.66f
            landX[i] = cos(a) * d
            landY[i] = sin(a) * d
            landR[i] = 0.16f + rnd.nextFloat() * 0.26f
        }

        val cities = 10 + rnd.nextInt(10)
        cityX = FloatArray(cities); cityY = FloatArray(cities)
        for (i in 0 until cities) {
            val a = rnd.nextFloat() * 6.2832f
            val d = rnd.nextFloat() * 0.8f
            cityX[i] = cos(a) * d
            cityY[i] = sin(a) * d
        }

        moonCount = 1 + rnd.nextInt(3)
        moonOrbit = FloatArray(moonCount); moonPhase = FloatArray(moonCount)
        moonSize = FloatArray(moonCount); moonSpeed = FloatArray(moonCount)
        for (i in 0 until moonCount) {
            moonOrbit[i] = 1.5f + i * 0.45f + rnd.nextFloat() * 0.25f
            moonPhase[i] = rnd.nextFloat() * 6.2832f
            moonSize[i] = 0.1f + rnd.nextFloat() * 0.1f
            moonSpeed[i] = (0.4f + rnd.nextFloat() * 0.5f) * (if (rnd.nextBoolean()) 1f else -1f)
        }

        silhouette = FloatArray(14) { 0.80f + rnd.nextFloat() * 0.30f }

        val ridges = 5 + rnd.nextInt(5)
        ridgeA = FloatArray(ridges); ridgeD = FloatArray(ridges); ridgeS = FloatArray(ridges)
        for (i in 0 until ridges) {
            ridgeA[i] = rnd.nextFloat() * 6.2832f
            ridgeD[i] = rnd.nextFloat() * 0.62f
            ridgeS[i] = 0.10f + rnd.nextFloat() * 0.13f
        }

        ringTilt = -0.45f + rnd.nextFloat() * 0.3f
        hueShift = rnd.nextFloat()
    }
}
