package com.taocrypt.micmask.tts

/**
 * Normalización de texto en español para síntesis (fase A, motor Piper/sistema).
 * Puro JVM, sin Android: se prueba en unit tests.
 *
 * Qué hace, en orden:
 *  1. Limpia símbolos que un TTS leería mal (&, @, #, +, =, %, $, €, º/ª…).
 *  2. Expande abreviaturas comunes (Sr., Dra., etc., núm., pág., Ud.…).
 *  3. Lee horas (3:30 → «tres y media»), decimales con coma, porcentajes,
 *     cantidades con moneda y números enteros hasta millones en palabras.
 *  4. Trocea por frases respetando la puntuación (pausas) y un máximo de
 *     caracteres por trozo, para que el motor sintetice frase a frase.
 *
 * No inventa contenido: lo que no reconoce lo deja tal cual para el motor.
 */
object SpanishText {

    const val MAX_CHUNK = 180

    private val ABBREV = listOf(
        "sra." to "señora", "srta." to "señorita", "sr." to "señor",
        "dra." to "doctora", "dr." to "doctor",
        "lic." to "licenciado", "ing." to "ingeniero", "arq." to "arquitecto",
        "prof." to "profesor", "profa." to "profesora",
        "uds." to "ustedes", "ud." to "usted",
        "etc." to "etcétera", "aprox." to "aproximadamente",
        "núm." to "número", "num." to "número", "pág." to "página", "pag." to "página",
        "av." to "avenida", "ave." to "avenida", "col." to "colonia",
        "tel." to "teléfono", "cel." to "celular",
        "ej." to "ejemplo", "p. ej." to "por ejemplo",
        "a. m." to "de la mañana", "p. m." to "de la tarde",
        "a.m." to "de la mañana", "p.m." to "de la tarde",
    )

    private val UNITS = listOf(
        "cero", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve",
        "diez", "once", "doce", "trece", "catorce", "quince", "dieciséis", "diecisiete",
        "dieciocho", "diecinueve", "veinte", "veintiuno", "veintidós", "veintitrés",
        "veinticuatro", "veinticinco", "veintiséis", "veintisiete", "veintiocho", "veintinueve",
    )
    private val TENS = mapOf(
        3 to "treinta", 4 to "cuarenta", 5 to "cincuenta", 6 to "sesenta",
        7 to "setenta", 8 to "ochenta", 9 to "noventa",
    )
    private val HUNDREDS = mapOf(
        1 to "ciento", 2 to "doscientos", 3 to "trescientos", 4 to "cuatrocientos",
        5 to "quinientos", 6 to "seiscientos", 7 to "setecientos", 8 to "ochocientos",
        9 to "novecientos",
    )

    /** Entero 0..999_999_999 en palabras. Fuera de rango: dígitos separados por espacios (se leen cifra a cifra). */
    fun numberToWords(n: Long): String {
        if (n < 0) return "menos " + numberToWords(-n)
        if (n > 999_999_999L) return n.toString().map { UNITS[it - '0'] }.joinToString(" ")
        if (n < 30) return UNITS[n.toInt()]
        if (n < 100) {
            val t = (n / 10).toInt(); val u = (n % 10).toInt()
            return if (u == 0) TENS.getValue(t) else "${TENS.getValue(t)} y ${UNITS[u]}"
        }
        if (n == 100L) return "cien"
        if (n < 1000) {
            val h = (n / 100).toInt(); val r = n % 100
            return if (r == 0L) HUNDREDS.getValue(h) else "${HUNDREDS.getValue(h)} ${numberToWords(r)}"
        }
        if (n < 1_000_000L) {
            val k = n / 1000; val r = n % 1000
            val head = if (k == 1L) "mil" else "${numberToWords(k)} mil"
            return if (r == 0L) head else "$head ${numberToWords(r)}"
        }
        val m = n / 1_000_000; val r = n % 1_000_000
        val head = if (m == 1L) "un millón" else "${numberToWords(m)} millones"
        return if (r == 0L) head else "$head ${numberToWords(r)}"
    }

