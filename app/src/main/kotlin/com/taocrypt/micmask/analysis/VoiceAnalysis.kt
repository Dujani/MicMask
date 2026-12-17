package com.taocrypt.micmask.analysis

import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sqrt

/**
 * Análisis de voz local (fase 16), lógica pura sin Android (pruebas JVM en
 * VoiceAnalysisTest): tono F0 por autocorrelación, ritmo por envolvente de
 * energía, similitud coseno entre embeddings CAM++ y acento probable.
 *
 * Acento: NO hay en el paquete un modelo de acento fiable y abierto que se
 * pueda fijar con SHA-256, así que esto es una heurística honesta y así se
 * dice en la interfaz («acento probable», nunca certeza): combina el idioma
 * que detecta Whisper, rasgos léxicos de la transcripción (vocabulario y
 * muletillas regionales) y el ritmo/entonación medidos. Devuelve top-3 con
 * confianza 0–1 que suma 1; la persona puede corregirla y su corrección es
 * la que se guarda en el perfil.
 */
object VoiceAnalysis {

    data class Pitch(val medianHz: Float, val p10Hz: Float, val p90Hz: Float, val voicedRatio: Float)

    data class Rhythm(val syllablesPerSec: Float, val pauseRatio: Float, val meanPauseMs: Int)

    data class AccentGuess(val code: String, val confidence: Float)

    data class Profile(
        val name: String,
        val consent: Boolean,
        val language: String,
        val transcript: String,
        val accentTop3: List<AccentGuess>,
        val accentCorrected: String,
        val pitch: Pitch?,
        val rhythm: Rhythm?,
        val embedding: FloatArray,
        val voicedMs: Int,
        val createdMs: Long,
    ) {
        /** Acento que vale: la corrección de la persona si la hay. */
        val accent: String get() = accentCorrected.ifBlank { accentTop3.firstOrNull()?.code ?: "" }
    }

    // ------------------------------------------------------------------ F0
    /**
     * F0 por autocorrelación normalizada en ventanas de 40 ms cada 20 ms,
     * rango 60–400 Hz. Solo cuentan ventanas con energía y periodicidad
     * claras; si no hay suficientes, devuelve null (no inventa un tono).
     */
    fun pitch(samples16k: FloatArray, sampleRate: Int = 16000): Pitch? {
        val win = sampleRate * 40 / 1000
        val hop = sampleRate * 20 / 1000
        if (samples16k.size < win * 4) return null
        val minLag = sampleRate / 400
        val maxLag = sampleRate / 60
        val f0s = ArrayList<Float>()
        var windows = 0
        var start = 0
        while (start + win <= samples16k.size) {
            windows++
            var energy = 0.0
            for (i in start until start + win) energy += samples16k[i].toDouble() * samples16k[i]
            val rms = sqrt(energy / win)
            if (rms > 0.01) {
                var bestLag = -1; var bestCorr = 0.0
                // Energía de referencia para normalizar.
                var e0 = 0.0
                for (i in 0 until win - maxLag) { val v = samples16k[start + i].toDouble(); e0 += v * v }
                if (e0 > 0) {
                    val corrs = DoubleArray(maxLag + 1)
                    for (lag in minLag..maxLag) {
                        var num = 0.0; var e1 = 0.0
                        for (i in 0 until win - maxLag) {
                            val a = samples16k[start + i].toDouble()
                            val b = samples16k[start + i + lag].toDouble()
                            num += a * b; e1 += b * b
                        }
                        val corr = if (e1 > 0) num / sqrt(e0 * e1) else 0.0
                        corrs[lag] = corr
                        if (corr > bestCorr) { bestCorr = corr; bestLag = lag }
                    }
                    // Octava: el doble del periodo correlaciona casi igual que el
                    // periodo real; se elige el lag más corto que casi iguala al
                    // mejor (≥90 %) para no caer a la mitad de la frecuencia.
                    if (bestLag > 0 && bestCorr > 0.55) {
                        var chosen = bestLag
                        for (lag in minLag..bestLag) {
                            if (corrs[lag] >= bestCorr * 0.9) { chosen = lag; break }
                        }
                        f0s += sampleRate.toFloat() / chosen
                    }
                }
            }
            start += hop
        }
        if (f0s.size < 8) return null
        f0s.sort()
        fun pct(p: Float) = f0s[((f0s.size - 1) * p).toInt().coerceIn(0, f0s.size - 1)]
        return Pitch(pct(0.5f), pct(0.1f), pct(0.9f), f0s.size.toFloat() / windows.coerceAtLeast(1))
    }

