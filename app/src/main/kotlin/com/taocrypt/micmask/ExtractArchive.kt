package com.taocrypt.micmask

import java.io.File
import java.io.InputStream
import java.util.zip.GZIPInputStream
import java.util.zip.ZipInputStream

/**
 * No. 49: motor de archivos comprimidos para «Extraer voz». Puro JVM.
 *
 * Viables sin librerías nuevas: ZIP (java.util.zip), TAR (parser ustar/GNU
 * propio), GZ y TAR.GZ (GZIPInputStream + TAR). 7z y RAR se detectan por
 * firma pero quedan PRÓXIMAMENTE: la APK no trae decodificador 7z/RAR y
 * añadir uno nativo sin verificar en CI/dispositivo sería fingir soporte.
 *
 * Seguridad unificada con la importación de modelos ([ZipImport]): mismas
 * constantes de límites (entradas, bytes reales por entrada y total contra
 * zip-bombs), mismo [ZipImport.safeBaseName] (ruta absoluta, `..` o unidad
 * Windows = archivo entero rechazado) y nunca se escribe con la ruta de la
 * entrada: solo nombre base validado dentro de un staging privado, con
 * prefijo de índice contra colisiones y [PathGuard.inside] antes de
 * escribir. Nada sale del staging hasta que la extracción completa valida;
 * si algo es inseguro o supera límites, el llamante borra el staging.
 * Enlaces TAR (symlink/hardlink) nunca se crean: se cuentan como «otros».
 * Nada de lo extraído se ejecuta.
 */
object ExtractArchive {

    enum class Kind { ZIP, TAR, GZIP, SEVEN_ZIP, RAR, NOT_ARCHIVE }

    enum class EntryKind { AUDIO, VIDEO, MODEL, OTHER }

    enum class Verdict { MODEL_ONLY, AUDIOS, VIDEOS, MIXED_MEDIA, MIXED_MODEL_MEDIA, NO_VOICE, EMPTY }

    class UnsafeException(msg: String) : Exception(msg)
    class CorruptException(msg: String) : Exception(msg)

    data class Extracted(val base: String, val kind: EntryKind, val file: File, val size: Long)

    data class Inventory(
        val verdict: Verdict,
        val audios: Int, val videos: Int, val models: Int, val others: Int,
        val totalBytes: Long,
        val files: List<Extracted>,
    ) {
        val media: List<Extracted> get() = files.filter { it.kind == EntryKind.AUDIO || it.kind == EntryKind.VIDEO }
        val modelFiles: List<Extracted> get() = files.filter { it.kind == EntryKind.MODEL }
    }

    private val AUDIO_EXT = setOf(
        "wav", "mp3", "flac", "ogg", "oga", "m4a", "aac", "opus", "amr", "awb", "wma", "aiff", "aif",
    )
    private val VIDEO_EXT = setOf("mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v", "ts", "mpg", "mpeg")

    fun entryKind(base: String): EntryKind {
        val ext = base.substringAfterLast('.', "").lowercase()
        return when {
            ZipImport.kind(base) != ZipImport.Kind.OTHER -> EntryKind.MODEL
            ext in AUDIO_EXT -> EntryKind.AUDIO
            ext in VIDEO_EXT -> EntryKind.VIDEO
            else -> EntryKind.OTHER
        }
    }

    fun verdict(audios: Int, videos: Int, models: Int, others: Int): Verdict = when {
        audios + videos + models + others == 0 -> Verdict.EMPTY
        models > 0 && audios + videos > 0 -> Verdict.MIXED_MODEL_MEDIA
        models > 0 -> Verdict.MODEL_ONLY
        audios > 0 && videos > 0 -> Verdict.MIXED_MEDIA
        audios > 0 -> Verdict.AUDIOS
        videos > 0 -> Verdict.VIDEOS
        else -> Verdict.NO_VOICE
    }

