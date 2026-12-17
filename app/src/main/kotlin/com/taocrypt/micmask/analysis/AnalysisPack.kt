package com.taocrypt.micmask.analysis

import android.content.Context
import com.taocrypt.micmask.L
import com.taocrypt.micmask.SpeakerEmbedder
import com.taocrypt.micmask.repo.ModelRepo
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.translate.TranslateEngine
import java.io.File

/**
 * Paquete de análisis de voz (fase 16), descargable y opcional: NO va en la
 * APK. Reutiliza el Whisper ya fijado en traducción (160.609.290 bytes, no
 * se duplica: mismos archivos en files/translate) y añade el embedding de
 * timbre CAM++ oficial de sherpa-onnx.
 *
 * CAM++: release oficial `speaker-recongition-models` de k2-fsa/sherpa-onnx
 * (verificado el 2026-12-17 descargándolo: 29.596.979 bytes, SHA-256
 * 98daf9bc…). Ojo: la copia de Hugging Face csukuangfj/speaker-embedding-models
 * difiere en 1 byte y otro SHA, así que NO se usa como espejo: solo GitHub.
 * Licencia Apache-2.0 (3D-Speaker / sherpa-onnx).
 */
object AnalysisPack {

    const val CAM_NAME = "3dspeaker_speech_campplus_sv_en_voxceleb_16k.onnx"
    const val CAM_SIZE = 29_596_979L
    const val CAM_SHA256 = "98daf9bcf1c8abf3db374fec4c27a5eda7c58705bb3f180d057b085a72a88bb5"
    const val CAM_URL =
        "https://github.com/k2-fsa/sherpa-onnx/releases/download/speaker-recongition-models/$CAM_NAME"

    /** Whisper reutilizado (ya fijado en traducción) + CAM++. */
    val whisperBytes: Long get() = TranslateEngine.whisperBytes
    val totalBytes: Long get() = whisperBytes + CAM_SIZE

    fun dir(ctx: Context): File = File(ctx.filesDir, "analysis")
    fun camFile(ctx: Context): File = File(dir(ctx), CAM_NAME)

    fun camInstalled(ctx: Context): Boolean =
        camFile(ctx).let { it.isFile && it.length() == CAM_SIZE }

    fun whisperInstalled(ctx: Context): Boolean = TranslateEngine.whisperInstalled(ctx)

    /** Paquete completo: Whisper (compartido) + CAM++. */
    fun installed(ctx: Context): Boolean = whisperInstalled(ctx) && camInstalled(ctx)

    /** Bytes que faltan por bajar (lo ya descargado no se vuelve a bajar). */
    fun missingBytes(ctx: Context): Long =
        (if (whisperInstalled(ctx)) 0L else whisperBytes) + (if (camInstalled(ctx)) 0L else CAM_SIZE)

    /**
     * Descarga solo lo que falta, con progreso real 0..1 ponderado por bytes
     * (lo ya presente cuenta como hecho y no se re-descarga). Reanudable vía
     * [ModelRepo.downloadDirect] → receive con Range.
     */
    fun download(ctx: Context, onProgress: (Float) -> Unit, isCancelled: () -> Boolean) {
        val total = totalBytes.toFloat().coerceAtLeast(1f)
        var done = 0L
        if (whisperInstalled(ctx)) {
            done += whisperBytes; onProgress(done / total)
        } else {
            TranslateEngine.downloadWhisper(ctx, { p ->
                onProgress(((done + p * whisperBytes) / total).coerceIn(0f, 1f))
            }, isCancelled)
            done += whisperBytes; onProgress(done / total)
        }
        if (isCancelled()) throw java.util.concurrent.CancellationException()
        if (camInstalled(ctx)) {
            done += CAM_SIZE; onProgress(1f)
        } else {
            dir(ctx).mkdirs()
            ModelRepo.downloadDirect(listOf(CAM_URL), camFile(ctx), CAM_SHA256, CAM_SIZE) { p ->
                onProgress(((done + p * CAM_SIZE) / total).coerceIn(0f, 1f))
            }
            if (!camInstalled(ctx)) throw java.io.IOException(tr("El paquete de análisis quedó incompleto; inténtalo otra vez."))
            onProgress(1f)
        }
        L.i("Análisis de voz: paquete listo (Whisper reutilizado + CAM++ verificado)")
    }

    data class Result(
        val language: String,
        val transcript: String,
        val accentTop3: List<VoiceAnalysis.AccentGuess>,
        val pitch: VoiceAnalysis.Pitch?,
        val rhythm: VoiceAnalysis.Rhythm?,
        val embedding: FloatArray,
        /** Motores realmente usados en esta pasada (fusión fase 17). */
        val enginesUsed: List<String> = emptyList(),
        /** pyannote: fracción con voz y solapamiento, si estaba descargado. */
        val speechRatio: Float? = null,
        val overlapRatio: Float? = null,
    )

