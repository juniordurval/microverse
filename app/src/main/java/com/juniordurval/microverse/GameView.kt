package com.juniordurval.microverse

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.max

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback, Runnable {

    private val prefs = Prefs(context)
    private val sfx = Sfx(prefs)
    private val haptics = Haptics(context, prefs)
    private val music = Music(prefs)
    private val voice = Narrator(context, prefs)
    private val game = Game(prefs, sfx, haptics, voice)
    private val renderer = Renderer()
    private val hud = Hud()

    private var thread: Thread? = null
    @Volatile private var running = false
    private var lastNanos = 0L
    private var deadAt = 0L

    private var controlPointer = -1
    private var drawError = ""
    @Volatile private var updateError = ""
    @Volatile private var laidOut = false
    private val errorPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
    /** Lo inyecta MainActivity: los anuncios necesitan la Activity. */
    var ads: Ads? = null
    var onPhase: ((Phase) -> Unit)? = null
    var onRequestName: (() -> Unit)? = null
    private var lastPhase: Phase? = null
    private var topInset = 0f
    private var bottomInset = 0f

    init {
        holder.addCallback(this)
        isFocusable = true
        sfx.prepare()
    }

    fun setInsets(top: Float, bottom: Float) {
        topInset = top
        bottomInset = bottom
        if (width > 0) hud.layout(width.toFloat(), height.toFloat(), topInset, bottomInset)
    }

    // ------------------------------------------------------------------

    override fun surfaceCreated(holder: SurfaceHolder) {
        resume()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        try {
            game.resize(width.toFloat(), height.toFloat())
            hud.layout(width.toFloat(), height.toFloat(), topInset, bottomInset)
            renderer.buildStars(width, height)
            game.prepareMenu()
            if (!prefs.tutorialSeen && game.phase == Phase.MENU) game.startTutorial()
            laidOut = true
        } catch (t: Throwable) {
            updateError = "layout " + t.javaClass.simpleName + ": " + (t.message ?: "")
            android.util.Log.e("MICROVERSE", "fallo al medir la pantalla", t)
            laidOut = true
        }
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        pause()
    }

    fun resume() {
        if (running) return
        running = true
        lastNanos = System.nanoTime()
        thread = Thread(this, "microverse-loop").also { it.start() }
    }

    fun pause() {
        music.stop()
        voice.stop()
        if (game.phase == Phase.PLAYING) {
            game.pause()
            game.saveRun()
        }
        running = false
        thread?.let {
            try { it.join(1200) } catch (e: InterruptedException) { }
        }
        thread = null
    }

    fun destroy() {
        pause()
        voice.release()
        music.release()
        sfx.release()
        renderer.release()
    }

    /** @return true si el gesto fue consumido (no cerrar la aplicacion). */
    fun handleBack(): Boolean {
        return when (game.phase) {
            Phase.PLAYING -> { game.pause(); game.saveRun(); true }
            Phase.PAUSED -> { game.resumePlay(); true }
            Phase.DEAD -> { game.toMenu(); true }
            Phase.SHOP -> { game.shopBack(); true }
            Phase.RECORDS -> { game.recordsBack(); true }
            Phase.SKINS -> { game.skinsBack(); true }
            Phase.TUTORIAL -> { game.tutorialSkip(); true }
            else -> false
        }
    }

    // ------------------------------------------------------------------

    override fun run() {
        while (running) {
            val now = System.nanoTime()
            var dt = (now - lastNanos) / 1_000_000_000f
            lastNanos = now
            if (dt > 0.1f) dt = 0.1f

            if (!laidOut) {
                try { Thread.sleep(8) } catch (e: InterruptedException) { }
                continue
            }

            try {
                val wasPlaying = game.phase == Phase.PLAYING
                game.update(dt)
                if (wasPlaying && game.phase == Phase.DEAD) deadAt = System.currentTimeMillis()
                renderer.tick(dt)
                hud.tick(dt)

                val ph = game.phase
                if (ph != lastPhase) {
                    lastPhase = ph
                    post { onPhase?.invoke(ph) }
                }
            } catch (t: Throwable) {
                // Antes esto mataba el hilo y dejaba la pantalla negra sin decir
                // nada. Ahora se anota, se registra y se sigue dibujando.
                if (updateError.isEmpty()) {
                    updateError = t.javaClass.simpleName + ": " + (t.message ?: "")
                    android.util.Log.e("MICROVERSE", "fallo al actualizar", t)
                }
            }

            // La musica es lo prescindible: que un fallo de audio no toque nada mas
            try {
                val calm = game.phase != Phase.PLAYING || game.pulse == Game.Pulse.COSECHA
                music.setMood(game.regionIndex, calm)
            } catch (t: Throwable) {
                android.util.Log.e("MICROVERSE", "fallo de musica", t)
            }

            drawFrame()

            val elapsed = (System.nanoTime() - now) / 1_000_000L
            val wait = 16L - elapsed
            if (wait > 0) {
                try { Thread.sleep(wait) } catch (e: InterruptedException) { }
            }
        }
    }

    /** Un fallo visible vale mil pantallas negras. */
    private fun drawErrorScreen(c: Canvas, titulo: String, detalle: String) {
        c.drawColor(Color.rgb(12, 10, 24))
        errorPaint.textSize = c.width / 46f
        errorPaint.color = Color.rgb(242, 120, 110)
        c.drawText(titulo, 24f, c.height * 0.42f, errorPaint)
        errorPaint.color = Color.rgb(220, 220, 235)
        val limite = (c.width - 48f)
        var resto = detalle
        var linea = 0
        while (resto.isNotEmpty() && linea < 4) {
            var corte = resto.length
            while (corte > 1 && errorPaint.measureText(resto.substring(0, corte)) > limite) corte--
            c.drawText(resto.substring(0, corte), 24f, c.height * 0.50f + linea * (c.width / 38f), errorPaint)
            resto = resto.substring(corte)
            linea++
        }
    }

    private fun drawFrame() {
        val h = holder
        if (!h.surface.isValid) return
        var canvas: Canvas? = null
        try {
            canvas = h.lockCanvas()
            if (canvas == null) return
            canvas.drawColor(Color.BLACK)
            if (updateError.isNotEmpty()) {
                drawErrorScreen(canvas, "Fallo al actualizar:", updateError)
                return
            }
            renderer.drawBackground(canvas, game)

            val shakeAmount = game.shakeOffset()
            var ox = 0f
            var oy = 0f
            if (shakeAmount > 0f) {
                ox = (Math.random().toFloat() - 0.5f) * shakeAmount
                oy = (Math.random().toFloat() - 0.5f) * shakeAmount
            }

            renderer.drawSupernova(canvas, game, ox, oy)
            renderer.drawLandmarks(canvas, game, ox, oy)
            renderer.drawEntities(canvas, game, ox, oy)
            if (game.phase == Phase.PLAYING || game.phase == Phase.PAUSED) {
                renderer.drawTrail(canvas, game, prefs.trail, ox, oy)
            }
            renderer.drawPlanet(canvas, game, ox, oy)
            renderer.drawParticles(canvas, game, ox, oy)
            renderer.drawFloats(canvas, game, ox, oy)

            when (game.phase) {
                Phase.PLAYING -> {
                    renderer.drawControl(canvas, game)
                    hud.drawPlaying(canvas, game)
                }
                Phase.MENU -> hud.drawMenu(canvas, game, prefs)
                Phase.SHOP -> hud.drawShop(canvas, prefs)
                Phase.RECORDS -> hud.drawRecords(canvas, prefs)
                Phase.SKINS -> hud.drawSkins(canvas, prefs)
                Phase.TUTORIAL -> hud.drawTutorial(canvas, game.tutorialPage)
                Phase.PAUSED -> {
                    hud.drawPlaying(canvas, game)
                    hud.drawPaused(canvas, game)
                }
                Phase.DEAD -> {
                    if (game.dying) {
                        hud.drawPlaying(canvas, game)
                    } else if (game.awaitingRevive) {
                        hud.drawReviveOffer(canvas, game, ads?.rewardedReady == true)
                    } else {
                        hud.drawDead(canvas, game, prefs)
                    }
                }
            }
        } catch (t: Throwable) {
            // Un fallo de dibujo no cierra la aplicacion, pero tampoco debe
            // dejar la pantalla en negro sin decir nada.
            drawError = t.javaClass.simpleName + ": " + (t.message ?: "")
            android.util.Log.e("MICROVERSE", "fallo al dibujar", t)
            try {
                canvas?.let { drawErrorScreen(it, "Fallo de dibujo:", drawError) }
            } catch (ignored: Throwable) {
            }
        } finally {
            if (canvas != null) {
                try { h.unlockCanvasAndPost(canvas) } catch (t: Throwable) { }
            }
        }
    }

    // ------------------------------------------------------------------

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked

        when (game.phase) {
            Phase.MENU -> {
                if (action == MotionEvent.ACTION_DOWN) {
                    val x = event.x
                    val y = event.y
                    when {
                        hud.soundRect.contains(x, y) -> prefs.soundOn = !prefs.soundOn
                        hud.musicRect.contains(x, y) -> {
                            prefs.musicOn = !prefs.musicOn
                            if (!prefs.musicOn) music.stop()
                        }
                        prefs.dailyAvailable && hud.dailyRect.contains(x, y) -> {
                            val got = prefs.claimDaily()
                            if (got > 0) { sfx.levelUp(); haptics.big() }
                        }
                        hud.vibrateRect.contains(x, y) -> {
                            prefs.vibrationOn = !prefs.vibrationOn
                            if (prefs.vibrationOn) haptics.pop()
                        }
                        hud.voiceRect.contains(x, y) -> {
                            prefs.voiceOn = !prefs.voiceOn
                            if (prefs.voiceOn) voice.say("Nucleo en linea.", true) else voice.stop()
                        }
                        hud.nameRect.contains(x, y) -> onRequestName?.invoke()
                        hud.helpRect.contains(x, y) -> game.startTutorial()
                        hud.upgradesRect.contains(x, y) -> game.toShop()
                        hud.recordsRect.contains(x, y) -> game.toRecords()
                        hud.skinsRect.contains(x, y) -> game.toSkins()
                        prefs.hasSavedRun() && hud.continueRect.contains(x, y) -> game.continueRun()
                        hud.playRect.contains(x, y) -> game.start()
                        // Con partida guardada, un toque al vacio no la borra
                        !prefs.hasSavedRun() -> game.start()
                        else -> { }
                    }
                }
                return true
            }
            Phase.RECORDS -> {
                if (action == MotionEvent.ACTION_DOWN) game.recordsBack()
                return true
            }
            Phase.SKINS -> {
                if (action == MotionEvent.ACTION_DOWN) game.skinsBack()
                return true
            }
            Phase.TUTORIAL -> {
                if (action == MotionEvent.ACTION_DOWN) {
                    val x = event.x
                    val y = event.y
                    if (hud.tutorialSkipRect.contains(x, y)) game.tutorialSkip()
                    else if (hud.tutorialNextRect.contains(x, y)) game.tutorialNext(hud.tutorialPages)
                }
                return true
            }
            Phase.PAUSED -> {
                if (action == MotionEvent.ACTION_DOWN) {
                    val x = event.x
                    val y = event.y
                    if (hud.resumeRect.contains(x, y)) {
                        game.resumePlay()
                    } else if (hud.exitRect.contains(x, y)) {
                        game.saveRun()
                        game.toMenu()
                    }
                }
                return true
            }
            Phase.SHOP -> {
                if (action == MotionEvent.ACTION_DOWN) {
                    val x = event.x
                    val y = event.y
                    when {
                        hud.shopBackRect.contains(x, y) -> game.shopBack()
                        hud.shopTabPower.contains(x, y) -> hud.shopTab = 0
                        hud.shopTabStyle.contains(x, y) -> hud.shopTab = 1
                        hud.shopTab == 0 -> {
                            val ups = Upgrade.values()
                            for (i in ups.indices) {
                                if (hud.shopRows[i].contains(x, y)) {
                                    if (prefs.buyUpgrade(ups[i])) {
                                        sfx.levelUp(); haptics.pop()
                                    } else sfx.impact()
                                    break
                                }
                            }
                        }
                        else -> {
                            val ts = Trail.values()
                            for (i in ts.indices) {
                                if (hud.trailRows[i].contains(x, y)) {
                                    if (prefs.selectOrBuyTrail(ts[i])) {
                                        sfx.levelUp(); haptics.pop()
                                    } else sfx.impact()
                                    break
                                }
                            }
                        }
                    }
                }
                return true
            }
            Phase.DEAD -> {
                if (action == MotionEvent.ACTION_DOWN && !game.dying &&
                    System.currentTimeMillis() - deadAt > 400L
                ) {
                    val x = event.x
                    val y = event.y
                    if (game.awaitingRevive) {
                        if (hud.reviveRect.contains(x, y)) {
                            val a = ads
                            if (a != null && a.rewardedReady) {
                                a.showRewarded({ game.reviveFromAd() }, { })
                            }
                        } else if (hud.declineRect.contains(x, y)) {
                            game.finalizeDeath()
                        }
                    } else if (hud.doubleRect.contains(x, y) && game.canDoubleReward) {
                        val a = ads
                        if (a != null && a.rewardedReady) {
                            a.showRewarded({ game.doubleReward() }, { })
                        }
                    } else if (hud.retryRect.contains(x, y)) {
                        val a = ads
                        if (a != null) a.maybeShowInterstitial { game.start() } else game.start()
                    } else if (hud.menuRect.contains(x, y)) {
                        val a = ads
                        if (a != null) a.maybeShowInterstitial { game.toMenu() } else game.toMenu()
                    }
                }
                return true
            }
            Phase.PLAYING -> { /* se maneja abajo */ }
        }

        when (action) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex
                val id = event.getPointerId(idx)
                val x = event.getX(idx)
                val y = event.getY(idx)
                if (hud.pauseRect.contains(x, y)) {
                    game.pause()
                    game.saveRun()
                } else if (hud.boostRect.contains(x, y)) {
                    game.tryBoost()
                } else if (hud.shieldRect.contains(x, y)) {
                    game.tryShield()
                } else if (controlPointer == -1) {
                    controlPointer = id
                    game.onTouchDown(x, y)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (controlPointer != -1) {
                    val idx = event.findPointerIndex(controlPointer)
                    if (idx >= 0) game.onTouchMove(event.getX(idx), event.getY(idx))
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                val id = event.getPointerId(event.actionIndex)
                if (id == controlPointer || action == MotionEvent.ACTION_CANCEL) {
                    controlPointer = -1
                    game.onTouchUp()
                }
            }
        }
        return true
    }
}
