package com.taocrypt.micmask

/**
 * Formatos de exportación de audio (fork en español). Puro JVM para poder probarlo.
 *
 * Entrada (decodificación, AudioIo): WAV, MP3, M4A, AAC, FLAC y OGG vía MediaExtractor/MediaCodec.
 * Salida: WAV (sin pérdida), M4A/AAC y OGG/Opus con el codificador del sistema, sin librerías de terceros.
 * OGG/Opus necesita Android 10 (API 29): MediaMuxer.MUXER_OUTPUT_OGG y el codificador Opus del sistema.
 * FLAC no se exporta: Android no ofrece un muxer FLAC en MediaMuxer, así que no hay forma fiable
 * de empaquetarlo solo con el sistema (fase 2 si se revisa un codificador con licencia compatible).
 */
object AudioFormats {
    const val WAV = "wav"
    const val M4A = "m4a"
    const val OGG = "ogg"

    val EXPORTABLE = listOf(WAV, M4A, OGG)
    val OUTPUT_EXTENSIONS = setOf(WAV, M4A, OGG)

    fun oggSupported(sdkInt: Int): Boolean = sdkInt >= 29

    fun mime(format: String): String = when (format.lowercase()) {
        M4A -> "audio/mp4"
        OGG -> "audio/ogg"
        else -> "audio/wav"
    }

    fun extension(format: String): String =
        format.lowercase().takeIf { it in EXPORTABLE } ?: WAV
}
