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
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Catálogo de modelos (fase 16) en la pantalla GPT-SoVITS: todos los paquetes
 * descargables con estado real (Descargado / No descargado), peso y botón
 * Descargar solo si falta. La descarga es dentro de la app, con progreso
 * real y reanudación desde el parcial.
 */
@Composable
internal fun ModelCatalogSection(vm: MainViewModel, st: UiState) {
    val catalogDownloads by vm.catalogDownloads.collectAsStateWithLifecycle()
    val catalogTick by vm.catalogTick.collectAsStateWithLifecycle()
    val vaStage by vm.vaStage.collectAsStateWithLifecycle()
    val vaProgress by vm.vaProgress.collectAsStateWithLifecycle()
    val mvxStage by vm.mvxStage.collectAsStateWithLifecycle()
    val entries = remember(catalogTick, catalogDownloads.keys, st.ttsReady, st.dlId, vaStage, mvxStage) {
        vm.catalogEntries()
    }
    SmallTitle(tr("Catálogo de modelos"))
    Text(tr("界面：Motores locales por función: descarga varios a la vez dentro de la aplicación, con cola y progreso independiente de cada uno. Lo ya descargado y verificado no se vuelve a bajar; lo no viable dice su causa."),
        Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = persFontSize(14f), color = Dim)
    var lastFunction = ""
    entries.forEach { e ->
        if (e.functionKey.isNotEmpty() && e.functionKey != lastFunction) {
            lastFunction = e.functionKey
            SmallTitle(tr(e.functionKey))
        }
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                val dl = catalogDownloads[e.id]
                val downloading = dl != null ||
                    (e.id == com.taocrypt.micmask.models.ModelCatalog.GPT_SOVITS && st.dlId == "tts") ||
                    (e.id == com.taocrypt.micmask.models.ModelCatalog.BASE && st.dlId == "base") ||
                    (e.id == com.taocrypt.micmask.models.ModelCatalog.ANALYSIS && vaStage != null) ||
                    (e.id == com.taocrypt.micmask.models.ModelCatalog.MEANVC2 && mvxStage != null)
                val progress = when {
                    dl != null -> dl.progress
                    e.id == com.taocrypt.micmask.models.ModelCatalog.ANALYSIS && vaProgress >= 0f -> vaProgress
                    st.dlId != null -> st.dlProgress
                    else -> -1f
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr(e.labelKey), fontSize = persFontSize(17f))
                        Text(
                            (if (e.stateKey.isNotEmpty()) tr(e.stateKey)
                             else if (e.downloaded) tr("Descargado") else tr("No descargado")) +
                                if (e.bytes > 0) " · " + tr("{0} MB", "%.0f".format(e.bytes / 1048576.0)) else "",
                            fontSize = persFontSize(14f),
                            color = if (e.downloaded) MiuixTheme.colorScheme.primary else Dim)
                        val meta = listOfNotNull(
                            if (e.ramMb > 0) tr("RAM estimada {0} MB", e.ramMb) else null,
                            if (e.compatPercent >= 0) tr("Compatibilidad {0}%", e.compatPercent) else null,
                            e.processorKey.takeIf { it.isNotEmpty() },
                            e.license.takeIf { it.isNotEmpty() && it != "—" },
                        ).joinToString(" · ")
                        if (meta.isNotEmpty()) Text(meta, fontSize = persFontSize(11f), color = Dim)
                        if (e.noteKey.isNotEmpty()) Text(tr(e.noteKey), fontSize = persFontSize(11f), color = Dim)
                        if (downloading && progress >= 0f) {
                            Spacer(Modifier.height(4.dp))
                            LinearProgressIndicator(progress = progress)
                            val info = when {
                                dl?.queued == true -> tr("界面：En cola…")
                                dl != null && dl.totalBytes > 0 ->
                                    "${(progress * 100).toInt()}% · " +
                                        dlInfoText(dl.doneBytes, dl.totalBytes, dl.bytesPerSec)
                                else -> "${(progress * 100).toInt()}%"
                            }
                            Text(info, fontSize = persFontSize(14f), color = Dim)
                        }
                    }
                    if (e.canDownload && !downloading) {
                        TextButton(tr("下载"), onClick = { vm.catalogDownload(e.id) },
                            colors = ButtonDefaults.textButtonColorsPrimary())
                    } else if (downloading) {
                        // No. 28: en el mismo sitio y con el mismo diseño que
                        // DESCARGAR aparece CANCELAR; detiene esa descarga y
                        // elimina su parcial sin residuos.
                        TextButton(tr("取消"), onClick = { vm.catalogCancelDownload(e.id) },
                            colors = ButtonDefaults.textButtonColorsPrimary())
                    }
                }
            }
        }
    }
}

/** Fase 22: Recursos y modelos — entornos implementados con estado real y
 *  catálogo descargable dentro de la app. */
@Composable
internal fun ResourcesPage(vm: MainViewModel, st: UiState, open: (String) -> Unit) {
    val on by vm.online.collectAsStateWithLifecycle()
    val cl by vm.cloud.collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(Unit) { vm.onRefresh(); vm.clRefresh() }
    Column(Modifier.fillMaxWidth()) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()
        SmallTitle(tr("界面：Entornos"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(vertical = 8.dp)) {
                @Composable fun env(name: String, state: String, page: String?) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(name, fontSize = persFontSize(17f))
                            Text(state, fontSize = persFontSize(14f), color = Dim)
                        }
                        if (page != null) TextButton(tr("界面：Abrir"), onClick = { open(page) })
                    }
                }
                env("LOCAL", tr("界面：Implementado en el dispositivo"), null)
                env("ONLINE", if (on.hasKey) tr("界面：Con clave") else tr("界面：Sin clave"), "online")
                env(tr("界面：NUBE"), when {
                    cl.mode == "sin-servidor" -> tr("界面：Sin servidor")
                    cl.connected -> tr("界面：Conectado")
                    cl.host.isBlank() -> tr("界面：Sin servidor")
                    else -> tr("界面：Configurado, sin conectar")
                }, "cloud")
                env(tr("界面：AUTOMÁTICO"), tr(com.taocrypt.micmask.AutoEnv.decide(
                    on.blocked, cl.consent || on.consent, on.hasKey, cl.mode, cl.host,
                    cl.connected, cl.latencyMs).reasonKey), "cloud")
            }
        }
        // Descarga sugerida (nunca automática): si faltan modelos base para LOCAL
        val baseMissing = remember(st.dlId) { vm.catalogEntries()
            .any { it.id == com.taocrypt.micmask.models.ModelCatalog.BASE && !it.downloaded } }
        if (baseMissing) Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("界面：Descarga sugerida"), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold))
                Text(tr("界面：Faltan modelos base para LOCAL"), fontSize = persFontSize(14f), color = Dim)
                TextButton(tr("下载"), onClick = {
                    vm.catalogDownload(com.taocrypt.micmask.models.ModelCatalog.BASE) },
                    colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
        ModelCatalogSection(vm, st)
    }
}
