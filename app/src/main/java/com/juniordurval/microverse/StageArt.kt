package com.juniordurval.microverse

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Colores y miniaturas de cada etapa de evolucion. Vive aparte para que el
 * universo y la galeria de aspectos dibujen exactamente el mismo planeta.
 */
object StageArt {

    private val shape = android.graphics.Path()

    fun core(stage: Stage): Int = when (stage) {
        Stage.ASTEROIDE -> Color.rgb(168, 150, 134)
        Stage.PROTOPLANETA -> Color.rgb(96, 170, 225)
        Stage.PLANETA_VIVO -> Color.rgb(104, 196, 226)
        Stage.EVOLUCIONADO -> Color.rgb(118, 206, 220)
        Stage.MUNDO_COSMICO -> Color.rgb(176, 158, 255)
    }

    fun surface(stage: Stage): Int = when (stage) {
        Stage.ASTEROIDE -> Color.rgb(112, 98, 88)
        Stage.PROTOPLANETA -> Color.rgb(36, 96, 168)
        Stage.PLANETA_VIVO -> Color.rgb(28, 104, 160)
        Stage.EVOLUCIONADO -> Color.rgb(24, 96, 150)
        Stage.MUNDO_COSMICO -> Color.rgb(78, 62, 160)
    }

    fun land(stage: Stage): Int = when (stage) {
        Stage.PROTOPLANETA -> Color.argb(210, 124, 108, 92)
        Stage.PLANETA_VIVO -> Color.argb(225, 62, 148, 78)
        Stage.EVOLUCIONADO -> Color.argb(235, 54, 140, 84)
        Stage.MUNDO_COSMICO -> Color.argb(225, 120, 180, 150)
        else -> Color.argb(200, 120, 108, 96)
    }

    fun summary(stage: Stage): String = when (stage) {
        Stage.ASTEROIDE -> "Roca irregular con crateres. Solo absorbe polvo y cristales."
        Stage.PROTOPLANETA -> "Aparecen oceanos, atmosfera y casquetes polares."
        Stage.PLANETA_VIVO -> "Vegetacion, nubes y cordilleras sobre los continentes."
        Stage.EVOLUCIONADO -> "Civilizaciones iluminando la cara nocturna, y lunas en orbita."
        Stage.MUNDO_COSMICO -> "Anillos, satelites y una corona que late."
    }

