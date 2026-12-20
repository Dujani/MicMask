package com.taocrypt.micmask.ui2

import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.ModelStore
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.gen.GenCache
import com.taocrypt.micmask.gen.GenEstimate
import com.taocrypt.micmask.gen.GenMode
import com.taocrypt.micmask.gen.GenRoute
import com.taocrypt.micmask.samples.VoiceSamples
import com.taocrypt.micmask.tr
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Sección «Samples» (fase 24; No. 25: encima de Paquete de sonidos|Audio
 * local, con el aviso de modelos base y Descargar de nuevo también encima): samples
 * propios de la voz activa (st.liveVoice), hablados/cantados × masculina/
 * femenina × tonos -16..+16, generados localmente con el modelo RVC y
 * cacheados por voz (ver [VoiceSamples]). Reproductor con posición/duración,
 * «Usar esta voz», calidad medida /5 con el mejor de cada grupo marcado ★,
 * reproducir al seleccionar tono y selección múltiple con reproducción en orden.
 */
internal fun LazyListScope.voiceSamplesSection(vm: MainViewModel, st: UiState) {
    item(key = "voice_samples") { VoiceSamplesCard(vm, st) }
}

private fun pitchLabel(p: Int) = if (p > 0) "+$p" else "$p"

private fun kindLabel(k: VoiceSamples.Kind) = when (k) {
    VoiceSamples.Kind.SPEAKING -> tr("界面：Hablados")
    VoiceSamples.Kind.SINGING -> tr("界面：Cantados")
}

private fun sexLabel(s: VoiceSamples.Sex) = when (s) {
    VoiceSamples.Sex.MALE -> tr("界面：Masculina")
    VoiceSamples.Sex.FEMALE -> tr("界面：Femenina")
}

private fun keyLabel(k: VoiceSamples.SampleKey) =
    "${kindLabel(k.kind)} · ${sexLabel(k.sex)} · ${pitchLabel(k.pitch)}"

private fun fmtTime(ms: Int): String = com.taocrypt.micmask.TimeFmt.mSsRoundedMs(ms)

/** Reproductor local de samples: play/pausa, seek y cola en orden. Solo hilo principal. */
private class SamplePlayer {
    private var mp: MediaPlayer? = null
    private var queue: List<Pair<VoiceSamples.SampleKey, File>> = emptyList()
    private var index = 0
    var onTrack: (VoiceSamples.SampleKey?) -> Unit = {}
    var onError: (String) -> Unit = {}

    val playing: Boolean get() = mp?.let { runCatching { it.isPlaying }.getOrDefault(false) } == true
    fun positionMs(): Int = mp?.let { runCatching { it.currentPosition }.getOrDefault(0) } ?: 0
    fun durationMs(): Int = mp?.let { runCatching { it.duration }.getOrDefault(0) } ?: 0

    fun play(items: List<Pair<VoiceSamples.SampleKey, File>>) {
        stopInternal()
        if (items.isEmpty()) return
        queue = items; index = 0
        startCurrent()
    }

    private fun startCurrent() {
        val (key, file) = queue.getOrNull(index) ?: run { onTrack(null); return }
        val p = MediaPlayer()
        try {
            p.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            p.setDataSource(file.absolutePath)
            p.setOnCompletionListener {
                runCatching { p.release() }; if (mp === p) mp = null
                index++
                if (index < queue.size) startCurrent() else { queue = emptyList(); onTrack(null) }
            }
            p.setOnErrorListener { _, what, extra ->
                runCatching { p.release() }; if (mp === p) mp = null
                queue = emptyList(); onTrack(null); onError("MediaPlayer $what/$extra"); true
            }
            p.prepare()
            mp = p
            p.start()
            onTrack(key)
        } catch (t: Throwable) {
            runCatching { p.release() }; if (mp === p) mp = null
            queue = emptyList(); onTrack(null); onError(t.message ?: t.javaClass.simpleName)
        }
    }

    fun togglePause() {
        val p = mp ?: return
        runCatching { if (p.isPlaying) p.pause() else p.start() }
    }

    fun seekTo(ms: Int) { mp?.let { runCatching { it.seekTo(ms.coerceIn(0, durationMs())) } } }

