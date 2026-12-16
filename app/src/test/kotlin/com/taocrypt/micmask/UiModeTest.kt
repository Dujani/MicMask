package com.taocrypt.micmask

import com.taocrypt.micmask.ui2.UiMode
import com.taocrypt.micmask.ui2.UiModeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UiModeTest {
    @Test fun defaultIsNormal() {
        assertEquals(UiMode.NORMAL, UiModeLogic.fromStored(null))
        assertEquals(UiMode.NORMAL, UiModeLogic.fromStored(false))
        assertEquals(UiMode.ADVANCED, UiModeLogic.fromStored(true))
    }

    @Test fun toggleAndPersist() {
        assertEquals(UiMode.ADVANCED, UiModeLogic.toggle(UiMode.NORMAL))
        assertEquals(UiMode.NORMAL, UiModeLogic.toggle(UiMode.ADVANCED))
        assertTrue(UiModeLogic.toStored(UiMode.ADVANCED))
        assertFalse(UiModeLogic.toStored(UiMode.NORMAL))
        // Ida y vuelta por prefs sin perder el modo
        for (m in UiMode.values()) assertEquals(m, UiModeLogic.fromStored(UiModeLogic.toStored(m)))
    }

    @Test fun onlyLocalEnvironmentEnabled() {
        assertTrue(UiModeLogic.environmentEnabled(0))
        assertFalse(UiModeLogic.environmentEnabled(1))
        assertFalse(UiModeLogic.environmentEnabled(2))
        assertFalse(UiModeLogic.environmentEnabled(3))
    }
}
