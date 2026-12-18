package com.taocrypt.micmask.samples

import android.content.Context
import com.taocrypt.micmask.AudioIo
import com.taocrypt.micmask.L
import com.taocrypt.micmask.ModelStore
import com.taocrypt.micmask.VcEngine
import com.taocrypt.micmask.tr
import micmask.core.RvcConfig
import micmask.core.Wav
import java.io.File
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Samples propios de la voz activa (fase 24, imagen 4): hablados y cantados,
 * referencia masculina y femenina, en 9 tonos (-16..+16 de 4 en 4) = 36 clips.
 *
 * Generación 100 % local y real, sin fingir nada:
 *  - La referencia NO es una grabación: es una frase/melodía sintetizada en el
 *    propio teléfono (armónicos ponderados por formantes vocálicos, contorno de
 *    f0, vibrato al cantar, ráfagas de ruido consonántico). Se documenta así en
 *    la interfaz.
 *  - Cada referencia se convierte con un [VcEngine] propio (mismo camino que
 *    MainViewModel.loadEngine/convert: [ModelStore.candidateDirs] +
 *    [RvcConfig] con pitchShift = tono) y se guarda como WAV 40 kHz.
 *  - Ojo honesto: [VcEngine] carga el modelo de conversión de archivos
 *    ([ModelStore.NET_G] + HuBERT + RMVPE); si faltan esos modelos base, o la
 *    voz activa no es RVC (MeanVC2) o no tiene archivos de voz, [check]
 *    devuelve el motivo y no se genera ni se simula ningún sample.
 *  - Caché por voz+tipo+sexo+tono en filesDir/voice-samples/<voz>/, con la
 *    calidad medida en un archivo lateral .q junto a cada WAV.
 *  - La calidad /5 se mide de la señal convertida real (RMS, recorte,
 *    silencios y correlación de envolvente con la referencia), fórmula pura en
 *    [qualityOf], testeable sin Android.
 */
object VoiceSamples {

    enum class Kind { SPEAKING, SINGING }
    enum class Sex { MALE, FEMALE }

    data class SampleKey(val kind: Kind, val sex: Sex, val pitch: Int)

    /** Un sample en caché: archivo WAV 40 kHz + calidad medida (null si aún no se pudo medir). */
    data class SampleInfo(val key: SampleKey, val file: File, val quality: Quality?, val durationMs: Long)

    /** Medidas reales de la señal convertida y nota resultante sobre 5. */
    data class Quality(
        val score: Float,          // 0..5
        val rmsDb: Float,          // nivel RMS en dBFS
        val clipRatio: Float,      // fracción de muestras en recorte (|x| >= 0.999)
        val silenceRatio: Float,   // fracción de tramas de 20 ms bajo -50 dBFS
        val envelopeCorr: Float,   // correlación de envolvente con la referencia (0..1)
    )

    class Cancelled : RuntimeException("voice samples cancelled")

    class Availability(val ready: Boolean, val reason: String?)

    class GenResult(val generated: Int, val cached: Int, val total: Int)

    val PITCHES = listOf(-16, -12, -8, -4, 0, 4, 8, 12, 16)
    const val REF_SR = 16000
    const val OUT_SR = 40000

    /** Los 36 clips en orden canónico: hablado M/F, cantado M/F, tono ascendente. */
    val KEYS: List<SampleKey> = Kind.entries.flatMap { k ->
        Sex.entries.flatMap { s -> PITCHES.map { p -> SampleKey(k, s, p) } }
    }
    val TOTAL: Int get() = KEYS.size

    // ------------------------------------------------------------ caché

    /** Nombre de carpeta seguro para un id de voz (los ids salen de nombres de archivo). */
    fun sanitizeVoice(voice: String): String =
        voice.map { if (it.isLetterOrDigit() || it == '.' || it == '-' || it == '_') it else '_' }
            .joinToString("").trim('.').ifEmpty { "_" }

    fun cacheDir(ctx: Context, voice: String): File =
        File(File(ctx.filesDir, "voice-samples"), sanitizeVoice(voice))

