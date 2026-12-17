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

    private val bmp = BitmapFactory.decodeResource(resources, R.drawable.float_logo)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat(); val h = height.toFloat()
        if (live || busy || muted) {
            halo.color = if (muted) 0x66FF1F4D else 0x6600FF9D
            halo.strokeWidth = w * 0.06f
            c.drawCircle(w / 2f, h / 2f, minOf(w, h) / 2f - halo.strokeWidth, halo)
        }
        bmp?.let { c.drawBitmap(it, null, RectF(0f, 0f, w, h), paint) }
    }
}
