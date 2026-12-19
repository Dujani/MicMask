package com.taocrypt.micmask.ui2

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * No. 50 frente B: UI compartida antes duplicada en CloudPage/OnlinePage/
 * TranslatePage (chip de idioma), PerfUi/V2App (fila de opciones) y
 * V2App/UiDesign (títulos de pestañas). Mismos textos, colores, tamaños y
 * orden que las copias; sin cambio visual.
 */

/** Nombre visible de idioma (antes copiado idéntico en 3 páginas). */
internal fun langName(code: String): String = when (code) {
    "auto" -> tr("Automático"); "es" -> tr("Español"); "en" -> tr("Inglés")
    "pt" -> tr("Portugués"); "fr" -> tr("Francés"); "de" -> tr("Alemán")
    "it" -> tr("Italiano"); "ja" -> tr("Japonés"); "zh" -> tr("Chino")
    else -> code
}

/** Filas de idiomas de origen/destino, mismo orden en las 3 páginas. */
internal val LangSrcExtra = listOf("pt", "fr", "de", "it", "ja", "zh")
internal val LangDstRow1 = listOf("es", "en", "pt", "fr")
internal val LangDstRow2 = listOf("de", "it", "ja", "zh")

/**
 * Chip seleccionable de Cloud/Online/Translate. [busy] deshabilita igual que
 * antes (`enabled && !busy`); Translate además pasaba su propio [enabled].
 */
@Composable
internal fun LangChip(
    label: String, selected: Boolean, enabled: Boolean = true, busy: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        Modifier.clip(persShape())
            .background(
                if (selected) MiuixTheme.colorScheme.primary
                else MiuixTheme.colorScheme.secondaryContainer,
            )
            .clickable(enabled = enabled && !busy) { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label, fontSize = persFontSize(14f),
            fontWeight = if (selected) persFontWeight(FontWeight.SemiBold) else persFontWeight(FontWeight.Normal),
            color = if (selected) MiuixTheme.colorScheme.onPrimary
            else MiuixTheme.colorScheme.onSecondaryContainer,
        )
    }
}

/** Fila de opciones excluyentes (antes PerfChips en PerfUi y SchedChips en V2App). */
@Composable
internal fun OptionChips(items: List<Pair<Int, String>>, sel: Int, enabled: Boolean = true, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (i, t) ->
            val on = sel == i
            Box(
                Modifier.weight(1f).height(34.dp).clip(persShape())
                    .futuristicButton(persShape(), selected = on)
                    .clickable(enabled = enabled) { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    t, fontSize = persFontSize(14f), maxLines = 1,
                    color = if (on) persColors().accent else MiuixTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

/** Títulos de las 4 pestañas principales, mismo orden en V2App y UiDesign. */
internal val TabTitles
    get() = listOf(
        tr("界面：Cambiar voz"), tr("界面：Transmitir"),
        tr("界面：Voz"), tr("界面：Ajustes"),
    )

/** Slider con título/valor/ayuda (antes en TtsPage; usado en File/Tts/Tts2). */
/** 带标题、数值和说明的滑块 */
@Composable
internal fun LabeledSlider(title: String, value: String, hint: String?, v: Float, range: ClosedFloatingPointRange<Float>,
                           steps: Int = 0, enabled: Boolean = true, onValueClick: (() -> Unit)? = null, onChange: (Float) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), fontSize = persFontSize(17f))
            Text(value, fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary, modifier = if (onValueClick != null && enabled) Modifier.clickable { onValueClick() } else Modifier)
        }
        if (hint != null) Text(hint, fontSize = persFontSize(14f), color = Dim)
        Spacer(Modifier.height(6.dp))
        Slider(value = v.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range, steps = steps, enabled = enabled)
    }
}


// ---------------------------------------------------------------------------
// No. 51 frente D: botones del mismo tamaño en 4 columnas, idiomas
// universales (un solo selector) y CPU/RAM reales reutilizables.
// ---------------------------------------------------------------------------

