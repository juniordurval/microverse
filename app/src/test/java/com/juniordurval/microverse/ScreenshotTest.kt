package com.juniordurval.microverse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/**
 * Dibuja cada pantalla del juego en horizontal y guarda una imagen en
 * app/build/screenshots. Sirve para revisar de un vistazo que ningun texto
 * se pise con otro, sin instalar nada en un telefono.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ScreenshotTest {

    private val outDir = File("build/screenshots").apply { mkdirs() }

    private fun setField(target: Any, name: String, value: Any) {
        val f = target.javaClass.getDeclaredField(name)
        f.isAccessible = true
        f.set(target, value)
    }

    private fun shoot(name: String, w: Int, h: Int, draw: (Canvas) -> Unit) {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.BLACK)
        draw(c)
        FileOutputStream(File(outDir, "$name.png")).use {
            bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun suite(tag: String, w: Int, h: Int, leftInset: Float) {
        val ctx = RuntimeEnvironment.getApplication()
        val prefs = Prefs(ctx)
        prefs.tutorialSeen = true
        val sfx = Sfx(prefs)
        val haptics = Haptics(ctx, prefs)
        val voice = Narrator(ctx, prefs)
        val game = Game(prefs, sfx, haptics, voice)
        val renderer = Renderer()
        val hud = Hud()
        game.resize(w.toFloat(), h.toFloat())
        hud.layout(w.toFloat(), h.toFloat(), 0f, 0f, leftInset, 0f)
        renderer.buildStars(w, h)

        fun world(c: Canvas) {
            renderer.drawBackground(c, game)
            renderer.drawLandmarks(c, game, 0f, 0f)
            renderer.drawEntities(c, game, 0f, 0f)
            renderer.drawPlanet(c, game, 0f, 0f)
            renderer.drawParticles(c, game, 0f, 0f)
        }

        game.prepareMenu()
        hud.tick(1f)
        shoot("$tag-01-menu", w, h) { world(it); hud.drawMenu(it, game, prefs) }

        shoot("$tag-02-tutorial", w, h) { world(it); hud.drawTutorial(it, 2) }
        shoot("$tag-03-tutorial-recursos", w, h) { world(it); hud.drawTutorial(it, 3) }

        game.start()
        repeat(240) { game.update(1f / 60f); hud.tick(1f / 60f) }
        voice.say(Crew.briefing[3], true)
        shoot("$tag-04-jugando-lira", w, h) { world(it); hud.drawPlaying(it, game) }

        game.pause()
        shoot("$tag-05-pausa", w, h) { world(it); hud.drawPlaying(it, game); hud.drawPaused(it, game) }
        game.resumePlay()

        setField(game, "crystal", 49)
        setField(game, "score", 8962L)
        setField(game, "mass", 0.5f)
        game.update(1f / 60f)
        shoot("$tag-06-segunda-oportunidad", w, h) {
            world(it); hud.drawPlaying(it, game); hud.drawReviveOffer(it, game, true)
        }
        game.finalizeDeath()
        shoot("$tag-07-planeta-destruido", w, h) {
            world(it); hud.drawPlaying(it, game); hud.drawDead(it, game, prefs)
        }

        for (i in 0 until 4) {
            prefs.addRecord(RunRecord(1200L * (i + 2), 6 + i * 4, "Protoplaneta", 20 + i, System.currentTimeMillis(), "ROCOSO"))
        }
        prefs.addCrystal(600)
        game.toMenu()
        shoot("$tag-08-registros", w, h) { world(it); hud.drawRecords(it, prefs) }
        shoot("$tag-09-mejoras", w, h) { world(it); hud.drawShop(it, prefs) }
        shoot("$tag-10-mundos", w, h) { world(it); hud.drawSkins(it, prefs) }
        shoot("$tag-11-menu-con-partida", w, h) { world(it); hud.drawMenu(it, game, prefs) }
    }

    @Test
    fun telefonoHorizontal() = suite("telefono", 2400, 1080, 90f)

    @Test
    fun tabletHorizontal() = suite("tablet", 2000, 1200, 0f)
}
