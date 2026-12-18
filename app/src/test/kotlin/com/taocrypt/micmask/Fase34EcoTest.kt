package com.taocrypt.micmask

import com.taocrypt.micmask.inject.AntiFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 34: anti-feedback monitorización por altavoz. */
class Fase34EcoTest {
    @Test fun altavozGananciaSeguraYAuricularesPlena() {
        val a = AntiFeedback()
        assertEquals(0.35f, a.step(0.2f, speaker = true), 0.001f)
        assertEquals(1f, a.step(0.2f, speaker = false), 0.001f)
    }
    @Test fun realimentacionBajaSola() {
        val a = AntiFeedback(); a.step(0.2f, true)
        repeat(3) { a.step(0.95f, true) }
        assertTrue(a.gain < 0.35f); assertTrue(a.cuts >= 1)
    }
}
