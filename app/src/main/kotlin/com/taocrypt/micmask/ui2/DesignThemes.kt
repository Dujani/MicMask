package com.taocrypt.micmask.ui2

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Apariencia → Diseños: diseño actual (0) + paquetes oficiales de 30 diseños
 * numerados 01–30 (No. 28 + 10 negros No. 29, clonación desde las imágenes de Dujani).
 *
 * No. 28: cada diseño lleva, además de su estructura (forma de tarjeta,
 * icono y navegación, borde, densidad y tipografía), los colores HEX
 * medidos de los píxeles de su imagen (fondo, fondo degradado, tarjeta,
 * acento principal y secundario brillantes, texto y atenuado), el patrón
 * de fondo (rejilla hexagonal, circuito, diagonal, olas, puntos, franjas
 * de seguridad o carbono), el material (cristal neón, mate, cristal,
 * metal, carbono, pastel, perla o madera), la forma del héroe central y
 * del botón principal, la familia tipográfica y la intensidad de
 * resplandor. Todo se dibuja con código modular (DesignBackdrop,
 * PersonalizationComponents, UiDesign): ninguna captura se usa de fondo.
 * Inventario completo con dimensiones y hashes en
 * docs/diseno-28-inventario.md. El diseño 0 conserva exactamente la
 * estructura y colores actuales de Dujani.
 */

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

/** Patrón de fondo dibujado por código (DesignBackdrop), como en la imagen. */
internal enum class DesignPattern { NONE, HEX_GRID, CIRCUIT, DIAGONAL, WAVES, DOTS, HAZARD, CARBON }

/** Material visual: cómo se tratan degradados, brillo y resplandor. */
internal enum class DesignMaterial { NEON_GLASS, MATTE, GLASS, METAL, CARBON, PASTEL, PEARL, WOOD }

/** Forma del botón principal (Iniciar) en la imagen de cada diseño. */
internal enum class DesignCta { ANGLED, PILL, HEX, SHARP, ROUND }

/** Familia tipográfica del diseño si Personalización no elige otra. */
internal enum class DesignTypeface { SANS, SERIF, MONO, ITALIC_SANS }

/**
 * Estructura visual de un diseño, independiente de sus colores.
 * @param borderDp grosor de borde de tarjetas/contornos (1 = actual).
 * @param cardPaddingDp relleno interior de tarjeta (14 = actual).
 * @param densityScale compacidad global leve (1 = actual; <1 más compacto).
 * @param typeScale escala leve de la letra uniforme base 17/14 sp (1 = actual).
 * @param titleScale escala de los títulos de cabecera sobre su tamaño base.
 * @param titleWeight peso tipográfico de los títulos (700 = Bold actual).
 * @param gradient tarjetas con degradado vertical en vez de color plano.
 * @param cornerDp radio de esquina; en BEVEL/NOTCH actúa como recorte en dp.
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
    /** 0 = diseño actual; 1–30 = número en el paquete oficial. */
    val number: Int,
    val name: String, val desc: String,
    val bg: Color, val bgEnd: Color, val card: Color,
    val primary: Color, val primaryDark: Color,
    val secondary: Color, val text: Color, val muted: Color,
    val light: Boolean = false,
    val pattern: DesignPattern = DesignPattern.NONE,
    val material: DesignMaterial = DesignMaterial.MATTE,
    val cta: DesignCta = DesignCta.HEX,
    val hero: DesignIconShape = DesignIconShape.HEXAGON,
    val typeface: DesignTypeface = DesignTypeface.SANS,
    val glowAlpha: Float = 0.28f,
    val letterSpacingEm: Float = 0f,
    val structure: DesignStructure,
) {
    /** Etiqueta numerada tal cual el paquete: «01»…«30»; el actual no lleva número. */
    val numberLabel: String get() = if (number == 0) "" else number.toString().padStart(2, '0')
    /** Color de resplandor: el acento secundario brillante de la imagen. */
    val glow: Color get() = secondary
}

/**
 * No. 29: tokens únicos por diseño (manifiesto medido) consumidos por
 * fondo, tarjetas, botones, iconos, navegación, diálogos, flotante y
 * vista previa. Estados derivados del acento medido, sin colores nuevos.
 */
/**
 * No. 34: patrón del Ejemplo (tokens.css/components.css) en nativo:
 * superficie translúcida, línea de acento a alfa fija, glow exterior
 * e interior, radios tarjeta/chip/botón y degradado de chip activo.
 * Los colores siguen siendo los medidos de cada diseño 01–30.
 */
