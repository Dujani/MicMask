package com.taocrypt.micmask.ui2

import android.content.Context
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.defaultTextStyles
import java.util.Base64
import kotlin.math.roundToInt

/**
 * No. 25: Personalización unificada.
 *
 * Una sola configuración general y, si el usuario lo activa, una copia propia por
 * apartado. El ámbito Compose correspondiente se instala en la raíz, en cada
 * pestaña/subpágina, en diálogos y en el flotante; por eso letra, compactación,
 * contornos, formas, colores y transparencias se aplican en vivo a toda la
 * interfaz propia de MicMask, incluida la propia pantalla de Personalización.
 * Las superficies del sistema Android (selector de archivos, permisos,
 * instalador y notificaciones) no pueden ser repintadas por una app.
 */
internal enum class PersSection { GLOBAL, VOICE_CHANGE, LINK, VOICE, SETTINGS, DIALOGS, FLOATING }

internal const val PERS_CAT_AUTO = 0
internal const val PERS_CAT_TITLE = 1
internal const val PERS_CAT_DESC = 2
internal const val PERS_CAT_BUTTON = 3
internal const val PERS_CAT_GENERAL = 4

internal data class PersConfig(
    val fontFamily: Int = 0,          // 0 sistema, 1 sans, 2 serif, 3 mono, 4 manuscrita
    val fontStyle: Int = 0,           // 0 normal, 1 cursiva, 2 negrita, 3 negrita cursiva
    val fontWeight: Int = 400,        // peso base 300..900
    val generalScale: Int = 100,      // %
    val titleScale: Int = 100,        // %
    val descScale: Int = 100,         // %
    val buttonScale: Int = 100,       // %
    val letterSpacing: Int = 0,       // centésimas de em, -5..25
    val compaction: Int = 1,          // 0 compacto, 1 medio, 2 amplio
    val shape: Int = 0,               // 0 diseño, 1 cuadrado, 2 rectangular, 3 redondeado, 4 hexagonal
    val roundness: Int = 50,          // 0..100; en «diseño», 50 conserva el diseño elegido
    val borderScale: Int = 100,       // % del grosor del diseño
    val bg: Long = -1,
    val card: Long = -1,
    val text: Long = -1,
    val muted: Long = -1,
    val accent: Long = -1,
    val icon: Long = -1,
    val contour: Long = -1,
    val buttonBg: Long = -1,
    val buttonText: Long = -1,
    val buttonBgAlpha: Int = 0,       // 0 = sin fondo, 100 = fondo sólido
    val cardAlpha: Int = 100,
    val surfaceAlpha: Int = 100,      // diálogos y barras
) {
    /** No. 54: al aplicar un diseño, los colores/forma explícitos vuelven a
     *  heredar del diseño (si no, Personalización tapaba el tema entero);
     *  letra, escalas y compactación del usuario se conservan. */
    fun forDesign(): PersConfig = copy(
        shape = 0, roundness = 50, borderScale = 100,
        bg = -1, card = -1, text = -1, muted = -1, accent = -1, icon = -1,
        contour = -1, buttonBg = -1, buttonText = -1,
        buttonBgAlpha = 0, cardAlpha = 100, surfaceAlpha = 100,
    )

    fun normalized(): PersConfig = copy(
        fontFamily = fontFamily.coerceIn(0, 4),
        fontStyle = fontStyle.coerceIn(0, 3),
        fontWeight = fontWeight.coerceIn(300, 900),
        generalScale = generalScale.coerceIn(70, 140),
        titleScale = titleScale.coerceIn(70, 150),
        descScale = descScale.coerceIn(70, 150),
        buttonScale = buttonScale.coerceIn(70, 150),
        letterSpacing = letterSpacing.coerceIn(-5, 25),
        compaction = compaction.coerceIn(0, 2),
        shape = shape.coerceIn(0, 4),
        roundness = roundness.coerceIn(0, 100),
        borderScale = borderScale.coerceIn(0, 300),
        buttonBgAlpha = buttonBgAlpha.coerceIn(0, 100),
        cardAlpha = cardAlpha.coerceIn(0, 100),
        surfaceAlpha = surfaceAlpha.coerceIn(0, 100),
    )

    fun encode(): String = listOf(
        fontFamily, fontStyle, fontWeight, generalScale, titleScale, descScale, buttonScale,
        letterSpacing, compaction, shape, roundness, borderScale,
    ).joinToString(",") + ";" + listOf(bg, card, text, muted, accent, icon, contour, buttonBg, buttonText)
        .joinToString(",") + ";" + listOf(buttonBgAlpha, cardAlpha, surfaceAlpha).joinToString(",")

    companion object {
        fun decode(s: String?): PersConfig? {
            if (s.isNullOrBlank()) return null
            val parts = s.split(';')
            if (parts.size != 3) return null
            val a = parts[0].split(',').map { it.toIntOrNull() ?: return null }
            val c = parts[1].split(',').map { it.toLongOrNull() ?: return null }
            val t = parts[2].split(',').map { it.toIntOrNull() ?: return null }
            if (a.size != 12 || c.size != 9 || t.size != 3) return null
            if (c.any { it != -1L && it !in 0..0xFFFFFFFFL }) return null
            return PersConfig(
                fontFamily = a[0], fontStyle = a[1], fontWeight = a[2], generalScale = a[3],
                titleScale = a[4], descScale = a[5], buttonScale = a[6], letterSpacing = a[7],
                compaction = a[8], shape = a[9], roundness = a[10], borderScale = a[11],
                bg = c[0], card = c[1], text = c[2], muted = c[3], accent = c[4], icon = c[5],
                contour = c[6], buttonBg = c[7], buttonText = c[8],
                buttonBgAlpha = t[0], cardAlpha = t[1], surfaceAlpha = t[2],
            ).normalized()
        }
    }
}

