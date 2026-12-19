package com.taocrypt.micmask

import java.io.FilterInputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * Guardia de importación de ZIP de modelos (fork en español). Puro JVM, sin Android, para poder probarlo.
 *
 * - Zip-slip: una entrada con ruta absoluta o segmentos `..` se marca insegura y el ZIP entero se rechaza
 *   antes de guardar nada. Nunca se escribe usando la ruta de la entrada: solo el nombre base validado.
 * - Límites: número de entradas, tamaño por entrada y tamaño total descomprimido (contra zip-bombs).
 * - Nada de lo que trae el ZIP se ejecuta: solo se extraen archivos de modelo conocidos.
 */
object ZipImport {

    const val MAX_ENTRIES = 1024
    const val MAX_ENTRY_BYTES = 2L * 1024 * 1024 * 1024   // 2 GiB por archivo
    const val MAX_TOTAL_BYTES = 4L * 1024 * 1024 * 1024   // 4 GiB en total

    class LimitException(msg: String) : Exception(msg)
    class CorruptException(msg: String) : Exception(msg)

    data class EntryInfo(val name: String, val base: String, val size: Long)
    data class Inspection(val entries: List<EntryInfo>, val unsafe: List<String>)

    /** ¿Empieza como un ZIP? PK\x03\x04 (normal), PK\x05\x06 (vacío) o PK\x07\x08 (multivolumen). */
    fun looksLikeZip(head: ByteArray): Boolean =
        head.size >= 4 && head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte() &&
            ((head[2].toInt() == 3 && head[3].toInt() == 4) ||
                (head[2].toInt() == 5 && head[3].toInt() == 6) ||
                (head[2].toInt() == 7 && head[3].toInt() == 8))

    /**
     * Nombre base seguro de una entrada, o null si la ruta es insegura (absoluta, con `..`,
     * con unidad de Windows o vacía). Las carpetas normales dentro del ZIP sí se aceptan:
     * `voz/modelo.pth` → `modelo.pth`.
     */
    fun safeBaseName(entryName: String): String? {
        val n = entryName.replace('\\', '/').trim()
        if (n.isEmpty() || n.startsWith("/") || Regex("^[A-Za-z]:").containsMatchIn(n)) return null
        val parts = n.split('/').filter { it.isNotEmpty() && it != "." }
        if (parts.isEmpty() || parts.any { it == ".." }) return null
        val base = parts.last()
        return base.takeIf { it.isNotBlank() && it != ".." }
    }

    enum class Kind { MANIFEST, PTH, INDEX, ONNX, OTHER }

    private val AUDIO_EXT = setOf("wav", "mp3", "flac", "ogg", "oga", "m4a", "aac", "opus", "wma", "aiff", "aif")

    /** ZIP de audios (dataset de entrenamiento) sin ningún modelo: audios y ningún .pth/.index/.onnx/manifest. */
    fun isAudioDataset(entries: List<EntryInfo>): Boolean {
        if (entries.isEmpty()) return false
        if (entries.any { kind(it.base) != Kind.OTHER }) return false
        val audio = entries.count { it.base.substringAfterLast('.', "").lowercase() in AUDIO_EXT }
        return audio > 0 && audio * 2 >= entries.size
    }
    fun audioCount(entries: List<EntryInfo>): Int =
        entries.count { it.base.substringAfterLast('.', "").lowercase() in AUDIO_EXT }

    fun kind(base: String): Kind = when {
        base.equals("micmask-voice.json", ignoreCase = true) -> Kind.MANIFEST
        base.endsWith(".pth", ignoreCase = true) -> Kind.PTH
        base.endsWith(".index", ignoreCase = true) -> Kind.INDEX
        base.endsWith(".onnx", ignoreCase = true) -> Kind.ONNX
        else -> Kind.OTHER
    }