    // ---------------------------------------------------------------- ritmo
    /**
     * Ritmo: sílabas aproximadas por picos de la envolvente de energía
     * (ventanas de 10 ms, suavizado y picos separados ≥90 ms) sobre el tiempo
     * con voz; pausas = tramos sin voz ≥250 ms entre voz.
     */
    fun rhythm(samples16k: FloatArray, sampleRate: Int = 16000): Rhythm? {
        val win = sampleRate / 100
        val frames = samples16k.size / win
        if (frames < 100) return null
        val env = FloatArray(frames)
        for (f in 0 until frames) {
            var e = 0.0
            for (i in f * win until (f + 1) * win) e += samples16k[i].toDouble() * samples16k[i]
            env[f] = sqrt(e / win).toFloat()
        }
        val peak = env.maxOrNull() ?: return null
        if (peak < 0.01f) return null
        val thresh = peak * 0.12f
        val voiced = BooleanArray(frames) { env[it] > thresh }
        val voicedFrames = voiced.count { it }
        if (voicedFrames < 50) return null
        // Suavizado (media móvil de 5) y picos locales con prominencia.
        val sm = FloatArray(frames) { f ->
            var s = 0f; var n = 0
            for (k in -2..2) { val j = f + k; if (j in 0 until frames) { s += env[j]; n++ } }
            s / n
        }
        // Candidatas: picos de envolvente (voz continua) y arranques de tramo
        // con voz tras silencio (ráfagas de envolvente plana no dan picos).
        // Se fusionan las que caen a <90 ms para no contar doble.
        val candidates = ArrayList<Int>()
        for (f in 2 until frames - 2) {
            if (!voiced[f]) continue
            if (sm[f] >= sm[f - 1] && sm[f] >= sm[f + 1] && sm[f] > sm[f - 2] && sm[f] > sm[f + 2] &&
                sm[f] > thresh * 1.6f) candidates += f
        }
        for (f in 0 until frames) {
            if (voiced[f] && (f == 0 || !voiced[f - 1])) candidates += f
        }
        candidates.sort()
        var syllables = 0; var lastCounted = -100
        for (f in candidates) {
            if (f - lastCounted >= 9) { syllables++; lastCounted = f }
        }
        // Pausas internas ≥250 ms.
        val first = voiced.indexOfFirst { it }; val last = voiced.indexOfLast { it }
        var pauses = 0; var pauseFrames = 0; var run = 0
        for (f in first..last) {
            if (!voiced[f]) run++ else { if (run >= 25) { pauses++; pauseFrames += run }; run = 0 }
        }
        val spanFrames = (last - first + 1).coerceAtLeast(1)
        val voicedSec = voicedFrames / 100f
        return Rhythm(
            syllablesPerSec = if (voicedSec > 0) syllables / voicedSec else 0f,
            pauseRatio = pauseFrames.toFloat() / spanFrames,
            meanPauseMs = if (pauses > 0) pauseFrames * 10 / pauses else 0,
        )
    }

    // ------------------------------------------------------------- similitud
    /** Similitud coseno entre dos embeddings (misma dimensión); 0 si no cuadra. */
    fun cosine(a: FloatArray, b: FloatArray): Float {
        if (a.isEmpty() || a.size != b.size) return 0f
        var dot = 0.0; var na = 0.0; var nb = 0.0
        for (i in a.indices) { dot += a[i].toDouble() * b[i]; na += a[i].toDouble() * a[i]; nb += b[i].toDouble() * b[i] }
        if (na <= 0 || nb <= 0) return 0f
        return (dot / sqrt(na * nb)).toFloat().coerceIn(-1f, 1f)
    }

