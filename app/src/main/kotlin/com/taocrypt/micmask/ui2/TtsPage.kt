package com.taocrypt.micmask.ui2

import com.taocrypt.micmask.ui2.chrome.FoldContent
import com.taocrypt.micmask.tr

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.gen.GenRoute
import com.taocrypt.micmask.RefFeatureStore
import com.taocrypt.micmask.TtsLibrary
import com.taocrypt.micmask.UiState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Delete
import top.yukonga.miuix.kmp.icon.extended.Pause
import top.yukonga.miuix.kmp.icon.extended.Play
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.io.File
import kotlin.math.roundToInt

internal val Pad2 = PaddingValues(horizontal = 12.dp)
internal val Dim @Composable get() = MiuixTheme.colorScheme.onSurfaceVariantSummary

// 试听播放器 ClipPlayer 移到 ClipPlayer.kt（阶段 B13：全 App 一个）

/** 03:07；超过一小时 1:02:03 */
internal fun fmtClock(ms: Int): String {
    val s = (ms.coerceAtLeast(0) + 500) / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%02d:%02d".format(s / 60, s % 60)
}

/**
 * 试听进度条（阶段 B6，文件变声的最新结果和历史结果）：显示已播 / 总长。
 * 拖动时不再跟着播放进度刷新，松手后跳到新位置；没在播时松手就从那里开始播。
 */
@Composable
internal fun ClipSeekBar(clip: ClipPlayer, key: String, file: File, totalMs: Int, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val playing = clip.isPlaying(key)
    var drag by remember(key, file) { mutableStateOf<Float?>(null) }
    var pos by remember(key, file) { mutableStateOf(0) }
    LaunchedEffect(playing, key, file) {
        if (!playing) { if (drag == null) pos = 0; return@LaunchedEffect }
        while (true) {
            if (drag == null) pos = clip.positionMs()
            kotlinx.coroutines.delay(200)
        }
    }
    val dur = (if (playing) clip.durationMs() else 0).takeIf { it > 0 } ?: totalMs.coerceAtLeast(0)
    val top = dur.coerceAtLeast(1).toFloat()
    val shown = (drag ?: pos.toFloat()).coerceIn(0f, top)
    Column(modifier) {
        Slider(value = shown, onValueChange = { drag = it }, valueRange = 0f..top,
            onValueChangeFinished = {
                val t = (drag ?: return@Slider).roundToInt()
                pos = t; drag = null
                if (clip.isPlaying(key)) clip.seekTo(t) else clip.play(ctx, key, file, t)
            })
        Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
            Text(fmtClock(shown.roundToInt()), fontSize = 12.sp, color = Dim)
            Spacer(Modifier.weight(1f))
            Text(fmtClock(dur), fontSize = 12.sp, color = Dim)
        }
    }
}

/** wav 时长（毫秒，读 44 字节头的 byteRate）；读不到为 0 */
internal fun wavMs(f: File): Int = runCatching {
    java.io.RandomAccessFile(f, "r").use { r ->
        val h = ByteArray(44); r.readFully(h)
        val br = java.nio.ByteBuffer.wrap(h).order(java.nio.ByteOrder.LITTLE_ENDIAN).getInt(28)
        if (br > 0) ((f.length() - 44) * 1000L / br).toInt() else 0
    }
}.getOrDefault(0)

/** 带标题、数值和说明的滑块 */
@Composable
internal fun LabeledSlider(title: String, value: String, hint: String?, v: Float, range: ClosedFloatingPointRange<Float>,
                           steps: Int = 0, enabled: Boolean = true, onValueClick: (() -> Unit)? = null, onChange: (Float) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), fontSize = persFontSize(17f))
            Text(value, fontSize = persFontSize(15f), color = MiuixTheme.colorScheme.primary, modifier = if (onValueClick != null && enabled) Modifier.clickable { onValueClick() } else Modifier)
        }
        if (hint != null) Text(hint, fontSize = persFontSize(14f), color = Dim)
        Spacer(Modifier.height(6.dp))
        Slider(value = v.coerceIn(range.start, range.endInclusive), onValueChange = onChange, valueRange = range, steps = steps, enabled = enabled)
    }
}

