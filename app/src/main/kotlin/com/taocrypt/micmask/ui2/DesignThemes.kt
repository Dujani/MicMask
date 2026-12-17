package com.taocrypt.micmask.ui2

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/** Fase 22: Temas → Diseño. 21 diseños completos (actual + 20 mostrados a Dujani).
 *  La paleta elegida se aplica a toda la app: Design* (UiDesign), tema Miuix
 *  (AppTheme, diálogos y subpáginas) y panel flotante (MicMaskTheme lee la misma pref).
 *  Fase 24: cada diseño es completo de verdad, no solo color: además de la paleta
 *  lleva su [DesignStructure] (formas, borde, densidad, tipografía, degradado y
 *  navegación inferior), aplicada en UiDesign y AppTheme. El diseño 0 conserva
 *  exactamente la estructura actual de Dujani (tarjeta recortada, icono hexagonal,
 *  barra inferior de hexágonos sueltos, borde 1 dp, padding 14 dp, sin degradado). */

/** Forma de tarjetas, botones y selectores (UiDesign.designShape). */
internal enum class DesignCardShape { CUT, SHARP, SOFT, ROUND, PILL, ARCH, ASYM, BEVEL, NOTCH }

/** Contorno que rodea a cada icono (UiDesign.HexIcon y barra inferior). */
internal enum class DesignIconShape {
    HEXAGON, CIRCLE, DIAMOND, SQUARE, ROUNDED_SQUARE, SHIELD,
    OCTAGON, PENTAGON, TRIANGLE, ARCH, DROP, STAR,
}

/** Forma de la navegación inferior (UiDesign.DesignBottomBar). */
internal enum class DesignNavShape {
    HEX_ITEMS, PILL_BAR, SHARP_BAR, ROUND_BAR, ARCH_BAR,
    BEVEL_BAR, ASYM_BAR, FLOATING, MINIMAL_LINE,
}

/**
 * Estructura visual de un diseño, independiente de sus colores.
 * @param borderDp grosor de borde de tarjetas/contornos (1 = actual).
 * @param cardPaddingDp relleno interior de tarjeta (14 = actual).
 * @param densityScale compacidad global leve (1 = actual; <1 más compacto).
 * @param typeScale escala leve de la letra uniforme base 17/14 sp (1 = actual).
 * @param titleScale escala de los títulos de cabecera sobre su tamaño base.
 * @param titleWeight peso tipográfico de los títulos (700 = Bold actual).
 * @param gradient tarjetas con degradado vertical en vez de color plano.
 * @param cornerDp radio de esquina; en BEVEL/NOTCH actúa como % de recorte.
 */
internal data class DesignStructure(
    val cardShape: DesignCardShape,
    val iconShape: DesignIconShape,
    val navShape: DesignNavShape,
    val borderDp: Float,
    val cardPaddingDp: Float,
    val densityScale: Float,
    val typeScale: Float,
    val titleScale: Float,
    val titleWeight: Int,
    val gradient: Boolean,
    val cornerDp: Float,
)

internal data class DesignPalette(
    val name: String, val desc: String,
    val bg: Color, val card: Color, val primary: Color, val primaryDark: Color,
    val secondary: Color, val text: Color, val muted: Color, val light: Boolean = false,
    val structure: DesignStructure,
)

private fun s(card: DesignCardShape, icon: DesignIconShape, nav: DesignNavShape,
              border: Float, pad: Float, density: Float, type: Float, title: Float,
              weight: Int, gradient: Boolean, corner: Float) =
    DesignStructure(card, icon, nav, border, pad, density, type, title, weight, gradient, corner)

private fun p(name: String, desc: String, bg: Long, card: Long, primary: Long, dark: Long,
              secondary: Long, text: Long = 0xFFF2EDEA, muted: Long = 0xFFB9A8A4,
              light: Boolean = false, structure: DesignStructure) =
    DesignPalette(name, desc, Color(bg), Color(card), Color(primary), Color(dark), Color(secondary), Color(text), Color(muted), light, structure)

