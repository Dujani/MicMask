package com.taocrypt.micmask

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import micmask.core.VocalSep
import java.io.File
import java.nio.FloatBuffer

/**
 * 人声分离上骁龙 NPU（ORT QNN EP，HTP fp16），由 [VocalSepNpu.open] 调用。
 *
 * 输入是 [VocalSepNpu.fold] 折叠出的静态图（folded.onnx + folded.onnx.data，外部数据由 ORT 本身读，QNN EP 拿到的是内存里的常量）。
 * test7：编译的是 [VocalSepNpu.npuGraph] 写出的图变体 fold/npu_<变体>.onnx（GELU 改写），校验参考仍是原模板的 ORT CPU。
 * 首次用 ORT 的 EP 上下文功能生成 fold/sep.vsnpu_qnn_<架构>_<QNN 版本>_o<finalization>_t<模板标签>_<变体>.ctx.onnx（QNN 二进制内嵌；留在 CPU 的节点也写在里面，
 * 它们的常量可能仍按相对路径指向 folded.onnx.data，所以上下文和折叠结果放同一目录），
 * 之后直接从它加载，不再编译。会话选项：burst、fp16；**finalization 优化用 [FINALIZE]（1），不是 [QnnRmvpe] / SVC 的 3**（见下）。
 * 首次与 ORT CPU 比 SNR（[VocalSepNpu.check]），结论写 .json；编译 / 试跑前写「进行中」标记（[MtkVocoder.crashEnter]，进程崩溃两次就不再试）。
 *
 * test4（test3 真机 vivo V2329A / SM8650 / V75 / QNN 2.42.0 反馈「一直卡在正在为 NPU 准备人声分离」）：
 *  - observed：日志停在 QNN EP 建会话（HTP skel 已打开、dspqueue 建好）之后，41 s / 54 s 没有任何输出也没有报错，取消无效；
 *    同进程 SVC / RMVPE / HuBERT 用同样选项（含 finalization 3）都正常——但它们是从缓存加载，首次编译时的图也小得多。
 *  - inferred：分离图 944 节点、全静态，最大激活 [1,192,84,256]（fp16 约 7.5 MB，一窗里几十个这样的张量），超出 V75 VTCM 8 MB，
 *    HTP 在 finalization 3 下要为每个算子搜切块 / 溢出方案，主机侧单线程准备可能要几分钟（无法在沙箱测，没有 HTP）。
 *    所以降到 1（准备最快、图稍不优；只影响首次准备与每窗速度，不影响数值精度）；模式进上下文文件名，改模式会重新生成。
 *  - 无论根因：编译放到 [VocalSepNpu.guarded]（独立线程、120 s 超时、可跳过 / 取消，超时写结论同版本不再自动试）。
 *    编译线程不拿 FileVcRunner 的 NPU 锁（只有之后的试跑 / 校验 / 推理拿），被放弃也不会卡住后面的 SVC NPU。
 */
internal object VocalSepQnn {
    /** htp_graph_finalization_optimization_mode：1 = 准备最快（QNN 文档：1 快、2 较优、3 最优但准备最久） */
    const val FINALIZE = "1"
    private val shape = longArrayOf(1, 4, VocalSep.BINS.toLong(), VocalSep.FRAMES.toLong())

    private fun opts(qnnDir: File, gen: File?): OrtSession.SessionOptions = OrtSession.SessionOptions().apply {
        setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
        setIntraOpNumThreads(2); setInterOpNumThreads(1)
        addQnn(mapOf(
            "backend_path" to File(qnnDir, "libQnnHtp.so").absolutePath,
            "htp_performance_mode" to "burst",
            "enable_htp_fp16_precision" to "1",
            "htp_graph_finalization_optimization_mode" to FINALIZE,
        ))
        if (gen != null) {
            addConfigEntry("ep.context_enable", "1")
            addConfigEntry("ep.context_file_path", gen.absolutePath)
            addConfigEntry("ep.context_embed_mode", "1")
        }
    }

    private class Be(private val env: OrtEnvironment, private val s: OrtSession, private val so: OrtSession.SessionOptions, private val gate: Any,
                     override var desc: String, override val prepMs: Long) : VocalSepNpu.Backend {
        override val kind = "骁龙 QNN"
        private val inName = s.inputNames.first()
        private val out = FloatArray(VocalSep.SPEC)
        override fun run(spec: FloatArray): FloatArray = synchronized(gate) {
            OnnxTensor.createTensor(env, FloatBuffer.wrap(spec), shape).use { t ->
                s.run(mapOf(inName to t)).use { r -> (r.get(0) as OnnxTensor).floatBuffer.get(out) }
            }
            out
        }
        override fun close() { runCatching { s.close() }; runCatching { so.close() } }
    }

