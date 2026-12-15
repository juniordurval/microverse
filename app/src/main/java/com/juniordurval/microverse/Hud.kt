package com.juniordurval.microverse

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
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

    val boostRect = RectF()
    val shieldRect = RectF()
    val playRect = RectF()
    val retryRect = RectF()
    val menuRect = RectF()
    val soundRect = RectF()

    private var w = 0f
    private var h = 0f
    private var u = 0f
    private var top = 0f
    private var time = 0f

    fun layout(width: Float, height: Float, topInset: Float, bottomInset: Float) {
        w = width
        h = height
        u = width / 100f
        top = max(topInset, height * 0.025f)

        val bs = u * 11f
        val bx = w - u * 9f - bs
        val by = h - bottomInset - u * 10f - bs
        boostRect.set(bx, by, bx + bs, by + bs)
        shieldRect.set(bx - bs - u * 4f, by, bx - u * 4f, by + bs)

        val pw = u * 56f
        val ph = u * 15f
        playRect.set((w - pw) / 2f, h * 0.62f, (w + pw) / 2f, h * 0.62f + ph)
        retryRect.set((w - pw) / 2f, h * 0.60f, (w + pw) / 2f, h * 0.60f + ph)
        val mw = u * 36f
        menuRect.set((w - mw) / 2f, h * 0.60f + ph + u * 5f, (w + mw) / 2f, h * 0.60f + ph * 1.8f + u * 5f)
        val ss = u * 11f
        soundRect.set(w - ss - u * 6f, top, w - u * 6f, top + ss)
    }

    fun tick(dt: Float) { time += dt }

    // ------------------------------------------------------------------

    fun drawPlaying(canvas: Canvas, g: Game) {
        val pad = u * 5f

        // Nivel y etapa
        text.color = Palette.TEXT
        text.textSize = u * 5.6f
        text.textAlign = Paint.Align.LEFT
        canvas.drawText("Nv ${g.level}", pad, top + u * 6f, text)

        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.8f
        textThin.textAlign = Paint.Align.LEFT
        canvas.drawText(g.stage.title, pad, top + u * 11f, textThin)

        // Puntuacion
        text.textAlign = Paint.Align.RIGHT
        text.textSize = u * 5.6f
        text.color = Palette.TEXT
        canvas.drawText(formatScore(g.score), w - pad, top + u * 6f, text)
        textThin.textAlign = Paint.Align.RIGHT
        canvas.drawText(g.region.name, w - pad, top + u * 11f, textThin)

        // Barra de progreso al siguiente nivel
        val barY = top + u * 14.5f
        val barH = u * 1.6f
        r.set(pad, barY, w - pad, barY + barH)
        fill.shader = null
        fill.color = Color.argb(90, 255, 255, 255)
        canvas.drawRoundRect(r, barH, barH, fill)
        r.set(pad, barY, pad + (w - pad * 2) * g.levelProgress, barY + barH)
        fill.color = Palette.CRYSTAL
        canvas.drawRoundRect(r, barH, barH, fill)

        // Recursos
        val chipY = barY + u * 5f
        val chipH = u * 7f
        val gap = u * 2f
        val chipW = (w - pad * 2 - gap * 3) / 4f
        drawChip(canvas, pad, chipY, chipW, chipH, Palette.WATER, g.water)
        drawChip(canvas, pad + (chipW + gap), chipY, chipW, chipH, Palette.ENERGY, g.energy)
        drawChip(canvas, pad + (chipW + gap) * 2, chipY, chipW, chipH, Palette.LIFE, g.life)
        drawChip(canvas, pad + (chipW + gap) * 3, chipY, chipW, chipH, Palette.CRYSTAL, g.crystal)

        // Botones
        drawActionButton(canvas, boostRect, "IMPULSO", g.boostReady, g.boostTime > 0f, Palette.ENERGY)
        drawActionButton(canvas, shieldRect, "ESCUDO", g.shieldReady, g.shieldTime > 0f, Palette.WATER)

        // Avisos
        if (g.stageBanner > 0f) {
            val a = (min(1f, g.stageBanner / 0.6f) * 255).toInt().coerceIn(0, 255)
            text.textAlign = Paint.Align.CENTER
            text.color = Color.argb(a, 230, 215, 255)
            text.textSize = u * 8f
            canvas.drawText(g.stage.title.uppercase(), w / 2f, h * 0.34f, text)
            textThin.textAlign = Paint.Align.CENTER
            textThin.color = Color.argb(a, 200, 190, 230)
            textThin.textSize = u * 4f
            canvas.drawText("tu planeta ha evolucionado", w / 2f, h * 0.38f, textThin)
        }

        val eb = g.eventBanner
        if (eb != null) {
            val a = (min(1f, g.eventBannerTime / 0.6f) * 255).toInt().coerceIn(0, 255)
            text.textAlign = Paint.Align.CENTER
            text.color = Color.argb(a, 255, 200, 160)
            text.textSize = u * 5.4f
            canvas.drawText(eb.uppercase(), w / 2f, h * 0.26f, text)
        }

        // Destello al subir de nivel
        if (g.levelFlash > 0f) {
            fill.shader = null
            fill.color = Color.argb((g.levelFlash * 60).toInt().coerceIn(0, 255), 200, 180, 255)
            canvas.drawRect(0f, 0f, w, h, fill)
        }
    }

    private fun drawChip(canvas: Canvas, x: Float, y: Float, cw: Float, ch: Float, color: Int, value: Int) {
        r.set(x, y, x + cw, y + ch)
        fill.shader = null
        fill.color = Palette.PANEL
        canvas.drawRoundRect(r, ch / 2f, ch / 2f, fill)
        fill.color = color
        canvas.drawCircle(x + ch * 0.52f, y + ch / 2f, ch * 0.24f, fill)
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

    fun drawMenu(canvas: Canvas, g: Game, prefs: Prefs) {
        fill.shader = null
        fill.color = Color.argb(150, 6, 8, 18)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.TEXT
        text.textSize = u * 13f
        canvas.drawText("MICROVERSE", w / 2f, h * 0.30f, text)

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 4.2f
        canvas.drawText("Un planeta. Infinitas posibilidades.", w / 2f, h * 0.345f, textThin)

        if (prefs.bestScore > 0) {
            textThin.textSize = u * 4f
            textThin.color = Palette.TEXT_DIM
            canvas.drawText(
                "Record  ${formatScore(prefs.bestScore)}   ·   Nv maximo ${prefs.bestLevel}",
                w / 2f, h * 0.42f, textThin
            )
        }

        val pulse = 0.85f + 0.15f * sin(time * 2.6f)
        drawBigButton(canvas, playRect, "JUGAR", Palette.CRYSTAL, pulse)

        textThin.textSize = u * 3.6f
        textThin.color = Palette.TEXT_DIM
        canvas.drawText("Arrastra el dedo para mover tu planeta", w / 2f, h * 0.80f, textThin)
        canvas.drawText("Absorbe lo mas pequeno. Esquiva lo mas grande.", w / 2f, h * 0.835f, textThin)

        drawSoundToggle(canvas, prefs)
    }

    fun drawDead(canvas: Canvas, g: Game, prefs: Prefs) {
        fill.shader = null
        fill.color = Color.argb(185, 10, 4, 12)
        canvas.drawRect(0f, 0f, w, h, fill)

        text.textAlign = Paint.Align.CENTER
        text.color = Palette.DANGER
        text.textSize = u * 9f
        canvas.drawText("PLANETA DESTRUIDO", w / 2f, h * 0.26f, text)

        text.color = Palette.TEXT
        text.textSize = u * 12f
        canvas.drawText(formatScore(g.score), w / 2f, h * 0.36f, text)

        textThin.textAlign = Paint.Align.CENTER
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 4f
        canvas.drawText("puntos", w / 2f, h * 0.395f, textThin)

        textThin.textSize = u * 4.2f
        textThin.color = Palette.TEXT
        canvas.drawText(
            "Nivel ${g.level}  ·  ${g.stage.title}",
            w / 2f, h * 0.455f, textThin
        )
        textThin.color = Palette.TEXT_DIM
        textThin.textSize = u * 3.8f
        canvas.drawText(
            "Agua ${g.water}   Energia ${g.energy}   Vida ${g.life}   Cristal ${g.crystal}",
            w / 2f, h * 0.495f, textThin
        )

        if (prefs.lastScoreWasRecord) {
            text.color = Palette.ENERGY
            text.textSize = u * 5f
            canvas.drawText("NUEVO RECORD", w / 2f, h * 0.545f, text)
        } else {
            textThin.color = Palette.TEXT_DIM
            canvas.drawText("Record  ${formatScore(prefs.bestScore)}", w / 2f, h * 0.545f, textThin)
        }

        drawBigButton(canvas, retryRect, "REINTENTAR", Palette.CRYSTAL, 1f)
        drawBigButton(canvas, menuRect, "MENU", Color.argb(140, 160, 165, 190), 1f)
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
        text.textSize = rect.height() * 0.38f
        canvas.drawText(label, rect.centerX(), rect.centerY() + rect.height() * 0.14f, text)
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
