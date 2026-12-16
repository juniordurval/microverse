package com.juniordurval.microverse

import kotlin.random.Random

enum class Goal {
    ABSORBER_COMETAS, ABSORBER_CRISTALES, ABSORBER_ASTEROIDES,
    ALCANZAR_NIVEL, LLEGAR_REGION, SOBREVIVIR_SIN_GOLPE,
    CADENA_COMBO, ENCONTRAR_HITO, DEVORAR_RIVAL, JUNTAR_ENERGIA
}

/** Un objetivo concreto de la partida, con su progreso y su pago en cristal. */
class Mission(val goal: Goal, val target: Int, val reward: Int) {
    var progress = 0
    var done = false

    val title: String
        get() = when (goal) {
            Goal.ABSORBER_COMETAS -> "Absorbe $target cometas"
            Goal.ABSORBER_CRISTALES -> "Absorbe $target cristales"
            Goal.ABSORBER_ASTEROIDES -> "Absorbe $target asteroides"
            Goal.ALCANZAR_NIVEL -> "Llega al nivel $target"
            Goal.LLEGAR_REGION -> "Entra en ${Regions.ALL[target.coerceIn(0, Regions.ALL.size - 1)].name}"
            Goal.SOBREVIVIR_SIN_GOLPE -> "Aguanta $target s sin recibir un golpe"
            Goal.CADENA_COMBO -> "Encadena $target absorciones seguidas"
            Goal.ENCONTRAR_HITO -> "Encuentra $target hito"
            Goal.DEVORAR_RIVAL -> "Devora $target planeta rival"
            Goal.JUNTAR_ENERGIA -> "Junta $target de energia"
        }

    fun bump(amount: Int = 1): Boolean {
        if (done) return false
        progress += amount
        if (progress >= target) { progress = target; done = true; return true }
        return false
    }

    fun reach(value: Int): Boolean {
        if (done) return false
        progress = value.coerceAtMost(target)
        if (progress >= target) { done = true; return true }
        return false
    }

    companion object {
        /** Tres misiones variadas, ajustadas a lo lejos que suele llegar el jugador. */
        fun roll(rnd: Random, bestLevel: Int): List<Mission> {
            val pool = ArrayList<Mission>()
            pool.add(Mission(Goal.ABSORBER_COMETAS, 2 + rnd.nextInt(3), 14))
            pool.add(Mission(Goal.ABSORBER_CRISTALES, 6 + rnd.nextInt(8), 12))
            pool.add(Mission(Goal.ABSORBER_ASTEROIDES, 10 + rnd.nextInt(12), 10))
            pool.add(Mission(Goal.ALCANZAR_NIVEL, (bestLevel * 0.6f).toInt().coerceIn(5, 40), 18))
            pool.add(Mission(Goal.LLEGAR_REGION, 1 + rnd.nextInt(2), 22))
            pool.add(Mission(Goal.SOBREVIVIR_SIN_GOLPE, 45 + rnd.nextInt(40), 20))
            pool.add(Mission(Goal.CADENA_COMBO, 12 + rnd.nextInt(20), 16))
            pool.add(Mission(Goal.ENCONTRAR_HITO, 1, 25))
            pool.add(Mission(Goal.DEVORAR_RIVAL, 1, 24))
            pool.add(Mission(Goal.JUNTAR_ENERGIA, 60 + rnd.nextInt(90), 12))
            pool.shuffle(rnd)
            return pool.take(3)
        }
    }
}
