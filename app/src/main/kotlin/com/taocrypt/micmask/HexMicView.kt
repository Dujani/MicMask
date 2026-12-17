package com.taocrypt.micmask

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/**
 * Botón flotante con el MISMO icono del encabezado (corrección Dujani 2026-12-16):
 * micrófono verde neón dentro de contorno hexagonal carmesí, sin fondo morado
 * ni círculo. El estado se indica sin cambiar la forma: en vivo brilla el
 * contorno con halo verde; en silencio el micrófono se tiñe carmesí.
 */
class HexMicView(ctx: Context) : View(ctx) {
    var live: Boolean = false
        set(v) { if (field != v) { field = v; invalidate() } }
    var muted: Boolean = false
        set(v) { if (field != v) { field = v; invalidate() } }
    var busy: Boolean = false
        set(v) { if (field != v) { field = v; invalidate() } }

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeJoin = Paint.Join.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        val cx = w / 2f; val cy = h / 2f
        val r = minOf(w, h) / 2f - w * 0.045f
        val hex = Path()
        for (i in 0..5) {
            val a = (Math.PI / 3 * i - Math.PI / 2).toFloat()
            val x = cx + r * cos(a); val y = cy + r * sin(a)
            if (i == 0) hex.moveTo(x, y) else hex.lineTo(x, y)
        }
        hex.close()
        // Fondo grafito translúcido dentro del hexágono (como la cabecera, sin fondo alrededor)
        fill.color = 0xE60B0B0D.toInt()
        c.drawPath(hex, fill)
        // Halo: verde en vivo, carmesí suave en reposo
        stroke.color = if (live || busy) 0x5500FF9D else 0x47FF1F4D
        stroke.strokeWidth = w * 0.11f
        c.drawPath(hex, stroke)
        // Contorno carmesí neón
        stroke.color = 0xFFFF1F4D.toInt()
        stroke.strokeWidth = w * 0.038f
        c.drawPath(hex, stroke)
        // Micrófono verde neón (cápsula + arco + pie), mismo símbolo del encabezado
        val mic = if (muted) 0xFFFF1F4D.toInt() else 0xFF00FF9D.toInt()
        fill.color = mic
        val mw = w * 0.17f; val mh = h * 0.34f
        c.drawRoundRect(RectF(cx - mw / 2, cy - mh * 0.72f, cx + mw / 2, cy + mh * 0.28f), mw / 2, mw / 2, fill)
        line.color = mic
        line.strokeWidth = w * 0.045f
        val arcR = w * 0.20f
        c.drawArc(RectF(cx - arcR, cy - arcR * 0.55f, cx + arcR, cy + arcR * 1.15f), 15f, 150f, false, line)
        c.drawLine(cx, cy + arcR * 1.02f, cx, cy + h * 0.30f, line)
        c.drawLine(cx - w * 0.11f, cy + h * 0.30f, cx + w * 0.11f, cy + h * 0.30f, line)
    }
}
