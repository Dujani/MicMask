package com.taocrypt.micmask

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

/** Botón flotante con el icono elegido (M ecualizador), sin fondo ni blanco. */
class HexMicView(ctx: Context) : View(ctx) {
    var live: Boolean = false
        set(v) { if (field != v) { field = v; invalidate() } }
    var muted: Boolean = false
        set(v) { if (field != v) { field = v; invalidate() } }
    var busy: Boolean = false
        set(v) { if (field != v) { field = v; invalidate() } }

    private val pers = runCatching {
        com.taocrypt.micmask.ui2.personalizationAndroid(context, com.taocrypt.micmask.ui2.PersSection.FLOATING)
    }.getOrNull()
    private val bmp = BitmapFactory.decodeResource(resources, R.drawable.float_logo)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        if (live || busy || muted) {
            // No. 28: halo con el resplandor y la forma de héroe del diseño.
            halo.color = if (muted) 0x66FF1F4D else (pers?.glow ?: 0x6600FF9D)
            halo.strokeWidth = w * 0.06f * ((pers?.config?.borderScale ?: 100) / 100f)
            val r = minOf(w, h) / 2f - halo.strokeWidth
            when (pers?.config?.shape) {
                1, 2, 3 -> {
                    val corner = r * ((pers.config.roundness / 100f) * if (pers.config.shape == 1) 0.15f else 0.6f)
                    c.drawRoundRect(w / 2f - r, h / 2f - r, w / 2f + r, h / 2f + r, corner, corner, halo)
                }
                else -> {
                    val sides = when (pers?.heroShape) {
                        com.taocrypt.micmask.ui2.DesignIconShape.HEXAGON -> 6
                        com.taocrypt.micmask.ui2.DesignIconShape.OCTAGON -> 8
                        com.taocrypt.micmask.ui2.DesignIconShape.PENTAGON -> 5
                        com.taocrypt.micmask.ui2.DesignIconShape.DIAMOND -> 4
                        com.taocrypt.micmask.ui2.DesignIconShape.SQUARE -> 4
                        else -> 0
                    }
                    if (sides == 0) c.drawCircle(w / 2f, h / 2f, r, halo)
                    else {
                        val path = android.graphics.Path()
                        for (i in 0 until sides) {
                            val a = (2 * Math.PI / sides * i - Math.PI / 2).toFloat()
                            val x = w / 2f + r * kotlin.math.cos(a)
                            val y = h / 2f + r * kotlin.math.sin(a)
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                        path.close(); c.drawPath(path, halo)
                    }
                }
            }
        }
        bmp?.let { c.drawBitmap(it, null, RectF(0f, 0f, w, h), paint) }
    }
}
