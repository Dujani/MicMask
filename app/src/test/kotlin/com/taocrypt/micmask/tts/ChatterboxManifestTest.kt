package com.taocrypt.micmask.tts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatterboxManifestTest {

    @Test fun packPinned() {
        assertEquals(6, ChatterboxProvider.FILES.size)
        assertEquals(828_667_325L, ChatterboxProvider.PACK_BYTES)
        assertTrue(ChatterboxProvider.FILES.all { it.sha256.matches(Regex("[0-9a-f]{64}")) })
        assertTrue(ChatterboxProvider.FILES.all {
            it.url.startsWith("https://huggingface.co/ipsilondev/chatterbox-multilingual-ONNX-q4/resolve/")
                && it.url.contains(ChatterboxProvider.HF_REV)
        })
        assertEquals(
            listOf(
                "speech_encoder.onnx", "embed_tokens.onnx", "language_model.onnx",
                "conditional_decoder.onnx", "tokenizer.json", "default_voice.wav",
            ),
            ChatterboxProvider.FILES.map { it.name },
        )
    }

    @Test fun voiceAndProviderRegistered() {
        val voices = ChatterboxProvider.catalog()
        assertEquals(listOf("chatterbox-es"), voices.map { it.id })
        assertEquals("es", voices[0].languageTag)
        assertEquals(24000, voices[0].sampleRate)
        assertEquals(ChatterboxProvider.PACK_BYTES, voices[0].downloadBytes)
        assertFalse(ChatterboxProvider.clonesDirectly)
        assertEquals(
            listOf("piper", "pocket", "chatterbox", "system"),
            TtsProviders.all().map { it.id },
        )
        assertEquals("chatterbox", TtsProviders.byId("chatterbox").id)
    }

    @Test fun prepareTextLowercaseNfkdSpanishTag() {
        assertEquals("[es]hola, ¿co\u0301mo esta\u0301s?", ChatterboxProvider.prepareText("Hola, ¿CÓMO ESTÁS?"))
    }

    @Test fun positionIdsMatchOfficialExample() {
        val ids = longArrayOf(6563, 255, 635, 21, 0, 6561, 6561)
        assertEquals(
            listOf(0L, 0L, 1L, 2L, 3L, 0L, 0L),
            ChatterboxProvider.positionIds(ids).toList(),
        )
    }

    @Test fun repetitionPenaltyChangesArgmax() {
        val logits = floatArrayOf(0f, 10f, 9f)
        assertEquals(1L, ChatterboxProvider.nextToken(logits, listOf(6561L)))
        // El token 1 ya generado se penaliza: 10/1.2 = 8.33 < 9.
        assertEquals(2L, ChatterboxProvider.nextToken(logits, listOf(6561L, 1L)))
        // Logits negativos se multiplican por la penalización: -1.1*1.2 = -1.32 < -1.2.
        assertEquals(2L, ChatterboxProvider.nextToken(floatArrayOf(-5f, -1.1f, -1.2f), listOf(1L)))
    }

    @Test fun bpeMergesAndAddedTokens() {
        val vocab = mapOf(
            "h" to 10, "o" to 11, "l" to 12, "a" to 13, "ho" to 20, "la" to 21, "hola" to 22,
        )
        val merges = listOf("h" to "o", "l" to "a", "ho" to "la")
        val added = mapOf("[es]" to 635, "[SPACE]" to 2, "[UNK]" to 1)
        assertEquals(
            listOf(635L, 22L, 2L, 22L),
            ChatterboxProvider.bpeEncode("[es]hola hola", vocab, merges, added),
        )
        // Carácter fuera de vocabulario → [UNK], sin inventar.
        assertEquals(listOf(1L), ChatterboxProvider.bpeEncode("€", vocab, merges, added))
    }

    @Test fun maxTokensBounded() {
        assertEquals(160, ChatterboxProvider.maxTokens("hola"))
        assertEquals(768, ChatterboxProvider.maxTokens("x".repeat(1000)))
    }
}
