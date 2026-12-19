package com.taocrypt.micmask

import com.taocrypt.micmask.online.FreeLlmApi
import com.taocrypt.micmask.update.WhatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Fase45PanelFreeLlmTest {
    @Test fun tipoServidorPersistidoYParticipacion() {
        assertEquals(FreeLlmApi.ServerType.ONLINE, FreeLlmApi.ServerType.fromStored(null))
        assertEquals(FreeLlmApi.ServerType.ANDROID, FreeLlmApi.ServerType.fromStored("ANDROID"))
        assertTrue(FreeLlmApi.onlineAgentsParticipate(FreeLlmApi.ServerType.ONLINE))
        assertTrue(FreeLlmApi.onlineAgentsParticipate(FreeLlmApi.ServerType.HIBRIDO))
        assertFalse(FreeLlmApi.onlineAgentsParticipate(FreeLlmApi.ServerType.ANDROID))
        assertFalse(FreeLlmApi.androidLocalReady())
    }
    @Test fun catalogoNoEsAgentesUtilizables() {
        val c = FreeLlmApi.parseCatalog(
            "{\"data\":[{\"id\":1,\"platform\":\"groq\"},{\"id\":2,\"platform\":\"groq\"},{\"id\":3,\"platform\":\"openai\"}]}")
        assertEquals(3, c.endpoints); assertEquals(2, c.providers)
        assertEquals(0, FreeLlmApi.usableProviders(emptyList()))
        assertEquals(2, FreeLlmApi.usableProviders(listOf("groq", "groq", "openai")))
    }
    @Test fun tiempoActivoFormato() {
        assertEquals("00:00:02", FreeLlmApi.formatUptime(2))
        assertEquals("01:02:03", FreeLlmApi.formatUptime(3723))
        assertEquals("00:00:00", FreeLlmApi.formatUptime(-5))
    }
    @Test fun keylessAutoRegistroSinClaveUsuario() {
        val plan = FreeLlmApi.keylessPlan()
        assertEquals(listOf("kilo", "pollinations", "llm7", "ovh", "aihorde"),
            plan.map { it.platform })
        assertTrue(plan.all { it.key == "no-key" })
        assertTrue(plan.none { it.key.startsWith("sk-") })
    }
    @Test fun ultimoProveedorTokensReales() {
        val j = "{\"model\":\"nvidia/nemotron-3-nano-omni-30b-a3b-reasoning:free\"," +
            "\"provider\":\"kilo\",\"usage\":{\"total_tokens\":84}}"
        assertEquals("kilo", FreeLlmApi.parseProvider(j))
        assertEquals(84, FreeLlmApi.parseTotalTokens(j))
        assertEquals(0, FreeLlmApi.parseTotalTokens("{}"))
    }
    @Test fun whatsNew45Numerado() {
        assertTrue(WhatsNew.notes().count { it.contains("45") } >= 3)
    }
}
