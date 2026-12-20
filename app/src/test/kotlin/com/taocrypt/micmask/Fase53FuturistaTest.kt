package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.DesignPalettes
import com.taocrypt.micmask.ui2.FUTURISTIC_DESIGN_INDEX
import com.taocrypt.micmask.ui2.FUTURISTIC_DESIGN_NUMBER
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 53: Apariencia con Diseños (30) y Futurista (162) distintos. */
class Fase53FuturistaTest {
    @Test fun futuristaIndice31Numero162() {
        assertEquals(32, DesignPalettes.size)
        assertEquals(31, FUTURISTIC_DESIGN_INDEX)
        assertEquals(162, FUTURISTIC_DESIGN_NUMBER)
        assertEquals(162, DesignPalettes[FUTURISTIC_DESIGN_INDEX].number)
        assertEquals((1..30).toList(), DesignPalettes.drop(1).take(30).map { it.number })
        assertTrue(DesignPalettes[FUTURISTIC_DESIGN_INDEX].glowAlpha >= 0.55f)
    }
}
