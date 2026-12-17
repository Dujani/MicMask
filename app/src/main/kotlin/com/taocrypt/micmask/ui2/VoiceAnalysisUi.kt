package com.taocrypt.micmask.ui2

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Análisis de voz (fase 16) en «Extraer timbre»: paquete descargable opcional
 * (Whisper reutilizado + CAM++), idioma, acento probable top-3 corregible,
 * timbre, tono, ritmo, perfil guardable/activable/exportable en ZIP y
 * similitud A/B contra perfiles guardados. Todo en el teléfono.
 */
@Composable
internal fun VoiceAnalysisCard(vm: MainViewModel) {
    val stage by vm.vaStage.collectAsStateWithLifecycle()
    val progress by vm.vaProgress.collectAsStateWithLifecycle()
    val result by vm.vaResult.collectAsStateWithLifecycle()
    val msg by vm.vaMsg.collectAsStateWithLifecycle()
    val profiles by vm.vaProfiles.collectAsStateWithLifecycle()
    val activeId by vm.vaActiveId.collectAsStateWithLifecycle()
    val extracted by vm.mvxResult.collectAsStateWithLifecycle()
    val busy = stage != null
    val packReady = remember(stage, msg) { vm.vaPackReady() }
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { vm.vaRefreshProfiles() }

    var exportId by remember { mutableStateOf<String?>(null) }
    var exportCurrent by remember { mutableStateOf(false) }
    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")) { uri ->
            val data = when {
                exportCurrent -> vm.vaExportZip(null)
                exportId != null -> vm.vaExportZip(exportId)
                else -> null
            }
            exportCurrent = false; exportId = null
            if (uri != null && data != null) {
                runCatching {
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(data.second) }
                }.onSuccess { vm.toast(tr("Perfil exportado en ZIP")) }
                    .onFailure { vm.toast(tr("失败：{0}", it.message)) }
            }
        }

    Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(tr("Análisis de voz (idioma, acento probable y timbre)"), fontWeight = FontWeight.Medium)
            Text(
                if (packReady) tr("Paquete de análisis descargado (Whisper + CAM++, {0} MB). Analiza en el teléfono, sin subir el audio.",
                    "%.0f".format(vm.vaPackBytes() / 1048576.0))
                else tr("Paquete opcional de {0} MB: reutiliza el Whisper de traducción si ya está y añade CAM++ para el timbre. Solo se descarga lo que falta.",
                    "%.0f".format(vm.vaPackMissingBytes() / 1048576.0)),
                fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
            if (busy) {
                Spacer(Modifier.height(10.dp))
                Text(stage ?: "", fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                if (progress >= 0f) LinearProgressIndicator(progress = progress)
                else LinearProgressIndicator()
                if (progress >= 0f) Text("${(progress * 100).toInt()}%", fontSize = 14.sp, color = Dim)
                Text(tr("取消"), Modifier.padding(top = 6.dp).clip(RoundedCornerShape(6.dp))
                    .clickable { vm.vaCancelJob() }.padding(vertical = 4.dp),
                    fontSize = 14.sp, color = MiuixTheme.colorScheme.primary)
            } else Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!packReady) TextButton(tr("Descargar paquete de análisis"),
                    onClick = { vm.vaDownloadPack() }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary())
                else TextButton(tr("Analizar voz extraída"), onClick = { vm.vaAnalyze() },
                    enabled = extracted != null, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary())
            }
            if (packReady && extracted == null && !busy)
                Text(tr("Primero extrae una voz (audio, vídeo o grabación) y luego analízala aquí."),
                    fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
            msg?.let { Text(it, fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 8.dp)) }

            result?.let { r ->
                var name by remember(r) { mutableStateOf("") }
                var consent by remember(r) { mutableStateOf(vm.mvxConsented()) }
                var corrected by remember(r) { mutableStateOf("") }
                Spacer(Modifier.height(12.dp))
                Text(tr("Resultado del análisis"), fontWeight = FontWeight.Medium)
                Text(tr("Idioma (Whisper): {0}", r.language.ifBlank { tr("no detectado") }),
                    fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                if (r.transcript.isNotBlank())
                    Text(tr("Transcripción: {0}", r.transcript), fontSize = 14.sp, color = Dim,
                        modifier = Modifier.padding(top = 2.dp))
                // Fase 17: botón a todo ancho, mismo tamaño que «Analizar voz
                // extraída»; muestra solo el acento más cercano y despliega
                // todos los probables ordenados por cercanía al tocarlo.
                val ranked = remember(r) {
                    com.taocrypt.micmask.analysis.VoiceAnalysis.accentRanked(
                        r.language, r.transcript, r.rhythm, r.pitch)
                }
                var accentOpen by remember(r) { mutableStateOf(false) }
                val closest = ranked.firstOrNull { it.code == corrected } ?: ranked.firstOrNull()
                Spacer(Modifier.height(10.dp))
                TextButton(
                    tr("Acento probable: {0} · {1}%",
                        closest?.let { com.taocrypt.micmask.analysis.VoiceAnalysis.accentName(it.code) } ?: "—",
                        ((closest?.confidence ?: 0f) * 100).toInt()),
                    onClick = { accentOpen = !accentOpen },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary())
                if (accentOpen) {
                    Text(tr("Acentos probables ordenados por cercanía a tu voz (heurística, no es una certeza). Toca uno para corregirlo; tu corrección es la que se guarda."),
                        fontSize = 11.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
                    ranked.forEach { g ->
                        val sel = g.code == (closest?.code ?: "")
                        Text("${if (sel) "●" else "○"} ${com.taocrypt.micmask.analysis.VoiceAnalysis.accentName(g.code)} · ${(g.confidence * 100).toInt()}%",
                            fontSize = 14.sp,
                            color = if (sel) MiuixTheme.colorScheme.primary else Dim,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                                .clickable { corrected = g.code }.padding(vertical = 3.dp, horizontal = 4.dp))
                    }
                }
                r.pitch?.let { p ->
                    Text(tr("Tono: mediana {0} Hz (rango habitual {1}–{2} Hz)",
                        "%.0f".format(p.medianHz), "%.0f".format(p.p10Hz), "%.0f".format(p.p90Hz)),
                        fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                }
                r.rhythm?.let { rh ->
                    Text(tr("Ritmo: {0} sílabas/s aprox. · pausas {1}% del tramo",
                        "%.1f".format(rh.syllablesPerSec), "%.0f".format(rh.pauseRatio * 100)),
                        fontSize = 14.sp, modifier = Modifier.padding(top = 2.dp))
                }
                Text(tr("Timbre: embedding CAM++ de {0} dimensiones, listo para comparar A/B y guardar en el perfil.",
                    r.embedding.size), fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 2.dp))

                if (profiles.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Text(tr("Similitud A/B con perfiles guardados:"), fontSize = 14.sp)
                    profiles.forEach { p ->
                        val sim = vm.vaSimilarity(p)
                        Text("· ${p.name}: ${sim?.let { "%.0f%%".format(it * 100) } ?: "—"}" +
                            if (p.id == activeId) " · " + tr("activo") else "",
                            fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 2.dp))
                    }
                }

                Spacer(Modifier.height(10.dp))
                TextField(value = name, onValueChange = { name = it.take(40) },
                    label = tr("Nombre del perfil"), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                    .clickable { consent = !consent }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(state = ToggleableState(consent), onClick = { consent = !consent })
                    Text(tr("我确认只提取我本人或已取得声音本人同意的声音"), fontSize = 14.sp,
                        modifier = Modifier.padding(start = 8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(tr("Guardar perfil"),
                        onClick = { vm.vaSaveProfile(name, consent, corrected) },
                        enabled = name.isNotBlank() && consent, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                    TextButton(tr("Exportar ZIP"), onClick = {
                        exportCurrent = true
                        exporter.launch(com.taocrypt.micmask.analysis.VoiceAnalysis.zipFileName(name.ifBlank { "voz" }))
                    }, modifier = Modifier.weight(1f))
                }
            }

            if (profiles.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(tr("Perfiles guardados"), fontWeight = FontWeight.Medium)
                profiles.forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name + if (p.id == activeId) " · " + tr("activo") else "", fontSize = 14.sp)
                            Text("${p.language.ifBlank { "?" }} · ${com.taocrypt.micmask.analysis.VoiceAnalysis.accentName(p.accent)}", fontSize = 11.sp, color = Dim)
                        }
                        if (p.id != activeId) TextButton(tr("Activar"), onClick = { vm.vaActivateProfile(p.id) })
                        TextButton(tr("ZIP"), onClick = {
                            exportId = p.id
                            exporter.launch(com.taocrypt.micmask.analysis.VoiceAnalysis.zipFileName(p.name))
                        })
                    }
                }
                Text(tr("Activar un perfil lo deja como referencia de similitud A/B; no sustituye a la voz MeanVC2 guardada."),
                    fontSize = 11.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}
