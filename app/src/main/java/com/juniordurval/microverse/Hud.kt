package com.juniordurval.microverse

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

class Hud {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
    }
    private val textThin = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.SANS_SERIF
    }
    private val r = RectF()
    private val arrow = android.graphics.Path()

    val boostRect = RectF()
    val shieldRect = RectF()
    val playRect = RectF()
    val upgradesRect = RectF()
    val retryRect = RectF()
    val menuRect = RectF()
    val soundRect = RectF()
    val recordsRect = RectF()
    val continueRect = RectF()
    val skinsRect = RectF()
    val skinsBackRect = RectF()
    val helpRect = RectF()
    val vibrateRect = RectF()
    val voiceRect = RectF()
    val musicRect = RectF()
    val dailyRect = RectF()
    val reviveRect = RectF()
    val declineRect = RectF()
    val doubleRect = RectF()
    val pauseRect = RectF()
    val resumeRect = RectF()
    val exitRect = RectF()
    val tutorialNextRect = RectF()
    val tutorialSkipRect = RectF()
    private val stageCards = Array(PlanetType.values().size) { RectF() }
    val shopBackRect = RectF()
    val recordsBackRect = RectF()
    val shopRows = Array(Upgrade.values().size) { RectF() }
    val trailRows = Array(Trail.values().size) { RectF() }
    val shopTabPower = RectF()
    val shopTabStyle = RectF()
    val nameRect = RectF()
    /** Boton para hablar con LIRA durante la partida. */
    val talkRect = RectF()
    private var captionLeft = 0f
    private var captionRight = 0f
    private var captionBottom = 0f
    private var wrapKey = ""
    private val wrapped = ArrayList<String>()
    var shopTab = 0
    val recordRows = Array(Prefs.MAX_RECORDS) { RectF() }
    private val dateFmt = SimpleDateFormat("d MMM  HH:mm", Locale.getDefault())

    private var w = 0f
    private var h = 0f
    private var u = 0f
    private var top = 0f
    private var time = 0f
    private var landscape = false
    private var bottomPad = 0f
    /** Margenes laterales: en horizontal la camara o el notch quedan a un lado. */
    private var sideL = 0f
    private var sideR = 0f

    /** Reduce el tamano del texto hasta que quepa en el ancho dado. */
    private fun fitText(p: Paint, textStr: String, maxWidth: Float, desired: Float): Float {
        p.textSize = desired
        var size = desired
        while (size > desired * 0.45f && p.measureText(textStr) > maxWidth) {
            size *= 0.92f
            p.textSize = size
        }
        return size
    }

    fun layout(
        width: Float, height: Float, topInset: Float, bottomInset: Float,
        leftInset: Float = 0f, rightInset: Float = 0f
    ) {
        w = width
        h = height
        landscape = width > height
        u = min(width, height) / 100f
        top = max(topInset, height * 0.025f)
        bottomPad = bottomInset
        sideL = max(u * 5f, leftInset + u * 2f)
        sideR = max(u * 5f, rightInset + u * 2f)

        val bs = u * 13f
        val bx = w - sideR - u * 1f - bs
        val by = h - bottomInset - u * 6f - bs
        boostRect.set(bx, by, bx + bs, by + bs)
        shieldRect.set(bx - bs - u * 4f, by, bx - u * 4f, by + bs)

        val pw = u * 56f
        val ph = u * 14f
        val ph2 = u * 11f
        val py0 = h * 0.52f
        playRect.set((w - pw) / 2f, py0, (w + pw) / 2f, py0 + ph)
        val uy = py0 + ph + u * 4f
        upgradesRect.set((w - pw) / 2f, uy, (w + pw) / 2f, uy + ph2)
        val ry = uy + ph2 + u * 3f
        recordsRect.set((w - pw) / 2f, ry, (w + pw) / 2f, ry + ph2)

        val recTop = top + u * (if (landscape) 19f else 22f)
        if (landscape) {
            gridRows(recordRows, recTop, h * 0.82f, 3, u * 1.2f)
        } else {
            val recH = (h * 0.78f - recTop) / recordRows.size
            for (i in recordRows.indices) {
                recordRows[i].set(
                    u * 5f, recTop + recH * i + u * 1f,
                    w - u * 5f, recTop + recH * (i + 1) - u * 1f
                )
            }
        }
        if (landscape) {
            recordsBackRect.set((w - u * 36f) / 2f, h * 0.855f, (w + u * 36f) / 2f, h * 0.855f + u * 10.5f)
            skinsBackRect.set((w - u * 36f) / 2f, h * 0.865f, (w + u * 36f) / 2f, h * 0.865f + u * 10f)
        } else {
            recordsBackRect.set((w - u * 36f) / 2f, h * 0.84f, (w + u * 36f) / 2f, h * 0.84f + u * 12f)
            skinsBackRect.set((w - u * 36f) / 2f, h * 0.86f, (w + u * 36f) / 2f, h * 0.86f + u * 12f)
        }

        val rw2 = u * 60f
        reviveRect.set((w - rw2) / 2f, h * 0.55f, (w + rw2) / 2f, h * 0.55f + u * 14f)
        val dy = if (landscape) h * 0.715f else h * 0.70f
        declineRect.set((w - u * 34f) / 2f, dy, (w + u * 34f) / 2f, dy + u * 9f)
        doubleRect.set((w - u * 54f) / 2f, h * 0.625f, (w + u * 54f) / 2f, h * 0.625f + u * 11f)

        val ps = u * 9f
        pauseRect.set(w / 2f - ps / 2f, top + u * 1.5f, w / 2f + ps / 2f, top + u * 1.5f + ps)

        val bw2 = u * 50f
        resumeRect.set((w - bw2) / 2f, h * 0.48f, (w + bw2) / 2f, h * 0.48f + u * 13f)
        val ey = if (landscape) h * 0.64f else h * 0.60f
        exitRect.set((w - bw2) / 2f, ey, (w + bw2) / 2f, ey + u * 13f)

        if (landscape) {
            tutorialNextRect.set((w - bw2) / 2f, h * 0.71f, (w + bw2) / 2f, h * 0.71f + u * 12f)
            tutorialSkipRect.set((w - u * 30f) / 2f, h * 0.86f, (w + u * 30f) / 2f, h * 0.86f + u * 10f)
        } else {
            tutorialNextRect.set((w - bw2) / 2f, h * 0.78f, (w + bw2) / 2f, h * 0.78f + u * 13f)
            tutorialSkipRect.set((w - u * 30f) / 2f, h * 0.88f, (w + u * 30f) / 2f, h * 0.88f + u * 10f)
        }

        val cardTop = top + u * (if (landscape) 18f else 20f)
        if (landscape) {
            // Dos columnas de cuatro: en una sola las fichas se pisan
            gridRows(stageCards, cardTop, h * 0.84f, 4, u * 1f)
        } else {
            val cardH = (h * 0.82f - cardTop) / stageCards.size
            for (i in stageCards.indices) {
                stageCards[i].set(
                    u * 5f, cardTop + cardH * i + u * 1f,
                    w - u * 5f, cardTop + cardH * (i + 1) - u * 1f
                )
            }
        }

        val ss2 = u * 11f
        val rEdge = w - sideR - u * 1f
        helpRect.set(sideL + u * 1f, top, sideL + u * 1f + ss2, top + ss2)
        vibrateRect.set(rEdge - ss2 * 2f - u * 3f, top, rEdge - ss2 - u * 3f, top + ss2)
        voiceRect.set(rEdge - ss2 * 3f - u * 6f, top, rEdge - ss2 * 2f - u * 6f, top + ss2)
        musicRect.set(rEdge - ss2 * 4f - u * 9f, top, rEdge - ss2 * 3f - u * 9f, top + ss2)

        val tabW = (w - u * 12f) / 2f
        shopTabPower.set(u * 5f, top + u * 18f, u * 5f + tabW, top + u * 27f)
        shopTabStyle.set(w - u * 5f - tabW, top + u * 18f, w - u * 5f, top + u * 27f)

        val trailTop = top + u * 30f
        val trailH = (h * 0.80f - trailTop) / trailRows.size
        for (i in trailRows.indices) {
            trailRows[i].set(
                u * 5f, trailTop + trailH * i + u * 0.8f,
                w - u * 5f, trailTop + trailH * (i + 1) - u * 0.8f
            )
        }

        val bw = u * 36f
        if (landscape) {
            // Dos columnas: cada mejora necesita unas 20 unidades de alto
            gridRows(shopRows, top + u * 18f, h * 0.835f, 3, u * 1.2f)
            shopBackRect.set((w - bw) / 2f, h * 0.86f, (w + bw) / 2f, h * 0.86f + u * 10f)
        } else {
            val rowTop = top + u * 31f
            val rowH = (h * 0.80f - rowTop) / shopRows.size
            for (i in shopRows.indices) {
                shopRows[i].set(
                    u * 5f, rowTop + rowH * i + u * 1.5f,
                    w - u * 5f, rowTop + rowH * (i + 1) - u * 1.5f
                )
            }
            shopBackRect.set((w - bw) / 2f, h * 0.84f, (w + bw) / 2f, h * 0.84f + u * 12f)
        }
        val mw = u * 36f
        if (landscape) {
            // Fin de partida en dos columnas: los botones viven a la derecha
            val rx = w * 0.70f
            doubleRect.set(rx - u * 30f, h * 0.615f, rx + u * 30f, h * 0.615f + u * 9.5f)
            retryRect.set(rx - u * 28f, h * 0.74f, rx + u * 28f, h * 0.74f + u * 11f)
            menuRect.set(rx - u * 18f, h * 0.87f, rx + u * 18f, h * 0.87f + u * 8.5f)
        } else {
            retryRect.set((w - pw) / 2f, h * 0.695f, (w + pw) / 2f, h * 0.695f + ph)
            menuRect.set((w - mw) / 2f, h * 0.695f + ph + u * 4f, (w + mw) / 2f, h * 0.695f + ph * 1.85f + u * 4f)
        }
        val ss = u * 11f
        soundRect.set(rEdge - ss, top, rEdge, top + ss)

        // LIRA: boton para hablarle y subtitulos de lo que dice
        val tr = u * 6f
        if (landscape) {
            val tcx = sideL + u * 22f + u * 6f + tr
            val tcy = h - bottomPad - u * 3f - u * 7f
            talkRect.set(tcx - tr, tcy - tr, tcx + tr, tcy + tr)
            captionLeft = talkRect.right + u * 2f
            captionRight = shieldRect.left - u * 4f
            captionBottom = h - bottomPad - u * 3f
        } else {
            val tcx = sideL + tr
            val tcy = boostRect.top - u * 6f - tr
            talkRect.set(tcx - tr, tcy - tr, tcx + tr, tcy + tr)
            captionLeft = talkRect.right + u * 2f
            captionRight = w - sideR
            captionBottom = talkRect.bottom + u * 1f
        }
    }

    /** Reparte filas en dos columnas, llenando primero la izquierda. */
    private fun gridRows(rows: Array<RectF>, y0: Float, y1: Float, perCol: Int, gap: Float) {
        val colGap = u * 4f
        val colW = (w - sideL - sideR - colGap) / 2f
        val rowH = (y1 - y0) / perCol
        for (i in rows.indices) {
            val col = i / perCol
            val row = i % perCol
            val x0 = sideL + col * (colW + colGap)
            rows[i].set(x0, y0 + rowH * row + gap, x0 + colW, y0 + rowH * (row + 1) - gap)
        }
    }

    fun tick(dt: Float) { time += dt }

    // ------------------------------------------------------------------

    fun drawPlaying(canvas: Canvas, g: Game) {
        val pad = sideL
        val inner = w - sideL - sideR

        // ---------- Banda superior ----------
        text.color = Palette.TEXT
        text.textAlign = Paint.Align.LEFT
        text.textSize = u * 5.6f
        canvas.drawText("Nv ${g.level}", pad, top + u * 6f, text)

        textThin.color = Palette.TEXT_DIM
        textThin.textAlign = Paint.Align.LEFT
        textThin.textSize = u * 3.6f
        canvas.drawText(g.stage.title, pad, top + u * 10.6f, textThin)

        text.textAlign = Paint.Align.RIGHT
        text.textSize = fitText(text, formatScore(g.score), inner * 0.44f, u * 5.6f)
        canvas.drawText(formatScore(g.score), w - sideR, top + u * 6f, text)
        textThin.textAlign = Paint.Align.RIGHT
        textThin.textSize = fitText(textThin, g.region.name, inner * 0.46f, u * 3.6f)
        canvas.drawText(g.region.name, w - sideR, top + u * 10.6f, textThin)

        // Barra de nivel
        val barY = top + u * 13.6f
        val barH = u * 1.5f
        fill.shader = null
        r.set(pad, barY, w - sideR, barY + barH)
        fill.color = Color.argb(80, 255, 255, 255)
        canvas.drawRoundRect(r, barH, barH, fill)
        r.set(pad, barY, pad + inner * g.levelProgress, barY + barH)
        fill.color = Palette.CRYSTAL
        canvas.drawRoundRect(r, barH, barH, fill)

        // Barra de ritmo, debajo y con su etiqueta a la izquierda
        drawPulseBar(canvas, g, barY + u * 3.6f)

        // Recursos
        val chipY = barY + u * 8.2f
        val chipH = u * 7f
        val gap = u * 2f
        val chipW = if (landscape) min((inner - gap * 3) / 4f, u * 24f)
                    else (inner - gap * 3) / 4f
        drawChip(canvas, pad, chipY, chipW, chipH, Kind.WATER, g.water)
        drawChip(canvas, pad + (chipW + gap), chipY, chipW, chipH, Kind.ENERGY, g.energy)
        drawChip(canvas, pad + (chipW + gap) * 2, chipY, chipW, chipH, Kind.LIFE, g.life)
        drawChip(canvas, pad + (chipW + gap) * 3, chipY, chipW, chipH, Kind.CRYSTAL, g.crystal)

        // Misiones: las tres en vertical, una rotando en horizontal
        drawMissions(canvas, g, chipY + chipH + u * 4.5f)

        if (g.mutator != Mutator.NINGUNO) {
            textThin.textAlign = Paint.Align.RIGHT
            textThin.color = g.mutator.color
            textThin.textSize = u * 2.9f
            canvas.drawText(g.mutator.title.uppercase(), w - sideR, chipY + chipH + u * 4.5f, textThin)
        }

        if (g.supernovaArmed) {
            val secs = g.supernovaTimer.toInt() + 1
            text.textAlign = Paint.Align.CENTER
            text.color = if (secs <= 3) Palette.DANGER else Palette.ENERGY
            text.textSize = fitText(text, "SUPERNOVA EN $secs", w - u * 10f, u * 7.5f)
            canvas.drawText("SUPERNOVA EN $secs", w / 2f, h * 0.17f, text)
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 3.4f
            canvas.drawText("sal del circulo", w / 2f, h * 0.205f, textThin)
        }

        drawPauseButton(canvas)
        drawCompass(canvas, g)
        if (g.maxLevel >= Stage.PROTOPLANETA.minLevel) drawMinimap(canvas, g)

        // Lo que dice LIRA, tambien escrito: no todos juegan con sonido
        drawCrew(canvas, g)

        // ---------- Banda inferior: avisos por encima de los subtitulos ----------
        var footY = if (landscape) h - bottomPad - u * 26f else talkRect.top - u * 4f
        if (g.gateWarning > 0f) {
            val nx = g.nextRegion
            if (nx != null) {
                val msg = "Necesitas mas masa para entrar en ${nx.name}"
                textThin.textAlign = Paint.Align.CENTER
                textThin.color = Palette.DANGER
                textThin.textSize = fitText(textThin, msg, inner * 0.74f, u * 3.6f)
                canvas.drawText(msg, w / 2f, footY, textThin)
                footY -= u * 4.6f
            }
        }
        val rival = g.biggestRival
        if (rival != null) {
            val pct = (rival.radius / g.planetRadius.coerceAtLeast(0.01f) * 100f).toInt()
            val winning = pct <= 100
            val msg = if (winning) "rival al $pct% de tu tamano" else "RIVAL MAYOR QUE TU  $pct%"
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = if (winning) Palette.TEXT_DIM else Palette.DANGER
            textThin.textSize = fitText(textThin, msg, inner * 0.62f, u * 3.4f)
            canvas.drawText(msg, w / 2f, footY, textThin)
        }
        if (g.starving) {
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Palette.DANGER
            textThin.textSize = u * 3.4f
            canvas.drawText("tu planeta se esta enfriando", w / 2f, footY - u * 9.2f, textThin)
        }

        // Botones de accion
        drawActionButton(canvas, boostRect, "IMPULSO", g.boostReady, g.boostTime > 0f, Palette.ENERGY)
        drawActionButton(canvas, shieldRect, "ESCUDO", g.shieldReady, g.shieldTime > 0f, Palette.WATER)

        // ---------- Avisos centrados ----------
        val midY = h * 0.30f
        if (g.mutatorBanner > 0f) {
            val a = (min(1f, g.mutatorBanner / 1f) * 255).toInt().coerceIn(0, 255)
            drawBanner(canvas, g.mutator.title.uppercase(), g.mutator.desc, midY,
                Color.argb(a, Color.red(g.mutator.color), Color.green(g.mutator.color), Color.blue(g.mutator.color)),
                Color.argb(a, 200, 205, 225))
        } else if (g.stageBanner > 0f) {
            val a = (min(1f, g.stageBanner / 0.6f) * 255).toInt().coerceIn(0, 255)
            drawBanner(canvas, g.stage.title.uppercase(), "tu planeta ha evolucionado",
                midY, Color.argb(a, 230, 215, 255), Color.argb(a, 200, 190, 230))
        } else if (g.landmarkBanner > 0f) {
            val a = (min(1f, g.landmarkBanner / 0.8f) * 255).toInt().coerceIn(0, 255)
            drawBanner(canvas, g.landmarkName.uppercase(), Guardians.lineFor(g.landmarkName),
                midY, Color.argb(a, 255, 236, 170), Color.argb(a, 230, 215, 180))
        } else if (g.missionBanner > 0f) {
            val a = (min(1f, g.missionBanner / 0.7f) * 255).toInt().coerceIn(0, 255)
            drawBanner(canvas, "MISION CUMPLIDA", g.missionText,
                midY, Color.argb(a, 69, 217, 106), Color.argb(a, 200, 220, 205))
        } else {
            val eb = g.eventBanner
            if (eb != null) {
                val a = (min(1f, g.eventBannerTime / 0.6f) * 255).toInt().coerceIn(0, 255)
                drawBanner(canvas, eb.uppercase(), "", midY, Color.argb(a, 255, 200, 160), 0)
            }
        }

        // Combo
        if (g.combo >= 5) {
            val mult = g.comboMultiplier
            text.textAlign = Paint.Align.CENTER
            text.color = if (mult > 1) Palette.ENERGY else Palette.TEXT
            text.textSize = if (mult > 1) u * 8f else u * 5.5f
            canvas.drawText("x$mult", w / 2f, h * 0.42f, text)
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 3f
            canvas.drawText("${g.combo} seguidos", w / 2f, h * 0.455f, textThin)
            val cw = u * 20f
            r.set(w / 2f - cw / 2f, h * 0.465f, w / 2f - cw / 2f + cw * g.comboFraction, h * 0.465f + u)
            fill.shader = null
            fill.color = Palette.ENERGY
            canvas.drawRoundRect(r, u * 0.5f, u * 0.5f, fill)
        }

        if (g.levelFlash > 0f) {
            fill.shader = null
            fill.color = Color.argb((g.levelFlash * 55).toInt().coerceIn(0, 255), 200, 180, 255)
            canvas.drawRect(0f, 0f, w, h, fill)
        }
    }

    /** Parte el texto en lineas que quepan en el ancho dado. */
    private fun wrap(p: Paint, s: String, maxW: Float): List<String> {
        val key = "${p.textSize}|$maxW|$s"
        if (key == wrapKey) return wrapped
        wrapKey = key
        wrapped.clear()
        val line = StringBuilder()
        for (word in s.split(' ')) {
            if (line.isEmpty()) {
                line.append(word)
            } else if (p.measureText(line.toString() + " " + word) <= maxW) {
                line.append(' ').append(word)
            } else {
                wrapped.add(line.toString())
                line.setLength(0)
                line.append(word)
            }
        }
        if (line.isNotEmpty()) wrapped.add(line.toString())
        return wrapped
    }

    /** LIRA: su retrato es un boton para hablarle, y al lado lo que esta diciendo. */
    private fun drawCrew(canvas: Canvas, g: Game) {
        val alpha = g.captionAlpha.coerceIn(0f, 1f)
        val cx = talkRect.centerX()
        val cy = talkRect.centerY()
        val br = talkRect.width() / 2f
        val talking = alpha > 0.01f

        fill.shader = null
        fill.style = Paint.Style.FILL
        fill.color = Color.argb(185, 8, 18, 32)
        canvas.drawCircle(cx, cy, br, fill)
        stroke.shader = null
        stroke.style = Paint.Style.STROKE
        stroke.strokeWidth = u * 0.5f
        val glow = if (talking) 0.75f + 0.25f * sin(time * 7f) else 0.55f
        stroke.color = Color.argb((255 * glow).toInt(), 110, 215, 255)
        canvas.drawCircle(cx, cy, br, stroke)

        // Silueta con casco de comunicaciones
        fill.color = Color.argb(235, 150, 225, 255)
        canvas.drawCircle(cx, cy - br * 0.2f, br * 0.27f, fill)
        r.set(cx - br * 0.5f, cy + br * 0.16f, cx + br * 0.5f, cy + br * 0.96f)
        canvas.drawArc(r, 180f, 180f, true, fill)
        stroke.strokeWidth = u * 0.35f
        stroke.color = Color.argb(235, 150, 225, 255)
        r.set(cx - br * 0.4f, cy - br * 0.6f, cx + br * 0.4f, cy + br * 0.2f)
        canvas.drawArc(r, 200f, 140f, false, stroke)
        canvas.drawLine(cx - br * 0.38f, cy - br * 0.12f, cx - br * 0.1f, cy + br * 0.06f, stroke)

        if (!talking) {
            textThin.textAlign = Paint.Align.LEFT
            textThin.color = Color.argb(150, 150, 200, 230)
            textThin.textSize = u * 2.6f
            canvas.drawText("toca para hablar con ${Crew.NAME}", captionLeft, cy + u * 1f, textThin)
            return
        }

        // Ondas de voz que salen del retrato mientras habla
        stroke.strokeWidth = u * 0.4f
        for (i in 0 until 3) {
            val hgt = br * (0.25f + 0.25f * (0.5f + 0.5f * sin(time * 11f + i * 1.7f)))
            val xx = cx + br + u * (1.2f + i * 1.1f)
            stroke.color = Color.argb((200 * alpha).toInt(), 110, 215, 255)
            canvas.drawLine(xx, cy - hgt, xx, cy + hgt, stroke)
        }

        val left = captionLeft + u * 3f
        val right = captionRight
        val maxW = right - left - u * 6f
        if (maxW < u * 20f) return
        textThin.textAlign = Paint.Align.LEFT
        var size = u * 3.1f
        textThin.textSize = size
        var lines = wrap(textThin, g.caption, maxW)
        if (lines.size > 3) {
            size = u * 2.7f
            textThin.textSize = size
            lines = wrap(textThin, g.caption, maxW)
        }
        val shown = min(lines.size, 4)
        val lineH = size * 1.3f
        val ph = u * 4.2f + shown * lineH + u * 1.4f
        val bottom = captionBottom
        val topY = bottom - ph
        val a = (alpha * 255).toInt()
        r.set(captionLeft + u * 2f, topY, right, bottom)
        fill.color = Color.argb((a * 0.78f).toInt(), 8, 14, 28)
        canvas.drawRoundRect(r, u * 2.4f, u * 2.4f, fill)
        stroke.strokeWidth = u * 0.3f
        stroke.color = Color.argb((a * 0.55f).toInt(), 110, 215, 255)
        canvas.drawRoundRect(r, u * 2.4f, u * 2.4f, stroke)

        text.textAlign = Paint.Align.LEFT
        text.color = Color.argb(a, 120, 220, 255)
        text.textSize = u * 2.4f
        canvas.drawText("${Crew.NAME}  ·  ${Crew.ROLE.uppercase()}", left + u * 1f, topY + u * 3.6f, text)
        textThin.color = Color.argb(a, 226, 236, 250)
        textThin.textSize = size
        for (i in 0 until shown) {
            canvas.drawText(lines[i], left + u * 1f, topY + u * 4.2f + lineH * (i + 1) - size * 0.25f, textThin)
        }
    }

    /** La oferta de segunda oportunidad, antes de cerrar la partida. */
    fun drawReviveOffer(canvas: Canvas, g: Game, adReady: Boolean) {
        fill.shader = null
        fill.color = Color.argb(205, 10, 4, 12)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.DANGER
        text.textSize = fitText(text, "PLANETA DESTRUIDO", w - u * 10f, u * 8f)
        canvas.drawText("PLANETA DESTRUIDO", w / 2f, h * 0.26f, text)

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.8f
        canvas.drawText(g.deathCause, w / 2f, h * 0.305f, textThin)

        text.color = Palette.TEXT
        text.textSize = u * 6f
        canvas.drawText("Nivel ${g.maxLevel}  ·  ${formatScore(g.score)}", w / 2f, h * 0.38f, text)

        textThin.color = Palette.TEXT
        textThin.textSize = u * 4f
        canvas.drawText("Vuelve con la mitad de tu masa", w / 2f, h * 0.45f, textThin)
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.2f
        canvas.drawText("una sola vez por partida", w / 2f, h * 0.485f, textThin)

        if (adReady) {
            val glow = 0.75f + 0.25f * sin(time * 4f)
            drawBigButton(canvas, reviveRect, "CONTINUAR  ▸  VER ANUNCIO", Palette.LIFE, glow)
        } else {
            drawBigButton(canvas, reviveRect, "ANUNCIO NO DISPONIBLE", Color.argb(90, 150, 155, 180), 1f)
        }
        drawBigButton(canvas, declineRect, "NO, GRACIAS", Color.argb(130, 160, 165, 190), 1f)

        // Cuenta atras
        val frac = (g.reviveCountdown / 9f).coerceIn(0f, 1f)
        val bw = u * 40f
        val barY = if (landscape) h * 0.84f else h * 0.805f
        r.set(w / 2f - bw / 2f, barY, w / 2f - bw / 2f + bw * frac, barY + u * 1.4f)
        fill.color = Palette.DANGER
        canvas.drawRoundRect(r, u * 0.7f, u * 0.7f, fill)
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3f
        canvas.drawText("${g.reviveCountdown.toInt() + 1} s", w / 2f, barY + u * 5f, textThin)
    }

    private fun drawBanner(canvas: Canvas, title: String, sub: String, y: Float, c1: Int, c2: Int) {
        val maxW = w - u * 10f
        text.textAlign = Paint.Align.CENTER
        text.color = c1
        text.textSize = fitText(text, title, maxW, u * 7f)
        canvas.drawText(title, w / 2f, y, text)
        if (sub.isNotEmpty()) {
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = c2
            textThin.textSize = fitText(textThin, sub, maxW, u * 3.8f)
            canvas.drawText(sub, w / 2f, y + u * 5f, textThin)
        }
    }

    /** El universo respira: cosecha, turbulencia, suceso. */
    private fun drawPulseBar(canvas: Canvas, g: Game, yy: Float) {
        val bw = (w - u * 10f) * 0.56f
        val x0 = w - u * 5f - bw
        val color = when (g.pulse) {
            Game.Pulse.COSECHA -> Palette.LIFE
            Game.Pulse.TURBULENCIA -> Palette.DANGER
            Game.Pulse.SUCESO -> Palette.ENERGY
        }
        fill.shader = null
        fill.color = Color.argb(70, 255, 255, 255)
        r.set(x0, yy, x0 + bw, yy + u * 1.1f)
        canvas.drawRoundRect(r, u * 0.6f, u * 0.6f, fill)
        fill.color = color
        r.set(x0, yy, x0 + bw * g.pulseFraction, yy + u * 1.1f)
        canvas.drawRoundRect(r, u * 0.6f, u * 0.6f, fill)
        textThin.textAlign = Paint.Align.LEFT
        textThin.color = color
        textThin.textSize = u * 2.7f
        canvas.drawText(g.pulse.title.uppercase(), u * 5f, yy + u * 1.1f, textThin)
    }

    /** Flecha en el borde: hacia donde merece la pena viajar. */
    /** Flecha en el borde: hacia donde merece la pena viajar. */
    private fun drawCompass(canvas: Canvas, g: Game) {
        val lm = g.pendingLandmark()
        val tx: Float
        val ty: Float
        val label: String
        val color: Int
        if (lm != null) {
            tx = lm.x; ty = lm.y
            label = lm.region.landmark
            color = Palette.ENERGY
        } else {
            val d = g.toFrontier
            if (d < 0f) return
            val dist = g.distanceFromCore.coerceAtLeast(1f)
            tx = g.px / dist * (dist + d)
            ty = g.py / dist * (dist + d)
            label = g.nextRegion?.name ?: return
            color = Palette.WATER
        }
        val dx = tx - g.px
        val dy = ty - g.py
        val dist = kotlin.math.hypot(dx, dy)
        if (dist < 1f) return
        val ang = kotlin.math.atan2(dy, dx)

        // Interseccion con un marco interior: la flecha vive en el borde
        val topBand = top + u * 34f
        val botBand = h - bottomPad - (if (landscape) u * 30f else u * 20f)
        val cxC = w / 2f
        val cyC = (topBand + botBand) / 2f
        val halfW = w / 2f - max(sideL, sideR) - u * 8f
        val halfH = ((botBand - topBand) / 2f).coerceAtLeast(u * 10f)
        val ca = kotlin.math.cos(ang)
        val sa = kotlin.math.sin(ang)
        val tX = if (kotlin.math.abs(ca) < 1e-4f) Float.MAX_VALUE else halfW / kotlin.math.abs(ca)
        val tY = if (kotlin.math.abs(sa) < 1e-4f) Float.MAX_VALUE else halfH / kotlin.math.abs(sa)
        val tt = min(tX, tY)
        val cx = cxC + ca * tt
        val cy = cyC + sa * tt

        fill.shader = null
        fill.color = Color.argb(120, 10, 12, 24)
        canvas.drawCircle(cx, cy, u * 5.2f, fill)
        canvas.save()
        canvas.rotate(Math.toDegrees(ang.toDouble()).toFloat(), cx, cy)
        fill.color = color
        arrow.reset()
        arrow.moveTo(cx + u * 3.2f, cy)
        arrow.lineTo(cx - u * 1.9f, cy - u * 2.2f)
        arrow.lineTo(cx - u * 0.7f, cy)
        arrow.lineTo(cx - u * 1.9f, cy + u * 2.2f)
        arrow.close()
        canvas.drawPath(arrow, fill)
        canvas.restore()

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = color
        textThin.textSize = u * 2.6f
        canvas.drawText("${(dist / 100f).toInt()}", cx, cy + u * 8.2f, textThin)
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = fitText(textThin, label, u * 34f, u * 2.3f)
        canvas.drawText(label, cx, cy + u * 11.2f, textThin)
    }

    /** Minimapa: se desbloquea al llegar a protoplaneta. */
    private fun drawMinimap(canvas: Canvas, g: Game) {
        val rad = u * 11f
        val cx = sideL + rad
        val cy = h - bottomPad - u * 6f - rad
        val span = 48000f

        fill.shader = null
        fill.color = Color.argb(150, 8, 10, 20)
        canvas.drawCircle(cx, cy, rad, fill)
        stroke.shader = null
        stroke.style = Paint.Style.STROKE
        stroke.strokeWidth = u * 0.4f
        stroke.color = Color.argb(90, 150, 160, 200)
        canvas.drawCircle(cx, cy, rad, stroke)

        // Anillos de las regiones
        stroke.strokeWidth = u * 0.3f
        for (i in Regions.ALL.indices) {
            val reg = Regions.ALL[i]
            if (reg.innerRadius <= 0f) continue
            val rr = rad * (reg.innerRadius / span)
            if (rr > rad) continue
            stroke.color = if (i <= g.maxRegionIndex + 1) Color.argb(110, 140, 180, 240)
            else Color.argb(45, 120, 130, 160)
            canvas.drawCircle(cx, cy, rr, stroke)
        }

        // Hitos pendientes
        for (l in g.landmarks) {
            if (l.taken) continue
            val lx = cx + (l.x / span) * rad
            val ly = cy + (l.y / span) * rad
            if (kotlin.math.hypot(lx - cx, ly - cy) > rad) continue
            fill.color = Palette.ENERGY
            canvas.drawCircle(lx, ly, u * 0.9f, fill)
        }

        // Tu posicion
        val px2 = cx + (g.px / span) * rad
        val py2 = cy + (g.py / span) * rad
        fill.color = Palette.CRYSTAL
        canvas.drawCircle(px2.coerceIn(cx - rad, cx + rad), py2.coerceIn(cy - rad, cy + rad), u * 1.3f, fill)

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 2.4f
        canvas.drawText("${(g.distanceFromCore / 100f).toInt()} del centro", cx, cy + rad + u * 4f, textThin)
    }

    /** Tres objetivos siempre a la vista: la partida tiene para que. */
    /** Tres objetivos a la vista en vertical; en horizontal rotan de uno en uno. */
    private fun drawMissions(canvas: Canvas, g: Game, y: Float) {
        if (g.missions.isEmpty()) return
        val x0 = sideL
        val maxW = (w - sideL - sideR) * (if (landscape) 0.6f else 1f)
        textThin.textAlign = Paint.Align.LEFT

        if (landscape) {
            val idx = ((time / 4.5f).toInt()) % g.missions.size
            val m = g.missions[idx]
            val line = if (m.done) "✓ ${m.title}" else "${m.title}   ${m.progress}/${m.target}"
            textThin.color = if (m.done) Color.argb(170, 69, 217, 106) else Color.argb(190, 170, 175, 200)
            textThin.textSize = fitText(textThin, line, maxW, u * 3.2f)
            canvas.drawText(line, x0, y, textThin)
            return
        }

        var yy = y
        for (m in g.missions) {
            val line = if (m.done) "✓ ${m.title}" else "${m.title}   ${m.progress}/${m.target}"
            textThin.color = if (m.done) Color.argb(170, 69, 217, 106) else Color.argb(190, 170, 175, 200)
            textThin.textSize = fitText(textThin, line, maxW, u * 3.1f)
            canvas.drawText(line, x0, yy, textThin)
            yy += u * 4.4f
        }
    }

    private fun drawChip(canvas: Canvas, x: Float, y: Float, cw: Float, ch: Float, kind: Kind, value: Int) {
        r.set(x, y, x + cw, y + ch)
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawRoundRect(r, ch / 2f, ch / 2f, fill)
        Icons.draw(canvas, kind, x + ch * 0.52f, y + ch / 2f, ch * 0.24f, fill, Icons.colorFor(kind))
        fill.style = Paint.Style.FILL
        text.textAlign = Paint.Align.LEFT
        text.color = Palette.TEXT
        text.textSize = ch * 0.5f
        canvas.drawText(value.toString(), x + ch * 0.95f, y + ch * 0.68f, text)
    }

    private fun drawActionButton(
        canvas: Canvas, rect: RectF, label: String,
        ready: Boolean, active: Boolean, color: Int
    ) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val rad = rect.width() / 2f
        fill.shader = null
        fill.color = if (active) Color.argb(150, Color.red(color), Color.green(color), Color.blue(color))
        else Color.argb(70, 12, 16, 30)
        canvas.drawCircle(cx, cy, rad, fill)
        stroke.shader = null
        stroke.color = if (ready || active) color else Color.argb(80, 140, 140, 160)
        stroke.strokeWidth = u * 0.7f
        canvas.drawCircle(cx, cy, rad, stroke)
        text.textAlign = Paint.Align.CENTER
        text.color = if (ready || active) Palette.TEXT else Palette.TEXT_DIM
        text.textSize = rad * 0.36f
        canvas.drawText(label, cx, cy + rad * 0.13f, text)
    }

    // ------------------------------------------------------------------

    private fun layoutMenuButtons(hasContinue: Boolean) {
        val pw = if (landscape) w * 0.38f else u * 56f
        val ph = u * 13f
        val ph2 = u * 10.5f
        val cxB = if (landscape) w * 0.72f else w / 2f
        var yy = if (landscape) {
            if (hasContinue) h * 0.16f else h * 0.24f
        } else {
            if (hasContinue) h * 0.605f else h * 0.655f
        }
        val left = cxB - pw / 2f
        val right = cxB + pw / 2f
        if (hasContinue) {
            continueRect.set(left, yy, right, yy + ph)
            yy += ph + u * 3.5f
        } else {
            continueRect.set(0f, -100f, 0f, -90f)
        }
        playRect.set(left, yy, right, yy + ph)
        yy += ph + u * 3.5f
        upgradesRect.set(left, yy, right, yy + ph2)
        yy += ph2 + u * 2.5f
        val half = (pw - u * 3f) / 2f
        skinsRect.set(left, yy, left + half, yy + ph2)
        recordsRect.set(right - half, yy, right, yy + ph2)
        yy += ph2 + u * 3f
        dailyRect.set(left, yy, right, yy + u * 10f)
    }

    fun drawMenu(canvas: Canvas, g: Game, prefs: Prefs) {
        val hasRun = prefs.hasSavedRun()
        layoutMenuButtons(hasRun)

        fill.shader = null
        fill.color = Color.argb(170, 6, 8, 18)
        canvas.drawRect(0f, 0f, w, h, fill)

        // --- Cabecera ---
        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        val titleRoom = min(w / 2f - helpRect.right, musicRect.left - u * 20f - w / 2f) * 2f - u * 4f
        text.textSize = fitText(text, "MICROVERSE", titleRoom.coerceAtLeast(u * 20f), u * 7f)
        canvas.drawText("MICROVERSE", w / 2f, top + u * 8f, text)

        // --- Quien eres: tu planeta ---
        val lvl = if (hasRun) Game.levelOf(prefs.runMass()) else prefs.bestLevel
        val stage = Stage.forLevel(lvl)
        val recs = prefs.records()
        val type = if (hasRun) {
            PlanetType.of(
                lvl, prefs.runRegion(),
                prefs.runWater(), prefs.runEnergy(), prefs.runLife(), prefs.runCrystal()
            )
        } else if (recs.isNotEmpty()) {
            runCatching { PlanetType.valueOf(recs[0].type) }.getOrDefault(PlanetType.ROCOSO)
        } else {
            PlanetType.ROCOSO
        }

        val cxP = if (landscape) w * 0.27f else w / 2f
        val cy = if (landscape) h * 0.34f else h * 0.235f
        val pr = if (landscape) u * 19f else u * 17f
        StageArt.portrait(canvas, cxP, cy, pr, stage, type, fill, stroke, time)
        fill.style = Paint.Style.FILL

        // --- Recursos alrededor del planeta ---
        if (hasRun) {
            drawOrbitResource(canvas, cxP - pr * 2.2f, cy - pr * 0.5f, Kind.WATER, prefs.runWater())
            drawOrbitResource(canvas, cxP + pr * 2.2f, cy - pr * 0.5f, Kind.ENERGY, prefs.runEnergy())
            drawOrbitResource(canvas, cxP - pr * 2.2f, cy + pr * 0.75f, Kind.LIFE, prefs.runLife())
            drawOrbitResource(canvas, cxP + pr * 2.2f, cy + pr * 0.75f, Kind.CRYSTAL, prefs.runCrystal())
        }

        // --- Identidad ---
        val nameY = if (landscape) h * 0.52f else h * 0.318f
        val pname = prefs.planetName
        text.textAlign = Paint.Align.CENTER
        text.color = if (pname.isEmpty()) Palette.TEXT_DIM else Palette.ENERGY
        text.textSize = fitText(text, if (pname.isEmpty()) "ponle nombre" else pname, w * 0.5f, u * 5f)
        canvas.drawText(if (pname.isEmpty()) "ponle nombre" else pname, cxP, nameY, text)
        nameRect.set(cxP - w * 0.26f, nameY - u * 5f, cxP + w * 0.26f, nameY + u * 2f)

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        text.textSize = fitText(text, "${stage.title}  ·  ${type.title}", w * 0.46f, u * 5.6f)
        canvas.drawText("${stage.title}  ·  ${type.title}", cxP, if (landscape) h * 0.60f else h * 0.365f, text)

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = type.tint
        textThin.textSize = u * 3.3f
        canvas.drawText(type.power, cxP, if (landscape) h * 0.655f else h * 0.397f, textThin)

        if (hasRun) {
            textThin.color = Palette.TEXT_DIM
            canvas.drawText(
                PlanetType.nextHint(type, prefs.runWater(), prefs.runEnergy(), prefs.runLife(), prefs.runCrystal()),
                cxP, if (landscape) h * 0.705f else h * 0.428f, textThin
            )
        } else {
            textThin.color = Palette.TEXT_DIM
            canvas.drawText("Empieza una partida para darle forma", cxP, if (landscape) h * 0.705f else h * 0.428f, textThin)
        }

        // --- Meta en curso ---
        val barY = if (landscape) h * 0.78f else h * 0.452f
        val barCx = cxP
        val barW = if (landscape) w * 0.4f else w * 0.62f
        r.set(barCx - barW / 2f, barY, barCx + barW / 2f, barY + u * 1.6f)
        fill.color = Color.argb(70, 255, 255, 255)
        canvas.drawRoundRect(r, u * 0.8f, u * 0.8f, fill)
        r.set(barCx - barW / 2f, barY, barCx - barW / 2f + barW * prefs.milestoneProgress(), barY + u * 1.6f)
        fill.color = Palette.ENERGY
        canvas.drawRoundRect(r, u * 0.8f, u * 0.8f, fill)
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3f
        canvas.drawText("meta: ${prefs.nextMilestoneLabel()}", barCx, barY + u * 5.4f, textThin)

        // --- Tus mundos anteriores ---
        if (recs.isNotEmpty() && !landscape) {
            textThin.textAlign = Paint.Align.LEFT
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 3f
            canvas.drawText("TUS ULTIMOS MUNDOS", u * 7f, h * 0.515f, textThin)
            val mr = u * 4.6f
            var mx = u * 7f + mr
            for (rec in recs) {
                val st = Stage.values().firstOrNull { it.title == rec.stage } ?: Stage.ASTEROIDE
                val tp = runCatching { PlanetType.valueOf(rec.type) }.getOrDefault(PlanetType.ROCOSO)
                StageArt.portrait(canvas, mx, h * 0.555f, mr, st, tp, fill, stroke, time + mx)
                fill.style = Paint.Style.FILL
                textThin.textAlign = Paint.Align.CENTER
                textThin.color = Palette.TEXT_DIM
                textThin.textSize = u * 2.5f
                canvas.drawText("Nv ${rec.level}", mx, h * 0.555f + mr * 1.75f, textThin)
                mx += mr * 3.1f
            }
        }

        // --- Moneda ---
        text.textAlign = Paint.Align.RIGHT
        text.color = Palette.CRYSTAL
        text.textSize = u * 4.6f
        // A la izquierda de los interruptores, nunca debajo de ellos
        canvas.drawText("${prefs.crystalBank}", musicRect.left - u * 7.5f, top + u * 7.4f, text)
        Icons.draw(canvas, Kind.CRYSTAL, musicRect.left - u * 4f, top + u * 5.8f, u * 2.4f, fill, Palette.CRYSTAL)
        fill.style = Paint.Style.FILL

        // --- Recompensa diaria ---
        if (!landscape) dailyRect.set(u * 8f, h * 0.595f, w - u * 8f, h * 0.595f + u * 10f)
        if (prefs.dailyAvailable) {
            val glow = 0.6f + 0.4f * sin(time * 3f)
            fill.shader = null
            fill.color = Color.argb((60 * glow).toInt().coerceIn(0, 255), 245, 195, 59)
            canvas.drawRoundRect(dailyRect, u * 5f, u * 5f, fill)
            stroke.shader = null
            stroke.style = Paint.Style.STROKE
            stroke.color = Palette.ENERGY
            stroke.strokeWidth = u * 0.5f
            canvas.drawRoundRect(dailyRect, u * 5f, u * 5f, stroke)
            text.textAlign = Paint.Align.CENTER
            text.color = Palette.ENERGY
            text.textSize = u * 4.2f
            text.textSize = fitText(text, "RECOMPENSA DIARIA", dailyRect.width() - u * 8f, u * 4.2f)
            canvas.drawText("RECOMPENSA DIARIA", dailyRect.centerX(), dailyRect.centerY() - u * 0.6f, text)
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 2.9f
            val next = 8 + (prefs.dailyStreak + 1).coerceAtMost(7) * 6
            canvas.drawText("toca para recoger $next cristal", dailyRect.centerX(), dailyRect.centerY() + u * 3.4f, textThin)
        } else if (prefs.dailyStreak > 0) {
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 2.9f
            canvas.drawText("racha diaria: ${prefs.dailyStreak}", barCx, barY + u * 9.6f, textThin)
        }

        // --- Botones ---
        val pulse = 0.85f + 0.15f * sin(time * 2.6f)
        if (hasRun) {
            drawBigButton(canvas, continueRect, "CONTINUAR", Palette.LIFE, pulse)
            drawBigButton(canvas, playRect, "PARTIDA NUEVA", Palette.CRYSTAL, 1f)
        } else {
            drawBigButton(canvas, playRect, "JUGAR", Palette.CRYSTAL, pulse)
        }
        drawBigButton(canvas, upgradesRect, "MEJORAS", Palette.WATER, 1f)
        drawBigButton(canvas, skinsRect, "MUNDOS", Palette.CRYSTAL, 1f)
        drawBigButton(canvas, recordsRect, "REGISTROS", Palette.LIFE, 1f)
        drawHelpButton(canvas)
        drawSoundToggle(canvas, prefs)
        drawVibrateToggle(canvas, prefs)
        drawVoiceToggle(canvas, prefs)
        drawMusicToggle(canvas, prefs)
    }

    /** La musica tiene su propio interruptor: hay quien juega con la suya. */
    private fun drawMusicToggle(canvas: Canvas, prefs: Prefs) {
        val cx = musicRect.centerX()
        val cy = musicRect.centerY()
        val rad = musicRect.width() / 2f
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawCircle(cx, cy, rad, fill)
        stroke.shader = null
        stroke.style = Paint.Style.STROKE
        stroke.color = if (prefs.musicOn) Palette.CRYSTAL else Palette.TEXT_DIM
        stroke.strokeWidth = u * 0.5f
        canvas.drawCircle(cx, cy, rad, stroke)
        // Nota musical
        fill.color = if (prefs.musicOn) Palette.TEXT else Palette.TEXT_DIM
        canvas.drawCircle(cx - rad * 0.22f, cy + rad * 0.34f, rad * 0.24f, fill)
        canvas.drawRect(cx - rad * 0.02f, cy - rad * 0.48f, cx + rad * 0.1f, cy + rad * 0.36f, fill)
        canvas.drawRect(cx - rad * 0.02f, cy - rad * 0.48f, cx + rad * 0.42f, cy - rad * 0.28f, fill)
    }

    private fun drawOrbitResource(canvas: Canvas, x: Float, y: Float, kind: Kind, value: Int) {
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawRoundRect(x - u * 7f, y - u * 3.4f, x + u * 7f, y + u * 3.4f, u * 3.4f, u * 3.4f, fill)
        Icons.draw(canvas, kind, x - u * 3.6f, y, u * 2.2f, fill, Icons.colorFor(kind))
        fill.style = Paint.Style.FILL
        text.textAlign = Paint.Align.LEFT
        text.color = Palette.TEXT
        text.textSize = u * 3.6f
        canvas.drawText(value.toString(), x - u * 0.8f, y + u * 1.3f, text)
    }

    fun drawDead(canvas: Canvas, g: Game, prefs: Prefs) {
        if (landscape) {
            drawDeadWide(canvas, g, prefs)
            return
        }
        fill.shader = null
        fill.color = Color.argb(205, 10, 4, 12)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.DANGER
        text.textSize = u * 7.5f
        canvas.drawText("PLANETA DESTRUIDO", w / 2f, top + u * 11f, text)

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.8f
        canvas.drawText(g.deathCause, w / 2f, top + u * 16f, textThin)

        // El mundo que llegaste a crear
        val type = g.planetType
        StageArt.portrait(canvas, w / 2f, h * 0.30f, u * 13f, g.maxStage, type, fill, stroke, time)
        fill.style = Paint.Style.FILL

        text.color = Palette.TEXT
        text.textSize = u * 5.4f
        canvas.drawText("${g.maxStage.title}  ·  ${type.title}", w / 2f, h * 0.395f, text)
        textThin.color = type.tint
        textThin.textSize = u * 3.2f
        canvas.drawText("Nivel ${g.maxLevel}  ·  mejor combo ${g.bestCombo}", w / 2f, h * 0.425f, textThin)

        text.color = Palette.TEXT
        text.textSize = u * 10f
        canvas.drawText(formatScore(g.score), w / 2f, h * 0.485f, text)
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.4f
        canvas.drawText("puntos", w / 2f, h * 0.512f, textThin)

        // Que te llevas
        val rw = g.lastReward
        var yy = h * 0.555f
        if (rw != null) {
            textThin.textSize = u * 3.6f
            textThin.color = Palette.TEXT_DIM
            canvas.drawText("${rw.crystalCollected} recogido   +${rw.coinsFromScore} por puntos", w / 2f, yy, textThin)
            yy += u * 5f
            if (rw.milestoneCrystal > 0) {
                textThin.color = Palette.ENERGY
                canvas.drawText("META  +${rw.milestoneCrystal} cristal", w / 2f, yy, textThin)
                yy += u * 5f
            }
            text.color = Palette.CRYSTAL
            text.textSize = u * 5f
            canvas.drawText("+${rw.total} cristal  ·  tienes ${prefs.crystalBank}", w / 2f, yy, text)
        }

        if (g.mutator != Mutator.NINGUNO) {
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = g.mutator.color
            textThin.textSize = u * 3.2f
            canvas.drawText(g.mutator.title, w / 2f, h * 0.585f, textThin)
        }

        val doneCount = g.missions.count { it.done }
        if (g.missions.isNotEmpty()) {
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = if (doneCount > 0) Palette.LIFE else Palette.TEXT_DIM
            textThin.textSize = u * 3.4f
            canvas.drawText("misiones $doneCount/${g.missions.size}", w / 2f, h * 0.615f, textThin)
        }

        if (prefs.lastScoreWasRecord) {
            text.color = Palette.ENERGY
            text.textSize = u * 4.4f
            canvas.drawText("NUEVO RECORD", w / 2f, h * 0.648f, text)
        }

        if (g.canDoubleReward) {
            val glow = 0.75f + 0.25f * sin(time * 3.4f)
            drawBigButton(canvas, doubleRect, "DOBLAR CRISTAL  ▸  ANUNCIO", Palette.ENERGY, glow)
        } else if (g.rewardDoubled) {
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Palette.ENERGY
            textThin.textSize = u * 3.4f
            canvas.drawText("recompensa doblada", w / 2f, doubleRect.centerY(), textThin)
        }

        drawBigButton(canvas, retryRect, "REINTENTAR", Palette.CRYSTAL, 1f)
        drawBigButton(canvas, menuRect, "MENU", Color.argb(140, 160, 165, 190), 1f)
    }

    /**
     * Fin de partida en horizontal: a la izquierda el mundo que creaste, a la
     * derecha los puntos, lo que te llevas y los botones. Nada se pisa.
     */
    private fun drawDeadWide(canvas: Canvas, g: Game, prefs: Prefs) {
        fill.shader = null
        fill.color = Color.argb(215, 10, 4, 12)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.DANGER
        text.textSize = fitText(text, "PLANETA DESTRUIDO", w * 0.6f, u * 8f)
        canvas.drawText("PLANETA DESTRUIDO", w / 2f, top + u * 8.5f, text)
        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = fitText(textThin, g.deathCause, w * 0.6f, u * 3.6f)
        canvas.drawText(g.deathCause, w / 2f, top + u * 14f, textThin)

        // ---- Columna izquierda: tu mundo ----
        val lx = w * 0.27f
        val colW = w * 0.42f
        val type = g.planetType
        StageArt.portrait(canvas, lx, h * 0.45f, u * 10f, g.maxStage, type, fill, stroke, time)
        fill.style = Paint.Style.FILL
        fill.shader = null

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        val ident = "${g.maxStage.title}  ·  ${type.title}"
        text.textSize = fitText(text, ident, colW, u * 4.8f)
        canvas.drawText(ident, lx, h * 0.72f, text)
        textThin.textAlign = Paint.Align.CENTER
        textThin.color = type.tint
        textThin.textSize = u * 3.2f
        canvas.drawText("Nivel ${g.maxLevel}  ·  mejor combo ${g.bestCombo}", lx, h * 0.775f, textThin)

        var ly = h * 0.83f
        val doneCount = g.missions.count { it.done }
        if (g.missions.isNotEmpty()) {
            textThin.color = if (doneCount > 0) Palette.LIFE else Palette.TEXT_DIM
            canvas.drawText("misiones $doneCount/${g.missions.size}", lx, ly, textThin)
            ly += u * 4.6f
        }
        if (g.mutator != Mutator.NINGUNO) {
            textThin.color = g.mutator.color
            textThin.textSize = fitText(textThin, g.mutator.title, colW, u * 3.2f)
            canvas.drawText(g.mutator.title, lx, ly, textThin)
        }

        // ---- Columna derecha: puntos, botin y botones ----
        val rx = w * 0.70f
        if (prefs.lastScoreWasRecord) {
            text.textAlign = Paint.Align.CENTER
            text.color = Palette.ENERGY
            text.textSize = u * 4f
            canvas.drawText("NUEVO RECORD", rx, h * 0.255f, text)
        }
        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        text.textSize = u * 10f
        canvas.drawText(formatScore(g.score), rx, h * 0.355f, text)
        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.2f
        canvas.drawText("puntos", rx, h * 0.395f, textThin)

        val rw = g.lastReward
        var yy = h * 0.455f
        if (rw != null) {
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 3.3f
            canvas.drawText("${rw.crystalCollected} recogido   +${rw.coinsFromScore} por puntos", rx, yy, textThin)
            yy += u * 4.6f
            if (rw.milestoneCrystal > 0) {
                textThin.color = Palette.ENERGY
                canvas.drawText("META  +${rw.milestoneCrystal} cristal", rx, yy, textThin)
                yy += u * 4.6f
            }
            text.color = Palette.CRYSTAL
            val got = "+${rw.total} cristal  ·  tienes ${prefs.crystalBank}"
            text.textSize = fitText(text, got, w * 0.5f, u * 4.6f)
            canvas.drawText(got, rx, yy + u * 0.8f, text)
        }

        if (g.canDoubleReward) {
            val glow = 0.75f + 0.25f * sin(time * 3.4f)
            drawBigButton(canvas, doubleRect, "DOBLAR CRISTAL  ▸  ANUNCIO", Palette.ENERGY, glow)
        } else if (g.rewardDoubled) {
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Palette.ENERGY
            textThin.textSize = u * 3.4f
            canvas.drawText("recompensa doblada", rx, doubleRect.centerY() + u * 1.2f, textThin)
        }
        drawBigButton(canvas, retryRect, "REINTENTAR", Palette.CRYSTAL, 1f)
        drawBigButton(canvas, menuRect, "MENU", Color.argb(140, 160, 165, 190), 1f)
    }

    // ------------------------------------------------------------------

    fun drawRecords(canvas: Canvas, prefs: Prefs) {
        fill.shader = null
        fill.color = Color.argb(228, 6, 8, 18)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.LEFT
        text.color = Palette.TEXT
        text.textSize = u * 7.5f
        canvas.drawText("REGISTROS", sideL, top + u * 10f, text)

        textThin.textAlign = Paint.Align.LEFT
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.4f
        canvas.drawText("Tus ultimas ${Prefs.MAX_RECORDS} partidas", sideL, top + u * 15f, textThin)

        textThin.textAlign = Paint.Align.RIGHT
        canvas.drawText("Nivel maximo ${prefs.bestLevel}  ·  ${prefs.runs} partidas", w - sideR, top + u * 15f, textThin)
        text.textAlign = Paint.Align.RIGHT
        text.color = Palette.ENERGY
        text.textSize = u * 6f
        canvas.drawText(formatScore(prefs.bestScore), w - sideR, top + u * 10f, text)

        val list = prefs.records()
        if (list.isEmpty()) {
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 4.2f
            canvas.drawText("Todavia no hay partidas guardadas.", w / 2f, h * 0.42f, textThin)
            canvas.drawText("Juega una y aparecera aqui.", w / 2f, h * 0.46f, textThin)
        } else {
            for (i in list.indices) {
                if (i >= recordRows.size) break
                drawRecordRow(canvas, recordRows[i], i, list[i])
            }
        }

        drawBigButton(canvas, recordsBackRect, "VOLVER", Color.argb(150, 160, 165, 190), 1f)
    }

    private fun drawRecordRow(canvas: Canvas, rect: RectF, index: Int, rec: RunRecord) {
        fill.shader = null
        fill.color = if (index == 0) Color.argb(120, 24, 20, 48) else Color.argb(100, 16, 20, 36)
        canvas.drawRoundRect(rect, u * 3f, u * 3f, fill)
        stroke.shader = null
        stroke.color = if (index == 0) Palette.CRYSTAL else Color.argb(50, 140, 145, 170)
        stroke.strokeWidth = u * 0.4f
        canvas.drawRoundRect(rect, u * 3f, u * 3f, stroke)

        val lx = rect.left + u * 4f
        text.textAlign = Paint.Align.LEFT
        text.color = Palette.TEXT
        text.textSize = u * 5.4f
        canvas.drawText(formatScore(rec.score), lx, rect.centerY() - u * 0.5f, text)

        textThin.textAlign = Paint.Align.LEFT
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.2f
        canvas.drawText(dateFmt.format(Date(rec.whenMillis)), lx, rect.centerY() + u * 4.5f, textThin)

        text.textAlign = Paint.Align.RIGHT
        text.color = Palette.WATER
        text.textSize = u * 4.6f
        canvas.drawText("Nivel ${rec.level}", rect.right - u * 4f, rect.centerY() - u * 0.5f, text)

        textThin.textAlign = Paint.Align.RIGHT
        textThin.color = Palette.TEXT_DIM
        canvas.drawText("${rec.stage}  ·  ${rec.crystal} cristal", rect.right - u * 4f, rect.centerY() + u * 4.5f, textThin)
    }

    fun drawShop(canvas: Canvas, prefs: Prefs) {
        fill.shader = null
        fill.color = Color.argb(225, 6, 8, 18)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.LEFT
        text.color = Palette.TEXT
        text.textSize = u * 7.5f
        canvas.drawText("MEJORAS", sideL, top + u * 10f, text)

        text.textAlign = Paint.Align.RIGHT
        text.color = Palette.CRYSTAL
        text.textSize = u * 6f
        canvas.drawText(prefs.crystalBank.toString(), w - sideR, top + u * 10f, text)
        textThin.textAlign = Paint.Align.RIGHT
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.4f
        canvas.drawText("cristal cosmico", w - sideR, top + u * 14.5f, textThin)

        textThin.textAlign = Paint.Align.LEFT
        canvas.drawText("El cristal que juntas sobrevive a la muerte.", sideL, top + u * 14.5f, textThin)

        val ups = Upgrade.values()
        for (i in ups.indices) {
            drawUpgradeRow(canvas, shopRows[i], ups[i], prefs)
        }

        drawBigButton(canvas, shopBackRect, "VOLVER", Color.argb(150, 160, 165, 190), 1f)
    }

    private fun drawTab(canvas: Canvas, rect: RectF, label: String, active: Boolean, color: Int) {
        fill.shader = null
        fill.color = if (active) Color.argb(70, Color.red(color), Color.green(color), Color.blue(color))
        else Color.argb(50, 16, 20, 36)
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, fill)
        stroke.shader = null
        stroke.style = Paint.Style.STROKE
        stroke.color = if (active) color else Color.argb(60, 140, 145, 170)
        stroke.strokeWidth = u * 0.4f
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, stroke)
        text.textAlign = Paint.Align.CENTER
        text.color = if (active) Palette.TEXT else Palette.TEXT_DIM
        text.textSize = rect.height() * 0.42f
        canvas.drawText(label, rect.centerX(), rect.centerY() + rect.height() * 0.15f, text)
    }

    private fun drawTrailRow(canvas: Canvas, rect: RectF, t: Trail, prefs: Prefs) {
        val owned = prefs.ownsTrail(t)
        val equipped = prefs.trailId == t.id
        val afford = prefs.crystalBank >= t.price

        fill.shader = null
        fill.color = if (equipped) Color.argb(110, 26, 22, 50) else Color.argb(92, 16, 20, 36)
        canvas.drawRoundRect(rect, u * 2.6f, u * 2.6f, fill)
        stroke.shader = null
        stroke.style = Paint.Style.STROKE
        stroke.color = when {
            equipped -> Palette.CRYSTAL
            owned -> Color.argb(110, 140, 145, 170)
            afford -> t.colorA
            else -> Color.argb(45, 140, 145, 170)
        }
        stroke.strokeWidth = u * 0.4f
        canvas.drawRoundRect(rect, u * 2.6f, u * 2.6f, stroke)

        // Muestra de la estela
        val sy = rect.centerY()
        val sx = rect.left + u * 5f
        if (t != Trail.NINGUNA) {
            for (i in 0 until 9) {
                val f = 1f - i / 9f
                val c = Color.rgb(
                    (Color.red(t.colorB) * (1 - f) + Color.red(t.colorA) * f).toInt(),
                    (Color.green(t.colorB) * (1 - f) + Color.green(t.colorA) * f).toInt(),
                    (Color.blue(t.colorB) * (1 - f) + Color.blue(t.colorA) * f).toInt()
                )
                fill.color = Color.argb((f * 210).toInt().coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))
                canvas.drawCircle(sx + i * u * 2.1f, sy, u * 1.9f * f * t.width.coerceAtLeast(0.5f), fill)
            }
        }

        val lx = rect.left + u * 26f
        text.textAlign = Paint.Align.LEFT
        text.color = if (owned) Palette.TEXT else Palette.TEXT_DIM
        text.textSize = u * 4f
        canvas.drawText(t.title, lx, rect.centerY() - u * 0.8f, text)
        textThin.textAlign = Paint.Align.LEFT
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 2.7f
        canvas.drawText(t.desc, lx, rect.centerY() + u * 3.4f, textThin)

        text.textAlign = Paint.Align.RIGHT
        when {
            equipped -> { text.color = Palette.CRYSTAL; text.textSize = u * 3.4f
                canvas.drawText("EQUIPADA", rect.right - u * 4f, rect.centerY() + u * 1.2f, text) }
            owned -> { text.color = Palette.TEXT_DIM; text.textSize = u * 3.2f
                canvas.drawText("usar", rect.right - u * 4f, rect.centerY() + u * 1.2f, text) }
            else -> { text.color = if (afford) Palette.CRYSTAL else Palette.TEXT_DIM
                text.textSize = u * 4.4f
                canvas.drawText(t.price.toString(), rect.right - u * 4f, rect.centerY() + u * 1.5f, text) }
        }
    }

    private fun drawUpgradeRow(canvas: Canvas, rect: RectF, up: Upgrade, prefs: Prefs) {
        val lvl = prefs.upgradeLevel(up)
        val maxed = lvl >= up.maxLevel
        val afford = prefs.canAfford(up)

        fill.shader = null
        fill.color = Color.argb(110, 16, 20, 36)
        canvas.drawRoundRect(rect, u * 3f, u * 3f, fill)
        stroke.shader = null
        stroke.color = when {
            maxed -> Color.argb(120, 69, 217, 106)
            afford -> Palette.CRYSTAL
            else -> Color.argb(60, 140, 145, 170)
        }
        stroke.strokeWidth = u * 0.4f
        canvas.drawRoundRect(rect, u * 3f, u * 3f, stroke)

        val lx = rect.left + u * 4f
        text.textAlign = Paint.Align.LEFT
        text.color = Palette.TEXT
        text.textSize = u * 4.4f
        canvas.drawText(up.title, lx, rect.top + u * 7f, text)

        textThin.textAlign = Paint.Align.LEFT
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.2f
        canvas.drawText(up.desc, lx, rect.top + u * 11.5f, textThin)
        textThin.color = Color.argb(200, 181, 105, 245)
        canvas.drawText(up.effect(lvl), lx, rect.top + u * 16f, textThin)

        // Puntos de nivel: en horizontal arriba a la derecha, lejos del texto
        val pipR = u * 1.3f
        var pxx = if (landscape) rect.right - u * 4f - pipR * (up.maxLevel * 3f - 1f) else lx
        val pipY = if (landscape) rect.top + u * 4f else rect.bottom - u * 3.5f
        for (i in 0 until up.maxLevel) {
            fill.color = if (i < lvl) Palette.CRYSTAL else Color.argb(70, 160, 160, 190)
            canvas.drawCircle(pxx + pipR, pipY, pipR, fill)
            pxx += pipR * 3f
        }

        // Precio
        text.textAlign = Paint.Align.RIGHT
        if (maxed) {
            text.color = Palette.LIFE
            text.textSize = u * 4f
            canvas.drawText("AL MAXIMO", rect.right - u * 4f, rect.centerY() + u * 1.5f, text)
        } else {
            text.color = if (afford) Palette.CRYSTAL else Palette.TEXT_DIM
            text.textSize = u * 5.4f
            canvas.drawText(up.cost(lvl).toString(), rect.right - u * 4f, rect.centerY() + u * 1f, text)
            textThin.textAlign = Paint.Align.RIGHT
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 2.8f
            canvas.drawText("cristal", rect.right - u * 4f, rect.centerY() + u * 5f, textThin)
        }
    }

    private fun drawPauseButton(canvas: Canvas) {
        val cx = pauseRect.centerX()
        val cy = pauseRect.centerY()
        val rad = pauseRect.width() / 2f
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawCircle(cx, cy, rad, fill)
        fill.color = Palette.TEXT
        val bw = rad * 0.17f
        canvas.drawRect(cx - rad * 0.36f, cy - rad * 0.4f, cx - rad * 0.36f + bw, cy + rad * 0.4f, fill)
        canvas.drawRect(cx + rad * 0.19f, cy - rad * 0.4f, cx + rad * 0.19f + bw, cy + rad * 0.4f, fill)
    }

    private fun drawHelpButton(canvas: Canvas) {
        val cx = helpRect.centerX()
        val cy = helpRect.centerY()
        val rad = helpRect.width() / 2f
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawCircle(cx, cy, rad, fill)
        stroke.shader = null
        stroke.color = Palette.TEXT_DIM
        stroke.strokeWidth = u * 0.5f
        canvas.drawCircle(cx, cy, rad, stroke)
        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        text.textSize = rad * 1.1f
        canvas.drawText("?", cx, cy + rad * 0.38f, text)
    }

    fun drawPaused(canvas: Canvas, g: Game) {
        fill.shader = null
        fill.color = Color.argb(215, 6, 8, 18)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        text.textSize = u * 11f
        canvas.drawText("PAUSA", w / 2f, h * 0.27f, text)

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 4f
        canvas.drawText("Nivel ${g.level}  ·  ${g.stage.title}", w / 2f, h * 0.325f, textThin)
        canvas.drawText("${formatScore(g.score)} puntos", w / 2f, h * 0.365f, textThin)
        textThin.color = Palette.LIFE
        canvas.drawText("Si sales, la partida queda guardada.", w / 2f, h * 0.415f, textThin)

        drawBigButton(canvas, resumeRect, "REANUDAR", Palette.CRYSTAL, 1f)
        drawBigButton(canvas, exitRect, "GUARDAR Y SALIR", Color.argb(150, 160, 165, 190), 1f)
    }

    fun drawSkins(canvas: Canvas, prefs: Prefs) {
        fill.shader = null
        fill.color = Color.argb(234, 6, 8, 18)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.LEFT
        text.color = Palette.TEXT
        text.textSize = u * 7f
        canvas.drawText("MUNDOS", sideL, top + u * 9.5f, text)
        textThin.textAlign = Paint.Align.LEFT
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.2f
        canvas.drawText("El recurso que mas absorbas decide en que te conviertes", sideL, top + u * 14.5f, textThin)

        val types = PlanetType.values()
        text.textAlign = Paint.Align.RIGHT
        text.color = Palette.LIFE
        text.textSize = u * 5f
        canvas.drawText("${prefs.typesFound()}/${types.size}", w - sideR, top + u * 9.5f, text)

        for (i in types.indices) {
            drawTypeCard(canvas, stageCards[i], types[i], prefs.isDiscovered(types[i].name))
        }
        drawBigButton(canvas, skinsBackRect, "VOLVER", Color.argb(150, 160, 165, 190), 1f)
    }

    private fun drawTypeCard(canvas: Canvas, rect: RectF, type: PlanetType, found: Boolean) {
        fill.shader = null
        fill.color = if (found) Color.argb(112, 18, 22, 40) else Color.argb(72, 12, 13, 22)
        canvas.drawRoundRect(rect, u * 2.6f, u * 2.6f, fill)
        stroke.shader = null
        stroke.style = Paint.Style.STROKE
        stroke.color = when {
            found && type.isLegendary -> Palette.ENERGY
            found -> type.tint
            else -> Color.argb(40, 140, 145, 170)
        }
        stroke.strokeWidth = u * 0.4f
        canvas.drawRoundRect(rect, u * 2.6f, u * 2.6f, stroke)

        val pr = rect.height() * 0.30f
        val px = rect.left + rect.height() * 0.5f
        if (found) {
            val st = if (type == PlanetType.ROCOSO) Stage.ASTEROIDE else Stage.PLANETA_VIVO
            StageArt.portrait(canvas, px, rect.centerY(), pr, st, type, fill, stroke, time)
            fill.style = Paint.Style.FILL
        } else {
            fill.color = Color.rgb(40, 42, 54)
            canvas.drawCircle(px, rect.centerY(), pr, fill)
            text.textAlign = Paint.Align.CENTER
            text.color = Palette.TEXT_DIM
            text.textSize = pr * 1.1f
            canvas.drawText("?", px, rect.centerY() + pr * 0.38f, text)
        }

        val lx = rect.left + rect.height()
        text.textAlign = Paint.Align.LEFT
        text.color = if (found) Palette.TEXT else Palette.TEXT_DIM
        text.textSize = u * 4.3f
        canvas.drawText(if (found) type.title else "Sin descubrir", lx, rect.centerY() - u * 2.4f, text)

        textThin.textAlign = Paint.Align.LEFT
        textThin.textSize = u * 2.8f
        if (found) {
            textThin.color = Palette.TEXT_DIM
            canvas.drawText(type.desc, lx, rect.centerY() + u * 1.4f, textThin)
            textThin.color = type.tint
            canvas.drawText(type.power, lx, rect.centerY() + u * 5.2f, textThin)
        } else {
            textThin.color = Palette.TEXT_DIM
            canvas.drawText(hintFor(type), lx, rect.centerY() + u * 1.8f, textThin)
        }

        if (type.isLegendary) {
            text.textAlign = Paint.Align.RIGHT
            text.color = Palette.ENERGY
            text.textSize = u * 2.6f
            canvas.drawText("LEGENDARIO", rect.right - u * 3f, rect.top + u * 4.5f, text)
        }
    }

    private fun hintFor(type: PlanetType): String = when (type) {
        PlanetType.ROCOSO -> "Tu primer mundo, antes de especializarse."
        PlanetType.OCEANICO -> "Absorbe sobre todo gotas de agua."
        PlanetType.ARDIENTE -> "Absorbe sobre todo rayos de energia."
        PlanetType.VIVIENTE -> "Absorbe sobre todo brotes de vida."
        PlanetType.CRISTALINO -> "Absorbe sobre todo gemas de cristal."
        PlanetType.METALICO -> "Reparte el consumo entre los cuatro recursos."
        PlanetType.HELADO -> "Mucha agua y poca energia, en la nebulosa azul."
        PlanetType.VACIO -> "Mucho cristal, en el vacio infinito."
    }

    // ------------------------------------------------------------------
    // Tutorial
    // ------------------------------------------------------------------

    private class Page(val title: String, val lines: Array<String>, val resources: Boolean)

    private val pages = arrayOf(
        Page("MUEVE TU PLANETA", arrayOf(
            "Arrastra el dedo en cualquier parte",
            "de la pantalla y el planeta te sigue.",
            "Al soltar, continua por inercia."
        ), false),
        Page("ABSORBE LO MAS PEQUENO", arrayOf(
            "Todo lo menor que tu cae dentro de",
            "tu campo gravitacional, el circulo",
            "tenue que te rodea. Al crecer,",
            "atraes desde mucho mas lejos."
        ), false),
        Page("ESQUIVA LO MAS GRANDE", arrayOf(
            "Meteoritos, agujeros negros y cuerpos",
            "mayores que tu te arrancan masa.",
            "Cuanto mas evolucionado estas,",
            "mas caro sale cada golpe."
        ), false),
        Page("LOS CUATRO RECURSOS", arrayOf(), true),
        Page("NO DEJES DE COMER", arrayOf(
            "Si pasas unos segundos sin absorber",
            "nada, tu planeta se enfria y encoge",
            "poco a poco. Nunca te quita la etapa",
            "que ya alcanzaste, solo te empuja."
        ), false),
        Page("EVOLUCIONA", arrayOf(
            "Asteroide, protoplaneta, planeta vivo,",
            "evolucionado y mundo cosmico.",
            "El cristal que juntes no se pierde",
            "al morir: compra mejoras permanentes."
        ), false)
    )

    val tutorialPages: Int get() = pages.size

    fun drawTutorial(canvas: Canvas, page: Int) {
        fill.shader = null
        fill.color = Color.argb(235, 6, 8, 18)
        canvas.drawRect(0f, 0f, w, h, fill)

        val p = pages[page.coerceIn(0, pages.size - 1)]

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.4f
        canvas.drawText("${page + 1} de ${pages.size}", w / 2f, top + u * 8f, textThin)

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        text.textSize = u * 7f
        canvas.drawText(p.title, w / 2f, h * (if (landscape) 0.22f else 0.24f), text)

        if (p.resources) {
            drawResourceLegend(canvas)
        } else {
            textThin.color = Palette.TEXT
            textThin.textSize = u * 4.2f
            var yy = h * (if (landscape) 0.34f else 0.36f)
            for (line in p.lines) {
                canvas.drawText(line, w / 2f, yy, textThin)
                yy += u * (if (landscape) 5.8f else 6.2f)
            }
        }

        // Puntos de progreso
        val dotY = h * (if (landscape) 0.655f else 0.73f)
        val dotR = u * 1.4f
        var dx = w / 2f - (pages.size - 1) * dotR * 3f / 2f
        for (i in pages.indices) {
            fill.color = if (i == page) Palette.CRYSTAL else Color.argb(70, 160, 160, 190)
            canvas.drawCircle(dx, dotY, dotR, fill)
            dx += dotR * 3f
        }

        val last = page >= pages.size - 1
        drawBigButton(canvas, tutorialNextRect, if (last) "EMPEZAR" else "SIGUIENTE", Palette.CRYSTAL, 1f)
        if (!last) {
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 3.6f
            canvas.drawText("saltar", w / 2f, tutorialSkipRect.centerY() + u * 1.2f, textThin)
        }
    }

    private fun drawResourceLegend(canvas: Canvas) {
        val kinds = arrayOf(Kind.WATER, Kind.ENERGY, Kind.LIFE, Kind.CRYSTAL)
        val names = arrayOf("AGUA", "ENERGIA", "VIDA", "CRISTAL")
        val what = arrayOf(
            "oceanos y ecosistemas",
            "impulso y escudo",
            "vegetacion y fauna",
            "mejoras permanentes"
        )
        var yy = h * 0.34f
        for (i in kinds.indices) {
            // En horizontal, cuadricula de dos por dos para no llegar a los botones
            val col = if (landscape) i % 2 else 0
            val ix = if (landscape) w * (0.2f + col * 0.34f) else w * 0.22f
            val iy = if (landscape) h * 0.33f + (i / 2) * u * 11f else yy
            val tx = ix + u * 7f
            Icons.draw(canvas, kinds[i], ix, iy, u * 4.2f, fill, Icons.colorFor(kinds[i]))
            fill.style = Paint.Style.FILL
            text.textAlign = Paint.Align.LEFT
            text.color = Icons.colorFor(kinds[i])
            text.textSize = u * 4.4f
            canvas.drawText(names[i], if (landscape) tx else w * 0.32f, iy - u * 0.4f, text)
            textThin.textAlign = Paint.Align.LEFT
            textThin.color = Palette.TEXT_DIM
            textThin.textSize = u * 3.2f
            canvas.drawText(what[i], if (landscape) tx else w * 0.32f, iy + u * 4f, textThin)
            yy += u * 10f
        }
        if (landscape) yy = h * 0.33f + u * 22f
        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.4f
        canvas.drawText("El polvo y las rocas solo dan masa y puntos.", w / 2f, yy + u * 1f, textThin)
    }

    private fun drawBigButton(canvas: Canvas, rect: RectF, label: String, color: Int, pulse: Float) {
        fill.shader = null
        fill.color = Color.argb(
            (70 * pulse).toInt().coerceIn(0, 255),
            Color.red(color), Color.green(color), Color.blue(color)
        )
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, fill)
        stroke.shader = null
        stroke.color = color
        stroke.strokeWidth = u * 0.6f
        canvas.drawRoundRect(rect, rect.height() / 2f, rect.height() / 2f, stroke)
        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        // El texto nunca se sale del boton
        text.textSize = fitText(text, label, rect.width() - u * 6f, rect.height() * 0.38f)
        canvas.drawText(label, rect.centerX(), rect.centerY() + text.textSize * 0.36f, text)
    }

    private fun drawVibrateToggle(canvas: Canvas, prefs: Prefs) {
        val cx = vibrateRect.centerX()
        val cy = vibrateRect.centerY()
        val rad = vibrateRect.width() / 2f
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawCircle(cx, cy, rad, fill)
        stroke.shader = null
        stroke.style = Paint.Style.STROKE
        stroke.color = if (prefs.vibrationOn) Palette.WATER else Palette.TEXT_DIM
        stroke.strokeWidth = u * 0.5f
        canvas.drawCircle(cx, cy, rad, stroke)
        // Icono: un movil con ondas
        fill.color = if (prefs.vibrationOn) Palette.TEXT else Palette.TEXT_DIM
        canvas.drawRoundRect(
            cx - rad * 0.26f, cy - rad * 0.42f, cx + rad * 0.26f, cy + rad * 0.42f,
            rad * 0.12f, rad * 0.12f, fill
        )
        if (prefs.vibrationOn) {
            stroke.color = Palette.WATER
            stroke.strokeWidth = u * 0.4f
            for (i in 1..2) {
                val off = rad * (0.38f + i * 0.18f)
                canvas.drawLine(cx - off, cy - rad * 0.2f, cx - off, cy + rad * 0.2f, stroke)
                canvas.drawLine(cx + off, cy - rad * 0.2f, cx + off, cy + rad * 0.2f, stroke)
            }
        }
    }

    /** NUCLEO puede callarse si molesta. */
    private fun drawVoiceToggle(canvas: Canvas, prefs: Prefs) {
        val cx = voiceRect.centerX()
        val cy = voiceRect.centerY()
        val rad = voiceRect.width() / 2f
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawCircle(cx, cy, rad, fill)
        stroke.shader = null
        stroke.style = Paint.Style.STROKE
        stroke.color = if (prefs.voiceOn) Palette.LIFE else Palette.TEXT_DIM
        stroke.strokeWidth = u * 0.5f
        canvas.drawCircle(cx, cy, rad, stroke)
        // Ondas de voz
        stroke.color = if (prefs.voiceOn) Palette.LIFE else Palette.TEXT_DIM
        stroke.strokeWidth = u * 0.45f
        for (i in 0 until 3) {
            val hgt = rad * (0.22f + i * 0.17f)
            val xx = cx - rad * 0.42f + i * rad * 0.42f
            canvas.drawLine(xx, cy - hgt, xx, cy + hgt, stroke)
        }
    }

    private fun drawSoundToggle(canvas: Canvas, prefs: Prefs) {
        val cx = soundRect.centerX()
        val cy = soundRect.centerY()
        val rad = soundRect.width() / 2f
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawCircle(cx, cy, rad, fill)
        stroke.shader = null
        stroke.color = if (prefs.soundOn) Palette.LIFE else Palette.TEXT_DIM
        stroke.strokeWidth = u * 0.5f
        canvas.drawCircle(cx, cy, rad, stroke)
        text.textAlign = Paint.Align.CENTER
        text.color = if (prefs.soundOn) Palette.TEXT else Palette.TEXT_DIM
        text.textSize = rad * 0.7f
        canvas.drawText(if (prefs.soundOn) "ON" else "OFF", cx, cy + rad * 0.25f, text)
    }

    private fun formatScore(v: Long): String {
        if (v < 1000) return v.toString()
        val s = v.toString()
        val sb = StringBuilder()
        var c = 0
        for (i in s.length - 1 downTo 0) {
            sb.append(s[i])
            c++
            if (c % 3 == 0 && i > 0) sb.append('.')
        }
        return sb.reverse().toString()
    }
}
