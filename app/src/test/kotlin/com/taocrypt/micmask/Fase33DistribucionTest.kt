package com.taocrypt.micmask

import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 33: distribución 1-30 pantalla por pantalla, es.33 > es.32. */
class Fase33DistribucionTest {
    @Test fun es33MasNuevaQueEs32() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.33", "2.1.4-alpha.13-es.32"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.32", "2.1.4-alpha.13-es.33"))
    }
}
