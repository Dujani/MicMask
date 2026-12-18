package com.taocrypt.micmask.ui2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * No. 40: material futurista realista 300 % para los diseños 0–30, sin
 * simplificar y sin excepción. Sustituye el relleno liso/plano por:
 *  1. textura real de cristal/metal (micro-hexágonos + vetas de metal
 *     cepillado + reflejos diagonales de cristal),
 *  2. gradientes multicapa (luz arriba, cuerpo, profundidad abajo y
 *     brillo de borde acento→resplandor),
 *  3. relieve fuerte (sombra profunda de acento, bisel con luz superior
 *     y sombra inferior, glow acumulado en el contorno).
 * Todo dibujado con código modular sobre los colores medidos de cada
 * diseño y los de Personalización: ninguna captura se usa de fondo y
 * las funciones/datos reales no cambian.
 */

/** Intensidad de glow efectiva: ningún diseño queda plano ni apagado. */
internal fun futuristicGlow(pal: DesignPalette): Float =
    if (pal.light) maxOf(pal.glowAlpha, 0.30f) else maxOf(pal.glowAlpha, 0.48f)

/** Reflejo de cristal según material: cristal/metal brillan más. */
private fun sheenAlpha(pal: DesignPalette): Float =
    omegaMaterialProfile(pal.material).sheenAlpha

/**
 * Gradiente multicapa de superficie: luz superior (blanco/acento),
 * cuerpo de tarjeta, tinte acento oscuro y profundidad inferior.
 * Respeta la transparencia de tarjeta de Personalización.
 */
@Composable
internal fun futuristicSurfaceBrush(selected: Boolean = false): Brush {
    val cfg = persConfig(); val c = persColors(); val pal = CurrentDesign.palette
    val a = cfg.cardAlpha / 100f
    val top = lerp(c.card, if (c.light) Color.White else c.accent, if (selected) 0.34f else 0.20f)
    val mid = lerp(c.card, c.accentDark, if (c.light) 0.10f else 0.30f)
    val deep = lerp(c.bgEnd, c.accentDark, if (selected) 0.55f else 0.38f)
    return Brush.linearGradient(
        0f to top.copy(alpha = a),
        0.32f to c.card.copy(alpha = a),
        0.68f to mid.copy(alpha = a),
        1f to deep.copy(alpha = a * if (c.light) 0.82f else 0.94f),
        start = Offset(0f, 0f), end = Offset(600f, 900f),
    )
}

/** Gradiente de borde con brillo: resplandor arriba, acento abajo. */
@Composable
internal fun futuristicBorderBrush(selected: Boolean = false): Brush {
    val c = persColors(); val pal = CurrentDesign.palette
    val glow = futuristicGlow(pal)
    return Brush.verticalGradient(listOf(
        c.glow.copy(alpha = if (selected) 1f else 0.45f + glow * 0.7f),
        c.contour.copy(alpha = 0.55f + glow * 0.45f),
        c.accent.copy(alpha = if (selected) 1f else 0.50f + glow * 0.6f),
    ))
}

/**
 * Textura + reflejos + bisel dibujados dentro de la forma ya recortada:
 * micro-hexágonos, vetas horizontales de metal, dos bandas de reflejo
 * diagonal de cristal, luz cenital, profundidad inferior y bisel
 * (línea de luz arriba/izquierda, sombra abajo/derecha).
 */
internal fun DrawScope.drawFuturisticTexture(c: PersColors, pal: DesignPalette, selected: Boolean = false) {
    val w = size.width; val h = size.height
    if (w <= 0f || h <= 0f) return
    val glow = futuristicGlow(pal) * omegaMaterialProfile(pal.material).glowBoost
    val profile = omegaMaterialProfile(pal.material)
    // Micro-hexágonos de cristal.
    val hexLine = c.glow.copy(alpha = (if (c.light) 0.07f else 0.10f + glow * 0.08f) * profile.textureAlpha)
    // No. 40 rendimiento: hexágonos algo mayores y textura cacheada en
    // bitmap (abajo) para que el material no cause ANR al iniciar; el
    // aspecto cristal/metal se conserva.
    val r = min(w, h).coerceIn(34f, 92f) / 2.4f * profile.hexScale
    val dx = r * 1.732f; val dy = r * 1.5f
    var row = 0; var y = -r
    while (y < h + r) {
        var x = if (row % 2 == 0) -r else -r + dx / 2f
        while (x < w + r) {
            val p = Path()
            for (i in 0 until 6) {
                val ang = (PI / 3 * i - PI / 2).toFloat()
                val px = x + r * cos(ang); val py = y + r * sin(ang)
                if (i == 0) p.moveTo(px, py) else p.lineTo(px, py)
            }
            p.close()
            drawPath(p, hexLine, style = Stroke(width = 1f))
            x += dx
        }
        y += dy; row++
    }
    // Vetas de metal cepillado.
    val vein = (if (c.light) Color.White else c.glow).copy(alpha = 0.06f * profile.textureAlpha)
    var vy = 3f
    while (vy < h) { drawLine(vein, Offset(0f, vy), Offset(w, vy), strokeWidth = 1f); vy += 13f }
    // Reflejos diagonales de cristal (banda ancha + filo brillante).
    val sheen = sheenAlpha(pal) * if (selected) 1.35f else 1f
    val band = Path().apply {
        moveTo(-w * 0.25f, h); lineTo(w * 0.30f, 0f); lineTo(w * 0.62f, 0f); lineTo(w * 0.07f, h); close()
    }
    drawPath(band, Brush.linearGradient(
        listOf(Color.Transparent, Color.White.copy(alpha = sheen), Color.Transparent),
        start = Offset(0f, h), end = Offset(w * 0.6f, 0f)))
    val filo = Path().apply {
        moveTo(w * 0.62f, h); lineTo(w * 1.02f, 0f); lineTo(w * 1.10f, 0f); lineTo(w * 0.70f, h); close()
    }
    drawPath(filo, c.glow.copy(alpha = sheen * 0.55f))
    // Luz cenital y profundidad inferior.
    drawRect(Brush.verticalGradient(listOf(
        Color.White.copy(alpha = if (c.light) 0.38f else 0.16f),
        Color.Transparent, Color.Transparent,
        Color.Black.copy(alpha = if (c.light) 0.10f else 0.34f))))
    // Resplandor interior de acento en la esquina superior.
    drawRect(Brush.radialGradient(
        listOf(c.accent.copy(alpha = glow * if (selected) 0.34f else 0.20f), Color.Transparent),
        center = Offset(w * 0.12f, 0f), radius = w * 0.85f))
    drawRect(Brush.radialGradient(
        listOf(c.glow.copy(alpha = glow * 0.16f), Color.Transparent),
        center = Offset(w * 0.95f, h), radius = w * 0.75f))
    // Bisel: luz arriba/izquierda, sombra abajo/derecha.
    val inset = 2.2f
    drawLine(Color.White.copy(alpha = profile.bevelAlpha * if (c.light) 1.25f else 1f),
        Offset(inset, inset), Offset(w - inset, inset), strokeWidth = 2.2f)
    drawLine(Color.White.copy(alpha = profile.bevelAlpha * 0.62f),
        Offset(inset, inset), Offset(inset, h - inset), strokeWidth = 2.2f)
    drawLine(Color.Black.copy(alpha = if (c.light) 0.18f else 0.55f),
        Offset(inset, h - inset), Offset(w - inset, h - inset), strokeWidth = 2.6f)
    drawLine(Color.Black.copy(alpha = if (c.light) 0.12f else 0.40f),
        Offset(w - inset, inset), Offset(w - inset, h - inset), strokeWidth = 2.6f)
}

