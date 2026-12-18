package com.taocrypt.micmask.ui2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * No. 28: fondo completo de cada diseño dibujado con código modular
 * (nunca una captura de fondo): degradado diagonal fondo → fondo final,
 * resplandor radial del acento principal arriba y del secundario abajo,
 * y el patrón de la imagen (rejilla hexagonal, circuito, diagonal, olas,
 * puntos, franjas de seguridad o carbono) a baja opacidad para no tapar
 * ni competir con el texto. Se aplica en la raíz de la app (todas las
 * pantallas y subpáginas), y la misma geometría alimenta la vista previa
 * numerada de Apariencia → Diseños.
 */

@Composable
internal fun DesignBackdrop(modifier: Modifier = Modifier) {
    val pal = CurrentDesign.palette
    val c = persColors()
    Canvas(modifier.fillMaxSize()) { drawDesignBackdrop(pal, c) }
}

/** Fondo dentro de una caja ya dimensionada (raíz de la app). */
@Composable
internal fun DesignBackdropBox(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        DesignBackdrop(Modifier.fillMaxSize())
        content()
    }
}

internal fun DrawScope.drawDesignBackdrop(pal: DesignPalette, c: PersColors) {
    // Degradado diagonal medido: esquina superior = bg, inferior = bgEnd.
    drawRect(Brush.linearGradient(
        listOf(c.bg, c.bgEnd), start = Offset(0f, 0f), end = Offset(size.width, size.height)))
    // No. 40: ningún diseño con fondo plano, tampoco el 0.
    val glow = futuristicGlow(pal)
    // Luz principal arriba (héroe de la imagen) y secundaria abajo.
    drawRect(Brush.radialGradient(
        listOf(c.accent.copy(alpha = glow * 0.55f), Color.Transparent),
        center = Offset(size.width * 0.5f, size.height * 0.10f),
        radius = size.width * 0.95f))
    drawRect(Brush.radialGradient(
        listOf(c.glow.copy(alpha = glow * 0.40f), Color.Transparent),
        center = Offset(size.width * 0.85f, size.height * 0.92f),
        radius = size.width * 0.85f))
    // No. 34 Ejemplo .screen: resplandor radial inferior centrado y
    // superior derecho, a las alfas del ejemplo, con el acento del diseño.
    drawRect(Brush.radialGradient(
        listOf(c.accent.copy(alpha = EjemploTokens.SCREEN_GLOW_BOTTOM_ALPHA), Color.Transparent),
        center = Offset(size.width * 0.5f, size.height),
        radius = size.width * 1.2f))
    drawRect(Brush.radialGradient(
        listOf(c.glow.copy(alpha = EjemploTokens.SCREEN_GLOW_TOP_ALPHA), Color.Transparent),
        center = Offset(size.width, 0f),
        radius = size.width * 0.8f))
    val line = c.contour.copy(alpha = if (c.light) 0.16f else 0.22f)
    val line2 = c.glow.copy(alpha = if (c.light) 0.14f else 0.20f)
    when (pal.pattern) {
        DesignPattern.NONE -> Unit
        DesignPattern.HEX_GRID -> drawHexGrid(line, cell = size.width / 7f)
        DesignPattern.CIRCUIT -> drawCircuit(line, line2)
        DesignPattern.DIAGONAL -> drawDiagonal(line, gap = size.width / 9f, slope = 0.55f)
        DesignPattern.WAVES -> drawWaves(line, line2)
        DesignPattern.DOTS -> drawDots(line, gap = size.width / 11f)
        DesignPattern.HAZARD -> drawHazard(line, c.accent.copy(alpha = 0.16f))
        DesignPattern.CARBON -> {
            drawDiagonal(line, gap = size.width / 16f, slope = 1f)
            drawDiagonal(line2, gap = size.width / 16f, slope = -1f)
        }
    }
    // No. 40 profundidad: capas de hexágonos grandes con glow, haces de
    // luz diagonales, partículas y rejilla hexagonal fina sobre el patrón.
    drawHexGrid(c.glow.copy(alpha = if (c.light) 0.05f else 0.07f), cell = size.width / 4.2f)
    for ((cx, cy, rr, col) in listOf(
        listOf(0.88f, 0.08f, 0.34f, 0f), listOf(0.06f, 0.62f, 0.26f, 1f),
        listOf(0.78f, 0.88f, 0.42f, 0f))) {
        val center = Offset(size.width * cx, size.height * cy)
        val path = designOutlinePath(DesignIconShape.HEXAGON, center, size.width * rr)
        val base = if (col == 0f) c.accent else c.glow
        drawPath(path, base.copy(alpha = glow * 0.20f), style = Stroke(width = size.width * 0.045f))
        drawPath(path, base.copy(alpha = glow * 0.55f), style = Stroke(width = 2.4f))
        val inner = designOutlinePath(DesignIconShape.HEXAGON, center, size.width * rr * 0.82f)
        drawPath(inner, c.glow.copy(alpha = glow * 0.35f), style = Stroke(width = 1.6f))
    }
    for (i in 0..2) {
        val x0 = size.width * (0.08f + i * 0.34f)
        val beam = Path().apply {
            moveTo(x0, size.height); lineTo(x0 + size.width * 0.42f, 0f)
            lineTo(x0 + size.width * 0.55f, 0f); lineTo(x0 + size.width * 0.13f, size.height); close()
        }
        drawPath(beam, Brush.linearGradient(
            listOf(Color.Transparent,
                (if (i % 2 == 0) c.accent else c.glow).copy(alpha = glow * 0.13f),
                Color.Transparent),
            start = Offset(x0, size.height), end = Offset(x0 + size.width * 0.5f, 0f)))
    }
    var seed = 1234567
    fun rnd(): Float { seed = (seed * 1103515245 + 12345) and 0x7fffffff; return seed / 2147483647f }
    repeat(90) {
        val px = rnd() * size.width; val py = rnd() * size.height
        drawCircle((if (it % 3 == 0) c.accent else c.glow).copy(alpha = 0.10f + rnd() * 0.30f),
            radius = 1.2f + rnd() * 2.6f, center = Offset(px, py))
    }
    // No. 42 OMEGA 300: suelo en perspectiva 2.5D y horizonte de luz en
    // los diseños 01–30 (sin motor 3D: las referencias son interfaces
    // 2D/2.5D, sin objetos/cámara 3D reales). El diseño 0 no cambia.
    if (pal.number > 0) {
        val horizon = size.height * 0.78f
        val floor = c.glow.copy(alpha = if (c.light) 0.10f else 0.16f)
        drawLine(floor, Offset(0f, horizon), Offset(size.width, horizon), strokeWidth = 1.6f)
        for (i in -6..6) {
            drawLine(floor, Offset(size.width / 2f + i * size.width * 0.035f, horizon),
                Offset(size.width / 2f + i * size.width * 0.22f, size.height), strokeWidth = 1.1f)
        }
        for (i in 1..5) {
            val y = horizon + (size.height - horizon) * (i * i) / 25f
            drawLine(floor.copy(alpha = floor.alpha * (1f - i * 0.11f)),
                Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        }
        drawRect(Brush.radialGradient(
            listOf(c.accent.copy(alpha = glow * 0.28f), Color.Transparent),
            center = Offset(size.width / 2f, horizon), radius = size.width * 0.72f))
    }
    // Viñeta suave: oscurece bordes en oscuros, aclara en claros.
    drawRect(Brush.radialGradient(
        listOf(Color.Transparent, (if (c.light) Color.White else Color.Black).copy(alpha = 0.30f)),
        center = Offset(size.width / 2f, size.height / 2f),
        radius = size.maxDimension * 0.75f))
}

private fun DrawScope.drawHexGrid(color: Color, cell: Float) {
    val r = cell / 2f
    val dx = r * 1.732f
    val dy = r * 1.5f
    var row = 0
    var y = -r
    while (y < size.height + r) {
        var x = if (row % 2 == 0) -r else -r + dx / 2f
        while (x < size.width + r) {
            val path = Path()
            for (i in 0 until 6) {
                val a = (PI / 3 * i - PI / 2).toFloat()
                val px = x + r * cos(a); val py = y + r * sin(a)
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            drawPath(path, color, style = Stroke(width = 1.2f))
            x += dx
        }
        y += dy; row++
    }
}

private fun DrawScope.drawCircuit(color: Color, node: Color) {
    val stepX = size.width / 6f
    val stepY = size.height / 12f
    for (i in 0..6) {
        val x = i * stepX
        drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        for (j in 0..12) {
            val y = j * stepY
            if ((i + j) % 3 == 0) {
                drawLine(color, Offset(x, y), Offset(x + stepX, y), strokeWidth = 1f)
                drawCircle(node, radius = 3.2f, center = Offset(x, y))
            }
        }
    }
}

private fun DrawScope.drawDiagonal(color: Color, gap: Float, slope: Float) {
    var x = -size.height
    while (x < size.width + size.height) {
        drawLine(color, Offset(x, size.height), Offset(x + size.height * slope, 0f), strokeWidth = 1.4f)
        x += gap
    }
}

private fun DrawScope.drawWaves(color: Color, color2: Color) {
    for (k in 0 until 5) {
        val baseY = size.height * (0.16f + k * 0.18f)
        val amp = size.height * 0.028f
        val path = Path()
        var x = 0f
        while (x <= size.width) {
            val y = baseY + amp * sin((x / size.width * 4 * PI + k).toFloat())
            if (x == 0f) path.moveTo(x, y) else path.lineTo(x, y)
            x += size.width / 48f
        }
        drawPath(path, if (k % 2 == 0) color else color2, style = Stroke(width = 1.6f))
    }
}

private fun DrawScope.drawDots(color: Color, gap: Float) {
    var y = gap / 2f
    var row = 0
    while (y < size.height) {
        var x = gap / 2f + if (row % 2 == 0) 0f else gap / 2f
        while (x < size.width) {
            drawCircle(color, radius = 2.4f, center = Offset(x, y))
            x += gap
        }
        y += gap; row++
    }
}

private fun DrawScope.drawHazard(color: Color, accent: Color) {
    // Franjas diagonales de seguridad solo en bandas superior e inferior,
    // como en las imágenes táctica e industrial; el centro queda limpio.
    val band = size.height * 0.055f
    val w = size.width / 14f
    for (top in listOf(true, false)) {
        val y0 = if (top) 0f else size.height - band
        var x = -band
        var i = 0
        while (x < size.width + band) {
            val path = Path().apply {
                moveTo(x, y0 + band); lineTo(x + w, y0 + band)
                lineTo(x + w + band, y0); lineTo(x + band, y0); close()
            }
            drawPath(path, if (i % 2 == 0) accent else color)
            x += w * 2f; i++
        }
    }
    drawDiagonal(color, gap = size.width / 12f, slope = 0.4f)
}

/** Barras de onda del héroe (micrófono) con alturas fijas simétricas. */
internal val DesignWaveBars = listOf(
    0.22f, 0.38f, 0.55f, 0.78f, 0.95f, 0.62f, 1.0f, 0.62f, 0.95f, 0.78f, 0.55f, 0.38f, 0.22f,
)

internal fun DrawScope.drawWaveBars(center: Offset, width: Float, height: Float, color: Color) {
    val n = DesignWaveBars.size
    val bw = width / (n * 1.7f)
    val gap = (width - bw * n) / (n - 1).coerceAtLeast(1)
    DesignWaveBars.forEachIndexed { i, f ->
        val x = center.x - width / 2f + i * (bw + gap)
        val h = height * f
        drawLine(color, Offset(x + bw / 2f, center.y - h / 2f),
            Offset(x + bw / 2f, center.y + h / 2f), strokeWidth = bw)
    }
}

/**
 * Vista previa modular de un diseño para Apariencia → Diseños: miniatura
 * de la interfaz construida con la geometría real del diseño (fondo y
 * patrón, héroe con onda, fila de iconos con su contorno y botón principal
 * con su forma), no una captura. [pal] puede no ser el diseño aplicado.
 */
@Composable
internal fun DesignPreviewThumbnail(pal: DesignPalette, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val c = PersColors(
            bg = pal.bg, bgEnd = pal.bgEnd, card = pal.card, surface = pal.card,
            text = pal.text, muted = pal.muted, accent = pal.primary,
            accentDark = pal.primaryDark, icon = pal.secondary, contour = pal.primary,
            glow = pal.glow, buttonBg = Color.Transparent, buttonText = pal.text,
            light = pal.light,
        )
        drawDesignBackdrop(pal, c)
        val w = size.width; val h = size.height
        val pad = w * 0.09f
        // Cabecera: punto de marca + líneas de título.
        drawCircle(pal.secondary, radius = w * 0.055f, center = Offset(pad + w * 0.055f, h * 0.09f))
        drawLine(pal.text, Offset(pad + w * 0.17f, h * 0.075f), Offset(w * 0.72f, h * 0.075f), strokeWidth = h * 0.022f)
        drawLine(pal.primary, Offset(pad + w * 0.17f, h * 0.115f), Offset(w * 0.52f, h * 0.115f), strokeWidth = h * 0.016f)
        // Héroe con la forma del diseño y onda dentro.
        val heroC = Offset(w / 2f, h * 0.34f)
        val heroR = min(w, h) * 0.21f
        val heroPath = designOutlinePath(pal.hero, heroC, heroR)
        drawPath(heroPath, pal.tokens.shadow, style = Stroke(width = h * 0.035f))
        drawPath(heroPath, pal.primary, style = Stroke(width = h * 0.014f))
        drawWaveBars(heroC, w * 0.52f, h * 0.13f, pal.secondary)
        // Tarjeta con fila de iconos (contorno del diseño).
        val cardTop = h * 0.55f; val cardH = h * 0.20f
        drawRoundRect(Brush.linearGradient(listOf(
            androidx.compose.ui.graphics.lerp(pal.card, Color.White, 0.22f), pal.card,
            androidx.compose.ui.graphics.lerp(pal.bgEnd, pal.primaryDark, 0.45f))),
            topLeft = Offset(pad, cardTop),
            size = androidx.compose.ui.geometry.Size(w - pad * 2, cardH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.06f))
        drawRoundRect(pal.tokens.border.copy(alpha = 0.65f), topLeft = Offset(pad, cardTop),
            size = androidx.compose.ui.geometry.Size(w - pad * 2, cardH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.06f),
            style = Stroke(width = h * 0.008f))
        for (i in 0 until 4) {
            val cx = pad + (w - pad * 2) * (0.14f + i * 0.24f)
            val p = designOutlinePath(pal.structure.iconShape, Offset(cx, cardTop + cardH * 0.42f), w * 0.075f)
            drawPath(p, if (i == 0) pal.secondary else pal.primary, style = Stroke(width = h * 0.010f))
            drawLine(pal.muted, Offset(cx - w * 0.05f, cardTop + cardH * 0.78f),
                Offset(cx + w * 0.05f, cardTop + cardH * 0.78f), strokeWidth = h * 0.012f)
        }
        // Botón principal con la forma CTA del diseño y degradado acento→secundario.
        val ctaTop = h * 0.81f; val ctaH = h * 0.11f
        val ctaPath = designCtaPath(pal.cta, pad, ctaTop, w - pad * 2, ctaH)
        drawPath(ctaPath, Brush.linearGradient(listOf(androidx.compose.ui.graphics.lerp(pal.primary, Color.White, 0.3f), pal.primary, pal.secondary)))
        drawLine(pal.text.copy(alpha = 0.9f), Offset(w * 0.36f, ctaTop + ctaH / 2f),
            Offset(w * 0.64f, ctaTop + ctaH / 2f), strokeWidth = h * 0.020f)
    }
}

/** Contorno de icono/héroe centrado en [center] con radio [r]. */
internal fun designOutlinePath(shape: DesignIconShape, center: Offset, r: Float): Path {
    val p = Path()
    fun polygon(n: Int, rotDeg: Float = 0f, radius: Float = r) {
        for (i in 0 until n) {
            val a = (2 * PI / n * i - PI / 2 + rotDeg * PI / 180).toFloat()
            val x = center.x + radius * cos(a); val y = center.y + radius * sin(a)
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }
    when (shape) {
        DesignIconShape.HEXAGON -> polygon(6)
        DesignIconShape.OCTAGON -> polygon(8, 22.5f)
        DesignIconShape.PENTAGON -> polygon(5)
        DesignIconShape.DIAMOND -> polygon(4)
        DesignIconShape.TRIANGLE -> polygon(3)
        DesignIconShape.CIRCLE -> p.addOval(androidx.compose.ui.geometry.Rect(
            center.x - r, center.y - r, center.x + r, center.y + r))
        DesignIconShape.SQUARE -> {
            val hh = r * 0.88f
            p.addRect(androidx.compose.ui.geometry.Rect(center.x - hh, center.y - hh, center.x + hh, center.y + hh))
        }
        DesignIconShape.ROUNDED_SQUARE -> {
            val hh = r * 0.88f
            p.addRoundRect(androidx.compose.ui.geometry.RoundRect(
                androidx.compose.ui.geometry.Rect(center.x - hh, center.y - hh, center.x + hh, center.y + hh),
                androidx.compose.ui.geometry.CornerRadius(r * 0.38f)))
        }
        DesignIconShape.ARCH -> {
            p.moveTo(center.x - r, center.y + r)
            p.lineTo(center.x - r, center.y)
            p.arcTo(androidx.compose.ui.geometry.Rect(center.x - r, center.y - r, center.x + r, center.y + r), 180f, 180f, false)
            p.lineTo(center.x + r, center.y + r)
            p.close()
        }
        DesignIconShape.SHIELD -> {
            p.moveTo(center.x - r * 0.85f, center.y - r * 0.9f)
            p.cubicTo(center.x - r * 0.3f, center.y - r * 0.62f, center.x + r * 0.3f, center.y - r * 0.62f,
                center.x + r * 0.85f, center.y - r * 0.9f)
            p.cubicTo(center.x + r * 0.88f, center.y - r * 0.1f, center.x + r * 0.55f, center.y + r * 0.55f,
                center.x, center.y + r)
            p.cubicTo(center.x - r * 0.55f, center.y + r * 0.55f, center.x - r * 0.88f, center.y - r * 0.1f,
                center.x - r * 0.85f, center.y - r * 0.9f)
            p.close()
        }
        DesignIconShape.DROP -> {
            p.moveTo(center.x, center.y - r)
            p.cubicTo(center.x + r * 0.75f, center.y - r * 0.1f, center.x + r * 0.85f, center.y + r * 0.35f,
                center.x + r * 0.55f, center.y + r * 0.72f)
            p.cubicTo(center.x + r * 0.3f, center.y + r, center.x - r * 0.3f, center.y + r,
                center.x - r * 0.55f, center.y + r * 0.72f)
            p.cubicTo(center.x - r * 0.85f, center.y + r * 0.35f, center.x - r * 0.75f, center.y - r * 0.1f,
                center.x, center.y - r)
            p.close()
        }
        DesignIconShape.STAR -> {
            for (i in 0 until 10) {
                val rad = if (i % 2 == 0) r else r * 0.48f
                val a = (PI / 5 * i - PI / 2).toFloat()
                val x = center.x + rad * cos(a); val y = center.y + rad * sin(a)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
        }
    }
    return p
}

/** Silueta del botón principal según la forma CTA del diseño. */
internal fun designCtaPath(cta: DesignCta, x: Float, y: Float, w: Float, h: Float): Path {
    val p = Path()
    when (cta) {
        DesignCta.ANGLED -> { // cheurón: puntas laterales como en las imágenes
            val cut = h * 0.55f
            p.moveTo(x + cut, y); p.lineTo(x + w - cut, y); p.lineTo(x + w, y + h / 2f)
            p.lineTo(x + w - cut, y + h); p.lineTo(x + cut, y + h); p.lineTo(x, y + h / 2f); p.close()
        }
        DesignCta.HEX -> {
            val cut = h * 0.42f
            p.moveTo(x + cut, y); p.lineTo(x + w - cut, y); p.lineTo(x + w, y + h / 2f)
            p.lineTo(x + w - cut, y + h); p.lineTo(x + cut, y + h); p.lineTo(x, y + h / 2f); p.close()
        }
        DesignCta.PILL -> p.addRoundRect(androidx.compose.ui.geometry.RoundRect(
            androidx.compose.ui.geometry.Rect(x, y, x + w, y + h),
            androidx.compose.ui.geometry.CornerRadius(h / 2f)))
        DesignCta.ROUND -> p.addRoundRect(androidx.compose.ui.geometry.RoundRect(
            androidx.compose.ui.geometry.Rect(x, y, x + w, y + h),
            androidx.compose.ui.geometry.CornerRadius(h * 0.28f)))
        DesignCta.SHARP -> p.addRect(androidx.compose.ui.geometry.Rect(x, y, x + w, y + h))
    }
    return p
}
