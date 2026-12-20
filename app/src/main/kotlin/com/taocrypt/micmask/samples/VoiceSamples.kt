package com.taocrypt.micmask.samples

import android.content.Context
import com.taocrypt.micmask.AudioIo
import com.taocrypt.micmask.L
import com.taocrypt.micmask.ModelStore
import com.taocrypt.micmask.LiveRvc
import com.taocrypt.micmask.Prefs
import com.taocrypt.micmask.VoiceCfg
import com.taocrypt.micmask.gen.GenCache
import com.taocrypt.micmask.gen.GenMode
import com.taocrypt.micmask.gen.GenRoute
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.tts.ChatterboxProvider
import com.taocrypt.micmask.tts.PiperProvider
import com.taocrypt.micmask.tts.PocketProvider
import com.taocrypt.micmask.tts.SystemTtsProvider
import com.taocrypt.micmask.tts.TtsProvider
import micmask.core.Resampler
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
 *  - No. 36 (causa de la robotización): antes se convertía con [ModelStore.NET_G]
 *    + [ModelStore.INDEX], el sintetizador/índice GENÉRICOS de archivo (otra
 *    voz), no con el modelo de la voz activa; por eso Toji sonaba robotizado
 *    en la app y natural en voice-models (servidor: modelo+índice propios).
 *    Ahora cada referencia se convierte con [LiveRvc.offline] y
 *    [ModelStore.engineLocate] de ESTA voz (su sintetizador stream 48 kHz y su
 *    índice propios, HuBERT+RMVPE), mismo camino que texto→voz clonada, y se
 *    guarda como WAV 48 kHz. Sin FX extra: formante/RMS/phase-lock/denoise
 *    apagados y vocoder ORT de grafo completo (sin NEON fp16 ni NPU).
 *  - Si faltan HuBERT/RMVPE, o la voz activa no es RVC (MeanVC2) o no tiene
 *    sintetizador propio, [check] devuelve el motivo y no se genera ni se
 *    simula ningún sample. Ya NO se exige el NET_G genérico.
 *  - Caché v3 por voz+tipo+sexo+tono en filesDir/voice-samples-v3/<voz>/, con la
 *    calidad medida en un archivo lateral .q junto a cada WAV.
 *  - La calidad /5 se mide de la señal convertida real (RMS, recorte,
 *    silencios y correlación de envolvente con la referencia), fórmula pura en
 *    [qualityOf], testeable sin Android.
 */
object VoiceSamples {

    enum class Kind { SPEAKING, SINGING }
    enum class Sex { MALE, FEMALE }

    data class SampleKey(val kind: Kind, val sex: Sex, val pitch: Int)

    /** Un sample en caché: archivo WAV 48 kHz + calidad medida (null si aún no se pudo medir). */
    data class SampleInfo(val key: SampleKey, val file: File, val quality: Quality?, val durationMs: Long)

    /** Medidas reales de la señal convertida y nota resultante sobre 5. */
    data class Quality(
        val score: Float,          // 0..5
        val rmsDb: Float,          // nivel RMS en dBFS
        val clipRatio: Float,      // fracción de muestras en recorte (|x| >= 0.999)
        val silenceRatio: Float,   // fracción de tramas de 20 ms bajo -50 dBFS
        val envelopeCorr: Float,   // correlación de envolvente con la referencia (0..1)
        val clarity: Float = 0f,   // inteligibilidad estimada 0..5 (No. 35, no es escucha humana)
    )

    /** Calibración elegida por A/B para esta voz (No. 35). */
    data class Calibration(val indexRate: Float, val protect: Float, val overlapFrames: Int,
                           val clarity: Float, val referenceSource: String)

    class Cancelled : RuntimeException("voice samples cancelled")

    class Availability(val ready: Boolean, val reason: String?)

    class GenResult(val generated: Int, val cached: Int, val total: Int)

    val PITCHES = listOf(-16, -12, -8, -4, 0, 4, 8, 12, 16)
    const val REF_SR = 16000
    const val OUT_SR = 48000 // LiveRvc.SR: sintetizador propio de la voz, sin remuestreo de salida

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

