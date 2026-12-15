package com.juniordurval.microverse

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import kotlin.math.cos
import kotlin.math.sin

/**
 * Simbolos de los cuatro recursos. Se dibujan igual en el universo y en el HUD
 * para que el jugador asocie forma y significado sin leer nada:
 * gota = agua, rayo = energia, brote = vida, gema = cristal.
 */
object Icons {

    private val path = Path()

    fun draw(canvas: Canvas, kind: Kind, x: Float, y: Float, r: Float, paint: Paint, color: Int) {
        when (kind) {
            Kind.WATER -> drop(canvas, x, y, r, paint, color)
            Kind.ENERGY -> bolt(canvas, x, y, r, paint, color)
            Kind.LIFE -> sprout(canvas, x, y, r, paint, color)
            Kind.CRYSTAL -> gem(canvas, x, y, r, paint, color)
            else -> {
                paint.color = color
                canvas.drawCircle(x, y, r, paint)
            }
        }
    }

    /** Gota de agua: circulo abajo, punta arriba. */
    fun drop(canvas: Canvas, x: Float, y: Float, r: Float, paint: Paint, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        path.reset()
        path.moveTo(x, y - r * 1.25f)
        path.cubicTo(x + r * 0.95f, y - r * 0.1f, x + r * 0.85f, y + r * 0.95f, x, y + r * 0.95f)
        path.cubicTo(x - r * 0.85f, y + r * 0.95f, x - r * 0.95f, y - r * 0.1f, x, y - r * 1.25f)
        path.close()
        canvas.drawPath(path, paint)
        paint.color = Color.argb(150, 255, 255, 255)
        canvas.drawCircle(x - r * 0.28f, y + r * 0.22f, r * 0.22f, paint)
    }

    /** Rayo de energia. */
    fun bolt(canvas: Canvas, x: Float, y: Float, r: Float, paint: Paint, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        path.reset()
        path.moveTo(x + r * 0.30f, y - r * 1.15f)
        path.lineTo(x - r * 0.75f, y + r * 0.12f)
        path.lineTo(x - r * 0.08f, y + r * 0.12f)
        path.lineTo(x - r * 0.32f, y + r * 1.15f)
        path.lineTo(x + r * 0.78f, y - r * 0.18f)
        path.lineTo(x + r * 0.06f, y - r * 0.18f)
        path.close()
        canvas.drawPath(path, paint)
    }

    /** Brote: tallo y dos hojas. */
    fun sprout(canvas: Canvas, x: Float, y: Float, r: Float, paint: Paint, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        path.reset()
        path.moveTo(x, y + r * 1.05f)
        path.cubicTo(x - r * 0.12f, y + r * 0.2f, x - r * 0.1f, y - r * 0.3f, x, y - r * 1.0f)
        path.cubicTo(x + r * 0.1f, y - r * 0.3f, x + r * 0.12f, y + r * 0.2f, x, y + r * 1.05f)
        path.close()
        canvas.drawPath(path, paint)
        // Hoja izquierda
        path.reset()
        path.moveTo(x - r * 0.05f, y - r * 0.05f)
        path.cubicTo(x - r * 1.15f, y - r * 0.5f, x - r * 0.95f, y + r * 0.55f, x - r * 0.05f, y + r * 0.3f)
        path.close()
        canvas.drawPath(path, paint)
        // Hoja derecha
        path.reset()
        path.moveTo(x + r * 0.05f, y - r * 0.45f)
        path.cubicTo(x + r * 1.1f, y - r * 0.85f, x + r * 0.95f, y + r * 0.2f, x + r * 0.05f, y - r * 0.08f)
        path.close()
        canvas.drawPath(path, paint)
    }

    /** Gema tallada con facetas. */
    fun gem(canvas: Canvas, x: Float, y: Float, r: Float, paint: Paint, color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
        path.reset()
        for (i in 0 until 6) {
            val a = -1.5708f + i * 1.0472f
            val rr = if (i % 2 == 0) r * 1.1f else r * 0.88f
            val px = x + cos(a) * rr
            val py = y + sin(a) * rr * 1.08f
            if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        }
        path.close()
        canvas.drawPath(path, paint)
        // Facetas
        paint.color = Color.argb(110, 255, 255, 255)
        path.reset()
        path.moveTo(x, y - r * 1.1f)
        path.lineTo(x - r * 0.52f, y + r * 0.1f)
        path.lineTo(x, y + r * 0.42f)
        path.close()
        canvas.drawPath(path, paint)
        paint.color = Color.argb(70, 0, 0, 0)
        path.reset()
        path.moveTo(x, y - r * 1.1f)
        path.lineTo(x + r * 0.52f, y + r * 0.1f)
        path.lineTo(x, y + r * 0.42f)
        path.close()
        canvas.drawPath(path, paint)
    }

    fun colorFor(kind: Kind): Int = when (kind) {
        Kind.WATER -> Palette.WATER
        Kind.ENERGY -> Palette.ENERGY
        Kind.LIFE -> Palette.LIFE
        Kind.CRYSTAL -> Palette.CRYSTAL
        else -> Palette.DUST
    }
}