internal val DesignPalettes: List<DesignPalette> = listOf(
    // 0 actual, intacto: recorte asimétrico 4/16, hexágonos, sin degradado.
    p("界面：Carmesí Verde Neón", "界面：Diseño actual: grafito oscuro, carmesí y verde neón.",
        0xFF0B0B0D, 0xFF151114, 0xFFFF1F4D, 0xFF7A0E26, 0xFF00FF9D,
        structure = s(DesignCardShape.CUT, DesignIconShape.HEXAGON, DesignNavShape.HEX_ITEMS,
            1.0f, 14f, 1.00f, 1.00f, 1.00f, 700, false, 16f)),
    // Futurista: esquinas biseladas, octógonos, degradado.
    p("界面：Cian Violeta Neón", "界面：Futurista oscuro con acentos cian y violeta.",
        0xFF070812, 0xFF101126, 0xFF7C4DFF, 0xFF311B92, 0xFF00E5FF,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.OCTAGON, DesignNavShape.BEVEL_BAR,
            1.25f, 13f, 0.97f, 1.00f, 1.03f, 800, true, 18f)),
    // OLED minimalista: suave, círculos finos, línea mínima, compacto.
    p("界面：Esmeralda Lima OLED", "界面：Negro OLED con verdes esmeralda y lima.",
        0xFF000000, 0xFF061410, 0xFF00C853, 0xFF004D2B, 0xFFB2FF59,
        structure = s(DesignCardShape.SOFT, DesignIconShape.CIRCLE, DesignNavShape.MINIMAL_LINE,
            0.75f, 12f, 0.95f, 0.98f, 0.97f, 600, false, 10f)),
    // Ámbar/cobre: asimetría cálida y rombos, borde grueso.
    p("界面：Ámbar Cobre Grafito", "界面：Grafito oscuro con ámbar y cobre.",
        0xFF100D0A, 0xFF1B1510, 0xFFFF8F00, 0xFF6D3B00, 0xFFFFC46B,
        structure = s(DesignCardShape.ASYM, DesignIconShape.DIAMOND, DesignNavShape.ASYM_BAR,
            1.5f, 15f, 1.00f, 1.01f, 1.02f, 700, true, 18f)),
    // Cristal holográfico: suave amplio, octógono fino, degradado cristal.
    p("界面：Holográfico Plata Azul Hielo", "界面：Cristal oscuro con plata y azul hielo.",
        0xFF0A0F16, 0xFF121A26, 0xFF90CAF9, 0xFF274B73, 0xFFE3F2FD,
        structure = s(DesignCardShape.SOFT, DesignIconShape.OCTAGON, DesignNavShape.ROUND_BAR,
            0.75f, 15f, 1.02f, 1.00f, 1.00f, 600, true, 18f)),
    // Gaming: afilado, triángulos, fichas flotantes, título pesado.
    p("界面：Rojo Magenta Gaming", "界面：Oscuro estilo gaming con rojo y magenta.",
        0xFF12060C, 0xFF1E0A16, 0xFFFF1744, 0xFF7A0C2E, 0xFFFF40C8,
        structure = s(DesignCardShape.SHARP, DesignIconShape.TRIANGLE, DesignNavShape.FLOATING,
            2.0f, 12f, 0.94f, 1.02f, 1.06f, 900, true, 3f)),
    // Claro cristal: redondo amplio, círculos, barra píldora, aireado.
    p("界面：Blanco Perla Claro", "界面：Claro minimalista con tarjetas de cristal.",
        0xFFF4F6FA, 0xFFFFFFFF, 0xFF2962FF, 0xFFBFD2FF, 0xFF00BFA5,
        text = 0xFF17202B, muted = 0xFF5B6B7C, light = true,
        structure = s(DesignCardShape.ROUND, DesignIconShape.CIRCLE, DesignNavShape.PILL_BAR,
            0.75f, 18f, 1.05f, 1.00f, 0.98f, 600, true, 28f)),
    // Carbono dorado de lujo: muesca, rombo, fichas flotantes, degradado.
    p("界面：Carbono Dorado Negro", "界面：Negro carbono con dorado de lujo.",
        0xFF0A0A0A, 0xFF161410, 0xFFFFC400, 0xFF6D5200, 0xFFFFE082,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.DIAMOND, DesignNavShape.FLOATING,
            1.5f, 16f, 1.02f, 1.01f, 1.04f, 800, true, 12f)),
    // Océano: asimetría de ola, gota, barra píldora, degradado profundo.
    p("界面：Océano Profundo Turquesa Coral", "界面：Azul profundo con turquesa y coral.",
        0xFF04121E, 0xFF0A2033, 0xFF00B8D4, 0xFF00586B, 0xFFFF7A66,
        structure = s(DesignCardShape.ASYM, DesignIconShape.DROP, DesignNavShape.PILL_BAR,
            1.0f, 15f, 1.00f, 1.00f, 1.00f, 700, true, 22f)),
    // Ultravioleta neón: píldora, estrella, barra píldora, degradado.
    p("界面：Violeta Ultravioleta Rosa Neón", "界面：Oscuro con violeta y rosa neón.",
        0xFF0E0618, 0xFF1A0E2E, 0xFFAA00FF, 0xFF4A0072, 0xFFFF4DD8,
        structure = s(DesignCardShape.PILL, DesignIconShape.STAR, DesignNavShape.PILL_BAR,
            1.25f, 14f, 0.98f, 1.02f, 1.05f, 800, true, 26f)),
    // Militar táctico: cuadrado recto, cuadrados, barra recta, compacto y plano.
    p("界面：Verde Militar Arena Táctico", "界面：Táctico oscuro verde militar y arena.",
        0xFF0D100A, 0xFF171B12, 0xFF8FAE5A, 0xFF3E4D24, 0xFFD8C49A,
        structure = s(DesignCardShape.SHARP, DesignIconShape.SQUARE, DesignNavShape.SHARP_BAR,
            2.0f, 12f, 0.93f, 0.97f, 0.96f, 800, false, 2f)),
    // Deportivo eléctrico: bisel marcado, pentágono, título muy pesado.
    p("界面：Azul Eléctrico Deportivo", "界面：Azul eléctrico, blanco y negro deportivo.",
        0xFF050A14, 0xFF0C1626, 0xFF2979FF, 0xFF0D2E6B, 0xFFFFFFFF,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.PENTAGON, DesignNavShape.BEVEL_BAR,
            1.5f, 13f, 0.96f, 1.01f, 1.05f, 900, true, 22f)),
    // Atardecer: arco de sol, círculo, barra en arco, degradado protagonista.
    p("界面：Atardecer Naranja Fucsia Morado", "界面：Degradado atardecer sobre fondo oscuro.",
        0xFF140A18, 0xFF22102A, 0xFFFF6D00, 0xFF6B2A00, 0xFFFF4081,
        structure = s(DesignCardShape.ARCH, DesignIconShape.CIRCLE, DesignNavShape.ARCH_BAR,
            1.0f, 16f, 1.01f, 1.00f, 1.03f, 700, true, 26f)),
    // Pastel claro: píldora blanda, cuadrado redondeado, aireado, plano.
    p("界面：Menta Pastel Rosa Claro", "界面：Claro pastel menta y rosa.",
        0xFFF2FAF6, 0xFFFFFFFF, 0xFF26A69A, 0xFFBFE8DF, 0xFFF48FB1,
        text = 0xFF1C2B27, muted = 0xFF5F726B, light = true,
        structure = s(DesignCardShape.PILL, DesignIconShape.ROUNDED_SQUARE, DesignNavShape.PILL_BAR,
            0.75f, 17f, 1.04f, 1.00f, 0.97f, 600, false, 30f)),
    // Samurái: corte afilado, rombo de katana, línea mínima, título grande y plano.
    p("界面：Negro Rojo Samurái", "界面：Negro con rojo intenso estilo samurái.",
        0xFF0A0505, 0xFF170B0B, 0xFFD50000, 0xFF5E0000, 0xFFFF8A80,
        structure = s(DesignCardShape.SHARP, DesignIconShape.DIAMOND, DesignNavShape.MINIMAL_LINE,
            1.75f, 13f, 0.95f, 1.00f, 1.08f, 900, false, 2f)),
    // Champagne elegante: arco, rombo fino, barra redonda, degradado suave.
    p("界面：Cobre Rosa Oro Champagne", "界面：Oscuro con cobre, rosa y oro champagne.",
        0xFF140D0E, 0xFF211619, 0xFFD88C6A, 0xFF6B3A26, 0xFFF3D9B8,
        structure = s(DesignCardShape.ARCH, DesignIconShape.DIAMOND, DesignNavShape.ROUND_BAR,
            1.0f, 17f, 1.03f, 1.01f, 1.00f, 600, true, 26f)),
    // Clínico claro: suave limpio, cuadrado redondeado, plano y sobrio.
    p("界面：Verde Menta Blanco Clínico", "界面：Claro limpio verde menta y blanco.",
        0xFFF3FAF7, 0xFFFFFFFF, 0xFF00897B, 0xFFB9E4DA, 0xFF4DB6AC,
        text = 0xFF16302A, muted = 0xFF5C726B, light = true,
        structure = s(DesignCardShape.SOFT, DesignIconShape.ROUNDED_SQUARE, DesignNavShape.ROUND_BAR,
            0.75f, 16f, 1.02f, 0.99f, 0.97f, 600, false, 14f)),
    // Ejecutivo sobrio: radio corto, cuadrado, línea mínima, plano, sin excesos.
    p("界面：Azul Marino Plata Ejecutivo", "界面：Azul marino con plata, sobrio y ejecutivo.",
        0xFF071021, 0xFF0E1B36, 0xFF5B8DEF, 0xFF1E3A6E, 0xFFC7D2E0,
        structure = s(DesignCardShape.SOFT, DesignIconShape.SQUARE, DesignNavShape.MINIMAL_LINE,
            1.0f, 15f, 1.00f, 0.99f, 0.98f, 700, false, 8f)),
    // Lavanda claro: redondo, arco de icono, barra píldora, degradado lila.
    p("界面：Lavanda Blanco Lila Claro", "界面：Claro lavanda, blanco y lila.",
        0xFFF7F4FC, 0xFFFFFFFF, 0xFF7E57C2, 0xFFD9CCF2, 0xFFBA68C8,
        text = 0xFF2A2140, muted = 0xFF6E6390, light = true,
        structure = s(DesignCardShape.ROUND, DesignIconShape.ARCH, DesignNavShape.PILL_BAR,
            0.75f, 17f, 1.04f, 1.00f, 0.98f, 600, true, 24f)),
    // Bosque/madera: arco orgánico, gota-hoja, fichas flotantes, plano.
    p("界面：Verde Bosque Madera Cobre", "界面：Verde bosque con madera y cobre.",
        0xFF0A120C, 0xFF14201A, 0xFF43A047, 0xFF1B4420, 0xFFC98A5A,
        structure = s(DesignCardShape.ARCH, DesignIconShape.DROP, DesignNavShape.FLOATING,
            1.5f, 15f, 1.01f, 1.00f, 1.01f, 700, false, 20f)),
    // Titanio industrial/seguridad: muesca, escudo, barra recta, borde grueso y plano.
    p("界面：Gris Titanio Amarillo Seguridad", "界面：Gris titanio industrial con amarillo.",
        0xFF101214, 0xFF1A1D20, 0xFFFFD600, 0xFF6B5A00, 0xFFB0BEC5,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.SHIELD, DesignNavShape.SHARP_BAR,
            2.0f, 12f, 0.94f, 0.98f, 1.00f, 800, false, 16f)),
)

/** Índice del diseño aplicado; estado Compose para repintar toda la interfaz al cambiar. */
internal object CurrentDesign {
    var index by mutableIntStateOf(0)
    val palette: DesignPalette get() = DesignPalettes[index.coerceIn(0, DesignPalettes.lastIndex)]
    fun load(ctx: Context) {
        index = ctx.getSharedPreferences("ui", 0).getInt("design22", 0)
            .coerceIn(0, DesignPalettes.lastIndex)
    }
    fun apply(ctx: Context, i: Int) {
        index = i.coerceIn(0, DesignPalettes.lastIndex)
        ctx.getSharedPreferences("ui", 0).edit().putInt("design22", index).apply()
    }
}