    /**
     * No. 41: la caché de samples es por modo. Calidad conserva la ruta
     * histórica v3 (lo ya generado se reutiliza); Velocidad va aparte
     * porque su resultado es otro (menos pasos) y no debe pisarlo.
     */
    fun cacheDir(ctx: Context, voice: String, mode: GenMode = GenMode.QUALITY): File =
        File(File(ctx.filesDir, "voice-samples-v3"),
            // No. 58: huella del id exacto, como OfficialSamples; dos
            // voces que saneaban igual compartían caché local.
            OfficialSamples.voiceDirName(voice) +
                if (mode == GenMode.SPEED) "__speed" else "")

    private fun legacyCacheDir(ctx: Context, voice: String, mode: GenMode): File =
        File(File(ctx.filesDir, "voice-samples-v3"),
            sanitizeVoice(voice) + if (mode == GenMode.SPEED) "__speed" else "")

    /**
     * Huella de la caché de samples de esta voz y modo: archivos del
     * modelo (nombre, tamaño y fecha), índice propio, ajustes del usuario
     * y modo. Si algo cambia, la huella cambia y lo guardado se invalida
     * en vez de reutilizarse como si fuera lo mismo.
     */
    fun fingerprint(ctx: Context, voice: String, mode: GenMode): String {
        val prefs = Prefs.main(ctx)
        val own = if (prefs.getBoolean(VoiceCfg.KEY_ENABLED, false))
            VoiceCfg.decode(prefs.getString(VoiceCfg.key(voice), null)) else null
        val parts = mutableListOf(
            "samples-v3-41", voice, mode.name,
            "index=${own?.index ?: prefs.getFloat("ai_index", 0.3f)}",
            "protect=${own?.protect ?: prefs.getFloat("ai_protect", 0.33f)}",
            "hasIndex=${ModelStore.hasIndex(ctx, voice)}",
        )
        ModelStore.voiceFiles(ctx, voice)
            .sortedBy { it.name }
            .forEach { parts += "${it.name}:${it.length()}:${it.lastModified()}" }
        return GenCache.store(ctx).fingerprint(parts)
    }

    private fun fingerprintFile(ctx: Context, voice: String, mode: GenMode) =
        File(cacheDir(ctx, voice, mode), "fingerprint.txt")

    private fun pitchToken(pitch: Int) = if (pitch < 0) "m${-pitch}" else "p$pitch"

    fun fileName(key: SampleKey): String =
        "${key.kind.name.lowercase()}_${key.sex.name.lowercase()}_${pitchToken(key.pitch)}.wav"

    fun fileFor(ctx: Context, voice: String, key: SampleKey, mode: GenMode = GenMode.QUALITY): File =
        File(cacheDir(ctx, voice, mode), fileName(key))

    private fun qualityFile(wav: File) = File(wav.parentFile, wav.name + ".q")

    /** Borra toda la caché de samples de una voz (para cuando se elimina la voz). */
    fun deleteForVoice(ctx: Context, voice: String): Boolean {
        if (voice.isBlank()) return false
        // v3 (No. 36, modelo propio) + v2/v1 robotizadas: borrar todas sin residuos.
        val dirs = listOf(cacheDir(ctx, voice), cacheDir(ctx, voice, GenMode.SPEED),
            legacyCacheDir(ctx, voice, GenMode.QUALITY),
            legacyCacheDir(ctx, voice, GenMode.SPEED),
            File(File(ctx.filesDir, "voice-samples-v2"), sanitizeVoice(voice)),
            File(File(ctx.filesDir, "voice-samples"), sanitizeVoice(voice)))
        var ok = true; var existed = false
        for (dir in dirs) if (dir.exists()) { existed = true; ok = dir.deleteRecursively() && ok }
        L.i("samples: borrada caché de voz $voice ok=$ok")
        return existed && ok
    }

    /** Resumen A/B guardado junto a la caché v3, o null si aún no se calibró. */
    fun calibration(ctx: Context, voice: String, mode: GenMode = GenMode.QUALITY): Calibration? = runCatching {
        val p = File(cacheDir(ctx, voice, mode), "calibration.txt").readText().trim().split(Regex("\\s+"), limit = 5)
        if (p.size < 5) null else Calibration(p[0].toFloat(), p[1].toFloat(), p[2].toInt(), p[3].toFloat(), p[4])
    }.getOrNull()

