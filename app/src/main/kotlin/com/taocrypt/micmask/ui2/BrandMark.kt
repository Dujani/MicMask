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
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension / 2f - 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val p = Path()
            for (i in 0..5) {
                val a = (PI / 3 * i - PI / 2).toFloat()
                val x = c.x + r * cos(a); val y = c.y + r * sin(a)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
            drawPath(p, DesignRed.copy(alpha = 0.28f), style = Stroke(width = 7f))
            drawPath(p, DesignRed, style = Stroke(width = 2.4f))
        }
        BrandSymbol(brand, size)
    }
}

@Composable
private fun Wordmark(text: String, color: Color, size: Dp, bg: Color? = null, oval: Boolean = false) {
    var m: Modifier = Modifier
    if (bg != null) m = m.clip(if (oval) CircleShape else RoundedCornerShape(4.dp)).background(bg)
        .padding(horizontal = 4.dp, vertical = 2.dp)
    Text(text, modifier = m, fontSize = (size.value * 0.19f).sp, fontWeight = FontWeight.Bold,
        color = color, maxLines = 1, softWrap = false)
}

@Composable
private fun BrandSymbol(brand: String, size: Dp) {
    when (brand) {
        // RedMagic: R angular roja de la marca gaming de nubia
        "RedMagic" -> Canvas(Modifier.size(size * 0.52f)) {
            val w = this.size.width; val h = this.size.height
            val red = Color(0xFFE60012)
            val p = Path().apply {
                moveTo(w * 0.18f, h); lineTo(w * 0.34f, 0f); lineTo(w * 0.82f, 0f)
                lineTo(w * 0.62f, h * 0.52f); lineTo(w * 0.95f, h); lineTo(w * 0.62f, h)
                lineTo(w * 0.42f, h * 0.55f); lineTo(w * 0.36f, h); close()
            }
            drawPath(p, red)
            drawLine(Color.White, Offset(w * 0.42f, h * 0.30f), Offset(w * 0.66f, h * 0.30f), strokeWidth = h * 0.10f)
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
            Text("M", fontSize = (size.value * 0.34f).sp, fontWeight = FontWeight.Bold, color = Color.White)
        }
        "Sony" -> Wordmark("SONY", DesignText, size)
        "ASUS" -> Wordmark("ASUS", Color(0xFF00539B), size)
        "nubia" -> Wordmark("nubia", Color(0xFFE60012), size)
        else -> Wordmark(brand.take(2).uppercase(), DesignGreen, size * 1.3f)
    }
}
