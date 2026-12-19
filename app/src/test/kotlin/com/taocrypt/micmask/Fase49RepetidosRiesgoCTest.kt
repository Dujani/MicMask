package com.taocrypt.micmask

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.file.Files

/**
 * No. 49 frente C: duplicados de riesgo B18/B12/B13/B25/B39 fusionados.
 * Cada test fija la semántica que tenían las copias antes de fusionar.
 */
class Fase49RepetidosRiesgoCTest {

    // B18: hex idéntico a "%02x" para los 256 valores de byte.
    @Test fun hexIgualQueFormato02x() {
        val all = ByteArray(256) { it.toByte() }
        assertEquals(all.joinToString("") { "%02x".format(it) }, FileHash.hex(all))
        assertEquals("", FileHash.hex(ByteArray(0)))
        assertEquals("00ff80", FileHash.hex(byteArrayOf(0, -1, -128)))
    }

    // B18: SHA-256 de archivo, vectores conocidos y archivo > búfer (64 KiB).
    @Test fun sha256ArchivoVectores() {
        val dir = Files.createTempDirectory("fh").toFile()
        try {
            val empty = File(dir, "empty").apply { writeBytes(ByteArray(0)) }
            assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                FileHash.sha256(empty),
            )
            val abc = File(dir, "abc").apply { writeText("abc") }
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                FileHash.sha256(abc),
            )
            val big = File(dir, "big").apply { writeBytes(ByteArray(200_000) { (it * 31).toByte() }) }
            val md = java.security.MessageDigest.getInstance("SHA-256")
            assertEquals(FileHash.hex(md.digest(big.readBytes())), FileHash.sha256(big))
            // Las fachadas públicas conservadas delegan en el mismo cálculo.
            assertEquals(FileHash.sha256(abc), QnnPack.sha256(abc))
        } finally { dir.deleteRecursively() }
    }

    // B12: cabecera WAV PCM16 mono exacta (44 bytes) a 16 kHz y 48 kHz.
    @Test fun wavHeaderExacta() {
        fun expected(sr: Int, dataLen: Int): ByteArray {
            val b = ByteArrayOutputStream()
            fun u32(v: Int) { for (s in 0..24 step 8) b.write((v shr s) and 0xFF) }
            fun u16(v: Int) { b.write(v and 0xFF); b.write((v shr 8) and 0xFF) }
            b.write("RIFF".toByteArray()); u32(36 + dataLen)
            b.write("WAVEfmt ".toByteArray()); u32(16); u16(1); u16(1)
            u32(sr); u32(sr * 2); u16(2); u16(16)
            b.write("data".toByteArray()); u32(dataLen)
            return b.toByteArray()
        }
        assertArrayEquals(expected(16000, 32000), AudioIo.wavHeader(16000, 32000))
        assertArrayEquals(expected(48000, 0), AudioIo.wavHeader(48000, 0))
        assertEquals(44, AudioIo.wavHeader(22050, 2).size)
    }

    // B13: coseno medio por frames; filas y plano dan lo mismo.
    @Test fun cosineMeanFramed() {
        val a = floatArrayOf(1f, 0f, 0f, 1f)
        assertEquals(1.0, Cosine.meanFramed(a, a, 2, 2), 1e-12)
        assertEquals(0.0, Cosine.meanFramed(a, floatArrayOf(0f, 1f, 1f, 0f), 2, 2), 1e-12)
        assertEquals(0.0, Cosine.meanFramed(FloatArray(4), a, 2, 2), 1e-12)
        assertEquals(0.0, Cosine.meanFramed(a, a, 2, 0), 1e-12)
        val rows = arrayOf(floatArrayOf(1f, 0f), floatArrayOf(0f, 1f))
        assertEquals(
            Cosine.meanFramed(a, a, 2, 2),
            Cosine.meanFramedRows(a, rows, 2, 2), 1e-12,
        )
    }

    // B25: varint ida y vuelta, variante acotada y campos protobuf.
    @Test fun protoWireVarintYCampos() {
        for (v in longArrayOf(0, 1, 127, 128, 300, 1L shl 35, Long.MAX_VALUE, -1L)) {
            val o = ByteArrayOutputStream(); ProtoWire.writeVarint(o, v)
            val bytes = o.toByteArray()
            val (got, next) = ProtoWire.varint({ bytes[it] }, 0)
            assertEquals(v, got); assertEquals(bytes.size, next)
        }
        // Acotada: truncado y desplazamiento > 63 devuelven null (ModelCheck).
        val trunc = byteArrayOf(0x80.toByte())
        assertNull(ProtoWire.varintOrNull({ trunc[it] }, 0, trunc.size))
        val largo = ByteArray(11) { 0x80.toByte() }
        assertNull(ProtoWire.varintOrNull({ largo[it] }, 0, largo.size))
        assertEquals(300L to 2, ProtoWire.varintOrNull({ byteArrayOf(0xAC.toByte(), 0x02)[it] }, 0, 2))

        // Mensaje: campo 1 varint=150, campo 2 bytes="hi", campo 3 fixed32.
        val o = ByteArrayOutputStream()
        ProtoWire.writeVarint(o, (1 shl 3 or 0).toLong()); ProtoWire.writeVarint(o, 150)
        ProtoWire.writeVarint(o, (2 shl 3 or 2).toLong()); ProtoWire.writeVarint(o, 2); o.write("hi".toByteArray())
        ProtoWire.writeVarint(o, (3 shl 3 or 5).toLong()); o.write(byteArrayOf(1, 2, 3, 4))
        val msg = o.toByteArray()
        val fields = ProtoWire.fields({ msg[it] }, 0, msg.size) { w -> throw IllegalStateException("wire $w") }
        assertEquals(3, fields.size)
        assertEquals(1, fields[0].num); assertEquals(0, fields[0].wire)
        assertEquals(2, fields[1].num); assertEquals(2, fields[1].wire)
        assertEquals("hi", String(msg, fields[1].vStart, fields[1].vEnd - fields[1].vStart, Charsets.UTF_8))
        assertEquals(3, fields[2].num); assertEquals(5, fields[2].wire)
        assertEquals(msg.size, fields[2].end)
        // Wire inválido: lanza el error del llamante, no uno genérico.
        try {
            ProtoWire.fields({ byteArrayOf((1 shl 3 or 6).toByte())[it] }, 0, 1) { w ->
                throw IllegalStateException("wire $w")
            }
            fail("debió lanzar")
        } catch (e: IllegalStateException) {
            assertEquals("wire 6", e.message)
        }
    }

    // B39: guarda canónica anti zip-slip.
    @Test fun pathGuardDentro() {
        val dir = Files.createTempDirectory("pg").toFile()
        try {
            val base = File(dir, "base").apply { mkdirs() }
            assertTrue(PathGuard.inside(base, File(base, "a.txt")))
            assertTrue(PathGuard.inside(base, File(base, "sub/b.txt")))
            assertFalse(PathGuard.inside(base, base))
            assertFalse(PathGuard.inside(base, File(base, "../fuera.txt")))
            assertFalse(PathGuard.inside(base, File(dir, "base2/a.txt")))
            assertFalse(PathGuard.inside(base, File("/etc/passwd")))
        } finally { dir.deleteRecursively() }
    }

    // Sin copias: un solo formato hex y un solo escritor RIFF en main.
    @Test fun sinCopiasRestantes() {
        var root = File(System.getProperty("user.dir") ?: ".")
        var hops = 0
        while (!File(root, "app/src/main").isDirectory && hops < 4) {
            root = root.parentFile ?: break; hops++
        }
        val main = File(root, "app/src/main/kotlin/com/taocrypt/micmask")
        assertTrue(main.isDirectory)
        val kt = main.walkTopDown().filter { it.extension == "kt" }.toList()
        val hexCopies = kt.filter { it.name != "FileHash.kt" && it.readText().contains("\"%02x\"") }
        assertEquals(emptyList<String>(), hexCopies.map { it.name })
        val riffWriters = kt.filter { it.readText().contains("\"RIFF\".toByteArray") }
        assertEquals(listOf("AudioIo.kt"), riffWriters.map { it.name })
    }
}
