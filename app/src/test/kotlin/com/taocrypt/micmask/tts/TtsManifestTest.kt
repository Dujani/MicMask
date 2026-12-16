package com.taocrypt.micmask.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

class TtsManifestTest {

    @Test fun packFileValidation() {
        val ok = TtsPackFile("voz.onnx", "https://example.com/voz.onnx", 123L, "a".repeat(64))
        assertEquals(123L, ok.sizeBytes)
        assertThrows { TtsPackFile("voz.onnx", "http://example.com/voz.onnx", 123L, "a".repeat(64)) }
        assertThrows { TtsPackFile("../voz.onnx", "https://example.com/voz.onnx", 123L, "a".repeat(64)) }
        assertThrows { TtsPackFile("voz.onnx", "https://example.com/voz.onnx", 0L, "a".repeat(64)) }
        assertThrows { TtsPackFile("voz.onnx", "https://example.com/voz.onnx", 123L, "xyz") }
    }

    @Test fun voiceDownloadBytes() {
        val v = TtsVoice(
            id = "x", languageTag = "es-ES", labelKey = "x",
            files = listOf(
                TtsPackFile("a.onnx", "https://example.com/a.onnx", 100L, "a".repeat(64)),
                TtsPackFile("a.json", "https://example.com/a.json", 5L, "b".repeat(64)),
            ),
        )
        assertEquals(105L, v.downloadBytes)
        assertTrue(v.needsDownload)
        assertFalse(TtsVoice(id = "y", languageTag = "es", labelKey = "y").needsDownload)
    }

    @Test fun flowStates() {
        assertTrue(TtsFlowState.Idle.canStart())
        assertTrue(TtsFlowState.Done(File("x.wav"), 1f, 100L, true).canStart())
        assertTrue(TtsFlowState.Error("e").canStart())
        assertTrue(TtsFlowState.Cancelled.canStart())
        assertFalse(TtsFlowState.Downloading("v", 0.5f).canStart())
        assertFalse(TtsFlowState.Synthesizing(1, 3, 0.3f).canStart())
        assertFalse(TtsFlowState.Converting(0.5f).canStart())
    }

    @Test fun tokensFromPhonemeMap() {
        val json = """{"audio":{"sample_rate":22050},"phoneme_id_map":{"_":[0],"^":[1]," ":[2],"a":[3],"b":[4]}}"""
        assertEquals("_ 0\n^ 1\n  2\na 3\nb 4\n", PiperTokens.tokensText(json))
    }

    @Test fun tokensRejectsBadJson() {
        assertThrows { PiperTokens.tokensText("{}") }
        assertThrows { PiperTokens.tokensText("""{"phoneme_id_map":{}}""") }
    }

    private fun assertThrows(block: () -> Unit) {
        try {
            block()
            fail("debió lanzar excepción")
        } catch (e: IllegalArgumentException) {
            // esperado
        }
    }
}
