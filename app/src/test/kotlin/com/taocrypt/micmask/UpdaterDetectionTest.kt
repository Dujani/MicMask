package com.taocrypt.micmask

import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * No. 28, corrección de detección de actualización.
 *
 * Causa raíz medida contra la release real: todas las releases del fork son
 * pre-releases, `releases/latest` y el feed `update-feed/beta.json`
 * responden 404, y la única vía era la API sin autenticar (60/h por IP),
 * que con abrir + cada 3 min + primer plano se agota (403) y la detección
 * fallaba en silencio sin diálogo. Ahora la vía principal es el Atom de
 * releases (incluye pre-releases, sin cuota) + el update.json real de la
 * etiqueta más nueva. El fragmento Atom de abajo es de la respuesta real
 * del 2026-12-17 (es.27 publicada sobre es.26), no un ejemplo inventado.
 */
class UpdaterDetectionTest {

    private val atomReal = """
        <?xml version="1.0" encoding="UTF-8"?>
        <feed xmlns="http://www.w3.org/2005/Atom" xml:lang="en-US">
          <id>tag:github.com,2008:https://github.com/Dujani/MicMask/releases</id>
          <link type="text/html" rel="alternate" href="https://github.com/Dujani/MicMask/releases"/>
          <entry>
            <id>tag:github.com,2008:Repository/1499870290/v2.1.4-alpha.13-es.27</id>
            <updated>2026-12-17T21:26:36Z</updated>
            <link rel="alternate" type="text/html" href="https://github.com/Dujani/MicMask/releases/tag/v2.1.4-alpha.13-es.27"/>
            <title>MicMask 2.1.4-alpha.13-es.27</title>
          </entry>
          <entry>
            <id>tag:github.com,2008:Repository/1499870290/v2.1.4-alpha.13-es.26</id>
            <updated>2026-12-17T21:02:40Z</updated>
            <link rel="alternate" type="text/html" href="https://github.com/Dujani/MicMask/releases/tag/v2.1.4-alpha.13-es.26"/>
            <title>MicMask 2.1.4-alpha.13-es.26</title>
          </entry>
        </feed>
    """.trimIndent()

