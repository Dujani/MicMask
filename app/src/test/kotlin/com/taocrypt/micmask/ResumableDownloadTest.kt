package com.taocrypt.micmask

import com.taocrypt.micmask.repo.ResumableDownload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumableDownloadTest {

    @Test fun contentRangeParsing() {
        val cr = ResumableDownload.parseContentRange("bytes 100-199/1000")!!
        assertEquals(100L, cr.start); assertEquals(199L, cr.end); assertEquals(1000L, cr.total)
        assertNull(ResumableDownload.parseContentRange("bytes 100-199/*")!!.total)
        assertNull(ResumableDownload.parseContentRange(null))
        assertNull(ResumableDownload.parseContentRange("bytes */1000"))
        assertNull(ResumableDownload.parseContentRange("bytes 200-100/1000"))
        assertNull(ResumableDownload.parseContentRange("bytes 0-1000/1000"))
        assertNull(ResumableDownload.parseContentRange("garbage"))
    }

    @Test fun contentRangeValidation() {
        assertTrue(ResumableDownload.contentRangeOk("bytes 500-999/1000", 500, 1000))
        assertFalse(ResumableDownload.contentRangeOk("bytes 0-999/1000", 500, 1000))
        assertFalse(ResumableDownload.contentRangeOk("bytes 500-999/2000", 500, 1000))
        assertFalse(ResumableDownload.contentRangeOk(null, 500, 1000))
        // Parte sin total fijado: basta el inicio correcto.
        assertTrue(ResumableDownload.contentRangeOk("bytes 500-999/5000", 500, 0))
    }

    @Test fun resumePlan() {
        assertEquals(ResumableDownload.ResumePlan.FRESH, ResumableDownload.plan(0, 1000, true))
        assertEquals(ResumableDownload.ResumePlan.RESUME, ResumableDownload.plan(400, 1000, true))
        assertEquals(ResumableDownload.ResumePlan.COMPLETE, ResumableDownload.plan(1000, 1000, true))
        assertEquals(ResumableDownload.ResumePlan.DISCARD, ResumableDownload.plan(1200, 1000, true))
        assertEquals(ResumableDownload.ResumePlan.DISCARD, ResumableDownload.plan(400, 1000, false))
        assertEquals(ResumableDownload.ResumePlan.RESUME, ResumableDownload.plan(400, 0, true))
    }

    @Test fun backoffExponentialWithCap() {
        assertEquals(0L, ResumableDownload.backoffMs(0))
        assertEquals(1000L, ResumableDownload.backoffMs(1))
        assertEquals(2000L, ResumableDownload.backoffMs(2))
        assertEquals(4000L, ResumableDownload.backoffMs(3))
        assertEquals(8000L, ResumableDownload.backoffMs(4))
        assertEquals(16000L, ResumableDownload.backoffMs(5))
        assertTrue(ResumableDownload.backoffMs(20) <= 30_000L)
    }

    @Test fun percentAndRetryable() {
        assertEquals(37, ResumableDownload.percent(370, 1000))
        assertEquals(100, ResumableDownload.percent(2000, 1000))
        assertEquals(0, ResumableDownload.percent(10, 0))
        assertTrue(ResumableDownload.retryable(java.net.SocketTimeoutException("timeout")))
        assertTrue(ResumableDownload.retryable(java.io.IOException("HTTP 503")))
        assertTrue(ResumableDownload.retryable(java.io.IOException("HTTP 429")))
        assertFalse(ResumableDownload.retryable(java.io.IOException("HTTP 404")))
        assertFalse(ResumableDownload.retryable(java.io.IOException("sha256 不符")))
        assertFalse(ResumableDownload.retryable(InterruptedException()))
    }
}
