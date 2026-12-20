package com.taocrypt.micmask.ui2

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.voicedl.VoiceDownloadJob
import com.taocrypt.micmask.voicedl.VoiceDownloadNet
import com.taocrypt.micmask.voicedl.VoiceDownloads
import com.taocrypt.micmask.voicedl.VoiceJobState
import com.taocrypt.micmask.voicedl.VoiceStopRequest
import com.taocrypt.micmask.voicedl.formatVoiceSize
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.basic.Text

/**
 * Barras de descargas de voces (fase 24), reutilizables en Descargar voces
 * y en Voz: la cola vive fuera de la pantalla (segundo plano persistente),
 * así que estas barras solo observan su estado sincronizado. Si se pasa
 * [vm], registra el instalador con ese ViewModel (queda registrado aunque
 * se salga de la pantalla). Sin trabajos no ocupa espacio.
 */
@Composable
internal fun VoiceDownloadBars(vm: MainViewModel? = null, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val queue = remember { VoiceDownloads.init(ctx) }
    LaunchedEffect(vm) {
        if (vm != null) {
            VoiceDownloads.setInstaller(ctx) { voice, files, samples ->
                installDownloadedVoice(vm, voice, files, samples)
            }
        }
    }
    val jobs by queue.jobs.collectAsState()
    if (jobs.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        jobs.forEach { job -> VoiceDownloadBar(job, jobs) }
    }
}

/**
 * Instalador para la cola: importa con el flujo validado activando la voz
 * nueva, esperando a que no haya otra importación en curso. La cola ya
 * garantiza un solo instalador a la vez; aquí se respeta además el flag
 * `importing` del ViewModel (otra importación manual puede estar corriendo
 * y importModelFiles se ignoraría en silencio).
 */
internal suspend fun installDownloadedVoice(
    vm: MainViewModel,
    remote: com.taocrypt.micmask.voicedl.RemoteVoice,
    files: List<File>,
    sampleFiles: List<File> = emptyList(),
) {
    if (files.isEmpty()) return
    val ctx: android.content.Context = vm.getApplication()
    val voicesBefore = com.taocrypt.micmask.ModelStore.voices(ctx).toSet()
    var attempts = 0
    while (true) {
        while (vm.state.value.importing) delay(200)
        vm.importModelFiles(files.map { Uri.fromFile(it) }, activateNewVoice = true)
        // importModelFiles pone importing=true al arrancar su corrutina;
        // esperar a verlo para no dar por instalada una importación que
        // otra ganó en la carrera entre la comprobación y la llamada.
        val started = withTimeoutOrNull(3_000) {
            while (!vm.state.value.importing) delay(30)
            true
        } == true
        if (started) {
            while (vm.state.value.importing) delay(200)
            // No. 38: guardar los samples originales descargados de la
            // fuente (y el audio que trajera el ZIP) para la voz instalada,
            // declarando su origen. Sin samples no se inventa nada.
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val installed = com.taocrypt.micmask.ModelStore.voices(ctx)
                val newOnes = installed.filter { it !in voicesBefore }
                // No. 58: nunca la voz activa como respaldo. Si no se
                // identifica la instalada, los originales NO se asignan
                // a otra voz (antes podían caer en la anterior, p. ej.
                // Toji, y al cambiar de voz dejaban de funcionar).
                val target = newOnes.singleOrNull()
                    ?: installed.filter {
                        com.taocrypt.micmask.samples.OfficialSamples.matchesName(it, remote.name)
                    }.singleOrNull()
                if (target != null) {
                    val zipTmp = File(ctx.cacheDir, "official-samples-zip/" +
                        com.taocrypt.micmask.samples.OfficialSamples.voiceDirName(target))
                    zipTmp.deleteRecursively(); zipTmp.mkdirs()
                    val fromZip = files.flatMap { f ->
                        com.taocrypt.micmask.samples.OfficialSamples.extractFromZip(f, zipTmp)
                    }
                    val origin = listOf(remote.sourceLabel, remote.pageUrl ?: remote.directUrl ?: "")
                        .filter { it.isNotBlank() }.joinToString(" · ")
                    com.taocrypt.micmask.samples.OfficialSamples.saveSource(ctx, target, remote)
                    com.taocrypt.micmask.samples.OfficialSamples.save(
                        ctx, target, sampleFiles + fromZip, origin)
                }
            }
            return
        }
        // No arrancó: o otra importación se adelantó (reintentar tras ella)
        // o terminó tan rápido que no se vio el flag. Como mucho 3 intentos
        // para no reimportar en bucle; reimportar lo mismo es inocuo.
        attempts++
        if (attempts >= 3) return
    }
}

