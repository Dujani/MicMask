package com.taocrypt.micmask.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PocketManifestTest {

    @Test fun packPinned() {
        assertEquals("pocket_tts_es_int8.litertlm", PocketProvider.PACK_NAME)
        assertEquals(126_033_928L, PocketProvider.PACK_SIZE)
        assertTrue(PocketProvider.PACK_SHA256.matches(Regex("[0-9a-f]{64}")))
        assertTrue(PocketProvider.PACK_URL.startsWith("https://huggingface.co/litert-community/pocket-tts/resolve/"))
        assertTrue(PocketProvider.PACK_URL.contains(PocketProvider.HF_REV))
        assertTrue(PocketProvider.PACK_URL.endsWith(PocketProvider.PACK_NAME))
    }

    @Test fun voicesShareSpanishPack() {
        // voices() no usa el contexto en este proveedor.
        @Suppress("UNCHECKED_CAST")
        val voices = PocketProvider.voices(null as android.content.Context)
        assertEquals(listOf("pocket-lola", "pocket-alba"), voices.map { it.id })
        assertTrue(voices.all { it.languageTag == "es-ES" && it.sampleRate == 24000 })
        assertTrue(voices.all { it.downloadBytes == PocketProvider.PACK_SIZE })
        assertEquals("lola", PocketProvider.bundleVoiceId(voices[0]))
        assertEquals("alba", PocketProvider.bundleVoiceId(voices[1]))
    }

    @Test fun honestCloningAndSdkGate() {
        // El paquete LiteRT Android no trae codificador de referencia:
        // no se promete clonación nativa.
        assertFalse(PocketProvider.clonesDirectly)
        assertFalse(PocketProvider.isSupported(26))
        assertFalse(PocketProvider.isSupported(27))
        assertTrue(PocketProvider.isSupported(28))
        assertTrue(PocketProvider.isSupported(36))
    }

    @Test fun providerRegistered() {
        assertEquals(listOf("piper", "pocket", "system"), TtsProviders.all().map { it.id })
        assertEquals("pocket", TtsProviders.byId("pocket").id)
    }
}
