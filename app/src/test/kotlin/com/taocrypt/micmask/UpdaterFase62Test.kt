package com.taocrypt.micmask

import com.taocrypt.micmask.update.UpstreamNotice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No. 62: la base oficial integrada alpha.17 (No. 60) queda registrada y
 * el aviso del proyecto original ya no sale por alpha.17 ni anteriores,
 * aunque el versionName del fork siga diciendo alpha.13-es.NN. Solo una
 * oficial mayor (alpha.18+) avisa, y es solo aviso: el diálogo traducido
 * con «Ver original» nunca descarga ni instala la versión original.
 */
class UpdaterFase62Test {

    private val instalada = "2.1.4-alpha.13-es.62"

    @Test fun baseIntegradaRegistradaEsAlpha17() {
        assertEquals("v2.1.4-alpha.17", UpstreamNotice.INTEGRATED_BASE)
    }

    @Test fun alpha17YaIntegradaNoAvisa() {
        // El fallo reportado: alpha.17 avisaba como nueva tras la No. 60/61.
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.17", seen = null, installed = instalada))
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.17", seen = "", installed = instalada))
        assertFalse(UpstreamNotice.shouldShow("2.1.4-alpha.17", seen = null, installed = instalada))
    }

    @Test fun anterioresAAlpha17NoAvisan() {
        for (tag in listOf("v2.1.4-alpha.16", "v2.1.4-alpha.15", "v2.1.4-alpha.14",
                "v2.1.4-alpha.13", "v2.1.3", "v2.0.0")) {
            assertFalse(tag, UpstreamNotice.shouldShow(tag, seen = null, installed = instalada))
        }
    }

    @Test fun soloMayorQueAlpha17Avisa() {
        assertTrue(UpstreamNotice.shouldShow("v2.1.4-alpha.18", seen = null, installed = instalada))
        assertTrue(UpstreamNotice.shouldShow("v2.1.4-alpha.18", seen = "", installed = instalada))
        assertTrue(UpstreamNotice.shouldShow("v2.1.5-alpha.1", seen = null, installed = instalada))
        assertTrue(UpstreamNotice.shouldShow("v2.2.0", seen = null, installed = instalada))
    }

    @Test fun mayorYaVistaOPospuestaNoRepite() {
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.18", seen = "v2.1.4-alpha.18",
            installed = instalada))
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.18", seen = "v2.1.4-alpha.19",
            installed = instalada))
        assertFalse(UpstreamNotice.shouldShow("v2.1.4-alpha.18", seen = null,
            installed = instalada, later = "v2.1.4-alpha.18"))
        // Una posterior a la vista sí avisa.
        assertTrue(UpstreamNotice.shouldShow("v2.1.4-alpha.19", seen = "v2.1.4-alpha.18",
            installed = instalada, later = "v2.1.4-alpha.18"))
        assertFalse(UpstreamNotice.shouldShow("", seen = null, installed = instalada))
    }
}