    private fun pitchToken(pitch: Int) = if (pitch < 0) "m${-pitch}" else "p$pitch"

    fun fileName(key: SampleKey): String =
        "${key.kind.name.lowercase()}_${key.sex.name.lowercase()}_${pitchToken(key.pitch)}.wav"

    fun fileFor(ctx: Context, voice: String, key: SampleKey): File =
        File(cacheDir(ctx, voice), fileName(key))

    private fun qualityFile(wav: File) = File(wav.parentFile, wav.name + ".q")

    /** Borra toda la caché de samples de una voz (para cuando se elimina la voz). */
    fun deleteForVoice(ctx: Context, voice: String): Boolean {
        if (voice.isBlank()) return false
        val dir = cacheDir(ctx, voice)
        if (!dir.exists()) return false
        val ok = dir.deleteRecursively()
        L.i("samples: borrada caché de voz $voice (${dir.absolutePath}) ok=$ok")
        return ok
    }

    /**
     * Samples ya en caché de la voz. Si falta el lateral .q (p. ej. borrado a
     * mano) la calidad se vuelve a medir del WAV real contra su referencia y se
     * reescribe el lateral; nunca se inventa una nota.
     */
    fun cached(ctx: Context, voice: String): Map<SampleKey, SampleInfo> {
        if (voice.isBlank()) return emptyMap()
        val out = LinkedHashMap<SampleKey, SampleInfo>()
        for (key in KEYS) {
            val f = fileFor(ctx, voice, key)
            if (!f.isFile || f.length() <= 44) continue
            var q = readQuality(f)
            // WAV propio: cabecera 44 B, PCM16 mono 40 kHz.
            var durMs = (f.length() - 44) / 2 * 1000L / OUT_SR
            if (q == null) {
                runCatching {
                    val w = Wav.read(f)
                    durMs = w.samples.size * 1000L / max(1, w.sampleRate)
                    q = qualityOf(w.samples, w.sampleRate, reference(key.kind, key.sex), REF_SR)
                    writeQuality(f, q!!)
                }.onFailure { L.w("samples: no se pudo medir ${f.name}: ${it.message}") }
            }
            out[key] = SampleInfo(key, f, q, durMs)
        }
        return out
    }

    private fun readQuality(wav: File): Quality? = runCatching {
        val p = qualityFile(wav).readText().trim().split(Regex("\\s+")).map { it.toFloat() }
        if (p.size < 5) null else Quality(p[0], p[1], p[2], p[3], p[4])
    }.getOrNull()

    private fun writeQuality(wav: File, q: Quality) {
        runCatching {
            qualityFile(wav).writeText(
                // Locale.US fijo: con coma decimal el lateral no se podría releer.
                "%.3f %.2f %.5f %.4f %.4f\n".format(java.util.Locale.US,
                    q.score, q.rmsDb, q.clipRatio, q.silenceRatio, q.envelopeCorr)
            )
        }
    }

    /** Mejor sample (mayor calidad medida) de un grupo tipo+sexo, o null si ninguno tiene nota. */
    fun bestInGroup(samples: Map<SampleKey, SampleInfo>, kind: Kind, sex: Sex): SampleKey? =
        samples.values.filter { it.key.kind == kind && it.key.sex == sex && it.quality != null }
            .maxByOrNull { it.quality!!.score }?.key

    // ------------------------------------------------------------ disponibilidad

    /**
     * ¿Se pueden generar samples de verdad para esta voz? Sin voz activa, con
     * voz MeanVC2 (no RVC), sin archivos de la voz o sin modelos base
     * (HuBERT/RMVPE/net_g de conversión) devuelve el motivo honesto.
     */
    fun check(ctx: Context, voice: String): Availability {
        if (voice.isBlank()) return Availability(false, tr("界面：No hay voz activa. Elige una voz RVC para generar sus samples."))
        if (ModelStore.isMv2(ctx, voice)) return Availability(false,
            tr("界面：La voz activa es de huella vocal (MeanVC2), no RVC: los samples por tono necesitan una voz RVC."))
        if (ModelStore.voiceFiles(ctx, voice).none { it.name.endsWith(".onnx") }) return Availability(false,
            tr("界面：La voz activa no tiene modelo RVC instalado; no se pueden generar samples."))
        val missing = listOf(ModelStore.HUBERT, ModelStore.RMVPE, ModelStore.NET_G)
            .filter { ModelStore.locate(ctx, it) == null }
        if (missing.isNotEmpty()) return Availability(false,
            tr("界面：Faltan modelos base para convertir ({0}); descarga HuBERT, RMVPE y el modelo de conversión y vuelve.", missing.joinToString(", ")))
        return Availability(true, null)
    }

