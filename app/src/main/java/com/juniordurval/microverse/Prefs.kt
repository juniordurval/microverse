package com.juniordurval.microverse

import android.content.Context
import android.content.SharedPreferences

/** Una partida guardada en el historial personal. */
class RunRecord(
    val score: Long,
    val level: Int,
    val stage: String,
    val crystal: Int,
    val whenMillis: Long
)

class Prefs(context: Context) {

    companion object {
        const val MAX_RECORDS = 5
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
                    f[4].toLongOrNull() ?: 0L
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
                .append(x.whenMillis)
        }
        sp.edit().putString("records", sb.toString()).apply()
    }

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
