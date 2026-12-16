package com.taocrypt.micmask.tts

/**
 * tokens.txt de sherpa-onnx generado desde el phoneme_id_map del JSON de una
 * voz Piper. Puro JVM (sin org.json ni Android), probado en unit tests.
 * En el JSON de Piper solo phoneme_id_map tiene valores en forma de lista [id].
 */
object PiperTokens {
    fun tokensText(json: String): String {
        val start = json.indexOf("\"phoneme_id_map\"")
        require(start >= 0) { "el JSON de la voz no trae phoneme_id_map" }
        val section = json.substring(start)
        val pairs = Regex("\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*\\[(\\d+)\\]")
            .findAll(section)
            .map { m -> unescapeJson(m.groupValues[1]) to m.groupValues[2].toInt() }
            .toList()
        require(pairs.isNotEmpty()) { "phoneme_id_map vacío" }
        require(pairs.distinctBy { it.second }.size == pairs.size) { "phoneme_id_map con ids repetidos" }
        return pairs.sortedBy { it.second }.joinToString("\n") { "${it.first} ${it.second}" } + "\n"
    }

    private fun unescapeJson(s: String): String {
        if (!s.contains('\\')) return s
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (val n = s[i + 1]) {
                    'n' -> { sb.append('\n'); i += 2 }
                    't' -> { sb.append('\t'); i += 2 }
                    'r' -> { sb.append('\r'); i += 2 }
                    'u' -> { sb.append(s.substring(i + 2, i + 6).toInt(16).toChar()); i += 6 }
                    else -> { sb.append(n); i += 2 }
                }
            } else { sb.append(c); i++ }
        }
        return sb.toString()
    }
}
