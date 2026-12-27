package micmask.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 人声分离 NPU 首次校验的纯逻辑：样本窗、SNR、滞回判定（[VocalSepNpuCheck]） */
class VocalSepNpuCheckTest {

    @Test fun verdictHysteresis() {
        assertTrue(VocalSepNpuCheck.verdict(20.0, null))
        assertTrue(VocalSepNpuCheck.verdict(35.0, false))
        assertFalse(VocalSepNpuCheck.verdict(14.9, true))
        // 灰区（15–20）沿用上次结论，没有上次按不启用
        assertTrue(VocalSepNpuCheck.verdict(17.0, true))
        assertFalse(VocalSepNpuCheck.verdict(17.0, false))
        assertFalse(VocalSepNpuCheck.verdict(17.0, null))
        assertFalse(VocalSepNpuCheck.verdict(Double.NaN, true))
    }

    @Test fun snr() {
        val r = FloatArray(1000) { kotlin.math.sin(it * 0.1).toFloat() }
        assertTrue(VocalSepNpuCheck.snrDb(r, r.copyOf()) > 150)
        // 误差幅度为信号 1/10 → 20 dB
        val g = FloatArray(r.size) { r[it] * 1.1f }
        assertEquals(20.0, VocalSepNpuCheck.snrDb(r, g), 0.01)
        val nan = r.copyOf().also { it[3] = Float.NaN }
        assertTrue(VocalSepNpuCheck.snrDb(r, nan).isNaN())
        // fp16 量化级别（相对误差约 2^-11）的误差应远高于启用阈值
        val h = FloatArray(r.size) { r[it] * (1f + (if (it % 2 == 0) 1f else -1f) / 2048f) }
        assertTrue(VocalSepNpuCheck.snrDb(r, h) > 60)
    }

    @Test fun sampleIsDeterministicAndNormalized() {
        val c = VocalSep.Codec(nFft = 256, hop = 64, bins = 128, frames = 16)
        val a = VocalSepNpuCheck.sampleSpec(11, c); val b = VocalSepNpuCheck.sampleSpec(11, c); val d = VocalSepNpuCheck.sampleSpec(23, c)
        assertEquals(4 * 128 * 16, a.size)
        assertArrayEquals(a, b, 0f)
        assertFalse(a.contentEquals(d))
        assertTrue(a.all { it.isFinite() })
        val w = VocalSepNpuCheck.sampleWindow(11, c.win)
        val rms = kotlin.math.sqrt(w.sumOf { it.toDouble() * it } / w.size)
        assertEquals(0.1, rms, 1e-4)
        // 两个声道不完全相同（立体声）
        assertTrue((0 until c.win).any { w[2 * it] != w[2 * it + 1] })
    }
}
