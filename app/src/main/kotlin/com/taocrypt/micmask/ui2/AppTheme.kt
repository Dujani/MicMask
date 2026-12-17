package com.taocrypt.micmask.ui2

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle

// ------------------------------------------------------------------ App 主题（外观设置存 prefs "ui"），App 本体与悬浮窗共用

/** 主色候选（设置 → 外观 → 主色）；第 0 项「壁纸取色」= 不指定主色，用系统动态取色 */
internal val KeyColors get() = listOf(tr("壁纸取色") to null, tr("蓝") to Color(0xFF3482FF), tr("绿") to Color(0xFF36D167),
    tr("紫") to Color(0xFF7C4DFF), tr("橙") to Color(0xFFFF5722), tr("粉") to Color(0xFFE91E63), tr("青") to Color(0xFF00BCD4))

/** 由外观设置决定 Miuix 主题：[mode] 0 跟随系统 1 浅色 2 深色；[monet] 动态取色；[key] 主色下标（见 [KeyColors]） */
internal fun micMaskThemeController(mode: Int, monet: Boolean, key: Int): ThemeController {
    val m = when (mode) {
        1 -> if (monet) ColorSchemeMode.MonetLight else ColorSchemeMode.Light
        2 -> if (monet) ColorSchemeMode.MonetDark else ColorSchemeMode.Dark
        else -> if (monet) ColorSchemeMode.MonetSystem else ColorSchemeMode.System
    }
    return if (monet) ThemeController(m, keyColor = KeyColors.getOrNull(key)?.second, paletteStyle = ThemePaletteStyle.TonalSpot)
    else ThemeController(m)
}

/** 深色 + 纯黑开启时，把背景/表面换成 #000，卡片用极深灰保持层次（OLED 省电） */
@Composable
internal fun OledTheme(controller: ThemeController, oled: Boolean, content: @Composable () -> Unit) {
    MiuixTheme(controller = controller) {
        val base = MiuixTheme.colorScheme
        // uiround3：原来「纯黑且深色」时把 content 包进内层 MiuixTheme、否则直接 content()——两个分支是不同的调用位置，
        // 深浅色 / 纯黑一切换，整个界面子树被销毁重建，rememberSaveable（当前二级页、tab、滚动位置）全部丢失而退回主页。
        // 改为始终套同一个内层 MiuixTheme，只换颜色（colors 版 MiuixTheme 只覆盖颜色 / 字体 / 按压 / 回弹，与外层取值相同），组合结构不变。
        val black = Color.Black
        // Diseño Dujani 2026-12-16 (Normal/Avanzada): negro grafito, acento rojo suave,
        // verde para iconos/estados, en toda la interfaz, menús y submenús (tema oscuro).
        // Fase 22: paleta del diseño elegido (Temas → Diseño) en toda la app y diálogos.
        val pal = CurrentDesign.palette
        val colors = base.copy(
            background = if (oled && !pal.light) black else pal.bg, surface = pal.card,
            surfaceContainer = pal.card,
            surfaceContainerHigh = pal.card, surfaceContainerHighest = pal.card,
            primary = pal.primary, onPrimary = if (pal.primary.luminance() > 0.5f) Color(0xFF141414) else Color(0xFFF7ECEA),
            secondaryContainer = pal.primaryDark, onSecondaryContainer = pal.text,
            onSurface = pal.text, onBackground = pal.text,
            onSurfaceVariantSummary = pal.muted, dividerLine = pal.primary)
        // Corrección Dujani 2026-12-16 22:39: barras y botones 20 % más compactos que es.11
        // (densidad 0,96 → 0,768 = 0,96×0,80) y letra uniforme de verdad:
        // textos y botones 17 sp (como «Modo de huella de voz» y «Toca una tarjeta…»),
        // descripciones 14 sp (como su descripción). fontScale compensa la densidad
        // (0,768×1,302≈1,0) para que la letra conserve ese tamaño físico.
        // Excepción pedida: las 5 tarjetas (Monitorización) quedan a 11 sp en UiDesign.
        // Fase 24: densidad y letra según la estructura del diseño, variación leve.
        // La densidad se multiplica por densityScale (compacidad del diseño) y el
        // fontScale por typeScale/densityScale, de modo que el tamaño físico de la
        // letra uniforme base (17/14 sp) solo varía por typeScale (0,97–1,02) y no
        // se rompe al cambiar la compacidad. Diseño 0: factores 1, idéntico a antes.
        // Los títulos Miuix siguen titleScale/titleWeight del diseño; el cuerpo no.
        val density = androidx.compose.ui.platform.LocalDensity.current
        val styles = top.yukonga.miuix.kmp.theme.defaultTextStyles(
            main = androidx.compose.ui.text.TextStyle(fontSize = 17.sp),
            paragraph = androidx.compose.ui.text.TextStyle(fontSize = 17.sp, lineHeight = 1.2.em),
            body1 = androidx.compose.ui.text.TextStyle(fontSize = 17.sp),
            body2 = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
            button = androidx.compose.ui.text.TextStyle(fontSize = 17.sp),
            footnote1 = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
            footnote2 = androidx.compose.ui.text.TextStyle(fontSize = 14.sp),
            headline1 = androidx.compose.ui.text.TextStyle(fontSize = 17.sp),
            headline2 = androidx.compose.ui.text.TextStyle(fontSize = 17.sp),
            subtitle = androidx.compose.ui.text.TextStyle(fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight(pal.structure.titleWeight)),
            title4 = androidx.compose.ui.text.TextStyle(fontSize = 17.sp),
            title3 = androidx.compose.ui.text.TextStyle(fontSize = (20f * pal.structure.titleScale).sp),
            title2 = androidx.compose.ui.text.TextStyle(fontSize = (24f * pal.structure.titleScale).sp),
            title1 = androidx.compose.ui.text.TextStyle(fontSize = (32f * pal.structure.titleScale).sp))
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides
                if (com.taocrypt.micmask.I18n.rtl) androidx.compose.ui.unit.LayoutDirection.Rtl else androidx.compose.ui.unit.LayoutDirection.Ltr,
            androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(
                density = density.density * 0.768f * pal.structure.densityScale,
                fontScale = density.fontScale * 1.302f * pal.structure.typeScale / pal.structure.densityScale)) {
            MiuixTheme(colors = colors, textStyles = styles, content = content)
        }
    }
}

/**
 * 不在 [V2App] 里的界面（如 Service 里的悬浮窗）用：读取同一份外观设置，套与 App 一致的 Miuix 主题（深浅色、动态取色、主色、纯黑）。
 * 设置在悬浮窗打开时读一次；悬浮窗开着时改外观，下次打开生效。
 */
@Composable
fun MicMaskTheme(ctx: Context, content: @Composable () -> Unit) {
    remember { CurrentDesign.load(ctx) }
    val sp = remember { ctx.getSharedPreferences("ui", 0) }
    val mode = sp.getInt("mode", 0); val monet = sp.getBoolean("monet", true); val key = sp.getInt("key", 0); val oled = sp.getBoolean("oled", false)
    val controller = remember(mode, monet, key) { micMaskThemeController(mode, monet, key) }
    OledTheme(controller, oled, content)
}
