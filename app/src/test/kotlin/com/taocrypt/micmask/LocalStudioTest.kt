package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class LocalStudioTest {
    private fun tone(freq: Double, sec: Double, amp: Float, sr: Int = 16000, silenceHead: Double = 0.0): FloatArray {
        val head = (silenceHead * sr).toInt()
        val n = (sec * sr).toInt()
        return FloatArray(head + n) { i ->
            if (i < head) 0f else (amp * sin(2 * PI * freq * (i - head) / sr)).toFloat()
        }
    }

    @Test fun cleanTakeScoresHighAndTrims() {
        val x = tone(150.0, 6.0, 0.5f, silenceHead = 1.0)
        val a = LocalStudio.analyze(x, 16000)
        assertTrue("score=${a.score}", a.score >= 80)
        assertTrue(a.trimStart in 12000..16000)
        assertEquals(0f, a.clippedRatio, 0.001f)
        assertTrue(LocalStudio.trimmed(x, a).size < x.size)
    }

    @Test fun clippedTakeScoresLow() {
        val x = FloatArray(16000 * 6) { if (it % 2 == 0) 1f else -1f }
        val a = LocalStudio.analyze(x, 16000)
        assertTrue(a.clippedRatio > 0.9f)
        assertTrue("score=${a.score}", a.score <= 45)
    }

    @Test fun bestTakePicksHighestScore() {
        val good = LocalStudio.analyze(tone(150.0, 6.0, 0.5f), 16000)
        val bad = LocalStudio.analyze(tone(150.0, 2.0, 0.02f), 16000)
        assertEquals(0, LocalStudio.bestTake(listOf(good, bad)))
        assertEquals(-1, LocalStudio.bestTake(emptyList()))
    }

    @Test fun profilesRoundTrip() {
        val list = listOf(LocalStudio.VoiceProfile("Mi voz", "voz_mv2", true, 123L))
        assertEquals(list, LocalStudio.decodeProfiles(LocalStudio.encodeProfiles(list)))
        assertTrue(LocalStudio.decodeProfiles(null).isEmpty())
        assertTrue(LocalStudio.decodeProfiles("basura").isEmpty())
    }

    @Test fun appPresetsRoundTripAndSane() {
        val list = listOf(LocalStudio.AppPreset("COD Mobile", "voz", 99f, 2f, -1f))
        val back = LocalStudio.decodeAppPresets(LocalStudio.encodeAppPresets(list))
        assertEquals(1, back.size)
        assertEquals(24f, back[0].semis, 0.001f)
        assertEquals(1f, back[0].index, 0.001f)
        assertEquals(0f, back[0].protect, 0.001f)
    }

    @Test fun suggestSemisOctaveAndMissing() {
        assertEquals(12f, LocalStudio.suggestSemis(100f, 200f)!!, 0.01f)
        assertEquals(-12f, LocalStudio.suggestSemis(200f, 100f)!!, 0.01f)
        assertNull(LocalStudio.suggestSemis(null, 200f))
        assertNull(LocalStudio.suggestSemis(100f, null))
    }

    @Test fun estimateF0FindsToneAndSilenceIsNull() {
        val f0 = LocalStudio.estimateF0(tone(150.0, 3.0, 0.5f), 16000)
        assertTrue("f0=$f0", f0 != null && f0 in 135f..165f)
        assertNull(LocalStudio.estimateF0(FloatArray(16000 * 2), 16000))
    }

    @Test fun medicionLineHonest() {
        val line = LocalStudio.medicionLine(LocalStudio.Perf(engine = "RVC", live = true))
        assertTrue(line.startsWith("UI-MEDICION"))
        assertTrue(line.contains("latencia_ms=sin-medir"))
        val full = LocalStudio.medicionLine(LocalStudio.Perf(latencyMs = 87, memUsedMb = 512, batteryTempC = 36.5f, engine = "MeanVC2", npu = true, shizuku = true, live = true))
        assertTrue(full.contains("latencia_ms=87"))
        assertTrue(full.contains("temp_c=36.5"))
    }
}
