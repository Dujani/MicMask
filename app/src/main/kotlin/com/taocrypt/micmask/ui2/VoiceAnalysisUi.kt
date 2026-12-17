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
import com.taocrypt.micmask.analysis.AnalysisModels
import com.taocrypt.micmask.analysis.LocalAnalysisModels
import com.taocrypt.micmask.analysis.VoiceAnalysis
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
 * Extraer voz (fases 16-18): botones «Analizar voz extraída» y «Agregar IA
 * localmente» debajo de Grabadora flotante; descripción de recomendables
 * arriba de Whisper, separada de los botones; tarjetas de motores uno por
 * uno arriba del Codificador de hablante. El análisis usa a la vez todos
 * los motores descargados (y los locales compatibles).
 */
@Composable
internal fun VoiceAnalysisButtonsCard(vm: MainViewModel) {
    val stage by vm.vaStage.collectAsStateWithLifecycle()
    val progress by vm.vaProgress.collectAsStateWithLifecycle()
    val result by vm.vaResult.collectAsStateWithLifecycle()
    val msg by vm.vaMsg.collectAsStateWithLifecycle()
    val profiles by vm.vaProfiles.collectAsStateWithLifecycle()
    val activeId by vm.vaActiveId.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val busy = stage != null
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(stage, msg) { if (stage == null) tick++ }
    val localPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) vm.vaImportLocalModel(uri) }

    Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp)) {
        Column(Modifier.padding(16.dp)) {
            TextButton(tr("Analizar voz extraída"), onClick = { vm.vaAnalyze() },
                enabled = !busy, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary())
            Spacer(Modifier.height(8.dp))
            TextButton(tr("Agregar IA localmente"),
                onClick = { localPicker.launch(arrayOf("*/*")) },
                enabled = !busy, modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary())
            if (busy) {
                Spacer(Modifier.height(10.dp))
                Text(stage ?: "", fontSize = 14.sp)
                Spacer(Modifier.height(6.dp))
                if (progress >= 0f) LinearProgressIndicator(progress = progress) else LinearProgressIndicator()
                Text(tr("取消"), Modifier.padding(top = 6.dp).clip(RoundedCornerShape(6.dp))
                    .clickable { vm.vaCancelJob() }.padding(vertical = 4.dp),
                    fontSize = 14.sp, color = MiuixTheme.colorScheme.primary)
            }
            msg?.let { Text(it, fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 8.dp)) }

            result?.let { r ->
                var corrected by remember(r) { mutableStateOf(r.accentTop3.firstOrNull()?.code ?: "") }
                var expanded by remember(r) { mutableStateOf(false) }
                val ranked = remember(r) { VoiceAnalysis.accentRanked(r.language, r.transcript, r.rhythm, r.pitch) }
                val top = ranked.firstOrNull { it.code == corrected } ?: ranked.firstOrNull()
                Spacer(Modifier.height(10.dp))
                if (r.enginesUsed.isNotEmpty())
                    Text(tr("Motores usados: {0}", r.enginesUsed.joinToString(", ")),
                        fontSize = 14.sp, color = Dim)
                if (top != null) {
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        tr("Acento probable: {0} · {1}%", VoiceAnalysis.accentName(top.code),
                            (top.confidence * 100).toInt()),
                        onClick = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                    if (expanded) {
                        Text(tr("Acentos probables ordenados por cercanía a la voz analizada (heurística, no certeza). Toca uno para corregirlo."),
                            fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
                        for (g in ranked) {
                            val sel = g.code == corrected
                            Text((if (sel) "● " else "○ ") + VoiceAnalysis.accentName(g.code) +
                                " · " + (g.confidence * 100).toInt() + "%",
                                fontSize = 17.sp,
                                color = if (sel) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp))
                                    .clickable { corrected = g.code }.padding(vertical = 6.dp))
                        }
                    }
                }
                var name by remember(r) { mutableStateOf("") }
                var consent by remember(r) { mutableStateOf(false) }
                Spacer(Modifier.height(10.dp))
                TextField(value = name, onValueChange = { name = it.take(40) },
                    label = tr("Nombre del perfil de voz"), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).clickable { consent = !consent }
                    .padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(state = ToggleableState(consent), onClick = { consent = !consent })
                    Text(tr("Tengo autorización de la persona dueña de esta voz"), fontSize = 17.sp,
                        modifier = Modifier.padding(start = 8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(tr("Guardar perfil"), enabled = name.isNotBlank() && consent && r.embedding.isNotEmpty(),
                        onClick = { vm.vaSaveProfile(name, consent, corrected) }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                    TextButton(tr("Exportar ZIP"), onClick = {
                        vm.vaExportZip(null)?.let { (fileName, bytes) ->
                            runCatching {
                                val uri = android.net.Uri.parse("content://com.android.externalstorage.documents/document/primary%3ADownload%2F$fileName")
                                ctx.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            }
                        }
                    }, modifier = Modifier.weight(1f))
                }
            }

            if (profiles.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                for (p in profiles) {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontSize = 17.sp)
                            Text(VoiceAnalysis.accentName(p.accent), fontSize = 14.sp, color = Dim)
                        }
                        if (p.id == activeId) Text(tr("Activo"), fontSize = 14.sp, color = MiuixTheme.colorScheme.primary)
                        else TextButton(tr("Usar como referencia"), onClick = { vm.vaActivateProfile(p.id) })
                    }
                }
            }
        }
    }
    val localReport by vm.vaLocalReport.collectAsStateWithLifecycle()
    localReport?.let { report ->
        top.yukonga.miuix.kmp.window.WindowDialog(show = true, title = tr("IA local: compatibilidad"),
            onDismissRequest = { vm.vaDismissLocalReport() }) {
            Column {
                Text(report, fontSize = 14.sp)
                Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(tr("取消"), onClick = { vm.vaDismissLocalReport() }, modifier = Modifier.weight(1f))
                    TextButton(tr("Activar"), onClick = { vm.vaActivateLocalModel() }, modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }
    }
    LaunchedEffect(Unit) { vm.vaRefreshProfiles() }
}

@Composable
internal fun VoiceAnalysisModelsCard(vm: MainViewModel) {
    val stage by vm.vaStage.collectAsStateWithLifecycle()
    val progress by vm.vaProgress.collectAsStateWithLifecycle()
    val result by vm.vaResult.collectAsStateWithLifecycle()
    val msg by vm.vaMsg.collectAsStateWithLifecycle()
    val profiles by vm.vaProfiles.collectAsStateWithLifecycle()
    val activeId by vm.vaActiveId.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val busy = stage != null
    var tick by remember { mutableStateOf(0) }
    var whisperDelAsk by remember { mutableStateOf(false) }
    LaunchedEffect(stage, msg) { if (stage == null) tick++ }

    // Descripción de recomendables arriba de Whisper, separada de los botones.
    Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(tr("Modelos recomendables: segmentación sherpa-onnx (pyannote), HuBERT/WavLM como rasgos, SenseVoice solo para emoción (sin español) y Whisper + ECAPA-TDNN para idioma y timbre. OpenVoice V2, Seed-VC, CosyVoice y XTTS clonan con más potencia, pero son de servidor o con licencia limitada: solo entran como paquete ONNX compatible o por servidor, no como descarga directa."),
                fontSize = 14.sp, color = Dim, modifier = Modifier)
        }
    }

    // Tarjetas una por una, en orden: Whisper, ECAPA-TDNN, ResNet, pyannote.
    for (m in AnalysisModels.MODELS) {
        val installed = remember(stage, msg, tick) { vm.vaModelInstalled(m) }
        Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(m.name, fontWeight = FontWeight.Medium)
                Text(tr(m.purposeKey), fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
                Text(
                    if (installed) tr("Descargado ({0})", com.taocrypt.micmask.SizeFmt.of(m.sizeBytes))
                    else tr("Sin descargar ({0}): toca Descargar y se baja dentro de la aplicación",
                        com.taocrypt.micmask.SizeFmt.of(m.sizeBytes)),
                    fontSize = 14.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (!installed && !busy) Text(tr("Descargar"),
                        Modifier.clip(RoundedCornerShape(6.dp)).clickable { vm.vaDownloadModel(m) }.padding(vertical = 4.dp),
                        fontSize = 14.sp, color = MiuixTheme.colorScheme.primary)
                    if (installed && !busy) Text(tr("Eliminar"),
                        Modifier.clip(RoundedCornerShape(6.dp)).clickable { if (m.id == AnalysisModels.Id.WHISPER) whisperDelAsk = true else { vm.vaDeleteModel(m); tick++ } }.padding(vertical = 4.dp),
                        fontSize = 14.sp, color = MiuixTheme.colorScheme.primary)
                }
            }
        }
    }

    // Modelos locales compatibles agregados por el usuario.
    Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp)) {
        Column(Modifier.padding(16.dp)) {
            val locals = remember(stage, msg, tick) { vm.vaLocalModels() }
            for (local in locals) {
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(local.file.name, fontSize = 14.sp)
                        Text(if (local.kind == LocalAnalysisModels.Kind.EMBEDDING)
                            tr("Timbre de la voz (embedding de hablante)") else tr("Segmentos de voz y solapamiento de hablantes"),
                            fontSize = 14.sp, color = Dim)
                    }
                    Text(tr("Eliminar"),
                        Modifier.clip(RoundedCornerShape(6.dp)).clickable { vm.vaDeleteLocalModel(local); tick++ }.padding(vertical = 4.dp),
                        fontSize = 14.sp, color = MiuixTheme.colorScheme.primary)
                }
            }
        }
    }

    if (whisperDelAsk) {
        top.yukonga.miuix.kmp.window.WindowDialog(show = true, title = tr("¿Eliminar Whisper?"),
            summary = tr("Whisper es el mismo modelo que usa Traducción local: al eliminarlo también dejará de estar descargado ahí y habrá que descargarlo otra vez para analizar o traducir. No se borra ninguna voz ni perfil."),
            onDismissRequest = { whisperDelAsk = false }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(tr("取消"), onClick = { whisperDelAsk = false }, modifier = Modifier.weight(1f))
                TextButton(tr("Eliminar"), onClick = { whisperDelAsk = false; vm.vaDeleteModel(AnalysisModels.model(AnalysisModels.Id.WHISPER)); tick++ },
                    modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
    LaunchedEffect(Unit) { vm.vaRefreshProfiles() }
}

