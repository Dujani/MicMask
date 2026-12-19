package com.taocrypt.micmask.ui2

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taocrypt.micmask.AudioIo
import com.taocrypt.micmask.L
import com.taocrypt.micmask.LocalStudio
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.ModelStore
import com.taocrypt.micmask.Recorder
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.VoicePreviewPlayer
import com.taocrypt.micmask.tr
import java.io.File
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Local sólido (fase 5): grabadora guiada de clonación con análisis real de
 * tomas, perfiles autorizados, comparador A/B, presets por juego/app,
 * calibración de tono y panel de rendimiento con cifras reales o «sin medir».
 * Reutiliza Recorder, el extractor MeanVC2, VoicePreviewPlayer y los ajustes
 * reales de tono/índice/protección del ViewModel. Sin botones decorativos.
 */
@Composable
internal fun LocalStudioPage(vm: MainViewModel, st: UiState, open: (String) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("local_studio", Context.MODE_PRIVATE) }
    val recorder = remember { Recorder(ctx) }
    val recState by recorder.state.collectAsStateWithLifecycle()
    DisposableEffect(Unit) { onDispose { recorder.release(); VoicePreviewPlayer.stop() } }

    data class Take(val file: File, val samples: FloatArray, val a: LocalStudio.TakeAnalysis)
    var takes by remember { mutableStateOf<List<Take>>(emptyList()) }
    var msg by remember { mutableStateOf<String?>(null) }
    var scriptIdx by remember { mutableStateOf(0) }
    var profiles by remember { mutableStateOf(LocalStudio.decodeProfiles(prefs.getString("profiles", null))) }
    var presets by remember { mutableStateOf(LocalStudio.decodeAppPresets(prefs.getString("app_presets", null))) }
    var profileName by remember { mutableStateOf("") }
    var consent by remember { mutableStateOf(false) }
    var presetApp by remember { mutableStateOf(LocalStudio.SUGGESTED_PACKAGES[0].second) }
    var presetLabel by remember { mutableStateOf(LocalStudio.SUGGESTED_PACKAGES[0].first) }
    var pickApp by remember { mutableStateOf(false) }
    var perf by remember { mutableStateOf<LocalStudio.Perf?>(null) }
    var playing by remember { mutableStateOf<String?>(null) }

    fun saveProfiles(l: List<LocalStudio.VoiceProfile>) {
        profiles = l; prefs.edit().putString("profiles", LocalStudio.encodeProfiles(l)).apply()
    }
    fun savePresets(l: List<LocalStudio.AppPreset>) {
        presets = l; prefs.edit().putString("app_presets", LocalStudio.encodeAppPresets(l)).apply()
    }
    fun stopTake() {
        val r = recorder.stop()
        if (r == null) { msg = tr("太短了；朗读稿子至少录 5 秒。"); return }
        val a = LocalStudio.analyze(r.samples16k, 16000)
        takes = takes + Take(r.file, r.samples16k, a)
        msg = tr("已保存：评分 {0}/100。", a.score)
    }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) msg = recorder.start() else vm.toast(tr("没有麦克风权限，无法录音"))
    }
    val best = LocalStudio.bestTake(takes.map { it.a })
    val currentVoice = remember(st) { ModelStore.currentVoice(ctx) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(top = 12.dp, bottom = 24.dp)) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()

        // ---- Grabadora guiada ----
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("克隆引导录音"), fontWeight = persFontWeight(FontWeight.Medium))
                Text(tr("戴耳机在安静处朗读稿子。录多条 5 到 10 秒，应用测量真实噪声与削波，选最好的一条提取 MeanVC2 声纹。"),
                    fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(8.dp))
                Text(tr(LocalStudio.SCRIPT_KEYS[scriptIdx]), fontSize = persFontSize(17f))
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text(tr("上一句"), Modifier.clip(persShape()).clickable {
                        scriptIdx = (scriptIdx + LocalStudio.SCRIPT_KEYS.size - 1) % LocalStudio.SCRIPT_KEYS.size
                    }.padding(vertical = 4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                    Text(tr("下一句"), Modifier.clip(persShape()).clickable {
                        scriptIdx = (scriptIdx + 1) % LocalStudio.SCRIPT_KEYS.size
                    }.padding(vertical = 4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(8.dp))
                if (recState.recording) {
                    Text(tr("录音中：{0} 秒 · 电平 {1}% · 峰值 {2}%",
                        "%.1f".format(recState.elapsedMs / 1000f),
                        (recState.level * 100).toInt(), (recState.peakLevel * 100).toInt()), fontSize = persFontSize(14f))
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = recState.level)
                    if (recState.peakLevel > 0.92f)
                        Text(tr("削波：离麦克风远一点。"), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.error)
                    Spacer(Modifier.height(8.dp))
                    TextButton(tr("停止这一条"), onClick = { stopTake() }, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                } else {
                    TextButton(tr("录一条"), onClick = {
                        if (vm.hasMicPermission()) msg = recorder.start()
                        else perm.launch(android.Manifest.permission.RECORD_AUDIO)
                    }, enabled = !st.liveOn, modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary())
                    if (st.liveOn) Text(tr("先停止实时变声再录。"),
                        fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 4.dp))
                }
                msg?.let { Text(it, fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 8.dp)) }
                takes.forEachIndexed { i, t ->
                    Spacer(Modifier.height(8.dp))
                    Text(tr("第 {0} 条：{1} 秒 · 评分 {2}/100 · 噪声 {3} dB · 信噪比 {4} dB · 削波 {5}%",
                        i + 1, "%.1f".format(t.a.seconds), t.a.score,
                        "%.0f".format(t.a.noiseDb), "%.0f".format(t.a.snrDb),
                        "%.2f".format(t.a.clippedRatio * 100)) +
                        if (i == best) " · " + tr("最好的一条") else "", fontSize = persFontSize(14f))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(if (playing == "take$i") tr("停止试听本地") else tr("试听这一条"),
                            Modifier.clip(persShape()).clickable {
                                if (playing == "take$i") { VoicePreviewPlayer.stop(); playing = null }
                                else VoicePreviewPlayer.play(t.file, { playing = null }, { e -> msg = e; playing = null })
                                    .also { playing = "take$i" }
                            }.padding(vertical = 4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                        Text(tr("删除这一条"), Modifier.clip(persShape()).clickable {
                            takes = takes.filterIndexed { j, _ -> j != i }
                        }.padding(vertical = 4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                    }
                }
                if (best >= 0) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(tr("用最好的一条提取声纹"), onClick = {
                        val t = takes[best]
                        val cut = LocalStudio.trimmed(t.samples, t.a)
                        val f = AudioIo.saveLocalWav(ctx, cut, 16000, "recordings", "mejor_toma", normalize = false)
                        if (!vm.mvxEncoderReady() || !vm.mvxConsented()) {
                            msg = tr("还需下载说话人编码器或同意：打开提取音色，一键开始下载。")
                            open("mv2extract")
                        } else {
                            vm.mvxPickFile(Uri.fromFile(f), tr("引导录音最好的一条"))
                            open("mv2extract")
                        }
                    }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.textButtonColorsPrimary())
                    Text(tr("提取前裁掉首尾静音。编码器未下载时，在提取音色页一键自动下载。"),
                        fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        // ---- Perfiles autorizados ----
        AnchorBox("studio-perfiles") { Spacer(Modifier.height(1.dp)) }
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("已授权声音档案"), fontWeight = persFontWeight(FontWeight.Medium))
                Text(tr("当前音色：{0}", currentVoice ?: tr("无音色本地")), fontSize = persFontSize(14f), color = Dim,
                    modifier = Modifier.padding(top = 4.dp))
                profiles.forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${p.name} · ${p.voice}" + if (p.consented) " · " + tr("已记录同意") else "",
                            fontSize = persFontSize(14f), modifier = Modifier.weight(1f))
                        Text(tr("删除"), Modifier.clip(persShape()).clickable {
                            saveProfiles(profiles - p)
                        }.padding(4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextField(value = profileName, onValueChange = { profileName = it.take(40) },
                    label = tr("档案名称"), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth().clip(persShape()).clickable { consent = !consent }
                    .padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(state = ToggleableState(consent), onClick = { consent = !consent })
                    Text(tr("我确认这是我的声音，或已取得本人许可。"),
                        fontSize = persFontSize(14f), modifier = Modifier.padding(start = 8.dp))
                }
                TextButton(tr("保存当前音色档案"), onClick = {
                    val v = currentVoice
                    if (v == null) msg = tr("先导入或提取一个音色并启用。")
                    else if (profileName.isBlank() || !consent)
                        msg = tr("填写名称并确认同意。")
                    else {
                        saveProfiles(profiles.filterNot { it.name == profileName } +
                            LocalStudio.VoiceProfile(profileName, v, true, System.currentTimeMillis()))
                        profileName = ""; consent = false
                        msg = tr("档案已保存。")
                    }
                }, modifier = Modifier.fillMaxWidth())
            }
        }

        // ---- Comparador A/B ----
        AnchorBox("studio-ab") { Spacer(Modifier.height(1.dp)) }
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("A/B 对比"), fontWeight = persFontWeight(FontWeight.Medium))
                Text(tr("A 是你最好的一条原声。B 是文件变声用当前音色转换的最近结果。"),
                    fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 4.dp))
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(if (playing == "A") tr("停止 A") else tr("听 A（原声）"), onClick = {
                        if (playing == "A") { VoicePreviewPlayer.stop(); playing = null }
                        else if (best >= 0) VoicePreviewPlayer.play(takes[best].file, { playing = null }, { e -> msg = e; playing = null })
                            .also { playing = "A" }
                        else msg = tr("先在引导录音里录一条。")
                    }, modifier = Modifier.weight(1f))
                    TextButton(if (playing == "B") tr("停止 B") else tr("听 B（转换后）"), onClick = {
                        val f = st.resultFile
                        if (playing == "B") { VoicePreviewPlayer.stop(); playing = null }
                        else if (f != null && f.exists()) VoicePreviewPlayer.play(f, { playing = null }, { e -> msg = e; playing = null })
                            .also { playing = "B" }
                        else { msg = tr("先转换一个文件；打开文件变声。"); open("file") }
                    }, modifier = Modifier.weight(1f))
                }
            }
        }

        // ---- Presets por juego/app + calibración ----
        AnchorBox("studio-presets") { Spacer(Modifier.height(1.dp)) }
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("按包名的预设"), fontWeight = persFontWeight(FontWeight.Medium))
                Text(tr("预设按应用的包名保存（例如 com.whatsapp），对任何游戏、应用或社交网络都准确。选一个已安装应用，或手动填写包名；保存当前音高、检索与保护，说话前一键应用。"),
                    fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 4.dp))
                presets.forEach { p ->
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${if (p.label.isNotBlank()) p.label + " · " else ""}${p.app} · ${p.voice} · ${"%.1f".format(p.semis)} st · ${"%.2f".format(p.index)}/${"%.2f".format(p.protect)}",
                            fontSize = persFontSize(14f), modifier = Modifier.weight(1f))
                        Text(tr("应用预设本地"), Modifier.clip(persShape()).clickable {
                            vm.setAiSemis(p.semis); vm.setIndexRate(p.index); vm.setProtect(p.protect)
                            msg = tr("已应用 {0} 的预设。", p.app)
                        }.padding(4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                        Text(tr("删除"), Modifier.clip(persShape()).clickable {
                            savePresets(presets - p)
                        }.padding(4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                    }
                }
                Spacer(Modifier.height(8.dp))
                TextButton(tr("选择已安装应用"), onClick = { pickApp = true }, modifier = Modifier.fillMaxWidth())
                if (presetLabel.isNotBlank()) Text(presetLabel, fontSize = persFontSize(14f), modifier = Modifier.padding(top = 4.dp))
                TextField(value = presetApp, onValueChange = { presetApp = it.take(255); presetLabel = "" },
                    label = tr("包名（例如 com.whatsapp）"), singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LocalStudio.SUGGESTED_PACKAGES.forEach { (label, pkg) ->
                        Text(label, Modifier.clip(persShape()).clickable { presetApp = pkg; presetLabel = label }
                            .padding(vertical = 4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                    }
                }
                TextButton(tr("用当前设置保存预设"), onClick = {
                    val pkg = LocalStudio.normalizePackage(presetApp)
                    if (pkg == null) msg = tr("包名无效：要像 com.whatsapp 这样，带点的包名。")
                    else {
                        savePresets(presets.filterNot { it.app == pkg } + LocalStudio.AppPreset(
                            pkg, currentVoice ?: tr("无音色本地"), st.aiSemis, st.indexRate, st.protect, presetLabel))
                        msg = tr("已保存 {0} 的预设。", pkg)
                    }
                }, modifier = Modifier.fillMaxWidth())
                if (pickApp) InstalledAppPicker(onDismiss = { pickApp = false }) { label, pkg ->
                    presetLabel = label; presetApp = pkg; pickApp = false
                }

                Spacer(Modifier.height(12.dp))
                Text(tr("音高校准"), fontWeight = persFontWeight(FontWeight.Medium))
                val myF0 = remember(takes) { if (best >= 0) LocalStudio.estimateF0(takes[best].samples, 16000) else null }
                Text(tr("最好一条里测得你的平均音高：{0}",
                    myF0?.let { "%.0f Hz".format(it) } ?: tr("未测量本地")), fontSize = persFontSize(14f),
                    modifier = Modifier.padding(top = 4.dp))
                var targetHz by remember { mutableStateOf(180f) }
                Text(tr("目标音高：{0} Hz", targetHz.toInt()), fontSize = persFontSize(14f))
                Slider(value = targetHz, onValueChange = { targetHz = it }, valueRange = 80f..320f)
                val suggested = LocalStudio.suggestSemis(myF0, targetHz)
                Text(tr("建议调整：{0}",
                    suggested?.let { "%+.1f st".format(it) } ?: tr("未测量本地")), fontSize = persFontSize(14f))
                TextButton(tr("应用建议音高"), onClick = {
                    if (suggested != null) { vm.setAiSemis(suggested); msg = tr("已应用音高：{0} 半音。", "%.1f".format(suggested)) }
                    else msg = tr("先录一条测你的音高。")
                }, enabled = suggested != null, modifier = Modifier.fillMaxWidth())
                Text(tr("当前音高：{0} 半音 · 检索 {1} · 保护 {2}",
                    "%.1f".format(st.aiSemis), "%.2f".format(st.indexRate), "%.2f".format(st.protect)),
                    fontSize = persFontSize(14f), color = Dim)
            }
        }

        // ---- Rendimiento ----
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("性能本地"), fontWeight = persFontWeight(FontWeight.Medium))
                LaunchedEffect(Unit) { perf = readPerf(ctx, vm, st, currentVoice) }
                val p = perf
                if (p == null) Text(tr("测量中…本地"), fontSize = persFontSize(14f), modifier = Modifier.padding(top = 4.dp))
                else {
                    Text(tr("延迟：{0}本地", p.latencyMs?.let { "$it ms" } ?: tr("未测量本地")), fontSize = persFontSize(14f),
                        modifier = Modifier.padding(top = 4.dp))
                    Text(tr("内存：{0}本地", if (p.memUsedMb != null && p.memTotalMb != null)
                        "${p.memUsedMb} / ${p.memTotalMb} MB" else tr("未测量本地")), fontSize = persFontSize(14f))
                    Text(tr("电池温度：{0}",
                        p.batteryTempC?.let { "%.1f °C".format(it) } ?: tr("未测量本地")), fontSize = persFontSize(14f))
                    Text(tr("引擎：{0} · 实时：{1}", p.engine.ifBlank { tr("无音色本地") },
                        if (p.live) tr("是本地") else tr("否本地")), fontSize = persFontSize(14f))
                    Text(tr("只有实时变声开启时延迟才是真实的；未开启显示未测量，绝不编造数字。"),
                        fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 4.dp))
                }
                TextButton(tr("刷新测量"), onClick = {
                    perf = readPerf(ctx, vm, st, currentVoice)
                    perf?.let { L.i(LocalStudio.medicionLine(it)) }
                }, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

/** Cifras reales del dispositivo; lo que no se puede leer queda null. */
private fun readPerf(ctx: Context, vm: MainViewModel, st: UiState, voice: String?): LocalStudio.Perf {
    val inj = com.taocrypt.micmask.inject.MicInjector
    val mi = android.app.ActivityManager.MemoryInfo()
    val memOk = runCatching {
        (ctx.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).getMemoryInfo(mi); true
    }.getOrDefault(false)
    val batt = runCatching { ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) }.getOrNull()
    val temp = batt?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
        ?.takeIf { it != Int.MIN_VALUE && it > 0 }?.let { it / 10f }
    val mv2 = voice?.let { ModelStore.isMv2(ctx, it) } == true
    return LocalStudio.Perf(
        latencyMs = if (inj.liveOn && inj.perfEst > 0) inj.perfEst else null,
        memUsedMb = if (memOk) (mi.totalMem - mi.availMem) shr 20 else null,
        memTotalMb = if (memOk) mi.totalMem shr 20 else null,
        batteryTempC = temp,
        engine = when { voice == null -> ""; mv2 -> "MeanVC2"; else -> "RVC" },
        npu = null, shizuku = null, live = st.liveOn || inj.liveOn,
    )
}

