package com.taocrypt.micmask.ui2

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.Availability
import com.taocrypt.micmask.ComputeMode
import com.taocrypt.micmask.LatencyOptions
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.OptionMode
import com.taocrypt.micmask.PerfMetrics
import com.taocrypt.micmask.PerfSample
import com.taocrypt.micmask.QualityGuard
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Fase 21: Ajustes → Rendimiento (selector CPU/GPU/NPU/Automático, métricas
 * reales, opciones de latencia extrema) y línea compacta de métricas para la
 * tarjeta Cambiar voz. Lo no expuesto por el sistema se muestra «sin medir»,
 * nunca un número inventado.
 */

private val PerfSummary @Composable get() = MiuixTheme.colorScheme.onSurfaceVariantSummary

@Composable
private fun PerfChips(items: List<Pair<Int, String>>, sel: Int, enabled: Boolean = true, onPick: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (i, t) ->
            val on = sel == i
            Box(
                Modifier.weight(1f).height(34.dp).clip(persShape())
                    .futuristicButton(persShape(), selected = on)
                    .clickable(enabled = enabled) { onPick(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    t, fontSize = persFontSize(14f), maxLines = 1,
                    color = if (on) persColors().accent else MiuixTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

private fun pct(v: Float?): String = v?.let { "%.0f%%".format(it) } ?: tr("未测")
private fun temp(v: Float?): String = v?.let { "%.1f°C".format(it) } ?: tr("未测")

/** Muestreo 1 s en hilo de fondo mientras la sección está visible. */
@Composable
private fun rememberPerfSample(): PerfSample? {
    val ctx = LocalContext.current
    var sample by remember { mutableStateOf(PerfMetrics.latest) }
    LaunchedEffect(Unit) {
        while (true) {
            sample = withContext(Dispatchers.IO) { runCatching { PerfMetrics.sample(ctx) }.getOrNull() } ?: sample
            delay(1000)
        }
    }
    return sample
}

@Composable
private fun PerfMetricsText(sample: PerfSample?) {
    if (sample == null) {
        Text(tr("正在测量…"), fontSize = persFontSize(14f), color = PerfSummary, modifier = Modifier.padding(top = 6.dp))
        return
    }
    Text(
        tr("CPU 本进程 {0} · 系统 {1}", pct(sample.procCpuPct), pct(sample.sysCpuPct)),
        fontSize = persFontSize(14f), color = PerfSummary, modifier = Modifier.padding(top = 6.dp),
    )
    Text(
        tr("GPU 占用 {0} · 频率 {1}", pct(sample.gpuBusyPct), pct(sample.gpuFreqPct)) +
            " · " + tr("NPU 频率 {0}", pct(sample.npuFreqPct)),
        fontSize = persFontSize(14f), color = PerfSummary,
    )
    Text(
        tr("电池 {0} · 芯片 {1} · 温控 {2}", temp(sample.batteryTempC), temp(sample.socTempC),
            if (sample.thermalStatus < 0) tr("未测") else sample.thermalStatus.toString()),
        fontSize = persFontSize(14f), color = PerfSummary,
    )
    if (sample.gpuBusyPct == null && sample.npuFreqPct == null)
        Text(tr("本机系统不向 App 暴露 GPU/NPU 占用，显示「未测」，不会估算"), fontSize = persFontSize(11f), color = PerfSummary)
    val hist = PerfMetrics.history.snapshot()
    if (hist.size >= 3) {
        val cpu = hist.mapNotNull { it.procCpuPct }
        if (cpu.isNotEmpty()) Text(
            tr("最近 {0} 秒本进程 CPU 平均 {1} · 最高 {2}", hist.size, pct(cpu.average().toFloat()), pct(cpu.maxOrNull())),
            fontSize = persFontSize(11f), color = PerfSummary,
        )
    }
}

/** Línea compacta para la tarjeta Cambiar voz (solo con la voz en vivo o siempre que se muestre). */
@Composable
internal fun PerfMetricsLine() {
    val sample = rememberPerfSample()
    if (sample == null) return
    Text(
        "CPU ${pct(sample.procCpuPct)}/${pct(sample.sysCpuPct)} · GPU ${pct(sample.gpuBusyPct)} · NPU ${pct(sample.npuFreqPct)} · ${temp(sample.batteryTempC)}",
        fontSize = persFontSize(11f), color = PerfSummary, maxLines = 1,
    )
}

/** Sección completa dentro de «Rendimiento y latencia» (AiAdvanced). */
@Composable
internal fun PerfSection(vm: MainViewModel, st: UiState) {
    var gen by remember { mutableIntStateOf(0) }
    val mode = remember(gen, vm.aiResetGen.intValue) { vm.computeMode() }
    val guard = remember(gen, vm.aiResetGen.intValue) { vm.qualityGuard() }
    val npuArch = remember { vm.npuArch() }
    var npuHave by remember { mutableStateOf(vm.npuInstalled()) }
    var gpuHave by remember { mutableStateOf(vm.gpuInstalled()) }
    var dlBusy by remember { mutableStateOf(false) }
    var qnnAsk by remember { mutableStateOf(false) }
    val qnnCtx = LocalContext.current

    Text(tr("计算引擎"), Modifier.padding(top = 14.dp), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold))
    PerfChips(
        listOf(
            ComputeMode.AUTO.v to tr("自动"), ComputeMode.CPU.v to "CPU",
            ComputeMode.GPU.v to "GPU", ComputeMode.NPU.v to "NPU",
        ), mode.v,
    ) { vm.setComputeMode(ComputeMode.of(it)); gen++ }
    Text(
        when (mode) {
            ComputeMode.AUTO -> tr("自动：每个模型都短测各引擎（p95），选稳定且不发热的最快一个；结果按模型保存")
            ComputeMode.CPU -> tr("CPU：声码器用 NEON/ORT，HuBERT 与音高也在 CPU；最稳，最耗 CPU")
            ComputeMode.GPU -> tr("GPU：声码器、HuBERT 与音高走高通 QNN GPU（Adreno）；不可用时自动回退 CPU 并说明原因")
            ComputeMode.NPU -> tr("NPU：声码器、HuBERT 与音高走骁龙 NPU（QNN HTP）或天玑 NPU；不可用时自动回退 CPU 并说明原因")
        },
        fontSize = persFontSize(14f), color = PerfSummary, modifier = Modifier.padding(top = 6.dp),
    )
    // Estado real de librerías y fallback honesto
    Text(
        when {
            npuArch == null && !vm.mtkNpu() -> tr("本机不是已知骁龙/天玑 NPU 机型：GPU/NPU 不可用，只能用 CPU")
            mode == ComputeMode.GPU && !gpuHave -> tr("还没下载 QNN GPU 组件（约 2 MB）：现在实际用 CPU，下载后才用 GPU")
            mode == ComputeMode.NPU && npuArch != null && !npuHave -> tr("还没下载 NPU 组件：现在实际用 CPU，下载后才用 NPU")
            gpuHave -> tr("QNN GPU 组件已下载；NPU 组件{0}", if (npuHave) tr("已下载") else tr("未下载"))
            else -> tr("GPU 组件未下载（可选，约 2 MB）；自动模式下载后也会测 GPU")
        },
        fontSize = persFontSize(14f), color = PerfSummary, modifier = Modifier.padding(top = 4.dp),
    )
    if (npuArch != null && (!npuHave || !gpuHave)) {
        // No. 46 (A60): esta vía también pide la licencia QNN antes de
        // descargar, y la etiqueta dice si incluye GPU de verdad.
        val includesGpu = mode == ComputeMode.GPU || mode == ComputeMode.AUTO
        TextButton(
            if (dlBusy) tr("下载中…")
            else if (includesGpu) tr("下载 QNN 组件（含 GPU）")
            else tr("Descargar componentes QNN (sin GPU en este modo)"),
            onClick = {
                if (!dlBusy) {
                    if (vm.qnnLicenseAccepted()) {
                        dlBusy = true
                        vm.npuDownload { ok -> dlBusy = false; npuHave = vm.npuInstalled(); gpuHave = vm.gpuInstalled() }
                    } else qnnAsk = true
                }
            },
            modifier = Modifier.padding(top = 4.dp),
        )
    }
    if (qnnAsk) {
        WindowDialog(show = true, title = tr("下载 NPU 组件"), onDismissRequest = { qnnAsk = false }) {
            Text(tr("NPU 加速需要高通 QNN 运行库。它由高通按自己的许可发布，不属于 MicMask 的开源部分；App 会直接从 Maven Central 或其国内镜像下载官方包，逐个校验后只存在本机。"),
                fontSize = persFontSize(17f))
            Text(tr("继续即表示你同意高通的许可条款（禁止逆向等）。"),
                fontSize = persFontSize(17f), modifier = Modifier.padding(top = 8.dp))
            Text(tr("查看许可"), Modifier.padding(top = 8.dp).clip(persShape())
                .clickable { openUrl(qnnCtx, com.taocrypt.micmask.QnnPack.LICENSE_URL) }
                .padding(vertical = 4.dp),
                fontSize = persFontSize(17f), color = MiuixTheme.colorScheme.primary)
            Row(Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(tr("取消"), onClick = { qnnAsk = false }, modifier = Modifier.weight(1f))
                TextButton(tr("同意并下载"), onClick = {
                    vm.setQnnLicenseAccepted(); qnnAsk = false; dlBusy = true
                    vm.npuDownload { ok -> dlBusy = false; npuHave = vm.npuInstalled(); gpuHave = vm.gpuInstalled() }
                }, modifier = Modifier.weight(1f))
            }
        }
    }
    // Benchmark guardado por modelo
    val bench = remember(gen, st.liveVoice) { vm.perfBenchFor(st.liveVoice) }
    if (bench.isNotEmpty()) {
        Text(tr("本模型引擎测速（p95，实测）"), Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), fontWeight = persFontWeight(FontWeight.SemiBold))
        bench.sortedBy { it.p95 }.forEach { r ->
            Text(
                "${r.engine.kind} · p50 ${r.p50} ms · p95 ${r.p95} ms · max ${r.max} ms" +
                    if (r.stable) "" else " · " + tr("不稳定"),
                fontSize = persFontSize(14f), color = PerfSummary,
            )
        }
    } else {
        Text(tr("本模型还没有引擎测速记录：开始变声或点「性能测试」后会实测并保存"), fontSize = persFontSize(14f), color = PerfSummary, modifier = Modifier.padding(top = 6.dp))
    }

    Text(tr("实时指标"), Modifier.padding(top = 14.dp), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold))
    PerfMetricsText(rememberPerfSample())

    Text(tr("音质保护"), Modifier.padding(top = 14.dp), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold))
    PerfChips(listOf(QualityGuard.AUTO.v to tr("自动"), QualityGuard.MANUAL.v to tr("手动")), guard.v) {
        vm.setQualityGuard(QualityGuard.of(it)); gen++
    }
    Text(
        if (guard == QualityGuard.AUTO) tr("自动：会降音质的选项在「自动」下不启用，你手动打开才用")
        else tr("手动：选项完全按你的选择，不做音质拦截"),
        fontSize = persFontSize(14f), color = PerfSummary, modifier = Modifier.padding(top = 6.dp),
    )

    Text(tr("极限延迟选项"), Modifier.padding(top = 14.dp), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold))
    Text(tr("每项可设自动/手动/关；不可用的会说明原因，不会假装开启"), fontSize = persFontSize(14f), color = PerfSummary)
    LatencyOptions.ALL.forEach { opt ->
        val m = remember(gen, opt.id) { vm.perfOptionMode(opt.id) }
        val eff = LatencyOptions.effective(opt, m, guard)
        Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(tr(opt.titleKey), Modifier.weight(1f), fontSize = persFontSize(17f))
                Text(
                    when (eff) {
                        LatencyOptions.Effective.ON -> tr("已启用")
                        LatencyOptions.Effective.OFF -> tr("已关闭")
                        LatencyOptions.Effective.BLOCKED_QUALITY -> tr("音质保护拦截")
                        LatencyOptions.Effective.UNAVAILABLE -> tr("不可用")
                    },
                    fontSize = persFontSize(14f),
                    color = if (eff == LatencyOptions.Effective.ON) MiuixTheme.colorScheme.primary else PerfSummary,
                )
            }
            Text(tr(opt.descKey), fontSize = persFontSize(14f), color = PerfSummary)
            Text(tr("收益：{0}", tr(opt.gainKey)), fontSize = persFontSize(14f), color = PerfSummary)
            Text(tr("代价：{0}", tr(opt.costKey)), fontSize = persFontSize(14f), color = PerfSummary)
            if (opt.availability != Availability.REAL && opt.noteKey.isNotEmpty())
                Text(tr(opt.noteKey), fontSize = persFontSize(14f), color = PerfSummary)
            PerfChips(
                listOf(OptionMode.AUTO.v to tr("自动"), OptionMode.MANUAL.v to tr("手动"), OptionMode.OFF.v to tr("关")),
                m.v, enabled = opt.availability != Availability.UNAVAILABLE,
            ) { vm.setPerfOptionMode(opt.id, OptionMode.of(it)); gen++ }
        }
    }
}