    // ------------------------------------------------------------ generación

    /**
     * Genera los samples que falten de [voice] (los cacheados se respetan).
     * Bloqueante: llamar fuera del hilo principal. [onProgress] recibe
     * (hechos, 36, clave en curso) y [isCancelled] se consulta entre clips y
     * dentro de cada conversión (vía el callback de progreso de VcEngine, igual
     * que la cancelación de conversión de archivos de MainViewModel).
     */
    /** Orden útil: tono 0 primero en cada grupo, luego ±4, ±8, ±12, ±16. */
    fun generationOrder(missing: List<SampleKey>): List<SampleKey> =
        missing.sortedWith(compareBy({ it.kind.ordinal }, { it.sex.ordinal },
            { kotlin.math.abs(it.pitch) }, { it.pitch }))

    /** ETA real desde el ritmo medido en esta corrida; null sin muestras aún. */
    fun etaMs(elapsedMs: Long, generatedThisRun: Int, remaining: Int): Long? =
        if (generatedThisRun <= 0 || remaining <= 0) null
        else elapsedMs * remaining / generatedThisRun

    /** Grupos de análisis: 4 referencias, no 36 (el tono no cambia HuBERT/RMVPE). */
    fun analysisGroups(missing: List<SampleKey>): Int =
        missing.map { it.kind to it.sex }.distinct().size

    fun generate(
        ctx: Context,
        voice: String,
        isCancelled: () -> Boolean = { false },
        onProgress: (done: Int, total: Int, current: SampleKey?, etaMs: Long?) -> Unit = { _, _, _, _ -> },
        onSample: (SampleKey) -> Unit = {},
    ): GenResult {
        val av = check(ctx, voice)
        if (!av.ready) throw IllegalStateException(av.reason)
        val dir = cacheDir(ctx, voice).also { it.mkdirs() }
        // Reanudar: lo ya generado se conserva y no se regenera.
        val missing = generationOrder(KEYS.filter {
            fileFor(ctx, voice, it).let { f -> !(f.isFile && f.length() > 44) } })
        var done = TOTAL - missing.size
        val already = done
        onProgress(done, TOTAL, null, null)
        if (missing.isEmpty()) return GenResult(0, already, TOTAL)
        val hasIndex = ModelStore.locate(ctx, ModelStore.INDEX) != null
        val engine = VcEngine(ModelStore.candidateDirs(ctx))
        var generated = 0
        val tStart = System.currentTimeMillis()
        fun eta() = etaMs(System.currentTimeMillis() - tStart, generated, TOTAL - done)
        try {
            ModelStore.ensureExtractedFromAssets(ctx)
            engine.load(withIndex = hasIndex) { L.i("samples: $it") }
            // Una sola carga de sesiones y un solo análisis por referencia (4),
            // reutilizado en sus 9 tonos: antes HuBERT+índice+RMVPE iban 36 veces.
            for ((group, keys) in missing.groupBy { it.kind to it.sex }) {
                if (isCancelled()) throw Cancelled()
                val ref = reference(group.first, group.second)
                val refPre = AudioIo.preprocess16k(ref.copyOf())
                val baseCfg = RvcConfig(outSampleRate = OUT_SR, pitchShift = 0f,
                    indexRate = if (hasIndex) 0.3f else 0f, protect = 0.33f, sid = 0,
                    overlapFrames = 64, topK = 8, seed = 4242L)
                val prep = engine.prepare(refPre, baseCfg) { _, _ ->
                    if (isCancelled()) throw Cancelled() }
                for (key in keys) {
                    if (isCancelled()) throw Cancelled()
                    onProgress(done, TOTAL, key, eta())
                    val cfg = baseCfg.copy(pitchShift = key.pitch.toFloat(),
                        seed = 4242L + KEYS.indexOf(key))
                    val out = engine.convertPrepared(prep, cfg) { _, _ ->
                        if (isCancelled()) throw Cancelled() }
                    if (out.isEmpty()) throw IllegalStateException(
                        tr("界面：La conversión devolvió audio vacío para el tono {0}.", key.pitch))
                    val q = qualityOf(out, OUT_SR, ref, REF_SR)
                    var peak = 1e-9f
                    for (v in out) if (abs(v) > peak) peak = abs(v)
                    val dst = fileFor(ctx, voice, key)
                    val tmp = File(dir, dst.name + ".part")
                    try {
                        Wav.write(tmp, out, OUT_SR, peak = min(0.95f, peak))
                        if (dst.exists()) dst.delete()
                        if (!tmp.renameTo(dst)) { tmp.copyTo(dst, overwrite = true); tmp.delete() }
                    } catch (t: Throwable) { tmp.delete(); throw t }
                    writeQuality(dst, q)
                    generated++; done++
                    L.i("samples: $voice ${dst.name} calidad=${"%.2f".format(q.score)}/5 " +
                        "hechos=$done/$TOTAL etaMs=${eta()}")
                    onSample(key) // visible/reproducible en cuanto termina
                    onProgress(done, TOTAL, key, eta())
                }
            }
        } finally {
            runCatching { engine.close() }
        }
        return GenResult(generated, already, TOTAL)
    }

