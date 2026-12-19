package com.taocrypt.micmask

import java.io.File
import java.security.MessageDigest

/**
 * No. 49 (B18): único SHA-256 de archivo y único hex minúscula de la app.
 * Antes había siete copias idénticas de sha256(File) (MeanVc2Store, QnnPack,
 * AnalysisModels, BackupPlus, BaseModels, ModelRepo, VoicePreview) y el
 * formato "%02x" repetido en cada verificación: si una divergía (mayúsculas,
 * búfer, truncado), esa vía aceptaba o rechazaba archivos distinto que el
 * resto. Semántica conservada: hex minúscula de 64 caracteres, lectura en
 * flujo sin cargar el archivo entero.
 */
object FileHash {
    private val HEX = "0123456789abcdef".toCharArray()

    /** Hex minúscula, dos dígitos por byte (igual que "%02x" sobre Byte). */
    fun hex(bytes: ByteArray): String {
        val out = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xff
            out[i * 2] = HEX[v ushr 4]
            out[i * 2 + 1] = HEX[v and 0x0f]
        }
        return String(out)
    }

    fun sha256(f: File): String {
        val md = MessageDigest.getInstance("SHA-256")
        f.inputStream().buffered(1 shl 16).use { ins ->
            val b = ByteArray(1 shl 16)
            while (true) { val n = ins.read(b); if (n < 0) break; md.update(b, 0, n) }
        }
        return hex(md.digest())
    }
}