    // ---------------------------------------------------------------- acento
    /** Variantes ofrecidas para corregir a mano, por idioma detectado. */
    fun accentOptions(language: String): List<String> = when (language.lowercase().substringBefore('-')) {
        "es" -> listOf("es-MX", "es-ES", "es-AR", "es-CO", "es-CL", "es-PE", "es-VE", "es-GT", "es-DO", "es-EC", "es-BO", "es-PY", "es-UY", "es-CR", "es-PA", "es-NI", "es-HN", "es-SV", "es-CU", "es-PR", "es-419")
        "en" -> listOf("en-US", "en-GB", "en-AU", "en-CA", "en-IN")
        "pt" -> listOf("pt-BR", "pt-PT")
        else -> listOf(language.ifBlank { "und" })
    }

    // Rasgos léxicos regionales (muletillas/vocabulario) sobre la transcripción.
    private val LEXICON: Map<String, List<String>> = mapOf(
        "es-MX" to listOf("órale", "ándale", "güey", "wey", "chido", "neta", "qué onda", "no manches", "ahorita", "platicar", "carro", "celular", "computadora", "manejar", "ahorita mismo"),
        "es-ES" to listOf("vale", "tío", "tía", "joder", "hostia", "mola", "ordenador", "móvil", "coche", "conducir", "vosotros", "quedada", "guay"),
        "es-AR" to listOf("che", "boludo", "laburo", "quilombo", "pibe", "mina", "auto", "computadora", "celular", "manejar", "vos", "tenés", "querés"),
        "es-CO" to listOf("parce", "parcero", "chimba", "bacano", "qué más", "sumercé", "carro", "celular", "computador"),
        "es-CL" to listOf("po", "cachai", "weón", "hueón", "fome", "auto", "celular", "computador", "manejar"),
        "es-PE" to listOf("pe", "causa", "chévere", "carro", "celular", "computadora"),
        "es-VE" to listOf("chamo", "chama", "pana", "chévere", "carro", "celular", "computadora"),
        "es-GT" to listOf("vos", "patojo", "chapín", "qué chilero", "carro", "celular", "computadora", "manejar"),
        "es-DO" to listOf("klk", "qué lo que", "tigueraje", "vaina", "carro", "celular", "computadora"),
        "es-EC" to listOf("chuta", "bacán", "carro", "celular", "computadora", "manejar"),
        "es-BO" to listOf("vos", "yapa", "carro", "celular", "computadora", "manejar"),
        "es-PY" to listOf("vos", "tenés", "querés", "nde", "auto", "celular", "computadora"),
        "es-UY" to listOf("vos", "tenés", "querés", "bo", "auto", "celular", "computadora", "manejar"),
        "es-CR" to listOf("pura vida", "mae", "tuanis", "carro", "celular", "computadora", "manejar"),
        "es-PA" to listOf("qué xopá", "xopá", "carro", "celular", "computadora", "manejar"),
        "es-NI" to listOf("vos", "tuani", "carro", "celular", "computadora", "manejar"),
        "es-HN" to listOf("vos", "catracho", "carro", "celular", "computadora", "manejar"),
        "es-SV" to listOf("vos", "chivo", "carro", "celular", "computadora", "manejar"),
        "es-CU" to listOf("asere", "qué bolá", "yuma", "carro", "celular", "computadora"),
        "es-PR" to listOf("wepa", "boricua", "carro", "celular", "computadora", "manejar"),
        "en-US" to listOf("gonna", "wanna", "y'all", "dude", "awesome", "cell phone", "truck", "apartment"),
        "en-GB" to listOf("mate", "cheers", "brilliant", "mobile", "lorry", "flat", "queue", "rubbish"),
        "en-AU" to listOf("mate", "arvo", "brekkie", "servo", "reckon"),
        "pt-BR" to listOf("você", "tá", "né", "celular", "carro", "ônibus"),
        "pt-PT" to listOf("telemóvel", "autocarro", "fixe", "giro"),
    )

