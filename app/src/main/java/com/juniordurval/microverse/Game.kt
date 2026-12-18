package com.juniordurval.microverse

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

enum class Phase { MENU, SHOP, RECORDS, SKINS, TUTORIAL, PAUSED, PLAYING, DEAD }

class Particle {
    @JvmField var x = 0f
    @JvmField var y = 0f
    @JvmField var vx = 0f
    @JvmField var vy = 0f
    @JvmField var life = 0f
    @JvmField var maxLife = 1f
    @JvmField var size = 2f
    @JvmField var color = 0
    @JvmField var alive = false
}

/**
 * Nucleo de simulacion de MICROVERSE. No dibuja nada: solo mantiene el estado
 * del planeta, los objetos del universo y las reglas de absorcion y peligro.
 */
class Game(
    private val prefs: Prefs,
    private val sfx: Sfx,
    private val haptics: Haptics,
    private val voice: Narrator
) {

    companion object {
        const val MASS_START = 2f
        const val MASS_BASE = 2f
        const val LEVEL_FACTOR = 1.16f
        const val MAX_ENTITIES = 160
        /** Segundos sin comer antes de que el universo empiece a desgastarte. */
        const val HUNGER_GRACE = 4f

        /** Nivel que corresponde a una masa cualquiera. */
        fun levelOf(m: Float): Int {
            if (m <= MASS_BASE) return 1
            return 1 + (kotlin.math.ln(m / MASS_BASE) / kotlin.math.ln(LEVEL_FACTOR)).toInt()
        }
        const val MAX_PARTICLES = 320
    }

    var width = 1080f
    var height = 1920f

    @Volatile
    var phase = Phase.MENU
        private set

    // --- Planeta ---
    var px = 0f; private set
    var py = 0f; private set
    private var pvx = 0f
    private var pvy = 0f
    var mass = MASS_START; private set

    // --- Recursos ---
    var water = 0; private set
    var energy = 0; private set
    var life = 0; private set
    var crystal = 0; private set

    var score = 0L; private set
    var runTime = 0f; private set

    // --- Estado defensivo ---
    private var invuln = 0f
    var shieldTime = 0f; private set
    var boostTime = 0f; private set
    private var boostCooldown = 0f

    var shake = 0f; private set
    var levelFlash = 0f; private set
    var lastStage: Stage = Stage.ASTEROIDE; private set
    var stageBanner = 0f; private set

    // --- Camara ---
    var camX = 0f; private set
    var camY = 0f; private set
    var scale = 1f; private set

    val entities = ArrayList<Entity>(MAX_ENTITIES)
    val particles = Array(MAX_PARTICLES) { Particle() }
    private var particleCursor = 0

    val skin = PlanetSkin(Random(1))
    private var rnd = Random(System.nanoTime())

    private var eventTimer = 18f
    private var spawnAccum = 0f

    // --- Tacto ---
    /** Congelacion breve de la simulacion: el golpe se siente. */
    private var hitStop = 0f
    var deathAnim = 0f; private set
    val dying: Boolean get() = deathAnim > 0f
    val vx: Float get() = pvx
    val vy: Float get() = pvy

    /** Numeros que salen del punto exacto donde pasó algo. */
    class FloatText {
        @JvmField var x = 0f
        @JvmField var y = 0f
        @JvmField var vy = 0f
        @JvmField var life = 0f
        @JvmField var maxLife = 1f
        @JvmField var size = 1f
        @JvmField var color = 0
        @JvmField var text = ""
        @JvmField var alive = false
    }

    /** Rastro de posiciones recientes para dibujar la estela. */
    val trailX = FloatArray(44)
    val trailY = FloatArray(44)
    var trailCount = 0; private set
    private var trailHead = 0
    private var trailAccum = 0f

    fun trailPoint(i: Int): Int = (trailHead - 1 - i + trailX.size * 2) % trailX.size

    private fun pushTrail(dt: Float) {
        trailAccum += dt
        if (trailAccum < 0.022f) return
        trailAccum = 0f
        trailX[trailHead] = px
        trailY[trailHead] = py
        trailHead = (trailHead + 1) % trailX.size
        if (trailCount < trailX.size) trailCount++
    }

    val floats = Array(28) { FloatText() }
    private var floatCursor = 0

    fun pushFloat(x: Float, y: Float, msg: String, color: Int, big: Boolean = false) {
        val f = floats[floatCursor]
        floatCursor = (floatCursor + 1) % floats.size
        f.x = x; f.y = y
        f.vy = -46f - rnd.nextFloat() * 24f
        f.maxLife = if (big) 1.3f else 0.9f
        f.life = f.maxLife
        f.size = if (big) 1.7f else 1f
        f.color = color
        f.text = msg
        f.alive = true
    }

    private fun updateFloats(dt: Float) {
        for (f in floats) {
            if (!f.alive) continue
            f.life -= dt
            if (f.life <= 0f) { f.alive = false; continue }
            f.y += f.vy * dt
            f.vy *= (1f - 1.4f * dt)
        }
    }

    // --- Combo ---
    var combo = 0; private set
    var bestCombo = 0; private set
    private var comboTimer = 0f
    val comboMultiplier: Int
        get() = when {
            combo >= 50 -> 8
            combo >= 25 -> 4
            combo >= 10 -> 2
            else -> 1
        }
    val comboFraction: Float get() = (comboTimer / 4.5f).coerceIn(0f, 1f)

    // --- Lira: la tripulante que lee la partida y explica el universo ---
    private var copilotTimer = 14f
    private var lastSuggestion = ""
    private var talkTurn = 0
    private var sightTimer = 3f
    private var blackHoleSeenAt = -999f
    private var cometSeenAt = -999f

    /** Lo que esta diciendo Lira, tambien escrito: no todos juegan con sonido. */
    val caption: String get() = voice.caption
    val captionAlpha: Float
        get() {
            if (voice.caption.isEmpty()) return 0f
            val age = voice.captionAge()
            val life = voice.captionLife()
            return when {
                age < 0f || age > life -> 0f
                age < 0.25f -> age / 0.25f
                age > life - 0.8f -> (life - age) / 0.8f
                else -> 1f
            }
        }

    private fun updateCopilot(dt: Float) {
        copilotTimer -= dt
        lookAround(dt)
        if (copilotTimer > 0f) return
        copilotTimer = 22f + rnd.nextFloat() * 10f
        // Un turno consejo, otro turno ciencia: asi el viaje enseña algo
        talkTurn++
        val line = if (talkTurn % 2 == 0) Crew.dato(regionIndex, rnd) else pickSuggestion()
        if (line.isEmpty() || line == lastSuggestion) return
        lastSuggestion = line
        voice.say(line)
    }

    /** Lo que Lira ve por la ventana: agujeros negros, cometas, orbitas. */
    private fun lookAround(dt: Float) {
        sightTimer -= dt
        if (sightTimer > 0f) return
        sightTimer = 1f
        val view = visibleWorldRadius()
        for (e in entities) {
            if (e.kind == Kind.BLACKHOLE && runTime - blackHoleSeenAt > 50f &&
                e.distanceTo(px, py) < view * 0.9f
            ) {
                blackHoleSeenAt = runTime
                voice.say(Crew.agujeroNegro[rnd.nextInt(Crew.agujeroNegro.size)])
                return
            }
            if (e.kind == Kind.COMET && runTime - cometSeenAt > 70f &&
                e.distanceTo(px, py) < view * 0.8f
            ) {
                cometSeenAt = runTime
                voice.say(Crew.cometa[rnd.nextInt(Crew.cometa.size)])
                return
            }
        }
        for (l in landmarks) {
            if (l.taken || l.orbitAnnounced) continue
            if (hypot(l.x - px, l.y - py) < view * 1.4f) {
                l.orbitAnnounced = true
                voice.say(Crew.orbita(l.region.landmark), true)
                return
            }
        }
    }

    /** El capitan le habla a Lira: responde con donde estamos y un dato. */
    fun talkToCrew() {
        val line = if (rnd.nextFloat() < 0.35f) {
            Crew.estado(region.name, stage, level) + " " + Crew.dato(regionIndex, rnd)
        } else {
            Crew.dato(regionIndex, rnd)
        }
        copilotTimer = maxOf(copilotTimer, 18f)
        voice.say(line, true)
    }

    /** Lo unico util que se puede decir en este momento concreto. */
    private fun pickSuggestion(): String {
        // 1. Un hito cerca siempre manda
        val lm = pendingLandmark()
        if (lm != null) {
            val d = (hypot(lm.x - px, lm.y - py) / 100f).toInt()
            if (d < 120) return Crew.hitoCerca(lm.region.landmark, d)
        }

        // 2. La frontera: o te falta masa, o ya puedes pasar
        val nx = nextRegion
        if (nx != null && toFrontier in 0f..9000f) {
            return if (mass >= nx.gateMass) Crew.fronteraLista(nx.name)
            else Crew.fronteraFalta(nx.name, (nx.gateMass - mass).toInt() + 1)
        }

        // 3. Una mision a punto de caer
        for (m in missions) {
            if (m.done) continue
            val falta = m.target - m.progress
            if (falta in 1..3 || (m.target > 20 && falta < m.target / 4)) {
                return Crew.misionCerca(m.title, falta)
            }
        }

        // 4. Un rival en pantalla
        val rival = biggestRival
        if (rival != null) {
            val who = Rivals.name(rival.nameIdx)
            return if (rival.radius > planetRadius) Crew.rivalMayor(who)
            else Crew.rivalMenor(who)
        }

        // 5. En que nos estamos convirtiendo
        val t = planetType
        if (t == PlanetType.ROCOSO || t == PlanetType.METALICO) {
            val top = maxOf(water, energy, life, crystal * 4)
            val recurso = when (top) {
                crystal * 4 -> "cristal"
                water -> "agua"
                energy -> "energia"
                else -> "vida"
            }
            val destino = when (top) {
                crystal * 4 -> "cristalino"
                water -> "oceanico"
                energy -> "ardiente"
                else -> "viviente"
            }
            if (top > 10) return Crew.rumboCerca(recurso, destino)
        } else {
            return Crew.rumbo(t.title.lowercase())
        }

        // 6. Cristal sin gastar
        if (crystal >= 40) return Crew.cristal(crystal)

        // 7. Combo en marcha
        if (combo >= 15) return Crew.combo(combo)

        // 8. Y si no hay nada que decir, se cuenta algo del universo
        return Crew.dato(regionIndex, rnd)
    }

    // --- Mutador: la regla que cambia toda la partida ---
    var mutator = Mutator.NINGUNO; private set
    var mutatorBanner = 0f; private set

    private val mDamage: Float get() = if (mutator == Mutator.FRAGIL) 2f else 1f
    private val mCrystal: Int get() = if (mutator == Mutator.FRAGIL) 2 else 1
    private val mSpeed: Float get() = if (mutator == Mutator.VELOZ) 1.45f else 1f
    private val mDecay: Float get() = if (mutator == Mutator.HAMBRE) 3f else 1f
    private val mFeed: Float get() = if (mutator == Mutator.HAMBRE) 2f else 1f

    // --- Ritmo: el universo respira en ciclos de un minuto ---
    enum class Pulse(val title: String, val seconds: Float) {
        COSECHA("Cosecha", 30f),
        TURBULENCIA("Turbulencia", 20f),
        SUCESO("Suceso", 10f)
    }

    var pulse = Pulse.COSECHA; private set
    private var pulseTimer = Pulse.COSECHA.seconds
    val pulseFraction: Float get() = (pulseTimer / pulse.seconds).coerceIn(0f, 1f)

    private fun advancePulse(dt: Float) {
        pulseTimer -= dt
        if (pulseTimer > 0f) return
        pulse = when (pulse) {
            Pulse.COSECHA -> Pulse.TURBULENCIA
            Pulse.TURBULENCIA -> Pulse.SUCESO
            Pulse.SUCESO -> Pulse.COSECHA
        }
        pulseTimer = pulse.seconds
        when (pulse) {
            Pulse.COSECHA -> {
                announce("Cosecha: el universo se calma")
                if (runTime > 20f) voice.say(Crew.calma[rnd.nextInt(Crew.calma.size)])
            }
            Pulse.TURBULENCIA -> {
                announce("Turbulencia: escasea y aprieta")
                voice.say(Crew.turbulencia[rnd.nextInt(Crew.turbulencia.size)], true)
            }
            Pulse.SUCESO -> triggerEvent()
        }
    }

    // --- Hambre y escasez de comida ---
    private var hungerTimer = 0f
    var scarcity = 0f; private set
    val starving: Boolean get() = hungerTimer > HUNGER_GRACE

    // --- Planetas rivales ---
    private var rivalTimer = 24f

    val biggestRival: Entity?
        get() {
            var best: Entity? = null
            for (e in entities) {
                if (e.kind != Kind.RIVAL) continue
                if (best == null || e.radius > best!!.radius) best = e
            }
            return best
        }

    private fun manageRivals(dt: Float) {
        if (level < 6) return
        rivalTimer -= dt
        var count = 0
        for (e in entities) if (e.kind == Kind.RIVAL) count++
        val maxRivals = if (mutator == Mutator.ENJAMBRE) 4 else 2
        if (rivalTimer > 0f || count >= maxRivals) return
        rivalTimer = (if (mutator == Mutator.ENJAMBRE) 14f else 30f) + rnd.nextFloat() * 20f
        val a = rnd.nextFloat() * 6.2832f
        val d = visibleWorldRadius() * 1.15f
        val e = Spawner.create(Kind.RIVAL, camX + cos(a) * d, camY + sin(a) * d, planetRadius, rnd)
        e.ownMass = mass * (0.5f + rnd.nextFloat() * 0.5f)
        e.radius = (16f * e.ownMass.pow(1f / 3f)).coerceAtLeast(8f)
        e.hue = rnd.nextInt(4)
        e.nameIdx = rnd.nextInt(Rivals.names.size)
        entities.add(e)
        val who = Rivals.name(e.nameIdx)
        announce("$who: ${Rivals.taunt(e.nameIdx)}")
        voice.say(Crew.rivalDetectado(who))
    }

    /** El rival caza recursos, crece y te disputa el espacio. */
    private fun updateRival(e: Entity, dt: Float) {
        var tx = px
        var ty = py
        var bestD = Float.MAX_VALUE
        for (o in entities) {
            if (o === e || o.hazard || o.kind == Kind.RIVAL) continue
            if (o.radius >= e.radius * 0.9f) continue
            val d = hypot(o.x - e.x, o.y - e.y)
            if (d < bestD) { bestD = d; tx = o.x; ty = o.y }
        }
        val dx = tx - e.x
        val dy = ty - e.y
        val d = hypot(dx, dy).coerceAtLeast(0.001f)
        val sp = 120f + e.radius * 3f
        e.vx += (dx / d * sp - e.vx) * (1f - exp(-2.2f * dt))
        e.vy += (dy / d * sp - e.vy) * (1f - exp(-2.2f * dt))

        // Choca con lo que no puede comer: el universo vive sin ti delante
        for (o in entities) {
            if (o === e) continue
            if (o.kind != Kind.ASTEROID && o.kind != Kind.RIVAL) continue
            if (o.radius < e.radius * 0.9f) continue
            val ddx = e.x - o.x
            val ddy = e.y - o.y
            val dd = hypot(ddx, ddy)
            val touch = e.radius + o.radius
            if (dd >= touch || dd < 0.001f) continue
            val nx = ddx / dd
            val ny = ddy / dd
            e.x = o.x + nx * touch
            e.y = o.y + ny * touch
            val vn = e.vx * nx + e.vy * ny
            if (vn < 0f) {
                e.vx -= nx * vn * 1.6f
                e.vy -= ny * vn * 1.6f
                e.spinSpeed += vn * 0.004f
                if (o.kind == Kind.RIVAL) {
                    o.vx += nx * vn * 0.5f
                    o.vy += ny * vn * 0.5f
                }
                emit((e.x + o.x) / 2f, (e.y + o.y) / 2f, Palette.ROCK, 6, 140f)
            }
        }

        // Come lo que alcanza
        var i = 0
        while (i < entities.size) {
            val o = entities[i]
            if (o === e || o.kind == Kind.RIVAL || o.hazard) { i++; continue }
            if (o.radius >= e.radius * 0.9f) { i++; continue }
            if (hypot(o.x - e.x, o.y - e.y) < e.radius + o.radius * 0.4f) {
                e.ownMass += o.mass
                e.radius = (16f * e.ownMass.pow(1f / 3f)).coerceAtLeast(8f)
                entities.removeAt(i)
                continue
            }
            i++
        }
    }

    // --- Misiones de la partida ---
    var missions: List<Mission> = emptyList(); private set
    var missionBanner = 0f; private set
    var missionText = ""; private set
    private var noHitTime = 0f

    private fun completeMission(m: Mission) {
        m.done = true
        crystal += m.reward
        missionText = m.title
        missionBanner = 3f
        voice.say(Crew.mision[rnd.nextInt(Crew.mision.size)])
        haptics.big()
        sfx.levelUp()
        pushFloat(px, py - planetRadius * 1.8f, "+${m.reward}", Palette.LIFE, true)
    }

    private fun missionProgress(goal: Goal, amount: Int = 1) {
        for (m in missions) {
            if (m.goal != goal || m.done) continue
            if (m.bump(amount)) completeMission(m)
        }
    }

    private fun missionReach(goal: Goal, value: Int) {
        for (m in missions) {
            if (m.goal != goal || m.done) continue
            if (m.reach(value)) completeMission(m)
        }
    }

    private fun updateMissions(dt: Float) {
        if (mutatorBanner > 0f) mutatorBanner -= dt
        if (missionBanner > 0f) missionBanner -= dt
        noHitTime += dt
        missionReach(Goal.SOBREVIVIR_SIN_GOLPE, noHitTime.toInt())
        missionReach(Goal.ALCANZAR_NIVEL, level)
        missionReach(Goal.LLEGAR_REGION, maxRegionIndex)
        missionReach(Goal.CADENA_COMBO, combo)
        missionReach(Goal.JUNTAR_ENERGIA, energy)
    }

    // --- Hitos: un tesoro en el corazon de cada region ---
    class Landmark(
        val x: Float, val y: Float, val region: Region,
        var taken: Boolean = false, var orbitAnnounced: Boolean = false
    )

    val landmarks = ArrayList<Landmark>()
    var landmarkBanner = 0f; private set
    var landmarkName = ""; private set

    private fun buildLandmarks() {
        landmarks.clear()
        for (i in Regions.ALL.indices) {
            val reg = Regions.ALL[i]
            val outer = if (i + 1 < Regions.ALL.size) Regions.ALL[i + 1].innerRadius else reg.innerRadius + 16000f
            val d = (reg.innerRadius + outer) / 2f
            val a = (i * 2.399f) + 0.7f
            landmarks.add(Landmark(cos(a) * d, sin(a) * d, reg))
        }
    }

    /** El hito mas cercano que aun no has visitado. */
    fun pendingLandmark(): Landmark? {
        var best: Landmark? = null
        var bestD = Float.MAX_VALUE
        for (l in landmarks) {
            if (l.taken) continue
            val d = hypot(l.x - px, l.y - py)
            if (d < bestD) { bestD = d; best = l }
        }
        return best
    }

    private fun checkLandmarks() {
        for (l in landmarks) {
            if (l.taken) continue
            if (hypot(l.x - px, l.y - py) < planetRadius * 2.2f + 90f) {
                l.taken = true
                val bonus = 40 + regionIndex * 60
                crystal += 6 + regionIndex * 4
                score += bonus.toLong() * 25L
                energy += 30
                missionProgress(Goal.ENCONTRAR_HITO)
                landmarkName = l.region.landmark
                voice.say(Crew.hito(l.region.landmark), true)
                landmarkBanner = 3.4f
                hitStop = kotlin.math.max(hitStop, 0.2f)
                haptics.big()
                pushFloat(l.x, l.y, "+${6 + regionIndex * 4} cristal", Palette.CRYSTAL, true)
                emit(l.x, l.y, Palette.CRYSTAL, 60, 420f)
                sfx.evolve()
            }
        }
    }

    // --- Muerte ---
    var deathCause: String = ""; private set
    var lastReward: RunReward? = null; private set

    // --- Segunda oportunidad por anuncio ---
    @Volatile var awaitingRevive = false; private set
    @Volatile private var deathFinalized = false
    var adReviveUsed = false; private set
    var rewardDoubled = false; private set
    var reviveCountdown = 0f; private set
    val canDoubleReward: Boolean
        get() = !rewardDoubled && (lastReward?.total ?: 0) > 0
    private var lastDamageAt = -99f
    private var lastHitKind: Kind? = null

    // --- Mejoras permanentes ---
    private var gravBonus = 1f
    private var speedBonus = 1f
    private var shieldSeconds = 6f
    private var shieldCost = 14
    private var startMass = MASS_START
    private var revivesLeft = 0
    var peakMass = MASS_START; private set

    private fun applyUpgrades() {
        gravBonus = 1f + prefs.upgradeLevel(Upgrade.GRAVEDAD) * 0.09f
        speedBonus = 1f + prefs.upgradeLevel(Upgrade.VELOCIDAD) * 0.07f
        val esc = prefs.upgradeLevel(Upgrade.ESCUDO)
        shieldSeconds = 6f + esc * 2f
        shieldCost = 14 - esc * 2
        startMass = MASS_START * (1f + prefs.upgradeLevel(Upgrade.NUCLEO) * 0.55f)
        revivesLeft = prefs.upgradeLevel(Upgrade.RENACER)
    }

    // --- Control ---
    private var touching = false
    private var anchorX = 0f
    private var anchorY = 0f
    private var dragX = 0f
    private var dragY = 0f

    val planetRadius: Float
        get() = 16f * mass.pow(1f / 3f)

    /**
     * El campo crece con la masa, con las mejoras y, sobre todo, cuando no hay
     * comida cerca: asi el planeta nunca se queda sin nada que atraer.
     */
    val gravityRadius: Float
        get() = planetRadius * (1.75f + min(level, 60) * 0.03f) *
                gravBonus * (1f + scarcity * 0.5f) * (1f + runTime / 600f).coerceAtMost(1.25f)

    fun levelFor(m: Float): Int = levelOf(m)

    val level: Int get() = levelFor(mass)

    /** Lo mas lejos que llego el planeta en esta partida. */
    val maxLevel: Int get() = levelFor(peakMass)
    val maxStage: Stage get() = Stage.forLevel(maxLevel)

    val stage: Stage get() = Stage.forLevel(level)

    /** En que clase de mundo se esta convirtiendo. */
    val planetType: PlanetType
        get() = PlanetType.of(level, regionIndex, water, energy, life, crystal)

    val typeHint: String
        get() = PlanetType.nextHint(planetType, water, energy, life, crystal)

    /** Distancia al centro del universo. */
    val distanceFromCore: Float get() = hypot(px, py)

    val region: Region get() = Regions.forDistance(distanceFromCore)
    val regionIndex: Int get() = Regions.indexForDistance(distanceFromCore)
    var maxRegionIndex = 0; private set

    /** Distancia que falta para la proxima frontera, o -1 si ya no hay mas. */
    val toFrontier: Float
        get() {
            val f = Regions.nextFrontier(distanceFromCore)
            return if (f < 0f) -1f else f - distanceFromCore
        }

    val nextRegion: Region? get() = Regions.next(distanceFromCore)

    /** Si puedes cruzar la siguiente frontera con la masa que tienes. */
    val canCrossFrontier: Boolean
        get() = (nextRegion?.gateMass ?: Float.MAX_VALUE) <= mass

    var gateWarning = 0f; private set

    /** Progreso 0..1 dentro del nivel actual. */
    val levelProgress: Float
        get() {
            val lo = massForLevel(level)
            val hi = massForLevel(level + 1)
            return ((mass - lo) / (hi - lo)).coerceIn(0f, 1f)
        }

    private fun massForLevel(l: Int): Float = MASS_BASE * LEVEL_FACTOR.pow(l - 1)

    /** La partida se acelera poco a poco: mas masa y mas tiempo, mas velocidad. */
    private val timeBoost: Float get() = (1f + runTime / 300f * 0.30f).coerceAtMost(1.35f)

    private val maxSpeed: Float get() = (170f + planetRadius * 4.4f) * speedBonus * timeBoost * mSpeed

    fun resize(w: Float, h: Float) {
        width = w
        height = h
    }

    fun start() {
        applyUpgrades()
        phase = Phase.PLAYING
        px = 0f; py = 0f; pvx = 0f; pvy = 0f
        mass = startMass
        peakMass = startMass
        water = 0; energy = 0; life = 0; crystal = 0
        score = 0L
        runTime = 0f
        invuln = 0f; shieldTime = 0f; boostTime = 0f; boostCooldown = 0f
        shake = 0f; levelFlash = 0f; stageBanner = 0f
        lastStage = Stage.ASTEROIDE
        entities.clear()
        for (p in particles) p.alive = false
        for (f in floats) f.alive = false
        trailCount = 0
        trailHead = 0
        hitStop = 0f
        deathAnim = 0f
        awaitingRevive = false
        deathFinalized = false
        adReviveUsed = false
        rewardDoubled = false
        reviveCountdown = 0f
        lastReward = null
        noHitTime = 0f
        missionBanner = 0f
        rnd = Random(System.nanoTime())
        missions = Mission.roll(rnd, prefs.bestLevel)
        mutator = Mutator.roll(rnd)
        mutatorBanner = if (mutator == Mutator.NINGUNO) 0f else 4f
        copilotTimer = 14f
        lastSuggestion = ""
        talkTurn = 0
        sightTimer = 3f
        blackHoleSeenAt = -999f
        cometSeenAt = -999f
        voice.say(
            if (mutator == Mutator.NINGUNO) Crew.inicio[rnd.nextInt(Crew.inicio.size)]
            else "Capitán, hoy el universo trae una regla nueva: ${mutator.title}. ${mutator.desc}",
            true
        )
        if (mutator == Mutator.COLOSO) {
            mass = startMass * 4f
            peakMass = mass
        }
        skin.regenerate(rnd)
        eventTimer = 18f
        pulse = Pulse.COSECHA
        pulseTimer = Pulse.COSECHA.seconds
        rivalTimer = 24f
        supernovaTimer = 0f
        maxRegionIndex = 0
        landmarkBanner = 0f
        gateWarning = 0f
        buildLandmarks()
        hungerTimer = 0f
        scarcity = 0f
        prefs.clearSavedRun()
        combo = 0; bestCombo = 0; comboTimer = 0f
        deathCause = ""; lastDamageAt = -99f; lastHitKind = null
        camX = 0f; camY = 0f
        scale = 1f
        touching = false
        populateInitial()
    }

    fun toMenu() {
        phase = Phase.MENU
        prepareMenu()
    }

    /** Guarda el estado para poder continuar la partida mas tarde. */
    fun saveRun() {
        if (phase != Phase.PLAYING && phase != Phase.PAUSED) return
        prefs.saveRun(
            mass, peakMass, score, runTime, water, energy, life, crystal,
            bestCombo, maxRegionIndex
        )
    }

    /** Retoma la partida guardada. El universo se vuelve a generar alrededor. */
    fun continueRun() {
        applyUpgrades()
        phase = Phase.PLAYING
        px = 0f; py = 0f; pvx = 0f; pvy = 0f
        mass = prefs.runMass()
        peakMass = prefs.runPeak()
        score = prefs.runScore()
        runTime = prefs.runTime()
        water = prefs.runWater()
        energy = prefs.runEnergy()
        life = prefs.runLife()
        crystal = prefs.runCrystal()
        bestCombo = prefs.runBestCombo()
        maxRegionIndex = prefs.runRegion()
        awaitingRevive = false
        deathFinalized = false
        adReviveUsed = false
        rewardDoubled = false
        lastReward = null
        combo = 0; comboTimer = 0f
        invuln = 2.5f; shieldTime = 0f; boostTime = 0f; boostCooldown = 0f
        hungerTimer = 0f
        deathCause = ""; lastDamageAt = -99f; lastHitKind = null
        shake = 0f; levelFlash = 0f; stageBanner = 0f
        lastStage = stage
        entities.clear()
        for (p in particles) p.alive = false
        rnd = Random(System.nanoTime())
        skin.regenerate(rnd)
        eventTimer = 18f
        pulse = Pulse.COSECHA
        pulseTimer = Pulse.COSECHA.seconds
        rivalTimer = 24f
        supernovaTimer = 0f
        maxRegionIndex = 0
        landmarkBanner = 0f
        gateWarning = 0f
        buildLandmarks()
        camX = 0f; camY = 0f
        scale = 1f
        touching = false
        populateInitial()
    }

    fun toShop() {
        if (phase == Phase.MENU) phase = Phase.SHOP
    }

    fun shopBack() {
        if (phase == Phase.SHOP) phase = Phase.MENU
    }

    fun pause() {
        if (phase == Phase.PLAYING) phase = Phase.PAUSED
    }

    fun resumePlay() {
        if (phase == Phase.PAUSED) phase = Phase.PLAYING
    }

    var tutorialPage = 0; private set

    fun startTutorial() {
        tutorialPage = 0
        phase = Phase.TUTORIAL
    }

    /** @return true si el tutorial termino. */
    fun tutorialNext(total: Int): Boolean {
        tutorialPage++
        if (tutorialPage >= total) {
            tutorialPage = 0
            prefs.tutorialSeen = true
            phase = Phase.MENU
            prepareMenu()
            return true
        }
        return false
    }

    fun tutorialSkip() {
        tutorialPage = 0
        prefs.tutorialSeen = true
        phase = Phase.MENU
        prepareMenu()
    }

    fun toSkins() {
        if (phase == Phase.MENU) phase = Phase.SKINS
    }

    fun skinsBack() {
        if (phase == Phase.SKINS) phase = Phase.MENU
    }

    fun toRecords() {
        if (phase == Phase.MENU) phase = Phase.RECORDS
    }

    fun recordsBack() {
        if (phase == Phase.RECORDS) phase = Phase.MENU
    }

    /** Universo decorativo que se ve detras del menu principal. */
    fun prepareMenu() {
        if (phase != Phase.MENU) return
        applyUpgrades()
        px = 0f; py = 0f; pvx = 0f; pvy = 0f
        mass = MASS_START
        camX = 0f; camY = 0f
        entities.clear()
        populateInitial()
    }

    // ------------------------------------------------------------------
    // Entrada
    // ------------------------------------------------------------------

    fun onTouchDown(x: Float, y: Float) {
        touching = true
        anchorX = x; anchorY = y
        dragX = x; dragY = y
    }

    fun onTouchMove(x: Float, y: Float) {
        dragX = x; dragY = y
    }

    fun onTouchUp() {
        touching = false
    }

    fun tryBoost() {
        if (phase != Phase.PLAYING) return
        if (boostCooldown > 0f || boostTime > 0f) return
        val fiery = planetType == PlanetType.ARDIENTE
        val cost = if (fiery) 3 else 6
        if (energy < cost) return
        energy -= cost
        boostTime = if (fiery) 2.3f else 1.5f
        boostCooldown = if (fiery) 2.4f else 3.2f
        sfx.boost()
    }

    fun tryShield() {
        if (phase != Phase.PLAYING) return
        if (shieldTime > 0f) return
        if (energy < shieldCost) return
        energy -= shieldCost
        shieldTime = shieldSeconds
        sfx.shield()
    }

    // ------------------------------------------------------------------
    // Simulacion
    // ------------------------------------------------------------------

    fun update(dtRaw: Float) {
        var dt = dtRaw.coerceAtMost(0.05f)
        if (hitStop > 0f) {
            hitStop -= dt
            dt *= 0.07f
        }
        if (deathAnim > 0f) {
            deathAnim -= dtRaw
            dt = dtRaw * 0.35f
        }

        if (levelFlash > 0f) levelFlash -= dt
        if (stageBanner > 0f) stageBanner -= dt
        if (shake > 0f) shake = max(0f, shake - dt * 2.4f)

        if (phase == Phase.PAUSED) return

        if (phase == Phase.DEAD && awaitingRevive && deathAnim <= 0f) {
            reviveCountdown -= dtRaw
            if (reviveCountdown <= 0f) finalizeDeath()
        }

        if (phase != Phase.PLAYING) {
            updateParticles(dt)
            updateFloats(dt)
            updateCamera(dt)
            return
        }

        runTime += dt
        if (mass > peakMass) peakMass = mass

        // Entropia amable: solo muerde si dejas de comer, nunca te quita la etapa
        // alcanzada y jamas puede matarte. Sirve para empujarte, no para castigarte.
        hungerTimer += dt
        val grace = if (planetType == PlanetType.OCEANICO) HUNGER_GRACE * 2f else HUNGER_GRACE
        if (hungerTimer > grace * 2.5f && rnd.nextFloat() < dt * 0.25f) {
            voice.say(Crew.hambre[rnd.nextInt(Crew.hambre.size)])
        }
        if (hungerTimer > grace) {
            val ramp = (1f + runTime / 240f).coerceAtMost(2f)
            val rate = (0.0035f + regionIndex * 0.0010f) * ramp * mDecay
            val floor = massForLevel(stage.minLevel)
            if (mass > floor) {
                mass = kotlin.math.max(floor, mass - mass * rate * dt)
            }
        }

        if (comboTimer > 0f) {
            comboTimer -= dt
            if (comboTimer <= 0f) combo = 0
        }

        if (invuln > 0f) invuln -= dt
        if (shieldTime > 0f) shieldTime -= dt
        if (boostTime > 0f) boostTime -= dt
        if (boostCooldown > 0f) boostCooldown -= dt

        advancePulse(dt)
        updateSupernova(dt)
        movePlanet(dt)
        enforceFrontier(dt)
        checkLandmarks()
        if (regionIndex > maxRegionIndex) {
            maxRegionIndex = regionIndex
            announce("Has entrado en ${region.name}")
            voice.say(Crew.briefing[regionIndex.coerceIn(0, Crew.briefing.size - 1)], true)
            sfx.evolve()
        }
        if (landmarkBanner > 0f) landmarkBanner -= dt
        updateEntities(dt)
        meteorImpacts(dt)
        manageRivals(dt)
        updateParticles(dt)
        updateFloats(dt)
        updateCopilot(dt)
        pushTrail(dt)
        updateMissions(dt)
        manageSpawning(dt)
        updateEvents(dt)
        updateCamera(dt)

        score += (dt * (4 + level)).toLong()

        if (mass <= 1f) die()
    }

    private fun movePlanet(dt: Float) {
        val speedCap = maxSpeed * (if (boostTime > 0f) 1.95f else 1f)
        if (touching) {
            val dx = dragX - anchorX
            val dy = dragY - anchorY
            val d = hypot(dx, dy)
            val deadZone = 12f
            if (d > deadZone) {
                val maxDrag = min(width, height) * 0.22f
                val power = ((d - deadZone) / maxDrag).coerceIn(0f, 1f)
                val nx = dx / d
                val ny = dy / d
                val targetVx = nx * speedCap * power
                val targetVy = ny * speedCap * power
                val k = 1f - exp(-6f * dt)
                pvx += (targetVx - pvx) * k
                pvy += (targetVy - pvy) * k
            }
        } else {
            // Inercia: sigue desplazandose y frena suavemente.
            val damp = exp(-0.9f * dt)
            pvx *= damp
            pvy *= damp
        }

        // Corrientes espaciales de la region.
        val cs = region.currentStrength
        if (cs > 0f) {
            pvx += sin(py * 0.0016f) * cs * dt
            pvy += cos(px * 0.0014f) * cs * dt * 0.6f
        }

        px += pvx * dt
        py += pvy * dt
    }

    /** Las fronteras no se cruzan con nivel, se cruzan con masa. */
    private fun enforceFrontier(dt: Float) {
        if (gateWarning > 0f) gateWarning -= dt
        val nx = nextRegion ?: return
        val d = distanceFromCore
        val edge = nx.innerRadius - 40f
        if (d < edge || mass >= nx.gateMass) return
        // Clavar la posicion en la barrera: empujar la velocidad no bastaba,
        // el control por arrastre la sobreescribia cada fotograma.
        val inv = 1f / d.coerceAtLeast(1f)
        val nxv = px * inv
        val nyv = py * inv
        px = nxv * edge
        py = nyv * edge
        val outward = pvx * nxv + pvy * nyv
        if (outward > 0f) {
            pvx -= nxv * outward
            pvy -= nyv * outward
        }
        shake = kotlin.math.max(shake, 0.35f)
        if (gateWarning <= 0f) {
            gateWarning = 3f
            voice.say(Crew.frontera)
            announce("Frontera sellada: necesitas mas masa")
            sfx.impact()
        }
    }

    private fun updateCamera(dt: Float) {
        // El alejamiento supera al crecimiento: cuanto mayor eres, mas universo ves.
        var apparent = 22f + 26f * (1f - exp(-level / 20f))
        if (mutator == Mutator.OSCURIDAD) apparent *= 1.75f
        val targetScale = (apparent / planetRadius).coerceIn(0.06f, 3f)
        val ks = 1f - exp(-3.5f * dt)
        scale += (targetScale - scale) * ks
        val kc = 1f - exp(-9f * dt)
        camX += (px - camX) * kc
        camY += (py - camY) * kc
    }

    private fun updateEntities(dt: Float) {
        measureScarcity(dt)
        val pr = planetRadius
        val gr = gravityRadius
        val visR = visibleWorldRadius() * 1.9f
        val cs = region.currentStrength

        var i = 0
        while (i < entities.size) {
            val e = entities[i]
            e.age += dt
            e.spin += e.spinSpeed * dt

            when (e.kind) {
                Kind.METEOR -> { /* velocidad fija definida al nacer */ }
                Kind.COMET -> { /* trayectoria recta */ }
                else -> {
                    if (cs > 0f) {
                        e.vx += sin(e.y * 0.0016f) * cs * dt * 0.5f
                        e.vy += cos(e.x * 0.0014f) * cs * dt * 0.3f
                    }
                }
            }

            if (e.kind == Kind.RIVAL) updateRival(e, dt)

            val dx = px - e.x
            val dy = py - e.y
            val dist = hypot(dx, dy).coerceAtLeast(0.001f)

            if (e.kind == Kind.BLACKHOLE) {
                devourAround(e, dt)
                // El agujero negro atrae al jugador.
                val reach = e.radius * 6f
                if (dist < reach) {
                    var f = (1f - dist / reach).pow(1.6f) * 900f
                    if (planetType == PlanetType.VACIO) f *= 0.35f
                    pvx -= dx / dist * f * dt
                    pvy -= dy / dist * f * dt
                    if (dist < e.radius * 0.75f) {
                        impact(e, 0.22f)
                    }
                }
            } else if (e.kind == Kind.STAR && !absorbable(e)) {
                // Irradia energia solo en su corona: acercarse de mas quema.
                if (dist > e.radius * 1.2f && dist < e.radius * 2.8f) {
                    if (rnd.nextFloat() < dt * 2.4f) {
                        energy += 1
                        score += 4
                        emit(e.x, e.y, Palette.ENERGY, 2, 60f)
                    }
                }
                if (dist < pr + e.radius * 0.55f) impact(e, 0.2f)
            } else if (e.hazard) {
                if (planetType == PlanetType.HELADO && e.kind == Kind.METEOR && dist < gr * 1.3f) {
                    val brake = 1f - 1.8f * dt
                    e.vx *= brake
                    e.vy *= brake
                }
                if (dist < pr + e.radius * 0.7f) {
                    impact(e, 0.14f)
                }
            } else {
                val canEat = absorbable(e)
                if (canEat && dist < gr) {
                    e.pulled = true
                    val f = (1f - dist / gr).pow(1.3f) * (520f + pr * 6f)
                    e.vx += dx / dist * f * dt
                    e.vy += dy / dist * f * dt
                } else if (!canEat && e.kind != Kind.STAR && dist < gr * 1.3f) {
                    // Captura orbital: lo que no puedes comer tambien cae en tu
                    // campo, pero gira a tu alrededor en vez de venir de frente.
                    e.pulled = true
                    val f = (1f - dist / (gr * 1.3f)).pow(1.4f) * (150f + pr * 2.2f)
                    val nx = dx / dist
                    val ny = dy / dist
                    e.vx += (nx * f + -ny * f * 0.85f) * dt
                    e.vy += (ny * f + nx * f * 0.85f) * dt
                } else {
                    e.pulled = false
                }

                val touch = pr + e.radius
                if (canEat) {
                    if (dist < pr + e.radius * 0.4f) absorb(e)
                } else if (dist < touch) {
                    collideSolid(e, dist, dx, dy, touch)
                }
            }

            e.x += e.vx * dt
            e.y += e.vy * dt

            if (!e.alive || hypot(e.x - camX, e.y - camY) > visR) {
                entities.removeAt(i)
            } else {
                i++
            }
        }
    }

    /**
     * Choque solido contra un cuerpo que no puedes tragarte. No se atraviesa:
     * te frena, te separa y te cuesta masa segun lo fuerte que haya sido.
     */
    private fun collideSolid(e: Entity, dist: Float, dx: Float, dy: Float, touch: Float) {
        val d = dist.coerceAtLeast(0.001f)
        val nx = dx / d
        val ny = dy / d

        // Separacion dura: el planeta queda fuera del otro cuerpo
        px = e.x + nx * touch
        py = e.y + ny * touch

        // Rebote: se invierte la componente de velocidad que entraba
        val vn = pvx * nx + pvy * ny
        if (vn < 0f) {
            pvx -= nx * vn * 1.7f
            pvy -= ny * vn * 1.7f
            // El otro cuerpo tambien acusa el golpe
            val massRatio = (mass / (mass + e.radius * 0.6f)).coerceIn(0.05f, 0.9f)
            e.vx -= nx * vn * massRatio * 0.8f
            e.vy -= ny * vn * massRatio * 0.8f
        }

        // Dano proporcional a lo fuerte del impacto y a lo grande que sea
        val speed = kotlin.math.abs(vn)
        if (speed > 70f && invuln <= 0f) {
            val sizeFactor = (e.radius / planetRadius).coerceIn(0.5f, 3f)
            impact(e, (0.05f + speed / 6000f) * sizeFactor)
        } else if (invuln <= 0f) {
            shake = kotlin.math.max(shake, 0.25f)
            haptics.tick()
        }
    }

    /** 0 = hay comida de sobra a la vista, 1 = desierto. */
    private fun measureScarcity(dt: Float) {
        val reach = visibleWorldRadius()
        var edible = 0
        for (e in entities) {
            if (e.hazard) continue
            if (e.radius >= planetRadius * 0.92f) continue
            if (e.distanceTo(px, py) < reach) edible++
        }
        val target = (region.targetEntities * 0.42f).coerceAtLeast(6f)
        val want = (1f - edible / target).coerceIn(0f, 1f)
        val k = 1f - exp(-1.2f * dt)
        scarcity += (want - scarcity) * k
    }

    /** Un agujero negro se traga todo lo que entra en su horizonte, y engorda. */
    private fun devourAround(bh: Entity, dt: Float) {
        val reach = bh.radius * 5.5f
        var i = 0
        while (i < entities.size) {
            val o = entities[i]
            if (o === bh || o.kind == Kind.BLACKHOLE) { i++; continue }
            val dx = bh.x - o.x
            val dy = bh.y - o.y
            val d = hypot(dx, dy)
            if (d > reach) { i++; continue }
            val f = (1f - d / reach).pow(1.5f) * 1400f
            o.vx += dx / d.coerceAtLeast(0.001f) * f * dt
            o.vy += dy / d.coerceAtLeast(0.001f) * f * dt
            if (d < bh.radius * 0.85f) {
                bh.radius += (o.radius * 0.06f).coerceAtMost(3.2f)
                emit(o.x, o.y, Palette.VOID, 4, 90f)
                entities.removeAt(i)
                continue
            }
            i++
        }
    }

    /** Un meteorito no solo te golpea a ti: revienta contra lo que encuentre. */
    private fun meteorImpacts(dt: Float) {
        var i = 0
        while (i < entities.size) {
            val m = entities[i]
            if (m.kind != Kind.METEOR) { i++; continue }
            var exploded = false
            for (o in entities) {
                if (o === m) continue
                if (o.kind == Kind.METEOR || o.kind == Kind.DUST || o.kind == Kind.BLACKHOLE) continue
                val d = hypot(m.x - o.x, m.y - o.y)
                if (d > m.radius + o.radius * 0.8f) continue
                explode(m.x, m.y, m.radius)
                when (o.kind) {
                    Kind.RIVAL -> {
                        o.ownMass *= 0.78f
                        o.radius = (16f * o.ownMass.pow(1f / 3f)).coerceAtLeast(8f)
                        if (o.ownMass < 1.2f) o.alive = false
                    }
                    Kind.ASTEROID -> {
                        o.radius *= 0.6f
                        if (o.radius < 6f) o.alive = false
                    }
                    else -> o.alive = false
                }
                exploded = true
                break
            }
            if (exploded) {
                entities.removeAt(i)
            } else {
                i++
            }
        }
    }

    private fun explode(x: Float, y: Float, r: Float) {
        emit(x, y, Palette.DANGER, 20, 260f)
        emit(x, y, Palette.ENERGY, 12, 190f)
        val reach = r * 3.4f
        for (o in entities) {
            val d = hypot(o.x - x, o.y - y)
            if (d > reach || d < 0.001f) continue
            val f = (1f - d / reach) * 520f
            o.vx += (o.x - x) / d * f
            o.vy += (o.y - y) / d * f
        }
        if (hypot(px - x, py - y) < reach) shake = kotlin.math.max(shake, 0.6f)
        sfx.impact()
    }

    private fun absorbable(e: Entity): Boolean {
        if (e.hazard) return false
        if (mutator == Mutator.COLOSO && e.radius < planetRadius * 0.22f) return false
        return e.radius < planetRadius * 0.92f
    }

    private fun absorb(e: Entity) {
        e.alive = false
        mass += e.mass * mFeed
        val before = level
        when (e.kind) {
            Kind.WATER -> { water += 2; emit(e.x, e.y, Palette.WATER, 9, 150f) }
            Kind.ENERGY -> { energy += 2; emit(e.x, e.y, Palette.ENERGY, 9, 150f) }
            Kind.LIFE -> { life += 2; emit(e.x, e.y, Palette.LIFE, 9, 150f) }
            Kind.CRYSTAL -> {
                missionProgress(Goal.ABSORBER_CRISTALES)
                crystal += (if (planetType == PlanetType.CRISTALINO) 2 else 1) * mCrystal
                emit(e.x, e.y, Palette.CRYSTAL, 14, 190f)
            }
            Kind.STAR -> { energy += 24; emit(e.x, e.y, Palette.ENERGY, 26, 260f) }
            Kind.COMET -> {
                missionProgress(Goal.ABSORBER_COMETAS)
                water += 3; energy += 3; crystal += 1
                emit(e.x, e.y, Palette.COMET, 18, 220f)
            }
            Kind.CHEST -> {
                water += 6; energy += 6; life += 6; crystal += 2
                emit(e.x, e.y, Palette.CRYSTAL, 28, 240f)
            }
            Kind.RIVAL -> {
                crystal += 4
                energy += 15
                score += 600
                emit(e.x, e.y, Palette.DANGER, 34, 300f)
                missionProgress(Goal.DEVORAR_RIVAL)
                val who = Rivals.name(e.nameIdx)
                announce("Has devorado a $who")
                voice.say(Crew.rivalAbsorbido(who))
            }
            Kind.ASTEROID -> {
                missionProgress(Goal.ABSORBER_ASTEROIDES)
                emit(e.x, e.y, Palette.ROCK, 12, 170f)
            }
            else -> emit(e.x, e.y, Palette.DUST, 5, 110f)
        }
        hungerTimer = 0f
        combo++
        if (combo > bestCombo) bestCombo = combo
        comboTimer = if (planetType == PlanetType.VIVIENTE) 9f else 4.5f
        val gained = ((e.mass * 120f).toLong() + 2) * comboMultiplier
        score += gained
        sfx.absorb(e.kind, combo)

        val chunky = e.mass > 0.35f
        if (chunky) {
            hitStop = kotlin.math.max(hitStop, 0.055f)
            haptics.pop()
            pushFloat(e.x, e.y, "+$gained", Palette.TEXT, true)
            if (comboMultiplier > 1) {
                pushFloat(e.x, e.y - e.radius * 1.4f, "x$comboMultiplier", Palette.ENERGY)
            }
        } else {
            haptics.tick()
            if (combo % 3 == 0) pushFloat(e.x, e.y, "+$gained", Palette.TEXT_DIM)
        }
        if (level > before) onLevelUp(before)
    }

    private fun onLevelUp(before: Int) {
        levelFlash = 0.7f
        hitStop = kotlin.math.max(hitStop, 0.07f)
        haptics.levelUp()
        pushFloat(px, py - planetRadius * 1.6f, "NIVEL $level", Palette.CRYSTAL, true)
        sfx.levelUp()
        val st = stage
        if (st != lastStage) {
            lastStage = st
            stageBanner = 2.6f
            hitStop = kotlin.math.max(hitStop, 0.16f)
            haptics.big()
            Crew.evolucion[st]?.let { voice.say(it, true) }
            sfx.evolve()
            emit(px, py, Palette.CRYSTAL, 40, 320f)
        }
    }

    private fun impact(e: Entity, severity: Float) {
        if (invuln > 0f) return
        if (shieldTime > 0f) {
            shieldTime = 0f
            invuln = 1.1f
            shake = 0.5f
            emit(px, py, Palette.WATER, 22, 240f)
            sfx.shieldBreak()
            if (e.kind == Kind.METEOR) e.alive = false
            return
        }
        invuln = 1.25f
        shake = 1f
        hitStop = kotlin.math.max(hitStop, 0.1f)
        haptics.hit()
        combo = 0
        comboTimer = 0f
        lastDamageAt = runTime
        lastHitKind = e.kind
        noHitTime = 0f
        var scaled = (severity * mDamage * (1f + stage.ordinal * 0.30f)).coerceAtMost(0.55f)
        if (planetType == PlanetType.METALICO) scaled *= 0.7f
        mass *= (1f - scaled)
        score = max(0L, score - 25L)
        emit(px, py, Palette.DANGER, 24, 260f)
        if (rnd.nextFloat() < 0.4f) voice.say(Crew.golpe[rnd.nextInt(Crew.golpe.size)])
        pushFloat(px, py - planetRadius * 1.3f, "-${(scaled * 100).toInt()}%", Palette.DANGER, true)
        sfx.impact()
        if (e.kind == Kind.METEOR) e.alive = false
        if (mass <= 1f) die()
    }

    private fun die() {
        if (phase == Phase.DEAD) return
        if (revivesLeft > 0) {
            revivesLeft--
            revive()
            return
        }
        phase = Phase.DEAD
        deathCause = if (runTime - lastDamageAt > 1.5f) {
            "Te consumio la entropia"
        } else when (lastHitKind) {
            Kind.METEOR -> "Te destrozo un meteorito"
            Kind.BLACKHOLE -> "Te trago un agujero negro"
            Kind.STAR -> "Te calcino una estrella"
            Kind.ASTEROID -> "Chocaste con un asteroide mayor"
            else -> "Tu planeta se desintegro"
        }
        deathAnim = 2.1f
        hitStop = 0.3f
        haptics.death()
        voice.say(Crew.muerte[rnd.nextInt(Crew.muerte.size)], true)
        emit(px, py, Palette.DANGER, 90, 440f)
        emit(px, py, Palette.ROCK, 70, 300f)
        sfx.death()

        // Si queda una segunda oportunidad, la partida no se cierra todavia.
        awaitingRevive = !adReviveUsed
        reviveCountdown = 9f
        if (!awaitingRevive) finalizeDeath()
    }

    /** Cierra la partida de verdad: puntua, guarda el registro y paga. */
    fun finalizeDeath() {
        if (deathFinalized) return
        deathFinalized = true
        awaitingRevive = false
        prefs.clearSavedRun()
        prefs.submit(score, maxLevel, crystal)
        lastReward = prefs.finishRun(score, crystal)
        prefs.discoverType(planetType.name)
        prefs.addRecord(
            RunRecord(
                score, maxLevel, maxStage.title, crystal,
                System.currentTimeMillis(), planetType.name
            )
        )
    }

    /** El jugador vio el anuncio: vuelve con la mitad de lo que llego a tener. */
    fun reviveFromAd() {
        if (phase != Phase.DEAD || deathFinalized) return
        adReviveUsed = true
        awaitingRevive = false
        deathAnim = 0f
        phase = Phase.PLAYING
        mass = kotlin.math.max(2.6f, peakMass * 0.5f)
        invuln = 4f
        shieldTime = 4f
        hungerTimer = 0f
        combo = 0
        comboTimer = 0f
        shake = 1f
        announce("Segunda oportunidad")
        voice.say(Crew.renacer, true)
        haptics.big()
        sfx.evolve()
        emit(px, py, Palette.CRYSTAL, 70, 400f)
        var i = 0
        while (i < entities.size) {
            val e = entities[i]
            if (e.hazard && e.distanceTo(px, py) < gravityRadius * 3.2f) entities.removeAt(i) else i++
        }
    }

    /** El jugador vio el anuncio: se lleva el doble de cristal. */
    fun doubleReward() {
        val rw = lastReward ?: return
        if (rewardDoubled || rw.total <= 0) return
        rewardDoubled = true
        prefs.addCrystal(rw.total)
        haptics.big()
        sfx.levelUp()
    }

    /** Segunda oportunidad: recupera parte de la masa alcanzada y limpia el peligro. */
    private fun revive() {
        mass = kotlin.math.max(2.6f, peakMass * 0.35f)
        invuln = 3.2f
        shieldTime = 2.5f
        shake = 1f
        announce("Has renacido")
        haptics.big()
        hitStop = kotlin.math.max(hitStop, 0.2f)
        emit(px, py, Palette.CRYSTAL, 50, 340f)
        sfx.evolve()
        var i = 0
        while (i < entities.size) {
            val e = entities[i]
            if (e.hazard && e.distanceTo(px, py) < gravityRadius * 2.6f) entities.removeAt(i)
            else i++
        }
    }

    // ------------------------------------------------------------------
    // Aparicion de objetos
    // ------------------------------------------------------------------

    private fun visibleWorldRadius(): Float = hypot(width, height) / 2f / scale

    private fun populateInitial() {
        val r = region
        repeat(r.targetEntities) {
            val ang = rnd.nextFloat() * 6.2832f
            val d = visibleWorldRadius() * (0.25f + rnd.nextFloat() * 0.9f)
            spawnAt(px + cos(ang) * d, py + sin(ang) * d, r, true)
        }
        // Un puñado de polvo al alcance de la mano: absorber algo en 2 segundos
        repeat(9) {
            val ang = rnd.nextFloat() * 6.2832f
            val d = planetRadius * (2.2f + rnd.nextFloat() * 3.4f)
            val e = Spawner.create(
                if (it % 3 == 0) Kind.ENERGY else Kind.DUST,
                px + cos(ang) * d, py + sin(ang) * d, planetRadius, rnd
            )
            entities.add(e)
        }
    }

    private fun manageSpawning(dt: Float) {
        val r = region
        var pulseFactor = when (pulse) {
            Pulse.COSECHA -> 1.3f
            Pulse.TURBULENCIA -> 0.7f
            Pulse.SUCESO -> 1f
        }
        // Los primeros segundos deciden si alguien juega una segunda partida.
        if (runTime < 20f) pulseFactor *= 1.6f
        if (mutator == Mutator.DILUVIO) pulseFactor *= 1.8f
        spawnAccum += dt * 14f * pulseFactor
        val target = (r.targetEntities * pulseFactor).toInt()
        val deficit = target - entities.size
        if (deficit <= 0) { spawnAccum = 0f; return }
        while (spawnAccum >= 1f && entities.size < MAX_ENTITIES && entities.size < target) {
            spawnAccum -= 1f
            val ang = rnd.nextFloat() * 6.2832f
            val d = visibleWorldRadius() * (1.05f + rnd.nextFloat() * 0.35f)
            spawnAt(camX + cos(ang) * d, camY + sin(ang) * d, r, false)
        }
    }

    /** Lanza el objeto hacia donde ESTARA el jugador, no hacia donde esta. */
    private fun launchAt(e: Entity, speed: Float, spread: Float) {
        val d = hypot(px - e.x, py - e.y)
        val t = (d / speed).coerceAtMost(4.5f)
        val tx = px + pvx * t * 0.85f
        val ty = py + pvy * t * 0.85f
        val ang = kotlin.math.atan2(ty - e.y, tx - e.x) + (rnd.nextFloat() - 0.5f) * spread
        e.vx = cos(ang) * speed
        e.vy = sin(ang) * speed
    }

    private fun spawnAt(x: Float, y: Float, r: Region, initial: Boolean) {
        var kind = Spawner.pickKind(r, rnd)
        if (initial && (kind == Kind.METEOR || kind == Kind.BLACKHOLE || kind == Kind.STAR)) {
            kind = Kind.DUST
        }
        if (mutator == Mutator.VETA) {
            if (kind == Kind.DUST && rnd.nextFloat() < 0.75f) kind = Kind.CRYSTAL
        }
        // Apertura sin amenazas: que haya algo que comer de inmediato.
        if (!initial && runTime < 18f && (kind == Kind.METEOR || kind == Kind.BLACKHOLE)) {
            kind = if (rnd.nextBoolean()) Kind.DUST else Kind.ENERGY
        }
        // En cosecha el universo perdona; en turbulencia aprieta.
        if (!initial) {
            if (pulse == Pulse.COSECHA && kind == Kind.METEOR && rnd.nextFloat() < 0.6f) {
                kind = Kind.DUST
            } else if (pulse == Pulse.TURBULENCIA && rnd.nextFloat() < 0.3f) {
                kind = Kind.METEOR
            }
        }
        val e = Spawner.create(kind, x, y, planetRadius, rnd)
        when (kind) {
            Kind.METEOR -> launchAt(e, 270f + planetRadius * 2.4f, 0.16f)
            Kind.COMET -> launchAt(e, 200f + planetRadius, 0.5f)
            Kind.ASTEROID -> {
                e.vx = (rnd.nextFloat() - 0.5f) * 44f
                e.vy = (rnd.nextFloat() - 0.5f) * 44f
            }
            else -> {
                e.vx = (rnd.nextFloat() - 0.5f) * 12f
                e.vy = (rnd.nextFloat() - 0.5f) * 12f
            }
        }
        if (mSpeed != 1f) {
            e.vx *= mSpeed
            e.vy *= mSpeed
        }
        entities.add(e)
    }

    // ------------------------------------------------------------------
    // Acontecimientos inesperados
    // ------------------------------------------------------------------

    var eventBanner: String? = null; private set
    var eventBannerTime = 0f; private set

    private fun updateEvents(dt: Float) {
        if (eventBannerTime > 0f) {
            eventBannerTime -= dt
            if (eventBannerTime <= 0f) eventBanner = null
        }
    }

    private fun triggerEvent() {
        when (rnd.nextInt(4)) {
            0 -> meteorShower()
            1 -> energyStorm()
            2 -> armSupernova()
            else -> spaceChest()
        }
    }

    // --- Supernova ---
    var supernovaTimer = 0f; private set
    var supernovaX = 0f; private set
    var supernovaY = 0f; private set
    var supernovaRadius = 0f; private set
    val supernovaArmed: Boolean get() = supernovaTimer > 0f

    /** Una estrella cercana empieza a latir. Ocho segundos para alejarse. */
    private fun armSupernova() {
        val a = rnd.nextFloat() * 6.2832f
        val d = visibleWorldRadius() * 0.55f
        supernovaX = px + cos(a) * d
        supernovaY = py + sin(a) * d
        supernovaRadius = visibleWorldRadius() * 1.15f
        supernovaTimer = 8f
        announce("SUPERNOVA INMINENTE")
        voice.say(Crew.supernova, true)
        haptics.big()
        sfx.evolve()
    }

    private fun updateSupernova(dt: Float) {
        if (supernovaTimer <= 0f) return
        supernovaTimer -= dt
        if (supernovaTimer > 0f) {
            if (rnd.nextFloat() < dt * 6f) {
                emit(supernovaX, supernovaY, Palette.STAR, 3, 220f)
            }
            return
        }
        detonateSupernova()
    }

    private fun detonateSupernova() {
        supernovaTimer = 0f
        val R = supernovaRadius
        emit(supernovaX, supernovaY, Palette.STAR, 120, 900f)
        emit(supernovaX, supernovaY, Palette.DANGER, 80, 700f)
        shake = 2.2f
        hitStop = 0.25f
        haptics.death()
        sfx.death()

        // Barre el sector: destruye lo pequeno y lanza lo demas
        var i = 0
        while (i < entities.size) {
            val e = entities[i]
            val d = hypot(e.x - supernovaX, e.y - supernovaY)
            if (d > R) { i++; continue }
            if (e.kind == Kind.BLACKHOLE) { i++; continue }
            if (e.radius < 30f || e.kind == Kind.METEOR) {
                entities.removeAt(i)
                continue
            }
            val f = (1f - d / R) * 1400f
            val dd = d.coerceAtLeast(0.001f)
            e.vx += (e.x - supernovaX) / dd * f
            e.vy += (e.y - supernovaY) / dd * f
            i++
        }

        // La onda te alcanza si no te apartaste
        val dp = hypot(px - supernovaX, py - supernovaY)
        if (dp < R) {
            val force = (1f - dp / R)
            val dd = dp.coerceAtLeast(0.001f)
            pvx += (px - supernovaX) / dd * force * 1600f
            pvy += (py - supernovaY) / dd * force * 1600f
            if (shieldTime > 0f) {
                shieldTime = 0f
                announce("El escudo aguanto la onda")
            } else {
                impact(Entity(Kind.STAR, supernovaX, supernovaY, 0f, 0f, 40f, 0f, 1), 0.3f * force)
            }
        } else {
            announce("Sobreviviste a la supernova")
            voice.say(Crew.supervivencia[rnd.nextInt(Crew.supervivencia.size)], true)
        }

        // Y deja atras la cosecha mas rica del juego
        repeat(34) {
            val a = rnd.nextFloat() * 6.2832f
            val dd = R * (0.15f + rnd.nextFloat() * 0.55f)
            val kind = when (rnd.nextInt(4)) {
                0 -> Kind.CRYSTAL
                1 -> Kind.ENERGY
                2 -> Kind.WATER
                else -> Kind.LIFE
            }
            val e = Spawner.create(kind, supernovaX + cos(a) * dd, supernovaY + sin(a) * dd, planetRadius, rnd)
            val sp = 60f + rnd.nextFloat() * 160f
            e.vx = cos(a) * sp
            e.vy = sin(a) * sp
            if (entities.size < MAX_ENTITIES) entities.add(e)
        }
    }

    private fun meteorShower() {
        announce("Lluvia de meteoritos")
        voice.say(Crew.lluvia[rnd.nextInt(Crew.lluvia.size)], true)
        val baseAng = rnd.nextFloat() * 6.2832f
        val d = visibleWorldRadius() * 1.2f
        repeat(9) {
            val a = baseAng + (rnd.nextFloat() - 0.5f) * 0.9f
            val x = camX + cos(a) * d
            val y = camY + sin(a) * d
            val e = Spawner.create(Kind.METEOR, x, y, planetRadius, rnd)
            launchAt(e, 310f + planetRadius * 2.6f, 0.22f)
            if (entities.size < MAX_ENTITIES) entities.add(e)
        }
    }

    private fun energyStorm() {
        announce("Tormenta de energia")
        voice.say(Crew.tormenta[rnd.nextInt(Crew.tormenta.size)], true)
        repeat(22) {
            val a = rnd.nextFloat() * 6.2832f
            val d = visibleWorldRadius() * (0.3f + rnd.nextFloat() * 0.8f)
            val e = Spawner.create(Kind.ENERGY, camX + cos(a) * d, camY + sin(a) * d, planetRadius, rnd)
            if (entities.size < MAX_ENTITIES) entities.add(e)
        }
    }

    private fun spaceChest() {
        announce("Cofre espacial")
        voice.say(Crew.cofre[rnd.nextInt(Crew.cofre.size)])
        val a = rnd.nextFloat() * 6.2832f
        val d = visibleWorldRadius() * 0.7f
        val e = Spawner.create(Kind.CHEST, px + cos(a) * d, py + sin(a) * d, planetRadius, rnd)
        entities.add(e)
    }

    private fun announce(text: String) {
        eventBanner = text
        eventBannerTime = 2.4f
    }

    // ------------------------------------------------------------------
    // Particulas
    // ------------------------------------------------------------------

    fun emit(x: Float, y: Float, color: Int, count: Int, speed: Float) {
        repeat(count) {
            val p = particles[particleCursor]
            particleCursor = (particleCursor + 1) % MAX_PARTICLES
            val a = rnd.nextFloat() * 6.2832f
            val s = speed * (0.25f + rnd.nextFloat() * 0.75f)
            p.x = x; p.y = y
            p.vx = cos(a) * s
            p.vy = sin(a) * s
            p.maxLife = 0.35f + rnd.nextFloat() * 0.55f
            p.life = p.maxLife
            p.size = 1.6f + rnd.nextFloat() * 2.6f
            p.color = color
            p.alive = true
        }
    }

    private fun updateParticles(dt: Float) {
        for (p in particles) {
            if (!p.alive) continue
            p.life -= dt
            if (p.life <= 0f) { p.alive = false; continue }
            p.x += p.vx * dt
            p.y += p.vy * dt
            val d = exp(-2.2f * dt)
            p.vx *= d
            p.vy *= d
        }
    }

    val isInvulnerable: Boolean get() = invuln > 0f
    val boostReady: Boolean get() = boostCooldown <= 0f &&
            energy >= (if (planetType == PlanetType.ARDIENTE) 3 else 6)
    val shieldReady: Boolean get() = shieldTime <= 0f && energy >= shieldCost
    val revives: Int get() = revivesLeft
    fun shakeOffset(): Float = if (shake <= 0f) 0f else shake * 14f
}