/** 文本转语音（GPT-SoVITS）页 */
@Composable
internal fun TtsPage(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val clip = ClipPlayer.app
    // 阶段 B13：全 App 一个播放器；离开本页只停本页的（转场时别的页已开始播的不停）
    DisposableEffect(Unit) { onDispose { clip.stopIf { it.startsWith(ClipKeys.TTS) } } }
    // 页面上已经没有的条目（结果换了、常用语音删了）还在播就停
    val ttsKeys = listOfNotNull(st.ttsResultFile?.let { ClipKeys.ttsResult(it) }) + st.library.map { ClipKeys.ttsLib(it.file) }
    LaunchedEffect(ttsKeys) { clip.keepOnly(ClipKeys.TTS, ttsKeys) }
    LaunchedEffect(Unit) { vm.refreshTtsModels(); vm.refreshLibrary(); if (st.repoTtsSize == 0L && st.repoUrl.isNotBlank()) vm.refreshRepo() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { vm.importTtsFiles(it) }
    var delOpen by remember { mutableStateOf(false) }
    var askMode by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()
        // ---- 模型状态 ----
        val dl = st.dlId == "tts"
        if (!st.ttsReady || dl) {
            SmallTitle(tr("模型"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    Text(tr("合成模型未就绪"), fontWeight = persFontWeight(FontWeight.SemiBold))
                    val miss = st.ttsMissing.size + (RefFeatureStore.EMOTIONS.size - st.ttsRefsReady.size)
                    Text(tr("还缺 {0} 个文件。从模型仓库一键下载（只下缺的），或导入模型 zip / 文件。", miss), fontSize = persFontSize(14f), color = Dim)
                    if (dl) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(progress = st.dlProgress)
                        Text("%.0f%%  %s".format(st.dlProgress * 100, st.dlName), fontSize = persFontSize(14f), color = Dim)
                    }
                    Spacer(Modifier.height(10.dp))
                    // No. 46 (A28): un solo «Descargar GPT-SoVITS» en esta
                    // pantalla, el del catálogo de abajo; aquí solo estado
                    // e importar desde el teléfono.
                    Text(tr("Descárgalo con el botón del catálogo de modelos de abajo, o impórtalo desde el teléfono."),
                        fontSize = persFontSize(14f), color = Dim)
                    Spacer(Modifier.height(10.dp))
                    TextButton(if (st.importing) tr("导入 {0}…", st.importDone) else tr("从手机导入"), onClick = { picker.launch(arrayOf("*/*")) },
                        enabled = !st.importing && st.dlId == null, modifier = Modifier.fillMaxWidth())
                }
            }
            // 推荐位 model_download：TTS 模型下载中显示在进度卡片下方，下载结束自动收起
            if (dl) BeaconSlotCard("model_download", st.liveOn, Modifier.fillMaxWidth().padding(Pad2).padding(top = 12.dp))
        }

        // ---- Catálogo de modelos (fase 16) ----
        ModelCatalogSection(vm, st)

        // ---- 文字 ----
        SmallTitle(tr("要读的文字"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                val onSurface = MiuixTheme.colorScheme.onSurface
                androidx.compose.foundation.text.BasicTextField(
                    value = st.ttsText, onValueChange = { vm.setTtsText(it) },
                    textStyle = persConfig().textStyle(17f, PERS_CAT_GENERAL, color = onSurface),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
                    minLines = 4, maxLines = 10, modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (st.ttsText.isEmpty()) Text(tr("在这里输入要读的文字…"), fontSize = persFontSize(17f), color = Dim)
                            inner()
                        }
                    })
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("仅支持中文，英文和数字会被忽略"), Modifier.weight(1f), fontSize = persFontSize(14f), color = Dim)
                    if (st.ttsText.isNotEmpty()) Text(tr("清空"), Modifier.clip(persShape()).clickable { vm.setTtsText("") }
                        .padding(horizontal = 8.dp, vertical = 2.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                    Text(tr("{0} 字", st.ttsText.count { !it.isWhitespace() }), Modifier.padding(start = 8.dp), fontSize = persFontSize(14f), color = Dim)
                }
            }
        }

        // ---- 语气 / 语速 ----
        SmallTitle(tr("语气"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(vertical = 12.dp)) {
                val emos = RefFeatureStore.EMOTIONS
                // 分段选择：等宽四格，不截断；缺参考音频的格子变灰不可选
                val primary = MiuixTheme.colorScheme.primary
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp).clip(persShape())
                    .futuristicSurface(persShape()).padding(3.dp)) {
                    emos.forEach { e ->
                        val ok = e in st.ttsRefsReady
                        val sel = e == st.ttsEmotion
                        val bg by androidx.compose.animation.animateColorAsState(if (sel) persColors().buttonBg else persColors().buttonBg, label = "emo")
                        Box(Modifier.weight(1f).height(38.dp).clip(persShape()).background(bg).border(persBorderWidth(if (sel) 1.5f else 1f), if (sel) persColors().accent else persColors().contour.copy(alpha = 0.35f), persShape())
                            .clickable(enabled = ok && !sel) { vm.setTtsEmotion(e) }, contentAlignment = Alignment.Center) {
                            Text(RefFeatureStore.LABELS[e]?.let { tr(it) } ?: e, fontSize = persFontSize(17f), maxLines = 1,
                                fontWeight = if (sel) persFontWeight(FontWeight.SemiBold) else persFontWeight(FontWeight.Normal),
                                color = when { sel -> persColors().accent; ok -> MiuixTheme.colorScheme.onSecondaryContainer; else -> Dim.copy(alpha = 0.5f) })
                        }
                    }
                }
                if (emos.any { it !in st.ttsRefsReady }) Text(tr("灰色的语气缺参考音频，下载或导入 TTS 模型后可用"),
                    Modifier.padding(horizontal = 16.dp).padding(top = 6.dp), fontSize = persFontSize(11f), color = Dim)
                Text(tr("每种语气配了一段参考原声，合成时模仿它的起伏和节奏；音色不变。"),
                    Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = persFontSize(14f), color = Dim)
                LabeledSlider(tr("语速"), "%.2fx".format(st.ttsSpeed), null, st.ttsSpeed, 0.5f..2f, 29) { vm.setTtsSpeed(it) }
            }
        }

        // ---- 高级参数 ----
        SmallTitle(tr("高级参数"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            SwitchPreference(checked = st.ttsAdvanced, onCheckedChange = { vm.setTtsAdvanced(it) }, title = tr("显示高级参数"),
                summary = tr("不熟的话保持默认，默认值最稳"))
            FoldContent(st.ttsAdvanced) {
                LabeledSlider(tr("采样温度"), "%.2f".format(st.ttsTemperature), tr("越低越稳但平，越高起伏越大也越易跑调"),
                    st.ttsTemperature, 0.1f..2f, 37) { vm.setTtsTemperature(it) }
                LabeledSlider("Top-K", "${st.ttsTopK}", tr("每步只从概率最高的 K 个里挑"), st.ttsTopK.toFloat(), 1f..50f, 48) { vm.setTtsTopK(it.roundToInt()) }
                LabeledSlider("Top-P", "%.2f".format(st.ttsTopP), tr("和 Top-K 一起控制随机程度"), st.ttsTopP, 0.1f..1f, 17) { vm.setTtsTopP(it) }
                LabeledSlider(tr("重复惩罚"), "%.2f".format(st.ttsRepetition), tr("越大越不容易拖音、重复吐字"), st.ttsRepetition, 1f..2f, 19) { vm.setTtsRepetition(it) }
            }
        }
        Text(tr("恢复默认参数"), Modifier.padding(horizontal = 16.dp).clip(persShape())
            .clickable { vm.resetTtsParams() }.padding(vertical = 6.dp, horizontal = 4.dp),
            fontSize = persFontSize(17f), color = MiuixTheme.colorScheme.primary)

        // ---- 合成 ----
        Spacer(Modifier.height(16.dp))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                TextButton(
                    when { st.ttsBusy -> tr("合成中…"); !st.ttsReady -> tr("合成模型未就绪"); st.ttsText.isBlank() -> tr("请先输入文字"); else -> tr("开始合成") },
                    onClick = {
                        // No. 41: aviso solo si es largo y no está en caché.
                        if (vm.gsvNeedsModeDialog()) askMode = true else vm.synthesizeTts()
                    }, enabled = !st.ttsBusy && st.ttsReady && st.ttsText.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.textButtonColorsPrimary())
                if (st.ttsBusy) {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(progress = st.ttsProgress)
                    Text("${st.ttsStage}  ${(st.ttsProgress * 100).roundToInt()}%", fontSize = persFontSize(14f), color = Dim)
                } else Text(tr("全在手机上算，一句要几十秒。"), Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim)
            }
        }

        // ---- 结果 ----
        st.ttsResultFile?.let { f ->
            SmallTitle(tr("合成结果"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    Text(tr("%s · %.2f 秒 · 用时 %.1f 秒").format(RefFeatureStore.LABELS[st.ttsEmotion]?.let { tr(it) } ?: st.ttsEmotion,
                        st.ttsResultSeconds, st.ttsElapsedMs / 1000.0), fontWeight = persFontWeight(FontWeight.Medium))
                    Text(tr("已加入常用语音"), fontSize = persFontSize(14f), color = Dim)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(if (clip.isPlaying(ClipKeys.ttsResult(f))) tr("停止") else tr("试听"), onClick = { clip.toggle(ctx, ClipKeys.ttsResult(f), f) }, modifier = Modifier.weight(1f))
                        TextButton(tr("送麦"), onClick = { clip.stop(); vm.sendFileToMic(f, st.ttsText) }, modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColorsPrimary())
                    }
                }
            }
        }

        if (st.ttsResultFile != null) BeaconSlotCard("file_result", st.liveOn, Modifier.fillMaxWidth().padding(Pad2).padding(top = 12.dp))

        // ---- 常用语音 ----
        SmallTitle(tr("常用语音  {0}/{1}", st.library.size, TtsLibrary.MAX))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            if (st.library.isEmpty()) Text(tr("合成一条就会出现在这里。用得多的一直留着，少用的自动清掉。"),
                Modifier.padding(16.dp), fontSize = persFontSize(14f), color = Dim)
            st.library.forEach { e ->
                val key = ClipKeys.ttsLib(e.file)
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(e.preview, fontSize = persFontSize(17f), maxLines = 2)
                        Text(tr("%s · %.1f 秒 · 用过 %d 次").format(RefFeatureStore.LABELS[e.emotion]?.let { tr(it) } ?: e.emotion, e.seconds, e.count),
                            fontSize = persFontSize(11f), color = Dim)
                    }
                    IconButton(onClick = {
                        val was = clip.isPlaying(key); clip.toggle(ctx, key, e.file); if (!was) vm.touchLibrary(e)
                    }) { Icon(if (clip.isPlaying(key)) MiuixIcons.Pause else MiuixIcons.Play, tr("试听")) }
                    TextButton(tr("送麦"), onClick = { clip.stop(); vm.touchLibrary(e); vm.sendFileToMic(e.file, e.preview) },
                        colors = ButtonDefaults.textButtonColorsPrimary())
                    IconButton(onClick = { vm.deleteLibrary(e) }) { Icon(MiuixIcons.Delete, tr("删除"), tint = Color(0xFFE5484D)) }
                }
            }
        }

        // ---- 模型管理 ----
        val delBytes = remember(st.ttsModelItems, st.ttsReady) { vm.ttsModelBytes() }
        if (delBytes > 0 && !dl) {
            SmallTitle(tr("模型管理"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                ArrowPreference(title = tr("删除合成模型"),
                    summary = tr("约 {0} MB，常用语音保留", "%.0f".format(delBytes / 1048576.0)), onClick = { delOpen = true })
            }
        }
    }
    if (askMode) {
        GenModeDialog(
            route = GenRoute.GSV,
            units = st.ttsText.trim().length,
            detail = tr("界面：Texto de {0} caracteres para sintetizar.", st.ttsText.trim().length),
            onPick = { mode -> askMode = false; vm.synthesizeTts(mode) },
            onDismiss = { askMode = false },
        )
    }
    if (delOpen) {
        WindowDialog(show = true, title = tr("删除合成模型"), summary = tr("删除后文字转语音不可用，需要时可重新从仓库下载或导入。"), onDismissRequest = { delOpen = false }) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(tr("取消"), onClick = { delOpen = false }, modifier = Modifier.weight(1f))
                TextButton(tr("删除"), onClick = { clip.stop(); vm.deleteTtsModels(); delOpen = false }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
}
