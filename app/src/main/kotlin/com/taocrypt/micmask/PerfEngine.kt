package com.taocrypt.micmask

/**
 * Fase 21（latencia CPU/GPU/NPU): lógica pura del selector de motor de cálculo,
 * del benchmark corto (p95), de las opciones de latencia extrema y del parseo de
 * métricas del sistema. Sin dependencias de Android para poder probarla en JVM;
 * la medición real vive en LiveRvc (benchmark por modelo/motor) y PerfMetrics
 * (muestreo sysfs/proc), y la interfaz en ui2/PerfUi.kt.
 *
 * Regla de honestidad de esta fase: si un motor o una métrica no se puede medir
 * o ejecutar de verdad, se marca no disponible / sin medir con su motivo; nunca
 * se inventa un número.
 */

/** Selector Ajustes → Rendimiento: qué procesador debe hacer la inferencia. */
enum class ComputeMode(val v: Int) {
    AUTO(0), CPU(1), GPU(2), NPU(3);

    companion object {
        fun of(v: Int): ComputeMode = entries.firstOrNull { it.v == v } ?: AUTO
        /**
         * Bits 128/256 del entero tuneVoc que viaja al proceso inyector.
         * No.64: antes 32/64, pero 32 es ASTRA_FLAG y 64 es HUB_NOFUSE_FLAG
         * del original; con el empaquetado anterior AstraF0 se perdía al
         * viajar y el modo se leía mal. Ahora se conservan los bits 0..127
         * (vocoder, HuBERT, FCPE, NEON, AstraF0, sin fusión) y el modo va
         * en 128/256. tuneVoc no se guarda en preferencias: solo viaja entre
         * procesos de la misma versión, sin compatibilidad que mantener.
         */
        fun pack(voc: Int, mode: ComputeMode): Int = (voc and 127) or (mode.v shl 7)
        fun unpack(voc: Int): ComputeMode = of((voc shr 7) and 3)
    }
}

/** Motor real que ejecuta el vocoder (kind coincide con VocPath.kind de LiveRvc). */
enum class EngineKind(val kind: String) {
    ORT("ORT"), NEON("NEON"), GPU("GPU"), NPU("NPU");

    val isCpu get() = this == ORT || this == NEON
    companion object { fun of(kind: String?): EngineKind? = entries.firstOrNull { it.kind == kind } }
}

/** Resultado del benchmark corto de un motor para un modelo concreto. */
data class BenchResult(
    val engine: EngineKind,
    /** Muestras reales por bloque (ms), ya sin la corrida de calentamiento. */
    val samplesMs: List<Long>,
    val errors: Int = 0,
    /** Motivo si no se pudo ni construir/probar ("" si corrió). */
    val note: String = "",
) {
    val ok get() = errors == 0 && samplesMs.isNotEmpty()
    val p50: Long get() = percentile(samplesMs, 0.50)
    val p95: Long get() = percentile(samplesMs, 0.95)
    val max: Long get() = samplesMs.maxOrNull() ?: -1L
    /** Estable: sin errores, al menos 3 muestras y p95 sin dispararse sobre la mediana. */
    val stable: Boolean get() = ok && samplesMs.size >= 3 && p95 <= maxOf((p50 * 1.6).toLong(), p50 + 15)

    companion object {
        fun percentile(a: List<Long>, p: Double): Long {
            if (a.isEmpty()) return -1L
            val s = a.sorted()
            val i = kotlin.math.ceil(p * s.size).toInt().coerceIn(1, s.size) - 1
            return s[i]
        }
        fun failed(engine: EngineKind, note: String) = BenchResult(engine, emptyList(), errors = 1, note = note)
    }
}

/** Calor medido al elegir motor; null = no expuesto por el sistema. */
data class HeatState(val thermalHeadroom: Float? = null, val batteryTempC: Float? = null) {
    val hot get() = (thermalHeadroom ?: 0f) >= 0.95f || (batteryTempC ?: 0f) >= 42f
    val warm get() = hot || (thermalHeadroom ?: 0f) >= 0.90f || (batteryTempC ?: 0f) >= 40f
}

enum class SelectReason {
    AUTO_FASTEST, AUTO_STABLE_ONLY, AUTO_HEAT_AVOID,
    FORCED_OK, FALLBACK_MISSING, FALLBACK_ERROR, FALLBACK_UNSTABLE, FALLBACK_SLOW,
    CPU_NEON, CPU_ORT_ONLY, NO_CANDIDATE,
}

