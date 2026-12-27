package com.taocrypt.micmask.kx

import com.taocrypt.micmask.kx.KxCompiler.HDR
import com.taocrypt.micmask.kx.KxCompiler.MAX_BP
import com.taocrypt.micmask.kx.KxCompiler.PROG_INTS
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * batch32 C / D（fb-1415）：kX 机架载入时的静态检查与逐插件日志。纯逻辑，JVM 单测 KxCheckTest。
 *
 * C 按编译好的 Image 查（和原生 / 参考引擎看到的一样，插件的输入连线已解析成槽位）：
 * - 读话筒：运行中的插件有指令读 KX_IN(0/1) 的槽位，或旁路的插件把它直通出去；静音的插件另计（[Static.mutedMicReaders]）；
 * - 写输出：运行中的插件有指令写所选输出对（Image 头 8/9），或旁路的插件直通到它；静音插件只会把输出清零，不算；
 * - 通路（只进日志，静态估计）：从话筒槽位沿指令 / 旁路直通 / 延迟线（TRAM）往下标记，能不能到所选输出。只会多算不会少算，所以「不通」才有参考价值。
 */
object KxCheck {
    class Static(val micReaders: Int, val mutedMicReaders: Int, val outWritten: Boolean, val outName: String, val reach: Boolean) {
        val noMic get() = micReaders == 0
        val noOut get() = !outWritten
        val problem get() = noMic || noOut
    }

    private class Prog(val start: Int, val len: Int, val mode: Int, val ins: IntArray, val outs: IntArray)

    /** Image 无效返回 null */
    fun static(img: IntArray, outName: String): Static? {
        if (img.size < HDR || img[0] != KxCompiler.MAGIC) return null
        val nreg = img[1]; val ncode = img[2]; val nprog = img[3]; val ntram = img[4]; val nacc = img[5]
        if (nreg < 0 || ncode < 0 || nprog < 0 || ntram < 0 || nacc < 0) return null
        val codeAt = HDR + nreg; val progAt = codeAt + ncode * 5
        val tramAt = progAt + nprog * PROG_INTS; val accAt = tramAt + ntram
        if (accAt.toLong() + nacc * 4L > img.size) return null
        val micL = img[6]; val micR = img[7]; val outL = img[8]; val outR = img[9]
        val progs = (0 until nprog).map { p ->
            val b = progAt + p * PROG_INTS
            val nbp = img[b + 3].coerceIn(0, MAX_BP)
            Prog(img[b], img[b + 1], img[b + 2], IntArray(nbp) { img[b + 4 + it] }, IntArray(nbp) { img[b + 4 + MAX_BP + it] })
        }
        fun codeRange(p: Prog) = maxOf(0, p.start) until minOf(p.start + maxOf(0, p.len), ncode)
        fun reads(p: Prog, a: Int, b: Int): Boolean {
            for (k in codeRange(p)) { val o = codeAt + k * 5; for (j in 2..4) if (img[o + j] == a || img[o + j] == b) return true }
            return false
        }
        var mic = 0; var micMuted = 0; var wrote = false
        for (p in progs) when (p.mode) {
            0 -> {
                if (reads(p, micL, micR)) mic++
                for (k in codeRange(p)) { val r = img[codeAt + k * 5 + 1]; if (r == outL || r == outR) wrote = true }
            }
            1 -> {
                if (p.ins.any { it == micL || it == micR }) mic++
                for (j in p.outs.indices) if (p.outs[j] == outL || p.outs[j] == outR) wrote = true
            }
            else -> if (reads(p, micL, micR) || p.ins.any { it == micL || it == micR }) micMuted++
        }
        // 通路：污点标记到不动点（反馈 / 延迟线需要多轮）
        val t = BooleanArray(maxOf(nreg, 8))
        fun mark(i: Int): Boolean = if (i in t.indices && !t[i]) { t[i] = true; true } else false
        fun hot(i: Int) = i in t.indices && t[i]
        mark(micL); mark(micR)
        val tramHot = BooleanArray(ntram)
        var changed = true; var pass = 0
        while (changed && pass++ < 64) {
            changed = false
            for (p in progs) when (p.mode) {
                0 -> {
                    var acc = false
                    for (k in codeRange(p)) {
                        val o = codeAt + k * 5
                        var h = false
                        for (j in 2..4) { val s = img[o + j]; if (s == KxCompiler.S_ACCUM) { if (acc) h = true } else if (hot(s)) h = true }
                        acc = h
                        val r = img[o + 1]
                        if (h && r >= KxCompiler.S_FIRST && mark(r)) changed = true
                    }
                }
                1 -> for (j in p.ins.indices) if (hot(p.ins[j]) && mark(p.outs[j])) changed = true
                else -> {}
            }
            for (i in 0 until nacc) { val b = accAt + i * 4; val tr = img[b + 2]; if (img[b + 3] != 0 && hot(img[b]) && tr in tramHot.indices && !tramHot[tr]) { tramHot[tr] = true; changed = true } }
            for (i in 0 until nacc) { val b = accAt + i * 4; val tr = img[b + 2]; if (img[b + 3] == 0 && tr in tramHot.indices && tramHot[tr] && mark(img[b])) changed = true }
        }
        return Static(mic, micMuted, wrote, outName, hot(outL) || hot(outR))
    }

