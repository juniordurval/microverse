package com.juniordurval.microverse

import android.content.Context
import android.content.SharedPreferences

/** Una partida guardada en el historial personal. */
class RunRecord(
    val score: Long,
    val level: Int,
    val stage: String,
    val crystal: Int,
    val whenMillis: Long,
    val type: String = PlanetType.ROCOSO.name
)

/** Lo que deja una partida al terminar. */
class RunReward(
    val coinsFromScore: Int,
    val crystalCollected: Int,
    val milestoneCrystal: Int,
    val milestonesReached: List<String>
) {
    val total: Int get() = coinsFromScore + crystalCollected + milestoneCrystal
}

/** Metas de puntuacion acumulada. Cada una paga cristal una sola vez. */
object Milestones {
    val SCORES = longArrayOf(10_000L, 50_000L, 200_000L, 500_000L, 1_000_000L, 2_500_000L)
    val REWARDS = intArrayOf(10, 30, 120, 300, 700, 1800)

    fun label(i: Int): String {
        val v = SCORES[i]
        return if (v >= 1_000_000L) "${v / 1_000_000L} millon de puntos"
        else "${v / 1000L} mil puntos"
    }
}

class Prefs(context: Context) {

    companion object {
        const val MAX_RECORDS = 5

        /** Puntos necesarios para ganar un cristal al terminar la partida. */
        const val POINTS_PER_COIN = 2000
    }

    private val sp: SharedPreferences =
        context.getSharedPreferences("microverse", Context.MODE_PRIVATE)

    var bestScore: Long
        get() = sp.getLong("best_score", 0L)
        private set(v) = sp.edit().putLong("best_score", v).apply()

    var bestLevel: Int
        get() = sp.getInt("best_level", 1)
        private set(v) = sp.edit().putInt("best_level", v).apply()

    var totalCrystal: Int
        get() = sp.getInt("total_crystal", 0)
        private set(v) = sp.edit().putInt("total_crystal", v).apply()

    var runs: Int
        get() = sp.getInt("runs", 0)
        private set(v) = sp.edit().putInt("runs", v).apply()

    // --- Recompensa diaria ---
    private fun today(): Int = (System.currentTimeMillis() / 86_400_000L).toInt()

    val dailyAvailable: Boolean get() = sp.getInt("daily_day", -1) != today()

    var dailyStreak: Int
        get() = sp.getInt("daily_streak", 0)
        private set(v) = sp.edit().putInt("daily_streak", v).apply()

    /** @return cristal entregado, o 0 si ya se cobro hoy. */
    fun claimDaily(): Int {
        if (!dailyAvailable) return 0
        val last = sp.getInt("daily_day", -1)
        dailyStreak = if (last == today() - 1) (dailyStreak + 1).coerceAtMost(7) else 1
        val reward = 8 + dailyStreak * 6
        sp.edit().putInt("daily_day", today()).apply()
        addCrystal(reward)
        return reward
    }

    var musicOn: Boolean
        get() = sp.getBoolean("music_on", true)
        set(v) = sp.edit().putBoolean("music_on", v).apply()

    var voiceOn: Boolean
        get() = sp.getBoolean("voice_on", true)
        set(v) = sp.edit().putBoolean("voice_on", v).apply()

    var vibrationOn: Boolean
        get() = sp.getBoolean("vibration_on", true)
        set(v) = sp.edit().putBoolean("vibration_on", v).apply()

    var soundOn: Boolean
        get() = sp.getBoolean("sound_on", true)
        set(v) = sp.edit().putBoolean("sound_on", v).apply()

    var crystalBank: Int
        get() = sp.getInt("crystal_bank", 0)
        private set(v) = sp.edit().putInt("crystal_bank", v).apply()

    var lastScoreWasRecord: Boolean = false
        private set

    fun submit(score: Long, level: Int, crystal: Int) {
        lastScoreWasRecord = score > bestScore
        if (lastScoreWasRecord) bestScore = score
        if (level > bestLevel) bestLevel = level
        totalCrystal += crystal
        crystalBank += crystal
        runs += 1
    }

