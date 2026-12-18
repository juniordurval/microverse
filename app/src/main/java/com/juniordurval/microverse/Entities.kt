package com.juniordurval.microverse

import kotlin.math.hypot
import kotlin.random.Random

enum class Kind {
    DUST, WATER, ENERGY, LIFE, CRYSTAL, ASTEROID, METEOR, COMET, STAR, BLACKHOLE, CHEST, RIVAL
}

class Entity(
    @JvmField var kind: Kind,
    @JvmField var x: Float,
    @JvmField var y: Float,
    @JvmField var vx: Float,
    @JvmField var vy: Float,
    @JvmField var radius: Float,
    @JvmField var mass: Float,
    @JvmField var seed: Int
) {
    @JvmField var alive: Boolean = true
    @JvmField var spin: Float = 0f
    @JvmField var spinSpeed: Float = 0f
    @JvmField var age: Float = 0f
    @JvmField var pulled: Boolean = false
    /** Masa propia de los cuerpos que crecen: agujeros negros y planetas rivales. */
    @JvmField var ownMass: Float = 0f
    @JvmField var hue: Int = 0
    @JvmField var nameIdx: Int = 0

    /** Los objetos peligrosos nunca se absorben: se esquivan. */
    val hazard: Boolean
        get() = kind == Kind.METEOR || kind == Kind.BLACKHOLE

    fun distanceTo(px: Float, py: Float): Float = hypot(x - px, y - py)
}

object Spawner {

    private val KINDS = arrayOf(
        Kind.DUST, Kind.WATER, Kind.ENERGY, Kind.LIFE, Kind.CRYSTAL,
        Kind.ASTEROID, Kind.METEOR, Kind.COMET, Kind.STAR, Kind.BLACKHOLE
    )

    fun pickKind(region: Region, rnd: Random): Kind {
        var total = 0
        for (w in region.weights) total += w
        if (total <= 0) return Kind.DUST
        var roll = rnd.nextInt(total)
        for (i in region.weights.indices) {
            roll -= region.weights[i]
            if (roll < 0) return KINDS[i]
        }
        return Kind.DUST
    }

    /** Crea un objeto del tipo indicado, escalado al tamano actual del planeta. */
    fun create(kind: Kind, x: Float, y: Float, planetRadius: Float, rnd: Random): Entity {
        val s = planetRadius
        val e: Entity = when (kind) {
            Kind.DUST -> Entity(kind, x, y, 0f, 0f, rnd.nextFloat() * 2f + 2.6f, 0.07f, rnd.nextInt())
            Kind.WATER -> Entity(kind, x, y, 0f, 0f, 5.5f, 0.11f, rnd.nextInt())
            Kind.ENERGY -> Entity(kind, x, y, 0f, 0f, 5.5f, 0.11f, rnd.nextInt())
            Kind.LIFE -> Entity(kind, x, y, 0f, 0f, 5.5f, 0.11f, rnd.nextInt())
            Kind.CRYSTAL -> Entity(kind, x, y, 0f, 0f, 6.5f, 0.16f, rnd.nextInt())
            Kind.ASTEROID -> {
                val r = (s * (0.25f + rnd.nextFloat() * 0.85f)).coerceIn(7f, 90f)
                Entity(kind, x, y, 0f, 0f, r, r * 0.055f, rnd.nextInt())
            }
            Kind.METEOR -> {
                val r = (s * (0.35f + rnd.nextFloat() * 0.6f)).coerceIn(9f, 70f)
                Entity(kind, x, y, 0f, 0f, r, r * 0.05f, rnd.nextInt())
            }
            Kind.COMET -> Entity(kind, x, y, 0f, 0f, 8f, 0.4f, rnd.nextInt())
            Kind.STAR -> {
                val r = (s * 1.5f).coerceIn(45f, 220f)
                Entity(kind, x, y, 0f, 0f, r, r * 0.08f, rnd.nextInt())
            }
            Kind.BLACKHOLE -> {
                val r = (s * 1.2f).coerceIn(40f, 180f)
                Entity(kind, x, y, 0f, 0f, r, 0f, rnd.nextInt())
            }
            Kind.CHEST -> Entity(kind, x, y, 0f, 0f, 14f, 0.5f, rnd.nextInt())
            Kind.RIVAL -> {
                val r = s * (0.55f + rnd.nextFloat() * 0.5f)
                Entity(kind, x, y, 0f, 0f, r, r * 0.06f, rnd.nextInt())
            }
        }
        e.spinSpeed = (rnd.nextFloat() - 0.5f) * 1.4f
        e.spin = rnd.nextFloat() * 6.283f
        return e
    }
}