    // ------------------------------------------------------------ calidad medida

    /**
     * Nota /5 medida de la señal convertida, sin inventar:
     *  - nivel (30 %): RMS ideal -16 dBFS, cae linealmente a 0 a ±18 dB.
     *  - recorte (25 %): fracción de muestras |x|>=0.999; 5 % de recorte = 0.
     *  - silencios (20 %): tramas de 20 ms bajo -50 dBFS por encima de las de
     *    la referencia (+5 % de margen); 40 % de exceso = 0.
     *  - envolvente (25 %): correlación de Pearson entre envolventes RMS de
     *    20 ms de convertido y referencia, recortada a 0..1.
     * Señal vacía o prácticamente muda (RMS < -80 dBFS) = 0.
     */
    fun qualityOf(converted: FloatArray, convertedSr: Int, reference: FloatArray, referenceSr: Int): Quality {
        if (converted.isEmpty() || reference.isEmpty() || convertedSr <= 0 || referenceSr <= 0)
            return Quality(0f, -120f, 0f, 1f, 0f)
        var sumSq = 0.0; var clipped = 0
        for (s in converted) { sumSq += s.toDouble() * s; if (abs(s) >= 0.999f) clipped++ }
        val rms = sqrt(sumSq / converted.size)
        val rmsDb = if (rms > 0) (20 * log10(rms)).toFloat() else -120f
        val clipRatio = clipped.toFloat() / converted.size
        val envOut = envelope(converted, convertedSr)
        val envRef = envelope(reference, referenceSr)
        val silenceRatio = silenceOf(envOut)
        val corr = envelopeCorrelation(envOut, envRef)
        if (rms < 1e-4) return Quality(0f, rmsDb, clipRatio, silenceRatio, corr)
        val level = (1.0 - abs(rmsDb + 16f) / 18.0).coerceIn(0.0, 1.0)
        val clip = (1.0 - clipRatio * 20.0).coerceIn(0.0, 1.0)
        val excessSilence = max(0f, silenceRatio - silenceOf(envRef) - 0.05f)
        val silence = (1.0 - excessSilence * 2.5).coerceIn(0.0, 1.0)
        val score = 5.0 * (0.30 * level + 0.25 * clip + 0.20 * silence + 0.25 * corr)
        return Quality(score.toFloat().coerceIn(0f, 5f), rmsDb, clipRatio, silenceRatio, corr)
    }