    // Priores suaves por variante (sin rasgos, manda el orden más frecuente).
    private val PRIOR: Map<String, Float> = mapOf(
        "es-MX" to 3.0f, "es-419" to 2.2f, "es-CO" to 1.6f, "es-AR" to 1.5f, "es-ES" to 1.5f,
        "es-PE" to 1.2f, "es-VE" to 1.0f, "es-CL" to 1.0f, "es-GT" to 0.9f, "es-DO" to 0.8f,
        "es-EC" to 0.8f, "es-BO" to 0.6f, "es-PY" to 0.6f, "es-UY" to 0.7f, "es-CR" to 0.6f,
        "es-PA" to 0.5f, "es-NI" to 0.5f, "es-HN" to 0.6f, "es-SV" to 0.6f, "es-CU" to 0.7f, "es-PR" to 0.6f,
        "es-GT" to listOf("vos", "patojo", "chapín", "qué chilero", "carro", "celular", "computadora", "manejar"),
        "es-DO" to listOf("klk", "qué lo que", "tigueraje", "vaina", "carro", "celular", "computadora"),
        "es-EC" to listOf("chuta", "bacán", "carro", "celular", "computadora", "manejar"),
        "es-BO" to listOf("vos", "yapa", "carro", "celular", "computadora", "manejar"),
        "es-PY" to listOf("vos", "tenés", "querés", "nde", "auto", "celular", "computadora"),
        "es-UY" to listOf("vos", "tenés", "querés", "bo", "auto", "celular", "computadora", "manejar"),
        "es-CR" to listOf("pura vida", "mae", "tuanis", "carro", "celular", "computadora", "manejar"),
        "es-PA" to listOf("qué xopá", "xopá", "carro", "celular", "computadora", "manejar"),
        "es-NI" to listOf("vos", "tuani", "carro", "celular", "computadora", "manejar"),
        "es-HN" to listOf("vos", "catracho", "carro", "celular", "computadora", "manejar"),
        "es-SV" to listOf("vos", "chivo", "carro", "celular", "computadora", "manejar"),
        "es-CU" to listOf("asere", "qué bolá", "yuma", "carro", "celular", "computadora"),
        "es-PR" to listOf("wepa", "boricua", "carro", "celular", "computadora", "manejar"),
        "en-US" to 3.0f, "en-GB" to 1.8f, "en-AU" to 1.0f, "en-CA" to 1.0f, "en-IN" to 1.2f,
        "pt-BR" to 3.0f, "pt-PT" to 1.2f,
    )

    /** Nombre legible de la variante (país), nunca solo el código en la UI. */
    fun accentName(code: String): String = when (code) {
        "es-MX" -> "México"; "es-ES" -> "España"; "es-AR" -> "Argentina"; "es-CO" -> "Colombia"
        "es-CL" -> "Chile"; "es-PE" -> "Perú"; "es-VE" -> "Venezuela"; "es-GT" -> "Guatemala"
        "es-DO" -> "República Dominicana"; "es-EC" -> "Ecuador"; "es-BO" -> "Bolivia"
        "es-PY" -> "Paraguay"; "es-UY" -> "Uruguay"; "es-CR" -> "Costa Rica"; "es-PA" -> "Panamá"
        "es-NI" -> "Nicaragua"; "es-HN" -> "Honduras"; "es-SV" -> "El Salvador"; "es-CU" -> "Cuba"
        "es-PR" -> "Puerto Rico"; "es-419" -> "Latinoamérica (general)"
        "en-US" -> "Estados Unidos"; "en-GB" -> "Reino Unido"; "en-AU" -> "Australia"
        "en-CA" -> "Canadá"; "en-IN" -> "India"; "pt-BR" -> "Brasil"; "pt-PT" -> "Portugal"
        else -> code
    }

