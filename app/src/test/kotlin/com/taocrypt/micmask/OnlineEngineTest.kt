package com.taocrypt.micmask

import com.taocrypt.micmask.online.OnlineEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Fase 8: lógica pura ONLINE (sin red ni claves reales). */
class OnlineEngineTest {

    @Test
    fun ambosProveedoresSeleccionablesYModelosVigentes() {
        assertTrue(OnlineEngine.PROVIDERS.containsAll(listOf("deepgram", "openai", "claude")))
        assertEquals("nova-3", OnlineEngine.DEEPGRAM_STT_MODEL)
        // gpt-transcribe es el vigente; los gpt-4o-*-transcribe se retiran 2027-02-26.
        assertEquals("gpt-transcribe", OnlineEngine.OPENAI_STT_MODEL)
        assertEquals("aura-2-estrella-es", OnlineEngine.deepgramVoice("es", true))
        assertEquals("aura-2-javier-es", OnlineEngine.deepgramVoice("es", false))
        assertEquals("aura-2-thalia-en", OnlineEngine.deepgramVoice("en", true))
    }

    @Test
    fun mascaraNoRevelaClave() {
        assertEquals("••••wxyz", OnlineEngine.maskKey("sk-1234567890wxyz"))
        assertEquals("••••", OnlineEngine.maskKey("abc"))
    }

    @Test
    fun cuerpoTraduccionOpenAiEscapa() {
        val body = OnlineEngine.openAiTranslateBody("hola \"mundo\"\n", "es", "en")
        assertTrue(body.contains("\"model\":\"gpt-4o-mini\""))
        assertTrue(body.contains("hola \\\"mundo\\\"\\n"))
        assertTrue(body.contains("from es to en"))
    }

    @Test
    fun extraeCamposDeRespuestas() {
        val dg = """{"results":{"channels":[{"alternatives":[{"transcript":"hola mundo"}]}]}}"""
        assertEquals("hola mundo", OnlineEngine.extractJsonString(dg, "transcript"))
        val oa = """{"text":"hello \"world\"","languages":[{"code":"en"}]}"""
        assertEquals("hello \"world\"", OnlineEngine.extractJsonString(oa, "text"))
        val chat = """{"choices":[{"message":{"role":"assistant","content":"hola"}}]}"""
        assertEquals("hola", OnlineEngine.extractJsonString(chat, "content"))
        assertEquals(null, OnlineEngine.extractJsonString("{}", "text"))
    }

    @Test
    fun erroresHttpEnEspanol() {
        assertTrue(OnlineEngine.httpError("deepgram", 401).contains("deepgram", true))
        assertTrue(OnlineEngine.httpError("openai", 429).contains("429"))
        assertTrue(OnlineEngine.httpError("openai", 402).contains("saldo", true))
    }

    @Test
    fun wavPcm16CabeceraYTamano() {
        val wav = OnlineEngine.wavBytes(FloatArray(16000) { 0.5f })
        assertEquals(44 + 32000, wav.size)
        assertEquals("RIFF", String(wav, 0, 4))
        assertEquals("WAVE", String(wav, 8, 4))
        assertEquals("data", String(wav, 36, 4))
    }
}