data class EngineSelection(
    val engine: EngineKind?,
    val reason: SelectReason,
    val requested: ComputeMode,
    /** p95 medido del motor elegido (-1 si no se midió). */
    val p95Ms: Long = -1L,
) {
    val fellBack get() = reason.name.startsWith("FALLBACK")
}

object EngineSelector {
    /**
     * Qué rutas de vocoder construir y medir. ORT (grafo completo CPU) siempre es
     * candidato implícito y red de seguridad; aquí van las rutas divididas.
     * [vocSetting] es el ajuste histórico del vocoder (0 auto/1 ORT/2 NEON/3 NPU):
     * en modo AUTO se respeta y se suma GPU si la librería está descargada.
     */
    fun candidateKinds(mode: ComputeMode, vocSetting: Int, gpuLib: Boolean, npuLib: Boolean, neonOk: Boolean): List<EngineKind> {
        val out = ArrayList<EngineKind>()
        fun add(k: EngineKind, cond: Boolean) { if (cond && k !in out) out += k }
        when (mode) {
            ComputeMode.CPU -> add(EngineKind.NEON, neonOk)
            ComputeMode.GPU -> { add(EngineKind.GPU, gpuLib); add(EngineKind.NEON, neonOk) }
            ComputeMode.NPU -> { add(EngineKind.NPU, npuLib); add(EngineKind.NEON, neonOk) }
            ComputeMode.AUTO -> when (vocSetting) {
                1 -> Unit
                2 -> add(EngineKind.NEON, neonOk)
                3 -> { add(EngineKind.NPU, npuLib); add(EngineKind.NEON, neonOk) }
                else -> { add(EngineKind.NEON, neonOk); add(EngineKind.NPU, npuLib); add(EngineKind.GPU, gpuLib) }
            }
        }
        return out
    }

    /** HuBERT/RMVPE: ¿intentar acelerador y cuál? null = CPU. */
    fun featureEngine(mode: ComputeMode, hubSwitch: Boolean, gpuLib: Boolean, npuLib: Boolean): EngineKind? = when (mode) {
        ComputeMode.CPU -> null
        ComputeMode.GPU -> if (gpuLib) EngineKind.GPU else null
        ComputeMode.NPU -> if (npuLib) EngineKind.NPU else null
        ComputeMode.AUTO -> if (hubSwitch && npuLib) EngineKind.NPU else null
    }

    private fun bestCpu(results: List<BenchResult>): BenchResult? =
        results.filter { it.ok && it.engine.isCpu }.minByOrNull { it.p95 }

    /**
     * Elige motor con el benchmark real por modelo. AUTO: menor p95 entre los
     * estables sin errores, con penalización por calor a GPU/NPU. Forzado: ese
     * motor si corrió bien; si falta/falla/es inestable, fallback honesto a CPU
     * con el motivo. [blockMs] solo se usa para no forzar un motor que no cabe
     * en el bloque cuando CPU sí cabe (FALLBACK_SLOW).
     */
    fun select(mode: ComputeMode, results: List<BenchResult>, blockMs: Int, heat: HeatState = HeatState()): EngineSelection {
        val ok = results.filter { it.ok }
        if (ok.isEmpty()) return EngineSelection(null, SelectReason.NO_CANDIDATE, mode)
        fun sel(r: BenchResult, why: SelectReason) = EngineSelection(r.engine, why, mode, r.p95)
        when (mode) {
            ComputeMode.CPU -> {
                val neon = ok.firstOrNull { it.engine == EngineKind.NEON }
                if (neon != null) return sel(neon, SelectReason.CPU_NEON)
                val ort = ok.firstOrNull { it.engine == EngineKind.ORT }
                return if (ort != null) sel(ort, SelectReason.CPU_ORT_ONLY)
                else bestCpu(results)?.let { sel(it, SelectReason.CPU_ORT_ONLY) }
                    ?: EngineSelection(null, SelectReason.NO_CANDIDATE, mode)
            }
            ComputeMode.GPU, ComputeMode.NPU -> {
                val want = if (mode == ComputeMode.GPU) EngineKind.GPU else EngineKind.NPU
                val r = results.firstOrNull { it.engine == want }
                val cpu = bestCpu(results)
                if (r != null && r.ok && r.stable) {
                    if (blockMs > 0 && r.p95 > blockMs && cpu != null && cpu.p95 <= blockMs)
                        return sel(cpu, SelectReason.FALLBACK_SLOW)
                    return sel(r, SelectReason.FORCED_OK)
                }
                val why = when {
                    r == null -> SelectReason.FALLBACK_MISSING
                    !r.ok -> SelectReason.FALLBACK_ERROR
                    else -> SelectReason.FALLBACK_UNSTABLE
                }
                return cpu?.let { sel(it, why) } ?: EngineSelection(null, SelectReason.NO_CANDIDATE, mode)
            }
            ComputeMode.AUTO -> {
                val stable = ok.filter { it.stable }
                val pool = stable.ifEmpty { ok }
                fun score(r: BenchResult): Double {
                    var s = r.p95.toDouble()
                    if (!r.engine.isCpu) {
                        if (heat.hot) s *= 1.40 else if (heat.warm) s *= 1.15
                    }
                    return s
                }
                val best = pool.minByOrNull { score(it) }!!
                val fastestRaw = pool.minByOrNull { it.p95 }!!
                val why = when {
                    heat.warm && best.engine.isCpu && !fastestRaw.engine.isCpu -> SelectReason.AUTO_HEAT_AVOID
                    stable.isNotEmpty() && stable.size < ok.size && best in stable && fastestRaw !in stable -> SelectReason.AUTO_STABLE_ONLY
                    else -> SelectReason.AUTO_FASTEST
                }
                return sel(best, why)
            }
        }
    }
}