@Composable
private fun VoiceDownloadBar(job: VoiceDownloadJob, all: List<VoiceDownloadJob>) {
    val ctx = LocalContext.current
    val shape = persShape()
    Box(
        Modifier.fillMaxWidth().futuristicSurface(shape)
            .border(persBorderWidth(), persColors().contour.copy(alpha = 0.55f), shape).padding(14.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    job.voice.name, fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold),
                    color = DesignText, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                job.percent?.takeIf {
                    job.state == VoiceJobState.DOWNLOADING || job.state == VoiceJobState.PAUSED
                }?.let {
                    Text("$it%", fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignGreen)
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                voiceJobStatusText(job, all), fontSize = persFontSize(14f),
                color = if (job.state == VoiceJobState.ERROR) DesignRed else DesignMuted,
            )
            Spacer(Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = when (job.state) {
                    VoiceJobState.DONE -> 1f
                    VoiceJobState.INSTALLING -> null
                    VoiceJobState.QUEUED ->
                        if (job.doneBytes > 0) job.percent?.let { it / 100f } ?: 0f else 0f
                    else -> job.percent?.let { it / 100f }
                },
            )
            val stopping = job.stopRequest != VoiceStopRequest.NONE
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (job.state) {
                    VoiceJobState.QUEUED, VoiceJobState.DOWNLOADING -> {
                        TextButton(
                            tr("界面：Pausar"), enabled = !stopping,
                            onClick = { VoiceDownloads.pause(job.id) },
                        )
                        TextButton(
                            tr("界面：Cancelar"), enabled = job.stopRequest != VoiceStopRequest.CANCEL,
                            onClick = { VoiceDownloads.cancel(job.id) },
                        )
                    }
                    VoiceJobState.PAUSED -> {
                        TextButton(tr("界面：Reanudar"), onClick = { VoiceDownloads.resume(job.id) })
                        TextButton(tr("界面：Cancelar"), onClick = { VoiceDownloads.cancel(job.id) })
                    }
                    VoiceJobState.INSTALLING -> {
                        if (job.installQueued) {
                            TextButton(
                                tr("界面：Cancelar"),
                                onClick = { VoiceDownloads.cancel(job.id) },
                            )
                        }
                    }
                    VoiceJobState.DONE -> {
                        TextButton(tr("Quitar"), onClick = { VoiceDownloads.dismiss(job.id) })
                    }
                    VoiceJobState.ERROR -> {
                        job.pageUrl?.let { url ->
                            TextButton(tr("Abrir ficha"), onClick = { openUrl(ctx, url) })
                        }
                        TextButton(tr("Reintentar"), onClick = { VoiceDownloads.retry(job.id) })
                        TextButton(tr("Quitar"), onClick = { VoiceDownloads.dismiss(job.id) })
                    }
                }
            }
        }
    }
}

/** Texto de estado de un trabajo: estado + % + bytes reales. */
internal fun voiceJobStatusText(job: VoiceDownloadJob, all: List<VoiceDownloadJob>): String {
    val done = formatVoiceSize(job.doneBytes, exact = true) ?: "0.0 MB"
    val total = formatVoiceSize(job.totalBytes, exact = true)
    val bytes = if (total != null) {
        tr("界面：{0} de {1}", done, total)
    } else {
        tr("界面：{0} descargados", done)
    }
    return when (job.state) {
        VoiceJobState.QUEUED -> {
            val position = all.filter { it.state == VoiceJobState.QUEUED }
                .sortedBy { it.seq }.indexOfFirst { it.id == job.id } + 1
            if (job.doneBytes > 0) tr("界面：En cola (nº {0}) · {1}", position, bytes)
            else tr("界面：En cola (nº {0})", position)
        }
        VoiceJobState.DOWNLOADING -> when (job.stopRequest) {
            VoiceStopRequest.PAUSE -> tr("界面：Pausando… · {0}", bytes)
            VoiceStopRequest.CANCEL -> tr("界面：Cancelando…")
            VoiceStopRequest.NONE -> tr("界面：Descargando · {0}", bytes)
        }
        VoiceJobState.PAUSED -> tr("界面：En pausa · {0}", bytes)
        VoiceJobState.INSTALLING ->
            if (job.installQueued) tr("界面：Descargada · esperando para instalar…")
            else tr("界面：Instalando y activando si es nueva…")
        VoiceJobState.DONE -> tr("界面：Descarga e importación terminadas · {0}", bytes)
        VoiceJobState.ERROR -> voiceJobErrorText(job)
    }
}

/** Mensaje de error del trabajo, reutilizando los textos ya traducidos. */
internal fun voiceJobErrorText(job: VoiceDownloadJob): String {
    if (job.errorInstalling) {
        return tr("界面：No se pudo instalar la voz descargada: {0}", job.errorMessage ?: "")
    }
    return when (job.errorKind) {
        VoiceDownloadNet.ErrorKind.MEGA ->
            tr("Esa voz está alojada en MEGA y MicMask no puede descargarla directamente. Abre la ficha, descárgala desde allí y luego impórtala con Importar ZIP.")
        VoiceDownloadNet.ErrorKind.HTML_PAGE ->
            tr("La fuente devolvió una página web en vez del archivo (puede pedir confirmación o haber cambiado). Abre la ficha para descargarla manualmente e impórtala con Importar ZIP.")
        VoiceDownloadNet.ErrorKind.SIZE_MISMATCH ->
            tr("La descarga no coincide con el tamaño publicado por la fuente ({0} bytes esperados, {1} recibidos). No se importó nada.", job.errorExpected, job.errorActual)
        VoiceDownloadNet.ErrorKind.SHA_MISMATCH ->
            tr("La descarga no coincide con el SHA-256 publicado por la fuente. No se importó nada.")
        VoiceDownloadNet.ErrorKind.NO_LINK ->
            tr("No se encontró un enlace de descarga en la ficha. Abre la ficha para verla.")
        else -> tr("Error de la fuente o de red: {0}", job.errorMessage ?: "")
    }
}