/**
 * Selector de aplicaciones instaladas para presets por paquete: nombre
 * visible + paquete exacto, con buscador. Solo apps con lanzador (juegos,
 * redes sociales, mensajería…), ordenadas por nombre.
 */
@Composable
private fun InstalledAppPicker(onDismiss: () -> Unit, onPick: (String, String) -> Unit) {
    val ctx = LocalContext.current
    var query by remember { mutableStateOf("") }
    val apps = remember {
        runCatching {
            val pm = ctx.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            pm.queryIntentActivities(intent, 0)
                .map { it.activityInfo.packageName to it.loadLabel(pm).toString() }
                .distinctBy { it.first }
                .sortedBy { it.second.lowercase() }
        }.getOrDefault(emptyList())
    }
    val shown = apps.filter { (pkg, label) ->
        query.isBlank() || label.contains(query, true) || pkg.contains(query, true)
    }.take(80)
    WindowDialog(show = true, title = tr("选择已安装应用"), onDismissRequest = onDismiss) {
        Column {
            TextField(value = query, onValueChange = { query = it.take(60) },
                label = tr("搜索应用或包名"), singleLine = true, modifier = Modifier.fillMaxWidth())
            Column(Modifier.height(360.dp).verticalScroll(rememberScrollState())) {
                if (shown.isEmpty()) Text(tr("没有找到应用。"), fontSize = persFontSize(14f), modifier = Modifier.padding(top = 12.dp))
                shown.forEach { (pkg, label) ->
                    Column(Modifier.fillMaxWidth().clickable { onPick(label, pkg) }.padding(vertical = 8.dp)) {
                        Text(label, fontSize = persFontSize(17f))
                        Text(pkg, fontSize = persFontSize(14f), color = Dim)
                    }
                }
            }
            TextButton(tr("取消"), onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}
