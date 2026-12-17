package com.taocrypt.micmask

import com.taocrypt.micmask.models.CatalogEntry
import com.taocrypt.micmask.models.ModelCatalog
import com.taocrypt.micmask.update.UpstreamNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelCatalogUpstreamTest {

    @Test fun catalogDownloadOnlyWhenMissing() {
        assertTrue(CatalogEntry("x", "X", 100, downloaded = false).canDownload)
        assertFalse(CatalogEntry("x", "X", 100, downloaded = true).canDownload)
    }

    @Test fun catalogOrder() {
        val entries = listOf(
            CatalogEntry(ModelCatalog.opus("es", "en"), "Opus", 1, false),
            CatalogEntry(ModelCatalog.CHATTERBOX, "Chatterbox", 1, false),
            CatalogEntry(ModelCatalog.GPT_SOVITS, "GPT", 1, false),
            CatalogEntry(ModelCatalog.piper("v1"), "Piper", 1, false),
            CatalogEntry(ModelCatalog.WHISPER, "Whisper", 1, false),
            CatalogEntry(ModelCatalog.ANALYSIS, "Análisis", 1, false),
            CatalogEntry(ModelCatalog.BASE, "Base", 1, false),
            CatalogEntry(ModelCatalog.MEANVC2, "MeanVC2", 1, false),
            CatalogEntry(ModelCatalog.POCKET, "Pocket", 1, false),
        )
        assertEquals(
            listOf("gptsovits", "whisper", "analysis", "hubert-rmvpe", "meanvc2",
                "pocket", "chatterbox", "opus:es-en", "piper:v1"),
            ModelCatalog.sort(entries).map { it.id })
    }

    @Test fun upstreamNoticeDecision() {
        assertFalse(UpstreamNotice.shouldShow("v2.2.0", null))      // primera vez: base sin aviso
        assertFalse(UpstreamNotice.shouldShow("v2.2.0", ""))        // idem
        assertFalse(UpstreamNotice.shouldShow("v2.2.0", "v2.2.0"))  // ya vista
        assertTrue(UpstreamNotice.shouldShow("v2.2.1", "v2.2.0"))   // nueva upstream
        assertFalse(UpstreamNotice.shouldShow("", "v2.2.0"))
        assertEquals("2026-12-17", UpstreamNotice.dateOf("2026-12-17T10:00:00Z"))
    }
}
