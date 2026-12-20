package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignMaterial
import com.taocrypt.micmask.ui2.DesignPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 52: 30 diseños futuristas realistas, mismos nombres 01-30. */
class Fase52DisenosFuturistasTest {
    @Test fun treintaFuturistasCristalConRelieve() {
        val d = DesignPalettes.drop(1).take(30)
        assertEquals(30, d.size)
        assertEquals((1..30).toList(), d.map { it.number })
        assertTrue(d.all { it.material == DesignMaterial.NEON_GLASS })
        assertTrue(d.all { it.glowAlpha >= 0.5f })
        assertTrue(d.all { it.structure.gradient })
        assertTrue(d.all { !it.light })
        assertEquals(30, d.map { it.primary }.toSet().size)
    }
}
