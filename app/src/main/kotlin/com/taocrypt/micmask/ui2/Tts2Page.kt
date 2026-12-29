package com.taocrypt.micmask.ui2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.taocrypt.micmask.gen.GenRoute
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.tts.PiperProvider
import com.taocrypt.micmask.tts.ChatterboxProvider
import com.taocrypt.micmask.tts.PocketProvider
import com.taocrypt.micmask.tts.SystemTtsProvider
import com.taocrypt.micmask.tts.TtsFlowState
import com.taocrypt.micmask.tts.TtsVoice
import com.taocrypt.micmask.tts.canStart
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

/**
 * Texto a voz clonada (fase A): voz base en español (Piper descargable o TTS
 * del sistema) → conversión a la voz clonada activa (RVC/MeanVC2).
 * Estados honestos: sin descargar, descargando %, error, convirtiendo, listo.
 */
@Composable
internal fun Tts2Page(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val t2 by vm.tts2.collectAsStateWithLifecycle()
    val clip = remember { ClipPlayer(MediaClipEngine) }
    DisposableEffect(Unit) { onDispose { clip.stop() } }
    LaunchedEffect(Unit) { vm.tts2Refresh(); vm.refreshVoices() }

    val provider = when (t2.providerId) {
        "system" -> SystemTtsProvider; "pocket" -> PocketProvider
        "chatterbox" -> ChatterboxProvider; else -> PiperProvider
    }
    val voices: List<TtsVoice> = if (provider.id == "system") {
        t2.systemVoices.ifEmpty { provider.voices(ctx) }
    } else provider.voices(ctx)
    val selectedId = when (provider.id) {
        "system" -> t2.systemVoiceId; "pocket" -> t2.pocketVoiceId
        "chatterbox" -> t2.chatterboxVoiceId; else -> t2.voiceId
    }
    val voice = voices.firstOrNull { it.id == selectedId } ?: voices.firstOrNull()
    val installedIds = when (provider.id) {
        "pocket" -> t2.pocketInstalled; "chatterbox" -> t2.chatterboxInstalled; else -> t2.piperInstalled
    }
    val installed = voice != null && (provider.id == "system" || voice.id in installedIds)
    val busy = !t2.flow.canStart()
    var askMode by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()

        Text(
            tr("输入文字，西班牙语基础语音朗读后转换为你的克隆语音。每句需要几秒，不是实时。"),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = persFontSize(14f), color = Dim,
        )

        // ---- Motor ----
        SmallTitle(tr("语音引擎"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PiperProvider, PocketProvider, ChatterboxProvider, SystemTtsProvider).forEach { p ->
                        val sel = t2.providerId == p.id
                        Box(
                            Modifier.weight(1f).clip(persShape())
                                .futuristicButton(persShape(), selected = sel)
                                .clickable(enabled = !busy) { vm.tts2SetProvider(p.id) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                tr(p.labelKey), fontSize = persFontSize(17f),
                                fontWeight = if (sel) persFontWeight(FontWeight.SemiBold) else persFontWeight(FontWeight.Normal),
                                color = if (sel) persColors().accent else MiuixTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                if (provider.id == "pocket") {
                    Text(
                        tr("Pocket TTS 可离线使用，但安卓包只有预设语音（Lola、Alba），不能用录音直接克隆；克隆仍通过转换为你的 RVC/MeanVC2 语音完成。模型由 Kyutai 提供（CC BY 4.0）。"),
                        Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                    if (!PocketProvider.isSupported()) {
                        Text(
                            tr("Pocket TTS 需要 Android 9 或更高版本；请使用 Piper 或系统语音。"),
                            Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Color(0xFFE5484D),
                        )
                    }
                } else if (provider.id == "chatterbox") {
                    Text(
                        tr("Chatterbox 质量模式可离线使用，但下载约 829 MB、计算较重，适合提前准备的句子，不是实时。安卓没有 es-MX 专用包，这里是通用西班牙语；克隆仍通过转换为你的 RVC/MeanVC2 语音完成。模型由 Resemble AI 提供（MIT）。"),
                        Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                } else if (provider.id == "piper") {
                    Text(
                        tr("Piper 可离线使用。语音为西班牙（es-ES）：官方目录里目前没有许可证干净的墨西哥语音。"),
                        Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                } else {
                    Text(
                        tr("使用手机里已安装的语音，无需下载。质量取决于该语音。"),
                        Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                }
            }
        }

        // ---- Voz base ----
        SmallTitle(tr("基础语音"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(vertical = 8.dp)) {
                if (voices.isEmpty()) {
                    Text(tr("正在读取手机语音…"), Modifier.padding(16.dp), fontSize = persFontSize(14f), color = Dim)
                }
                voices.take(30).forEach { v ->
                    val sel = voice?.id == v.id
                    val isInstalled = provider.id == "system" || v.id in installedIds
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(enabled = !busy) { vm.tts2SetVoice(v.id) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                if (provider.id == "system") v.labelKey else tr(v.labelKey),
                                fontSize = persFontSize(17f),
                                fontWeight = if (sel) persFontWeight(FontWeight.SemiBold) else persFontWeight(FontWeight.Normal),
                                color = if (sel) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurface,
                            )
                            Text(
                                buildString {
                                    append(v.languageTag)
                                    if (v.needsDownload) {
                                        append(" · ")
                                        append(if (isInstalled) tr("已下载") else tr("未下载（约 {0} MB）", "%.0f".format(v.downloadBytes / 1048576.0)))
                                    }
                                    if (v.license.isNotBlank()) append(" · " + v.license)
                                },
                                fontSize = persFontSize(14f), color = Dim,
                            )
                        }
                        if (sel) Text("●", color = MiuixTheme.colorScheme.primary, fontSize = persFontSize(17f))
                    }
                }
                if (provider.id == "system" && voices.size > 30) {
                    Text(
                        tr("只显示前 {0} 个语音；西班牙语排在前面。", 30),
                        Modifier.padding(horizontal = 16.dp, vertical = 6.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                }
            }
        }

        // ---- Descarga / borrado del paquete Piper ----
        if (provider.id != "system" && voice != null) {
            val dl = t2.flow as? TtsFlowState.Downloading
            Card(Modifier.fillMaxWidth().padding(Pad2).padding(top = 12.dp)) {
                Column(Modifier.padding(16.dp)) {
                    if (!installed && dl == null) {
                        Text(tr("这个语音还没有下载"), fontWeight = persFontWeight(FontWeight.SemiBold))
                        Text(
                            tr("只从官方来源下载一次（{0} MB），使用前用 SHA-256 校验。不打包在应用里。",
                                "%.0f".format(voice.downloadBytes / 1048576.0)),
                            Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                        )
                        Spacer(Modifier.height(10.dp))
                        TextButton(
                            tr("下载基础语音"), onClick = { vm.tts2Download() }, enabled = !busy,
                            modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    } else if (dl != null) {
                        Text(tr("正在下载基础语音… {0}%", (dl.progress * 100).roundToInt()), fontWeight = persFontWeight(FontWeight.SemiBold))
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(progress = dl.progress)
                        Spacer(Modifier.height(10.dp))
                        TextButton(tr("取消"), onClick = { vm.tts2Cancel() }, modifier = Modifier.fillMaxWidth())
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(tr("基础语音已就绪，可离线使用"), fontWeight = persFontWeight(FontWeight.SemiBold))
                                Text(tr("许可证：{0}", voice.license), fontSize = persFontSize(14f), color = Dim)
                            }
                            TextButton(tr("删除"), onClick = { vm.tts2DeleteVoice() }, enabled = !busy)
                        }
                    }
                }
            }
        }

        // ---- Texto ----
        SmallTitle(tr("要读的文字"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                val onSurface = MiuixTheme.colorScheme.onSurface
                androidx.compose.foundation.text.BasicTextField(
                    value = t2.text, onValueChange = { vm.tts2SetText(it) },
                    textStyle = persConfig().textStyle(17f, PERS_CAT_GENERAL, color = onSurface),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
                    minLines = 4, maxLines = 10, modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (t2.text.isEmpty()) Text(tr("在这里输入要读的文字…"), fontSize = persFontSize(17f), color = Dim)
                            inner()
                        }
                    },
                )
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("西班牙语数字和缩写会读成单词。"),
                        Modifier.weight(1f), fontSize = persFontSize(14f), color = Dim,
                    )
                    Text(tr("{0} 字", t2.text.count { !it.isWhitespace() }), fontSize = persFontSize(14f), color = Dim)
                }
            }
        }

        // ---- Conversión a voz clonada ----
        SmallTitle(tr("克隆语音"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column {
                SwitchPreference(
                    checked = t2.convert, onCheckedChange = { vm.tts2SetConvert(it) },
                    title = tr("转换为我的克隆语音"),
                    summary = if (st.liveVoice.isNotBlank()) {
                        tr("目标语音：{0}", vm.voiceLabel(st.liveVoice))
                    } else {
                        tr("还没有选择克隆语音：导入 RVC 语音或提取 MeanVC2 声纹，并在语音页选择它。")
                    },
                )
                LabeledSlider(tr("语速"), "%.2fx".format(t2.speed), null, t2.speed, 0.5f..2f, 29) { vm.tts2SetSpeed(it) }
            }
        }

        // ---- Generar ----
        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                val flow = t2.flow
                TextButton(
                    when {
                        flow is TtsFlowState.Synthesizing -> tr("正在朗读文字…")
                        flow is TtsFlowState.Converting -> tr("正在转换为你的语音…")
                        flow is TtsFlowState.Downloading -> tr("下载中…")
                        t2.text.isBlank() -> tr("请先输入文字")
                        !installed -> tr("请先下载基础语音")
                        else -> tr("生成语音")
                    },
                    onClick = {
                        // No. 41: aviso solo si es largo y no está en caché.
                        if (vm.tts2NeedsModeDialog()) askMode = true else vm.tts2Generate()
                    },
                    enabled = !busy && t2.text.isNotBlank() && installed,
                    modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                when (flow) {
                    is TtsFlowState.Synthesizing -> {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(progress = flow.progress)
                        Text(tr("第 {0} 句，共 {1} 句", flow.chunk, flow.chunks), Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim)
                        TextButton(tr("取消"), onClick = { vm.tts2Cancel() }, modifier = Modifier.fillMaxWidth())
                    }
                    is TtsFlowState.Converting -> {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(progress = flow.progress)
                        Text("${(flow.progress * 100).roundToInt()}%", Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim)
                        TextButton(tr("取消"), onClick = { vm.tts2Cancel() }, modifier = Modifier.fillMaxWidth())
                    }
                    is TtsFlowState.Error -> if (flow.origin == "tts2") Text(
                        flow.message, Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), color = Color(0xFFE5484D),
                    )
                    is TtsFlowState.Cancelled -> Text(
                        tr("已取消"), Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                    else -> Text(
                        tr("全部在手机上计算，无需联网（下载语音除外）。"),
                        Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                }
            }
        }

        // ---- Resultado ----
        (t2.flow as? TtsFlowState.Done)?.takeIf { it.origin == "tts2" }?.let { done ->
            SmallTitle(tr("合成结果"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        tr("{0} 秒音频，生成用时 {1} 秒{2}",
                            "%.1f".format(done.seconds), "%.1f".format(done.elapsedMs / 1000.0),
                            if (done.converted) tr("，已转换为克隆语音") else ""),
                        fontWeight = persFontWeight(FontWeight.Medium),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            if (clip.isPlaying("tts2")) tr("停止") else tr("试听"),
                            onClick = { clip.toggle(ctx, "tts2", done.file) }, modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            tr("送麦"), onClick = { clip.stop(); vm.tts2SendToMic("tts2") },
                            modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton("WAV", onClick = { vm.tts2Export(AudioFormats.WAV, "tts2") }, modifier = Modifier.weight(1f))
                        TextButton("M4A", onClick = { vm.tts2Export(AudioFormats.M4A, "tts2") }, modifier = Modifier.weight(1f))
                        TextButton("OGG", onClick = { vm.tts2Export(AudioFormats.OGG, "tts2") }, modifier = Modifier.weight(1f))
                    }
                    Text(
                        tr("「送麦」会通过虚拟麦克风（Shizuku）播放，和音效板声音一样。"),
                        Modifier.padding(top = 8.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                }
            }
        }
    }
    if (askMode) {
        GenModeDialog(
            route = GenRoute.TTS2,
            units = t2.text.trim().length,
            detail = tr("界面：Texto de {0} caracteres para tu voz clonada.", t2.text.trim().length),
            onPick = { mode -> askMode = false; vm.tts2Generate(mode) },
            onDismiss = { askMode = false },
        )
    }
}
