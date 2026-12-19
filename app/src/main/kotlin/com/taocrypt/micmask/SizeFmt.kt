package com.taocrypt.micmask

/**
 * No. 50 frente A: único formateador de bytes/velocidad. Cada variante
 * conserva EXACTO el texto y el locale de la copia que sustituye (sin
 * cambio visual): [of] redondea KB a 512 y usa ROOT; [ceilKbOrMb] sube
 * KB al entero siguiente y usa el locale por defecto (BeaconUi/BackupUi);
 * [binary] es GiB/MiB/KiB/B (ImporterPage); [mb]/[speed] con espacio y
 * locale por defecto (UpdateUi); [mbCompact]/[speedCompact] sin espacio
 * en US (notificación de Updater); [decimalMbOrGb] decimal con «≈»
 * (formatVoiceSize de VoiceDownload).
 */
object SizeFmt {
    /** ≥ 1 MB «x.x MB», < 1 MB «x KB» (mínimo 1 KB), 0 «0 KB». */
    fun of(bytes: Long): String = when {
        bytes <= 0L -> "0 KB"
        bytes < 1024L * 1024 -> "${maxOf(1L, (bytes + 512) / 1024)} KB"
        else -> String.format(java.util.Locale.ROOT, "%.1f MB", bytes / 1048576.0)
    }

    fun ceilKbOrMb(bytes: Long): String =
        if (bytes >= 1048576L) "%.1f MB".format(bytes / 1048576.0)
        else "${(bytes + 1023) / 1024} KB"

    fun binary(bytes: Long): String = when {
        bytes >= 1L shl 30 -> "%.2f GiB".format(bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> "%.1f MiB".format(bytes / (1L shl 20).toDouble())
        bytes >= 1L shl 10 -> "%.1f KiB".format(bytes / (1L shl 10).toDouble())
        else -> "$bytes B"
    }

    fun mb(bytes: Long): String = "%.1f MB".format(bytes / 1048576.0)

    fun mbCompact(bytes: Long): String =
        String.format(java.util.Locale.US, "%.1fMB", bytes / 1048576.0)

    fun speed(bps: Double): String =
        if (bps >= 1048576) "%.1f MB/s".format(bps / 1048576)
        else "%.0f KB/s".format(bps / 1024)

    fun speedCompact(bps: Double): String =
        if (bps >= 1048576) String.format(java.util.Locale.US, "%.1fMB/s", bps / 1048576)
        else String.format(java.util.Locale.US, "%.0fKB/s", bps / 1024)

    /** Tamaño decimal honesto: exacto tal cual; aproximado con «≈»; null si no hay dato. */
    fun decimalMbOrGb(bytes: Long?, exact: Boolean): String? {
        if (bytes == null || bytes <= 0) return null
        val mb = bytes / 1_000_000.0
        val txt = if (mb >= 1000) "%.2f GB".format(mb / 1000) else "%.1f MB".format(mb)
        return if (exact) txt else "≈ $txt"
    }
}