    /**
     * Segmentación pyannote-3.0 por ONNX Runtime: trozos de 10 s con salto
     * de 5 s, salida powerset de 7 clases por fotograma. Devuelve fracción
     * con voz y con más de un hablante; null si el modelo no responde.
     */
    fun pyannoteRatios(file: File, samples16k: FloatArray): Pair<Float, Float>? = runCatching {
        val env = ai.onnxruntime.OrtEnvironment.getEnvironment()
        val sess = env.createSession(file.absolutePath,
            ai.onnxruntime.OrtSession.SessionOptions().apply { setIntraOpNumThreads(2) })
        sess.use {
            val inName = sess.inputNames.first()
            var frames = 0L; var speech = 0L; var overlap = 0L
            val chunk = 16000 * 10; val hop = 16000 * 5
            var start = 0
            while (start < samples16k.size) {
                val seg = samples16k.copyOfRange(start, minOf(start + chunk, samples16k.size))
                if (seg.size < 16000) break
                ai.onnxruntime.OnnxTensor.createTensor(env,
                    java.nio.FloatBuffer.wrap(seg), longArrayOf(1, 1, seg.size.toLong())).use { inp ->
                    sess.run(mapOf(inName to inp)).use { r ->
                        @Suppress("UNCHECKED_CAST")
                        val out = (r.get(0).value as Array<Array<FloatArray>>)[0]
                        for (frame in out) {
                            val best = frame.indices.maxByOrNull { frame[it] } ?: 0
                            frames++
                            // Powerset: 0 silencio, 1-3 un hablante, 4-6 dos hablantes.
                            if (best in 1..6) speech++
                            if (best in 4..6) overlap++
                        }
                    }
                }
                if (start + chunk >= samples16k.size) break
                start += hop
            }
            if (frames == 0L) null
            else (speech.toFloat() / frames) to (overlap.toFloat() / frames)
        }
    }.onFailure { L.w("pyannote no respondió: ${it.message}") }.getOrNull()

    /**
     * Analiza con TODOS los motores descargados a la vez (fase 17): Whisper
     * idioma/transcripción, CAM++/ECAPA/ResNet timbre, pyannote segmentos,
     * más tono/ritmo propios. Fusión para el acento probable y la clonación;
     * [Result.enginesUsed] dice qué motores entraron de verdad.
     */
    fun analyze(ctx: Context, samples16k: FloatArray): Result {
        val engines = ArrayList<String>()
        var lang = ""; var text = ""
        if (TranslateEngine.whisperInstalled(ctx)) {
            runCatching { TranslateEngine.transcribe(ctx, samples16k, "") }
                .onSuccess { lang = it.lang; text = it.text; engines += "Whisper" }
                .onFailure { L.w("Análisis: Whisper no devolvió texto (${it.message})") }
        }
        // Timbre: todos los embeddings descargados; el principal (perfil) es
        // CAM++ si está, si no ECAPA, si no ResNet.
        var embedding = FloatArray(0)
        val timbreModels = listOf(
            "CAM++" to camFile(ctx).takeIf { camInstalled(ctx) },
            "ECAPA-TDNN" to AnalysisModels.file(ctx, AnalysisModels.model(AnalysisModels.Id.ECAPA)),
            "WeSpeaker ResNet" to AnalysisModels.file(ctx, AnalysisModels.model(AnalysisModels.Id.RESNET)),
        )
        for ((name, f) in timbreModels) {
            if (f == null) continue
            val emb = runCatching { SpeakerEmbedder(f, threads = 2).use { it.embed(samples16k) } }
                .onFailure { L.w("Análisis: $name no respondió (${it.message})") }.getOrNull()
            if (emb != null) {
                engines += name
                if (embedding.isEmpty()) embedding = emb
            }
        }
        // Modelos locales compatibles: entran en la misma fusión.
        for (local in LocalAnalysisModels.list(ctx)) {
            if (local.kind == LocalAnalysisModels.Kind.EMBEDDING) {
                val emb = runCatching { SpeakerEmbedder(local.file, threads = 2).use { it.embed(samples16k) } }
                    .onFailure { L.w("Análisis: modelo local ${local.file.name} no respondió (${it.message})") }.getOrNull()
                if (emb != null) { engines += local.file.name; if (embedding.isEmpty()) embedding = emb }
            }
        }
        var speech: Float? = null; var overlap: Float? = null
        AnalysisModels.file(ctx, AnalysisModels.model(AnalysisModels.Id.PYANNOTE))?.let { f ->
            pyannoteRatios(f, samples16k)?.let { (sp, ov) ->
                speech = sp; overlap = ov; engines += "pyannote"
            }
        }
        for (local in LocalAnalysisModels.list(ctx)) {
            if (local.kind == LocalAnalysisModels.Kind.SEGMENTATION && speech == null) {
                pyannoteRatios(local.file, samples16k)?.let { (sp, ov) ->
                    speech = sp; overlap = ov; engines += local.file.name
                }
            }
        }
        if (engines.isEmpty()) throw IllegalStateException(
            tr("Descarga al menos un motor de análisis para analizar la voz."))
        val pitch = VoiceAnalysis.pitch(samples16k)
        val rhythm = VoiceAnalysis.rhythm(samples16k)
        return Result(
            language = lang,
            transcript = text,
            accentTop3 = VoiceAnalysis.accentTop3(lang, text, rhythm, pitch),
            pitch = pitch,
            rhythm = rhythm,
            embedding = embedding,
            enginesUsed = engines,
            speechRatio = speech,
            overlapRatio = overlap,
        )
    }
}