    /** Detección por firma primero; la extensión solo desempata TAR viejo sin magic. */
    fun detect(name: String, head: ByteArray): Kind {
        fun starts(vararg b: Int) = head.size >= b.size && b.indices.all { head[it].toInt() and 0xff == b[it] }
        val lower = name.lowercase()
        return when {
            ZipImport.looksLikeZip(head) -> Kind.ZIP
            starts(0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C) -> Kind.SEVEN_ZIP
            starts(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07) -> Kind.RAR
            starts(0x1F, 0x8B) -> Kind.GZIP
            head.size >= 265 && String(head, 257, 5, Charsets.US_ASCII) == "ustar" -> Kind.TAR
            lower.endsWith(".zip") -> Kind.ZIP
            lower.endsWith(".7z") -> Kind.SEVEN_ZIP
            lower.endsWith(".rar") -> Kind.RAR
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") || lower.endsWith(".gz") -> Kind.GZIP
            lower.endsWith(".tar") -> Kind.TAR
            else -> Kind.NOT_ARCHIVE
        }
    }

    /**
     * Extrae a [staging] solo entradas AUDIO/VIDEO/MODEL (las demás se cuentan
     * y se saltan sin escribir, pero sus bytes reales cuentan para límites).
     * [onProgress] recibe entradas vistas y bytes reales descomprimidos.
     * Lanza [UnsafeException], [ZipImport.LimitException] o [CorruptException];
     * en ese caso el staging puede contener parciales y debe borrarse.
     */
    fun extract(
        input: InputStream, kind: Kind, archiveName: String, staging: File,
        maxEntries: Int = ZipImport.MAX_ENTRIES,
        maxEntryBytes: Long = ZipImport.MAX_ENTRY_BYTES,
        maxTotalBytes: Long = ZipImport.MAX_TOTAL_BYTES,
        shouldCancel: () -> Boolean = { false },
        onProgress: (entriesSeen: Int, bytesRead: Long) -> Unit = { _, _ -> },
    ): Inventory {
        staging.mkdirs()
        val sink = Sink(staging, maxEntries, maxEntryBytes, maxTotalBytes, shouldCancel, onProgress)
        when (kind) {
            Kind.ZIP -> extractZip(input, sink)
            Kind.TAR -> extractTar(input, sink)
            Kind.GZIP -> extractGzip(input, archiveName, sink)
            else -> throw CorruptException("formato no extraíble: $kind")
        }
        val f = sink.files
        val a = f.count { it.kind == EntryKind.AUDIO }
        val v = f.count { it.kind == EntryKind.VIDEO }
        val m = f.count { it.kind == EntryKind.MODEL }
        // «otros» = entradas vistas no extraídas (incluye directorios/enlaces TAR).
        val others = sink.seen - f.size
        if (sink.seen == 0) throw CorruptException("archivo comprimido vacío o no válido")
        return Inventory(verdict(a, v, m, others), a, v, m, others, sink.total, f)
    }

    private class Sink(
        val staging: File, val maxEntries: Int, val maxEntryBytes: Long, val maxTotalBytes: Long,
        val shouldCancel: () -> Boolean, val onProgress: (Int, Long) -> Unit,
    ) {
        val files = ArrayList<Extracted>()
        var seen = 0
        var total = 0L

        fun beginEntry() {
            if (shouldCancel()) throw java.util.concurrent.CancellationException()
            seen++
            if (seen > maxEntries) throw ZipImport.LimitException("demasiadas entradas (más de $maxEntries)")
        }

        /**
         * Consume [read] hasta agotar la entrada contando bytes reales.
         * Si [entryName] es media/modelo lo escribe en staging; si no, descarta.
         * [declared] >= 0 acota la lectura (TAR); -1 lee hasta fin de entrada (ZIP/GZ).
         */
        fun consume(entryName: String, declared: Long, read: (ByteArray) -> Int) {
            val base = ZipImport.safeBaseName(entryName)
                ?: throw UnsafeException("ruta insegura en el archivo: $entryName")
            val kind = entryKind(base)
            val out = if (kind == EntryKind.OTHER) null else {
                val dst = File(staging, "%04d_%s".format(files.size, base))
                if (!PathGuard.inside(staging, dst)) throw UnsafeException("ruta insegura en el archivo: $entryName")
                dst
            }
            var entryBytes = 0L
            val buf = ByteArray(1 shl 16)
            val os = out?.outputStream()
            try {
                while (declared < 0 || entryBytes < declared) {
                    if (shouldCancel()) throw java.util.concurrent.CancellationException()
                    val want = if (declared < 0) buf.size else minOf(buf.size.toLong(), declared - entryBytes).toInt()
                    val chunk = if (want == buf.size) buf else ByteArray(want)
                    val n = read(chunk)
                    if (n < 0) {
                        if (declared >= 0 && entryBytes < declared) throw CorruptException("entrada truncada: $base")
                        break
                    }
                    if (n == 0) continue
                    entryBytes += n; total += n
                    if (entryBytes > maxEntryBytes) throw ZipImport.LimitException("archivo demasiado grande: $base")
                    if (total > maxTotalBytes) throw ZipImport.LimitException("descomprimido demasiado grande")
                    os?.write(chunk, 0, n)
                    onProgress(seen, total)
                }
            } finally { os?.close() }
            if (out != null) files += Extracted(base, kind, out, entryBytes)
            onProgress(seen, total)
        }

        /** Entrada no regular (directorio/enlace): cuenta y salta sus bytes. */
        fun skip(declared: Long, read: (ByteArray) -> Int) {
            var left = declared
            val buf = ByteArray(1 shl 16)
            while (left > 0) {
                val n = read(if (left >= buf.size) buf else ByteArray(left.toInt()))
                if (n < 0) throw CorruptException("archivo truncado")
                left -= n; total += n
                if (total > maxTotalBytes) throw ZipImport.LimitException("descomprimido demasiado grande")
            }
            onProgress(seen, total)
        }
    }