/** Guardado del benchmark por modelo: "GPU:12,13,15;NEON:20,21,22" (para mostrarlo en Ajustes). */
object ModelBenchStore {
    fun encode(results: List<BenchResult>): String =
        results.filter { it.samplesMs.isNotEmpty() }
            .joinToString(";") { r -> "${r.engine.kind}:${r.samplesMs.joinToString(",")}" }

    fun decode(s: String?): List<BenchResult> = s.orEmpty().split(";").mapNotNull { part ->
        val i = part.indexOf(':')
        if (i <= 0) return@mapNotNull null
        val kind = EngineKind.of(part.substring(0, i).trim()) ?: return@mapNotNull null
        val samples = part.substring(i + 1).split(",").mapNotNull { it.trim().toLongOrNull() }
        if (samples.isEmpty()) null else BenchResult(kind, samples)
    }
}

// ---------------------------------------------------------------------------
// Opciones de latencia extrema: cada una Automático / Manual / Apagado según
// aplique, con descripción, ganancia estimada, coste y estado real.
// ---------------------------------------------------------------------------

enum class OptionMode(val v: Int) {
    AUTO(0), MANUAL(1), OFF(2);
    companion object { fun of(v: Int) = entries.firstOrNull { it.v == v } ?: AUTO }
}

/** Protección de calidad: AUTO bloquea opciones con riesgo de calidad salvo que el usuario las fuerce en Manual. */
enum class QualityGuard(val v: Int) {
    AUTO(0), MANUAL(1);
    companion object { fun of(v: Int) = if (v == 1) MANUAL else AUTO }
}

enum class Availability { REAL, PARTIAL, UNAVAILABLE }

data class LatencyOption(
    val id: String,
    /** Clave i18n (texto chino, como el resto de la app) del título. */
    val titleKey: String,
    /** Cómo funciona. */
    val descKey: String,
    /** Ganancia medida/estimada (honesta: estimada si no se midió en este teléfono). */
    val gainKey: String,
    /** Efecto en calidad / batería / calor. */
    val costKey: String,
    val availability: Availability,
    /** Motivo si no está disponible o es parcial. */
    val noteKey: String = "",
    val qualityRisk: Boolean = false,
    val defaultMode: OptionMode = OptionMode.AUTO,
)

