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
    )

    /**
     * Analiza 16 kHz mono en el teléfono: idioma y transcripción (Whisper),
     * timbre (embedding CAM++ 192-d), tono F0, ritmo y acento probable.
     * Si Whisper no entiende nada, idioma/transcripción quedan vacíos y el
     * resto del análisis sigue (no se inventa texto).
     */
    fun analyze(ctx: Context, samples16k: FloatArray): Result {
        if (!installed(ctx)) throw IllegalStateException(
            tr("Primero descarga el paquete de análisis (Whisper + CAM++)."))
        val emb = SpeakerEmbedder(camFile(ctx), threads = 2).use { it.embed(samples16k) }
            ?: throw IllegalStateException(tr("El audio es demasiado corto para extraer el timbre."))
        var lang = ""; var text = ""
        runCatching { TranslateEngine.transcribe(ctx, samples16k, "") }
            .onSuccess { lang = it.lang; text = it.text }
            .onFailure { L.w("Análisis de voz: Whisper no devolvió texto (${it.message})") }
        val pitch = VoiceAnalysis.pitch(samples16k)
        val rhythm = VoiceAnalysis.rhythm(samples16k)
        return Result(
            language = lang,
            transcript = text,
            accentTop3 = VoiceAnalysis.accentTop3(lang, text, rhythm, pitch),
            pitch = pitch,
            rhythm = rhythm,
            embedding = emb,
        )
    }
}