    private fun extractZip(input: InputStream, sink: Sink) {
        try {
            ZipInputStream(input.buffered(1 shl 20)).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    sink.beginEntry()
                    if (e.isDirectory) { sink.skip(0) { -1 }; continue }
                    if (e.size > sink.maxEntryBytes)
                        throw ZipImport.LimitException("archivo demasiado grande: ${e.name}")
                    sink.consume(e.name, -1) { buf -> z.read(buf) }
                }
            }
        } catch (e: java.util.zip.ZipException) {
            throw CorruptException("zip corrupto: ${e.message}")
        }
    }

    private fun extractGzip(input: InputStream, archiveName: String, sink: Sink) {
        val gz = try {
            GZIPInputStream(input.buffered(1 shl 16))
        } catch (e: Exception) {
            throw CorruptException("gz corrupto: ${e.message}")
        }
        gz.use { g ->
            // ¿Dentro hay un TAR? Se mira el primer bloque sin perderlo.
            val first = ByteArray(512)
            var got = 0
            while (got < first.size) {
                val n = g.read(first, got, first.size - got)
                if (n < 0) break
                got += n
            }
            val isTar = got >= 265 && String(first, 257, 5, Charsets.US_ASCII) == "ustar"
            if (isTar) {
                val joined = java.io.SequenceInputStream(first.copyOf(got).inputStream(), g)
                extractTar(joined, sink)
            } else {
                sink.beginEntry()
                val inner = archiveName.removeSuffix(".gz").removeSuffix(".tgz")
                    .ifBlank { "archivo" }
                var pending: ByteArray? = first.copyOf(got)
                sink.consume(inner, -1) { buf ->
                    val p = pending
                    if (p != null) {
                        pending = null
                        val n = minOf(p.size, buf.size)
                        System.arraycopy(p, 0, buf, 0, n)
                        if (n < p.size) pending = p.copyOfRange(n, p.size)
                        n
                    } else g.read(buf)
                }
            }
        }
    }

    private fun extractTar(input: InputStream, sink: Sink) {
        val src = input.buffered(1 shl 16)
        val header = ByteArray(512)
        var longName: String? = null
        var paxPath: String? = null
        while (true) {
            val got = readFully(src, header)
            if (got == 0) break
            if (got < 512) throw CorruptException("tar truncado")
            if (header.all { it == 0.toByte() }) break // fin del TAR
            val name = tarString(header, 0, 100)
            val prefix = tarString(header, 345, 155)
            val size = tarSize(header)
            val type = header[156].toInt().toChar()
            val fullName = paxPath ?: longName ?: if (prefix.isNotEmpty()) "$prefix/$name" else name
            longName = null; paxPath = null
            val padded = (size + 511) / 512 * 512
            when (type) {
                'L' -> { // GNU longname: el contenido es el nombre siguiente
                    val data = readEntryBytes(src, size, padded)
                    longName = String(data, Charsets.UTF_8).trimEnd('\u0000')
                }
                'x' -> { // pax: puede traer path=
                    val data = String(readEntryBytes(src, size, padded), Charsets.UTF_8)
                    paxPath = parsePaxPath(data)
                }
                '0', '\u0000' -> {
                    sink.beginEntry()
                    var left = size
                    sink.consume(fullName, size) { buf ->
                        if (left <= 0) -1 else {
                            val n = src.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
                            if (n > 0) left -= n
                            n
                        }
                    }
                    skipFully(src, padded - size)
                }
                else -> { // directorio, enlace, global pax, etc.: nunca se crea
                    sink.beginEntry()
                    sink.skip(size) { buf -> src.read(buf) }
                    skipFully(src, padded - size)
                }
            }
        }
    }

    private fun readFully(src: InputStream, buf: ByteArray): Int {
        var got = 0
        while (got < buf.size) {
            val n = src.read(buf, got, buf.size - got)
            if (n < 0) break
            got += n
        }
        return got
    }

    private fun skipFully(src: InputStream, bytes: Long) {
        var left = bytes
        val buf = ByteArray(8192)
        while (left > 0) {
            val n = src.read(buf, 0, minOf(buf.size.toLong(), left).toInt())
            if (n < 0) throw CorruptException("tar truncado")
            left -= n
        }
    }

    /** Contenido de entradas de metadatos TAR (longname/pax), acotado a 1 MiB. */
    private fun readEntryBytes(src: InputStream, size: Long, padded: Long): ByteArray {
        if (size > 1 shl 20) throw CorruptException("metadatos tar demasiado grandes")
        val data = ByteArray(size.toInt())
        var got = 0
        while (got < data.size) {
            val n = src.read(data, got, data.size - got)
            if (n < 0) throw CorruptException("tar truncado")
            got += n
        }
        skipFully(src, padded - size)
        return data
    }

    private fun tarString(h: ByteArray, off: Int, len: Int): String {
        var end = off
        while (end < off + len && h[end] != 0.toByte()) end++
        return String(h, off, end - off, Charsets.UTF_8).trim()
    }

    private fun tarSize(h: ByteArray): Long {
        // Octal ASCII; si el bit alto del primer byte está puesto, base-256 (GNU).
        if (h[124].toInt() and 0x80 != 0) {
            var v = (h[124].toInt() and 0x7f).toLong()
            for (i in 125 until 136) v = (v shl 8) or (h[i].toInt() and 0xff).toLong()
            return v
        }
        val s = tarString(h, 124, 12).trim()
        return if (s.isEmpty()) 0 else s.toLongOrNull(8) ?: throw CorruptException("tar: tamaño no válido")
    }

    private fun parsePaxPath(data: String): String? {
        var i = 0
        while (i < data.length) {
            val sp = data.indexOf(' ', i)
            if (sp < 0) return null
            val len = data.substring(i, sp).toIntOrNull() ?: return null
            if (len <= 0 || i + len > data.length) return null
            val rec = data.substring(sp + 1, i + len).trimEnd('\n')
            if (rec.startsWith("path=")) return rec.removePrefix("path=")
            i += len
        }
        return null
    }

    // ------------------------------------------------------------ tramos MeanVC2

    /** Mejor tramo de un archivo decodificado, con su voz efectiva. */
    data class SegmentChoice(val name: String, val start: Int, val end: Int, val voicedMs: Int) {
        val durationMs: Int get() = if (end > start) (end - start) * 1000 / 16000 else 0
        /** Fracción con voz del tramo (0..1): ordena limpieza antes que duración. */
        val voicedRatio: Double get() = if (durationMs > 0) voicedMs.toDouble() / durationMs else 0.0
    }

    fun bestSegmentOf(name: String, samples16k: FloatArray): SegmentChoice {
        val seg = UniversalAudio.bestSegment(samples16k, 16000, 30)
        return SegmentChoice(name, seg.start, seg.end, seg.voicedMs)
    }

    /**
     * Ordena candidatos: primero los de mayor fracción con voz, a igualdad
     * más voz efectiva. Los sin voz (voicedMs = 0) quedan fuera.
     */
    fun rankSegments(choices: List<SegmentChoice>): List<SegmentChoice> =
        choices.filter { it.voicedMs > 0 && it.end > it.start }
            .sortedWith(compareByDescending<SegmentChoice> { it.voicedRatio }.thenByDescending { it.voicedMs })
}
