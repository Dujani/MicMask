package com.taocrypt.micmask

import com.taocrypt.micmask.update.Updater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdaterLogicTest {
    @Test fun esVersionsCompare() {
        assertTrue(Updater.isNewer("v2.1.4-alpha.13-es.12", "2.1.4-alpha.13-es.11"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.11", "2.1.4-alpha.13-es.11"))
        assertFalse(Updater.isNewer("v2.1.4-alpha.13-es.10", "2.1.4-alpha.13-es.11"))
        assertTrue(Updater.isNewer("v2.1.5", "2.1.4-alpha.13-es.12"))
    }

    @Test fun percentZeroToHundred() {
        assertEquals(0, Updater.percent(0, 1000))
        assertEquals(50, Updater.percent(500, 1000))
        assertEquals(100, Updater.percent(1000, 1000))
        assertEquals(100, Updater.percent(2000, 1000))
        assertEquals(0, Updater.percent(10, 0))
    }
}