    private fun decimalToWords(intPart: String, fracPart: String): String {
        val i = intPart.replace(".", "").replace(",", "").toLongOrNull() ?: return "$intPart coma $fracPart"
        val frac = fracPart.trimEnd('0').ifEmpty { "0" }
        val f = frac.toLongOrNull()
        val fracWords = if (f != null && frac.length <= 3) numberToWords(f)
            else frac.map { if (it.isDigit()) UNITS[it - '0'] else it.toString() }.joinToString(" ")
        return "${numberToWords(i)} coma $fracWords"
    }

    /** Normaliza un texto completo (sin trocear). */
    fun normalize(raw: String): String {
        var s = raw.replace('\u00A0', ' ').replace(Regex("[ \\t]+"), " ").trim()
        if (s.isEmpty()) return s

        // Símbolos sueltos que el motor leería mal o ignoraría
        s = s.replace("&", " y ").replace("@", " arroba ").replace("#", " numeral ")
            .replace("=", " igual a ").replace("+", " más ")
            .replace("…", "...").replace("«", "").replace("»", "")
            .replace("\"", "").replace("“", "").replace("”", "")

        // Abreviaturas (antes que los números: «p. ej.» lleva puntos)
        for ((abbr, full) in ABBREV.sortedByDescending { it.first.length }) {
            s = Regex("(?i)(?<![\\p{L}])" + Regex.escape(abbr)).replace(s) { m ->
                // Solo mayúscula al inicio de frase; «la Sra. Ana» → «la señora Ana»
                val before = s.substring(0, m.range.first).trimEnd()
                if (before.isEmpty() || before.last() in ".!?…") {
                    full.replaceFirstChar { it.uppercaseChar() }
                } else full
            }
        }

        // Horas H:MM (antes que decimales/números sueltos)
        s = Regex("\\b(\\d{1,2}):(\\d{2})\\b").replace(s) { m ->
            val h = m.groupValues[1].toInt(); val min = m.groupValues[2].toInt()
            when {
                h > 23 || min > 59 -> m.value
                min == 0 -> "${numberToWords(h.toLong())} en punto"
                min == 15 -> "${numberToWords(h.toLong())} y cuarto"
                min == 30 -> "${numberToWords(h.toLong())} y media"
                else -> "${numberToWords(h.toLong())} ${numberToWords(min.toLong())}"
            }
        }

        // Porcentaje: 50% / 12,5 %
        s = Regex("(\\d+(?:[.,]\\d+)?)\\s*%").replace(s) { m ->
            val v = m.groupValues[1]
            val words = if (v.contains(',') || v.contains('.')) {
                val p = v.split(',', '.'); decimalToWords(p[0], p[1])
            } else numberToWords(v.toLong())
            "$words por ciento"
        }

        // Moneda: $250, 250 pesos ya lo lee el número; € después
        s = Regex("\\$\\s*(\\d+(?:[.,]\\d+)?)").replace(s) { m ->
            val v = m.groupValues[1]
            val words = if (v.contains(',') || v.contains('.')) {
                val p = v.split(',', '.'); decimalToWords(p[0], p[1])
            } else numberToWords(v.toLong())
            "$words pesos"
        }
        s = Regex("(\\d+(?:[.,]\\d+)?)\\s*€").replace(s) { m ->
            val v = m.groupValues[1]
            val words = if (v.contains(',') || v.contains('.')) {
                val p = v.split(',', '.'); decimalToWords(p[0], p[1])
            } else numberToWords(v.toLong())
            "$words euros"
        }

        // Ordinales 1º / 2ª …
        val ordM = listOf("", "primero", "segundo", "tercero", "cuarto", "quinto", "sexto", "séptimo", "octavo", "noveno", "décimo")
        val ordF = listOf("", "primera", "segunda", "tercera", "cuarta", "quinta", "sexta", "séptima", "octava", "novena", "décima")
        s = Regex("\\b(\\d{1,2})\\s*([ºª])").replace(s) { m ->
            val n = m.groupValues[1].toInt()
            when {
                n in 1..10 -> if (m.groupValues[2] == "ª") ordF[n] else ordM[n]
                else -> numberToWords(n.toLong())
            }
        }

        // Decimales con coma (3,5) y miles con punto (1.250) — el punto de miles va en grupos de 3
        s = Regex("\\b(\\d{1,3}(?:\\.\\d{3})+),(\\d+)\\b").replace(s) { m -> decimalToWords(m.groupValues[1], m.groupValues[2]) }
        s = Regex("\\b(\\d+),(\\d+)\\b").replace(s) { m -> decimalToWords(m.groupValues[1], m.groupValues[2]) }
        s = Regex("\\b(\\d{1,3}(?:\\.\\d{3})+)\\b").replace(s) { m ->
            m.groupValues[1].replace(".", "").toLongOrNull()?.let { numberToWords(it) } ?: m.value
        }

        // Unidades pegadas a número ya convertido o no: km, kg, cm, mm, m (solo tras dígito/palabra numérica)
        s = Regex("(?i)\\b(\\d+)\\s*(km|kg|cm|mm)\\b").replace(s) { m ->
            val unit = when (m.groupValues[2].lowercase()) {
                "km" -> "kilómetros"; "kg" -> "kilogramos"; "cm" -> "centímetros"; else -> "milímetros"
            }
            "${numberToWords(m.groupValues[1].toLong())} $unit"
        }

        // Enteros sueltos
        s = Regex("\\b\\d+\\b").replace(s) { m ->
            m.value.toLongOrNull()?.let { numberToWords(it) } ?: m.value
        }

        // Espacios y puntuación: sin espacio antes de , . ; : ! ? y uno después
        s = s.replace(Regex("\\s+([,.;:!?])"), "$1")
            .replace(Regex("([,;:!?])(?=\\S)"), "$1 ")
            .replace(Regex("[ \\t]+"), " ").trim()
        return s
    }