object LatencyOptions {
    val ALL: List<LatencyOption> = listOf(
        LatencyOption("prime_jitter", "预热与抖动缓冲", "静音时保持模型保温并按抖动留最小起播缓冲，开口第一块不冷启动",
            "避免首句多等约 100–300 ms（实测冷启动尖峰）", "静音时略耗电；不影响音质", Availability.REAL),
        LatencyOption("hop_short", "更短步长 200/150 ms", "每 200 或 150 ms 推进一步，而不是 250/300 ms",
            "理论少 50–150 ms", "算力与发热明显上升", Availability.PARTIAL,
            "当前模型图固定 250/300/500 ms；200/150 需要重新导出的模型，暂不可用", qualityRisk = true),
        LatencyOption("parallel_feat", "HuBERT 与 RMVPE 并行", "内容特征和音高同时算，不再排队等彼此",
            "特征段约省两者中较短的一段（常见 15–40 ms）", "多占一个核，略热；结果与串行相同", Availability.REAL),
        LatencyOption("crossfade_short", "交叉淡化 20–30 ms", "块与块之间只重叠 20–30 ms 而不是 50 ms",
            "理论少 20–30 ms", "接缝更容易有咔哒声", Availability.UNAVAILABLE,
            "当前模型图固定 50 ms 重叠；改短需要重新导出的模型", qualityRisk = true),
        LatencyOption("decouple_io", "采集与写入解耦", "采集、推理、写入分开排队，积压时先丢最旧的音频而不是越积越晚",
            "避免延迟随时间越积越大", "丢旧音频时可能少一小段声音", Availability.REAL),
        LatencyOption("buffers_log", "真实缓冲记录", "把输入排队、输出缓冲和每阶段耗时写进日志与面板",
            "不直接降延迟；用于定位瓶颈", "几乎不耗电", Availability.REAL),
        LatencyOption("index_pool", "检索行数与内存池", "限制检索索引行数并复用缓冲，减少检索耗时与分配抖动",
            "检索段更稳，少尖峰", "行数太少会略不像原音色", Availability.PARTIAL,
            "行数上限已在「音质与音色」里；内存池只覆盖部分缓冲", qualityRisk = true),
        LatencyOption("tts_sentence", "TTS 按句流式", "文本转语音按句子边合成边播放，不等整段",
            "首句等待明显缩短", "句间停顿由分句决定", Availability.PARTIAL,
            "克隆 TTS 引擎目前整段合成；按句切分只在部分入口生效"),
        LatencyOption("engine_cache", "引擎与选择缓存", "记住每个模型测速选出的引擎与 QNN 上下文，下次直接用",
            "启动少测速与编译的几秒", "占少量存储", Availability.REAL),
        LatencyOption("direct_16k", "16 kHz 直通", "麦克风直接按 16 kHz 采集，省一次重采样",
            "省几 ms 重采样", "部分机型 16 kHz 通路音质更差", Availability.PARTIAL,
            "注入通路固定 48 kHz；只在 App 自录入口可直通", qualityRisk = true),
        LatencyOption("vad_overlap", "VAD 与识别重叠", "语音活动检测与 Whisper 识别重叠进行，不串行等待",
            "分析等待缩短", "多占 CPU", Availability.PARTIAL,
            "只对语音分析生效，不影响实时变声"),
        LatencyOption("short_model", "短模型", "用更小的 HuBERT/合成器换速度",
            "理论明显更快", "音质与像不像都会下降", Availability.UNAVAILABLE,
            "没有可下载的短模型；不会用假模型冒充", qualityRisk = true),
        LatencyOption("hubert_incremental", "HuBERT 增量", "只算新增帧的 HuBERT，不重算整个窗口",
            "理论省大半特征耗时", "需要增量版模型图", Availability.UNAVAILABLE,
            "当前 HuBERT 图是整窗输入，没有增量版", qualityRisk = true),
        LatencyOption("int8", "INT8 量化", "用 INT8 量化图跑合成器",
            "CPU 上通常更快", "音质略降", Availability.PARTIAL,
            "整图模型本身已是量化版；拆分声码器没有 INT8 版", qualityRisk = true),
        LatencyOption("no_extras", "关闭附加处理", "关掉输入/输出降噪与后期效果，只留变声本体",
            "省每块附加处理的几 ms", "底噪与效果消失", Availability.REAL),
        LatencyOption("aaudio", "AAudio 低延迟通路", "用 AAudio 的低延迟流采集与播放",
            "理论少几 ms 缓冲", "兼容性因机型而异", Availability.UNAVAILABLE,
            "注入通路不经过 App 的音频流，AAudio 在这里不起作用"),
        LatencyOption("server_gpu", "服务器 GPU（可选）", "把推理放到自己的服务器 GPU 上，手机只收发音频",
            "取决于网络往返，可能更低也可能更高", "耗流量；声音离开手机", Availability.PARTIAL,
            "已有「传音/云端」入口；实时 GPU 服务器需自备，未内置"),
    )

    fun byId(id: String): LatencyOption? = ALL.firstOrNull { it.id == id }

    /** Empaqueta los modos (2 bits por opción, orden de ALL) para enviarlos al proceso inyector. */
    fun pack(modes: Map<String, OptionMode>): Int {
        var v = 0
        ALL.forEachIndexed { i, o -> v = v or ((modes[o.id] ?: o.defaultMode).v shl (i * 2)) }
        return v
    }

    fun unpack(v: Int): Map<String, OptionMode> =
        ALL.mapIndexed { i, o -> o.id to OptionMode.of((v shr (i * 2)) and 3) }.toMap()

