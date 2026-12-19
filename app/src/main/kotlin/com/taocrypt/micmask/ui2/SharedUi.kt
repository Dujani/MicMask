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