    /** 结论 / 上下文文件名前缀（架构、QNN 版本、finalization、模板标签、图变体） */
    private fun base(dir: File, arch: String) = File(dir, "sep.vsnpu_qnn_${arch}_${QnnPack.VERSION}_o${FINALIZE}_t${VocalSepNpu.tplTagNow()}_${VocalSepNpu.NPU_VARIANT.tag}")
    /** test9：当前图变体的结论文件（诊断入口判定用），非骁龙为 null */
    fun metaFile(dir: File): File? = QnnPack.deviceArch()?.let { File(base(dir, it).path + ".json") }

    fun open(env: OrtEnvironment, qnnDir: File, dir: File, folded: File, cpu: (FloatArray) -> FloatArray, gate: Any,
             onStage: (String) -> Unit, t0: Long, cancelled: () -> Boolean = { false }): VocalSepNpu.Backend {
        val arch = QnnPack.deviceArch() ?: throw VocalSepNpu.Unavailable(tr("本机不是支持的骁龙芯片"))
        val base = base(dir, arch)
        val meta = File(base.path + ".json")
        val what = "人声分离 骁龙 NPU"
        // 上下文放在 folded.onnx 同一目录：留在 CPU 的节点的常量在生成的上下文模型里可能仍按相对路径指向 folded.onnx.data
        val ctxF = File(folded.parentFile, base.name + ".ctx.onnx")
        val prev = VocalSepNpu.prior(meta, what) { ctxF.isFile && ctxF.length() > 0 }
        if (!MtkVocoder.crashEnter(base, meta, what)) throw VocalSepNpu.Unavailable(tr("这台手机之前准备 NPU 时进程退出，直接用 CPU"))
        // 编译被放弃时「进行中」标记交给后台的编译线程，它跑完再清（进程在那之前崩溃照样算崩溃）
        var handed = false
        try { return body(env, qnnDir, base, meta, ctxF, folded, cpu, gate, onStage, t0, prev, arch, what, cancelled) }
        catch (e: VocalSepNpu.PrepAbandoned) { handed = true; throw e }
        finally { if (!handed) MtkVocoder.crashExit(base) }
    }

