package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignPalettes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 55: botón OTROS único y Futurista retirado de Apariencia. */
class Fase55OtrosTest {
    @Test fun sinTemaFuturista162() {
        assertEquals(31, DesignPalettes.size)
        assertEquals((0..30).toList(), DesignPalettes.map { it.number })
        assertTrue(DesignPalettes.none { it.number == 162 })
    }
}