internal object EjemploTokens {
    const val CARD_ALPHA = 0.94f
    const val LINE_ALPHA = 0.58f
    const val LINE_FAINT_ALPHA = 0.30f
    const val GLOW_BLUR_DP = 24f
    const val INSET_GLOW_ALPHA = 0.18f
    const val ACTIVE_GLOW_ALPHA = 0.75f
    const val ACTIVE_INSET_ALPHA = 0.40f
    const val RADIUS_CARD_DP = 14f
    const val RADIUS_CHIP_DP = 9f
    const val RADIUS_BTN_DP = 12f
    const val SCREEN_GLOW_BOTTOM_ALPHA = 0.20f
    const val SCREEN_GLOW_TOP_ALPHA = 0.16f
}

internal data class DesignTokens(
    val palette: DesignPalette,
    val pressed: Color, val disabled: Color, val selected: Color,
    val shadow: Color, val border: Color,
    val cardSurface: Color, val line: Color, val lineFaint: Color,
    val chipTop: Color, val chipBottom: Color, val chipActiveTop: Color,
) {
    val structure get() = palette.structure
    val glowAlpha get() = palette.glowAlpha
}
internal val DesignPalette.tokens: DesignTokens get() = DesignTokens(
    palette = this,
    pressed = primary.copy(alpha = 0.72f),
    disabled = muted.copy(alpha = 0.38f),
    selected = secondary,
    shadow = primary.copy(alpha = glowAlpha * 0.55f),
    border = primary,
    cardSurface = card.copy(alpha = EjemploTokens.CARD_ALPHA),
    line = primary.copy(alpha = EjemploTokens.LINE_ALPHA),
    lineFaint = secondary.copy(alpha = EjemploTokens.LINE_FAINT_ALPHA),
    chipTop = card, chipBottom = bgEnd,
    chipActiveTop = primaryDark,
)

private fun s(card: DesignCardShape, icon: DesignIconShape, nav: DesignNavShape,
              border: Float, pad: Float, density: Float, type: Float, title: Float,
              weight: Int, gradient: Boolean, corner: Float) =
    DesignStructure(card, icon, nav, border, pad, density, type, title, weight, gradient, corner)

private fun p(number: Int, name: String, desc: String, bg: Long, bgEnd: Long, card: Long,
              primary: Long, dark: Long, secondary: Long,
              text: Long = 0xFFF2EDEA, muted: Long = 0xFFB9A8A4,
              light: Boolean = false, pattern: DesignPattern, material: DesignMaterial,
              cta: DesignCta, hero: DesignIconShape, typeface: DesignTypeface,
              glowAlpha: Float, letterSpacingEm: Float, structure: DesignStructure) =
    DesignPalette(number, name, desc, Color(bg), Color(bgEnd), Color(card), Color(primary),
        Color(dark), Color(secondary), Color(text), Color(muted), light,
        pattern, material, cta, hero, typeface, glowAlpha, letterSpacingEm, structure)