    private fun body(env: OrtEnvironment, qnnDir: File, base: File, meta: File, ctxF: File, folded: File, cpu: (FloatArray) -> FloatArray, gate: Any,
                     onStage: (String) -> Unit, t0: Long, prev: Boolean?, arch: String, what: String, cancelled: () -> Boolean): VocalSepNpu.Backend {
        val soc = QnnPack.deviceSoc() ?: "?"
        fun bad(why: String, e: Throwable? = null, kind: String? = null): Nothing {
            if (e != null) L.e("$what：$why", e) else L.w("$what：$why")
            VocalSepNpu.writeMeta(meta, false, why + (e?.message?.take(160)?.let { "：$it" } ?: ""), kind = kind, extra = mapOf("soc" to soc))
            throw VocalSepNpu.Unavailable(why)
        }
        var genMs = 0L
        // test7：编译用 NPU 图变体（GELU 改写，见 VocalSepNpuGraph），CPU 参考仍是原模板
        val (npuF, variantDesc) = try { VocalSepNpu.npuGraph(folded) } catch (e: VocalSepNpu.Unavailable) { bad(e.message ?: "NPU 图改写失败") } catch (e: Throwable) {
            bad("NPU 图改写失败", e)
        }
        L.i("$what：用 $variantDesc（${npuF.name}）")
        if (!ctxF.isFile || ctxF.length() == 0L) {
            val tmp = File(ctxF.path + ".tmp"); tmp.delete()
            L.i("$what：会话选项 backend=HTP perf=burst fp16=1 finalization=$FINALIZE ep.context_enable=1 embed=1（$soc · $arch · QNN ${QnnPack.VERSION}），模板 ${VocalSepNpu.tplTagNow()} 图 g${VocalSepNpu.GRAPH}（LayerNorm fp16 安全）+ 变体 ${VocalSepNpu.NPU_VARIANT.tag}（${VocalSepNpu.NPU_VARIANT.label}），" +
                "图 ${npuF.name} ${npuF.length() shr 10}KB + 权重 ${File(folded.path + ".data").length() shr 20}MB")
            // 生成：只建会话（ORT 写出上下文）再关掉，在独立线程里跑；放弃等待后线程跑完时把 .tmp 改名留作缓存（下次直接加载）
            fun gen(): Long {
                val tg = System.currentTimeMillis()
                try { QnnShim.locked(null, "人声分离 骁龙 NPU 编译") { opts(qnnDir, tmp).use { so -> env.createSession(npuF.absolutePath, so).close() } } } catch (e: Throwable) { tmp.delete(); throw e }
                if (!tmp.isFile || tmp.length() == 0L || !tmp.renameTo(ctxF)) { tmp.delete(); throw IllegalStateException("没生成 QNN 上下文文件") }
                return System.currentTimeMillis() - tg
            }
            genMs = try {
                VocalSepNpu.guarded(what, meta, soc, cancelled, onStage, onLate = { r, ms ->
                    MtkVocoder.crashExit(base)
                    r.fold({ L.i("$what：被放弃的 QNN 编译在开始后 ${ms / 1000} 秒完成，上下文已留作缓存 ${ctxF.name}（${ctxF.length() shr 20} MB）；" +
                        "下次打开时直接从缓存加载（同版本的超时结论随之作废）") },
                        { e -> L.w("$what：被放弃的 QNN 编译在开始后 ${ms / 1000} 秒以失败结束：${e.message?.take(160)}") })
                }) { gen() }
            } catch (e: VocalSepNpu.Unavailable) { throw e } catch (e: Throwable) {
                bad("生成 QNN 上下文失败（$soc）${QnnHubert.qnnErrName(e.message).let { if (it.isEmpty()) "" else " $it" }}", e)
            }
            L.i("$what：编译完成，已生成 QNN 上下文 ${ctxF.name}（${ctxF.length() shr 20} MB，${genMs}ms）；${QnnHubert.ctxSummaryOf(ctxF)}")
        }
        onStage(tr("准备 NPU"))
        val tl = System.currentTimeMillis()
        val so = opts(qnnDir, null)
        val s = try { QnnShim.locked(null, "人声分离 骁龙 NPU 加载") { env.createSession(ctxF.absolutePath, so) } } catch (e: Throwable) {
            so.close(); ctxF.delete(); L.e("$what：从缓存加载失败，删缓存下次重建", e)
            throw VocalSepNpu.Unavailable(tr("加载 NPU 图失败：{0}", e.message?.take(80) ?: ""))
        }
        val loadMs = System.currentTimeMillis() - tl
        L.i("$what：从上下文加载 ${loadMs}ms，开始试跑")
        val be = Be(env, s, so, gate, "", 0)
        val runMs = try {
            val x = micmask.core.VocalSepNpuCheck.sampleSpec(micmask.core.VocalSepNpuCheck.SEEDS[0])
            be.run(x)
            List(2) { val a = System.nanoTime(); be.run(x); (System.nanoTime() - a) / 1_000_000 }.minOrNull() ?: 0
        } catch (e: Throwable) { be.close(); bad("试跑失败（$soc）${QnnHubert.qnnErrName(e.message).let { if (it.isEmpty()) "" else " $it" }}", e, NpuTrialVerdict.KIND_TRIAL) }
        var snrDesc = ""
        if (prev != true) {
            onStage(tr("校验 NPU 结果"))
            L.i("$what：试跑单窗 ${runMs}ms，开始校验 SNR")
            val (ok, why, snr) = try { VocalSepNpu.check({ be.run(it) }, cpu, prev) } catch (e: Throwable) { be.close(); bad("校验出错", e) }
            L.i("$what 校验：$why → ${if (ok) "通过" else "不通过"}")
            VocalSepNpu.writeMeta(meta, ok, why, snr, extra = mapOf("soc" to soc, "runMs" to runMs))
            if (!ok) { be.close(); ctxF.delete(); throw VocalSepNpu.Unavailable(tr("NPU 精度不够（SNR {0} dB）", "%.1f".format(snr))) }
            snrDesc = " · SNR %.1f dB".format(snr)
        } else VocalSepNpu.readMeta(meta)?.snr?.let { snrDesc = " · SNR %.1f dB（上次校验）".format(it) }
        val prep = System.currentTimeMillis() - t0
        return Be(env, s, so, gate, "骁龙 NPU（QNN ${QnnPack.VERSION} HTP）fp16 · 图变体 ${VocalSepNpu.NPU_VARIANT.tag} · $soc · $arch · " +
            (if (genMs > 0) "首次生成上下文 ${genMs}ms" else "从缓存加载 ${loadMs}ms") + " · 试跑单窗 ${runMs}ms$snrDesc", prep)
    }
}
