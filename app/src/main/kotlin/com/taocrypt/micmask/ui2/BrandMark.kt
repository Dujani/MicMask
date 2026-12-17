package com.taocrypt.micmask.ui2

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Fase 22: icono de la marca real detectada dentro del hexágono del Preset.
 * Símbolos vectoriales fieles a cada marca (forma y colores oficiales), dibujados
 * en código: no se incrustan logotipos con licencia de terceros en el repositorio.
 */
@Composable
internal fun BrandHexIcon(brand: String, size: Dp = 44.dp) {
    val contour = persColors().contour
    val iconShape = persIconShape()
    val borderFactor = persConfig().borderScale / 100f
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f - 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val p = Path()
            val sides = when (iconShape) {
                DesignIconShape.OCTAGON -> 8
                DesignIconShape.PENTAGON -> 5
                DesignIconShape.DIAMOND -> 4
                DesignIconShape.TRIANGLE -> 3
                else -> 6
            }
            when (iconShape) {
                DesignIconShape.CIRCLE -> p.addOval(androidx.compose.ui.geometry.Rect(c.x - r, c.y - r, c.x + r, c.y + r))
                DesignIconShape.SQUARE, DesignIconShape.ROUNDED_SQUARE -> {
                    val h = r * 0.88f
                    if (iconShape == DesignIconShape.SQUARE) p.addRect(androidx.compose.ui.geometry.Rect(c.x - h, c.y - h, c.x + h, c.y + h))
                    else p.addRoundRect(androidx.compose.ui.geometry.RoundRect(
                        androidx.compose.ui.geometry.Rect(c.x - h, c.y - h, c.x + h, c.y + h),
                        androidx.compose.ui.geometry.CornerRadius(r * 0.38f)))
                }
                else -> {
                    for (i in 0 until sides) {
                        val a = (2 * PI / sides * i - PI / 2).toFloat()
                        val x = c.x + r * cos(a); val y = c.y + r * sin(a)
                        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                    }
                    p.close()
                }
            }
            drawPath(p, contour.copy(alpha = 0.28f), style = Stroke(width = 7f * borderFactor))
            drawPath(p, contour, style = Stroke(width = 2.4f * borderFactor))
        }
        BrandSymbol(brand, size)
    }
}

@Composable
private fun Wordmark(text: String, color: Color, size: Dp, bg: Color? = null, oval: Boolean = false) {
    var m: Modifier = Modifier
    if (bg != null) m = m.clip(if (oval) CircleShape else RoundedCornerShape(4.dp)).background(bg)
        .padding(horizontal = 4.dp, vertical = 2.dp)
    Text(text, modifier = m, fontSize = persFontSize(size.value * 0.19f), fontWeight = persFontWeight(FontWeight.Bold),
        color = color, maxLines = 1, softWrap = false)
}

@Composable
private fun BrandSymbol(brand: String, size: Dp) {
    when (brand) {
        // RedMagic: emblema oficial (garra/cresta roja simétrica, verificado contra el
        // logotipo oficial 2026-12-17), no una letra R. Vector fiel dibujado en código.
        "RedMagic" -> Canvas(Modifier.size(size * 0.62f)) {
            val w = this.size.width; val h = this.size.height
            val red = Color(0xFFE72348)
            fun poly(vararg pts: Pair<Float, Float>) = Path().apply {
                pts.forEachIndexed { i, (x, y) ->
                    if (i == 0) moveTo(w * x, h * y) else lineTo(w * x, h * y)
                }
                close()
            }
            // Dos barras centrales altas que terminan en punta, con rombo central
            drawPath(poly(0.37f to 0.04f, 0.455f to 0.13f, 0.455f to 0.36f, 0.50f to 0.43f,
                0.455f to 0.50f, 0.455f to 0.68f, 0.415f to 0.97f, 0.37f to 0.68f), red)
            drawPath(poly(0.63f to 0.04f, 0.545f to 0.13f, 0.545f to 0.36f, 0.50f to 0.43f,
                0.545f to 0.50f, 0.545f to 0.68f, 0.585f to 0.97f, 0.63f to 0.68f), red)
            // Garras laterales con corte tipo rayo
            drawPath(poly(0.24f to 0.24f, 0.31f to 0.34f, 0.31f to 0.47f, 0.16f to 0.39f,
                0.28f to 0.56f, 0.32f to 0.90f, 0.22f to 0.70f, 0.18f to 0.50f), red)
            drawPath(poly(0.76f to 0.24f, 0.69f to 0.34f, 0.69f to 0.47f, 0.84f to 0.39f,
                0.72f to 0.56f, 0.68f to 0.90f, 0.78f to 0.70f, 0.82f to 0.50f), red)
        }
        "Samsung" -> Wordmark("SAMSUNG", Color.White, size, bg = Color(0xFF1428A0), oval = true)
        "Xiaomi" -> Wordmark("MI", Color.White, size * 1.5f, bg = Color(0xFFFF6900))
        "Huawei" -> Canvas(Modifier.size(size * 0.55f)) {
            // Abanico de pétalos rojo característico
            val c = Offset(this.size.width / 2f, this.size.height * 0.92f)
            for (i in -3..3) {
                val a = (-90 + i * 22) * PI / 180.0
                val end = Offset(c.x + (this.size.width * 0.46f) * cos(a).toFloat(),
                    c.y + (this.size.height * 0.88f) * sin(a).toFloat())
                drawLine(Color(0xFFCF0A2C), c, end, strokeWidth = this.size.width * 0.13f)
            }
        }
        "Honor" -> Wordmark("HONOR", Color(0xFF00A8E8), size)
        "Google Pixel" -> Wordmark("G", Color(0xFF4285F4), size * 2.2f)
        "OnePlus" -> Wordmark("1+", Color.White, size * 1.4f, bg = Color(0xFFF5010C))
        "OPPO" -> Wordmark("OPPO", Color(0xFF046A38), size)
        "vivo" -> Wordmark("vivo", Color.White, size * 1.1f, bg = Color(0xFF415FFF))
        "realme" -> Wordmark("realme", Color(0xFF1A1A1A), size, bg = Color(0xFFFFC915))
        "Motorola" -> Box(Modifier.size(size * 0.52f).clip(CircleShape).background(Color(0xFF5C92FA)),
            contentAlignment = Alignment.Center) {
            Text("M", fontSize = persFontSize(size.value * 0.34f), fontWeight = persFontWeight(FontWeight.Bold), color = Color.White)
        }
        "Sony" -> Wordmark("SONY", DesignText, size)
        "ASUS" -> Wordmark("ASUS", Color(0xFF00539B), size)
        "nubia" -> Wordmark("nubia", Color(0xFFE60012), size)
        else -> Wordmark(brand.take(2).uppercase(), DesignGreen, size * 1.3f)
    }
}