    enum class Effective { ON, OFF, BLOCKED_QUALITY, UNAVAILABLE }

    /**
     * Estado real de una opción: no disponible nunca se finge activa; con
     * protección de calidad en Automático, una opción con riesgo de calidad en
     * modo Automático queda bloqueada (el usuario puede forzarla en Manual).
     */
    fun effective(opt: LatencyOption, mode: OptionMode, guard: QualityGuard): Effective = when {
        opt.availability == Availability.UNAVAILABLE -> Effective.UNAVAILABLE
        mode == OptionMode.OFF -> Effective.OFF
        mode == OptionMode.AUTO && guard == QualityGuard.AUTO && opt.qualityRisk -> Effective.BLOCKED_QUALITY
        else -> Effective.ON
    }

    fun isOn(id: String, packed: Int, guard: QualityGuard): Boolean {
        val opt = byId(id) ?: return false
        return effective(opt, unpack(packed)[id] ?: opt.defaultMode, guard) == Effective.ON
    }
}

// ---------------------------------------------------------------------------
// Latencia por etapa (panel) y parseo de métricas del sistema.
// ---------------------------------------------------------------------------

/** Etapas medidas de un bloque (ms, medianas de la ventana); -1 = sin medir. */
data class StageLatency(
    val blockMs: Long = -1, val featMs: Long = -1, val featP95: Long = -1,
    val synMs: Long = -1, val synP95: Long = -1, val lagMs: Long = -1, val lagP95: Long = -1,
    val engine: String = "", val featureEngine: String = "",
) {
    companion object {
        /** Parsea la cadena perf de LiveRvc ("blk:300;feat:45;...;eng:GPU;hub:GPU"). */
        fun parse(perf: String): StageLatency {
            val m = perf.split(";").mapNotNull {
                val i = it.indexOf(':'); if (i <= 0) null else it.substring(0, i) to it.substring(i + 1)
            }.toMap()
            fun l(k: String) = m[k]?.toLongOrNull() ?: -1L
            return StageLatency(l("blk"), l("feat"), l("fp95"), l("syn"), l("sp95"), l("lag"), l("lp95"),
                m["eng"].orEmpty(), m["hub"].orEmpty())
        }
    }
}

object MetricsParse {
    /** /proc/stat primera línea → (total, idle) jiffies; null si no se puede parsear. */
    fun procStat(line: String?): Pair<Long, Long>? {
        val p = line?.trim()?.split(Regex("\\s+")) ?: return null
        if (p.firstOrNull() != "cpu" || p.size < 5) return null
        val v = p.drop(1).mapNotNull { it.toLongOrNull() }
        if (v.size < 4) return null
        return v.sum() to (v[3] + (v.getOrNull(4) ?: 0L))
    }

    /** % CPU del sistema entre dos lecturas de /proc/stat; null si no hay avance. */
    fun cpuPct(prev: Pair<Long, Long>?, cur: Pair<Long, Long>?): Float? {
        if (prev == null || cur == null) return null
        val dt = cur.first - prev.first
        if (dt <= 0) return null
        val busy = dt - (cur.second - prev.second)
        return (busy * 100f / dt).coerceIn(0f, 100f)
    }

    /** kgsl gpu_busy_percentage: "12 %" o "12"; null si no expuesto. */
    fun kgslBusy(text: String?): Float? =
        text?.trim()?.removeSuffix("%")?.trim()?.toFloatOrNull()?.takeIf { it in 0f..100f }

    /** devfreq cur/max (Hz) → % de frecuencia; null si falta alguno. */
    fun devfreqPct(curHz: Long?, maxHz: Long?): Float? =
        if (curHz == null || maxHz == null || maxHz <= 0 || curHz < 0) null
        else (curHz * 100f / maxHz).coerceIn(0f, 100f)

    /** thermal_zone temp: miligrados (45000) o grados (45); null si absurdo. */
    fun thermalZoneC(text: String?): Float? {
        val v = text?.trim()?.toFloatOrNull() ?: return null
        val c = if (v > 1000f) v / 1000f else v
        return c.takeIf { it in -20f..150f }
    }
}

/** Historial breve en anillo (p. ej. 60 muestras = 1 minuto a 1 s). */
class MetricHistory<T>(private val cap: Int = 60) {
    private val buf = ArrayDeque<T>()
    @Synchronized fun add(v: T) { buf.addLast(v); while (buf.size > cap) buf.removeFirst() }
    @Synchronized fun snapshot(): List<T> = buf.toList()
    @Synchronized fun clear() = buf.clear()
    val size: Int @Synchronized get() = buf.size
}