/**
 * Textura cacheada: se renderiza una vez por tamaño/colores a un bitmap
 * y luego solo se pinta la imagen. Sin esto, redibujar hexágonos, vetas
 * y gradientes de cada tarjeta/botón en cada frame causaba ANR al
 * iniciar en el emulador de CI (captura No. 40: «sin respuesta»).
 */
@Composable
private fun Modifier.futuristicTexture(c: PersColors, pal: DesignPalette, selected: Boolean): Modifier {
    val cached = remember(c, pal, selected) {
        Modifier.drawWithCache {
            val bmp = ImageBitmap(
                size.width.toInt().coerceAtLeast(1),
                size.height.toInt().coerceAtLeast(1),
            )
            CanvasDrawScope().draw(this, layoutDirection, Canvas(bmp), size) {
                drawFuturisticTexture(c, pal, selected)
            }
            onDrawBehind { drawImage(bmp) }
        }
    }
    return this.then(cached)
}

/**
 * Superficie futurista completa: sombra profunda con glow de acento,
 * recorte a la forma, gradiente multicapa, textura/reflejos/bisel y
 * borde degradado brillante. Para tarjetas, diálogos, navegación,
 * chips y paneles.
 */
@Composable
internal fun Modifier.futuristicSurface(
    shape: Shape, selected: Boolean = false, strong: Boolean = false,
): Modifier {
    val c = persColors(); val pal = CurrentDesign.palette
    val glow = futuristicGlow(pal)
    return this
        .shadow(
            elevation = if (strong || selected) 26.dp else 18.dp, shape = shape,
            ambientColor = c.accent.copy(alpha = glow * 0.85f),
            spotColor = c.glow.copy(alpha = glow * 0.85f),
        )
        .clip(shape)
        .background(futuristicSurfaceBrush(selected))
        .futuristicTexture(c, pal, selected)
        .border(persBorderWidth(if (selected || strong) 1.6f else 1.15f),
            futuristicBorderBrush(selected), shape)
}

/**
 * Botón futurista: cristal/metal con reflejos y relieve. Primario o
 * seleccionado = degradado acento→resplandor con glow fuerte; normal =
 * superficie cristalina con borde brillante. Si Personalización fija
 * fondo de botón, ese color manda como base del gradiente.
 */
@Composable
internal fun Modifier.futuristicButton(
    shape: Shape, primary: Boolean = false, selected: Boolean = false,
): Modifier {
    val cfg = persConfig(); val c = persColors(); val pal = CurrentDesign.palette
    val glow = futuristicGlow(pal)
    val hot = primary || selected
    val brush = when {
        cfg.buttonBgAlpha > 0 -> Brush.linearGradient(listOf(
            lerp(c.buttonBg, Color.White, 0.28f), c.buttonBg,
            lerp(c.buttonBg, Color.Black, 0.38f)))
        hot -> Brush.linearGradient(
            0f to lerp(c.accent, Color.White, 0.30f).copy(alpha = 0.92f),
            0.45f to c.accent.copy(alpha = 0.88f),
            0.78f to lerp(c.accent, c.glow, 0.55f).copy(alpha = 0.88f),
            1f to c.glow.copy(alpha = 0.92f),
            start = Offset(0f, 0f), end = Offset(700f, 500f))
        else -> futuristicSurfaceBrush(false)
    }
    return this
        .shadow(
            elevation = if (hot) 22.dp else 14.dp, shape = shape,
            ambientColor = c.accent.copy(alpha = glow * if (hot) 1f else 0.6f),
            spotColor = c.glow.copy(alpha = glow * if (hot) 1f else 0.6f),
        )
        .clip(shape)
        .background(brush)
        .futuristicTexture(c, pal, hot)
        .border(persBorderWidth(if (hot) 1.7f else 1.2f),
            futuristicBorderBrush(hot), shape)
}
