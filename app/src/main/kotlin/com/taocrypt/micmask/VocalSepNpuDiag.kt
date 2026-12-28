package com.taocrypt.micmask

import ai.onnxruntime.OnnxJavaType
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import micmask.core.NpuPrepGuard
import micmask.core.OnnxSub
import micmask.core.VocalSepNpuCheck
import micmask.core.VocalSepNpuGraph
import java.io.File
import java.io.RandomAccessFile
import java.nio.FloatBuffer

/**
 * test6（用户 12-28 17:10）：「NPU 分离精度诊断」，开发者向，只在骁龙上可用。入口：文件变声页「分离用 NPU」开关下的「NPU 分离精度诊断（开发者）」。
 *
 * 起因（真机 observed，V2329A / SM8650 / V75 / QNN 2.42.0，17:07–17:08）：test5 的 fp16 安全模板 b9cad6ea 编译 34.9 s、1 个 QNN 分区、0 个 CPU 节点、
 * 单窗 94 ms，校验仍只有 15.3 / 16.6 dB——LayerNorm 平方溢出不是（或不是唯一）HTP 上的原因（inferred：HTP 可能把 LN 融合成原生算子或内部 fp32 累加）。
 *
 * 两部分（每次编译都在独立线程，[NpuPrepGuard.await] 管超时 / 取消；编译出的 QNN 上下文写临时目录 cacheDir/vsnpu-diag/，跑完整个删掉）：
 *  1. 逐段定位（[BLOCKS]）：按 [OnnxSub.checkpoints] 把折叠图截成「输入 → 第 k 块输出」的前缀子图（split、enc1、enc2、down2、dual.0 内部四处残差、
 *     dual.1–4、dec2、dec1、mask、整图），每个子图在 HTP（fp16、finalization 1，同正常路径）编译跑一遍，和同一子图的 ORT CPU fp32 比 SNR，
 *     逐个写日志：块名、节点数、编译耗时、QNN 分区 / CPU 节点数、单次耗时、SNR、参考最大绝对值、NPU 输出里的 NaN / Inf 个数。
 *  2. QNN 选项组合（[OPTIONS]）：整图各编译一次、两组固定样本取最小 SNR，记单窗耗时：基线（同正常路径）、enable_htp_fp16_precision=0、
 *     GELU（Div→Erf→Add→Mul→Mul）留 CPU、Softmax 留 CPU、LayerNorm（/norm1/ /norm2/ /fp16safe/）留 CPU、finalization=3（超时 300 s，放最后）。
 *     「留 CPU」是自己切段（[OnnxSub.segments]）：QNN 段编译成 HTP 图、CPU 段用 ORT CPU，按拓扑序依次跑、在 Kotlin 里传张量；单窗耗时 = 各段单次耗时之和。
 *     沙箱（ORT 1.29 CPU，真实权重）：前缀子图输出与整图中间张量逐位一致；三种切段全走 CPU 时对整图约 100 dB（各段内融合不同带来的差，是这一项的上限）。
 *  3. test7「GELU 写法与区域」（[GELU]，[geluSection]）：各 GELU 写法整图编译、按区域切段留 CPU、图尾复数乘法放 CPU；逐段定位和选项组合改用正常路径的图变体。
 * 诊断不读不写正常路径的结论文件（.json）、不动工作目录里的 QNN 上下文缓存，阈值不变；结果只进日志和弹窗。
 * 诊断期间不能开始转换（MainViewModel 拦下）；放弃等待的编译线程记进 [VocalSepNpu.lingerAdd]，那期间正常路径也不开始新的 NPU 准备。
 */
internal object VocalSepNpuDiag {
    const val BLOCKS = 1
    const val OPTIONS = 2
    /** test7：GELU 写法 / 区域 / 图尾复数乘法 */
    const val GELU = 4
    const val ALL = 7

    private const val TAG = "NPU 分离精度诊断"
    private const val COMPILE_TIMEOUT_MS = 180_000L
    private const val FIN3_TIMEOUT_MS = 300_000L

    /** 进行中时为界面进度文字，否则 null */
    val progress = MutableStateFlow<String?>(null)
    /** 最近一次诊断的结果摘要（弹窗显示），没跑过为 null */
    val summary = MutableStateFlow<String?>(null)
    @Volatile private var cancelReq = false

    fun cancel() { if (progress.value != null && !cancelReq) { cancelReq = true; L.i("$TAG：用户点了「停止诊断」") } }

