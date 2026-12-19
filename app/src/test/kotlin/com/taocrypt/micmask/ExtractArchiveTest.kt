package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.PI
import kotlin.math.sin

/** No. 49: Extraer voz desde audio/vídeo/archivo comprimido (motor seguro). */
class ExtractArchiveTest {

    private fun wavBytes(seconds: Double, voiced: Boolean, sr: Int = 16000): ByteArray {
        val n = (seconds * sr).toInt()
        val pcm = ByteArray(n * 2)
        for (i in 0 until n) {
            val v = if (voiced) (sin(2 * PI * 220.0 * i / sr) * 0.5 * 32767).toInt() else 0
            pcm[i * 2] = (v and 0xff).toByte(); pcm[i * 2 + 1] = ((v shr 8) and 0xff).toByte()
        }
        return AudioIo.wavHeader(sr, pcm.size) + pcm
    }

    private fun zipOf(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            for ((name, data) in entries) {
                z.putNextEntry(ZipEntry(name)); z.write(data); z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun tarOf(entries: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        for ((name, data) in entries) {
            val h = ByteArray(512)
            fun put(off: Int, s: String) { s.toByteArray().copyInto(h, off) }
            put(0, name)
            put(100, "0000644\u0000")
            put(124, "%011o\u0000".format(data.size))
            put(136, "%011o\u0000".format(0))
            h[156] = '0'.code.toByte()
            put(257, "ustar\u0000")
            put(263, "00")
            for (i in 148 until 156) h[i] = ' '.code.toByte()
            val sum = h.sumOf { it.toInt() and 0xff }
            put(148, "%06o\u0000 ".format(sum))
            out.write(h); out.write(data)
            val pad = (512 - data.size % 512) % 512
            out.write(ByteArray(pad))
        }
        out.write(ByteArray(1024))
        return out.toByteArray()
    }

    private fun extract(bytes: ByteArray, name: String): Pair<ExtractArchive.Inventory, File> {
        val staging = Files.createTempDirectory("ea").toFile()
        val kind = ExtractArchive.detect(name, bytes.copyOf(minOf(512, bytes.size)))
        val inv = ExtractArchive.extract(bytes.inputStream(), kind, name, staging)
        return inv to staging
    }

    @Test fun detectaFormatosPorFirma() {
        assertEquals(ExtractArchive.Kind.ZIP, ExtractArchive.detect("a.zip", zipOf(listOf("x.wav" to wavBytes(0.1, true)))))
        assertEquals(ExtractArchive.Kind.TAR, ExtractArchive.detect("a.tar", tarOf(listOf("x.wav" to wavBytes(0.1, true)))))
        assertEquals(ExtractArchive.Kind.SEVEN_ZIP, ExtractArchive.detect("a.7z",
            byteArrayOf(0x37, 0x7A, 0xBC.toByte(), 0xAF.toByte(), 0x27, 0x1C, 0, 0)))
        assertEquals(ExtractArchive.Kind.RAR, ExtractArchive.detect("a.rar",
            byteArrayOf(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07, 0x01, 0)))
        assertEquals(ExtractArchive.Kind.NOT_ARCHIVE, ExtractArchive.detect("voz.wav", wavBytes(0.1, true)))
    }

    /** Dataset sintético: 61 WAV (40 con voz, 21 en silencio) en un ZIP. */
    @Test fun dataset61WavInventarioYTramos() {
        val entries = (1..61).map { i ->
            "voz/%02d.wav".format(i) to wavBytes(2.0, voiced = i <= 40)
        }
        val (inv, staging) = extract(zipOf(entries), "dataset.zip")
        try {
            assertEquals(ExtractArchive.Verdict.AUDIOS, inv.verdict)
            assertEquals(61, inv.audios); assertEquals(0, inv.videos)
            assertEquals(0, inv.models); assertEquals(0, inv.others)
            assertEquals(61, inv.media.size)
            assertTrue(inv.files.all { it.file.isFile && it.size == it.file.length() })
            // Tramos: los 40 con voz puntúan, los 21 en silencio quedan fuera.
            val sr = 16000
            val choices = (1..61).map { i ->
                val samples = FloatArray(2 * sr) { j ->
                    if (i <= 40) (sin(2 * PI * 220.0 * j / sr) * 0.5).toFloat() else 0f
                }
                ExtractArchive.bestSegmentOf("%02d.wav".format(i), samples)
            }
            val ranked = ExtractArchive.rankSegments(choices)
            assertEquals(40, ranked.size)
            assertTrue(ranked.all { it.voicedMs >= 1900 })
            assertTrue(ranked.sumOf { it.voicedMs } >= 3000)
        } finally { staging.deleteRecursively() }
    }

    @Test fun tarYTarGzYGzSimple() {
        val tar = tarOf(listOf("a.wav" to wavBytes(1.0, true), "b.mp4" to ByteArray(100), "notas.txt" to "hola".toByteArray()))
        val (invTar, st1) = extract(tar, "voces.tar")
        try {
            assertEquals(ExtractArchive.Verdict.MIXED_MEDIA, invTar.verdict)
            assertEquals(1, invTar.audios); assertEquals(1, invTar.videos); assertEquals(1, invTar.others)
        } finally { st1.deleteRecursively() }

        val gzOut = ByteArrayOutputStream()
        GZIPOutputStream(gzOut).use { it.write(tar) }
        val (invTgz, st2) = extract(gzOut.toByteArray(), "voces.tar.gz")
        try {
            assertEquals(ExtractArchive.Verdict.MIXED_MEDIA, invTgz.verdict)
            assertEquals(2, invTgz.media.size)
        } finally { st2.deleteRecursively() }

        val oneOut = ByteArrayOutputStream()
        GZIPOutputStream(oneOut).use { it.write(wavBytes(1.0, true)) }
        val (invGz, st3) = extract(oneOut.toByteArray(), "voz.wav.gz")
        try {
            assertEquals(ExtractArchive.Verdict.AUDIOS, invGz.verdict)
            assertEquals("voz.wav", invGz.media.single().base)
        } finally { st3.deleteRecursively() }
    }

    @Test fun mixtoModeloYAudiosYSinVoz() {
        val mixed = zipOf(listOf(
            "voz.pth" to ByteArray(64), "voz.index" to ByteArray(64),
            "a.wav" to wavBytes(1.0, true), "b.wav" to wavBytes(1.0, true),
        ))
        val (inv, st1) = extract(mixed, "mixto.zip")
        try {
            assertEquals(ExtractArchive.Verdict.MIXED_MODEL_MEDIA, inv.verdict)
            assertEquals(2, inv.models); assertEquals(2, inv.audios)
            assertEquals(2, inv.modelFiles.size)
        } finally { st1.deleteRecursively() }

        val (inv2, st2) = extract(zipOf(listOf("leeme.txt" to "sin voz".toByteArray())), "nada.zip")
        try {
            assertEquals(ExtractArchive.Verdict.NO_VOICE, inv2.verdict)
            assertEquals(1, inv2.others)
        } finally { st2.deleteRecursively() }
    }

    @Test fun zipSlipYLímitesRechazan() {
        val staging = Files.createTempDirectory("ea").toFile()
        try {
            val evil = zipOf(listOf("../evil.wav" to wavBytes(0.1, true)))
            try {
                ExtractArchive.extract(evil.inputStream(), ExtractArchive.Kind.ZIP, "evil.zip", staging)
                fail("debió rechazar zip-slip")
            } catch (e: ExtractArchive.UnsafeException) { /* esperado */ }
            assertTrue(staging.listFiles().isNullOrEmpty())

            val evilTar = tarOf(listOf("../../evil.wav" to wavBytes(0.1, true)))
            try {
                ExtractArchive.extract(evilTar.inputStream(), ExtractArchive.Kind.TAR, "evil.tar", staging)
                fail("debió rechazar tar-slip")
            } catch (e: ExtractArchive.UnsafeException) { /* esperado */ }

            val big = zipOf(listOf("a.wav" to ByteArray(100_000)))
            try {
                ExtractArchive.extract(big.inputStream(), ExtractArchive.Kind.ZIP, "big.zip", staging,
                    maxTotalBytes = 10_000)
                fail("debió cortar por límite total")
            } catch (e: ZipImport.LimitException) { /* esperado */ }
        } finally { staging.deleteRecursively() }
    }

    @Test fun progresoRealCuentaBytes() {
        val bytes = zipOf((1..5).map { "a$it.wav" to wavBytes(0.5, true) })
        val staging = Files.createTempDirectory("ea").toFile()
        try {
            var lastEntries = 0; var lastBytes = 0L
            val inv = ExtractArchive.extract(bytes.inputStream(), ExtractArchive.Kind.ZIP, "x.zip", staging) { e, b ->
                lastEntries = e; lastBytes = b
            }
            assertEquals(5, lastEntries)
            assertEquals(inv.totalBytes, lastBytes)
            assertTrue(lastBytes > 0)
        } finally { staging.deleteRecursively() }
    }
}
