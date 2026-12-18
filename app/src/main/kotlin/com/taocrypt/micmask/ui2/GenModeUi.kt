package com.taocrypt.micmask.ui2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.taocrypt.micmask.gen.GenCache
import com.taocrypt.micmask.gen.GenEstimate
import com.taocrypt.micmask.gen.GenMode
import com.taocrypt.micmask.gen.GenRoute
import com.taocrypt.micmask.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text

/** Tiempo estimado legible, honesto: «~2 min» o «~45 s», nunca exacto. */
internal fun genEstimateLabel(ms: Long): String {
    val sec = (ms / 1000).coerceAtLeast(1)
    return if (sec < 90) tr("界面：~{0} s", sec)
    else tr("界面：~{0} min", (sec + 30) / 60)
}

/**
 * No. 41 punto 6: aviso honesto antes de una generación larga, con tiempo
 * y gasto estimado y elección Calidad/Velocidad. La diferencia visible:
 * Calidad suena más como la persona (consonantes y naturalidad);
 * Velocidad suena bien, pero un poco más plana. Sin % de batería inventado.
 */
@Composable
internal fun GenModeDialog(
    route: GenRoute,
    units: Int,
    detail: String,
    onPick: (GenMode) -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    val qualityMs = remember(route, units) {
        GenEstimate.estimateMs(route, GenMode.QUALITY, units,
            GenCache.measuredMsPerUnit(ctx, route, GenMode.QUALITY))
    }
    val speedMs = remember(route, units) {
        GenEstimate.estimateMs(route, GenMode.SPEED, units,
            GenCache.measuredMsPerUnit(ctx, route, GenMode.SPEED))
    }
    WindowDialog(
        show = true,
        title = tr("界面：Generación larga"),
        summary = detail,
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                tr("界面：Esto va a tardar y gastar batería. Elige cómo generarlo. La diferencia se nota sobre todo en consonantes y naturalidad: Calidad suena más como la persona; Velocidad suena bien, pero un poco más plana."),
                fontSize = persFontSize(14f), color = Dim,
                textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth(),
            )
            Text(
                tr("界面：Calidad: más pasos de procesamiento, voz más fiel y natural, pero más lenta y más batería. Tiempo estimado {0}, gasto mayor.",
                    genEstimateLabel(qualityMs)),
                fontSize = persFontSize(14f), color = Dim,
                textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth(),
            )
            Text(
                tr("界面：Velocidad: menos pasos, termina antes y gasta menos, con una voz algo menos fina. Tiempo estimado {0}, gasto menor.",
                    genEstimateLabel(speedMs)),
                fontSize = persFontSize(14f), color = Dim,
                textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth(),
            )
            Text(
                tr("界面：Si pides exactamente lo mismo otra vez, se entrega lo guardado al instante sin reprocesar."),
                fontSize = persFontSize(14f), color = Dim,
                textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(tr("界面：Calidad"), onClick = { onPick(GenMode.QUALITY) },
                    modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                TextButton(tr("界面：Velocidad"), onClick = { onPick(GenMode.SPEED) },
                    modifier = Modifier.weight(1f))
            }
            TextButton(tr("界面：Cancelar"), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}

/**
 * No. 41 punto 5: vaciar la caché de resultados desde Ajustes, con tamaño
 * y conteo reales medidos en el teléfono. No toca voces, modelos ni
 * samples originales descargados.
 */
@Composable
internal fun GenCachePreference() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var sizeBytes by remember { mutableLongStateOf(-1L) }
    var count by remember { mutableLongStateOf(-1L) }
    var ask by remember { mutableStateOf(false) }
    var freedMsg by remember { mutableStateOf<String?>(null) }

    suspend fun refresh() {
        val (size, n) = withContext(Dispatchers.IO) {
            GenCache.totalSizeBytes(ctx) to GenCache.totalCount(ctx)
        }
        sizeBytes = size; count = n.toLong()
    }
    LaunchedEffect(Unit) { refresh() }

    val sizeLabel = when {
        sizeBytes < 0 -> tr("界面：midiendo…")
        sizeBytes < 1024 * 1024 -> tr("界面：{0} KB", sizeBytes / 1024)
        else -> tr("界面：{0} MB", "%.1f".format(sizeBytes / 1048576.0))
    }
    ArrowPreference(
        title = tr("界面：Caché de resultados"),
        summary = freedMsg ?: tr(
            "界面：{0} resultados guardados · {1}. Pedir exactamente lo mismo se entrega al instante sin reprocesar. Toca para vaciarla; no borra voces, modelos ni samples originales.",
            if (count < 0) "…" else count.toString(), sizeLabel),
        onClick = { if (sizeBytes > 0) ask = true },
    )
    if (ask) {
        WindowDialog(
            show = true,
            title = tr("界面：Vaciar caché de resultados"),
            summary = tr("界面：Se borran {0} resultados guardados ({1}). La próxima vez habrá que generarlos otra vez. No se borran voces, modelos ni samples originales descargados.",
                count.toString(), sizeLabel),
            onDismissRequest = { ask = false },
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(tr("界面：Cancelar"), onClick = { ask = false },
                    modifier = Modifier.weight(1f))
                TextButton(tr("界面：Vaciar"), onClick = {
                    ask = false
                    scope.launch {
                        val freed = withContext(Dispatchers.IO) { GenCache.clearAll(ctx) }
                        freedMsg = tr("界面：Caché vaciada: {0} MB liberados.",
                            "%.1f".format(freed / 1048576.0))
                        refresh()
                    }
                }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
}