internal data class PersProfile(
    val name: String,
    val designIndex: Int,
    val global: PersConfig,
    val sections: Map<PersSection, PersConfig>,
) {
    fun encode(): String {
        val n = Base64.getUrlEncoder().withoutPadding().encodeToString(name.toByteArray(Charsets.UTF_8))
        val secs = sections.entries.sortedBy { it.key.ordinal }
            .joinToString("/") { "${it.key.ordinal}:${it.value.encode()}" }
        return listOf(n, designIndex.toString(), global.encode(), secs).joinToString("|")
    }

    /** Archivo exportable legible y versionado; no contiene datos personales. */
    fun exportText(): String {
        fun esc(s: String) = com.taocrypt.micmask.JsonText.escape(s, escapeTab = false)
        val secs = sections.entries.sortedBy { it.key.ordinal }
            .joinToString(",") { "\"${it.key.ordinal}\":\"${it.value.encode()}\"" }
        return "{\n  \"format\": \"micmask-personalization\",\n  \"version\": 1,\n" +
            "  \"name\": \"${esc(name)}\",\n  \"design\": $designIndex,\n" +
            "  \"global\": \"${global.encode()}\",\n  \"sections\": {$secs}\n}\n"
    }

    companion object {
        fun decode(s: String): PersProfile? {
            val p = s.split('|')
            if (p.size != 4) return null
            val name = runCatching {
                String(Base64.getUrlDecoder().decode(p[0]), Charsets.UTF_8)
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: return null
            val design = p[1].toIntOrNull() ?: return null
            val global = PersConfig.decode(p[2]) ?: return null
            val sections = mutableMapOf<PersSection, PersConfig>()
            if (p[3].isNotBlank()) for (item in p[3].split('/')) {
                val kv = item.split(':', limit = 2)
                if (kv.size != 2) return null
                val sec = PersSection.entries.getOrNull(kv[0].toIntOrNull() ?: return null) ?: return null
                if (sec == PersSection.GLOBAL) return null
                sections[sec] = PersConfig.decode(kv[1]) ?: return null
            }
            return PersProfile(name.take(60), design.coerceIn(0, DesignPalettes.lastIndex), global, sections)
        }

        fun importText(text: String): PersProfile? {
            if (text.length > 200_000) return null
            if (!Regex(""""format"\s*:\s*"micmask-personalization"""").containsMatchIn(text)) return null
            val version = Regex(""""version"\s*:\s*(\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull()
            if (version != 1) return null
            val rawName = Regex(""""name"\s*:\s*"((?:\\.|[^"\\])*)"""").find(text)?.groupValues?.get(1)
                ?: return null
            val name = rawName.replace("\\n", "\n").replace("\\r", "\r")
                .replace("\\\"", "\"").replace("\\\\", "\\").trim().take(60)
            if (name.isBlank()) return null
            val design = Regex(""""design"\s*:\s*(-?\d+)""").find(text)?.groupValues?.get(1)?.toIntOrNull() ?: 0
            val globalRaw = Regex(""""global"\s*:\s*"([^"]+)"""").find(text)?.groupValues?.get(1) ?: return null
            val global = PersConfig.decode(globalRaw) ?: return null
            val sections = mutableMapOf<PersSection, PersConfig>()
            val secBlock = Regex(""""sections"\s*:\s*[{]([^}]*)[}]""").find(text)?.groupValues?.get(1).orEmpty()
            if (secBlock.isNotBlank()) {
                val entries = Regex(""""(\d+)"\s*:\s*"([^"]+)"""").findAll(secBlock).toList()
                if (entries.isEmpty()) return null
                for (m in entries) {
                    val sec = PersSection.entries.getOrNull(m.groupValues[1].toInt()) ?: return null
                    if (sec == PersSection.GLOBAL) return null
                    sections[sec] = PersConfig.decode(m.groupValues[2]) ?: return null
                }
            }
            return PersProfile(name, design.coerceIn(0, DesignPalettes.lastIndex), global, sections)
        }
    }
}

internal object PersonalizationStore {
    var global by mutableStateOf(PersConfig())
        private set
    var overrides by mutableStateOf<Map<PersSection, PersConfig>>(emptyMap())
        private set
    var profiles by mutableStateOf<List<PersProfile>>(emptyList())
        private set
    @Volatile private var loaded = false

    @Synchronized
    fun load(ctx: Context, force: Boolean = false) {
        if (loaded && !force) return
        val sp = ctx.getSharedPreferences("ui", 0)
        global = PersConfig.decode(sp.getString("pers25_global", null)) ?: PersConfig()
        overrides = PersSection.entries.filter { it != PersSection.GLOBAL }.mapNotNull { sec ->
            PersConfig.decode(sp.getString("pers25_sec_${sec.name}", null))?.let { sec to it }
        }.toMap()
        profiles = sp.getString("pers25_profiles", "").orEmpty().lines()
            .mapNotNull { PersProfile.decode(it) }
        loaded = true
    }

    fun effective(section: PersSection): PersConfig =
        if (section == PersSection.GLOBAL) global else overrides[section] ?: global

    fun isOwn(section: PersSection): Boolean = section != PersSection.GLOBAL && overrides.containsKey(section)

    @Synchronized
    private fun save(ctx: Context) {
        val e = ctx.getSharedPreferences("ui", 0).edit()
        e.putString("pers25_global", global.encode())
        for (sec in PersSection.entries) {
            if (sec == PersSection.GLOBAL) continue
            val c = overrides[sec]
            if (c == null) e.remove("pers25_sec_${sec.name}")
            else e.putString("pers25_sec_${sec.name}", c.encode())
        }
        e.putString("pers25_profiles", profiles.joinToString("\n") { it.encode() })
        e.apply()
    }

    @Synchronized
    fun update(ctx: Context, section: PersSection, config: PersConfig) {
        load(ctx)
        val c = config.normalized()
        if (section == PersSection.GLOBAL) global = c else overrides = overrides + (section to c)
        save(ctx)
    }

    @Synchronized
    fun setOwn(ctx: Context, section: PersSection, own: Boolean) {
        if (section == PersSection.GLOBAL) return
        load(ctx)
        overrides = if (own) overrides + (section to (overrides[section] ?: global))
        else overrides - section
        save(ctx)
    }

    /** No. 54: limpia las capas que pisan un diseño recién aplicado. */
    @Synchronized
    fun clearForDesign(ctx: Context) {
        load(ctx)
        global = global.forDesign()
        overrides = overrides.mapValues { it.value.forDesign() }
        save(ctx)
    }

    @Synchronized
    fun reset(ctx: Context, section: PersSection) {
        load(ctx)
        if (section == PersSection.GLOBAL) {
            global = PersConfig()
            overrides = emptyMap()
        } else overrides = overrides - section
        save(ctx)
    }

    @Synchronized
    fun saveProfile(ctx: Context, name: String) {
        load(ctx)
        val clean = name.trim().take(60).ifBlank { "Perfil" }
        val p = PersProfile(clean, CurrentDesign.index, global, overrides)
        profiles = profiles.filterNot { it.name.equals(clean, ignoreCase = true) } + p
        save(ctx)
    }

    @Synchronized
    fun applyProfile(ctx: Context, profile: PersProfile) {
        load(ctx)
        global = profile.global.normalized()
        overrides = profile.sections.mapValues { it.value.normalized() }
        CurrentDesign.apply(ctx, profile.designIndex)
        save(ctx)
    }

    @Synchronized
    fun deleteProfile(ctx: Context, name: String) {
        load(ctx)
        profiles = profiles.filterNot { it.name == name }
        save(ctx)
    }

    @Synchronized
    fun importProfile(ctx: Context, text: String): PersProfile? {
        val p = PersProfile.importText(text) ?: return null
        load(ctx)
        profiles = profiles.filterNot { it.name.equals(p.name, ignoreCase = true) } + p
        applyProfile(ctx, p)
        return p
    }
}

internal data class PersColors(
    val bg: Color, val bgEnd: Color, val card: Color, val surface: Color, val text: Color,
    val muted: Color, val accent: Color, val accentDark: Color, val icon: Color,
    val contour: Color, val glow: Color,
    val buttonBg: Color, val buttonText: Color, val light: Boolean,
)

private fun persColor(value: Long, fallback: Color): Color =
    if (value == -1L) fallback else Color(value.toInt())

internal fun PersConfig.resolve(pal: DesignPalette, monet: PersColors? = null, oled: Boolean = false): PersColors {
    // No. 37: Monet sustituye la paleta base solo en campos sin personalizar;
    // un color elegido en Personalización siempre manda sobre Monet/diseño.
    // No. 48 (A56) precedencia: Personalización explícita > OLED (solo
    // sin fondo elegido y fondo efectivo oscuro) > Monet heredado > diseño.
    val inheritedBg = monet?.bg ?: pal.bg
    val bgC = if (oled && bg == -1L && inheritedBg.luminance() < 0.5f) Color.Black
        else persColor(bg, inheritedBg)
    val cardBase = persColor(card, monet?.card ?: pal.card)
    val accentC = persColor(accent, monet?.accent ?: pal.primary)
    val textC = persColor(text, monet?.text ?: pal.text)
    // No. 28: el degradado y el resplandor siguen al diseño salvo que el
    // usuario haya fijado fondo/acento/icono en Personalización.
    return PersColors(
        bg = bgC,
        bgEnd = if (bgC == Color.Black && bg == -1L) Color.Black else if (bg == -1L) (monet?.bgEnd ?: pal.bgEnd) else lerp(bgC, accentC, 0.16f),
        card = cardBase.copy(alpha = cardAlpha / 100f),
        surface = cardBase.copy(alpha = surfaceAlpha / 100f),
        text = textC,
        muted = persColor(muted, monet?.muted ?: pal.muted),
        accent = accentC,
        accentDark = if (accent == -1L) (monet?.accentDark ?: pal.primaryDark) else lerp(accentC, Color.Black, 0.55f),
        icon = persColor(icon, monet?.icon ?: pal.secondary),
        contour = persColor(contour, monet?.contour ?: pal.primary),
        glow = if (icon == -1L && accent == -1L) (monet?.glow ?: pal.glow) else persColor(icon, accentC),
        buttonBg = persColor(buttonBg, accentC).copy(alpha = buttonBgAlpha / 100f),
        buttonText = persColor(buttonText, textC),
        light = bgC.luminance() >= 0.5f,
    )
}

internal fun PersConfig.compactionFactor(): Float = when (compaction) {
    0 -> 0.88f
    2 -> 1.14f
    else -> 1f
}

internal fun PersConfig.categoryScale(baseSp: Float, category: Int): Float = when (category) {
    PERS_CAT_TITLE -> titleScale / 100f
    PERS_CAT_DESC -> descScale / 100f
    PERS_CAT_BUTTON -> buttonScale / 100f
    PERS_CAT_GENERAL -> 1f
    else -> when {
        baseSp <= 14.5f -> descScale / 100f
        baseSp >= 18f -> titleScale / 100f
        else -> 1f
    }
}

/** Tamaño explícito: el general ya va en fontScale; aquí solo título/descripción/botón. */
internal fun PersConfig.scaledSp(baseSp: Float, category: Int = PERS_CAT_AUTO): Float =
    baseSp * categoryScale(baseSp, category)

internal fun PersConfig.effectiveWeight(baseWeight: Int): Int {
    val shifted = baseWeight + (fontWeight - 400)
    val styled = if (fontStyle == 2 || fontStyle == 3) maxOf(shifted, 700) else shifted
    return styled.coerceIn(100, 900)
}

internal fun PersConfig.fontFamilyValue(): FontFamily = when (fontFamily) {
    1 -> FontFamily.SansSerif
    2 -> FontFamily.Serif
    3 -> FontFamily.Monospace
    4 -> FontFamily.Cursive
    else -> FontFamily.Default
}

internal fun PersConfig.fontStyleValue(): FontStyle =
    if (fontStyle == 1 || fontStyle == 3) FontStyle.Italic else FontStyle.Normal

internal fun PersConfig.textStyle(sizeSp: Float, category: Int, baseWeight: Int = 400, color: Color? = null): TextStyle =
    TextStyle(
        color = color ?: Color.Unspecified,
        fontSize = scaledSp(sizeSp, category).sp,
        fontFamily = fontFamilyValue(),
        fontWeight = FontWeight(effectiveWeight(baseWeight)),
        fontStyle = fontStyleValue(),
        letterSpacing = (letterSpacing / 100f + CurrentDesign.palette.letterSpacingEm).em,
        // No. 26: interlineado fijo para que ningún diseño encime líneas, y
        // alineación automática: descripciones justificadas, títulos y
        // botones centrados.
        lineHeight = 1.28.em,
        textAlign = when (category) {
            PERS_CAT_TITLE, PERS_CAT_BUTTON -> androidx.compose.ui.text.style.TextAlign.Center
            else -> androidx.compose.ui.text.style.TextAlign.Justify
        },
    )

internal val LocalPersConfig = compositionLocalOf { PersConfig() }
internal val LocalPersSection = compositionLocalOf { PersSection.GLOBAL }
internal val LocalPersBaseDensity = compositionLocalOf<Density?> { null }
internal val LocalPersOled = compositionLocalOf { false }
internal val LocalPersMonet = compositionLocalOf { false }
internal val LocalPersColors = compositionLocalOf<PersColors?> { null }

@Composable
internal fun persConfig(): PersConfig = LocalPersConfig.current

@Composable
internal fun persColors(): PersColors =
    LocalPersColors.current ?: persConfig().resolve(CurrentDesign.palette, oled = LocalPersOled.current)

@Composable
internal fun persFontSize(baseSp: Float, category: Int = PERS_CAT_AUTO): TextUnit =
    persConfig().scaledSp(baseSp, category).sp

@Composable
internal fun persFontWeight(base: FontWeight): FontWeight =
    FontWeight(persConfig().effectiveWeight(base.weight))

@Composable
internal fun persFontFamily(): FontFamily = persConfig().fontFamilyValue()

@Composable
internal fun persFontStyle(): FontStyle = persConfig().fontStyleValue()

@Composable
internal fun persBorderWidth(scale: Float = 1f): Dp =
    (CurrentDesign.palette.structure.borderDp * scale * persConfig().borderScale / 100f).dp

/** Recorte de esquina en px: [cutDp] convertido con la densidad real y con
 *  tope del 22 % del lado menor. No. 26: antes el recorte era un % del ancho,
 *  así que en tarjetas altas el bisel crecía hasta ~60 dp y cortaba títulos. */
internal fun shapeCutPx(cutDp: Float, density: Float, widthPx: Float, heightPx: Float): Float =
    minOf(cutDp.coerceAtLeast(0f) * density.coerceAtLeast(0.1f), minOf(widthPx, heightPx) * 0.22f)

private fun bevelShape(cutDp: Float, density: Float) = GenericShape { size, _ ->
    val c = shapeCutPx(cutDp, density, size.width, size.height)
    moveTo(c, 0f); lineTo(size.width - c, 0f); lineTo(size.width, c)
    lineTo(size.width, size.height - c); lineTo(size.width - c, size.height)
    lineTo(c, size.height); lineTo(0f, size.height - c); lineTo(0f, c); close()
}

private fun notchShape(cutDp: Float, density: Float) = GenericShape { size, _ ->
    val c = shapeCutPx(cutDp, density, size.width, size.height)
    moveTo(0f, 0f); lineTo(size.width - c, 0f); lineTo(size.width, c)
    lineTo(size.width, size.height); lineTo(0f, size.height); close()
}

private fun hexagonShape(roundness: Int, density: Float) = GenericShape { size, _ ->
    // Tope en dp: en tarjetas anchas/altas el hexágono no debe comerse el texto.
    val inset = minOf(minOf(size.width, size.height) * 0.18f, 30f * density)
    val pts = listOf(
        inset to 0f, size.width - inset to 0f, size.width to size.height / 2f,
        size.width - inset to size.height, inset to size.height, 0f to size.height / 2f,
    )
    val cut = roundness / 100f * 0.32f
    if (cut <= 0.001f) {
        pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.first, p.second) else lineTo(p.first, p.second) }
    } else {
        // Redondez = chaflán progresivo de cada vértice del hexágono.
        for (i in pts.indices) {
            val prev = pts[(i + pts.lastIndex) % pts.size]
            val cur = pts[i]
            val next = pts[(i + 1) % pts.size]
            val aX = cur.first + (prev.first - cur.first) * cut
            val aY = cur.second + (prev.second - cur.second) * cut
            val bX = cur.first + (next.first - cur.first) * cut
            val bY = cur.second + (next.second - cur.second) * cut
            if (i == 0) moveTo(aX, aY) else lineTo(aX, aY)
            quadraticBezierTo(cur.first, cur.second, bX, bY)
        }
    }
    close()
}

/** Forma del diseño elegido, con la redondez de Personalización (50 = intacta). */
internal fun designShapeFor(pal: DesignPalette, roundness: Int = 50, density: Float = 2.625f): Shape {
    val st = pal.structure
    val factor = 0.25f + roundness.coerceIn(0, 100) / 100f * 1.5f
    val c = st.cornerDp * factor
    return when (st.cardShape) {
        DesignCardShape.CUT -> RoundedCornerShape(
            topStart = (4f * factor).dp, topEnd = (16f * factor).dp,
            bottomEnd = (4f * factor).dp, bottomStart = (16f * factor).dp)
        DesignCardShape.SHARP, DesignCardShape.SOFT, DesignCardShape.ROUND, DesignCardShape.PILL ->
            RoundedCornerShape(c.dp)
        DesignCardShape.ARCH -> RoundedCornerShape(
            topStart = c.dp, topEnd = c.dp, bottomEnd = (c * 0.35f).dp, bottomStart = (c * 0.35f).dp)
        DesignCardShape.ASYM -> RoundedCornerShape(
            topStart = c.dp, topEnd = (c * 0.3f).dp, bottomEnd = c.dp, bottomStart = (c * 0.3f).dp)
        DesignCardShape.BEVEL -> bevelShape(c, density)
        DesignCardShape.NOTCH -> notchShape(c, density)
    }
}

@Composable
internal fun persShape(): Shape {
    val cfg = persConfig()
    val density = LocalDensity.current.density
    return when (cfg.shape) {
        1 -> RoundedCornerShape((cfg.roundness / 100f * 8f).dp)
        2 -> RoundedCornerShape(percent = (cfg.roundness / 2f).roundToInt().coerceIn(0, 50))
        3 -> RoundedCornerShape((4f + cfg.roundness / 100f * 28f).dp)
        4 -> hexagonShape(cfg.roundness, density)
        else -> designShapeFor(CurrentDesign.palette, cfg.roundness, density)
    }
}

/** Margen interior seguro según la forma aplicada (No. 26): las formas con
 *  recorte (bisel, muesca, hexágono, corte asimétrico, arco, píldora) apartan
 *  el contenido de las esquinas para que ningún texto quede cortado. */
@Composable
internal fun persSafeInset(): androidx.compose.foundation.layout.PaddingValues {
    val cfg = persConfig()
    val cut = when (cfg.shape) {
        4 -> true
        2, 3 -> cfg.roundness >= 60
        0 -> CurrentDesign.palette.structure.cardShape in setOf(
            DesignCardShape.BEVEL, DesignCardShape.NOTCH, DesignCardShape.CUT,
            DesignCardShape.ARCH, DesignCardShape.ASYM, DesignCardShape.PILL,
            DesignCardShape.ROUND,
        )
        else -> false
    }
    return if (cut) androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp)
    else androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 2.dp)
}

/** Icono/contorno según forma elegida; «diseño» conserva el icono del diseño 1–21. */
@Composable
internal fun persIconShape(): DesignIconShape = when (persConfig().shape) {
    1 -> DesignIconShape.SQUARE
    2 -> DesignIconShape.ROUNDED_SQUARE
    3 -> DesignIconShape.CIRCLE
    4 -> DesignIconShape.HEXAGON
    else -> CurrentDesign.palette.structure.iconShape
}

@Composable
internal fun PersonalizationTheme(
    config: PersConfig,
    section: PersSection,
    oled: Boolean = LocalPersOled.current,
    content: @Composable () -> Unit,
) {
    val cfg = config.normalized()
    val pal = CurrentDesign.palette
    val baseScheme = MiuixTheme.colorScheme
    // No. 54 precedencia: un diseño elegido (01-30/Futurista) manda sobre
    // Monet y OLED; Monet solo alimenta el diseño actual (0).
    val monet = if (LocalPersMonet.current && pal.number == 0) PersColors(
        bg = baseScheme.background, bgEnd = baseScheme.surface, card = baseScheme.surfaceContainer,
        surface = baseScheme.surface, text = baseScheme.onSurface, muted = baseScheme.onSurfaceVariantSummary,
        accent = baseScheme.primary, accentDark = baseScheme.secondaryContainer, icon = baseScheme.primary,
        contour = baseScheme.primary, glow = baseScheme.primary, buttonBg = baseScheme.primary,
        buttonText = baseScheme.onSurface, light = baseScheme.background.luminance() >= 0.5f,
    ) else null
    val colors = cfg.resolve(pal, monet, oled && pal.number == 0)
    val scheme = baseScheme.copy(
        background = colors.bg,
        surface = colors.surface,
        surfaceContainer = colors.card,
        surfaceContainerHigh = colors.card,
        surfaceContainerHighest = colors.card,
        primary = colors.accent,
        onPrimary = if (colors.accent.luminance() > 0.5f) Color(0xFF141414) else Color(0xFFF7ECEA),
        secondaryContainer = colors.accentDark,
        onSecondaryContainer = colors.text,
        onSurface = colors.text,
        onBackground = colors.text,
        onSurfaceVariantSummary = colors.muted,
        dividerLine = colors.contour,
    )
    val styles = defaultTextStyles(
        main = cfg.textStyle(17f, PERS_CAT_GENERAL),
        paragraph = cfg.textStyle(17f, PERS_CAT_GENERAL).copy(lineHeight = 1.2.em),
        body1 = cfg.textStyle(17f, PERS_CAT_GENERAL),
        body2 = cfg.textStyle(14f, PERS_CAT_DESC),
        button = cfg.textStyle(17f, PERS_CAT_BUTTON),
        footnote1 = cfg.textStyle(14f, PERS_CAT_DESC),
        footnote2 = cfg.textStyle(14f, PERS_CAT_DESC),
        headline1 = cfg.textStyle(17f, PERS_CAT_TITLE, 600),
        headline2 = cfg.textStyle(17f, PERS_CAT_TITLE, 600),
        subtitle = cfg.textStyle(17f, PERS_CAT_TITLE, pal.structure.titleWeight),
        title4 = cfg.textStyle(17f, PERS_CAT_TITLE, 600),
        title3 = cfg.textStyle(20f * pal.structure.titleScale, PERS_CAT_TITLE, pal.structure.titleWeight),
        title2 = cfg.textStyle(24f * pal.structure.titleScale, PERS_CAT_TITLE, pal.structure.titleWeight),
        title1 = cfg.textStyle(32f * pal.structure.titleScale, PERS_CAT_TITLE, pal.structure.titleWeight),
    )
    val baseDensity = LocalPersBaseDensity.current ?: LocalDensity.current
    val compaction = cfg.compactionFactor()
    val density = Density(
        density = baseDensity.density * 0.768f * pal.structure.densityScale * compaction,
        fontScale = baseDensity.fontScale * 1.302f * pal.structure.typeScale /
            pal.structure.densityScale * (cfg.generalScale / 100f) / compaction,
    )
    CompositionLocalProvider(
        LocalPersConfig provides cfg,
        LocalPersSection provides section,
        LocalPersOled provides oled,
        LocalPersColors provides colors,
        LocalPersBaseDensity provides baseDensity,
        LocalDensity provides density,
        androidx.compose.material3.LocalTextStyle provides cfg.textStyle(17f, PERS_CAT_GENERAL, color = colors.text),
    ) {
        MiuixTheme(colors = scheme, textStyles = styles, content = content)
    }
}

@Composable
internal fun PersonalizationScope(section: PersSection, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    remember(ctx) { PersonalizationStore.load(ctx); CurrentDesign.load(ctx); true }
    PersonalizationTheme(PersonalizationStore.effective(section), section, content = content)
}

/** Vista previa de un apartado sin cambiar el ámbito real que lo rodea. */
@Composable
internal fun PersonalizationPreviewScope(config: PersConfig, content: @Composable () -> Unit) {
    PersonalizationTheme(config, LocalPersSection.current, content = content)
}

/** Colores Android (ARGB) para paneles flotantes con Views/Canvas. */
internal data class PersAndroidColors(
    val config: PersConfig, val bg: Int, val card: Int, val surface: Int, val text: Int,
    val muted: Int, val accent: Int, val accentDark: Int, val icon: Int, val contour: Int,
    val buttonBg: Int, val buttonText: Int, val designBorderDp: Float = 1.5f,
    // No. 28: degradado, resplandor y geometría del diseño para el flotante.
    val bgEnd: Int = bg, val glow: Int = icon,
    val iconShape: DesignIconShape = DesignIconShape.HEXAGON,
    val heroShape: DesignIconShape = DesignIconShape.HEXAGON,
    val glowAlpha: Float = 0.28f, val designNumber: Int = 0,
) {
    fun borderDp(scale: Float = 1f): Float = designBorderDp * scale * config.borderScale / 100f
}

internal fun personalizationAndroid(ctx: Context, section: PersSection): PersAndroidColors {
    PersonalizationStore.load(ctx)
    CurrentDesign.load(ctx)
    val cfg = PersonalizationStore.effective(section)
    val c = cfg.resolve(CurrentDesign.palette,
        oled = CurrentDesign.palette.number == 0 && ctx.getSharedPreferences("ui", 0).getBoolean("oled", false))
    fun argb(color: Color): Int {
        val a = (color.alpha * 255f).roundToInt().coerceIn(0, 255)
        val r = (color.red * 255f).roundToInt().coerceIn(0, 255)
        val g = (color.green * 255f).roundToInt().coerceIn(0, 255)
        val b = (color.blue * 255f).roundToInt().coerceIn(0, 255)
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
    val pal = CurrentDesign.palette
    return PersAndroidColors(cfg, argb(c.bg), argb(c.card), argb(c.surface), argb(c.text),
        argb(c.muted), argb(c.accent), argb(c.accentDark), argb(c.icon), argb(c.contour),
        argb(c.buttonBg), argb(c.buttonText), pal.structure.borderDp,
        bgEnd = argb(c.bgEnd), glow = argb(c.glow),
        iconShape = when (cfg.shape) { 1 -> DesignIconShape.SQUARE; 2 -> DesignIconShape.ROUNDED_SQUARE
            3 -> DesignIconShape.CIRCLE; 4 -> DesignIconShape.HEXAGON; else -> pal.structure.iconShape },
        heroShape = pal.hero,
        glowAlpha = pal.glowAlpha, designNumber = pal.number)
}

internal fun PersConfig.androidTypeface(baseBold: Boolean = false): android.graphics.Typeface {
    val family = when (fontFamily) {
        1 -> android.graphics.Typeface.SANS_SERIF
        2 -> android.graphics.Typeface.SERIF
        3 -> android.graphics.Typeface.MONOSPACE
        4 -> android.graphics.Typeface.create("cursive", android.graphics.Typeface.NORMAL)
        else -> when (CurrentDesign.palette.typeface) {
            DesignTypeface.SERIF -> android.graphics.Typeface.SERIF
            DesignTypeface.MONO -> android.graphics.Typeface.MONOSPACE
            else -> android.graphics.Typeface.DEFAULT
        }
    }
    val weight = effectiveWeight(if (baseBold) 700 else 400)
    val italic = fontStyle == 1 || fontStyle == 3 ||
        (fontStyle == 0 && CurrentDesign.palette.typeface == DesignTypeface.ITALIC_SANS)
    return if (android.os.Build.VERSION.SDK_INT >= 28) {
        android.graphics.Typeface.create(family, weight, italic)
    } else {
        val style = when {
            weight >= 600 && italic -> android.graphics.Typeface.BOLD_ITALIC
            weight >= 600 -> android.graphics.Typeface.BOLD
            italic -> android.graphics.Typeface.ITALIC
            else -> android.graphics.Typeface.NORMAL
        }
        android.graphics.Typeface.create(family, style)
    }
}

internal fun PersConfig.androidTextSize(baseSp: Float, category: Int = PERS_CAT_AUTO): Float =
    baseSp * (generalScale / 100f) * categoryScale(baseSp, category)

/** Radio de esquina (dp) para Views según forma/redondez de Personalización. */
internal fun PersConfig.androidCornerDp(baseDp: Float): Float = when (shape) {
    1 -> roundness / 100f * 4f
    2 -> roundness / 100f * 16f
    3 -> 4f + roundness / 100f * 28f
    4 -> roundness / 100f * 10f
    else -> baseDp * (roundness / 50f).coerceIn(0f, 2f)
}

/** Aplica letra de Personalización a un TextView de panel flotante/actividad. */
internal fun android.widget.TextView.applyPers(
    pers: PersAndroidColors, baseSp: Float, category: Int = PERS_CAT_AUTO,
    bold: Boolean = false, color: Int? = null,
) {
    setTextColor(color ?: pers.text)
    textSize = pers.config.androidTextSize(baseSp, category)
    typeface = pers.config.androidTypeface(bold)
    letterSpacing = pers.config.letterSpacing / 100f
}