    private fun mix(a: Int, b: Int, t: Float): Int = Color.rgb(
        (Color.red(a) * (1 - t) + Color.red(b) * t).toInt().coerceIn(0, 255),
        (Color.green(a) * (1 - t) + Color.green(b) * t).toInt().coerceIn(0, 255),
        (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt().coerceIn(0, 255)
    )

    /**
     * Retrato grande del planeta: el que preside el menu principal.
     * Mezcla la etapa (forma y rasgos) con el tipo (color dominante).
     */
    fun portrait(
        canvas: Canvas, x: Float, y: Float, r: Float,
        stage: Stage, type: PlanetType, paint: Paint, stroke: Paint, t: Float
    ) {
        paint.shader = null
        paint.style = Paint.Style.FILL

        val surf = mix(surface(stage), type.tint, if (type == PlanetType.ROCOSO) 0.15f else 0.5f)
        val cor = mix(core(stage), type.tint, 0.35f)

        // Halo
        paint.color = Color.argb(34, Color.red(type.tint), Color.green(type.tint), Color.blue(type.tint))
        canvas.drawCircle(x, y, r * 1.9f, paint)
        paint.color = Color.argb(58, Color.red(type.tint), Color.green(type.tint), Color.blue(type.tint))
        canvas.drawCircle(x, y, r * 1.38f, paint)

        // Anillos del mundo cosmico, por detras
        if (stage == Stage.MUNDO_COSMICO) {
            stroke.shader = null
            stroke.style = Paint.Style.STROKE
            stroke.strokeWidth = max(1.5f, r * 0.07f)
            stroke.color = Color.argb(90, 220, 205, 245)
            canvas.drawArc(x - r * 1.75f, y - r * 0.42f, x + r * 1.75f, y + r * 0.42f, 180f, 180f, false, stroke)
        }

        // Cuerpo
        paint.color = surf
        if (stage == Stage.ASTEROIDE) {
            shape.reset()
            val n = 13
            for (i in 0 until n) {
                val a = i * (6.2832f / n)
                val rr = r * (0.84f + ((i * 53) % 11) * 0.026f)
                val px = x + cos(a) * rr
                val py = y + sin(a) * rr
                if (i == 0) shape.moveTo(px, py) else shape.lineTo(px, py)
            }
            shape.close()
            canvas.drawPath(shape, paint)
        } else {
            canvas.drawCircle(x, y, r, paint)
        }

        canvas.save()
        shape.reset()
        if (stage == Stage.ASTEROIDE) {
            shape.addCircle(x, y, r * 0.99f, android.graphics.Path.Direction.CW)
        } else {
            shape.addCircle(x, y, r, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(shape)

        // Cara iluminada
        paint.color = Color.argb(130, Color.red(cor), Color.green(cor), Color.blue(cor))
        canvas.drawCircle(x - r * 0.3f, y - r * 0.33f, r * 0.72f, paint)

        if (stage == Stage.ASTEROIDE) {
            for (i in 0 until 7) {
                val a = i * 0.9f + 0.4f
                val d = r * (0.2f + (i % 3) * 0.22f)
                val cr = r * (0.11f + (i % 4) * 0.035f)
                paint.color = Color.argb(80, 0, 0, 0)
                canvas.drawCircle(x + cos(a) * d, y + sin(a) * d, cr, paint)
                paint.color = Color.argb(46, 255, 250, 240)
                canvas.drawCircle(x + cos(a) * d - cr * 0.2f, y + sin(a) * d - cr * 0.22f, cr * 0.72f, paint)
            }
        } else {
            paint.color = land(stage)
            val rot = t * 0.25f
            for (i in 0 until 5) {
                val a = rot + i * 1.27f
                val d = r * (0.12f + (i % 3) * 0.24f)
                canvas.drawCircle(x + cos(a) * d, y + sin(a * 0.8f) * d * 0.8f, r * (0.2f + (i % 3) * 0.08f), paint)
            }
            paint.color = Color.argb(205, 236, 245, 255)
            canvas.drawCircle(x, y - r * 1.06f, r * 0.36f, paint)
            canvas.drawCircle(x, y + r * 1.09f, r * 0.30f, paint)
            if (stage.ordinal >= Stage.PLANETA_VIVO.ordinal) {
                paint.color = Color.argb(55, 255, 255, 255)
                for (i in 0 until 3) {
                    val a = t * 0.3f + i * 2.0f
                    canvas.drawCircle(x + cos(a) * r * 0.5f, y + sin(a * 0.7f) * r * 0.4f, r * 0.3f, paint)
                }
            }
            if (stage.ordinal >= Stage.EVOLUCIONADO.ordinal) {
                paint.color = Color.argb(190, 255, 226, 150)
                for (i in 0 until 12) {
                    val a = i * 0.52f
                    val d = r * (0.3f + (i % 4) * 0.16f)
                    val lx = x + cos(a) * d
                    val ly = y + sin(a) * d
                    if (lx - x + (ly - y) < 0.1f * r) continue
                    canvas.drawCircle(lx, ly, max(0.8f, r * 0.025f), paint)
                }
            }
        }

        // Terminador
        paint.color = Color.argb(135, 0, 0, 6)
        canvas.drawCircle(x + r * 0.52f, y + r * 0.5f, r * 1.02f, paint)
        canvas.restore()

        paint.color = Color.argb(60, 255, 255, 255)
        canvas.drawCircle(x - r * 0.36f, y - r * 0.4f, r * 0.24f, paint)

        if (stage == Stage.MUNDO_COSMICO) {
            stroke.strokeWidth = max(1.5f, r * 0.07f)
            stroke.color = Color.argb(170, 230, 215, 250)
            canvas.drawArc(x - r * 1.75f, y - r * 0.42f, x + r * 1.75f, y + r * 0.42f, 0f, 180f, false, stroke)
        }
        if (stage.ordinal >= Stage.EVOLUCIONADO.ordinal) {
            val a = t * 0.5f
            paint.color = Color.rgb(205, 205, 215)
            canvas.drawCircle(x + cos(a) * r * 1.5f, y + sin(a) * r * 0.75f, max(1.5f, r * 0.11f), paint)
        }
        stroke.style = Paint.Style.STROKE
    }

    /** Miniatura para la galeria de aspectos. */
    fun preview(canvas: Canvas, x: Float, y: Float, r: Float, stage: Stage, paint: Paint, locked: Boolean) {
        paint.shader = null
        paint.style = Paint.Style.FILL

        if (stage.ordinal >= Stage.PROTOPLANETA.ordinal) {
            paint.color = Color.argb(46, 120, 190, 255)
            canvas.drawCircle(x, y, r * 1.35f, paint)
        }

        paint.color = if (locked) Color.rgb(54, 56, 70) else surface(stage)
        if (stage == Stage.ASTEROIDE) {
            // Silueta irregular: la etapa asteroide no es una esfera
            shape.reset()
            val n = 11
            for (i in 0 until n) {
                val a = i * (6.2832f / n)
                val rr = r * (0.82f + ((i * 37) % 10) * 0.03f)
                val px = x + cos(a) * rr
                val py = y + sin(a) * rr
                if (i == 0) shape.moveTo(px, py) else shape.lineTo(px, py)
            }
            shape.close()
            canvas.drawPath(shape, paint)
        } else {
            canvas.drawCircle(x, y, r, paint)
        }

        if (!locked) {
            paint.color = Color.argb(150, Color.red(core(stage)), Color.green(core(stage)), Color.blue(core(stage)))
            canvas.drawCircle(x - r * 0.3f, y - r * 0.32f, r * 0.55f, paint)

            if (stage.ordinal >= Stage.PROTOPLANETA.ordinal) {
                paint.color = land(stage)
                canvas.drawCircle(x - r * 0.28f, y + r * 0.1f, r * 0.34f, paint)
                canvas.drawCircle(x + r * 0.3f, y - r * 0.18f, r * 0.26f, paint)
                paint.color = Color.argb(200, 232, 242, 255)
                canvas.drawCircle(x, y - r * 0.92f, r * 0.34f, paint)
            }
            if (stage.ordinal >= Stage.EVOLUCIONADO.ordinal) {
                paint.color = Color.rgb(205, 205, 215)
                canvas.drawCircle(x + r * 1.3f, y + r * 0.4f, max(1.5f, r * 0.16f), paint)
            }
            if (stage == Stage.MUNDO_COSMICO) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = max(1f, r * 0.1f)
                paint.color = Color.argb(190, 220, 200, 240)
                canvas.drawOval(x - r * 1.5f, y - r * 0.34f, x + r * 1.5f, y + r * 0.34f, paint)
                paint.style = Paint.Style.FILL
            }
        }

        paint.color = Color.argb(110, 0, 0, 0)
        canvas.drawCircle(x + r * 0.35f, y + r * 0.38f, r * 0.9f, paint)
    }
}
