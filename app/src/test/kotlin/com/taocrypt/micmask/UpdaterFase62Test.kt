package com.taocrypt.micmask

import com.taocrypt.micmask.update.UpstreamNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No. 62/63: la base oficial integrada queda registrada (No. 63:
 * v3.0.2-alpha.2) y el aviso del proyecto original ya no sale por esa
 * base ni anteriores, aunque el versionName del fork siga diciendo
 * alpha.13-es.NN. Solo una oficial mayor avisa, y es solo aviso: el
 * diálogo traducido con «Ver original» nunca descarga ni instala la
 * versión original.
 */
class UpdaterFase62Test {

    private val instalada = "2.1.4-alpha.13-es.63"

    @Test fun baseIntegradaRegistradaEsV302Alpha2() {
        assertEquals("v3.0.2-alpha.2", UpstreamNotice.INTEGRATED_BASE)
    }

    @Test fun baseYaIntegradaNoAvisa() {
        assertFalse(UpstreamNotice.shouldShow("v3.0.2-alpha.2", seen = null, installed = instalada))
        assertFalse(UpstreamNotice.shouldShow("v3.0.2-alpha.2", seen = "", installed = instalada))
        assertFalse(UpstreamNotice.shouldShow("3.0.2-alpha.2", seen = null, installed = instalada))
    }

    @Test fun anterioresNoAvisan() {
        for (tag in listOf("v3.0.2-alpha.1", "v3.0.1", "v3.0.0", "v2.1.4-alpha.17",
                "v2.1.4-alpha.16", "v2.0.0")) {
            assertFalse(tag, UpstreamNotice.shouldShow(tag, seen = null, installed = instalada))
        }
    }

    @Test fun soloMayorQueLaBaseAvisa() {
        assertTrue(UpstreamNotice.shouldShow("v3.0.2-alpha.3", seen = null, installed = instalada))
        assertTrue(UpstreamNotice.shouldShow("v3.0.2-alpha.3", seen = "", installed = instalada))
        assertTrue(UpstreamNotice.shouldShow("v3.0.3-alpha.1", seen = null, installed = instalada))
        assertTrue(UpstreamNotice.shouldShow("v3.1.0", seen = null, installed = instalada))
    }

    @Test fun mayorYaVistaOPospuestaNoRepite() {
        assertFalse(UpstreamNotice.shouldShow("v3.0.2-alpha.3", seen = "v3.0.2-alpha.3",
            installed = instalada))
        assertFalse(UpstreamNotice.shouldShow("v3.0.2-alpha.3", seen = "v3.0.2-alpha.4",
            installed = instalada))
        assertFalse(UpstreamNotice.shouldShow("v3.0.2-alpha.3", seen = null,
            installed = instalada, later = "v3.0.2-alpha.3"))
        // Una posterior a la vista sí avisa.
        assertTrue(UpstreamNotice.shouldShow("v3.0.2-alpha.4", seen = "v3.0.2-alpha.3",
            installed = instalada, later = "v3.0.2-alpha.3"))
        assertFalse(UpstreamNotice.shouldShow("", seen = null, installed = instalada))
    }
}
