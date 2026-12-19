package com.taocrypt.micmask

import com.taocrypt.micmask.online.FreeLlmApi
import com.taocrypt.micmask.update.WhatsNew
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class Fase43FreeLlmApiTest {
    @Test fun urlHttpsOkAndAddsV1() {
        val c = FreeLlmApi.checkUrl("https://mi-servidor.example")
        assertTrue(c.ok); assertEquals("https://mi-servidor.example/v1", c.base)
        assertTrue(FreeLlmApi.checkUrl("https://mi-servidor.example/v1").ok)
    }
    @Test fun urlHttpPublicRejectedLocalWarned() {
        assertFalse(FreeLlmApi.checkUrl("http://ejemplo.com/v1").ok)
        val local = FreeLlmApi.checkUrl("http://192.168.1.50:3000")
        assertTrue(local.ok); assertTrue(local.warning.isNotEmpty())
        assertFalse(FreeLlmApi.checkUrl("").ok)
        assertFalse(FreeLlmApi.checkUrl("no es url").ok)
    }
    @Test fun chatBodyModelAutoAndEscapes() {
        val b = FreeLlmApi.chatBody("", "sys", "hola \"x\"")
        assertTrue(b.contains("\"model\":\"auto\""))
        assertTrue(b.contains("hola"))
        assertFalse(b.contains("freellmapi-"))
    }
    @Test fun parseModelsRealIds() {
        val ids = FreeLlmApi.parseModelIds(
            "{\"data\":[{\"id\":\"auto\"},{\"id\":\"modelo-x\"}]}")
        assertEquals(listOf("auto", "modelo-x"), ids)
    }
    @Test fun errors4014295xx() {
        assertTrue(FreeLlmApi.httpError(401).contains("401"))
        assertTrue(FreeLlmApi.httpError(429).contains("429"))
        assertTrue(FreeLlmApi.httpError(503).contains("503"))
    }
    @Test fun whatsNew43Numbered() {
        val n = WhatsNew.notes().filter { it.contains("43") }
        assertTrue(n.size >= 3)
    }
}
