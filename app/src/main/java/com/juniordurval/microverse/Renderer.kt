package com.juniordurval.microverse

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

class Renderer {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val path = Path()
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }
    private val oval = RectF()

    // --- Fondo ---
    private var bg: Bitmap? = null
    private var bgRegion = ""
    private var bgW = 0
    private var bgH = 0

    // --- Campo de estrellas ---
    private var starX = FloatArray(0)
    private var starY = FloatArray(0)
    private var starS = FloatArray(0)
    private var starA = FloatArray(0)
    private var starC = IntArray(0)

    private val polyR = Array(6) { i ->
        val r = Random(1000 + i)
        FloatArray(10) { 0.74f + r.nextFloat() * 0.34f }
    }

    private var time = 0f

    fun buildStars(w: Int, h: Int) {
        val rnd = Random(4242)
        val n = 300
        starX = FloatArray(n); starY = FloatArray(n)
        starS = FloatArray(n); starA = FloatArray(n); starC = IntArray(n)
        // Las estrellas no son blancas: hay azules, calidas y amarillentas
        val tints = intArrayOf(
            Color.rgb(255, 255, 255),
            Color.rgb(198, 220, 255),
            Color.rgb(255, 236, 206),
            Color.rgb(255, 206, 178),
            Color.rgb(226, 236, 255)
        )
        for (i in 0 until n) {
            starX[i] = rnd.nextFloat() * w
            starY[i] = rnd.nextFloat() * h
            // Unas pocas destacan de verdad
            starS[i] = if (rnd.nextFloat() < 0.06f) 2.6f + rnd.nextFloat() * 2.2f
                       else 0.6f + rnd.nextFloat() * 1.5f
            starA[i] = 0.3f + rnd.nextFloat() * 0.7f
            starC[i] = tints[rnd.nextInt(tints.size)]
        }
    }

    // ------------------------------------------------------------------
    // Nebulosas: ruido fractal en vez de manchas difusas
    // ------------------------------------------------------------------

    private fun hash2(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 1013904223
        h = (h xor (h shr 13)) * 1274126177
        h = h xor (h shr 16)
        return (h and 0x7FFFFFF) / 134217727f
    }

    private fun valueNoise(x: Float, y: Float, seed: Int): Float {
        val xi = floor(x).toInt()
        val yi = floor(y).toInt()
        val xf = x - xi
        val yf = y - yi
        val u = xf * xf * (3f - 2f * xf)
        val v = yf * yf * (3f - 2f * yf)
        val a = hash2(xi, yi, seed)
        val b = hash2(xi + 1, yi, seed)
        val c = hash2(xi, yi + 1, seed)
        val d = hash2(xi + 1, yi + 1, seed)
        return (a * (1 - u) + b * u) * (1 - v) + (c * (1 - u) + d * u) * v
    }

    private fun fbm(x: Float, y: Float, seed: Int): Float {
        var total = 0f
        var amp = 0.5f
        var freq = 1f
        var norm = 0f
        for (o in 0 until 5) {
            total += valueNoise(x * freq, y * freq, seed + o * 77) * amp
            norm += amp
            amp *= 0.5f
            freq *= 2.08f
        }
        return total / norm
    }

    private fun ramp(t: Float, c1: Int, c2: Int, c3: Int): Int {
        return if (t < 0.5f) {
            val k = t * 2f
            Color.rgb(
                (Color.red(c1) + (Color.red(c2) - Color.red(c1)) * k).toInt().coerceIn(0, 255),
                (Color.green(c1) + (Color.green(c2) - Color.green(c1)) * k).toInt().coerceIn(0, 255),
                (Color.blue(c1) + (Color.blue(c2) - Color.blue(c1)) * k).toInt().coerceIn(0, 255)
            )
        } else {
            val k = (t - 0.5f) * 2f
            Color.rgb(
                (Color.red(c2) + (Color.red(c3) - Color.red(c2)) * k).toInt().coerceIn(0, 255),
                (Color.green(c2) + (Color.green(c3) - Color.green(c2)) * k).toInt().coerceIn(0, 255),
                (Color.blue(c2) + (Color.blue(c3) - Color.blue(c2)) * k).toInt().coerceIn(0, 255)
            )
        }
    }

    /**
     * Una galaxia del universo: posicion propia en el mapa, profundidad propia.
     * El mapa es fijo, asi que una galaxia vista hoy sigue manana en su sitio.
     */
    private class Galaxy(
        val x: Float,
        val y: Float,
        val r: Float,
        val tilt: Float,
        val tint: Int,
        val depth: Float
    )

    private val galaxies: List<Galaxy> by lazy {
        val rnd = Random(880425)
        val tintes = intArrayOf(
            Color.rgb(226, 226, 255), Color.rgb(255, 214, 170),
            Color.rgb(190, 214, 255), Color.rgb(255, 186, 196),
            Color.rgb(206, 255, 232)
        )
        List(26) {
            val ang = rnd.nextFloat() * 6.2832f
            val dist = 2200f + rnd.nextFloat() * 58000f
            Galaxy(
                x = cos(ang) * dist,
                y = sin(ang) * dist,
                r = 1500f + rnd.nextFloat() * 4200f,
                tilt = rnd.nextFloat() * 180f,
                tint = tintes[rnd.nextInt(tintes.size)],
                // Cuanto menor la profundidad, mas lejos se siente
                depth = 0.16f + rnd.nextFloat() * 0.26f
            )
        }
    }

    /**
     * Las galaxias se desplazan con la camara segun su profundidad y crecen
     * al acercarse, en vez de estar clavadas al fondo como un adorno.
     */
    private fun drawGalaxies(canvas: Canvas, g: Game) {
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()
        val cx = w * 0.5f
        val cy = h * 0.5f
        val s = g.scale
        for (gal in galaxies) {
            val dx = gal.x - g.camX
            val dy = gal.y - g.camY
            val sx = cx + dx * s * gal.depth
            val sy = cy + dy * s * gal.depth
            val dist = hypot(dx, dy)
            // De lejos se ve pequena; encima, mas del doble
            val cerca = 1f + 1.7f / (1f + dist / 9000f)
            val r = gal.r * s * gal.depth * cerca
            if (r < 8f) continue
            if (sx + r < 0f || sx - r > w || sy + r < 0f || sy - r > h) continue
            // Aparece desde la oscuridad conforme se acerca
            val alpha = (0.30f + 0.70f / (1f + dist / 16000f)).coerceIn(0f, 1f)
            drawGalaxy(canvas, paint, sx, sy, r, gal.tilt, gal.tint, alpha)
        }
    }

    /** Una galaxia lejana: nucleo encendido y dos brazos en espiral. */
    private fun drawGalaxy(
        c: Canvas, p: Paint, x: Float, y: Float, r: Float, tilt: Float, tint: Int,
        alpha: Float = 1f
    ) {
        c.save()
        c.rotate(tilt, x, y)
        p.shader = null
        p.style = Paint.Style.FILL

        // Halo del disco
        p.color = Color.argb(
            (34 * alpha).toInt().coerceIn(0, 255),
            Color.red(tint), Color.green(tint), Color.blue(tint)
        )
        c.drawOval(x - r, y - r * 0.34f, x + r, y + r * 0.34f, p)

        // Brazos
        for (arm in 0 until 2) {
            var ang = arm * 3.1416f
            var rad = r * 0.12f
            var i = 0
            while (rad < r) {
                val px = x + cos(ang) * rad
                val py = y + sin(ang) * rad * 0.34f
                val fade = 1f - rad / r
                p.color = Color.argb(
                    (120 * fade * alpha).toInt().coerceIn(0, 255),
                    Color.red(tint), Color.green(tint), Color.blue(tint)
                )
                c.drawCircle(px, py, max(0.6f, r * 0.028f * (0.5f + fade)), p)
                ang += 0.16f
                rad += r * 0.009f
                i++
                if (i > 700) break
            }
        }

        // Nucleo
        p.color = Color.argb((210 * alpha).toInt().coerceIn(0, 255), 255, 248, 232)
        c.drawCircle(x, y, r * 0.11f, p)
        p.color = Color.argb((90 * alpha).toInt().coerceIn(0, 255), 255, 236, 200)
        c.drawCircle(x, y, r * 0.24f, p)
        c.restore()
    }

    private fun buildBackground(w: Int, h: Int, region: Region) {
        bg?.recycle()
        // Cuarto de resolucion: la nebulosa es suave, no se nota y va rapido
        val bw = max(1, w / 4)
        val bh = max(1, h / 4)
        val seed = region.name.hashCode()
        val pixels = IntArray(bw * bh)

        val sc = 3.4f / bw
        var i = 0
        for (yy in 0 until bh) {
            for (xx in 0 until bw) {
                val fx = xx * sc
                val fy = yy * sc
                // Dominio deformado: da filamentos en vez de manchas
                val wx = fx + fbm(fx + 5.2f, fy + 1.3f, seed + 11) * 1.4f
                val wy = fy + fbm(fx + 9.7f, fy + 7.1f, seed + 23) * 1.4f
                var n = fbm(wx, wy, seed)
                n = ((n - 0.32f) / 0.5f).coerceIn(0f, 1f)
                n *= n
                pixels[i++] = ramp(n, region.neb1, region.neb2, region.neb3)
            }
        }

        val bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
        bmp.setPixels(pixels, 0, bw, 0, 0, bw, bh)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)

        // Vetas de polvo oscuro cruzando la nebulosa
        val rnd = Random(seed.toLong())
        p.style = Paint.Style.FILL
        repeat(3) {
            val cx = rnd.nextFloat() * bw
            val cy = rnd.nextFloat() * bh
            val rr = bw * (0.3f + rnd.nextFloat() * 0.5f)
            p.shader = RadialGradient(
                cx, cy, rr,
                intArrayOf(Color.argb(150, 0, 0, 6), Color.TRANSPARENT),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            c.drawCircle(cx, cy, rr, p)
        }
        p.shader = null

        // Las galaxias ya no se cuecen aqui: viven en el universo y se dibujan
        // cada fotograma, para que se puedan dejar atras o alcanzar.

        bg = bmp
        bgRegion = region.name
        bgW = w
        bgH = h
    }

    fun drawBackground(canvas: Canvas, g: Game) {
        val w = canvas.width
        val h = canvas.height
        val region = g.region
        if (bg == null || bgRegion != region.name || bgW != w || bgH != h) {
            try {
                buildBackground(w, h, region)
            } catch (t: Throwable) {
                bg = null
                bgRegion = region.name
                bgW = w
                bgH = h
            }
        }
        if (bg == null) canvas.drawColor(region.skyBottom)
        if (starX.isEmpty()) buildStars(w, h)

        bg?.let {
            oval.set(0f, 0f, w.toFloat(), h.toFloat())
            canvas.drawBitmap(it, null, oval, null)
        }

        drawGalaxies(canvas, g)

        // Estrellas con desplazamiento de paralaje respecto a la camara.
        paint.shader = null
        paint.style = Paint.Style.FILL
        val offX = -g.camX * 0.06f
        val offY = -g.camY * 0.06f
        val density = region.starDensity
        val count = (starX.size * density).toInt().coerceIn(20, starX.size)
        for (i in 0 until count) {
            val sx = wrap(starX[i] + offX, w.toFloat())
            val sy = wrap(starY[i] + offY, h.toFloat())
            val tw = 0.72f + 0.28f * sin(time * 1.6f + i)
            val c = starC[i]
            val a = (starA[i] * 225 * tw).toInt().coerceIn(0, 255)
            paint.color = Color.argb(a, Color.red(c), Color.green(c), Color.blue(c))
            canvas.drawCircle(sx, sy, starS[i], paint)
            // Las grandes tienen halo y destello en cruz
            if (starS[i] > 2.5f) {
                paint.color = Color.argb((a * 0.3f).toInt(), Color.red(c), Color.green(c), Color.blue(c))
                canvas.drawCircle(sx, sy, starS[i] * 2.6f, paint)
                strokePaint.shader = null
                strokePaint.style = Paint.Style.STROKE
                strokePaint.strokeWidth = 1f
                strokePaint.color = Color.argb((a * 0.45f).toInt(), Color.red(c), Color.green(c), Color.blue(c))
                val sp = starS[i] * 3.4f * tw
                canvas.drawLine(sx - sp, sy, sx + sp, sy, strokePaint)
                canvas.drawLine(sx, sy - sp, sx, sy + sp, strokePaint)
            }
        }
    }

    /** El mando, visible mientras se toca: anillo del ancla y punto del dedo. */
    fun drawControl(canvas: Canvas, g: Game) {
        if (!g.controlActive) return
        val ax = g.controlAnchorX
        val ay = g.controlAnchorY
        val rr = g.controlRadius

        strokePaint.shader = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.strokeWidth = max(1.5f, rr * 0.035f)
        strokePaint.color = Color.argb(46, 210, 220, 255)
        canvas.drawCircle(ax, ay, rr, strokePaint)

        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(26, 180, 200, 255)
        canvas.drawCircle(ax, ay, rr * 0.2f, paint)

        var dx = g.controlX - ax
        var dy = g.controlY - ay
        val d = hypot(dx, dy)
        if (d > rr) { dx = dx / d * rr; dy = dy / d * rr }

        strokePaint.strokeWidth = max(1f, rr * 0.028f)
        strokePaint.color = Color.argb(60, 190, 205, 255)
        canvas.drawLine(ax, ay, ax + dx, ay + dy, strokePaint)

        paint.color = Color.argb(118, 226, 232, 255)
        canvas.drawCircle(ax + dx, ay + dy, rr * 0.3f, paint)
        paint.color = Color.argb(46, 226, 232, 255)
        canvas.drawCircle(ax + dx, ay + dy, rr * 0.46f, paint)
    }

    private fun wrap(v: Float, m: Float): Float {
        val r = v - m * floor(v / m)
        return if (r < 0) r + m else r
    }

    fun tick(dt: Float) { time += dt }

    // ------------------------------------------------------------------
    // Objetos del universo
    // ------------------------------------------------------------------

    fun drawEntities(canvas: Canvas, g: Game, ox: Float, oy: Float) {
        val cx = canvas.width / 2f + ox
        val cy = canvas.height / 2f + oy
        val s = g.scale
        val w = canvas.width.toFloat()
        val h = canvas.height.toFloat()

        for (e in g.entities) {
            val x = (e.x - g.camX) * s + cx
            val y = (e.y - g.camY) * s + cy
            val r = e.radius * s
            if (x < -r * 4 - 60 || x > w + r * 4 + 60 || y < -r * 4 - 60 || y > h + r * 4 + 60) continue
            when (e.kind) {
                Kind.DUST -> drawDust(canvas, x, y, r)
                Kind.WATER, Kind.ENERGY, Kind.LIFE, Kind.CRYSTAL ->
                    drawResource(canvas, x, y, r, e)
                Kind.ASTEROID -> drawRock(canvas, x, y, r, e, rockTone(e.seed), false)
                Kind.METEOR -> drawMeteor(canvas, x, y, r, e, s)
                Kind.COMET -> drawComet(canvas, x, y, r, e, s)
                Kind.STAR -> drawStar(canvas, x, y, r)
                Kind.BLACKHOLE -> drawBlackHole(canvas, x, y, r)
                Kind.CHEST -> drawChest(canvas, x, y, r, e)
                Kind.RIVAL -> drawRival(canvas, x, y, r, e)
            }
        }
    }

    private fun drawDust(canvas: Canvas, x: Float, y: Float, r: Float) {
        paint.shader = null
        paint.color = Color.argb(190, 205, 202, 220)
        canvas.drawCircle(x, y, max(1f, r), paint)
    }

    private fun drawResource(canvas: Canvas, x: Float, y: Float, r: Float, e: Entity) {
        val color = Icons.colorFor(e.kind)
        val pulse = 1f + 0.14f * sin(time * 3.2f + e.seed.toFloat())
        val rr = max(1.6f, r * pulse)
        paint.shader = null
        paint.style = Paint.Style.FILL
        // Halo
        paint.color = Color.argb(46, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawCircle(x, y, rr * 2.5f, paint)
        paint.color = Color.argb(96, Color.red(color), Color.green(color), Color.blue(color))
        canvas.drawCircle(x, y, rr * 1.6f, paint)
        // El simbolo dice que es: gota, rayo, brote o gema
        canvas.save()
        canvas.rotate(sin(time * 1.1f + e.seed.toFloat()) * 7f, x, y)
        Icons.draw(canvas, e.kind, x, y, rr, paint, color)
        canvas.restore()
        paint.style = Paint.Style.FILL
    }

    private val rockTones = intArrayOf(
        Color.rgb(150, 132, 118),
        Color.rgb(124, 116, 112),
        Color.rgb(162, 128, 104),
        Color.rgb(112, 104, 122),
        Color.rgb(176, 160, 146),
        Color.rgb(138, 110, 96)
    )

    private fun rockTone(seed: Int): Int = rockTones[((seed ushr 7) and 0x7FFFFFFF) % rockTones.size]

    private fun drawRock(canvas: Canvas, x: Float, y: Float, r: Float, e: Entity, base: Int, hot: Boolean) {
        val variant = polyR[((e.seed ushr 3) and 0x7FFFFFFF) % polyR.size]
        path.reset()
        val n = variant.size
        for (i in 0 until n) {
            val a = e.spin + i * (6.2832f / n)
            val rr = r * variant[i]
            val px = x + cos(a) * rr
            val py = y + sin(a) * rr
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        paint.shader = null
        paint.color = base
        canvas.drawPath(path, paint)
        // Volumen, facetas y crateres: ninguna roca igual a otra.
        canvas.save()
        canvas.clipPath(path)
        paint.color = Color.argb(70, 0, 0, 0)
        canvas.drawCircle(x + r * 0.5f, y + r * 0.55f, r * 1.05f, paint)
        paint.color = Color.argb(46, 255, 255, 255)
        canvas.drawCircle(x - r * 0.42f, y - r * 0.45f, r * 0.62f, paint)
        val sd = (e.seed ushr 11) and 0xFF
        val craters = 2 + (sd % 3)
        for (i in 0 until craters) {
            val a = e.spin * 0.4f + i * 2.1f + sd
            val d = r * (0.18f + ((sd shr i) and 7) * 0.075f)
            val cr = r * (0.13f + ((sd shr (i + 2)) and 3) * 0.055f)
            val cxx = x + cos(a) * d
            val cyy = y + sin(a) * d
            paint.color = Color.argb(64, 0, 0, 0)
            canvas.drawCircle(cxx, cyy, cr, paint)
            paint.color = Color.argb(40, 255, 255, 255)
            canvas.drawCircle(cxx - cr * 0.22f, cyy - cr * 0.24f, cr * 0.72f, paint)
        }
        canvas.restore()
        if (hot) {
            paint.color = Color.argb(150, 255, 140, 60)
            canvas.drawCircle(x - r * 0.2f, y - r * 0.25f, r * 0.4f, paint)
        }
    }

    private fun drawMeteor(canvas: Canvas, x: Float, y: Float, r: Float, e: Entity, s: Float) {
        val sp = hypot(e.vx, e.vy).coerceAtLeast(1f)
        val ux = -e.vx / sp
        val uy = -e.vy / sp
        paint.shader = null
        for (i in 6 downTo 1) {
            val t = i / 6f
            val d = r * 1.3f * i
            paint.color = Color.argb((70 * (1f - t)).toInt() + 20, 255, (150 - i * 12).coerceAtLeast(40), 50)
            canvas.drawCircle(x + ux * d, y + uy * d, r * (1f - t * 0.6f), paint)
        }
        drawRock(canvas, x, y, r, e, Color.rgb(96, 74, 66), true)
        strokePaint.shader = null
        strokePaint.color = Color.argb(180, 255, 120, 60)
        strokePaint.strokeWidth = max(1f, r * 0.14f)
        canvas.drawCircle(x, y, r * 1.08f, strokePaint)
    }

    private fun drawComet(canvas: Canvas, x: Float, y: Float, r: Float, e: Entity, s: Float) {
        val sp = hypot(e.vx, e.vy).coerceAtLeast(1f)
        val ux = -e.vx / sp
        val uy = -e.vy / sp
        paint.shader = null
        for (i in 10 downTo 1) {
            val t = i / 10f
            paint.color = Color.argb((90 * (1f - t)).toInt() + 12, 150, 225, 255)
            canvas.drawCircle(x + ux * r * 2.2f * i, y + uy * r * 2.2f * i, r * (1.05f - t * 0.75f), paint)
        }
        paint.color = Color.argb(90, 170, 235, 255)
        canvas.drawCircle(x, y, r * 2.1f, paint)
        paint.color = Palette.COMET
        canvas.drawCircle(x, y, r, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(x, y, r * 0.5f, paint)
    }

    private fun drawStar(canvas: Canvas, x: Float, y: Float, r: Float) {
        paint.shader = RadialGradient(
            x, y, r * 2.6f,
            intArrayOf(
                Color.argb(230, 255, 240, 190),
                Color.argb(130, 255, 190, 90),
                Color.TRANSPARENT
            ),
            floatArrayOf(0.22f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, r * 2.6f, paint)
        paint.shader = null
        paint.color = Color.argb(255, 255, 250, 225)
        canvas.drawCircle(x, y, r * 0.72f, paint)
        // Corona
        strokePaint.shader = null
        strokePaint.color = Color.argb(70, 255, 220, 150)
        strokePaint.strokeWidth = max(1f, r * 0.08f)
        val puls = r * (1.05f + 0.05f * sin(time * 2.2f))
        canvas.drawCircle(x, y, puls, strokePaint)
    }

    private fun drawBlackHole(canvas: Canvas, x: Float, y: Float, r: Float) {
        paint.style = Paint.Style.FILL

        // Lente gravitacional: el espacio se curva alrededor
        paint.shader = RadialGradient(
            x, y, r * 4f,
            intArrayOf(Color.TRANSPARENT, Color.argb(70, 70, 30, 120), Color.argb(26, 40, 20, 80), Color.TRANSPARENT),
            floatArrayOf(0.2f, 0.42f, 0.66f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, r * 4f, paint)
        paint.shader = null

        // Disco de acrecion: materia cayendo en espiral
        canvas.save()
        canvas.rotate(time * 42f, x, y)
        for (i in 0 until 3) {
            val rx = r * (1.9f + i * 0.5f)
            val ry = rx * (0.22f + i * 0.04f)
            oval.set(x - rx, y - ry, x + rx, y + ry)
            strokePaint.shader = null
            strokePaint.color = when (i) {
                0 -> Color.argb(225, 255, 196, 120)
                1 -> Color.argb(150, 255, 140, 90)
                else -> Color.argb(85, 200, 110, 190)
            }
            strokePaint.strokeWidth = max(1.5f, r * (0.17f - i * 0.04f))
            canvas.drawOval(oval, strokePaint)
        }
        canvas.restore()

        // Materia espiralando hacia el horizonte
        paint.shader = null
        for (i in 0 until 10) {
            val ph = (time * 0.6f + i * 0.1f) % 1f
            val dd = r * (3.2f - ph * 2.2f)
            val aa = time * 1.6f + i * 0.63f + ph * 5f
            paint.color = Color.argb(((1f - ph) * 190).toInt().coerceIn(0, 255), 255, 190, 140)
            canvas.drawCircle(x + cos(aa) * dd, y + sin(aa) * dd * 0.55f, max(0.8f, r * 0.05f), paint)
        }

        // Anillo de fotones y horizonte de sucesos
        strokePaint.shader = null
        strokePaint.color = Color.argb(240, 255, 232, 190)
        strokePaint.strokeWidth = max(1.2f, r * 0.055f)
        canvas.drawCircle(x, y, r * 1.02f, strokePaint)
        paint.color = Color.BLACK
        canvas.drawCircle(x, y, r * 0.98f, paint)
    }

    private val rivalTones = intArrayOf(
        Color.rgb(214, 108, 96),
        Color.rgb(222, 158, 74),
        Color.rgb(158, 120, 214),
        Color.rgb(96, 182, 162)
    )

    private val rivalLand = intArrayOf(
        Color.rgb(138, 62, 58),
        Color.rgb(146, 96, 44),
        Color.rgb(96, 70, 142),
        Color.rgb(54, 122, 106)
    )

    /** Un planeta rival es un planeta, con su color y su relieve: no una bola negra. */
    private fun drawRival(canvas: Canvas, x: Float, y: Float, r: Float, e: Entity) {
        val idx = e.hue % rivalTones.size
        val base = rivalTones[idx]
        val land = rivalLand[idx]
        paint.shader = null
        paint.style = Paint.Style.FILL

        // Atmosfera propia
        paint.color = Color.argb(52, Color.red(base), Color.green(base), Color.blue(base))
        canvas.drawCircle(x, y, r * 1.42f, paint)

        // Cuerpo iluminado
        paint.shader = RadialGradient(
            x - r * 0.32f, y - r * 0.34f, r * 1.55f,
            intArrayOf(lighten(base), base, darken(base, 0.62f)),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, r, paint)
        paint.shader = null

        canvas.save()
        path.reset()
        path.addCircle(x, y, r, Path.Direction.CW)
        canvas.clipPath(path)

        // Continentes
        paint.color = land
        for (i in 0 until 4) {
            val a = e.spin * 0.25f + i * 1.63f
            val d = r * (0.12f + (i % 3) * 0.26f)
            canvas.drawCircle(
                x + cos(a) * d, y + sin(a * 0.8f) * d * 0.85f,
                r * (0.22f + (i % 3) * 0.08f), paint
            )
        }
        // Casquetes
        paint.color = Color.argb(195, 236, 242, 252)
        canvas.drawCircle(x, y - r * 1.02f, r * 0.34f, paint)
        canvas.drawCircle(x, y + r * 1.05f, r * 0.28f, paint)
        // Terminador suave: da volumen sin apagar el color
        paint.color = Color.argb(86, 0, 0, 10)
        canvas.drawCircle(x + r * 0.55f, y + r * 0.52f, r * 1.0f, paint)
        canvas.restore()

        paint.color = Color.argb(60, 255, 255, 255)
        canvas.drawCircle(x - r * 0.36f, y - r * 0.38f, r * 0.22f, paint)

        // Aro hostil fino: se distingue de un planeta neutro sin taparlo
        strokePaint.shader = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = Color.argb(205, 255, 104, 96)
        strokePaint.strokeWidth = max(1.2f, r * 0.055f)
        canvas.drawCircle(x, y, r * 1.2f, strokePaint)
        canvas.save()
        canvas.rotate(time * 22f, x, y)
        strokePaint.color = Color.argb(150, 255, 134, 110)
        for (i in 0 until 3) {
            val a = i * 2.094f
            canvas.drawLine(
                x + cos(a) * r * 1.26f, y + sin(a) * r * 1.26f,
                x + cos(a) * r * 1.46f, y + sin(a) * r * 1.46f, strokePaint
            )
        }
        canvas.restore()

        // Su nombre, para que deje de ser "un rival"
        val label = Rivals.name(e.nameIdx)
        textPaint.textSize = max(9f, r * 0.42f)
        textPaint.color = Color.argb(70, 0, 0, 0)
        canvas.drawText(label, x + 1.2f, y - r * 1.62f + 1.2f, textPaint)
        textPaint.color = Color.argb(225, 255, 150, 140)
        canvas.drawText(label, x, y - r * 1.62f, textPaint)
    }

    private fun lighten(c: Int): Int = Color.rgb(
        (Color.red(c) + 70).coerceAtMost(255),
        (Color.green(c) + 70).coerceAtMost(255),
        (Color.blue(c) + 70).coerceAtMost(255)
    )

    private fun drawChest(canvas: Canvas, x: Float, y: Float, r: Float, e: Entity) {
        paint.shader = null
        paint.color = Color.argb(80, 181, 105, 245)
        canvas.drawCircle(x, y, r * 2.4f, paint)
        canvas.save()
        canvas.rotate(e.spin * 40f, x, y)
        paint.color = Color.rgb(235, 205, 120)
        canvas.drawRect(x - r, y - r * 0.75f, x + r, y + r * 0.75f, paint)
        paint.color = Color.rgb(140, 100, 50)
        canvas.drawRect(x - r, y - r * 0.12f, x + r, y + r * 0.12f, paint)
        canvas.restore()
    }

    // ------------------------------------------------------------------
    // El planeta
    // ------------------------------------------------------------------

    fun drawPlanet(canvas: Canvas, g: Game, ox: Float, oy: Float) {
        val x = canvas.width / 2f + ox
        val y = canvas.height / 2f + oy
        val r = g.planetRadius * g.scale
        val stage = g.stage
        val skin = g.skin

        if (g.deathAnim > 0f) {
            drawBreakingPlanet(canvas, g, x, y, r, stage)
            return
        }

        // Achatarse al acelerar: el planeta reacciona al movimiento
        val sp = hypot(g.vx, g.vy)
        val k = (sp / 900f).coerceAtMost(0.13f)
        val deformed = k > 0.012f
        if (deformed) {
            val ang = Math.toDegrees(kotlin.math.atan2(g.vy, g.vx).toDouble()).toFloat()
            canvas.save()
            canvas.rotate(ang, x, y)
            canvas.scale(1f + k, 1f - k * 0.72f, x, y)
            canvas.rotate(-ang, x, y)
        }

        // Campo gravitacional
        val gr = g.gravityRadius * g.scale
        strokePaint.shader = null
        strokePaint.color = Color.argb(34, 170, 200, 255)
        strokePaint.strokeWidth = max(1f, r * 0.05f)
        canvas.drawCircle(x, y, gr, strokePaint)
        paint.shader = RadialGradient(
            x, y, gr,
            intArrayOf(Color.TRANSPARENT, Color.argb(26, 150, 190, 255)),
            floatArrayOf(0.6f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, gr, paint)
        paint.shader = null

        // Anillos traseros
        if (stage == Stage.MUNDO_COSMICO) drawRings(canvas, x, y, r, skin, true)

        // Atmosfera
        if (stage.ordinal >= Stage.PROTOPLANETA.ordinal) {
            paint.shader = RadialGradient(
                x, y, r * 1.55f,
                intArrayOf(Color.TRANSPARENT, Color.argb(80, 120, 190, 255), Color.TRANSPARENT),
                floatArrayOf(0.64f, 0.8f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, y, r * 1.55f, paint)
            paint.shader = null
        }

        // Cuerpo. En la etapa asteroide no es una esfera: es una roca.
        val core = coreColor(stage)
        val surf = surfaceColor(stage)
        path.reset()
        if (stage == Stage.ASTEROIDE && skin.silhouette.isNotEmpty()) {
            val n = skin.silhouette.size
            for (i in 0 until n) {
                val a = i * (6.2832f / n)
                val rr = r * skin.silhouette[i]
                val sxp = x + cos(a) * rr
                val syp = y + sin(a) * rr
                if (i == 0) path.moveTo(sxp, syp) else path.lineTo(sxp, syp)
            }
            path.close()
        } else {
            path.addCircle(x, y, r, Path.Direction.CW)
        }
        paint.shader = RadialGradient(
            x - r * 0.34f, y - r * 0.36f, r * 1.5f,
            intArrayOf(core, surf, darken(surf, 0.5f)),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(path, paint)
        paint.shader = null

        // Rasgos recortados al cuerpo del planeta
        canvas.save()
        canvas.clipPath(path)

        if (stage == Stage.ASTEROIDE) {
            for (i in skin.craterX.indices) {
                val cxx = x + skin.craterX[i] * r
                val cyy = y + skin.craterY[i] * r
                val cr = skin.craterR[i] * r
                paint.color = Color.argb(88, 0, 0, 0)
                canvas.drawCircle(cxx, cyy, cr, paint)
                paint.color = Color.argb(52, 255, 248, 236)
                canvas.drawCircle(cxx - cr * 0.2f, cyy - cr * 0.22f, cr * 0.74f, paint)
            }
        }

        if (stage.ordinal >= Stage.PROTOPLANETA.ordinal) {
            val land = landColor(stage)
            paint.color = land
            for (i in skin.landX.indices) {
                canvas.drawCircle(
                    x + skin.landX[i] * r, y + skin.landY[i] * r, skin.landR[i] * r, paint
                )
            }
            // Costas: un borde mas oscuro separa tierra de oceano
            strokePaint.shader = null
            strokePaint.color = Color.argb(90, 12, 40, 36)
            strokePaint.strokeWidth = max(1f, r * 0.035f)
            for (i in skin.landX.indices) {
                canvas.drawCircle(
                    x + skin.landX[i] * r, y + skin.landY[i] * r, skin.landR[i] * r, strokePaint
                )
            }

            // Cordilleras: relieve real sobre la tierra
            for (i in skin.ridgeA.indices) {
                val a = skin.ridgeA[i]
                val d = skin.ridgeD[i] * r
                val sz = skin.ridgeS[i] * r
                val mx = x + cos(a) * d
                val my = y + sin(a) * d
                path.reset()
                path.moveTo(mx - sz, my + sz * 0.5f)
                path.lineTo(mx, my - sz * 0.85f)
                path.lineTo(mx + sz, my + sz * 0.5f)
                path.close()
                paint.color = Color.argb(120, 96, 84, 66)
                canvas.drawPath(path, paint)
                path.reset()
                path.moveTo(mx, my - sz * 0.85f)
                path.lineTo(mx + sz, my + sz * 0.5f)
                path.lineTo(mx + sz * 0.25f, my + sz * 0.5f)
                path.close()
                paint.color = Color.argb(110, 232, 226, 214)
                canvas.drawPath(path, paint)
            }

            // Casquetes polares: hacen que se lea como planeta y no como roca
            paint.color = Color.argb(205, 232, 242, 255)
            canvas.drawCircle(x, y - r * 0.94f, r * 0.42f, paint)
            canvas.drawCircle(x, y + r * 0.96f, r * 0.36f, paint)
        }

        if (stage.ordinal >= Stage.PLANETA_VIVO.ordinal) {
            // Nubes en movimiento
            paint.color = Color.argb(60, 255, 255, 255)
            for (i in 0 until 4) {
                val a = time * 0.22f + i * 1.7f
                val cxx = x + cos(a) * r * 0.5f
                val cyy = y + sin(a * 0.7f) * r * 0.42f
                canvas.drawCircle(cxx, cyy, r * 0.3f, paint)
                canvas.drawCircle(cxx + r * 0.2f, cyy + r * 0.05f, r * 0.22f, paint)
            }
        }

        if (stage.ordinal >= Stage.EVOLUCIONADO.ordinal) {
            // Luces de ciudades en la cara nocturna
            paint.color = Color.argb(200, 255, 226, 150)
            for (i in skin.cityX.indices) {
                val lx = skin.cityX[i]
                val ly = skin.cityY[i]
                if (lx + ly < 0.2f) continue
                val tw = 0.6f + 0.4f * sin(time * 3f + i * 2.1f)
                paint.alpha = (190 * tw).toInt().coerceIn(0, 255)
                canvas.drawCircle(x + lx * r, y + ly * r, max(0.8f, r * 0.022f), paint)
            }
            paint.alpha = 255
        }

        // Terminador: sombra que da sensacion de esfera
        paint.shader = RadialGradient(
            x - r * 0.45f, y - r * 0.5f, r * 1.75f,
            intArrayOf(Color.TRANSPARENT, Color.argb(150, 0, 0, 10)),
            floatArrayOf(0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, r, paint)
        paint.shader = null
        canvas.restore()

        if (deformed) canvas.restore()

        // Brillo especular
        paint.color = Color.argb(55, 255, 255, 255)
        canvas.drawCircle(x - r * 0.38f, y - r * 0.4f, r * 0.26f, paint)

        // Anillos frontales
        if (stage == Stage.MUNDO_COSMICO) drawRings(canvas, x, y, r, skin, false)

        // Lunas
        if (stage.ordinal >= Stage.EVOLUCIONADO.ordinal) {
            paint.shader = null
            for (i in 0 until skin.moonCount) {
                val a = skin.moonPhase[i] + time * skin.moonSpeed[i]
                val orb = r * skin.moonOrbit[i]
                val mx = x + cos(a) * orb
                val my = y + sin(a) * orb * 0.55f
                val ms = max(1.2f, r * skin.moonSize[i])
                paint.color = Color.rgb(205, 205, 215)
                canvas.drawCircle(mx, my, ms, paint)
                paint.color = Color.argb(80, 0, 0, 0)
                canvas.drawCircle(mx + ms * 0.35f, my + ms * 0.3f, ms * 0.85f, paint)
            }
        }

        // Escudo
        if (g.shieldTime > 0f) {
            val a = (120 + 80 * sin(time * 7f)).toInt().coerceIn(0, 255)
            strokePaint.shader = null
            strokePaint.color = Color.argb(a, 120, 210, 255)
            strokePaint.strokeWidth = max(2f, r * 0.12f)
            canvas.drawCircle(x, y, r * 1.3f, strokePaint)
            paint.shader = null
            paint.color = Color.argb(34, 120, 210, 255)
            canvas.drawCircle(x, y, r * 1.3f, paint)
        }

        // Propulsion
        if (g.boostTime > 0f) {
            paint.color = Color.argb(140, 255, 200, 90)
            canvas.drawCircle(x, y, r * 1.18f, paint)
        }

        // Parpadeo de invulnerabilidad
        if (g.isInvulnerable) {
            val a = (70 + 60 * sin(time * 20f)).toInt().coerceIn(0, 255)
            paint.color = Color.argb(a, 255, 90, 80)
            canvas.drawCircle(x, y, r * 1.12f, paint)
        }
    }

    /** La muerte tiene peso: el planeta se agrieta y se desprende. */
    private fun drawBreakingPlanet(canvas: Canvas, g: Game, x: Float, y: Float, r: Float, stage: Stage) {
        val t = (1f - (g.deathAnim / 2.1f)).coerceIn(0f, 1f)
        val pieces = 9
        val surf = StageArt.surface(stage)
        val core = StageArt.core(stage)

        // Nucleo al descubierto, cada vez mas apagado
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = Color.argb(((1f - t) * 220).toInt().coerceIn(0, 255), 255, 150, 90)
        canvas.drawCircle(x, y, r * (0.5f + t * 0.4f), paint)

        for (i in 0 until pieces) {
            val a0 = i * (6.2832f / pieces)
            val a1 = a0 + (6.2832f / pieces) * 0.86f
            val mid = (a0 + a1) / 2f
            val push = t * r * 2.6f
            val px2 = x + cos(mid) * push
            val py2 = y + sin(mid) * push

            canvas.save()
            canvas.rotate(t * 90f * (if (i % 2 == 0) 1f else -1f), px2, py2)

            path.reset()
            path.moveTo(px2, py2)
            var a = a0
            while (a <= a1) {
                path.lineTo(px2 + cos(a) * r, py2 + sin(a) * r)
                a += 0.12f
            }
            path.lineTo(px2 + cos(a1) * r, py2 + sin(a1) * r)
            path.close()

            val alpha = ((1f - t) * 255).toInt().coerceIn(0, 255)
            paint.color = Color.argb(alpha, Color.red(surf), Color.green(surf), Color.blue(surf))
            canvas.drawPath(path, paint)
            paint.color = Color.argb((alpha * 0.5f).toInt(), Color.red(core), Color.green(core), Color.blue(core))
            canvas.drawCircle(px2 + cos(mid) * r * 0.4f, py2 + sin(mid) * r * 0.4f, r * 0.22f, paint)
            canvas.restore()
        }
    }

    /** La estela: puro adorno, y lo que hace que el planeta se sienta tuyo. */
    fun drawTrail(canvas: Canvas, g: Game, trail: Trail, ox: Float, oy: Float) {
        if (trail == Trail.NINGUNA || g.trailCount < 3) return
        val cx = canvas.width / 2f + ox
        val cy = canvas.height / 2f + oy
        val sc = g.scale
        val base = g.planetRadius * sc
        paint.shader = null
        paint.style = Paint.Style.FILL

        val n = g.trailCount
        for (i in 0 until n) {
            val idx = g.trailPoint(i)
            val t = 1f - i.toFloat() / n
            val x = (g.trailX[idx] - g.camX) * sc + cx
            val y = (g.trailY[idx] - g.camY) * sc + cy
            val rr = base * trail.width * t * 0.92f
            if (rr < 0.4f) continue
            val c = blend(trail.colorB, trail.colorA, t)
            paint.color = Color.argb(
                (t * t * 165).toInt().coerceIn(0, 255),
                Color.red(c), Color.green(c), Color.blue(c)
            )
            canvas.drawCircle(x, y, rr, paint)
        }

        if (trail.sparkle) {
            for (i in 0 until n step 3) {
                val idx = g.trailPoint(i)
                val t = 1f - i.toFloat() / n
                val ph = time * 3f + i
                val off = base * 0.7f * t
                val x = (g.trailX[idx] - g.camX) * sc + cx + cos(ph) * off
                val y = (g.trailY[idx] - g.camY) * sc + cy + sin(ph * 1.3f) * off
                paint.color = Color.argb(
                    (t * 210).toInt().coerceIn(0, 255),
                    Color.red(trail.colorA), Color.green(trail.colorA), Color.blue(trail.colorA)
                )
                canvas.drawCircle(x, y, max(0.7f, base * 0.1f * t), paint)
            }
        }
    }

    private fun blend(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) * (1 - t) + Color.red(b) * t).toInt().coerceIn(0, 255),
        (Color.green(a) * (1 - t) + Color.green(b) * t).toInt().coerceIn(0, 255),
        (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt().coerceIn(0, 255)
    )

    /** Los numeros saltan donde ocurrio la cosa. */
    fun drawFloats(canvas: Canvas, g: Game, ox: Float, oy: Float) {
        val cx = canvas.width / 2f + ox
        val cy = canvas.height / 2f + oy
        val sc = g.scale
        for (f in g.floats) {
            if (!f.alive) continue
            val t = (f.life / f.maxLife).coerceIn(0f, 1f)
            val sx = (f.x - g.camX) * sc + cx
            val sy = (f.y - g.camY) * sc + cy
            if (sx < -200f || sx > canvas.width + 200f || sy < -200f || sy > canvas.height + 200f) continue
            val rise = (1f - t) * 26f
            val size = canvas.width / 100f * 4.2f * f.size * (0.75f + t * 0.25f)
            textPaint.textSize = size
            textPaint.color = Color.argb(((t * 255).toInt()).coerceIn(0, 255), 0, 0, 0)
            canvas.drawText(f.text, sx + size * 0.06f, sy - rise + size * 0.06f, textPaint)
            textPaint.color = Color.argb(
                ((t * 255).toInt()).coerceIn(0, 255),
                Color.red(f.color), Color.green(f.color), Color.blue(f.color)
            )
            canvas.drawText(f.text, sx, sy - rise, textPaint)
        }
    }

    private fun drawRings(canvas: Canvas, x: Float, y: Float, r: Float, skin: PlanetSkin, back: Boolean) {
        canvas.save()
        canvas.rotate(Math.toDegrees(skin.ringTilt.toDouble()).toFloat(), x, y)
        strokePaint.shader = null
        for (i in 0 until 3) {
            val rx = r * (1.6f + i * 0.22f)
            val ry = rx * 0.3f
            oval.set(x - rx, y - ry, x + rx, y + ry)
            strokePaint.color = Color.argb(if (back) 90 else 150, 220, 200, 240)
            strokePaint.strokeWidth = max(1f, r * 0.07f)
            if (back) {
                canvas.drawArc(oval, 180f, 180f, false, strokePaint)
            } else {
                canvas.drawArc(oval, 0f, 180f, false, strokePaint)
            }
        }
        canvas.restore()
    }

    private fun coreColor(stage: Stage): Int = StageArt.core(stage)

    private fun surfaceColor(stage: Stage): Int = StageArt.surface(stage)

    private fun landColor(stage: Stage): Int = StageArt.land(stage)

    private fun darken(c: Int, f: Float): Int = Color.rgb(
        (Color.red(c) * f).toInt().coerceIn(0, 255),
        (Color.green(c) * f).toInt().coerceIn(0, 255),
        (Color.blue(c) * f).toInt().coerceIn(0, 255)
    )

    // ------------------------------------------------------------------

    /** La zona que va a arrasar la supernova, mientras hay tiempo de huir. */
    fun drawSupernova(canvas: Canvas, g: Game, ox: Float, oy: Float) {
        if (!g.supernovaArmed) return
        val cx = canvas.width / 2f + ox
        val cy = canvas.height / 2f + oy
        val sc = g.scale
        val x = (g.supernovaX - g.camX) * sc + cx
        val y = (g.supernovaY - g.camY) * sc + cy
        val rr = g.supernovaRadius * sc
        val t = 1f - (g.supernovaTimer / 8f).coerceIn(0f, 1f)
        val beat = 0.5f + 0.5f * sin(time * (6f + t * 22f))

        // Limite de la onda
        strokePaint.shader = null
        strokePaint.style = Paint.Style.STROKE
        strokePaint.color = Color.argb((70 + 110 * beat).toInt().coerceIn(0, 255), 255, 110, 70)
        strokePaint.strokeWidth = max(2f, 3f + 6f * beat)
        canvas.drawCircle(x, y, rr, strokePaint)

        paint.shader = RadialGradient(
            x, y, rr,
            intArrayOf(Color.argb((60 + 70 * beat).toInt().coerceIn(0, 255), 255, 140, 60), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, rr, paint)
        paint.shader = null

        // La estrella a punto de reventar
        val core = (18f + 34f * beat) * (0.5f + t)
        paint.color = Color.argb(255, 255, 250, 225)
        canvas.drawCircle(x, y, core, paint)
        paint.color = Color.argb((150 * beat).toInt().coerceIn(0, 255), 255, 190, 120)
        canvas.drawCircle(x, y, core * 2.4f, paint)
    }

    /** Los hitos: un faro en el corazon de cada region. */
    fun drawLandmarks(canvas: Canvas, g: Game, ox: Float, oy: Float) {
        val cx = canvas.width / 2f + ox
        val cy = canvas.height / 2f + oy
        val sc = g.scale
        for (l in g.landmarks) {
            if (l.taken) continue
            val x = (l.x - g.camX) * sc + cx
            val y = (l.y - g.camY) * sc + cy
            val rr = (120f * sc).coerceIn(14f, 150f)
            if (x < -rr * 3 || x > canvas.width + rr * 3 || y < -rr * 3 || y > canvas.height + rr * 3) continue

            paint.shader = RadialGradient(
                x, y, rr * 2.4f,
                intArrayOf(Color.argb(170, 255, 236, 170), Color.argb(70, 220, 170, 90), Color.TRANSPARENT),
                floatArrayOf(0.12f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, y, rr * 2.4f, paint)
            paint.shader = null

            // Nucleo con pulso
            val pulse = 1f + 0.12f * sin(time * 2.4f)
            paint.color = Color.argb(240, 255, 246, 214)
            canvas.drawCircle(x, y, rr * 0.5f * pulse, paint)

            // Anillos de baliza
            strokePaint.shader = null
            strokePaint.strokeWidth = max(1.5f, rr * 0.07f)
            for (i in 0 until 3) {
                val ph = (time * 0.45f + i * 0.33f) % 1f
                strokePaint.color = Color.argb(((1f - ph) * 150).toInt().coerceIn(0, 255), 255, 230, 160)
                canvas.drawCircle(x, y, rr * (0.6f + ph * 1.8f), strokePaint)
            }

            canvas.save()
            canvas.rotate(time * 18f, x, y)
            strokePaint.color = Color.argb(150, 255, 225, 150)
            strokePaint.strokeWidth = max(1f, rr * 0.06f)
            for (i in 0 until 4) {
                val a = i * 1.5708f
                canvas.drawLine(
                    x + cos(a) * rr * 0.9f, y + sin(a) * rr * 0.9f,
                    x + cos(a) * rr * 1.5f, y + sin(a) * rr * 1.5f, strokePaint
                )
            }
            canvas.restore()
        }
    }

    fun drawParticles(canvas: Canvas, g: Game, ox: Float, oy: Float) {
        val cx = canvas.width / 2f + ox
        val cy = canvas.height / 2f + oy
        val s = g.scale
        paint.shader = null
        for (p in g.particles) {
            if (!p.alive) continue
            val t = (p.life / p.maxLife).coerceIn(0f, 1f)
            val x = (p.x - g.camX) * s + cx
            val y = (p.y - g.camY) * s + cy
            paint.color = Color.argb(
                (t * 230).toInt().coerceIn(0, 255),
                Color.red(p.color), Color.green(p.color), Color.blue(p.color)
            )
            canvas.drawCircle(x, y, max(0.8f, p.size * t * (0.6f + s)), paint)
        }
    }

    fun release() {
        bg?.recycle()
        bg = null
    }
}