    // ------------------------------------------------------------------
    // Economia: los puntos se convierten en cristal, y las metas pagan extra
    // ------------------------------------------------------------------

    var totalScore: Long
        get() = sp.getLong("total_score", 0L)
        private set(v) = sp.edit().putLong("total_score", v).apply()

    var milestonesClaimed: Int
        get() = sp.getInt("milestones", 0)
        private set(v) = sp.edit().putInt("milestones", v).apply()

    /** Fichas: moneda premium, se compra o se gana en metas grandes. */
    var cores: Int
        get() = sp.getInt("cores", 0)
        private set(v) = sp.edit().putInt("cores", v).apply()

    fun addCores(n: Int) {
        if (n > 0) cores += n
    }

    fun spendCores(n: Int): Boolean {
        if (cores < n) return false
        cores -= n
        return true
    }

    /** Cierra la partida: convierte puntos, cobra metas y devuelve el resumen. */
    fun finishRun(score: Long, crystalCollected: Int): RunReward {
        val coins = (score / POINTS_PER_COIN).toInt()
        totalScore += score

        var milestoneCrystal = 0
        val reached = ArrayList<String>()
        var claimed = milestonesClaimed
        while (claimed < Milestones.SCORES.size && totalScore >= Milestones.SCORES[claimed]) {
            milestoneCrystal += Milestones.REWARDS[claimed]
            reached.add(Milestones.label(claimed))
            claimed++
        }
        milestonesClaimed = claimed

        val gain = coins + milestoneCrystal
        if (gain > 0) crystalBank += gain
        return RunReward(coins, crystalCollected, milestoneCrystal, reached)
    }

    /** Progreso hacia la siguiente meta, de 0 a 1. */
    fun milestoneProgress(): Float {
        val i = milestonesClaimed
        if (i >= Milestones.SCORES.size) return 1f
        val prev = if (i == 0) 0L else Milestones.SCORES[i - 1]
        val next = Milestones.SCORES[i]
        return ((totalScore - prev).toFloat() / (next - prev)).coerceIn(0f, 1f)
    }

    fun nextMilestoneLabel(): String {
        val i = milestonesClaimed
        return if (i >= Milestones.SCORES.size) "Todas las metas completadas"
        else Milestones.label(i)
    }

    // ------------------------------------------------------------------
    // Estetica: estela y nombre del planeta
    // ------------------------------------------------------------------

    var planetName: String
        get() = sp.getString("planet_name", "") ?: ""
        set(v) = sp.edit().putString("planet_name", v.take(18).trim()).apply()

    var trailId: String
        get() = sp.getString("trail", Trail.POLVO.id) ?: Trail.POLVO.id
        private set(v) = sp.edit().putString("trail", v).apply()

    val trail: Trail
        get() = Trail.values().firstOrNull { it.id == trailId } ?: Trail.POLVO

    fun ownsTrail(t: Trail): Boolean =
        t.free || (sp.getStringSet("trails", HashSet())?.contains(t.id) ?: false)

    /** Compra si hace falta y equipa. @return true si quedo equipada. */
    fun selectOrBuyTrail(t: Trail): Boolean {
        if (ownsTrail(t)) { trailId = t.id; return true }
        if (crystalBank < t.price) return false
        val cur = sp.getStringSet("trails", HashSet()) ?: HashSet()
        val next = HashSet(cur)
        next.add(t.id)
        sp.edit()
            .putStringSet("trails", next)
            .putInt("crystal_bank", crystalBank - t.price)
            .putString("trail", t.id)
            .apply()
        return true
    }

    fun discoverType(name: String) {
        val cur = sp.getStringSet("types_found", HashSet()) ?: HashSet()
        if (cur.contains(name)) return
        val next = HashSet(cur)
        next.add(name)
        sp.edit().putStringSet("types_found", next).apply()
    }

    fun isDiscovered(name: String): Boolean =
        sp.getStringSet("types_found", HashSet())?.contains(name) ?: false

    fun typesFound(): Int = sp.getStringSet("types_found", HashSet())?.size ?: 0

    fun addCrystal(amount: Int) {
        if (amount <= 0) return
        crystalBank += amount
        totalCrystal += amount
    }