    /**
     * Acentos ordenados por cercanía real al análisis (fase 17): idioma de
     * Whisper + rasgos léxicos contados por ocurrencia + gramática regional
     * (voseo/vosotros/diminutivos) + prosodia medida (ritmo, pausas, rango
     * tonal). Heurística honesta: sin modelo de acento no hay certeza; las
     * confianzas suman 1 sobre TODAS las variantes y nunca llegan a 1.
     */
    fun accentRanked(language: String, transcript: String, rhythm: Rhythm? = null, pitch: Pitch? = null): List<AccentGuess> {
        val options = accentOptions(language)
        if (options.size == 1) return listOf(AccentGuess(options[0], 0.5f))
        val text = " " + transcript.lowercase() + " "
        val words = Regex("[a-záéíóúñü]+").findAll(text).map { it.value }.toList()
        val scores = HashMap<String, Float>()
        for (code in options) {
            var sc = ln((PRIOR[code] ?: 1.0f).toDouble()).toFloat() * 0.7f
            for (w in LEXICON[code].orEmpty()) {
                var idx = 0; var hits = 0
                while (true) { val j = text.indexOf(w, idx); if (j < 0) break; hits++; idx = j + w.length }
                if (hits > 0) sc += (if (w.contains(' ')) 1.8f else 1.2f) * minOf(hits, 3)
            }
            scores[code] = sc
        }
        fun add(code: String, v: Float) { if (code in scores) scores[code] = scores[code]!! + v }
        if (language.startsWith("es")) {
            // Gramática: voseo rioplatense/centroamericano, vosotros peninsular.
            val voseo = words.count { it in setOf("vos", "tenés", "querés", "podés", "sabés", "mirá", "vení") }
            if (voseo > 0) { add("es-AR", 1.4f); add("es-UY", 1.2f); add("es-PY", 1.0f)
                add("es-GT", 0.7f); add("es-NI", 0.7f); add("es-HN", 0.7f); add("es-SV", 0.7f); add("es-ES", -1.2f); add("es-MX", -0.8f) }
            val vosotros = words.count { it in setOf("vosotros", "os", "tenéis", "queréis", "podéis") }
            if (vosotros > 0) { add("es-ES", 2.2f); add("es-MX", -1.0f); add("es-419", -0.8f) }
            // Diminutivos frecuentes: rasgo andino/mexicano suave.
            val dim = words.count { it.endsWith("ito") || it.endsWith("ita") || it.endsWith("itos") || it.endsWith("itas") }
            if (dim >= 2) { add("es-MX", 0.4f); add("es-PE", 0.4f); add("es-BO", 0.4f); add("es-EC", 0.3f) }
            // Prosodia medida: solo empujones pequeños y documentados.
            if (rhythm != null) {
                if (rhythm.syllablesPerSec > 5.8f) { add("es-ES", 0.25f); add("es-CL", 0.2f) }
                if (rhythm.syllablesPerSec in 3.5f..5.0f) { add("es-MX", 0.15f); add("es-CO", 0.15f) }
                if (rhythm.pauseRatio > 0.35f) add("es-PE", 0.1f)
            }
            if (pitch != null && pitch.p90Hz - pitch.p10Hz > 90f) { add("es-MX", 0.15f); add("es-CO", 0.1f) }
        }
        val max = scores.values.maxOrNull() ?: 0f
        val exps = options.map { it to kotlin.math.exp((scores[it]!! - max).toDouble()).toFloat() }
        val sum = exps.sumOf { it.second.toDouble() }.toFloat().coerceAtLeast(1e-6f)
        return exps.map { AccentGuess(it.first, (it.second / sum).coerceAtMost(0.9f)) }
            .sortedByDescending { it.confidence }
    }

    /** Top-3 para el perfil guardado; la UI usa [accentRanked] completo. */
    fun accentTop3(language: String, transcript: String, rhythm: Rhythm? = null, pitch: Pitch? = null): List<AccentGuess> {
        val ranked = accentRanked(language, transcript, rhythm, pitch)
        val top = ranked.take(3)
        val t = top.sumOf { it.confidence.toDouble() }.toFloat()
        return if (t > 0 && top.size > 1) top.map { it.copy(confidence = it.confidence / t) } else top
    }