    // ———— D：逐插件日志 ————

    private val FADER = Regex("(?i)推子|音量|电平|增益|level|volume|gain")
    /** 推子 / 音量 / 电平 / 增益类参数里取值为 0（线性）或 −∞ dB 的参数名 */
    fun zeroFaders(s: KxSlot): List<String> {
        if (s.status == KxRack.SKIP) return emptyList()
        val out = ArrayList<String>()
        s.paramDefs.forEachIndexed { i, p ->
            if (i >= s.params.size || !FADER.containsMatchIn(p.name) || KxUi.isSwitch(p)) return@forEachIndexed
            val v = s.params[i]
            val zero = when (p.unit) { "lvl", "x4", "%" -> v == 0; "ddB" -> v <= -480; else -> false }
            if (zero) out += p.name
        }
        return out
    }

    /** 物理寄存器名（kX 编号）：IN0、OUTa、FX0、FX2_1；不是物理寄存器返回 null */
    fun phys(n: Int): String? = when (n) {
        in 0x2200..0x220f -> "IN" + Integer.toHexString(n - 0x2200)
        in 0x2300..0x233f -> "OUT" + Integer.toHexString(n - 0x2300)
        in 0x2400..0x243f -> "FX" + Integer.toHexString(n - 0x2400)
        in 0x2500..0x253f -> "FX2_" + Integer.toHexString(n - 0x2500)
        else -> null
    }

    const val MAX_LINES = 40
    const val MAX_LINE = 220

    /**
     * 载入日志：第一行总览（插件数、输出取自、读话筒 / 写输出 / 通路），之后每个插件一行
     * （序号、名称、已支持 / 近似 / 跳过、运行 / 旁路 / 静音、推子为 0、读哪些输入、写哪些输出）。最多 [MAX_LINES] 个插件，每行最多 [MAX_LINE] 字。
     */
    fun describe(rack: KxRack, outName: String, st: Static?): List<String> {
        val idx = HashMap<Int, Int>(); rack.slots.forEachIndexed { i, s -> idx[s.pgm] = i + 1 }
        val users = HashMap<Int, MutableSet<Int>>()
        rack.slots.forEachIndexed { i, s -> for (src in s.conns.values) if (src.pgm >= 0) users.getOrPut(src.pgm) { sortedSetOf() } += i + 1 }
        val n = rack.slots.size
        val head = "kX 载入明细：$n 个插件，输出取自 $outName（${if (rack.outSel == 0) "自动" else "机架指定"}）" +
            (if (st == null) "，静态检查失败（Image 无效）" else
                "，读话筒的插件 ${st.micReaders} 个" + (if (st.mutedMicReaders > 0) "（另有 ${st.mutedMicReaders} 个处于静音）" else "") +
                "，所选输出${if (st.outWritten) "有" else "没有"}插件写入，话筒到输出${if (st.reach) "通" else "不通"}（静态估计）")
        val lines = arrayListOf(head)
        rack.slots.forEachIndexed { i, s ->
            if (i >= MAX_LINES) return@forEachIndexed
            val inst = runCatching { s.state() }.getOrNull()
            val reads = LinkedHashSet<String>()
            for (k in s.conns.keys.sorted()) { val src = s.conns[k]!!; reads += if (src.pgm < 0) phys(src.num) ?: "0x" + Integer.toHexString(src.num) else idx[src.pgm]?.let { "#$it" } ?: "?" }
            val writes = LinkedHashSet<String>()
            if (inst != null) for (c in inst.code) {
                for (j in 2..4) phys(c[j])?.let { reads += it }
                phys(c[1])?.let { writes += it }
            }
            users[s.pgm]?.forEach { writes += "#$it" }
            val zf = zeroFaders(s)
            val stat = when (s.status) { KxRack.OK -> "已支持"; KxRack.APPROX -> "近似"; else -> "跳过" }
            val mode = when (s.mode) { 1 -> "旁路"; 2 -> "静音"; else -> "运行" }
            val l = "kX 插件 ${i + 1}/$n「${s.name.take(32)}」$stat $mode 静音=${if (s.mode == 2) "是" else "否"} 推子为0=${if (zf.isEmpty()) "否" else zf.take(3).joinToString("、")}" +
                " 读 ${reads.joinToString(",").ifEmpty { "无" }} 写 ${writes.joinToString(",").ifEmpty { "无" }}"
            lines += if (l.length > MAX_LINE) l.take(MAX_LINE - 1) + "…" else l
        }
        if (n > MAX_LINES) lines += "kX 插件：其余 ${n - MAX_LINES} 个省略"
        return lines
    }
}

/**
 * batch32 B / C：当前机架的载入检查结果（App 进程，静态 StateFlow；按规则不往 UiState 构造里加字段）。
 * MainViewModel 算增益估计时一并算 [KxCheck.static]，kX 卡按 [id] 与当前机架对上才显示。
 */
object KxLoadCheck {
    data class R(val id: String = "", val st: KxCheck.Static? = null)
    private val _s = MutableStateFlow(R())
    val state: StateFlow<R> = _s.asStateFlow()
    fun set(r: R) { _s.value = r }
}