    // ------------------------------------------------------------------
    // Historial: solo las ultimas 5 partidas, las viejas se descartan
    // ------------------------------------------------------------------

    fun records(): List<RunRecord> {
        val raw = sp.getString("records", "") ?: ""
        if (raw.isEmpty()) return emptyList()
        val out = ArrayList<RunRecord>()
        for (chunk in raw.split(";")) {
            if (chunk.isEmpty()) continue
            val f = chunk.split("|")
            if (f.size < 5) continue
            out.add(
                RunRecord(
                    f[0].toLongOrNull() ?: 0L,
                    f[1].toIntOrNull() ?: 1,
                    f[2],
                    f[3].toIntOrNull() ?: 0,
                    f[4].toLongOrNull() ?: 0L,
                    if (f.size > 5) f[5] else PlanetType.ROCOSO.name
                )
            )
        }
        return out
    }

    fun addRecord(r: RunRecord) {
        val list = ArrayList<RunRecord>()
        list.add(r)
        list.addAll(records())
        while (list.size > MAX_RECORDS) list.removeAt(list.size - 1)
        val sb = StringBuilder()
        for (x in list) {
            if (sb.isNotEmpty()) sb.append(";")
            sb.append(x.score).append("|")
                .append(x.level).append("|")
                .append(x.stage.replace("|", " ").replace(";", " ")).append("|")
                .append(x.crystal).append("|")
                .append(x.whenMillis).append("|")
                .append(x.type)
        }
        sp.edit().putString("records", sb.toString()).apply()
    }

    // ------------------------------------------------------------------
    // Partida guardada: permite salir al menu y continuar despues
    // ------------------------------------------------------------------

    fun hasSavedRun(): Boolean = sp.getBoolean("run_active", false)

    fun saveRun(
        mass: Float, peak: Float, score: Long, time: Float,
        water: Int, energy: Int, life: Int, crystal: Int, bestCombo: Int, region: Int
    ) {
        sp.edit()
            .putBoolean("run_active", true)
            .putFloat("run_mass", mass)
            .putFloat("run_peak", peak)
            .putLong("run_score", score)
            .putFloat("run_time", time)
            .putInt("run_water", water)
            .putInt("run_energy", energy)
            .putInt("run_life", life)
            .putInt("run_crystal", crystal)
            .putInt("run_combo", bestCombo)
            .putInt("run_region", region)
            .apply()
    }

    fun clearSavedRun() {
        sp.edit().putBoolean("run_active", false).apply()
    }

    fun runMass(): Float = sp.getFloat("run_mass", 2f)
    fun runPeak(): Float = sp.getFloat("run_peak", 2f)
    fun runScore(): Long = sp.getLong("run_score", 0L)
    fun runTime(): Float = sp.getFloat("run_time", 0f)
    fun runWater(): Int = sp.getInt("run_water", 0)
    fun runEnergy(): Int = sp.getInt("run_energy", 0)
    fun runLife(): Int = sp.getInt("run_life", 0)
    fun runCrystal(): Int = sp.getInt("run_crystal", 0)
    fun runBestCombo(): Int = sp.getInt("run_combo", 0)
    fun runRegion(): Int = sp.getInt("run_region", 0)

    var tutorialSeen: Boolean
        get() = sp.getBoolean("tutorial_seen", false)
        set(v) = sp.edit().putBoolean("tutorial_seen", v).apply()

    fun upgradeLevel(u: Upgrade): Int = sp.getInt("up_" + u.id, 0)

    /** @return true si la compra se realizo. */
    fun buyUpgrade(u: Upgrade): Boolean {
        val lvl = upgradeLevel(u)
        if (lvl >= u.maxLevel) return false
        val price = u.cost(lvl)
        if (crystalBank < price) return false
        sp.edit()
            .putInt("up_" + u.id, lvl + 1)
            .putInt("crystal_bank", crystalBank - price)
            .apply()
        return true
    }

    fun canAfford(u: Upgrade): Boolean {
        val lvl = upgradeLevel(u)
        return lvl < u.maxLevel && crystalBank >= u.cost(lvl)
    }
}