    /**
     * Primera pasada: lista entradas sin guardar nada, pero sí descomprime y cuenta los bytes
     * reales de cada una. No basta el tamaño declarado: con descriptor de datos (lo habitual al
     * crear el ZIP) [java.util.zip.ZipEntry.getSize] vale -1 hasta leer la entrada, así que un
     * límite basado solo en él no cortaría una zip-bomb. Lanza [LimitException] si hay demasiadas
     * entradas o el tamaño real supera los límites por entrada o total, y [CorruptException] si
     * no hay entradas o el ZIP está dañado. Las entradas inseguras se devuelven en
     * [Inspection.unsafe] para rechazar el ZIP entero, y también cuentan para los límites.
     */
    fun inspect(input: InputStream, maxEntries: Int = MAX_ENTRIES,
                maxEntryBytes: Long = MAX_ENTRY_BYTES, maxTotalBytes: Long = MAX_TOTAL_BYTES,
                onProgress: ((entriesSeen: Int, bytesRead: Long) -> Unit)? = null): Inspection {
        val entries = ArrayList<EntryInfo>()
        val unsafe = ArrayList<String>()
        var seen = 0
        var total = 0L
        val buf = ByteArray(1 shl 20)
        ZipInputStream(input.buffered(1 shl 20)).use { z ->
            while (true) {
                val e = try { z.nextEntry } catch (ex: Exception) {
                    throw CorruptException("zip corrupto: ${ex.message}")
                } ?: break
                seen++
                if (seen > maxEntries)
                    throw LimitException("demasiadas entradas en el zip (más de $maxEntries)")
                val base = if (e.isDirectory) null else safeBaseName(e.name)
                if (!e.isDirectory && base == null) unsafe += e.name
                // Atajo: si el tamaño declarado ya supera el límite, no hace falta descomprimir.
                if (e.size > maxEntryBytes)
                    throw LimitException("archivo demasiado grande en el zip: ${base ?: e.name}")
                var entryBytes = 0L
                while (true) {
                    val n = try { z.read(buf) } catch (ex: Exception) {
                        throw CorruptException("zip corrupto: ${ex.message}")
                    }
                    if (n < 0) break
                    entryBytes += n
                    if (entryBytes > maxEntryBytes)
                        throw LimitException("archivo demasiado grande en el zip: ${base ?: e.name}")
                    total += n
                    if (total > maxTotalBytes) throw LimitException("zip descomprimido demasiado grande")
                    onProgress?.invoke(seen, total)
                }
                if (base != null) entries += EntryInfo(e.name, base, entryBytes)
            }
        }
        if (entries.isEmpty() && unsafe.isEmpty()) throw CorruptException("zip vacío o no válido")
        return Inspection(entries, unsafe)
    }

    /**
     * Contador para la segunda pasada (extracción): envuelve el stream de la entrada actual y
     * lanza [LimitException] en cuanto se supera el límite por entrada o el total, aunque el
     * ZIP no declare tamaños. Cerrar el envoltorio no cierra el ZIP.
     */
    /** Envuelve un stream contando bytes reales leídos (progreso 0-100 sin inventar). */
    class Counting(private val onBytes: (Long) -> Unit) {
        fun wrap(input: InputStream): InputStream = object : FilterInputStream(input) {
            override fun read(): Int { val b = super.read(); if (b >= 0) onBytes(1); return b }
            override fun read(buf: ByteArray, off: Int, len: Int): Int {
                val n = super.read(buf, off, len); if (n > 0) onBytes(n.toLong()); return n
            }
        }
    }

    /** Porcentaje real leído (0-80; 80-99 es conversión/instalación), monótono. */
    fun percent(read: Long, totalWork: Long, previous: Int): Int =
        if (totalWork <= 0) previous
        else maxOf(previous, ((read.coerceAtMost(totalWork) * 80) / totalWork).toInt()).coerceIn(0, 80)

    class Counter(private val maxEntryBytes: Long = MAX_ENTRY_BYTES,
                  private val maxTotalBytes: Long = MAX_TOTAL_BYTES) {
        private var entryBytes = 0L
        private var totalBytes = 0L
        fun beginEntry() { entryBytes = 0L }
        fun wrap(input: InputStream): InputStream = object : FilterInputStream(input) {
            override fun read(): Int {
                val b = super.read()
                if (b >= 0) add(1)
                return b
            }
            override fun read(buf: ByteArray, off: Int, len: Int): Int {
                val n = super.read(buf, off, len)
                if (n > 0) add(n.toLong())
                return n
            }
            override fun close() { /* no cerrar el ZipInputStream */ }
        }
        private fun add(n: Long) {
            entryBytes += n; totalBytes += n
            if (entryBytes > maxEntryBytes) throw LimitException("archivo demasiado grande en el zip")
            if (totalBytes > maxTotalBytes) throw LimitException("zip descomprimido demasiado grande")
        }
    }
}

/** Lee hasta [max] bytes sin pasar de ahí (readNBytes no existe en API < 33). */
internal fun InputStream.readNBytesCompat(max: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream(minOf(max, 8192))
    val buf = ByteArray(8192)
    var left = max
    while (left > 0) {
        val n = read(buf, 0, minOf(buf.size, left))
        if (n < 0) break
        out.write(buf, 0, n); left -= n
    }
    return out.toByteArray()
}
