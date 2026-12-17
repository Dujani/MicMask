package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class UniversalAudioTest {
    @Test fun pickerAcceptsAudioAndVideo() {
        assertTrue("audio/*" in UniversalAudio.PICKER_MIME_TYPES)
        assertTrue("video/*" in UniversalAudio.PICKER_MIME_TYPES)
        assertTrue("application/x-matroska" in UniversalAudio.PICKER_MIME_TYPES)
    }

    @Test fun codecLabels() {
        assertEquals("Opus", UniversalAudio.codecLabel("audio/opus"))
        assertEquals("AMR-WB", UniversalAudio.codecLabel("audio/amr-wb"))
        assertEquals("AAC/M4A", UniversalAudio.codecLabel("audio/mp4a-latm"))
    }

    @Test fun bestSegmentSkipsSilenceAndCapsAt30s() {
        val sr = 16000
        val x = FloatArray(sr * 90)
        // Voz limpia de 40 a 80 s; silencio antes y después.
        for (i in sr * 40 until sr * 80) x[i] = (0.4 * sin(i * 0.11)).toFloat()
        val seg = UniversalAudio.bestSegment(x, sr, 30)
        assertEquals(sr * 30, seg.end - seg.start)
        assertTrue(seg.start >= sr * 39)
        assertTrue(seg.voicedMs > 25000)
    }

    @Test fun shortAudioReturnedWhole() {
        val x = FloatArray(16000 * 8) { 0.3f }
        val seg = UniversalAudio.bestSegment(x, 16000, 30)
        assertEquals(0, seg.start); assertEquals(x.size, seg.end)
    }
}
