package com.taocrypt.micmask

/**
 * No. 50 frente A: único escape JSON de cadena. Sustituye las copias de
 * VoiceCfg.str y VoiceDownloadQueue.str (idénticas), BackupCodec.str
 * (además escapa U+2028/U+2029, [escapeLineSeparators]) y los esc() de
 * VoiceAnalysis (con tab) y Personalization (sin tab, [escapeTab]).
 * Salida byte a byte igual a cada copia. OnlineEngine.jsonEscape queda
 * para el frente B (Online) y LocalStudio.esc no es JSON (tab/salto a
 * espacio): no se tocan.
 */
object JsonText {
    /** Cadena JSON entre comillas. */
    fun quote(s: String, escapeLineSeparators: Boolean = false): String =
        StringBuilder(s.length + 2).also { appendQuoted(it, s, escapeLineSeparators) }.toString()

    fun appendQuoted(sb: StringBuilder, s: String, escapeLineSeparators: Boolean = false) {
        sb.append('"')
        for (c in s) when (c) {
            '"' -> sb.append("\\\""); '\\' -> sb.append("\\\\")
            '\n' -> sb.append("\\n"); '\r' -> sb.append("\\r"); '\t' -> sb.append("\\t")
            else -> if (c < ' ' || (escapeLineSeparators && (c == '\u2028' || c == '\u2029')))
                sb.append("\\u%04x".format(c.code)) else sb.append(c)
        }
        sb.append('"')
    }

    /** Escape sin comillas (\\, \", salto y retorno; tab solo si [escapeTab]). */
    fun escape(s: String, escapeTab: Boolean = true): String {
        var r = s.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\n", "\\n").replace("\r", "\\r")
        if (escapeTab) r = r.replace("\t", "\\t")
        return r
    }
}