    /**
     * Trocea en frases para sintetizar por partes (pausas naturales y progreso).
     * Corta tras . ! ? … y también tras ; : si el trozo ya es largo; si una frase
     * supera [maxChars], corta por la coma más cercana o por palabras.
     */
    fun chunk(text: String, maxChars: Int = MAX_CHUNK): List<String> {
        val t = text.replace(Regex("\\s+"), " ").trim()
        if (t.isEmpty()) return emptyList()
        val sentences = ArrayList<String>()
        var start = 0
        var i = 0
        while (i < t.length) {
            val c = t[i]
            if (c in ".!?…") {
                // No cortar decimales ni puntos suspensivos por la mitad
                var j = i
                while (j < t.length && t[j] in ".!?…") j++
                if (j >= t.length || t[j] == ' ') {
                    sentences += t.substring(start, j).trim()
                    start = j
                    i = j
                    continue
                }
            }
            i++
        }
        if (start < t.length) sentences += t.substring(start).trim()

        val out = ArrayList<String>()
        for (sent in sentences.filter { it.isNotEmpty() }) {
            var rest = sent
            while (rest.length > maxChars) {
                val window = rest.substring(0, maxChars)
                var cut = maxOf(window.lastIndexOf(", "), window.lastIndexOf("; "), window.lastIndexOf(": "))
                if (cut < maxChars / 3) cut = window.lastIndexOf(' ')
                if (cut <= 0) cut = maxChars
                out += rest.substring(0, cut + 1).trim()
                rest = rest.substring(cut + 1).trim()
            }
            if (rest.isNotEmpty()) out += rest
        }
        // Fusiona trozos muy cortos con el siguiente si caben (evita síntesis de una palabra)
        val merged = ArrayList<String>()
        for (c in out) {
            val last = merged.lastOrNull()
            if (last != null && last.length < 24 && last.length + 1 + c.length <= maxChars) {
                merged[merged.lastIndex] = "$last $c"
            } else merged += c
        }
        return merged
    }

    /** Atajo: normaliza y trocea. */
    fun prepare(raw: String, maxChars: Int = MAX_CHUNK): List<String> = chunk(normalize(raw), maxChars)
}