    /** 本机能不能跑（骁龙 + 已下载 NPU 组件；天玑不支持诊断） */
    fun supported(): Boolean = !MtkVocoder.supported && QnnPack.deviceArch() != null

    /** test6 真机（SM8650）：逐段 5.7 分钟、选项组合 5.9 分钟；test7 的 GELU 一组按 9 次整图编译（每次 35–60 s）+ 4 组切段 + 1 次图尾估 */
    fun estimate(mode: Int): String = when (mode) {
        BLOCKS -> tr("约 5–7 分钟")
        OPTIONS -> tr("约 5–10 分钟")
        GELU -> tr("约 12–18 分钟")
        else -> tr("约 25–35 分钟")
    }

    fun modeName(mode: Int): String = when (mode) {
        BLOCKS -> tr("逐段定位"); OPTIONS -> tr("QNN 选项组合"); GELU -> tr("GELU 写法与区域"); else -> tr("全部")
    }

    private class Stop(msg: String) : Exception(msg)

    private class Out(val data: FloatArray, val shape: LongArray)
    private class Q(val outs: List<Map<String, Out>>, val compileMs: Long, val runMs: Long, val ctxSum: String)

    fun run(ctx: Context, mode: Int) {
        if (progress.value != null) return
        cancelReq = false
        summary.value = null
        progress.value = tr("准备诊断…")
        val tmp = File(ctx.cacheDir, "vsnpu-diag")
        val lines = ArrayList<String>()
        val t0 = System.currentTimeMillis()
        try {
            if (!supported()) throw Stop(tr("这台手机不是支持的骁龙芯片，诊断只支持骁龙 NPU"))
            if (!VocalSepStore.ready(ctx)) throw Stop(tr("先下载或导入标准档人声分离模型"))
            if (VocalSepNpu.lingeringCount() > 0) throw Stop(tr("上次的 NPU 准备还在后台进行，等它结束或重启 App 后再诊断"))
            val qnnDir = VocalSepNpu.qnnLoad(ctx)
            val env = OrtEnvironment.getEnvironment()
            val tpl = VocalSepStore.template(ctx)
            val dir = VocalSepNpu.workDir(ctx)
            progress.value = tr("常量折叠…")
            val folded = VocalSepNpu.fold(env, tpl, dir).first
            tmp.deleteRecursively(); tmp.mkdirs()
            val m0 = OnnxSub.parse(folded.readBytes())
            // test7：逐段定位、选项组合用正常路径的 NPU 图变体（VocalSepNpu.NPU_VARIANT）；GELU 一组从原折叠图出发逐个改写
            val mv = VocalSepNpuGraph.apply(m0, VocalSepNpu.NPU_VARIANT)
            val m = mv.model
            RandomAccessFile(File(folded.path + ".data"), "r").use { raf ->
                val rd: (OnnxSub.Ext) -> ByteArray = { e ->
                    val n = if (e.length >= 0) e.length.toInt() else (raf.length() - e.offset).toInt()
                    ByteArray(n).also { synchronized(raf) { raf.seek(e.offset); raf.readFully(it) } }
                }
                val soc = QnnPack.deviceSoc() ?: "?"
                val parts = listOfNotNull("逐段定位".takeIf { mode and BLOCKS != 0 }, "QNN 选项组合".takeIf { mode and OPTIONS != 0 }, "GELU 写法与区域".takeIf { mode and GELU != 0 })
                L.i("$TAG：开始（${parts.joinToString(" + ")}，预计 ${estimate(mode)}）" +
                    "$soc · ${QnnPack.deviceArch()} · QNN ${QnnPack.VERSION} · ORT ${env.version} · 模板 ${VocalSepNpu.tplTagNow()} 图 g${VocalSepNpu.GRAPH}，" +
                    "折叠图 ${m0.nodes.size} 个节点；正常路径 NPU 图变体 ${VocalSepNpu.NPU_VARIANT.tag}（${VocalSepNpu.NPU_VARIANT.gelu.label}，改写 ${mv.count} 处 GELU，" +
                    "${m.nodes.size} 个节点，逐段定位 / 选项组合用它）；临时目录 ${tmp.path}（跑完删除）；不改正常路径的结论文件")
                if (mode and BLOCKS != 0) blocks(env, qnnDir, tmp, m, rd, lines)
                if (mode and OPTIONS != 0) options(env, qnnDir, tmp, m, rd, lines)
                if (mode and GELU != 0) geluSection(env, qnnDir, tmp, m0, rd, lines)
            }
            val head = tr("诊断完成，用时 {0} 秒。详细结果已写进日志（搜「{1}」），可导出日志发给开发者。", (System.currentTimeMillis() - t0) / 1000, TAG)
            summary.value = head + "\n\n" + lines.joinToString("\n")
            L.i("$TAG：完成，用时 ${(System.currentTimeMillis() - t0) / 1000} 秒\n" + lines.joinToString("\n"))
        } catch (e: Throwable) {
            val why = when (e) { is Stop -> e.message ?: ""; is VocalSepNpu.Unavailable -> e.message ?: ""; else -> e.message?.take(120) ?: e.javaClass.simpleName }
            if (e is Stop || e is VocalSepNpu.Unavailable) L.w("$TAG：停止：$why") else L.e("$TAG：出错", e)
            summary.value = tr("诊断没有跑完：{0}", why) + (if (lines.isNotEmpty()) "\n\n" + tr("已完成的部分：") + "\n" + lines.joinToString("\n") else "") +
                "\n\n" + tr("详细结果已写进日志（搜「{0}」）。", TAG)
        } finally {
            tmp.deleteRecursively()
            progress.value = null
            cancelReq = false
        }
    }