    private fun stopInternal() {
        mp?.let { runCatching { it.stop() }; runCatching { it.release() } }
        mp = null; queue = emptyList(); index = 0
    }

    fun stop() { stopInternal(); onTrack(null) }
}

@Composable
private fun VoiceSamplesCard(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val voice = st.liveVoice

    // Estado sin clave de voz (se reinicia a mano al cambiar) para que la
    // cancelación de la generación anterior siempre alcance su Job; el token
    // evita que una generación vieja pise el estado de la voz nueva.
    var samples by remember { mutableStateOf<Map<VoiceSamples.SampleKey, VoiceSamples.SampleInfo>>(emptyMap()) }
    var availability by remember { mutableStateOf<VoiceSamples.Availability?>(null) }
    var generating by remember { mutableStateOf(false) }
    var doneCount by remember { mutableIntStateOf(0) }
    var currentGen by remember { mutableStateOf<VoiceSamples.SampleKey?>(null) }
    var etaMs by remember { mutableStateOf<Long?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var genJob by remember { mutableStateOf<Job?>(null) }
    var genToken by remember { mutableIntStateOf(0) }

    var selected by remember {
        mutableStateOf(VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, 0))
    }
    var checked by remember { mutableStateOf<Set<VoiceSamples.SampleKey>>(emptySet()) }
    // No. 38: samples originales de la fuente, tal cual.
    var officialFiles by remember { mutableStateOf<List<File>>(emptyList()) }
    var officialOrigin by remember { mutableStateOf<String?>(null) }
    var officialBusy by remember { mutableStateOf(false) }
    var officialPct by remember { mutableStateOf<Int?>(null) }
    var officialMsg by remember { mutableStateOf<String?>(null) }
    var officialCandidates by remember {
        mutableStateOf<List<com.taocrypt.micmask.voicedl.RemoteVoice>>(emptyList())
    }
    // No. 58: token por voz para originales; una descarga/carga de la
    // voz anterior nunca pisa el estado de la voz elegida después.
    var officialToken by remember { mutableIntStateOf(0) }
    var officialTried by remember { mutableStateOf<Set<String>>(emptySet()) }
    var baseTick by remember { mutableIntStateOf(0) }
    // No. 41: modo Calidad/Velocidad recordado y aviso antes de generar largo.
    var genMode by remember { mutableStateOf(GenCache.rememberedMode(ctx)) }
    var askMode by remember { mutableStateOf(false) }
    var regenAll by remember { mutableStateOf(false) }
    var playOnSelect by rememberSaveable { mutableStateOf(true) }
    var multiSelect by rememberSaveable { mutableStateOf(false) }

    val player = remember { SamplePlayer() }
    var playingKey by remember { mutableStateOf<VoiceSamples.SampleKey?>(null) }
    var paused by remember { mutableStateOf(false) }
    var posMs by remember { mutableIntStateOf(0) }
    var durMs by remember { mutableIntStateOf(0) }
    player.onTrack = { k -> playingKey = k; paused = false; if (k != null) selected = k }
    player.onError = { e -> vm.toast(tr("界面：No se pudo reproducir el sample: {0}", e)) }

    LaunchedEffect(playingKey, paused) {
        while (playingKey != null) {
            posMs = player.positionMs(); durMs = player.durationMs()
            delay(200)
        }
        posMs = 0; durMs = 0
    }

    // No. 40: cada original vive en su botón de tono; sin original en ese
    // hueco suena el generado local, etiquetado como tal en el botón.
    val officialByKey = remember(officialFiles) {
        com.taocrypt.micmask.samples.OfficialSamples.assignToKeys(officialFiles)
    }
    fun playKeys(keys: List<VoiceSamples.SampleKey>) {
        val items = keys.mapNotNull { k ->
            officialByKey[k]?.let { k to it } ?: samples[k]?.let { k to it.file }
        }
        if (items.isEmpty()) {
            vm.toast(if (generating) tr("界面：Ese sample aún se está generando…")
                     else tr("界面：Ese sample todavía no existe."))
            return
        }
        player.play(items)
    }

    fun startGeneration(mode: GenMode = genMode) {
        if (generating || voice.isBlank()) return
        val myVoice = voice
        val myMode = mode
        val token = ++genToken
        generating = true; status = null
        genJob = scope.launch {
            suspend fun reload(): Map<VoiceSamples.SampleKey, VoiceSamples.SampleInfo> {
                val c = withContext(Dispatchers.IO) { VoiceSamples.cached(ctx, myVoice, myMode) }
                if (token == genToken) { samples = c; doneCount = c.size }
                return c
            }
            try {
                val r = withContext(Dispatchers.Default) {
                    VoiceSamples.generate(ctx, myVoice, mode = myMode, isCancelled = { !isActive },
                        onProgress = { d, _, cur, eta ->
                            scope.launch(Dispatchers.Main) {
                                if (token == genToken) { doneCount = d; currentGen = cur; etaMs = eta }
                            }
                        },
                        onSample = {
                            scope.launch {
                                val c = withContext(Dispatchers.IO) { VoiceSamples.cached(ctx, myVoice, myMode) }
                                if (token == genToken) { samples = c; doneCount = c.size }
                            }
                        })
                }
                val c = reload()
                if (token == genToken) status =
                    tr("界面：Samples listos: {0}/{1} en caché de esta voz.", c.size, VoiceSamples.TOTAL) +
                        if (r.generated > 0) " " + tr("界面：Generados ahora: {0}.", r.generated) else ""
            } catch (t: VoiceSamples.Cancelled) {
                val c = reload()
                if (token == genToken) status =
                    tr("界面：Generación cancelada. Quedan {0}/{1} samples en caché.", c.size, VoiceSamples.TOTAL)
            } catch (t: CancellationException) {
                // Cancelación manual (mismo token): mostrar la caché parcial.
                // Cambio de voz/salida (token viejo): no tocar el estado nuevo.
                if (token == genToken) {
                    val c = withContext(kotlinx.coroutines.NonCancellable + Dispatchers.IO) {
                        VoiceSamples.cached(ctx, myVoice, myMode)
                    }
                    samples = c; doneCount = c.size
                    status = tr("界面：Generación cancelada. Quedan {0}/{1} samples en caché.", c.size, VoiceSamples.TOTAL)
                }
                throw t
            } catch (t: Throwable) {
                reload()
                if (token == genToken) status =
                    tr("界面：No se pudieron generar los samples: {0}", t.message ?: t.javaClass.simpleName)
            } finally {
                if (token == genToken) { generating = false; currentGen = null; etaMs = null }
            }
        }
    }

    // No. 41 punto 6: si falta mucho, aviso honesto con Calidad/Velocidad;
    // si falta poco, se genera directo con el modo recordado, sin bloquear.
    fun requestGeneration(regen: Boolean = false) {
        if (generating || voice.isBlank()) return
        regenAll = regen
        val missing = if (regen) VoiceSamples.TOTAL else VoiceSamples.TOTAL - samples.size
        if (GenEstimate.isLong(GenRoute.SAMPLES, missing)) askMode = true
        else if (regen) {
            scope.launch {
                withContext(Dispatchers.IO) { VoiceSamples.deleteForVoice(ctx, voice) }
                samples = emptyMap(); doneCount = 0; checked = emptySet()
                startGeneration(genMode)
            }
        } else startGeneration(genMode)
    }

    // Al usar una voz: carga su caché y genera lo que falte; al cambiar de voz
    // se cancela la generación anterior (la caché parcial queda guardada).
    LaunchedEffect(voice) {
        genToken++; officialToken++; genJob?.cancel(); genJob = null
        generating = false; currentGen = null; etaMs = null; status = null
        samples = emptyMap(); doneCount = 0; availability = null
        officialFiles = emptyList(); officialOrigin = null; officialMsg = null
        officialCandidates = emptyList(); officialBusy = false; officialPct = null
        if (voice.isNotBlank()) {
            val myVoice = voice
            val token = officialToken
            val (of, oo, savedSource) = withContext(Dispatchers.IO) {
                Triple(
                    com.taocrypt.micmask.samples.OfficialSamples.list(ctx, myVoice),
                    com.taocrypt.micmask.samples.OfficialSamples.origin(ctx, myVoice),
                    com.taocrypt.micmask.samples.OfficialSamples.loadSource(ctx, myVoice))
            }
            if (token == officialToken) { officialFiles = of; officialOrigin = oo }
            // No. 58: cada voz, al elegirla, busca sus originales sin
            // excepción: primero su fuente guardada; si no tiene, su
            // ficha exacta en el catálogo (una sola vez por voz y
            // sesión). Si la fuente no expone, se declara y quedan los
            // locales etiquetados. Nunca se usan los de otra voz.
            if (of.isEmpty() && myVoice !in officialTried) {
                officialTried = officialTried + myVoice
                officialBusy = true
                scope.launch {
                    val remote = savedSource ?: runCatching {
                        withContext(Dispatchers.IO) {
                            val found = com.taocrypt.micmask.voicedl.VoiceDownloadNet
                                .fetchCatalog(myVoice).voices
                            com.taocrypt.micmask.voicedl.exactVoiceMatches(myVoice, found)
                                .singleOrNull()
                        }
                    }.getOrNull()
                    if (token != officialToken) return@launch
                    if (remote == null) {
                        officialBusy = false
                        officialMsg = tr("界面：La fuente no expone samples originales; abajo quedan los generados localmente.")
                    } else {
                        // downloadOfficial vive en la composición; aquí se
                        // descarga directo con el mismo token de voz.
                        val r = runCatching {
                            withContext(Dispatchers.IO) {
                                com.taocrypt.micmask.samples.OfficialSamples
                                    .downloadFor(ctx, remote, myVoice) { done, total ->
                                        val pct = total?.takeIf { it > 0 }
                                            ?.let { ((done * 100) / it).toInt().coerceIn(0, 99) }
                                        if (pct != null && token == officialToken)
                                            officialPct = maxOf(officialPct ?: 0, pct)
                                    }
                            }
                        }
                        if (token != officialToken) return@launch
                        officialBusy = false; officialPct = null
                        r.onSuccess { n ->
                            officialFiles = withContext(Dispatchers.IO) {
                                com.taocrypt.micmask.samples.OfficialSamples.list(ctx, myVoice)
                            }
                            officialOrigin = withContext(Dispatchers.IO) {
                                com.taocrypt.micmask.samples.OfficialSamples.origin(ctx, myVoice)
                            }
                            officialMsg = if (n > 0)
                                tr("界面：Samples originales descargados: {0}. Se reproducen tal cual, sin convertir.", n)
                            else tr("界面：La fuente no expone samples originales; abajo quedan los generados localmente.")
                        }.onFailure {
                            officialMsg = tr("界面：No se pudieron descargar los samples originales: {0}",
                                it.message ?: it.javaClass.simpleName)
                        }
                    }
                }
            }
        }
        selected = VoiceSamples.SampleKey(VoiceSamples.Kind.SPEAKING, VoiceSamples.Sex.MALE, 0)
        player.stop()
        checked = emptySet()
        if (voice.isBlank()) { availability = VoiceSamples.check(ctx, voice); return@LaunchedEffect }
        val (cached, av) = withContext(Dispatchers.IO) {
            VoiceSamples.cached(ctx, voice, genMode) to VoiceSamples.check(ctx, voice)
        }
        samples = cached; availability = av; doneCount = cached.size
        // Generación larga: no arranca sola; el aviso Calidad/Velocidad
        // sale al tocar Generar samples. Lo corto sigue automático.
        if (av.ready && cached.size < VoiceSamples.TOTAL &&
            !GenEstimate.isLong(GenRoute.SAMPLES, VoiceSamples.TOTAL - cached.size))
            startGeneration(genMode)
        else if (av.ready && cached.size < VoiceSamples.TOTAL)
            status = tr("界面：Faltan {0} samples. Toca Generar samples y elige Calidad o Velocidad.",
                VoiceSamples.TOTAL - cached.size)
        else if (av.ready) status = tr("界面：Samples listos: {0}/{1} en caché de esta voz.", cached.size, VoiceSamples.TOTAL)
    }
    DisposableEffect(Unit) {
        onDispose { genToken++; genJob?.cancel(); player.stop() }
    }

    val primary = MiuixTheme.colorScheme.primary
    Card(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(top = 12.dp, bottom = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(tr("界面：Samples de la voz"), fontSize = persFontSize(19f),
                fontWeight = persFontWeight(FontWeight.SemiBold),
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text(
                if (voice.isBlank()) tr("界面：Sin voz activa")
                else tr("界面：Voz activa: {0}", vm.voiceLabel(voice)),
                fontSize = persFontSize(14f), color = Dim,
            )
            Text(
                tr("界面：Referencia hablada/cantada generada localmente (no es una grabación) y convertida con tu modelo RVC en cada tono. Calidad medida de la señal convertida (nivel, recorte, silencios y envolvente), sobre 5; ★ es el mejor de su grupo."),
                fontSize = persFontSize(14f), color = Dim,
                textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth(),
            )

            // ---- No. 38: samples originales de la fuente, tal cual
            if (voice.isNotBlank()) {
                Text(tr("界面：Samples originales de la fuente"), fontSize = persFontSize(17f),
                    fontWeight = persFontWeight(FontWeight.SemiBold),
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                officialOrigin?.let {
                    Text(tr("界面：Origen: {0}", it), fontSize = persFontSize(13f), color = Dim,
                        textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth())
                }
                if (officialFiles.isEmpty() && !officialBusy && officialCandidates.isEmpty())
                    Text(tr("界面：La fuente no expone samples originales; abajo quedan los generados localmente."),
                        fontSize = persFontSize(14f), color = Dim,
                        textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth())
                if (officialFiles.isNotEmpty()) {
                    Text(tr("界面：Originales asignados a sus botones de tono: {0}. Toca un tono para oír el original; los huecos sin original suenan generados localmente y van etiquetados.",
                        officialByKey.size),
                        fontSize = persFontSize(14f), color = Dim,
                        textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth())
                    val (spoken, sung) = com.taocrypt.micmask.samples.OfficialSamples
                        .coverage(officialFiles)
                    Text(tr("界面：Originales hablados: {0}. Originales cantados: {1}.", spoken, sung) +
                        if (sung == 0) " " + tr("界面：La fuente no expone cantados originales; los cantados quedan generados localmente y etiquetados Local, nunca como Original.")
                        else "",
                        fontSize = persFontSize(14f), color = Dim,
                        textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth())
                }
                fun downloadOfficial(remote: com.taocrypt.micmask.voicedl.RemoteVoice) {
                    val targetVoice = voice
                    val token = officialToken
                    officialBusy = true; officialMsg = null; officialCandidates = emptyList()
                    scope.launch {
                        val r = runCatching {
                            withContext(Dispatchers.IO) {
                                com.taocrypt.micmask.samples.OfficialSamples.downloadFor(
                                    ctx, remote, targetVoice) { done, total ->
                                    val pct = total?.takeIf { it > 0 }
                                        ?.let { ((done * 100) / it).toInt().coerceIn(0, 99) }
                                    if (pct != null && token == officialToken) officialPct =
                                        maxOf(officialPct ?: 0, pct)
                                }
                            }
                        }
                        if (token != officialToken) return@launch
                        officialBusy = false; officialPct = null
                        r.onSuccess { n ->
                            officialFiles = withContext(Dispatchers.IO) {
                                com.taocrypt.micmask.samples.OfficialSamples.list(ctx, targetVoice)
                            }
                            officialOrigin = withContext(Dispatchers.IO) {
                                com.taocrypt.micmask.samples.OfficialSamples.origin(ctx, targetVoice)
                            }
                            officialMsg = if (n > 0)
                                tr("界面：Samples originales descargados: {0}. Se reproducen tal cual, sin convertir.", n)
                            else tr("界面：La fuente no expone samples originales; abajo quedan los generados localmente.")
                        }.onFailure {
                            officialMsg = tr("界面：No se pudieron descargar los samples originales: {0}",
                                it.message ?: it.javaClass.simpleName)
                        }
                    }
                }
                if (officialBusy) {
                    LinearProgressIndicator(progress = officialPct?.let { it / 100f })
                    Text(tr("界面：Descargando samples originales… {0}%", officialPct ?: 0),
                        fontSize = persFontSize(14f), color = Dim)
                } else {
                    TextButton(tr("界面：Descargar samples originales"), onClick = {
                        officialBusy = true; officialMsg = null
                        scope.launch {
                            val found = runCatching {
                                withContext(Dispatchers.IO) {
                                    com.taocrypt.micmask.voicedl.VoiceDownloadNet
                                        .fetchCatalog(voice).voices
                                }
                            }.getOrDefault(emptyList())
                            val exact = com.taocrypt.micmask.voicedl
                                .exactVoiceMatches(voice, found)
                            val pool = exact.ifEmpty { found }
                            when {
                                pool.size == 1 -> downloadOfficial(pool[0])
                                pool.isEmpty() -> {
                                    officialBusy = false
                                    officialMsg = tr("界面：La fuente no expone samples originales; abajo quedan los generados localmente.")
                                }
                                else -> {
                                    officialBusy = false
                                    officialCandidates = pool.take(12)
                                }
                            }
                        }
                    }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                }
                if (officialCandidates.isNotEmpty()) {
                    Text(tr("界面：Elige la ficha de esta voz:"), fontSize = persFontSize(14f), color = Dim)
                    officialCandidates.forEach { c ->
                        TextButton("${c.name} · ${c.sourceLabel}", onClick = { downloadOfficial(c) },
                            modifier = Modifier.fillMaxWidth())
                    }
                }
                officialMsg?.let {
                    Text(it, fontSize = persFontSize(14f), color = Dim,
                        textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth())
                }
                Text(tr("界面：Samples generados localmente"), fontSize = persFontSize(17f),
                    fontWeight = persFontWeight(FontWeight.SemiBold),
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }

            val av = availability
            // Aviso de modelos base: solo Descargar de nuevo (No. 38, sin
            // sin botón de reparación): reinstala modelos base y verifica voz+samples.
            val quickMissing = remember(availability, st.dlId, baseTick) {
                com.taocrypt.micmask.repo.BaseModels.missing(ctx).map { it.name }
            }
            val baseBusy = st.dlId == "base-repair" || st.dlId == "base-reinstall"
            fun afterBase(ok: Boolean) {
                if (ok) {
                    baseTick++
                    scope.launch {
                        // Verificación completa: voz, samples originales de
                        // su fuente guardada y modelos base.
                        val (cached, av2) = withContext(Dispatchers.IO) {
                            val src = com.taocrypt.micmask.samples.OfficialSamples
                                .loadSource(ctx, voice)
                            if (src != null) runCatching {
                                com.taocrypt.micmask.samples.OfficialSamples
                                    .downloadFor(ctx, src, voice)
                            }
                            VoiceSamples.cached(ctx, voice, genMode) to VoiceSamples.check(ctx, voice)
                        }
                        officialFiles = withContext(Dispatchers.IO) {
                            com.taocrypt.micmask.samples.OfficialSamples.list(ctx, voice)
                        }
                        samples = cached; availability = av2; doneCount = cached.size
                        if (av2.ready && cached.size < VoiceSamples.TOTAL) requestGeneration()
                    }
                }
            }
            when {
                voice.isBlank() -> Text(tr("界面：Elige una voz RVC para generar y escuchar sus samples."),
                    fontSize = persFontSize(14f), color = Dim)
                quickMissing.isNotEmpty() || baseBusy -> Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        if (quickMissing.isNotEmpty())
                            tr("界面：Faltan modelos base para convertir ({0}); descarga HuBERT, RMVPE y el modelo de conversión y vuelve.",
                                quickMissing.joinToString(", "))
                        else tr("界面：Modelos base listos."),
                        fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.error)
                    Text(tr("界面：Descargar de nuevo reinstala los modelos base desde cero y verifica la voz y sus samples."),
                        fontSize = persFontSize(14f), color = Dim)
                    if (baseBusy) {
                        LinearProgressIndicator(progress = st.dlProgress.coerceIn(0f, 1f))
                        Text("${(st.dlProgress.coerceIn(0f, 1f) * 100).toInt()}%  ${st.dlName}",
                            fontSize = persFontSize(14f), color = Dim)
                        dlInfoText(st.dlDoneBytes, st.dlTotalBytes, st.dlBytesPerSec)
                            .takeIf { it.isNotEmpty() }?.let {
                                Text(it, fontSize = persFontSize(14f), color = Dim,
                                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                            }
                    } else TextButton(tr("界面：Descargar de nuevo"), onClick = {
                        vm.repairBaseModels(reinstall = true) { ok, _ -> afterBase(ok) }
                    }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                }
                av != null && !av.ready -> Text(av.reason ?: "", fontSize = persFontSize(14f),
                    color = MiuixTheme.colorScheme.error)
                generating -> {
                    LinearProgressIndicator(progress = doneCount.toFloat() / VoiceSamples.TOTAL)
                    Text(
                        tr("界面：Generando samples {0}/{1}", doneCount, VoiceSamples.TOTAL) +
                            (currentGen?.let { " · " + keyLabel(it) } ?: "") +
                            (etaMs?.let { " · " + tr("界面：quedan ~{0}", fmtTime(it.toInt())) } ?: ""),
                        fontSize = persFontSize(14f), color = Dim,
                    )
                    TextButton(tr("界面：Cancelar generación"), onClick = { genJob?.cancel() },
                        modifier = Modifier.fillMaxWidth())
                }
                else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (samples.size < VoiceSamples.TOTAL)
                        TextButton(tr("界面：Generar samples"), onClick = { requestGeneration() },
                            modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                    TextButton(tr("界面：Regenerar todo"), onClick = { requestGeneration(regen = true) },
                        modifier = Modifier.weight(1f))
                }
            }
            status?.let { Text(it, fontSize = persFontSize(14f), color = Dim) }
            remember(samples, voice, genMode) { if (voice.isBlank()) null else VoiceSamples.calibration(ctx, voice, genMode) }?.let { cal ->
                Text(tr("界面：Calibración A/B: índice {0}, protección {1}, claridad {2}/5, referencia {3}. Tonos recomendados: -8 a +8.",
                    "%.2f".format(cal.indexRate), "%.2f".format(cal.protect),
                    "%.1f".format(cal.clarity), cal.referenceSource),
                    fontSize = persFontSize(14f), color = Dim,
                    textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth())
            }

            // ---- reproductor
            val selInfo = samples[selected]
            val selOfficial = officialByKey[selected]
            Spacer(Modifier.height(2.dp))
            Text(keyLabel(selected) + " · " + if (selOfficial != null)
                tr("界面：Original de la fuente")
                else tr("界面：Generado localmente") +
                (selInfo?.quality?.let { " · " + "%.1f/5".format(it.score) +
                " · " + tr("界面：Claridad {0}/5", "%.1f".format(it.clarity)) } ?: ""),
                fontWeight = persFontWeight(FontWeight.SemiBold))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    when {
                        playingKey != null && !paused -> tr("界面：Pausar")
                        playingKey != null -> tr("界面：Seguir")
                        else -> tr("界面：Reproducir")
                    },
                    onClick = {
                        if (playingKey != null) { player.togglePause(); paused = !player.playing }
                        else playKeys(listOf(selected))
                    },
                    enabled = playingKey != null || selInfo != null || selOfficial != null,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                if (playingKey != null)
                    TextButton(tr("界面：Detener"), onClick = { player.stop() })
                Text("${fmtTime(posMs)} / ${fmtTime(if (durMs > 0) durMs else (selInfo?.durationMs ?: 0L).toInt())}",
                    fontSize = persFontSize(14f), color = Dim)
            }
            Slider(
                value = if (durMs > 0) posMs.toFloat() / durMs else 0f,
                onValueChange = { f -> if (durMs > 0) { player.seekTo((f * durMs).toInt()); posMs = (f * durMs).toInt() } },
                valueRange = 0f..1f,
                enabled = playingKey != null && durMs > 0,
            )
            TextButton(tr("界面：Usar esta voz"), onClick = {
                if (voice.isNotBlank()) {
                    vm.setLiveVoice(voice)
                    vm.setAiSemis(selected.pitch.toFloat())
                    vm.toast(tr("界面：Voz aplicada con tono {0} semitonos.", pitchLabel(selected.pitch)))
                }
            }, enabled = voice.isNotBlank(), modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.textButtonColorsPrimary())

            // ---- opciones de selección
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("界面：Reproducir al seleccionar tono"), Modifier.weight(1f), fontSize = persFontSize(15f))
                Switch(checked = playOnSelect, onCheckedChange = { playOnSelect = it })
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr("界面：Seleccionar varios tonos"), Modifier.weight(1f), fontSize = persFontSize(15f))
                Switch(checked = multiSelect, onCheckedChange = { multiSelect = it; if (!it) checked = emptySet() })
            }
            if (multiSelect) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(tr("界面：Reproducir seleccionados en orden ({0})", checked.size),
                        onClick = { playKeys(VoiceSamples.KEYS.filter { it in checked }) },
                        enabled = checked.isNotEmpty(), modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                    TextButton(tr("界面：Limpiar selección"), onClick = { checked = emptySet() },
                        enabled = checked.isNotEmpty())
                }
            }

            // ---- grupos de tonos
            for (kind in VoiceSamples.Kind.entries) {
                Text(kindLabel(kind), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                for (sex in VoiceSamples.Sex.entries) {
                    Text(sexLabel(sex), fontSize = persFontSize(14f), color = Dim,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    val best = VoiceSamples.bestInGroup(samples, kind, sex)
                    VoiceSamples.PITCHES.chunked(3).forEach { rowPitches ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            rowPitches.forEach { pitch ->
                                val key = VoiceSamples.SampleKey(kind, sex, pitch)
                                val info = samples[key]
                                val official = officialByKey[key]
                                val isSel = key == selected
                                val isPlaying = key == playingKey
                                Box(
                                    Modifier.weight(1f).futuristicButton(persShape(), selected = isSel || isPlaying)
                                        .clickable {
                                            selected = key
                                            if (multiSelect) checked = if (key in checked) checked - key else checked + key
                                            if (playOnSelect) playKeys(listOf(key))
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (multiSelect) Checkbox(
                                                state = ToggleableState(key in checked),
                                                onClick = {
                                                    selected = key
                                                    checked = if (key in checked) checked - key else checked + key
                                                },
                                            )
                                            Text(pitchLabel(pitch) + if (key == best) " ★" else "" +
                                                if (VoiceSamples.recommendedPitch(pitch)) "" else " ·",
                                                fontWeight = persFontWeight(FontWeight.SemiBold),
                                                fontSize = persFontSize(16f, PERS_CAT_BUTTON),
                                                textAlign = TextAlign.Center)
                                        }
                                        Text(
                                            when {
                                                isPlaying -> tr("界面：Sonando…")
                                                official != null -> tr("界面：Original")
                                                info?.quality != null ->
                                                    tr("界面：Local {0}", "%.1f/5".format(info.quality.score))
                                                info != null -> tr("界面：Local")
                                                generating -> tr("界面：Generando…")
                                                else -> tr("界面：Pendiente")
                                            },
                                            fontSize = persFontSize(12f), color = Dim,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }
                                }
                            }
                            repeat(3 - rowPitches.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
    if (askMode) {
        val missing = if (regenAll) VoiceSamples.TOTAL else VoiceSamples.TOTAL - samples.size
        GenModeDialog(
            route = GenRoute.SAMPLES,
            units = missing,
            detail = tr("界面：Faltan {0} de {1} samples de esta voz.", missing, VoiceSamples.TOTAL),
            onPick = { mode ->
                askMode = false
                genMode = mode
                GenCache.rememberMode(ctx, mode)
                scope.launch {
                    if (regenAll) {
                        withContext(Dispatchers.IO) { VoiceSamples.deleteForVoice(ctx, voice) }
                        samples = emptyMap(); doneCount = 0; checked = emptySet()
                    } else {
                        val c = withContext(Dispatchers.IO) { VoiceSamples.cached(ctx, voice, mode) }
                        samples = c; doneCount = c.size
                    }
                    regenAll = false
                    startGeneration(mode)
                }
            },
            onDismiss = { askMode = false; regenAll = false },
        )
    }
}
