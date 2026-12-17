package com.taocrypt.micmask

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/** Fase 21: backend GPU opcional de QNN (libQnnGpu.so del mismo AAR oficial, con hash fijado). */
class QnnPackGpuTest {
    @Test fun gpuFileAndHashPinned() {
        assertEquals("libQnnGpu.so", QnnPack.GPU_FILE)
        assertEquals(
            "b6f5526f9d110c17342dd20be495cdd887e1761aa3ea0bf2e5479f76744d76f2",
            QnnPack.gpuSha256(),
        )
        assertEquals(1992538L, QnnPack.GPU_ZSIZE)
        assertEquals(6366528L, QnnPack.GPU_USIZE)
    }

    @Test fun filesAndBytesWithAndWithoutGpu() {
        val base = QnnPack.files("V81")
        assertFalse(QnnPack.GPU_FILE in base)
        assertTrue(QnnPack.GPU_FILE in QnnPack.files("V81", includeGpu = true))
        assertEquals(base.size + 1, QnnPack.files("V81", includeGpu = true).size)
        assertEquals(QnnPack.GPU_ZSIZE, QnnPack.downloadBytes("V81", includeGpu = true) - QnnPack.downloadBytes("V81"))
    }

    @Test fun gpuInstalledNeedsExactSize() {
        val dir = Files.createTempDirectory("qnngpu").toFile()
        assertFalse(QnnPack.gpuInstalled(dir))
        val f = File(dir, QnnPack.GPU_FILE)
        f.writeBytes(ByteArray(16))
        assertFalse(QnnPack.gpuInstalled(dir))
        java.io.RandomAccessFile(f, "rw").use { it.setLength(QnnPack.GPU_USIZE) }
        assertTrue(QnnPack.gpuInstalled(dir))
        dir.deleteRecursively()
    }
}
