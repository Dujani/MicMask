package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 31 vía A: distribución Cambiar voz diseños 1–30 + Visual CI 1–30. */
class Fase31DistribucionTest {
    @Test fun disenos1a30Capturables() {
        assertEquals((1..30).toList(), DesignPalettes.drop(1).take(30).map { it.number })
        assertEquals(31, DesignPalettes.size) // No.55 sin Futurista
    }
    @Test fun es31MasNuevaQueEs30() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.31", "2.1.4-alpha.13-es.30"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.30", "2.1.4-alpha.13-es.31"))
    }
}
