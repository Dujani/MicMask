package com.taocrypt.micmask

import com.taocrypt.micmask.backup.BackupManager
import com.taocrypt.micmask.online.FreeLlmApi
import com.taocrypt.micmask.online.KeyParser
import com.taocrypt.micmask.online.KeystoreAes
import com.taocrypt.micmask.tts.ChatterboxProvider
import com.taocrypt.micmask.tts.PiperProvider
import com.taocrypt.micmask.tts.PocketProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No. 49 frente B: clones internos fusionados sin quitar funciones
 * visibles: B46 tabla única de prefijos de clave, B43 creación de
 * copia única, B42 tamaños de catálogo desde su única fuente y B19
 * Keystore único conservando los alias exactos.
 */
class Fase49bClonesTest {

    // ---- B46: misma semántica que las tres tablas anteriores ----

    @Test fun b46CiertaYCandidatos() {
        assertEquals("claude", KeyParser.certain("sk-ant-ficticia"))
        assertEquals("google", KeyParser.certain("AIzaFicticia"))
        assertEquals("openai", KeyParser.certain("sk-proj-ficticia"))
        assertNull(KeyParser.certain("sk-ficticia"))
        assertNull(KeyParser.certain("sk_or_ficticia"))
        assertNull(KeyParser.certain("generica-ficticia"))

        assertEquals(listOf("claude"), KeyParser.candidates("sk-ant-ficticia"))
        assertEquals(listOf("google"), KeyParser.candidates("AIzaFicticia"))
        assertEquals(listOf("openai"), KeyParser.candidates("sk-proj-ficticia"))
        assertEquals(listOf("elevenlabs"), KeyParser.candidates("sk_ficticia"))
        assertEquals(
            listOf("openai", "elevenlabs", "fish", "cartesia", "inworld"),
            KeyParser.candidates("sk-ficticia"))
        // "sk-or-" no opinaba como proveedor MicMask: sigue cayendo al
        // genérico ambiguo "sk-", igual que antes de la fusión.
        assertEquals(KeyParser.candidates("sk-ficticia"),
            KeyParser.candidates("sk-or-ficticia"))
        assertTrue(KeyParser.candidates("gsk_ficticia").isEmpty())
        assertTrue(KeyParser.candidates("generica-ficticia").isEmpty())
    }

    @Test fun b46PlataformaFreeLlm() {
        val casos = mapOf(
            "sk-ant-x" to "anthropic", "sk-or-x" to "openrouter",
            "sk-proj-x" to "openai", "gsk_x" to "groq",
            "AIzaX" to "google", "hf_x" to "huggingface",
            "xai-x" to "xai", "pplx-x" to "perplexity",
            "nvapi-x" to "nvidia", "csk-x" to "cerebras",
            "fw_x" to "fireworks", "ghp_x" to "github",
            "github_pat_x" to "github",
            // Ambiguos/desconocidos: "" como antes, nunca se adivina.
            "sk-x" to "", "sk_x" to "", "generica" to "",
        )
        for ((k, plataforma) in casos)
            assertEquals(k, plataforma, FreeLlmApi.detectPlatform(k))
        // El recorte de espacios de FreeLlmApi se conserva.
        assertEquals("anthropic", FreeLlmApi.detectPlatform("  sk-ant-x  "))
        // Una sola tabla: prefijos sin duplicar.
        assertEquals(KeyParser.PREFIX_RULES.size,
            KeyParser.PREFIX_RULES.map { it.prefix }.distinct().size)
    }

    // ---- B19: alias exactos, claves guardadas no se pierden ----

    @Test fun b19AliasKeystoreExactos() {
        assertEquals("micmask_online_keys", KeystoreAes.ALIAS_ONLINE_KEYS)
        assertEquals("micmask-freellmapi-motor", KeystoreAes.ALIAS_FREELLM_MOTOR)
    }

    // ---- B43: filtro de secretos de la copia sin contraseña ----

    @Test fun b43FiltroSecretosCopia() {
        for (k in listOf("api_key", "on_token", "userPass", "my_secret",
            "credential_1", "API_KEY", "freellmapi-motor-pass"))
            assertTrue(k, BackupManager.isSecretPrefKey(k))
        for (k in listOf("theme", "on_provider", "bk_limit", "design"))
            assertFalse(k, BackupManager.isSecretPrefKey(k))
    }

    // ---- B42: tamaños del catálogo = única fuente de cada paquete ----

    @Test fun b42CatalogoDesdeSuFuente() {
        val cat = UniversalImport.CATALOG
        assertEquals(6, cat.size)
        assertEquals(listOf("tts2", "tts2", "tts2", "tts2", "mv2", "mv2extract"),
            cat.map { it.route })
        val piper = PiperProvider.catalog()
        assertEquals(piper.first { it.id == "es_ES-sharvard-medium-f" }.downloadBytes,
            cat[0].sizeBytes)
        assertEquals(piper.first { it.id == "es_ES-davefx-medium" }.downloadBytes,
            cat[1].sizeBytes)
        // Antes Piper omitía su .json en esta tabla: ahora el peso es el
        // real completo del paquete (el mismo que descarga la app).
        assertTrue(cat[0].sizeBytes > 76_753_841L + 9_037_020L)
        assertTrue(cat[1].sizeBytes > 63_221_984L + 9_037_020L)
        assertEquals(PocketProvider.PACK_SIZE, cat[2].sizeBytes)
        assertEquals(ChatterboxProvider.PACK_BYTES, cat[3].sizeBytes)
        assertEquals(828_667_325L, cat[3].sizeBytes)
        assertEquals(Mv2Import.STREAM.sumOf { it.size }, cat[4].sizeBytes)
        assertEquals(73_853_418L, cat[4].sizeBytes)
        assertEquals(Mv2Import.SPEAKER.size, cat[5].sizeBytes)
        assertEquals(387_106_790L, cat[5].sizeBytes)
        // El catálogo de modelos y este suman lo mismo para MeanVC2.
        assertEquals(cat[4].sizeBytes + cat[5].sizeBytes,
            Mv2Import.ALL.sumOf { it.size })
    }
}