    /** Envolvente RMS por tramas de 20 ms. */
    fun envelope(x: FloatArray, sampleRate: Int): FloatArray {
        val frame = max(1, sampleRate / 50)
        val n = max(1, x.size / frame)
        val out = FloatArray(n)
        for (i in 0 until n) {
            var acc = 0.0
            val a = i * frame; val b = min(x.size, a + frame)
            for (j in a until b) acc += x[j].toDouble() * x[j]
            out[i] = sqrt(acc / max(1, b - a)).toFloat()
        }
        return out
    }

    private fun silenceOf(env: FloatArray): Float =
        if (env.isEmpty()) 1f else env.count { it < 0.00316f }.toFloat() / env.size // -50 dBFS

    /** Correlación de Pearson de dos envolventes (se comparan las tramas comunes). */
    fun envelopeCorrelation(a: FloatArray, b: FloatArray): Float {
        val n = min(a.size, b.size)
        if (n < 3) return 0f
        var ma = 0.0; var mb = 0.0
        for (i in 0 until n) { ma += a[i]; mb += b[i] }
        ma /= n; mb /= n
        var cov = 0.0; var va = 0.0; var vb = 0.0
        for (i in 0 until n) {
            val da = a[i] - ma; val db = b[i] - mb
            cov += da * db; va += da * da; vb += db * db
        }
        if (va < 1e-12 || vb < 1e-12) return if (va < 1e-12 && vb < 1e-12) 1f else 0f
        // Envolvente prácticamente plana (tono continuo) frente a una con fraseo:
        // no sigue la forma de la referencia aunque Pearson dé un valor casual.
        val cvA = sqrt(va / n) / max(1e-9, abs(ma)); val cvB = sqrt(vb / n) / max(1e-9, abs(mb))
        if ((cvA < 0.02) != (cvB < 0.02)) return 0f
        return (cov / sqrt(va * vb)).toFloat().coerceIn(0f, 1f)
    }

    // ------------------------------------------------------------ referencias sintetizadas

    // Formantes vocálicos (F1,F2,F3 en Hz, voz masculina adulta de referencia).
    private val VOWELS = mapOf(
        'a' to doubleArrayOf(730.0, 1090.0, 2440.0),
        'e' to doubleArrayOf(530.0, 1840.0, 2480.0),
        'i' to doubleArrayOf(270.0, 2290.0, 3010.0),
        'o' to doubleArrayOf(570.0, 840.0, 2410.0),
        'u' to doubleArrayOf(300.0, 870.0, 2240.0),
    )

    private class Seg(
        val durSec: Double,
        val f0From: Double, val f0To: Double,   // Hz; 0 = silencio/ruido
        val vowel: Char = 'a',
        val amp: Double = 1.0,
        val noise: Double = 0.0,                  // nivel de ruido consonántico
        val vibrato: Boolean = false,
    )

    /**
     * Referencia generada localmente (no es una grabación): frase hablada con
     * sílabas vocálicas y contorno de entonación, o melodía cantada con vibrato,
     * en registro masculino (~110 Hz) o femenino (~210 Hz). Determinista.
     */
    fun reference(kind: Kind, sex: Sex): FloatArray {
        val base = if (sex == Sex.MALE) 110.0 else 210.0
        val segs = when (kind) {
            Kind.SPEAKING -> speakingSegs(base)
            Kind.SINGING -> singingSegs(base)
        }
        return render(segs, formantScale = if (sex == Sex.MALE) 1.0 else 1.15,
            attackSec = if (kind == Kind.SPEAKING) 0.015 else 0.06)
    }

    /** «Ho-la, es-ta es mi voz» abstracto: vocales + ruido consonántico + pausas. */
    private fun speakingSegs(base: Double): List<Seg> {
        fun syl(v: Char, from: Double, to: Double, dur: Double, noise: Double = 0.25) =
            Seg(dur, base * from, base * to, v, amp = 1.0, noise = noise)
        return listOf(
            Seg(0.06, 0.0, 0.0, amp = 0.0),
            syl('o', 1.00, 1.06, 0.24, noise = 0.10),
            syl('a', 1.08, 0.98, 0.30, noise = 0.35),
            Seg(0.16, 0.0, 0.0, amp = 0.0),
            syl('e', 1.04, 1.10, 0.22, noise = 0.45),
            syl('a', 1.12, 1.02, 0.26, noise = 0.40),
            Seg(0.10, 0.0, 0.0, amp = 0.0),
            syl('e', 1.00, 1.04, 0.20, noise = 0.20),
            syl('i', 1.10, 1.14, 0.24, noise = 0.45),
            syl('o', 1.06, 0.88, 0.42, noise = 0.35),
            Seg(0.08, 0.0, 0.0, amp = 0.0),
        )
    }

