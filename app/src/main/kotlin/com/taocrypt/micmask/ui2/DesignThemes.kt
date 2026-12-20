package com.taocrypt.micmask.ui2

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Apariencia → Diseños: diseño actual (0) + 30 diseños futuristas realistas
 * numerados 01–30 (No. 52, clonación elemento por elemento desde
 * MicMask-30-disenos-futuristas.zip, HEX medidos en docs/no52-disenos-futuristas.md).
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
        0xFF010C2D, 0xFF0F1A3B, 0xFF0F1A3B, 0xFF5D3BCD, 0xFF20124E, 0xFF2D55A4,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.OCTAGON, DesignNavShape.BEVEL_BAR,
            1.25f, 13f, 0.97f, 1.00f, 1.03f, 800, true, 18f)),
    p(2, "界面：Esmeralda Lima OLED", "界面：Negro OLED con verdes esmeralda y lima.",
        0xFF010C08, 0xFF0F1A16, 0xFF0F1A16, 0xFFBAF449, 0xFF465E18, 0xFF63B040,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.CIRCUIT, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.HEXAGON, DesignNavShape.MINIMAL_LINE,
            0.75f, 12f, 0.95f, 0.98f, 0.97f, 600, true, 10f)),
    p(3, "界面：Ámbar Cobre Grafito", "界面：Grafito oscuro con ámbar y cobre.",
        0xFF1A1616, 0xFF282424, 0xFF282424, 0xFFBD6A35, 0xFF482610, 0xFFFFC973,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.HEXAGON, DesignNavShape.ASYM_BAR,
            1.25f, 14f, 0.98f, 1.00f, 1.02f, 700, true, 16f)),
    p(4, "界面：Holográfico Plata Azul Hielo", "界面：Cristal oscuro con plata y azul hielo.",
        0xFF162C45, 0xFF243A53, 0xFF243A53, 0xFF68AFE3, 0xFF254257, 0xFF6A95CB,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.OCTAGON, DesignNavShape.ROUND_BAR,
            0.75f, 15f, 1.02f, 1.00f, 1.00f, 600, true, 18f)),
    p(5, "界面：Rojo Magenta Gaming", "界面：Oscuro estilo gaming con rojo y magenta.",
        0xFF16030A, 0xFF241118, 0xFF241118, 0xFFC52046, 0xFF4B0717, 0xFFFF8B82,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.ITALIC_SANS, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.SHARP, DesignIconShape.HEXAGON, DesignNavShape.FLOATING,
            1.75f, 12f, 0.94f, 1.02f, 1.06f, 900, true, 3f)),
    p(6, "界面：Blanco Perla Claro", "界面：Claro minimalista con tarjetas de cristal.",
        0xFF05070F, 0xFF13151D, 0xFF13151D, 0xFFD1F4FF, 0xFF505E7A, 0xFFEDCFFF,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.HEX, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ROUND, DesignIconShape.CIRCLE, DesignNavShape.PILL_BAR,
            0.75f, 18f, 1.05f, 1.00f, 0.98f, 600, true, 28f)),
    p(7, "界面：Carbono Dorado Negro", "界面：Negro carbono con dorado de lujo.",
        0xFF110F0B, 0xFF1F1D19, 0xFF1F1D19, 0xFFE2A040, 0xFF573C14, 0xFF824E1C,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.CARBON, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SERIF, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.HEXAGON, DesignNavShape.FLOATING,
            1.5f, 16f, 1.02f, 1.01f, 1.04f, 800, true, 12f)),
    p(8, "界面：Océano Profundo Turquesa Coral", "界面：Azul profundo con turquesa y coral.",
        0xFF022646, 0xFF103454, 0xFF103454, 0xFF2380AA, 0xFF092F40, 0xFFF68A76,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.HEX, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ASYM, DesignIconShape.HEXAGON, DesignNavShape.PILL_BAR,
            1.0f, 15f, 1.00f, 1.00f, 1.00f, 700, true, 22f)),
    p(9, "界面：Violeta Ultravioleta Rosa Neón", "界面：Oscuro con violeta y rosa neón.",
        0xFF0D022C, 0xFF1B103A, 0xFF1B103A, 0xFFA535CE, 0xFF3E104F, 0xFFDC3DBA,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.PILL, DesignIconShape.OCTAGON, DesignNavShape.PILL_BAR,
            1.25f, 14f, 0.98f, 1.02f, 1.05f, 800, true, 26f)),
    p(10, "界面：Verde Militar Arena Táctico", "界面：Táctico oscuro verde militar y arena.",
        0xFF222311, 0xFF30311F, 0xFF30311F, 0xFF92A523, 0xFF363E09, 0xFFB1963D,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HAZARD, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.MONO, glowAlpha = 0.55f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.SHARP, DesignIconShape.HEXAGON, DesignNavShape.SHARP_BAR,
            1.75f, 12f, 0.93f, 0.97f, 0.96f, 800, true, 2f)),
    p(11, "界面：Azul Eléctrico Deportivo", "界面：Azul eléctrico, blanco y negro deportivo.",
        0xFF010C25, 0xFF0F1A33, 0xFF0F1A33, 0xFF2B5FC1, 0xFF0C2149, 0xFF84DCFF,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.ITALIC_SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.PENTAGON, DesignNavShape.BEVEL_BAR,
            1.5f, 13f, 0.96f, 1.01f, 1.05f, 900, true, 22f)),
    p(12, "界面：Atardecer Naranja Fucsia Morado", "界面：Degradado atardecer sobre fondo oscuro.",
        0xFF1F0237, 0xFF2D1045, 0xFF2D1045, 0xFFD13760, 0xFF501122, 0xFFAB2586,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ARCH, DesignIconShape.HEXAGON, DesignNavShape.ARCH_BAR,
            1.0f, 16f, 1.01f, 1.00f, 1.03f, 700, true, 26f)),
    p(13, "界面：Menta Pastel Rosa Claro", "界面：Claro pastel menta y rosa.",
        0xFF0A1626, 0xFF182434, 0xFF182434, 0xFF94FFF8, 0xFF376B60, 0xFFFFC6E8,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DOTS, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.PILL, DesignIconShape.ROUNDED_SQUARE, DesignNavShape.PILL_BAR,
            0.75f, 17f, 1.04f, 1.00f, 0.97f, 600, true, 30f)),
    p(14, "界面：Negro Rojo Samurái", "界面：Negro con rojo intenso estilo samurái.",
        0xFF100A0A, 0xFF1E1818, 0xFF1E1818, 0xFFC71D26, 0xFF4C060A, 0xFFFF6055,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.SHARP, hero = DesignIconShape.SQUARE,
        typeface = DesignTypeface.ITALIC_SANS, glowAlpha = 0.55f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.SHARP, DesignIconShape.DIAMOND, DesignNavShape.MINIMAL_LINE,
            1.75f, 13f, 0.95f, 1.00f, 1.08f, 900, true, 2f)),
    p(15, "界面：Cobre Rosa Oro Champagne", "界面：Oscuro con cobre, rosa y oro champagne.",
        0xFF1C0F10, 0xFF2A1D1E, 0xFF2A1D1E, 0xFFDD8067, 0xFF552F24, 0xFFFFF5BC,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DOTS, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.SERIF, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.ARCH, DesignIconShape.CIRCLE, DesignNavShape.ROUND_BAR,
            1.0f, 17f, 1.03f, 1.01f, 1.00f, 600, true, 26f)),
    p(16, "界面：Verde Menta Blanco Clínico", "界面：Claro limpio verde menta y blanco.",
        0xFF0A1A18, 0xFF182826, 0xFF182826, 0xFF6DFFC3, 0xFF27644A, 0xFFA3FFD3,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.HEXAGON, DesignNavShape.ROUND_BAR,
            0.75f, 16f, 1.02f, 0.99f, 0.97f, 600, true, 14f)),
    p(17, "界面：Azul Marino Plata Ejecutivo", "界面：Azul marino con plata, sobrio y ejecutivo.",
        0xFF01112B, 0xFF0F1F39, 0xFF0F1F39, 0xFF3369C0, 0xFF0F2549, 0xFF8AD8FF,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.CIRCUIT, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ROUND, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.HEXAGON, DesignNavShape.MINIMAL_LINE,
            1.0f, 15f, 1.00f, 0.99f, 0.98f, 700, true, 14f)),
    p(18, "界面：Lavanda Blanco Lila Claro", "界面：Claro lavanda, blanco y lila.",
        0xFF140A33, 0xFF221841, 0xFF221841, 0xFFC8A6FF, 0xFF4C3E76, 0xFFFAC6FF,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DOTS, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ROUND, DesignIconShape.HEXAGON, DesignNavShape.PILL_BAR,
            0.75f, 17f, 1.04f, 1.00f, 0.98f, 600, true, 24f)),
    p(19, "界面：Verde Bosque Madera Cobre", "界面：Verde bosque con madera y cobre.",
        0xFF051B0D, 0xFF13291B, 0xFF13291B, 0xFFB66E44, 0xFF452716, 0xFF44B164,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SERIF, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ARCH, DesignIconShape.DROP, DesignNavShape.FLOATING,
            1.5f, 15f, 1.01f, 1.00f, 1.01f, 700, true, 20f)),
    p(20, "界面：Gris Titanio Amarillo Seguridad", "界面：Gris titanio industrial con amarillo.",
        0xFF14120C, 0xFF22201A, 0xFF22201A, 0xFFE5B216, 0xFF584303, 0xFFFFFF66,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HAZARD, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.SHARP, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.MONO, glowAlpha = 0.55f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.SHIELD, DesignNavShape.SHARP_BAR,
            2.0f, 12f, 0.94f, 0.98f, 1.00f, 800, true, 16f)),
    // No. 29: 10 diseños con fondo negro puro (21–30), HEX medidos de píxeles.
    p(21, "界面：Cian Violeta Negro", "界面：Negro puro con cian eléctrico y violeta neón.",
        0xFF010714, 0xFF0F1522, 0xFF0F1522, 0xFF6544CF, 0xFF24164F, 0xFF359CC6,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.OCTAGON, DesignNavShape.BEVEL_BAR,
            1.4f, 13f, 0.97f, 1.00f, 1.03f, 800, true, 18f)),
    p(22, "界面：Verde Fosforescente Negro", "界面：Negro puro con verde fosforescente y lima.",
        0xFF060C07, 0xFF141A15, 0xFF141A15, 0xFF67B830, 0xFF24460E, 0xFFB8FF59,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.CIRCUIT, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.HEXAGON, DesignNavShape.MINIMAL_LINE,
            1.1f, 12f, 0.95f, 0.98f, 0.97f, 700, true, 10f)),
    p(23, "界面：Carmesí Brasa Negro", "界面：Negro puro con carmesí y naranja brasa.",
        0xFF120607, 0xFF201415, 0xFF201415, 0xFFD13D30, 0xFF50130E, 0xFFFF8742,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.SHARP, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.ITALIC_SANS, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.SHARP, DesignIconShape.HEXAGON, DesignNavShape.FLOATING,
            1.75f, 12f, 0.94f, 1.02f, 1.06f, 900, true, 3f)),
    p(24, "界面：Dorado Cobre Negro", "界面：Negro puro con dorado champán y cobre metálico.",
        0xFF0E0A07, 0xFF1C1815, 0xFF1C1815, 0xFFC57438, 0xFF4B2A11, 0xFFF9B765,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.CARBON, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SERIF, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.HEXAGON, DesignNavShape.FLOATING,
            1.5f, 16f, 1.02f, 1.01f, 1.04f, 800, true, 12f)),
    p(25, "界面：Magenta Negro", "界面：Negro puro con magenta y rosa neón.",
        0xFF0D040C, 0xFF1B121A, 0xFF1B121A, 0xFFD82D94, 0xFF530D37, 0xFFFF50FF,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.OCTAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.PILL, DesignIconShape.OCTAGON, DesignNavShape.PILL_BAR,
            1.4f, 14f, 0.98f, 1.02f, 1.05f, 800, true, 26f)),
    p(26, "界面：Azul Hielo Negro", "界面：Negro puro con azul hielo y plata holográfica.",
        0xFF020A14, 0xFF101822, 0xFF101822, 0xFF51A1DF, 0xFF1B3C56, 0xFF85FFFF,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.DIAGONAL, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.SOFT, DesignIconShape.OCTAGON, DesignNavShape.ROUND_BAR,
            1.0f, 15f, 1.02f, 1.00f, 1.00f, 600, true, 18f)),
    p(27, "界面：Turquesa Coral Negro", "界面：Negro puro con turquesa y coral.",
        0xFF060B0E, 0xFF14191C, 0xFF14191C, 0xFF33B5C0, 0xFF0F4449, 0xFFE25E4A,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.HEX, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ASYM, DesignIconShape.HEXAGON, DesignNavShape.PILL_BAR,
            1.25f, 15f, 1.00f, 1.00f, 1.00f, 700, true, 22f)),
    p(28, "界面：Amarillo Titanio Negro", "界面：Negro puro industrial con amarillo y titanio.",
        0xFF0C0C08, 0xFF1A1A16, 0xFF1A1A16, 0xFFCCAA2A, 0xFF4E400B, 0xFFFFF110,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.HAZARD, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.SHARP, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.MONO, glowAlpha = 0.55f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.NOTCH, DesignIconShape.SHIELD, DesignNavShape.SHARP_BAR,
            2.0f, 12f, 0.94f, 0.98f, 1.00f, 800, true, 16f)),
    p(29, "界面：Platino Negro", "界面：Negro puro con blanco platino y gris titanio.",
        0xFF060809, 0xFF141617, 0xFF141617, 0xFFFFFFFF, 0xFF64666A, 0xFFACB5C1,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.CIRCUIT, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ROUND, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.02f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.HEXAGON, DesignNavShape.MINIMAL_LINE,
            1.0f, 15f, 1.00f, 0.99f, 0.98f, 700, true, 14f)),
    p(30, "界面：Menta Zafiro Negro", "界面：Negro puro con verde menta y azul zafiro.",
        0xFF02080E, 0xFF10161C, 0xFF10161C, 0xFF6DE9CC, 0xFF275A4E, 0xFF449BB4,
        text = 0xFFF4F7FF, muted = 0xFFA8B4D8, light = false,
        pattern = DesignPattern.WAVES, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.PILL, hero = DesignIconShape.CIRCLE,
        typeface = DesignTypeface.SANS, glowAlpha = 0.55f, letterSpacingEm = 0.0f,
        structure = s(DesignCardShape.ARCH, DesignIconShape.CIRCLE, DesignNavShape.ARCH_BAR,
            1.25f, 16f, 1.01f, 1.00f, 1.03f, 700, true, 26f)),
    // No. 53: tema Futurista desde las 162 imágenes realistas (índice 31,
    // número 162); HEX agregados medidos de las 162: fondo #040D33,
    // acentos #1C3B7D/#37218C/#1D6EA0. Fuera del paquete Diseños 01-30.
    p(162, "界面：Futurista", "界面：Tema de las 162 imágenes: cristal azul hexagonal con relieve, reflejos e iconos 3D en cada pantalla.",
        0xFF040D33, 0xFF0A1747, 0xFF0A1B4D, 0xFF2E7DE0, 0xFF12265E, 0xFF6A3DF0,
        text = 0xFFF4F7FF, muted = 0xFFA8B8E8, light = false,
        pattern = DesignPattern.HEX_GRID, material = DesignMaterial.NEON_GLASS,
        cta = DesignCta.ANGLED, hero = DesignIconShape.HEXAGON,
        typeface = DesignTypeface.SANS, glowAlpha = 0.60f, letterSpacingEm = 0.01f,
        structure = s(DesignCardShape.BEVEL, DesignIconShape.HEXAGON, DesignNavShape.BEVEL_BAR,
            1.5f, 13f, 0.97f, 1.00f, 1.03f, 800, true, 18f)),
)

internal const val FUTURISTIC_DESIGN_INDEX = 31
internal const val FUTURISTIC_DESIGN_NUMBER = 162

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
        // No. 54: commit (no apply) para que sobreviva a cerrar al instante,
        // y Monet/OLED apagados en disco: eran la capa que pisaba el tema
        // elegido en el RedMagic (precedencia Monet > diseño en resolve()).
        ctx.getSharedPreferences("ui", 0).edit().putInt("design22", index)
            .putBoolean("monet", false).putBoolean("oled", false).commit()
    }
}