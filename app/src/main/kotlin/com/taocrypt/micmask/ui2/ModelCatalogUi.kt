package com.taocrypt.micmask.ui2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Catálogo de modelos (fase 16) en la pantalla GPT-SoVITS: todos los paquetes
 * descargables con estado real (Descargado / No descargado), peso y botón
 * Descargar solo si falta. La descarga es dentro de la app, con progreso
 * real y reanudación desde el parcial.
 */
@Composable
internal fun ModelCatalogSection(vm: MainViewModel, st: UiState) {
    val catalogDlId by vm.catalogDlId.collectAsStateWithLifecycle()
    val catalogProgress by vm.catalogProgress.collectAsStateWithLifecycle()
    val catalogTick by vm.catalogTick.collectAsStateWithLifecycle()
    val vaStage by vm.vaStage.collectAsStateWithLifecycle()
    val vaProgress by vm.vaProgress.collectAsStateWithLifecycle()
    val mvxStage by vm.mvxStage.collectAsStateWithLifecycle()
    val entries = remember(catalogTick, catalogDlId, st.ttsReady, st.dlId, vaStage, mvxStage) {
        vm.catalogEntries()
    }
    SmallTitle(tr("Catálogo de modelos"))
    Card(Modifier.fillMaxWidth().padding(Pad2)) {
        Column(Modifier.padding(vertical = 8.dp)) {
            entries.forEachIndexed { i, e ->
                if (i > 0) Spacer(Modifier.height(4.dp))
                val downloading = catalogDlId == e.id ||
                    (e.id == com.taocrypt.micmask.models.ModelCatalog.GPT_SOVITS && st.dlId == "tts") ||
                    (e.id == com.taocrypt.micmask.models.ModelCatalog.BASE && st.dlId == "base") ||
                    (e.id == com.taocrypt.micmask.models.ModelCatalog.ANALYSIS && vaStage != null) ||
                    (e.id == com.taocrypt.micmask.models.ModelCatalog.MEANVC2 && mvxStage != null)
                val progress = when {
                    catalogDlId == e.id -> catalogProgress
                    e.id == com.taocrypt.micmask.models.ModelCatalog.ANALYSIS && vaProgress >= 0f -> vaProgress
                    st.dlId != null -> st.dlProgress
                    else -> -1f
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr(e.labelKey), fontSize = 17.sp)
                        Text(
                            (if (e.downloaded) tr("Descargado") else tr("No descargado")) +
                                if (e.bytes > 0) " · " + tr("{0} MB", "%.0f".format(e.bytes / 1048576.0)) else "",
                            fontSize = 14.sp,
                            color = if (e.downloaded) MiuixTheme.colorScheme.primary else Dim)
                        if (downloading && progress >= 0f) {
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(progress = progress)
                            Text("${(progress * 100).toInt()}%", fontSize = 14.sp, color = Dim)
                        }
                    }
                    if (e.canDownload && !downloading) {
                        TextButton(tr("下载"), onClick = { vm.catalogDownload(e.id) },
                            colors = ButtonDefaults.textButtonColorsPrimary())
                    } else if (downloading) {
                        Text(tr("下载中…"), fontSize = 14.sp, color = Dim,
                            fontWeight = FontWeight.Medium, modifier = Modifier.padding(end = 8.dp))
                    }
                }
            }
            Text(tr("Todo se descarga dentro de la aplicación con progreso real; si se corta, se reanuda desde lo ya bajado. Lo ya descargado no se vuelve a bajar."),
                fontSize = 11.sp, color = Dim, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
        }
    }
}
