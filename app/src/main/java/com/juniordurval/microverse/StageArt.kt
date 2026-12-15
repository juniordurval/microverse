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