    /** Melodía cantada: escala mayor sube y baja, vocales sostenidas con vibrato. */
    private fun singingSegs(base: Double): List<Seg> {
        val notes = listOf(0, 4, 7, 12, 7, 4, 2, 0)
        val vowels = listOf('a', 'o', 'a', 'o', 'a', 'e', 'o', 'a')
        val out = ArrayList<Seg>()
        out += Seg(0.05, 0.0, 0.0, amp = 0.0)
        notes.forEachIndexed { i, semis ->
            val f = base * 2.0.pow(semis / 12.0)
            val last = i == notes.lastIndex
            out += Seg(if (last) 0.62 else 0.40, f, f, vowels[i], amp = 1.0, noise = 0.02, vibrato = true)
        }
        out += Seg(0.06, 0.0, 0.0, amp = 0.0)
        return out
    }

    private fun render(segs: List<Seg>, formantScale: Double, attackSec: Double): FloatArray {
        val total = segs.sumOf { (it.durSec * REF_SR).toInt() }
        val out = FloatArray(total)
        var phase = 0.0
        var pos = 0
        var lcg = 0x2545F491L // ruido determinista
        fun noise(): Double {
            lcg = lcg * 6364136223846793005L + 1442695040888963407L
            return ((lcg ushr 33).toDouble() / (1L shl 31)) - 1.0
        }
        var prevNoise = 0.0
        for (seg in segs) {
            val n = (seg.durSec * REF_SR).toInt()
            val formants = VOWELS[seg.vowel]!!.map { it * formantScale }
            val attack = max(1, (attackSec * REF_SR).toInt())
            for (i in 0 until n) {
                val t = if (n > 1) i.toDouble() / (n - 1) else 0.0
                val env = min(1.0, min(i, n - 1 - i).toDouble() / attack).coerceIn(0.0, 1.0)
                var v = 0.0
                if (seg.f0From > 0 && seg.amp > 0) {
                    var f0 = seg.f0From + (seg.f0To - seg.f0From) * t
                    if (seg.vibrato && i > REF_SR / 12)
                        f0 *= 1.0 + 0.006 * sin(2 * PI * 5.5 * i / REF_SR)
                    phase += 2 * PI * f0 / REF_SR
                    val harmonics = min(40, (7500 / f0).toInt())
                    for (h in 1..harmonics) {
                        val f = h * f0
                        var g = 0.15
                        val weights = doubleArrayOf(1.0, 0.6, 0.3)
                        for (k in formants.indices) {
                            val d = ln(f / formants[k]) / 0.35
                            g += weights[k] * exp(-0.5 * d * d)
                        }
                        v += g / h.toDouble().pow(0.7) * sin(h * phase)
                    }
                    v *= 0.30 * seg.amp
                }
                if (seg.noise > 0) {
                    // Ruido consonántico: más fuerte al inicio de la sílaba, paso alto simple.
                    val nz = noise()
                    val hp = nz - prevNoise; prevNoise = nz
                    val onset = if (seg.f0From > 0) exp(-i.toDouble() / (0.05 * REF_SR)) else 1.0
                    v += seg.noise * 0.18 * onset * hp
                }
                if (pos < total) out[pos++] = (v * env).toFloat()
            }
        }
        // Normaliza a pico 0.8 para que HuBERT/RMVPE reciban nivel sano.
        var peak = 1e-9f
        for (s in out) if (abs(s) > peak) peak = abs(s)
        val gain = 0.8f / peak
        for (i in out.indices) out[i] *= gain
        return out
    }
}
