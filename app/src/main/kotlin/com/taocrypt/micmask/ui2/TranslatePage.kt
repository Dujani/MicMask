package com.taocrypt.micmask.ui2

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taocrypt.micmask.AudioFormats
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.Recorder
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.translate.TranslateEngine
import com.taocrypt.micmask.tts.TtsFlowState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * Traducción local (fase 7): graba o escribe una frase, Whisper la reconoce,
 * el motor elegido (ML Kit u Opus-MT, ambos seleccionables) la traduce y se
 * lee con la voz clonada. Por frases, con tiempo medido; no es tiempo real.
 */
@Composable
internal fun TranslatePage(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val trState by vm.translate.collectAsStateWithLifecycle()
    val t2 by vm.tts2.collectAsStateWithLifecycle()
    val recorder = remember { Recorder(ctx) }
    val recState by recorder.state.collectAsStateWithLifecycle()
    val clip = remember { ClipPlayer() }
    var msg by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { recorder.release(); clip.stop() } }
    LaunchedEffect(Unit) { vm.trRefresh(); vm.tts2Refresh() }

    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) msg = recorder.start() else vm.toast(tr("没有麦克风权限，无法录音"))
    }
    val busy = trState.busy.isNotEmpty()
    val srcEffective = if (trState.srcLang == "auto") "es" else trState.srcLang
    val opusOk = TranslateEngine.opusSupports(srcEffective, trState.dstLang) &&
        (trState.srcLang == "auto" || TranslateEngine.opusSupports(trState.srcLang, trState.dstLang))

    fun langName(code: String): String = when (code) {
        "auto" -> tr("Automático"); "es" -> tr("Español"); "en" -> tr("Inglés")
        "pt" -> tr("Portugués"); "fr" -> tr("Francés"); "de" -> tr("Alemán")
        "it" -> tr("Italiano"); "ja" -> tr("Japonés"); "zh" -> tr("Chino")
        else -> code
    }

    @Composable
    fun Chip(label: String, selected: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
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

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .navigationBarsPadding().padding(bottom = 24.dp),
    ) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()
        Text(
            tr("Habla o escribe una frase y escúchala traducida con tu voz clonada. Todo en el teléfono, por frases: cada una tarda unos segundos, no es tiempo real."),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = persFontSize(14f), color = Dim,
        )

        // ---- Motor de traducción: ambos seleccionables ----
        SmallTitle(tr("Motor de traducción"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        Chip("ML Kit", trState.engine == "mlkit") { vm.trSetEngine("mlkit") }
                    }
                    Box(Modifier.weight(1f)) {
                        Chip("Opus-MT", trState.engine == "opus") { vm.trSetEngine("opus") }
                    }
                }
                Text(
                    if (trState.engine == "mlkit") {
                        tr("ML Kit (Google): 59 idiomas, unos 30 MB por idioma, detección automática y sin internet tras descargar. Los paquetes los descarga Google.")
                    } else {
                        tr("Opus-MT abierto (Helsinki-NLP): solo español ⇄ inglés, {0} MB por dirección, sin Google y verificado con SHA-256.",
                            "%.0f".format(TranslateEngine.opusBytes("es", "en") / 1048576.0))
                    },
                    Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), color = Dim,
                )
                if (trState.engine == "opus" && !opusOk) {
                    Text(
                        tr("Opus-MT solo traduce español ⇄ inglés. Para otros idiomas elige ML Kit."),
                        Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Color(0xFFE5484D),
                    )
                }
            }
        }

        // ---- Idiomas ----
        SmallTitle(tr("Idiomas"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("Desde"), fontSize = persFontSize(14f), color = Dim)
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Chip(langName("auto"), trState.srcLang == "auto") { vm.trSetSrc("auto") }
                    Chip(langName("es"), trState.srcLang == "es") { vm.trSetSrc("es") }
                    Chip(langName("en"), trState.srcLang == "en") { vm.trSetSrc("en") }
                }
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("pt", "fr", "de", "it", "ja", "zh").forEach { code ->
                        Chip(langName(code), trState.srcLang == code) { vm.trSetSrc(code) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(tr("Hacia"), fontSize = persFontSize(14f), color = Dim)
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("es", "en", "pt", "fr").forEach { code ->
                        Chip(langName(code), trState.dstLang == code) { vm.trSetDst(code) }
                    }
                }
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("de", "it", "ja", "zh").forEach { code ->
                        Chip(langName(code), trState.dstLang == code) { vm.trSetDst(code) }
                    }
                }
            }
        }

        // ---- Paquetes de un toque ----
        SmallTitle(tr("Paquetes"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                if (trState.busy == "download") {
                    Text(
                        if (trState.downloadProgress >= 0f) {
                            tr("Descargando… {0}%", (trState.downloadProgress * 100).roundToInt())
                        } else {
                            tr("Descargando paquetes de ML Kit desde Google…")
                        },
                        fontWeight = persFontWeight(FontWeight.SemiBold),
                    )
                    Spacer(Modifier.height(10.dp))
                    if (trState.downloadProgress >= 0f) {
                        LinearProgressIndicator(progress = trState.downloadProgress)
                    }
                    Spacer(Modifier.height(10.dp))
                    TextButton(tr("取消"), onClick = { vm.trCancel() }, modifier = Modifier.fillMaxWidth())
                } else {
                    if (!trState.whisperInstalled) {
                        TextButton(
                            tr("Descargar reconocimiento Whisper ({0} MB)",
                                "%.0f".format(TranslateEngine.whisperBytes / 1048576.0)),
                            onClick = { vm.trDownload("whisper") }, enabled = !busy,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                        Text(
                            tr("Solo desde la fuente oficial, verificado con SHA-256 antes de usar. No va dentro de la aplicación."),
                            Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                        )
                        Spacer(Modifier.height(10.dp))
                    } else {
                        Text(tr("Reconocimiento Whisper listo, sin internet."), fontSize = persFontSize(14f))
                        Spacer(Modifier.height(10.dp))
                    }
                    if (trState.engine == "mlkit") {
                        if (!trState.mlkitInstalled) {
                            TextButton(
                                tr("Descargar idiomas ML Kit ({0} + {1})",
                                    langName(srcEffective), langName(trState.dstLang)),
                                onClick = { vm.trDownload("mlkit") }, enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        } else {
                            Text(tr("Idiomas ML Kit listos, sin internet."), fontSize = persFontSize(14f))
                        }
                    } else if (opusOk) {
                        if (!trState.opusInstalled) {
                            TextButton(
                                tr("Descargar Opus-MT {0} → {1} ({2} MB)",
                                    langName(srcEffective), langName(trState.dstLang),
                                    "%.0f".format(
                                        TranslateEngine.opusBytes(srcEffective, trState.dstLang) / 1048576.0,
                                    )),
                                onClick = { vm.trDownload("opus") }, enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                        } else {
                            Text(tr("Opus-MT listo para esta dirección, sin internet."), fontSize = persFontSize(14f))
                        }
                    }
                }
            }
        }

        // ---- Frase: grabar o escribir ----
        SmallTitle(tr("Frase"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                if (recState.recording) {
                    Text(
                        tr("录音中：{0} 秒 · 电平 {1}% · 峰值 {2}%",
                            "%.1f".format(recState.elapsedMs / 1000f),
                            (recState.level * 100).toInt(), (recState.peakLevel * 100).toInt()),
                        fontSize = persFontSize(14f),
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = recState.level)
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        tr("Detener y traducir"),
                        onClick = {
                            val r = recorder.stop()
                            if (r == null) msg = tr("La grabación es demasiado corta.")
                            else vm.trTranslate(r.samples16k)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                } else {
                    TextButton(
                        tr("Grabar frase"),
                        onClick = {
                            if (!trState.whisperInstalled) {
                                msg = tr("Primero descarga el reconocimiento de voz (Whisper).")
                            } else if (vm.hasMicPermission()) {
                                msg = recorder.start()
                            } else {
                                perm.launch(android.Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        enabled = !busy && !st.liveOn,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    if (st.liveOn) Text(
                        tr("先停止实时变声再录。"),
                        Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                }
                msg?.let {
                    Text(it, Modifier.padding(top = 8.dp), fontSize = persFontSize(14f), color = Dim)
                }
                Spacer(Modifier.height(14.dp))
                val onSurface = MiuixTheme.colorScheme.onSurface
                androidx.compose.foundation.text.BasicTextField(
                    value = trState.inputText, onValueChange = { vm.trSetInput(it) },
                    textStyle = persConfig().textStyle(17f, PERS_CAT_GENERAL, color = onSurface),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
                    minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (trState.inputText.isEmpty()) {
                                Text(tr("O escribe la frase aquí…"), fontSize = persFontSize(17f), color = Dim)
                            }
                            inner()
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))
                TextButton(
                    if (trState.busy == "translate") tr("Traduciendo…") else tr("Traducir y leer con mi voz"),
                    onClick = { vm.trTranslate(null) },
                    enabled = !busy && trState.inputText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                Text(
                    tr("La lectura usa la voz base elegida en «Texto a voz clonada» y se convierte a tu voz clonada. Para leer en inglés elige ahí una voz del sistema en inglés."),
                    Modifier.padding(top = 8.dp), fontSize = persFontSize(14f), color = Dim,
                )
            }
        }

        // ---- Resultado ----
        if (trState.recognized.isNotEmpty() || trState.translated.isNotEmpty() ||
            trState.error.isNotEmpty()
        ) {
            SmallTitle(tr("Resultado"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    if (trState.recognized.isNotEmpty()) {
                        Text(
                            tr("Escuchado ({0}): {1}", langName(trState.detectedLang), trState.recognized),
                            fontSize = persFontSize(17f),
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                    if (trState.translated.isNotEmpty()) {
                        Text(trState.translated, fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.Medium))
                        if (trState.elapsedMs >= 0) {
                            Text(
                                tr("Traducido en {0} segundos con {1}.",
                                    "%.1f".format(trState.elapsedMs / 1000.0),
                                    if (trState.engine == "opus") "Opus-MT" else "ML Kit"),
                                Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                            )
                        }
                    }
                    if (trState.error.isNotEmpty()) {
                        Text(trState.error, fontSize = persFontSize(14f), color = Color(0xFFE5484D))
                    }
                    when (val flow = t2.flow.takeIf { f -> when (f) {
                            is TtsFlowState.Synthesizing -> f.origin == "translate"
                            is TtsFlowState.Converting -> f.origin == "translate"
                            is TtsFlowState.Error -> f.origin == "translate"
                            is TtsFlowState.Done -> f.origin == "translate"
                            else -> false
                        } } ?: TtsFlowState.Idle) {
                        is TtsFlowState.Synthesizing, is TtsFlowState.Converting -> {
                            Spacer(Modifier.height(10.dp))
                            Text(tr("正在转换为你的语音…"), fontSize = persFontSize(14f), color = Dim)
                        }
                        is TtsFlowState.Error -> {
                            Spacer(Modifier.height(10.dp))
                            Text(flow.message, fontSize = persFontSize(14f), color = Color(0xFFE5484D))
                        }
                        is TtsFlowState.Done -> {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    if (clip.isPlaying("translate")) tr("停止") else tr("试听"),
                                    onClick = { clip.toggle(ctx, "translate", flow.file) },
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    tr("送麦"),
                                    onClick = { clip.stop(); vm.tts2SendToMic("translate") },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton("WAV", onClick = { vm.tts2Export(AudioFormats.WAV, "translate") },
                                    modifier = Modifier.weight(1f))
                                TextButton("M4A", onClick = { vm.tts2Export(AudioFormats.M4A, "translate") },
                                    modifier = Modifier.weight(1f))
                                TextButton("OGG", onClick = { vm.tts2Export(AudioFormats.OGG, "translate") },
                                    modifier = Modifier.weight(1f))
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