internal val DesignPalettes: List<DesignPalette> = listOf(
    p(0, "界面：Carmesí Verde Neón", "界面：Diseño actual: grafito oscuro, carmesí y verde neón.",
        0xFF0B0B0D, 0xFF0B0B0D, 0xFF151114, 0xFFFF1F4D, 0xFF7A0E26, 0xFF00FF9D,
        text = 0xFFF2EDEA, muted = 0xFFB9A8A4, light = false,
        pattern = DesignPattern.NONE, material = DesignMaterial.MATTE,
        cta = DesignCta.HEX, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.28f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.CUT, DesignIconShape.HEXAGON, DesignNavShape.HEX_ITEMS,
            1.0f, 14f, 1.00f, 1.00f, 1.00f, 700, false, 16f)),
    p(1, "界面：Cian Violeta Neón", "界面：Futurista oscuro con acentos cian y violeta.",
        0xFF02030D, 0xFF05031A, 0xFF070A1E, 0xFF8256F6, 0xFF2A1470, 0xFF39D3F9,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.45f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.OCTAGON, DesignNavShape.BEVEL_BAR,
            1.25f, 13f, 0.97f, 1.00f, 1.03f, 800, true, 18f)),
    p(2, "界面：Esmeralda Lima OLED", "界面：Negro OLED con verdes esmeralda y lima.",
        0xFF000000, 0xFF030A03, 0xFF050D05, 0xFFC2F12D, 0xFF2E4D05, 0xFF47D569,
        text = 0xFFF2F7E8, muted = 0xFFA9B89A, light = false,
        pattern = DesignPattern.CIRCUIT, material = DesignMaterial.MATTE,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.35f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.HEXAGON, DesignNavShape.MINIMAL_LINE,
            0.75f, 12f, 0.95f, 0.98f, 0.97f, 600, false, 10f)),
    p(3, "界面：Ámbar Cobre Grafito", "界面：Grafito oscuro con ámbar y cobre.",
        0xFF070605, 0xFF100A06, 0xFF100D0A, 0xFFF68928, 0xFF6E3408, 0xFFFEB54B,
        text = 0xFFF7EFE6, muted = 0xFFB8A696, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.MATTE,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.35f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.HEXAGON, DesignNavShape.ASYM_BAR,
            1.25f, 14f, 0.98f, 1.00f, 1.02f, 700, true, 16f)),
    p(4, "界面：Holográfico Plata Azul Hielo", "界面：Cristal oscuro con plata y azul hielo.",
        0xFF010812, 0xFF041426, 0xFF06182B, 0xFF4ECBF6, 0xFF144A73, 0xFFD9F2FF,
        text = 0xFFEEF7FF, muted = 0xFFA9C2D6, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.4f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.OCTAGON, DesignNavShape.ROUND_BAR,
            0.75f, 15f, 1.02f, 1.00f, 1.00f, 600, true, 18f)),
    p(5, "界面：Rojo Magenta Gaming", "界面：Oscuro estilo gaming con rojo y magenta.",
        0xFF060208, 0xFF10040F, 0xFF0E0510, 0xFFF52A5C, 0xFF6E0E2E, 0xFFF647C1,
        text = 0xFFFFF0F5, muted = 0xFFC4A3B4, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.ITALIC_SANS, glowAlpha = 0.5f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.SHARP, DesignIconShape.HEXAGON, DesignNavShape.FLOATING,
            1.75f, 12f, 0.94f, 1.02f, 1.06f, 900, true, 3f)),
    p(6, "界面：Blanco Perla Claro", "界面：Claro minimalista con tarjetas de cristal.",
        0xFFEAF0FA, 0xFFF7FAFF, 0xFFFFFFFF, 0xFF4384FC, 0xFFC9DCFF, 0xFF2BA5FC,
        text = 0xFF17202B, muted = 0xFF5B6B7C, light = true,
        pattern = DesignPattern.WAVES, material = DesignMaterial.PEARL,
        cta = DesignCta.HEX, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.SANS, glowAlpha = 0.18f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ROUND, DesignIconShape.CIRCLE, DesignNavShape.PILL_BAR,
            0.75f, 18f, 1.05f, 1.00f, 0.98f, 600, true, 28f)),
    p(7, "界面：Carbono Dorado Negro", "界面：Negro carbono con dorado de lujo.",
        0xFF030302, 0xFF0E0A04, 0xFF0D0B07, 0xFFFBC85E, 0xFF6D4E12, 0xFFE8C98A,
        text = 0xFFF7EEDD, muted = 0xFFB3A58C, light = false,
        pattern = DesignPattern.CARBON, material = DesignMaterial.CARBON,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SERIF, glowAlpha = 0.4f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.HEXAGON, DesignNavShape.FLOATING,
            1.5f, 16f, 1.02f, 1.01f, 1.04f, 800, true, 12f)),
    p(8, "界面：Océano Profundo Turquesa Coral", "界面：Azul profundo con turquesa y coral.",
        0xFF010C18, 0xFF021A2A, 0xFF051A2A, 0xFF37D0DA, 0xFF0B5566, 0xFFFA7A66,
        text = 0xFFEAFBFF, muted = 0xFF9FC0CC, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.GLASS,
        cta = DesignCta.HEX, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.42f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ASYM, DesignIconShape.HEXAGON, DesignNavShape.PILL_BAR,
            1.0f, 15f, 1.00f, 1.00f, 1.00f, 700, true, 22f)),
    p(9, "界面：Violeta Ultravioleta Rosa Neón", "界面：Oscuro con violeta y rosa neón.",
        0xFF030110, 0xFF10032A, 0xFF0D0624, 0xFFC049EE, 0xFF3D1470, 0xFFF651C7,
        text = 0xFFF8F0FF, muted = 0xFFBBA8D8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.5f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.PILL, DesignIconShape.OCTAGON, DesignNavShape.PILL_BAR,
            1.25f, 14f, 0.98f, 1.02f, 1.05f, 800, true, 26f)),
    p(10, "界面：Verde Militar Arena Táctico", "界面：Táctico oscuro verde militar y arena.",
        0xFF050705, 0xFF0C1008, 0xFF0D120B, 0xFFADD74A, 0xFF44551C, 0xFFD8C49A,
        text = 0xFFF0F3E4, muted = 0xFFA8B096, light = false,
        pattern = DesignPattern.HAZARD, material = DesignMaterial.MATTE,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.MONO, glowAlpha = 0.3f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.SHARP, DesignIconShape.HEXAGON, DesignNavShape.SHARP_BAR,
            1.75f, 12f, 0.93f, 0.97f, 0.96f, 800, false, 2f)),
    p(11, "界面：Azul Eléctrico Deportivo", "界面：Azul eléctrico, blanco y negro deportivo.",
        0xFF01040A, 0xFF031126, 0xFF051222, 0xFF0E72F2, 0xFF0A2E66, 0xFF38B3FD,
        text = 0xFFEDF5FF, muted = 0xFFA3B8D4, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.METAL,
        cta = DesignCta.ANGLED, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.ITALIC_SANS, glowAlpha = 0.45f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.PENTAGON, DesignNavShape.BEVEL_BAR,
            1.5f, 13f, 0.96f, 1.01f, 1.05f, 900, true, 22f)),
    p(12, "界面：Atardecer Naranja Fucsia Morado", "界面：Degradado atardecer sobre fondo oscuro.",
        0xFF08021C, 0xFF260A22, 0xFF180B20, 0xFFFD3359, 0xFF6E1430, 0xFFFF773B,
        text = 0xFFFFF2EC, muted = 0xFFC9A8BC, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.45f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ARCH, DesignIconShape.HEXAGON, DesignNavShape.ARCH_BAR,
            1.0f, 16f, 1.01f, 1.00f, 1.03f, 700, true, 26f)),
    p(13, "界面：Menta Pastel Rosa Claro", "界面：Claro pastel menta y rosa.",
        0xFFEAF6F2, 0xFFFDF0F5, 0xFFFFFFFF, 0xFF1FA88F, 0xFFC8EFE4, 0xFFFB77A8,
        text = 0xFF1C2B27, muted = 0xFF5F726B, light = true,
        pattern = DesignPattern.DOTS, material = DesignMaterial.PASTEL,
        cta = DesignCta.PILL, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.SANS, glowAlpha = 0.15f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.PILL, DesignIconShape.ROUNDED_SQUARE, DesignNavShape.PILL_BAR,
            0.75f, 17f, 1.04f, 1.00f, 0.97f, 600, false, 30f)),
    p(14, "界面：Negro Rojo Samurái", "界面：Negro con rojo intenso estilo samurái.",
        0xFF030101, 0xFF0E0405, 0xFF0C0607, 0xFFF53336, 0xFF660D10, 0xFFFF8A80,
        text = 0xFFF7ECEA, muted = 0xFFB89A98, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.MATTE,
        cta = DesignCta.SHARP, hero = DesignIconShape.SQUARE,
        typeface = DesignTypeface.ITALIC_SANS, glowAlpha = 0.4f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.SHARP, DesignIconShape.DIAMOND, DesignNavShape.MINIMAL_LINE,
            1.75f, 13f, 0.95f, 1.00f, 1.08f, 900, false, 2f)),
    p(15, "界面：Cobre Rosa Oro Champagne", "界面：Oscuro con cobre, rosa y oro champagne.",
        0xFF0A0605, 0xFF180E0C, 0xFF150F0E, 0xFFD4755A, 0xFF63331F, 0xFFF3D9B8,
        text = 0xFFF8EDE6, muted = 0xFFBFA79C, light = false,
        pattern = DesignPattern.DOTS, material = DesignMaterial.METAL,
        cta = DesignCta.PILL, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.SERIF, glowAlpha = 0.3f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.ARCH, DesignIconShape.CIRCLE, DesignNavShape.ROUND_BAR,
            1.0f, 17f, 1.03f, 1.01f, 1.00f, 600, true, 26f)),
    p(16, "界面：Verde Menta Blanco Clínico", "界面：Claro limpio verde menta y blanco.",
        0xFFEAF7F1, 0xFFF7FCFA, 0xFFFFFFFF, 0xFF17B58A, 0xFFC4EBDD, 0xFF35999C,
        text = 0xFF16302A, muted = 0xFF5C726B, light = true,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.18f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.HEXAGON, DesignNavShape.ROUND_BAR,
            0.75f, 16f, 1.02f, 0.99f, 0.97f, 600, false, 14f)),
    p(17, "界面：Azul Marino Plata Ejecutivo", "界面：Azul marino con plata, sobrio y ejecutivo.",
        0xFF01081A, 0xFF04122B, 0xFF06142A, 0xFF3C82E7, 0xFF173A6E, 0xFFC7D2E0,
        text = 0xFFEDF3FB, muted = 0xFFA5B4C9, light = false,
        pattern = DesignPattern.CIRCUIT, material = DesignMaterial.METAL,
        cta = DesignCta.ROUND, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.3f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.HEXAGON, DesignNavShape.MINIMAL_LINE,
            1.0f, 15f, 1.00f, 0.99f, 0.98f, 700, false, 14f)),
    p(18, "界面：Lavanda Blanco Lila Claro", "界面：Claro lavanda, blanco y lila.",
        0xFFF1EDFC, 0xFFFAF8FF, 0xFFFFFFFF, 0xFF8C6DF5, 0xFFDCD0FA, 0xFFB874F4,
        text = 0xFF2A2140, muted = 0xFF6E6390, light = true,
        pattern = DesignPattern.DOTS, material = DesignMaterial.PASTEL,
        cta = DesignCta.PILL, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.18f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ROUND, DesignIconShape.HEXAGON, DesignNavShape.PILL_BAR,
            0.75f, 17f, 1.04f, 1.00f, 0.98f, 600, true, 24f)),
    p(19, "界面：Verde Bosque Madera Cobre", "界面：Verde bosque con madera y cobre.",
        0xFF020F07, 0xFF0B160A, 0xFF0A170E, 0xFFF3A36F, 0xFF6E3E1C, 0xFF43A047,
        text = 0xFFF2F5E9, muted = 0xFFA9B8A0, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.WOOD,
        cta = DesignCta.PILL, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SERIF, glowAlpha = 0.32f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ARCH, DesignIconShape.DROP, DesignNavShape.FLOATING,
            1.5f, 15f, 1.01f, 1.00f, 1.01f, 700, false, 20f)),
    p(20, "界面：Gris Titanio Amarillo Seguridad", "界面：Gris titanio industrial con amarillo.",
        0xFF0E0F10, 0xFF1A1915, 0xFF18191B, 0xFFFDB907, 0xFF6B4E00, 0xFFB0BEC5,
        text = 0xFFF5F3EC, muted = 0xFFABA89E, light = false,
        pattern = DesignPattern.HAZARD, material = DesignMaterial.METAL,
        cta = DesignCta.SHARP, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.MONO, glowAlpha = 0.35f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.SHIELD, DesignNavShape.SHARP_BAR,
            2.0f, 12f, 0.94f, 0.98f, 1.00f, 800, false, 16f)),
    // No. 29: 10 diseños con fondo negro puro (21–30), HEX medidos de píxeles.
    p(21, "界面：Cian Violeta Negro", "界面：Negro puro con cian eléctrico y violeta neón.",
        0xFF000000, 0xFF03010E, 0xFF03030B, 0xFF7A5DCB, 0xFF150852, 0xFF0ADCF8,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.5f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.OCTAGON, DesignNavShape.BEVEL_BAR,
            1.4f, 13f, 0.97f, 1.00f, 1.03f, 800, true, 18f)),
    p(22, "界面：Verde Fosforescente Negro", "界面：Negro puro con verde fosforescente y lima.",
        0xFF000000, 0xFF010600, 0xFF020702, 0xFF85D511, 0xFF1E3D00, 0xFFBDFF2B,
        text = 0xFFF2F7E8, muted = 0xFFA9B89A, light = false,
        pattern = DesignPattern.CIRCUIT, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.5f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.HEXAGON, DesignNavShape.MINIMAL_LINE,
            1.1f, 12f, 0.95f, 0.98f, 0.97f, 700, true, 10f)),
    p(23, "界面：Carmesí Brasa Negro", "界面：Negro puro con carmesí y naranja brasa.",
        0xFF000000, 0xFF080100, 0xFF080302, 0xFFD85510, 0xFF4D0D00, 0xFFFE8B2E,
        text = 0xFFFFF0E8, muted = 0xFFC4A396, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.SHARP, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.ITALIC_SANS, glowAlpha = 0.5f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.SHARP, DesignIconShape.HEXAGON, DesignNavShape.FLOATING,
            1.75f, 12f, 0.94f, 1.02f, 1.06f, 900, true, 3f)),
    p(24, "界面：Dorado Cobre Negro", "界面：Negro puro con dorado champán y cobre metálico.",
        0xFF000000, 0xFF060400, 0xFF080602, 0xFFD6BB2D, 0xFF573B1E, 0xFFF3C17D,
        text = 0xFFF7EEDD, muted = 0xFFB3A58C, light = false,
        pattern = DesignPattern.CARBON, material = DesignMaterial.METAL,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SERIF, glowAlpha = 0.42f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.HEXAGON, DesignNavShape.FLOATING,
            1.5f, 16f, 1.02f, 1.01f, 1.04f, 800, true, 12f)),
    p(25, "界面：Magenta Negro", "界面：Negro puro con magenta y rosa neón.",
        0xFF000000, 0xFF080008, 0xFF080108, 0xFFCA0D85, 0xFF57032E, 0xFFFA3AD6,
        text = 0xFFFFF0F8, muted = 0xFFC4A3BC, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.52f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.PILL, DesignIconShape.OCTAGON, DesignNavShape.PILL_BAR,
            1.4f, 14f, 0.98f, 1.02f, 1.05f, 800, true, 26f)),
    p(26, "界面：Azul Hielo Negro", "界面：Negro puro con azul hielo y plata holográfica.",
        0xFF000000, 0xFF000612, 0xFF01070F, 0xFF5B9CCE, 0xFF01295D, 0xFF68E4F9,
        text = 0xFFEEF7FF, muted = 0xFFA9C2D6, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.45f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.OCTAGON, DesignNavShape.ROUND_BAR,
            1.0f, 15f, 1.02f, 1.00f, 1.00f, 600, true, 18f)),
    p(27, "界面：Turquesa Coral Negro", "界面：Negro puro con turquesa y coral.",
        0xFF000000, 0xFF000A09, 0xFF020808, 0xFF05CCCC, 0xFF0A575A, 0xFFFF7A66,
        text = 0xFFEAFBFF, muted = 0xFF9FC0CC, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.GLASS,
        cta = DesignCta.HEX, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.45f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ASYM, DesignIconShape.HEXAGON, DesignNavShape.PILL_BAR,
            1.25f, 15f, 1.00f, 1.00f, 1.00f, 700, true, 22f)),
    p(28, "界面：Amarillo Titanio Negro", "界面：Negro puro industrial con amarillo y titanio.",
        0xFF000000, 0xFF060500, 0xFF080705, 0xFFFFC602, 0xFF514207, 0xFFE2C67A,
        text = 0xFFF5F3EC, muted = 0xFFABA89E, light = false,
        pattern = DesignPattern.HAZARD, material = DesignMaterial.METAL,
        cta = DesignCta.SHARP, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.MONO, glowAlpha = 0.4f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.SHIELD, DesignNavShape.SHARP_BAR,
            2.0f, 12f, 0.94f, 0.98f, 1.00f, 800, false, 16f)),
    p(29, "界面：Platino Negro", "界面：Negro puro con blanco platino y gris titanio.",
        0xFF000000, 0xFF040404, 0xFF070707, 0xFFD8DDE3, 0xFF3A3F45, 0xFFFFFFFF,
        text = 0xFFF5F6F7, muted = 0xFFAEB4BA, light = false,
        pattern = DesignPattern.CIRCUIT, material = DesignMaterial.METAL,
        cta = DesignCta.ROUND, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.3f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.HEXAGON, DesignNavShape.MINIMAL_LINE,
            1.0f, 15f, 1.00f, 0.99f, 0.98f, 700, true, 14f)),
    p(30, "界面：Menta Zafiro Negro", "界面：Negro puro con verde menta y azul zafiro.",
        0xFF000000, 0xFF00070E, 0xFF020A08, 0xFF43E6A6, 0xFF072159, 0xFF2B7DDE,
        text = 0xFFEFFFF8, muted = 0xFF9FC4B8, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.SANS, glowAlpha = 0.48f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ARCH, DesignIconShape.CIRCLE, DesignNavShape.ARCH_BAR,
            1.25f, 16f, 1.01f, 1.00f, 1.03f, 700, true, 26f)),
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