    // ---------------------------------------------------------------- perfil
    private fun esc(s: String): String = s.replace("\\", "\\\\").replace("\"", "\\\"")
        .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")

    /** JSON del perfil (sin el embedding, que va aparte en el ZIP). */
    fun profileJson(p: Profile): String {
        val top = p.accentTop3.joinToString(",") { "{\"code\":\"${esc(it.code)}\",\"confidence\":${"%.4f".format(java.util.Locale.ROOT, it.confidence)}}" }
        return "{" +
            "\"format\":\"micmask-voice-profile/1\"," +
            "\"name\":\"${esc(p.name)}\",\"consent\":${p.consent}," +
            "\"language\":\"${esc(p.language)}\",\"transcript\":\"${esc(p.transcript)}\"," +
            "\"accentTop3\":[$top],\"accentCorrected\":\"${esc(p.accentCorrected)}\",\"accent\":\"${esc(p.accent)}\"," +
            "\"accentNote\":\"probable (heuristica, sin modelo de acento); corregible\"," +
            "\"pitchMedianHz\":${p.pitch?.medianHz ?: 0f},\"pitchP10Hz\":${p.pitch?.p10Hz ?: 0f},\"pitchP90Hz\":${p.pitch?.p90Hz ?: 0f}," +
            "\"syllablesPerSec\":${p.rhythm?.syllablesPerSec ?: 0f},\"pauseRatio\":${p.rhythm?.pauseRatio ?: 0f},\"meanPauseMs\":${p.rhythm?.meanPauseMs ?: 0}," +
            "\"embeddingDim\":${p.embedding.size},\"embeddingModel\":\"CAM++ 3dspeaker_speech_campplus_sv_en_voxceleb_16k (sherpa-onnx)\"," +
            "\"voicedMs\":${p.voicedMs},\"createdMs\":${p.createdMs}}"
    }

    /** Embedding como texto (un float por línea), mismo espíritu que los .emb. */
    fun embeddingText(emb: FloatArray): String =
        emb.joinToString("\n") { "%.8f".format(java.util.Locale.ROOT, it) } + "\n"

    fun parseEmbedding(text: String): FloatArray =
        text.split(Regex("\\s+")).mapNotNull { it.toFloatOrNull() }.toFloatArray()

    /**
     * ZIP del perfil listo para guardar/compartir: perfil.json +
     * embedding.txt + LEEME.txt con el aviso honesto del acento probable.
     */
    fun profileZip(p: Profile): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            fun entry(name: String, text: String) {
                z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray(Charsets.UTF_8)); z.closeEntry()
            }
            entry("perfil.json", profileJson(p))
            entry("embedding.txt", embeddingText(p.embedding))
            entry("LEEME.txt",
                "Perfil de voz MicMask (fase 16)\n" +
                "Nombre: ${p.name}\nConsentimiento de la persona: ${if (p.consent) "si" else "no"}\n" +
                "Idioma (Whisper): ${p.language}\n" +
                "Acento probable: ${p.accent} (heuristica corregible, no es una certeza; no hay modelo de acento en el paquete)\n" +
                "Timbre: embedding CAM++ de ${p.embedding.size} dimensiones (embedding.txt)\n" +
                "Todo el analisis se hizo en el telefono, sin subir el audio.\n")
        }
        return out.toByteArray()
    }

    /** Nombre de archivo seguro para el ZIP del perfil. */
    fun zipFileName(name: String): String {
        val base = name.trim().lowercase()
            .replace(Regex("[^a-z0-9áéíóúñü]+"), "-").trim('-')
            .ifBlank { "voz" }.take(40)
        return "perfil-voz-$base.zip"
    }

    /** ¿El perfil se puede guardar? Nombre y consentimiento obligatorios. */
    fun canSave(name: String, consent: Boolean, embedding: FloatArray): Boolean =
        name.isNotBlank() && consent && embedding.isNotEmpty() && embedding.all { it.isFinite() && abs(it) < 1e6f }
}