    @Test fun atomRealEs27SobreEs26() {
        val tags = Updater.parseAtomTags(atomReal)
        assertEquals(listOf("v2.1.4-alpha.13-es.27", "v2.1.4-alpha.13-es.26"), tags)
        assertEquals("v2.1.4-alpha.13-es.27", Updater.bestTag(tags, beta = true))
        // La instalada es.26 debe ver es.27 como nueva; es.27 no se ve a sí misma.
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.27", "2.1.4-alpha.13-es.26"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.27", "2.1.4-alpha.13-es.27"))
        assertEquals(
            "https://github.com/Dujani/MicMask/releases/download/v2.1.4-alpha.13-es.27/update.json",
            Updater.updateJsonUrl("v2.1.4-alpha.13-es.27"))
        assertEquals("https://github.com/Dujani/MicMask/releases.atom", Updater.RELEASES_ATOM)
    }

    @Test fun canalEstableIgnoraPreReleases() {
        assertNull(Updater.bestTag(listOf("v2.1.4-alpha.13-es.27"), beta = false))
        assertEquals("v2.1.4", Updater.bestTag(
            listOf("v2.1.4-alpha.13-es.27", "v2.1.4"), beta = false))
        assertEquals("v2.1.4-alpha.13-es.28", Updater.bestTag(
            listOf("v2.1.4-alpha.13-es.27", "v2.1.4-alpha.13-es.28"), beta = true))
    }

    @Test fun dialogoAutomaticoMasTardeYSaltada() {
        val tag = "v2.1.4-alpha.13-es.27"
        assertTrue(Updater.shouldAutoShow(tag, skipped = "", dismissed = null))
        // «Más tarde» silencia esa versión en la sesión…
        assertFalse(Updater.shouldAutoShow(tag, skipped = "", dismissed = tag))
        // …pero una posterior sí sale aunque la anterior se pospusiera.
        assertTrue(Updater.shouldAutoShow(
            "v2.1.4-alpha.13-es.28", skipped = "", dismissed = tag))
        // Saltada por el usuario: no sale; forzada: sale aunque se pospusiera.
        assertFalse(Updater.shouldAutoShow(tag, skipped = tag, dismissed = null))
        assertTrue(Updater.shouldAutoShow(tag, skipped = "", dismissed = tag, forced = true))
        // Automática apagada: solo forzada.
        assertFalse(Updater.shouldAutoShow(tag, skipped = "", dismissed = null, auto = false))
        assertTrue(Updater.shouldAutoShow(
            tag, skipped = "", dismissed = null, auto = false, forced = true))
    }

    @Test fun intervalosAbrirPeriodicoPrimerPlano() {
        assertEquals(180_000L, Updater.PERIODIC_MS)      // cada 3 min con la app abierta
        assertEquals(30_000L, Updater.MIN_INTERVAL_MS)   // primer plano / cambio de pantalla
        assertTrue(Updater.shouldCheck(1_000L, 0L, Updater.MIN_INTERVAL_MS, auto = true, busy = false))
        assertFalse(Updater.shouldCheck(1_000L, 900L, Updater.MIN_INTERVAL_MS, auto = true, busy = false))
        assertTrue(Updater.shouldCheck(31_000L, 900L, Updater.MIN_INTERVAL_MS, auto = true, busy = false))
        assertFalse(Updater.shouldCheck(999_999L, 1L, Updater.PERIODIC_MS, auto = false, busy = false))
        assertFalse(Updater.shouldCheck(999_999L, 1L, Updater.PERIODIC_MS, auto = true, busy = true))
        // Tras un fallo se puede reintentar a los 30 s del inicio del intento.
        val last = Updater.lastCheckAfterFail(startedAt = 100_000L, failedAt = 108_000L)
        assertTrue(Updater.shouldCheck(130_000L, last, Updater.MIN_INTERVAL_MS, auto = true, busy = false))
        assertFalse(Updater.shouldCheck(120_000L, last, Updater.MIN_INTERVAL_MS, auto = true, busy = false))
    }

    @Test fun saltoDeNumerosSiempreLaMasReciente() {
        // 35 → 40 y 37 → 38: no se exige el número siguiente.
        assertTrue(Updater.isNewerRelease("v2.1.4-alpha.13-es.40", 245, "2.1.4-alpha.13-es.35", 240))
        assertTrue(Updater.isNewerRelease("v2.1.4-alpha.13-es.38", 243, "2.1.4-alpha.13-es.37", 242))
        assertFalse(Updater.isNewerRelease("v2.1.4-alpha.13-es.38", 243, "2.1.4-alpha.13-es.38", 243))
        assertFalse(Updater.isNewerRelease("v2.1.4-alpha.13-es.37", 242, "2.1.4-alpha.13-es.38", 243))
        // Sin versionCode en la release manda la etiqueta mayor, también con salto.
        assertTrue(Updater.isNewerRelease("v2.1.4-alpha.13-es.40", 0, "2.1.4-alpha.13-es.35", 240))
        // Atom desordenado: gana la mayor, no la primera ni la siguiente.
        assertEquals("v2.1.4-alpha.13-es.40", Updater.bestTag(listOf(
            "v2.1.4-alpha.13-es.36", "v2.1.4-alpha.13-es.40", "v2.1.4-alpha.13-es.38"), beta = true))
        // Diálogo una vez por versión mayor: posponer la 38 no silencia la 40.
        assertFalse(Updater.shouldAutoShow("v2.1.4-alpha.13-es.38", skipped = "", dismissed = "v2.1.4-alpha.13-es.38"))
        assertTrue(Updater.shouldAutoShow("v2.1.4-alpha.13-es.40", skipped = "", dismissed = "v2.1.4-alpha.13-es.38"))
    }

    @Test fun progresoDescarga0a100() {
        assertEquals(0, Updater.percent(0, 76_021_746))
        assertEquals(50, Updater.percent(38_010_873, 76_021_746))
        assertEquals(100, Updater.percent(76_021_746, 76_021_746))
        assertEquals(0, Updater.percent(10, 0))
    }
}
