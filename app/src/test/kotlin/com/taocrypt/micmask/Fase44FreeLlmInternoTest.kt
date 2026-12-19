package com.taocrypt.micmask

import com.taocrypt.micmask.online.FreeLlmApi
import com.taocrypt.micmask.update.WhatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Fase44FreeLlmInternoTest {
    @Test fun detectaAgentesDesdeClavesGuardadas() {
        val plan = FreeLlmApi.planAgents(mapOf(
            "openai" to "sk-proj-abc", "claude" to "sk-ant-xyz",
            "deepgram" to "dg-key", "elevenlabs" to "el-key"))
        assertEquals(listOf("openai", "anthropic"), plan.map { it.platform })
    }
    @Test fun detectaPorPrefijoEnCualquierProveedor() {
        val plan = FreeLlmApi.planAgents(mapOf("fish" to "gsk_abc", "hume" to "sk-or-abc"))
        assertEquals(listOf("groq", "openrouter"), plan.map { it.platform })
    }
    @Test fun sinClavesCompatiblesEstadoHonesto() {
        assertTrue(FreeLlmApi.planAgents(emptyMap()).isEmpty())
        assertTrue(FreeLlmApi.planAgents(mapOf("deepgram" to "x")).isEmpty())
        assertTrue(FreeLlmApi.planAgents(mapOf("freellmapi" to "freellmapi-x")).isEmpty())
    }
    @Test fun chatBodyAutoSinFiltrarClave() {
        val b = FreeLlmApi.chatBody("", "sys", "hola")
        assertTrue(b.contains("\"model\":\"auto\""))
        assertFalse(b.contains("sk-"))
    }
    @Test fun modelosYModeloUsadoReales() {
        assertEquals(listOf("auto", "modelo-x"), FreeLlmApi.parseModelIds(
            "{\"data\":[{\"id\":\"auto\"},{\"id\":\"modelo-x\"}]}"))
        assertEquals("groq/llama", FreeLlmApi.parseUsedModel(
            "{\"model\":\"groq/llama\",\"choices\":[]}"))
        assertEquals("", FreeLlmApi.parseUsedModel("{}"))
    }
    @Test fun error429TodosLosAgentes() {
        assertTrue(FreeLlmApi.httpError(429).contains("429"))
        assertTrue(FreeLlmApi.httpError(503).contains("503"))
    }
    @Test fun whatsNew44Numerado() {
        assertTrue(WhatsNew.notes().count { it.contains("44") } >= 3)
    }
}