    private fun writeCalibration(ctx: Context, voice: String, c: Calibration, mode: GenMode = GenMode.QUALITY) {
        runCatching { File(cacheDir(ctx, voice, mode), "calibration.txt").writeText(
            "%.3f %.3f %d %.3f %s\n".format(java.util.Locale.US, c.indexRate, c.protect,
                c.overlapFrames, c.clarity, c.referenceSource)) }
    }

    /**
     * Samples ya en caché de la voz. Si falta el lateral .q (p. ej. borrado a
     * mano) la calidad se vuelve a medir del WAV real contra su referencia y se
     * reescribe el lateral; nunca se inventa una nota.
     */
    fun cached(ctx: Context, voice: String, mode: GenMode = GenMode.QUALITY): Map<SampleKey, SampleInfo> {
        if (voice.isBlank()) return emptyMap()
        // Huella distinta (modelo/ajustes/modo cambiados): lo guardado ya
        // no es «exactamente lo mismo» y no se entrega como caché válida.
        val stored = runCatching { fingerprintFile(ctx, voice, mode).readText().trim() }
            .getOrNull()
        // No. 58: sin huella o con huella distinta no se entrega nada.
        // Antes, una caché sin huella (modelo cambiado, otra voz con el
        // mismo nombre) se reproducía como si fuera de esta voz.
        if (stored != fingerprint(ctx, voice, mode)) {
            L.i("samples: huella ausente/distinta para $voice/$mode, caché invalidada")
            return emptyMap()
        }
        val out = LinkedHashMap<SampleKey, SampleInfo>()
        for (key in KEYS) {
            val f = fileFor(ctx, voice, key, mode)
            if (!f.isFile || f.length() <= 44 || !isWavFile(f)) continue
            var q = readQuality(f)
            // WAV propio: cabecera 44 B, PCM16 mono 48 kHz.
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

    /** Cabecera RIFF/WAVE real; un parcial o corrupto no se ofrece. */
    fun isWavFile(f: File): Boolean = runCatching {
        f.inputStream().use { ins ->
            val h = ByteArray(12); var n = 0
            while (n < 12) { val r = ins.read(h, n, 12 - n); if (r < 0) break; n += r }
            n == 12 && String(h, 0, 4, Charsets.US_ASCII) == "RIFF" &&
                String(h, 8, 4, Charsets.US_ASCII) == "WAVE"
        }
    }.getOrDefault(false)

    private fun readQuality(wav: File): Quality? = runCatching {
        val p = qualityFile(wav).readText().trim().split(Regex("\\s+")).map { it.toFloat() }
        if (p.size < 5) null else Quality(p[0], p[1], p[2], p[3], p[4], p.getOrElse(5) { 0f })
    }.getOrNull()

    private fun writeQuality(wav: File, q: Quality) {
        runCatching {
            qualityFile(wav).writeText(
                // Locale.US fijo: con coma decimal el lateral no se podría releer.
                "%.3f %.2f %.5f %.4f %.4f %.3f\n".format(java.util.Locale.US,
                    q.score, q.rmsDb, q.clipRatio, q.silenceRatio, q.envelopeCorr, q.clarity)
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
        val missing = listOf(ModelStore.HUBERT, ModelStore.RMVPE)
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
     * entre clips (cada conversión dura segundos; la cancelación no corta
     * un clip a medias para no dejar el motor en mal estado).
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
        mode: GenMode = GenMode.QUALITY,
        isCancelled: () -> Boolean = { false },
        onProgress: (done: Int, total: Int, current: SampleKey?, etaMs: Long?) -> Unit = { _, _, _, _ -> },
        onSample: (SampleKey) -> Unit = {},
    ): GenResult {
        val av = check(ctx, voice)
        if (!av.ready) throw IllegalStateException(av.reason)
        val dir = cacheDir(ctx, voice, mode).also { it.mkdirs() }
        // Huella: si el modelo o los ajustes cambiaron desde que se guardó,
        // se invalida todo lo de esta voz/modo y se genera de nuevo; si es
        // la misma, lo cacheado se entrega sin reprocesar.
        val fp = fingerprint(ctx, voice, mode)
        val storedFp = runCatching { fingerprintFile(ctx, voice, mode).readText().trim() }
            .getOrNull()
        if (storedFp != fp) {
            // Incluye caché sin huella: procedencia desconocida, no se
            // reutiliza como si fuera de este modelo.
            L.i("samples: huella ausente/distinta para $voice/$mode, regenerando desde cero")
            dir.listFiles()?.forEach { it.deleteRecursively() }
        }
        runCatching { fingerprintFile(ctx, voice, mode).writeText(fp) }
        // Reanudar: lo ya generado se conserva y no se regenera.
        val missing = generationOrder(KEYS.filter {
            fileFor(ctx, voice, it, mode).let { f -> !(f.isFile && f.length() > 44) } })
        var done = TOTAL - missing.size
        val already = done
        onProgress(done, TOTAL, null, null)
        if (missing.isEmpty()) return GenResult(0, already, TOTAL)
        // No. 36: índice PROPIO de la voz, no el genérico de archivo.
        val hasIndex = ModelStore.hasIndex(ctx, voice)
        // Motor de la voz activa (su sintetizador stream + su índice), igual
        // que texto→voz clonada; antes VcEngine usaba NET_G/INDEX genéricos.
        val engine = LiveRvc { canon -> ModelStore.engineLocate(ctx, voice, canon) }
        var generated = 0
        val tStart = System.currentTimeMillis()
        fun eta() = etaMs(System.currentTimeMillis() - tStart, generated, TOTAL - done)
        // Misma entrada para A/B y para los 36: referencia normalizada a 48 kHz.
        fun toPcm48(ref16: FloatArray): ShortArray {
            val at48 = Resampler.convert(normalizeReference(ref16), REF_SR, OUT_SR)
            return ShortArray(at48.size) { i -> (at48[i].coerceIn(-1f, 1f) * 32767f).toInt().toShort() }
        }
        fun convert(pcm48: ShortArray, pitch: Int, cand: Calibration): FloatArray {
            if (isCancelled()) throw Cancelled()
            engine.semis = pitch.toFloat()
            engine.indexRate = cand.indexRate
            engine.protect = cand.protect
            val conv = engine.offline(pcm48) { }
            return cleanOutput(FloatArray(conv.size) { conv[it] / 32768f })
        }
        try {
            ModelStore.ensureExtractedFromAssets(ctx)
            engine.pickCache = File(ctx.filesDir, "pick_samples_${sanitizeVoice(voice)}.txt")
            // No. 41 modo: Calidad = vocoder ORT de grafo completo (1) y
            // bloque estándar; Velocidad = vocoder automático (el más
            // rápido medido en el teléfono) y bloque ahorrador 0,5 s.
            // Sin FX extra en ambos; puerta al mínimo, denoise apagado.
            engine.setVocoder(mode.vocoder)
            engine.tune(mode.tier, -80f, LiveRvc.FEAT_THREADS, LiveRvc.SYN_THREADS)
            engine.rmsFollow = 0f; engine.formant = 0f; engine.phaseLock = false
            engine.denoiseIn = false; engine.denoiseOut = false
            engine.setGate(-80f)
            engine.load({ L.i("samples: $it") })
            L.i("samples No.36 voz=$voice modeloPropio=true indicePropio=$hasIndex sr=$OUT_SR vocoder=ORT")
            // A/B mismo input/settings: solo cambian índice/protección del
            // candidato, en tono 0 del primer grupo; la sonda ganadora se
            // reutiliza como ese sample (no se convierte dos veces).
            val groups = missing.groupBy { it.kind to it.sex }
            val refs = LinkedHashMap<Pair<Kind, Sex>, Pair<FloatArray, String>>()
            for (g in groups.keys) refs[g] = referenceFor(ctx, g.first, g.second, isCancelled)
            val prefs = Prefs.main(ctx)
            val own = if (prefs.getBoolean(VoiceCfg.KEY_ENABLED, false))
                VoiceCfg.decode(prefs.getString(VoiceCfg.key(voice), null)) else null
            val userIndex = own?.index ?: prefs.getFloat("ai_index", 0.3f)
            val userProtect = own?.protect ?: prefs.getFloat("ai_protect", 0.33f)
            // Velocidad: un solo candidato, sin sondas A/B (menos pasos).
            val candidates = calibrationCandidates(userIndex, userProtect, hasIndex)
                .take(mode.abCandidates)
            val firstGroup = groups.keys.first()
            val (firstRef, firstSource) = refs[firstGroup]!!
            val firstPcm = toPcm48(firstRef)
            var chosen = candidates.first(); var chosenClarity = -1f
            var chosenProbe: FloatArray? = null
            for (cand in candidates) {
                val probe = convert(firstPcm, 0, cand)
                val clarity = clarityOf(probe, OUT_SR, firstRef, REF_SR)
                L.i("samples A/B $voice idx=${cand.indexRate} protect=${cand.protect} " +
                    "claridad=${"%.2f".format(clarity)}/5 ref=$firstSource")
                if (clarity > chosenClarity) {
                    chosenClarity = clarity; chosen = cand; chosenProbe = probe
                }
            }
            writeCalibration(ctx, voice, Calibration(chosen.indexRate, chosen.protect,
                chosen.overlapFrames, chosenClarity.coerceAtLeast(0f), firstSource), mode)
            for ((group, keys) in groups) {
                if (isCancelled()) throw Cancelled()
                val (ref, _) = refs[group]!!
                val pcm = if (group == firstGroup) firstPcm else toPcm48(ref)
                for (key in keys) {
                    if (isCancelled()) throw Cancelled()
                    onProgress(done, TOTAL, key, eta())
                    val out = if (group == firstGroup && key.pitch == 0 && chosenProbe != null)
                        chosenProbe!! else convert(pcm, key.pitch, chosen)
                    if (out.isEmpty()) throw IllegalStateException(
                        tr("界面：La conversión devolvió audio vacío para el tono {0}.", key.pitch))
                    val q = qualityOf(out, OUT_SR, ref, REF_SR)
                    var peak = 1e-9f
                    for (v in out) if (abs(v) > peak) peak = abs(v)
                    val dst = fileFor(ctx, voice, key, mode)
                    val tmp = File(dir, dst.name + ".part")
                    try {
                        Wav.write(tmp, out, OUT_SR, peak = min(0.89f, peak))
                        if (dst.exists()) dst.delete()
                        if (!tmp.renameTo(dst)) { tmp.copyTo(dst, overwrite = true); tmp.delete() }
                    } catch (t: Throwable) { tmp.delete(); throw t }
                    writeQuality(dst, q)
                    generated++; done++
                    L.i("samples: $voice ${dst.name} calidad=${"%.2f".format(q.score)}/5 " +
                        "claridad=${"%.2f".format(q.clarity)}/5 hechos=$done/$TOTAL etaMs=${eta()}")
                    onSample(key)
                    onProgress(done, TOTAL, key, eta())
                }
            }
        } finally {
            runCatching { engine.release() }
        }
        // Ritmo real medido para el aviso honesto de la próxima vez.
        if (generated > 0) GenCache.recordRate(ctx, GenRoute.SAMPLES, mode,
            System.currentTimeMillis() - tStart, generated)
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
        if (rms < 1e-4) return Quality(0f, rmsDb, clipRatio, silenceRatio, corr, 0f)
        val level = (1.0 - abs(rmsDb + 16f) / 18.0).coerceIn(0.0, 1.0)
        val clip = (1.0 - clipRatio * 20.0).coerceIn(0.0, 1.0)
        val excessSilence = max(0f, silenceRatio - silenceOf(envRef) - 0.05f)
        val silence = (1.0 - excessSilence * 2.5).coerceIn(0.0, 1.0)
        val clarity = clarityOf(converted, convertedSr, reference, referenceSr)
        // La claridad manda: una señal con buen nivel pero distorsionada ya no
        // puede salir con 4.5/5 como en el vídeo de Toji.
        val score = 5.0 * (0.18 * level + 0.17 * clip + 0.15 * silence + 0.20 * corr) +
            0.30 * clarity
        return Quality(score.toFloat().coerceIn(0f, 5f), rmsDb, clipRatio, silenceRatio, corr, clarity)
    }


    /** Candidatos A/B: ajuste del usuario, claridad y timbre. Sin índice, índice 0. */
    fun calibrationCandidates(userIndex: Float, userProtect: Float, hasIndex: Boolean): List<Calibration> {
        fun c(i: Float, p: Float) = Calibration(
            if (hasIndex) i.coerceIn(0f, 1f) else 0f, p.coerceIn(0f, 0.5f), 5, 0f, "") // 5 tramas = crossfade 50 ms de LiveRvc
        return listOf(c(userIndex, userProtect), c(0.18f, 0.42f), c(0.45f, 0.25f))
            .distinctBy { "%.3f/%.3f".format(java.util.Locale.US, it.indexRate, it.protect) }
    }

    /** Tonos útiles recomendados; las 9 opciones siguen disponibles. */
    fun recommendedPitch(pitch: Int): Boolean = abs(pitch) <= 8

    /** Normaliza por RMS (-18 dBFS) con techo de pico 0.80, sin aplastar a 0.95. */
    fun normalizeReference(x: FloatArray): FloatArray {
        if (x.isEmpty()) return x
        val out = x.copyOf(); var mean = 0.0
        for (v in out) mean += v; mean /= out.size
        var sum = 0.0; var peak = 1e-9
        for (i in out.indices) { out[i] = (out[i] - mean).toFloat()
            sum += out[i].toDouble() * out[i]; peak = max(peak, abs(out[i]).toDouble()) }
        val rms = sqrt(sum / out.size)
        val gain = min(0.126 / max(rms, 1e-9), 0.80 / peak)
        for (i in out.indices) out[i] = (out[i] * gain).toFloat()
        return out
    }

    /** Quita DC, limita suave y funde extremos: sin recorte duro al guardar. */
    fun cleanOutput(x: FloatArray): FloatArray {
        if (x.isEmpty()) return x
        val out = x.copyOf(); var mean = 0.0
        for (v in out) mean += v; mean /= out.size
        var peak = 1e-9
        for (i in out.indices) { out[i] = (out[i] - mean).toFloat(); peak = max(peak, abs(out[i]).toDouble()) }
        val gain = if (peak > 0.89) 0.89 / peak else 1.0
        val fade = min(out.size / 2, OUT_SR / 200)
        for (i in out.indices) {
            var g = gain
            if (fade > 0 && i < fade) g *= i.toDouble() / fade
            if (fade > 0 && i >= out.size - fade) g *= (out.size - 1 - i).toDouble() / fade
            out[i] = (out[i] * g).toFloat()
        }
        return out
    }

    /**
     * Inteligibilidad estimada 0..5, honesta: no escucha ni transcribe.
     * Penaliza recorte, silencios extra, envolvente que no sigue la referencia,
     * discontinuidades (clics/saltos) y energía fuera de la banda de voz
     * 300-3400 Hz (DFT por tramas). Sirve para elegir A/B, no promete parecido.
     */
    fun clarityOf(converted: FloatArray, convertedSr: Int, reference: FloatArray, referenceSr: Int): Float {
        if (converted.isEmpty() || reference.isEmpty() || convertedSr <= 0) return 0f
        var sum = 0.0; var clipped = 0; var jumps = 0; var prev = 0f
        for ((i, v) in converted.withIndex()) {
            sum += v.toDouble() * v; if (abs(v) >= 0.999f) clipped++
            if (i > 0 && abs(v - prev) > 0.45f) jumps++; prev = v
        }
        val rms = sqrt(sum / converted.size)
        if (rms < 1e-4) return 0f
        val envOut = envelope(converted, convertedSr); val envRef = envelope(reference, referenceSr)
        val corr = envelopeCorrelation(envOut, envRef)
        val excessSilence = max(0f, silenceOf(envOut) - silenceOf(envRef) - 0.05f)
        val clip = (1.0 - clipped.toDouble() / converted.size * 20).coerceIn(0.0, 1.0)
        val silence = (1.0 - excessSilence * 2.5).coerceIn(0.0, 1.0)
        val jumpRate = jumps.toDouble() / max(1, converted.size / convertedSr)
        val smooth = (1.0 - jumpRate / 40.0).coerceIn(0.0, 1.0)
        val band = voiceBandRatio(converted, convertedSr)
        val bandScore = ((band - 0.35) / 0.55).coerceIn(0.0, 1.0)
        return (5.0 * (0.30 * corr + 0.20 * clip + 0.15 * silence + 0.15 * smooth + 0.20 * bandScore))
            .toFloat().coerceIn(0f, 5f)
    }

    /** Fracción de energía espectral en 300-3400 Hz (tramas Hann de 512). */
    fun voiceBandRatio(x: FloatArray, sampleRate: Int): Float {
        val n = 512; if (x.size < n || sampleRate <= 0) return 0f
        var inBand = 0.0; var total = 0.0; var frames = 0
        var start = 0
        while (start + n <= x.size && frames < 24) {
            for (bin in 1 until n / 2) {
                var re = 0.0; var im = 0.0
                val w = 2 * PI * bin / n
                for (i in 0 until n) {
                    val hann = 0.5 - 0.5 * kotlin.math.cos(2 * PI * i / (n - 1))
                    val v = x[start + i] * hann
                    re += v * kotlin.math.cos(w * i); im -= v * sin(w * i)
                }
                val e = re * re + im * im; total += e
                val hz = bin.toDouble() * sampleRate / n
                if (hz in 300.0..3400.0) inBand += e
            }
            frames++; start += max(n, x.size / 24)
        }
        return if (total <= 0) 0f else (inBand / total).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Referencia hablada real con el mejor TTS ya instalado (Piper por sexo,
     * Pocket femenina, Chatterbox, sistema español sin red); cantada y último
     * recurso: sintetizada mejorada. No descarga nada por sorpresa.
     */
    private fun referenceFor(ctx: Context, kind: Kind, sex: Sex,
                             isCancelled: () -> Boolean): Pair<FloatArray, String> {
        if (kind == Kind.SPEAKING) {
            val phrase = listOf("Hola, esta es mi voz. Hablo claro, con calma y buena pronunciación.")
            val providers: List<Pair<TtsProvider, String>> = listOf(
                PiperProvider to "Piper", PocketProvider to "Pocket",
                ChatterboxProvider to "Chatterbox", SystemTtsProvider to "Sistema")
            for ((provider, name) in providers) {
                val voice = runCatching {
                    if (provider == SystemTtsProvider) SystemTtsProvider.ensureInit(ctx)
                    provider.voices(ctx).filter { v ->
                        v.languageTag.startsWith("es") && provider.isInstalled(ctx, v) &&
                            (v.gender.isBlank() || v.gender == sex.name.lowercase()) &&
                            !v.labelKey.contains("red", ignoreCase = true)
                    }.sortedByDescending { it.gender == sex.name.lowercase() }.firstOrNull()
                }.getOrNull() ?: continue
                val audio = runCatching {
                    provider.synthesize(ctx, voice, phrase, 0.95f, { _, _, _ -> }, isCancelled)
                }.onFailure { L.w("samples: TTS $name no disponible: ${it.message}") }.getOrNull()
                if (audio != null && audio.samples.size > audio.sampleRate / 2) {
                    val at16 = if (audio.sampleRate == REF_SR) audio.samples
                        else Resampler.convert(audio.samples, audio.sampleRate, REF_SR)
                    L.i("samples: referencia hablada $name/${voice.id}")
                    return normalizeReference(at16) to name
                }
            }
        }
        return normalizeReference(reference(kind, sex)) to "Sintetizada"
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
            attackSec = if (kind == Kind.SPEAKING) 0.025 else 0.08)
    }

    /** «Ho-la, es-ta es mi voz» abstracto: vocales + ruido consonántico + pausas. */
    private fun speakingSegs(base: Double): List<Seg> {
        fun syl(v: Char, from: Double, to: Double, dur: Double, noise: Double = 0.25) =
            Seg(dur, base * from, base * to, v, amp = 1.0, noise = noise)
        return listOf(
            Seg(0.06, 0.0, 0.0, amp = 0.0),
            syl('o', 1.00, 1.06, 0.24, noise = 0.05),
            syl('a', 1.08, 0.98, 0.30, noise = 0.16),
            Seg(0.16, 0.0, 0.0, amp = 0.0),
            syl('e', 1.04, 1.10, 0.22, noise = 0.10),
            syl('a', 1.12, 1.02, 0.26, noise = 0.18),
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
            out += Seg(if (last) 0.62 else 0.40, f, f, vowels[i], amp = 1.0, noise = 0.005, vibrato = true)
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
                        v += g / h.toDouble().pow(1.05) * sin(h * phase)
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
        val gain = 0.65f / peak
        for (i in out.indices) out[i] *= gain
        return out
    }
}
