package com.taocrypt.micmask

import com.taocrypt.micmask.online.KeyParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 34: parser multi-clave con claves ficticias, sin claves reales. */
class Fase34ClavesTest {
    @Test fun separaPorComa() {
        assertEquals(3, KeyParser.parse("sk-ant-ficticia1, AIzaFicticia2; genericaficticia3").size)
        assertEquals(1, KeyParser.parse("sk-ant-ficticia1, sk-ant-ficticia1").size)
        assertTrue(KeyParser.parse("corta, ").isEmpty())
    }
    @Test fun prefijosCiertos() {
        assertEquals("claude", KeyParser.certain("sk-ant-ficticia"))
        assertEquals("google", KeyParser.certain("AIzaFicticia"))
        assertEquals("openai", KeyParser.certain("sk-proj-ficticia"))
        assertNull(KeyParser.certain("clavegenericaficticia"))
    }
    @Test fun modelosClaudeParse() {
        val json = "{\"data\":[{\"id\":\"claude-sonnet-4-5\"},{\"id\":\"claude-nuevo-9\"}]}"
        assertEquals(listOf("claude-sonnet-4-5", "claude-nuevo-9"),
            com.taocrypt.micmask.online.OnlineEngine.parseModelIds(json))
        assertTrue(com.taocrypt.micmask.online.OnlineEngine.parseModelIds("{}").isEmpty())
    }
    @Test fun ambiguasNoSeAdivinan() {
        val (a, p) = KeyParser.classify("clavegenericaficticia", listOf("deepgram", "openai"))
        assertNull(a); assertEquals(listOf("deepgram", "openai"), p?.candidateIds)
        val (a2, _) = KeyParser.classify("sk-ant-ficticia", listOf("claude", "openai"))
        assertEquals("claude", a2?.providerId)
        assertTrue(a2?.masked?.endsWith("icia") == true)
    }
}
