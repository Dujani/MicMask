package com.taocrypt.micmask

import com.taocrypt.micmask.repo.RepoGate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Corrección Dujani 2026-12-16: Descargar descarga automáticamente; solo sin repositorio se bloquea. */
class UiFixDownloadTest {
    @Test fun sinRepositorioBloquea() {
        assertEquals(RepoGate.State.NONE, RepoGate.check(emptyList()))
        assertTrue(RepoGate.blocks(RepoGate.State.NONE, acked = true))
    }
    @Test fun noOficialConToqueDescarga() {
        assertEquals(RepoGate.State.NO_OFFICIAL, RepoGate.check(listOf("https://example.com/models.json")))
        // El toque en Descargar marca acked y ya no bloquea: la descarga empieza sola.
        assertFalse(RepoGate.blocks(RepoGate.State.NO_OFFICIAL, acked = true))
    }
    @Test fun oficialDescarga() {
        assertEquals(RepoGate.State.OK, RepoGate.check(listOf("https://github.com/Taocrypt/MicMask")))
        assertFalse(RepoGate.blocks(RepoGate.State.OK, acked = false))
    }
}
