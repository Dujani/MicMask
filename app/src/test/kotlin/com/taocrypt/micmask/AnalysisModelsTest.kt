package com.taocrypt.micmask

import com.taocrypt.micmask.analysis.AnalysisModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisModelsTest {
    @Test fun onlyViableModelsInOrder() {
        assertEquals(
            listOf(AnalysisModels.Id.WHISPER, AnalysisModels.Id.ECAPA,
                AnalysisModels.Id.RESNET, AnalysisModels.Id.PYANNOTE),
            AnalysisModels.MODELS.map { it.id })
        for (m in AnalysisModels.MODELS.drop(1)) {
            assertTrue(m.sizeBytes > 0)
            assertEquals(64, m.sha256.length)
            assertTrue(m.url.startsWith("https://"))
        }
    }
}
