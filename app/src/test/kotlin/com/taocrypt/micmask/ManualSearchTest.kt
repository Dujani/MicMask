package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.ManualSearch
import com.taocrypt.micmask.ui2.Md
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 51 frente C: buscador del manual en español. */
class ManualSearchTest {
    private val md = """
        # Manual de uso de MicMask

        ## Descargas: voces y modelos

        Varias descargas a la vez con progreso 0-100.

        ## Nube: Casa o Rentado

        Sin servidor se dice sin servidor.

        ## Privacidad

        Las grabaciones no se suben; la actualización solo si aceptas.
    """.trimIndent()

    @Test fun normalizeIgnoraAcentosYMayusculas() {
        assertEquals("actualizacion nube", ManualSearch.normalize("ACTUALIZACIÓN Nube"))
        assertEquals("seed-vc", ManualSearch.normalize("Seed-VC"))
    }

    @Test fun buscarEncuentraSeccionPorTituloYCuerpo() {
        val blocks = Md.parse(md)
        val nube = ManualSearch.filter(blocks, "nube")
        assertTrue(nube.any { it is Md.Block.Heading && it.text.contains("Nube") })
        assertTrue(nube.none { it is Md.Block.Heading && it.text.contains("Descargas") })
        // Sin acento en la búsqueda, con acento en el texto.
        val act = ManualSearch.filter(blocks, "actualizacion")
        assertTrue(act.isNotEmpty())
    }

    @Test fun consultaVaciaDevuelveTodoYSinResultadosDevuelveVacio() {
        val blocks = Md.parse(md)
        assertEquals(blocks.size, ManualSearch.filter(blocks, "  ").size)
        assertTrue(ManualSearch.filter(blocks, "inexistente-xyz").isEmpty())
    }

    @Test fun variasPalabrasExigenTodas() {
        val blocks = Md.parse(md)
        assertTrue(ManualSearch.filter(blocks, "nube rentado").isNotEmpty())
        assertTrue(ManualSearch.filter(blocks, "nube descargas").isEmpty())
    }
}