/** Un botón de la rejilla uniforme. [enabled]=false = celda informativa. */
internal data class UniformChipItem(
    val label: String,
    val selected: Boolean,
    val enabled: Boolean = true,
    val onClick: () -> Unit = {},
)

/** Tamaños de fila de una rejilla de [columns] columnas: 9 -> [4,4,1]. */
internal fun uniformRowSizes(count: Int, columns: Int = 4): List<Int> {
    if (count <= 0) return emptyList()
    val cols = columns.coerceAtLeast(1)
    val rows = mutableListOf<Int>()
    var left = count
    while (left > 0) { rows += minOf(cols, left); left -= cols }
    return rows
}

/**
 * Botones todos del mismo tamaño: [columns] columnas (4 por defecto) y las
 * filas que hagan falta. La última fila se rellena con huecos del mismo
 * ancho para que ningún botón se estire ni se encoja según su texto.
 */
@Composable
internal fun UniformChipGrid(
    items: List<UniformChipItem>,
    columns: Int = 4,
    busy: Boolean = false,
    cellHeight: androidx.compose.ui.unit.Dp = 44.dp,
    fontSizeSp: Float = 14f,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items.chunked(columns.coerceAtLeast(1)).forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { item ->
                    Box(
                        Modifier.weight(1f).height(cellHeight).clip(persShape())
                            .background(
                                if (item.selected) MiuixTheme.colorScheme.primary
                                else MiuixTheme.colorScheme.secondaryContainer,
                            )
                            .clickable(enabled = item.enabled && !busy) { item.onClick() }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            item.label, fontSize = persFontSize(fontSizeSp),
                            fontWeight = if (item.selected)
                                persFontWeight(FontWeight.SemiBold)
                            else persFontWeight(FontWeight.Normal),
                            color = if (item.selected) MiuixTheme.colorScheme.onPrimary
                            else MiuixTheme.colorScheme.onSecondaryContainer,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 2,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        )
                    }
                }
                repeat(columns.coerceAtLeast(1) - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/** Par universal Desde/Hacia: mismo orden en el único selector. */
internal val LangSrcAll = listOf("auto", "es", "en", "pt", "fr", "de", "it", "ja", "zh")
internal val LangDstAll = listOf("es", "en", "pt", "fr", "de", "it", "ja", "zh")

/**
 * Único selector de idiomas de la aplicación (vive en Traducción local).
 * El par es universal: vale igual para Traducción, Online y Nube, porque
 * los tres estados se escriben a la vez (MainViewModel.setSharedLangs).
 */
@Composable
internal fun UniversalLangSelector(
    srcLang: String, dstLang: String, busy: Boolean = false,
    onSrc: (String) -> Unit, onDst: (String) -> Unit,
) {
    Column(Modifier.padding(16.dp)) {
        Text(
            tr("Un solo par universal: vale para Traducción, Online y Nube."),
            fontSize = persFontSize(14f), color = Dim,
        )
        Spacer(Modifier.height(10.dp))
        Text(tr("Desde"), fontSize = persFontSize(14f), color = Dim)
        Spacer(Modifier.height(6.dp))
        UniformChipGrid(
            LangSrcAll.map { code ->
                UniformChipItem(langName(code), srcLang == code) { onSrc(code) }
            }, busy = busy,
        )
        Spacer(Modifier.height(12.dp))
        Text(tr("Hacia"), fontSize = persFontSize(14f), color = Dim)
        Spacer(Modifier.height(6.dp))
        UniformChipGrid(
            LangDstAll.map { code ->
                UniformChipItem(langName(code), dstLang == code) { onDst(code) }
            }, busy = busy,
        )
    }
}

/**
 * Resumen del par universal en Online/Nube, sin selector duplicado: se ve
 * el par vigente y el botón lleva al único selector (Traducción local).
 */
@Composable
internal fun UniversalLangSummary(
    srcLang: String, dstLang: String, onChange: () -> Unit,
) {
    Column(Modifier.padding(16.dp)) {
        Text(
            langName(srcLang) + " → " + langName(dstLang),
            fontSize = persFontSize(17f),
            fontWeight = persFontWeight(FontWeight.SemiBold),
        )
        Text(
            tr("Un solo par universal: vale para Traducción, Online y Nube. Se cambia en Traducción local."),
            Modifier.padding(top = 4.dp), fontSize = persFontSize(14f), color = Dim,
        )
        Spacer(Modifier.height(10.dp))
        TextButton(
            tr("Cambiar idiomas"), onClick = onChange,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** CPU del proceso en % de todos los núcleos; null si aún no hay dos muestras. */
internal fun cpuPercent(cpuDeltaMs: Long, wallDeltaMs: Long, cores: Int): Int? {
    if (wallDeltaMs <= 0 || cores <= 0) return null
    return ((cpuDeltaMs.toFloat() / wallDeltaMs) / cores * 100)
        .toInt().coerceIn(0, 100)
}

/** RAM del sistema usada en %; null si el sistema no da el total. */
internal fun ramPercent(totalBytes: Long, availBytes: Long): Int? {
    if (totalBytes <= 0) return null
    return ((totalBytes - availBytes) * 100 / totalBytes).toInt().coerceIn(0, 100)
}

/**
 * CPU/RAM reales (antes solo en el panel FreeLLMAPI de Online; ahora al
 * principio de Cambiar voz). CPU = proceso MicMask medido cada segundo con
 * getElapsedCpuTime entre dos muestras; RAM = sistema (ActivityManager).
 * Sin datos todavía se dice «sin datos», nunca un número inventado.
 */
@Composable
internal fun CpuRamGauges(modifier: Modifier = Modifier) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var cpuPct by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<Int?>(null)
    }
    var ramPct by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf<Int?>(null)
    }
    var ramGb by androidx.compose.runtime.remember {
        androidx.compose.runtime.mutableStateOf("")
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        var lastCpu = android.os.Process.getElapsedCpuTime()
        var lastWall = android.os.SystemClock.elapsedRealtime()
        while (true) {
            kotlinx.coroutines.delay(1000)
            val cpu = android.os.Process.getElapsedCpuTime()
            val wall = android.os.SystemClock.elapsedRealtime()
            cpuPercent(
                cpu - lastCpu, wall - lastWall,
                Runtime.getRuntime().availableProcessors(),
            )?.let { cpuPct = it }
            lastCpu = cpu; lastWall = wall
            val am = ctx.getSystemService(android.app.ActivityManager::class.java)
            val mi = android.app.ActivityManager.MemoryInfo()
            am?.getMemoryInfo(mi)
            ramPct = ramPercent(mi.totalMem, mi.availMem)
            ramGb = if (mi.totalMem > 0) "%.1f / %.1f GB".format(
                (mi.totalMem - mi.availMem) / 1073741824.0,
                mi.totalMem / 1073741824.0,
            ) else tr("sin datos")
        }
    }
    @Composable
    fun Gauge(label: String, pct: Int?, detail: String) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                val track = MiuixTheme.colorScheme.secondaryContainer
                val arc = MiuixTheme.colorScheme.primary
                androidx.compose.foundation.Canvas(
                    Modifier.padding(2.dp)
                        .size(96.dp),
                ) {
                    drawArc(
                        track, 135f, 270f, false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 10f),
                    )
                    if (pct != null) drawArc(
                        arc, 135f, 270f * pct.coerceIn(0, 100) / 100f, false,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 10f),
                    )
                }
                Text(
                    if (pct != null) "$pct %" else "—",
                    fontSize = persFontSize(17f),
                    fontWeight = persFontWeight(FontWeight.SemiBold),
                )
            }
            Text(
                label, fontSize = persFontSize(14f),
                fontWeight = persFontWeight(FontWeight.SemiBold),
            )
            Text(detail, fontSize = persFontSize(11f), color = Dim)
        }
    }
    Row(modifier.fillMaxWidth()) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Gauge(
                "CPU", cpuPct,
                if (cpuPct != null) tr("proceso MicMask") else tr("sin datos"),
            )
        }
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Gauge("RAM", ramPct, if (ramGb.isEmpty()) tr("sin datos") else ramGb)
        }
    }
}