    // ---------------------------------------------------------------- 会话

    private fun cpuOpts() = OrtSession.SessionOptions().apply {
        setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT); setIntraOpNumThreads(4); setInterOpNumThreads(1)
    }

    private fun qnnOpts(qnnDir: File, fp16: String, fin: String, gen: File?) = OrtSession.SessionOptions().apply {
        setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        setIntraOpNumThreads(2); setInterOpNumThreads(1)
        addQnn(mapOf(
            "backend_path" to File(qnnDir, "libQnnHtp.so").absolutePath,
            "htp_performance_mode" to "burst",
            "enable_htp_fp16_precision" to fp16,
            "htp_graph_finalization_optimization_mode" to fin,
        ))
        if (gen != null) {
            addConfigEntry("ep.context_enable", "1")
            addConfigEntry("ep.context_file_path", gen.absolutePath)
            addConfigEntry("ep.context_embed_mode", "1")
        }
    }

    /** 跑一次：[inputs] 名 → 张量，返回 [outNames] 的结果（拷贝） */
    private fun runOnce(env: OrtEnvironment, s: OrtSession, inputs: Map<String, Out>, outNames: List<String>): Map<String, Out> {
        val ts = inputs.mapValues { (_, v) -> OnnxTensor.createTensor(env, FloatBuffer.wrap(v.data), v.shape) }
        try {
            s.run(ts).use { r ->
                return outNames.associateWith { n ->
                    val t = r.get(n).orElseThrow { IllegalStateException("没有输出 $n") } as OnnxTensor
                    if (t.info.type != OnnxJavaType.FLOAT) throw Stop("输出 $n 不是 float（${t.info.type}）")
                    val fb = t.floatBuffer; val a = FloatArray(fb.remaining()); fb.get(a); Out(a, t.info.shape)
                }
            }
        } finally { ts.values.forEach { it.close() } }
    }

    private fun cpuRun(env: OrtEnvironment, model: ByteArray, xs: List<Map<String, Out>>, outNames: List<String>): List<Map<String, Out>> =
        cpuOpts().use { so -> env.createSession(model, so).use { s -> xs.map { runOnce(env, s, it, outNames) } } }

    /**
     * 在 HTP 上编译 [model]（独立线程，最多等 [timeoutMs]，可停止），上下文写临时目录，再从上下文加载，对每组输入各跑一次（先热身一次）。
     * 放弃等待时原生编译线程留在后台：记进 [VocalSepNpu.lingerAdd]，它结束后删掉自己写的文件，然后抛 [Stop] 结束整个诊断。
     */
    private fun qnnRun(env: OrtEnvironment, qnnDir: File, tmp: File, label: String, model: ByteArray, fp16: String, fin: String, timeoutMs: Long,
                       xs: List<Map<String, Out>>, outNames: List<String>, tick: (Long) -> Unit): Q {
        val ctxF = File(tmp, "d${System.nanoTime()}.ctx.onnx")
        val r = NpuPrepGuard.await("vsnpu-diag", timeoutMs = timeoutMs, cancelled = { cancelReq }, onTick = tick,
            onLate = { res, ms ->
                VocalSepNpu.lingerDone(); ctxF.delete()
                L.i("$TAG：放弃等待的编译（$label）在开始后 ${ms / 1000} 秒${if (res.isSuccess) "完成" else "以失败结束：" + res.exceptionOrNull()?.message?.take(120)}，文件已删")
            }) {
            qnnOpts(qnnDir, fp16, fin, ctxF).use { so -> env.createSession(model, so).close() }
            if (!ctxF.isFile || ctxF.length() == 0L) throw IllegalStateException("没生成 QNN 上下文文件")
        }
        val compileMs = when (r) {
            is NpuPrepGuard.Outcome.Done -> r.waitedMs
            is NpuPrepGuard.Outcome.Failed -> { ctxF.delete(); throw r.error }
            is NpuPrepGuard.Outcome.Abandoned -> {
                VocalSepNpu.lingerAdd()
                throw Stop(if (r.kind == NpuPrepGuard.KIND_TIMEOUT) tr("「{0}」编译超过 {1} 秒，诊断到此为止（编译线程留在后台跑完）", label, timeoutMs / 1000)
                    else tr("已停止"))
            }
        }
        val sum = QnnHubert.ctxSummaryOf(ctxF)
        try {
            return qnnOpts(qnnDir, fp16, fin, null).use { so ->
                env.createSession(ctxF.absolutePath, so).use { s ->
                    runOnce(env, s, xs.first(), outNames)
                    var best = Long.MAX_VALUE
                    val outs = xs.map { x -> val a = System.nanoTime(); val o = runOnce(env, s, x, outNames); best = minOf(best, (System.nanoTime() - a) / 1_000_000); o }
                    Q(outs, compileMs, best, sum)
                }
            }
        } finally { ctxF.delete() }
    }

    private fun stat(ref: FloatArray, got: FloatArray): String {
        var mx = 0f; var bad = 0; var err = 0f
        for (i in ref.indices) { mx = maxOf(mx, kotlin.math.abs(ref[i])); val g = got[i]; if (!g.isFinite()) bad++ else err = maxOf(err, kotlin.math.abs(g - ref[i])) }
        return "参考最大绝对值 %.4g，NPU 非有限值 %d 个，最大误差 %.4g".format(mx, bad, err)
    }
    private fun db(s: Double) = if (s.isNaN()) "NaN" else "%.1f".format(s)
    private fun check() { if (cancelReq) throw Stop(tr("已停止")) }

    private fun spec(seed: Long) = mapOf("spec" to Out(VocalSepNpuCheck.sampleSpec(seed), longArrayOf(1, 4, micmask.core.VocalSep.BINS.toLong(), micmask.core.VocalSep.FRAMES.toLong())))

    // ---------------------------------------------------------------- 1. 逐段定位

    private fun blocks(env: OrtEnvironment, qnnDir: File, tmp: File, m: OnnxSub.Model, rd: (OnnxSub.Ext) -> ByteArray, lines: MutableList<String>) {
        val cps = OnnxSub.checkpoints(m)
        val x = listOf(spec(VocalSepNpuCheck.SEEDS[0]))
        val inName = m.inputs.firstOrNull()?.name ?: "spec"
        val xi = x.map { mapOf(inName to it.getValue("spec")) }
        L.i("$TAG [逐段]：${cps.size} 个截断点：${cps.joinToString("、") { it.first }}；图变体 ${VocalSepNpu.NPU_VARIANT.tag}，HTP fp16=1 finalization=1（同正常路径），固定样本 1 组（种子 ${VocalSepNpuCheck.SEEDS[0]}），每个子图和自己的 ORT CPU fp32 比")
        lines += tr("【逐段定位】（图变体 {0}，HTP 对同一子图的 ORT CPU，SNR 越低误差越大）", VocalSepNpu.NPU_VARIANT.tag)
        var firstBad: String? = null
        for ((i, cp) in cps.withIndex()) {
            check()
            val (label, t) = cp
            val idx = OnnxSub.ancestors(m, listOf(t))
            val model = OnnxSub.build(m, idx, OnnxSub.graphInputs(m), listOf(t), rd)
            val head = tr("逐段定位 {0}/{1}：{2}（{3} 个节点）", i + 1, cps.size, label, idx.size)
            progress.value = head
            val ref = cpuRun(env, model, xi, listOf(t)).first().getValue(t)
            val q = try {
                qnnRun(env, qnnDir, tmp, label, model, "1", VocalSepQnn.FINALIZE, COMPILE_TIMEOUT_MS, xi, listOf(t)) { ms ->
                    progress.value = head + "\n" + tr("编译中，已等待 {0} 秒", ms / 1000)
                }
            } catch (e: Stop) { throw e } catch (e: Throwable) {
                L.e("$TAG [逐段 ${i + 1}/${cps.size}] $label：HTP 编译或运行失败", e)
                lines += "%s：%s".format(label, tr("HTP 编译或运行失败（{0}）", QnnHubert.qnnErrName(e.message).ifEmpty { e.message?.take(60) ?: e.javaClass.simpleName }))
                continue
            }
            val got = q.outs.first().getValue(t)
            val s = VocalSepNpuCheck.snrDb(ref.data, got.data)
            L.i("$TAG [逐段 ${i + 1}/${cps.size}] $label：输出 $t ${ref.shape.joinToString("×")}，节点 ${idx.size}，编译 ${q.compileMs}ms（${q.ctxSum}），" +
                "单次 ${q.runMs}ms，SNR ${db(s)} dB，${stat(ref.data, got.data)}")
            lines += tr("{0}：SNR {1} dB（{2} 个节点，编译 {3} 秒）", label, db(s), idx.size, q.compileMs / 1000)
            if (firstBad == null && (s.isNaN() || s < VocalSepNpuCheck.ON_DB)) firstBad = label
        }
        val fb = firstBad
        L.i("$TAG [逐段]：" + (if (fb != null) "第一个低于 ${VocalSepNpuCheck.ON_DB} dB 的截断点是「$fb」" else "所有截断点都不低于 ${VocalSepNpuCheck.ON_DB} dB"))
        lines += if (fb != null) tr("第一个低于 {0} dB 的位置：{1}", VocalSepNpuCheck.ON_DB.toInt(), fb) else tr("所有位置都不低于 {0} dB", VocalSepNpuCheck.ON_DB.toInt())
    }

    // ---------------------------------------------------------------- 2. QNN 选项组合

    private fun options(env: OrtEnvironment, qnnDir: File, tmp: File, m: OnnxSub.Model, rd: (OnnxSub.Ext) -> ByteArray, lines: MutableList<String>) {
        val inName = m.inputs.firstOrNull()?.name ?: "spec"
        val outName = m.outputs.first()
        val xs = VocalSepNpuCheck.SEEDS.map { mapOf(inName to spec(it).getValue("spec")) }
        progress.value = tr("QNN 选项组合：计算 CPU 参考…")
        val full = OnnxSub.build(m, m.nodes.indices.toList(), OnnxSub.graphInputs(m), m.outputs, rd)
        val refs = cpuRun(env, full, xs, listOf(outName)).map { it.getValue(outName).data }
        lines += tr("【QNN 选项组合】（图变体 {0}，整图，两组固定样本取最小 SNR，和同一图的 ORT CPU 比）", VocalSepNpu.NPU_VARIANT.tag)
        L.i("$TAG [选项]：图变体 ${VocalSepNpu.NPU_VARIANT.tag} 整图 ${m.nodes.size} 个节点，两组固定样本（种子 ${VocalSepNpuCheck.SEEDS.joinToString("/")}），和整图 ORT CPU fp32 比，取最小")
        fun report(label: String, outs: List<FloatArray>, compileMs: Long, runMs: Long, extra: String) = reportLine("选项", refs, label, outs, compileMs, runMs, extra, lines)
        val whole = listOf(
            Triple(tr("基线（fp16 精度=1，finalization=1，同正常路径）"), "1", VocalSepQnn.FINALIZE),
            Triple(tr("enable_htp_fp16_precision=0"), "0", "1"),
        )
        for ((label, fp16, fin) in whole) {
            check()
            progress.value = tr("QNN 选项组合：{0}", label)
            runCatching {
                qnnRun(env, qnnDir, tmp, label, full, fp16, fin, COMPILE_TIMEOUT_MS, xs, listOf(outName)) { ms -> progress.value = tr("QNN 选项组合：{0}", label) + "\n" + tr("编译中，已等待 {0} 秒", ms / 1000) }
            }.onSuccess { q -> report(label, q.outs.map { it.getValue(outName).data }, q.compileMs, q.runMs, q.ctxSum) }
             .onFailure { e -> if (e is Stop) throw e; failLine(label, e, lines) }
        }
        val forced = listOf(
            tr("GELU（Erf）留 CPU") to OnnxSub.geluNodes(m),
            tr("Softmax 留 CPU") to OnnxSub.softmaxNodes(m),
            tr("LayerNorm 留 CPU") to OnnxSub.lnNodes(m),
        )
        for ((label, set) in forced) {
            check()
            runCatching { partitioned(env, qnnDir, tmp, m, rd, label, set, xs, outName) }
                .onSuccess { (outs, c, r, extra) -> report(label, outs, c, r, extra) }
                .onFailure { e -> if (e is Stop) throw e; failLine(label, e, lines) }
        }
        check()
        val l3 = tr("finalization=3（最长等 300 秒）")
        progress.value = tr("QNN 选项组合：{0}", l3)
        runCatching {
            qnnRun(env, qnnDir, tmp, l3, full, "1", "3", FIN3_TIMEOUT_MS, xs, listOf(outName)) { ms -> progress.value = tr("QNN 选项组合：{0}", l3) + "\n" + tr("编译中，已等待 {0} 秒", ms / 1000) }
        }.onSuccess { q -> report(l3, q.outs.map { it.getValue(outName).data }, q.compileMs, q.runMs, q.ctxSum) }
         .onFailure { e -> if (e is Stop) throw e; failLine(l3, e, lines) }
    }

    /** 一组结果：日志一行（SNR 各组、编译、单窗、分区、误差统计）+ 弹窗摘要一行（SNR、单窗、编译、分区数） */
    private fun reportLine(sec: String, refs: List<FloatArray>, label: String, outs: List<FloatArray>, compileMs: Long, runMs: Long, extra: String, lines: MutableList<String>) {
        val ss = refs.indices.map { VocalSepNpuCheck.snrDb(refs[it], outs[it]) }
        val worst = if (ss.any { it.isNaN() }) Double.NaN else ss.min()
        L.i("$TAG [$sec] $label：SNR ${db(worst)} dB（${ss.joinToString("/") { db(it) }}），编译 ${compileMs}ms，单窗 ${runMs}ms，$extra，${stat(refs[0], outs[0])}")
        val parts = Regex("QNN 分区 (\\d+) 个").find(extra)?.groupValues?.get(1) ?: Regex("共 (\\d+) 个 QNN 分区").find(extra)?.groupValues?.get(1) ?: "?"
        lines += tr("{0}：SNR {1} dB，单窗 {2} ms，编译 {3} 秒，QNN 分区 {4}", label, db(worst), runMs, compileMs / 1000, parts)
    }

    private fun failLine(label: String, e: Throwable, lines: MutableList<String>) {
        L.e("$TAG [选项] $label：失败", e)
        lines += "%s：%s".format(label, tr("失败（{0}）", QnnHubert.qnnErrName(e.message).ifEmpty { e.message?.take(60) ?: e.javaClass.simpleName }))
    }

    /** 界面用的写法名（与 [VocalSepNpuGraph.Gelu.label] 同义，日志里用 label 原文） */
    fun geluLabel(g: VocalSepNpuGraph.Gelu): String = when (g) {
        VocalSepNpuGraph.Gelu.NATIVE -> tr("原生 Gelu（QNN 融合）")
        VocalSepNpuGraph.Gelu.SIG5 -> tr("x·sigmoid(五次)")
        VocalSepNpuGraph.Gelu.SIGTANH -> tr("x·sigmoid(三次)＝tanh 近似")
        VocalSepNpuGraph.Gelu.TANH -> tr("tanh 近似")
        VocalSepNpuGraph.Gelu.SIG1702 -> tr("x·sigmoid(1.702x)")
        VocalSepNpuGraph.Gelu.AS_SPLIT -> tr("A&S 7.1.26（relu 拆分）")
        VocalSepNpuGraph.Gelu.AS_SIGN -> tr("A&S 7.1.26（sign 写法）")
        VocalSepNpuGraph.Gelu.BRK -> tr("保持 Erf、打断融合")
    }

    private data class P(val outs: List<FloatArray>, val compileMs: Long, val runMs: Long, val extra: String)

    // ---------------------------------------------------------------- 3. GELU 写法与区域（test7）

    /**
     * 都从原折叠图 [m0] 出发、和原图整图 ORT CPU fp32 比（所以近似写法自身的误差也算在内，同正常路径的校验）：
     *  1. 各 GELU 写法整图编译一次（[VocalSepNpuGraph.Gelu]：原生 Gelu、s5、sigmoid 三次、tanh、1.702、A&S 两种、保持 Erf 打断融合，再加「s5 只改 mask 头」）；
     *  2. 按区域把原图的 GELU 切段留 CPU（其余仍原生 Gelu）：mask / enc / dual / dec，看哪个区域关键；
     *  3. 正常路径的图变体只算到掩码（mask 头输出），最后的复数乘法在 Kotlin 里 fp32 做（[VocalSepNpuGraph.complexMul]）。
     * finalization 用正常路径的 [VocalSepQnn.FINALIZE]（1）。
     */
    private fun geluSection(env: OrtEnvironment, qnnDir: File, tmp: File, m0: OnnxSub.Model, rd: (OnnxSub.Ext) -> ByteArray, lines: MutableList<String>) {
        val inName = m0.inputs.firstOrNull()?.name ?: "spec"
        val outName = m0.outputs.first()
        val xs = VocalSepNpuCheck.SEEDS.map { mapOf(inName to spec(it).getValue("spec")) }
        progress.value = tr("GELU 写法与区域：计算 CPU 参考…")
        val full0 = OnnxSub.build(m0, m0.nodes.indices.toList(), OnnxSub.graphInputs(m0), m0.outputs, rd)
        val refs = cpuRun(env, full0, xs, listOf(outName)).map { it.getValue(outName).data }
        lines += tr("【GELU 写法与区域】（整图，两组固定样本取最小 SNR，和原图 ORT CPU fp32 比，finalization={0}）", VocalSepQnn.FINALIZE)
        L.i("$TAG [GELU]：原折叠图 ${m0.nodes.size} 个节点、GELU ${VocalSepNpuGraph.gelus(m0).size} 处；各写法整图编译、按区域切段留 CPU、图尾复数乘法放 CPU；和原图整图 ORT CPU fp32 比，两组样本取最小")
        val variants = listOf(VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.NATIVE), VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.SIG5), VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.SIGTANH), VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.TANH),
            VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.SIG1702), VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.AS_SPLIT), VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.AS_SIGN), VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.BRK),
            VocalSepNpuGraph.Variant(VocalSepNpuGraph.Gelu.SIG5, setOf("mask")))
        for ((vi, v) in variants.withIndex()) {
            check()
            val label = geluLabel(v.gelu) + (v.only?.let { tr("（只改 {0}）", it.sorted().joinToString("/")) } ?: "") + " [${v.tag}]"
            val head = tr("GELU 写法 {0}/{1}：{2}", vi + 1, variants.size, label)
            progress.value = head
            runCatching {
                val r = VocalSepNpuGraph.apply(m0, v)
                val model = OnnxSub.build(r.model, r.model.nodes.indices.toList(), OnnxSub.graphInputs(r.model), r.model.outputs, rd)
                val q = qnnRun(env, qnnDir, tmp, label, model, "1", VocalSepQnn.FINALIZE, COMPILE_TIMEOUT_MS, xs, listOf(outName)) { ms -> progress.value = head + "\n" + tr("编译中，已等待 {0} 秒", ms / 1000) }
                q to "改写 ${r.count} 处，${r.model.nodes.size} 个节点，${q.ctxSum}"
            }.onSuccess { (q, extra) -> reportLine("GELU", refs, label, q.outs.map { it.getValue(outName).data }, q.compileMs, q.runMs, extra, lines) }
             .onFailure { e -> if (e is Stop) throw e; failLine(label, e, lines) }
        }
        val gs = VocalSepNpuGraph.gelus(m0)
        for (rg in VocalSepNpuGraph.REGIONS) {
            check()
            val set = gs.filter { it.region == rg }.flatMap { it.nodes }.toSet()
            if (set.isEmpty()) continue
            val label = tr("GELU 只在 {0} 留 CPU（其余原生 Gelu）", rg)
            runCatching { partitioned(env, qnnDir, tmp, m0, rd, label, set, xs, outName) }
                .onSuccess { (outs, c, r, extra) -> reportLine("GELU", refs, label, outs, c, r, extra, lines) }
                .onFailure { e -> if (e is Stop) throw e; failLine(label, e, lines) }
        }
        check()
        val v = VocalSepNpu.NPU_VARIANT
        val label = tr("图变体 {0} 算到掩码，最后的复数乘法放 CPU", v.tag)
        progress.value = tr("GELU 写法与区域：{0}", label)
        runCatching {
            val r = VocalSepNpuGraph.apply(m0, v)
            val mt = VocalSepNpuGraph.maskTensor(r.model) ?: throw IllegalStateException("找不到掩码张量")
            val idx = OnnxSub.ancestors(r.model, listOf(mt))
            val model = OnnxSub.build(r.model, idx, OnnxSub.graphInputs(r.model), listOf(mt), rd)
            val q = qnnRun(env, qnnDir, tmp, label, model, "1", VocalSepQnn.FINALIZE, COMPILE_TIMEOUT_MS, xs, listOf(mt)) { ms ->
                progress.value = tr("GELU 写法与区域：{0}", label) + "\n" + tr("编译中，已等待 {0} 秒", ms / 1000)
            }
            val t0 = System.nanoTime()
            val vocal = q.outs.mapIndexed { k, o -> VocalSepNpuGraph.complexMul(o.getValue(mt).data, xs[k].getValue(inName).data) }
            val mulMs = (System.nanoTime() - t0) / 1_000_000 / vocal.size
            Triple(q, vocal, "掩码 $mt，${idx.size} 个节点，${q.ctxSum}，CPU 复数乘法每窗 ${mulMs}ms（已计入单窗）") to mulMs
        }.onSuccess { (t, mulMs) -> reportLine("GELU", refs, label, t.second, t.first.compileMs, t.first.runMs + mulMs, t.third, lines) }
         .onFailure { e -> if (e is Stop) throw e; failLine(label, e, lines) }
    }

    /**
     * [cpuSet] 里的节点留 CPU：按拓扑序切段，一段一段处理（编译 / 建会话 → 两组输入各跑 → 关掉），中间张量按名字放在每组输入自己的表里。
     * QNN 段的输入形状取自前面段的实际输出（HTP 要静态形状）。单窗耗时 = 各段单次耗时之和（QNN 段取热身后的一次，CPU 段同样）。
     */
    private fun partitioned(env: OrtEnvironment, qnnDir: File, tmp: File, m: OnnxSub.Model, rd: (OnnxSub.Ext) -> ByteArray, label: String,
                            cpuSet: Set<Int>, xs: List<Map<String, Out>>, outName: String): P {
        val segs = OnnxSub.segments(m) { it.idx in cpuSet }
        val nq = segs.count { !it.cpu }
        L.i("$TAG [选项] $label：${cpuSet.size} 个节点留 CPU，切成 ${segs.size} 段（QNN $nq 段，CPU ${segs.size - nq} 段）")
        val envs = xs.map { HashMap(it) }
        var compile = 0L; var run = 0L; var parts = 0; var cpuNodes = 0; var qi = 0
        for ((si, sg) in segs.withIndex()) {
            check()
            val ins = sg.inputs.map { n -> val o = envs[0][n] ?: throw IllegalStateException("段 $si 缺输入 $n"); OnnxSub.In(n, 1, if (sg.cpu) null else o.shape) }
            val model = OnnxSub.build(m, sg.nodes, ins, sg.outputs, rd)
            val inputsPer = envs.map { e -> sg.inputs.associateWith { e.getValue(it) } }
            val res: List<Map<String, Out>> = if (sg.cpu) {
                cpuNodes += sg.nodes.size
                cpuOpts().use { so -> env.createSession(model, so).use { s ->
                    val r = inputsPer.map { runOnce(env, s, it, sg.outputs) }
                    val a = System.nanoTime(); runOnce(env, s, inputsPer[0], sg.outputs); run += (System.nanoTime() - a) / 1_000_000
                    r
                } }
            } else {
                qi++
                val head = tr("QNN 选项组合：{0}（QNN 段 {1}/{2}）", label, qi, nq)
                progress.value = head
                val q = qnnRun(env, qnnDir, tmp, "$label 段 $si", model, "1", VocalSepQnn.FINALIZE, COMPILE_TIMEOUT_MS, inputsPer, sg.outputs) { ms ->
                    progress.value = head + "\n" + tr("编译中，已等待 {0} 秒", ms / 1000)
                }
                compile += q.compileMs; run += q.runMs
                Regex("QNN 分区 (\\d+) 个，CPU 节点 (\\d+) 个").find(q.ctxSum)?.let { mm -> parts += mm.groupValues[1].toInt(); cpuNodes += mm.groupValues[2].toInt() }
                q.outs
            }
            res.forEachIndexed { k, r -> envs[k].putAll(r) }
            // 后面不再用的张量放掉，省内存
            val later = HashSet<String>(); segs.drop(si + 1).forEach { later += it.inputs }
            envs.forEach { e -> e.keys.retainAll { it in later || it == outName } }
        }
        return P(envs.map { it.getValue(outName).data }, compile, run, "QNN 段 $nq 个（共 $parts 个 QNN 分区），留 CPU 的节点 $cpuNodes 个")
    }
}
