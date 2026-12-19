package com.taocrypt.micmask

import com.taocrypt.micmask.repo.ResumableDownload
import com.taocrypt.micmask.update.Updater
import com.taocrypt.micmask.voicedl.formatVoiceSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * No. 50 frente A: formateadores/helpers fusionados conservan el texto
 * exacto de cada copia anterior (bytes, JSON, porcentaje, tiempo,
 * percentil). Sin JDK en el entorno del frente: se ejecutan al integrar.
 */
class Fase50aFormateadoresTest {

    @Test fun bytesCeilKbOrMb() {
        // BeaconUi.fmtSize / BackupUi.sizeText
        assertEquals("0 KB", SizeFmt.ceilKbOrMb(0))
        assertEquals("1 KB", SizeFmt.ceilKbOrMb(1))
        assertEquals("1 KB", SizeFmt.ceilKbOrMb(1024))
        assertEquals("2 KB", SizeFmt.ceilKbOrMb(1025))
        assertEquals("1024 KB", SizeFmt.ceilKbOrMb(1048575))
        assertEquals("1.0 MB", SizeFmt.ceilKbOrMb(1048576))
        assertEquals("2.5 MB", SizeFmt.ceilKbOrMb(2621440))
    }

    @Test fun bytesBinary() {
        // ImporterPage.fmt
        assertEquals("0 B", SizeFmt.binary(0))
        assertEquals("1023 B", SizeFmt.binary(1023))
        assertEquals("1.0 KiB", SizeFmt.binary(1024))
        assertEquals("1.5 KiB", SizeFmt.binary(1536))
        assertEquals("1.0 MiB", SizeFmt.binary(1L shl 20))
        assertEquals("1.00 GiB", SizeFmt.binary(1L shl 30))
        assertEquals("2.50 GiB", SizeFmt.binary(5L shl 29))
    }

    @Test fun mbYSpeedConYSinEspacio() {
        // UpdateUi.mb/speed (espacio) y Updater.fmtMb/fmtSpeed (compacto US)
        assertEquals("0.0 MB", SizeFmt.mb(0))
        assertEquals("1.0 MB", SizeFmt.mb(1048576))
        assertEquals("0.0MB", SizeFmt.mbCompact(0))
        assertEquals("1.0MB", SizeFmt.mbCompact(1048576))
        assertEquals("0 KB/s", SizeFmt.speed(0.0))
        assertEquals("512 KB/s", SizeFmt.speed(524288.0))
        assertEquals("1.0 MB/s", SizeFmt.speed(1048576.0))
        assertEquals("0KB/s", SizeFmt.speedCompact(0.0))
        assertEquals("512KB/s", SizeFmt.speedCompact(524288.0))
        assertEquals("1.0MB/s", SizeFmt.speedCompact(1048576.0))
    }

    @Test fun bytesDecimalAproximado() {
        // VoiceDownload.formatVoiceSize
        assertNull(SizeFmt.decimalMbOrGb(null, exact = true))
        assertNull(SizeFmt.decimalMbOrGb(0, exact = true))
        assertNull(formatVoiceSize(-5, exact = false))
        assertEquals("0.5 MB", SizeFmt.decimalMbOrGb(500_000, exact = true))
        assertEquals("≈ 0.5 MB", formatVoiceSize(500_000, exact = false))
        assertEquals("999.9 MB", SizeFmt.decimalMbOrGb(999_900_000, exact = true))
        assertEquals("1.00 GB", SizeFmt.decimalMbOrGb(1_000_000_000, exact = true))
        assertEquals("≈ 2.50 GB", formatVoiceSize(2_500_000_000, exact = false))
    }

    @Test fun jsonQuoteYEscape() {
        // VoiceCfg.str / VoiceDownloadQueue.str
        assertEquals("\"\"", JsonText.quote(""))
        assertEquals("\"a\\\"b\\\\c\\nd\\re\\tf\"", JsonText.quote("a\"b\\c\nd\re\tf"))
        assertEquals("\"\\u0001\\u001f\"", JsonText.quote("\u0001\u001f"))
        // Sin escapeLineSeparators, U+2028/U+2029 van tal cual; BackupCodec los escapa
        assertEquals("\"\u2028\u2029\"", JsonText.quote("\u2028\u2029"))
        assertEquals("\"\\u2028\\u2029\"", JsonText.quote("\u2028\u2029", escapeLineSeparators = true))
        val sb = StringBuilder("x=")
        JsonText.appendQuoted(sb, "ñ", escapeLineSeparators = true)
        assertEquals("x=\"ñ\"", sb.toString())
        // VoiceAnalysis.esc (con tab) y Personalization.esc (sin tab)
        assertEquals("a\\\"b\\\\c\\nd\\re\\tf", JsonText.escape("a\"b\\c\nd\re\tf"))
        assertEquals("a\\\"b\\\\c\\nd\\re\tf", JsonText.escape("a\"b\\c\nd\re\tf", escapeTab = false))
    }

    @Test fun porcentajeUnico() {
        assertEquals(0, Percent.of(0, 0))
        assertEquals(0, Percent.of(50, -1))
        assertEquals(0, Percent.of(-10, 100))
        assertEquals(33, Percent.of(1, 3))
        assertEquals(100, Percent.of(150, 100))
        assertEquals(40, Percent.of(50, 100, scale = 80))
        // Los tres llamantes conservan su semántica
        assertEquals(Percent.of(1, 3), ResumableDownload.percent(1, 3))
        assertEquals(Percent.of(1, 3), Updater.percent(1, 3))
        assertEquals(7, ZipImport.percent(10, 0, previous = 7))
        assertEquals(40, ZipImport.percent(50, 100, previous = 0))
        assertEquals(60, ZipImport.percent(50, 100, previous = 60)) // monótono
        assertEquals(80, ZipImport.percent(200, 100, previous = 0))
    }

    @Test fun tiempoMmSs() {
        assertEquals("00:00", TimeFmt.mmSsPadded(0))
        assertEquals("01:05", TimeFmt.mmSsPadded(65))
        assertEquals("61:01", TimeFmt.mmSsPadded(3661))
        // VoiceSamplesUi.fmtTime: redondea ms y no rellena minutos
        assertEquals("0:00", TimeFmt.mSsRoundedMs(0))
        assertEquals("0:00", TimeFmt.mSsRoundedMs(-100))
        assertEquals("0:01", TimeFmt.mSsRoundedMs(500))
        assertEquals("1:05", TimeFmt.mSsRoundedMs(65_499))
        assertEquals("1:06", TimeFmt.mSsRoundedMs(65_500))
    }

    @Test fun percentilUnico() {
        assertEquals(0L, Percentile.nearestRank(emptyList(), 0.95))
        assertEquals(-1L, Percentile.nearestRank(emptyList(), 0.95, emptyValue = -1L))
        val v = listOf(40L, 10L, 30L, 20L)
        assertEquals(20L, Percentile.nearestRank(v, 0.50))
        assertEquals(40L, Percentile.nearestRank(v, 0.95))
        assertEquals(10L, Percentile.nearestRank(v, 0.0))
        assertEquals(Percentile.nearestRank(v, 0.95), RvcReplayClock.percentile(v, 0.95))
        assertEquals(0L, RvcReplayClock.percentile(emptyList(), 0.95))
        val f = listOf(0.1f, 0.2f, 0.3f, 0.4f)
        assertEquals(0.1f, Percentile.permilleSorted(f, 100))
        assertEquals(0.2f, Percentile.permilleSorted(f, 500))
        assertEquals(Percentile.permilleSorted(f, 500), VpSuggest.percentile(f, 500))
    }
}
