package com.taocrypt.micmask.tts

import android.content.Context
import android.os.Build
import com.google.mediapipe.tasks.audio.texttospeech.SynthesisOptions
import com.google.mediapipe.tasks.audio.texttospeech.TextToSpeech
import com.google.mediapipe.tasks.audio.texttospeech.TextToSpeechOptions
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.taocrypt.micmask.L
import com.taocrypt.micmask.repo.ModelRepo
import com.taocrypt.micmask.tr
import java.io.File

/**
 * Motor 2 (fase B): Pocket TTS de Kyutai en español vía paquete LiteRT/MediaPipe.
 *
 * Verificación 2026-12-16 (detalle y fuentes en docs/tts-fase-b.md):
 *  - El paquete Android `.litertlm` español de litert-community/pocket-tts
 *    (revisión fijada abajo, 126.033.928 bytes) trae SOLO voces predefinidas
 *    con embeddings precodificados (`lola` es-ES y `alba`): su tarjeta lista
 *    los subgrafos incluidos (condicionador de texto, FlowLM, flow-matching y
 *    decodificador Mimi) y NO incluye el codificador de voz de referencia.
 *    Por tanto en Android, con este paquete, NO hay clonación nativa desde
 *    una grabación: la clonación se hace convirtiendo después con RVC/MeanVC2,
 *    igual que en la fase A, y así se dice en la app.
 *  - Los pesos con clonación de kyutai/pocket-tts están gated en Hugging Face
 *    (aceptar el aviso de uso prohibido con cuenta); la app no puede
 *    descargarlos sin que el usuario acepte esos términos, y no se redistribuyen.
 *    El repo hermano sin clonación y este paquete LiteRT no están gated.
 *  - Licencias: código Kyutai MIT; pesos CC BY 4.0 (atribución a Kyutai en la
 *    app y en docs/tts-fase-b.md); voz `lola` de Mozilla Common Voice (CC0)
 *    y `alba` de Alba MacKenna (CC BY 4.0) según kyutai/tts-voices.
 *
 * El paquete NO va en la APK ni en el repo: se descarga bajo demanda con
 * tamaño y SHA-256 fijados y se verifica antes de usarse.
 * MediaPipe tasks-audio exige Android 9+ (minSdk 28 en su AAR); en Android
 * 8/8.1 este motor se muestra no disponible y Piper/sistema siguen igual.
 */
object PocketProvider : TtsProvider {
    override val id = "pocket"
    override val labelKey = "Pocket TTS（离线西班牙语）"

    // No clona directamente en Android con el paquete LiteRT disponible.
    override val clonesDirectly: Boolean = false

    /** Revisión fijada de litert-community/pocket-tts en Hugging Face. */
    const val HF_REV = "00c866f2397788f514ab6bbcb931be22afc3b58f"
    const val PACK_NAME = "pocket_tts_es_int8.litertlm"
    const val PACK_SIZE = 126_033_928L
    const val PACK_SHA256 = "5100595c1baf614539738dfef90105511fe59c47308ef27ad886c790e247a267"
    const val PACK_URL =
        "https://huggingface.co/litert-community/pocket-tts/resolve/$HF_REV/$PACK_NAME"
    const val SAMPLE_RATE = 24000

    private val PACK = TtsPackFile(PACK_NAME, PACK_URL, PACK_SIZE, PACK_SHA256)

    private val VOICES = listOf(
        TtsVoice(
            id = "pocket-lola",
            languageTag = "es-ES",
            labelKey = "西班牙语女声（Pocket Lola）",
            gender = "female",
            files = listOf(PACK),
            license = "CC BY 4.0 (pesos Kyutai) · voz Lola Common Voice CC0",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            sampleRate = SAMPLE_RATE,
        ),
        TtsVoice(
            id = "pocket-alba",
            languageTag = "es-ES",
            labelKey = "西班牙语女声（Pocket Alba）",
            gender = "female",
            files = listOf(PACK),
            license = "CC BY 4.0 (pesos Kyutai y voz Alba MacKenna)",
            licenseUrl = "https://creativecommons.org/licenses/by/4.0/",
            sampleRate = SAMPLE_RATE,
        ),
    )

    /** Id de voz dentro del paquete .litertlm para cada voz de la app. */
    fun bundleVoiceId(voice: TtsVoice): String = when (voice.id) {
        "pocket-alba" -> "alba"
        else -> "lola"
    }

    /** MediaPipe tasks-audio 1.4.0 declara minSdk 28 en su AAR. */
    fun isSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean = sdkInt >= 28

    override fun languages(): List<String> = listOf("es-ES")
    override fun voices(ctx: Context): List<TtsVoice> = VOICES

    /** Catálogo sin contexto, para pruebas unitarias. */
    internal fun catalog(): List<TtsVoice> = VOICES

    fun dir(ctx: Context): File = File(ctx.filesDir, "tts/pocket")
    private fun packFile(ctx: Context): File = File(dir(ctx), PACK_NAME)

    override fun isInstalled(ctx: Context, voice: TtsVoice): Boolean {
        val f = packFile(ctx)
        return f.isFile && f.length() == PACK_SIZE
    }

    override fun download(ctx: Context, voice: TtsVoice, onProgress: (Float) -> Unit, isCancelled: () -> Boolean) {
        if (!isSupported()) throw IllegalStateException(tr("Pocket TTS 需要 Android 9 或更高版本；请使用 Piper 或系统语音。"))
        val d = dir(ctx).apply { mkdirs() }
        val dst = File(d, PACK_NAME)
        if (!(dst.isFile && dst.length() == PACK_SIZE)) {
            if (isCancelled()) throw java.util.concurrent.CancellationException()
            // downloadDirect verifica tamaño + SHA-256 y solo renombra si cuadra
            ModelRepo.downloadDirect(listOf(PACK_URL), dst, PACK_SHA256, PACK_SIZE) { p ->
                onProgress(p.coerceIn(0f, 1f))
            }
        }
        if (!isInstalled(ctx, voice)) throw java.io.IOException(tr("语音包不完整，请重试"))
        onProgress(1f)
        L.i("Pocket: paquete español descargado y verificado (${PACK_SIZE} bytes)")
    }

    override fun delete(ctx: Context, voice: TtsVoice): Long {
        // Lola y Alba comparten el mismo paquete: borrar una lo borra para ambas.
        val f = packFile(ctx)
        val freed = if (f.isFile) f.length() else 0L
        if (f.isFile) f.delete()
        return freed
    }

    override fun synthesize(
        ctx: Context,
        voice: TtsVoice,
        chunks: List<String>,
        speed: Float,
        onProgress: (chunk: Int, chunks: Int, progress: Float) -> Unit,
        isCancelled: () -> Boolean,
    ): TtsAudio {
        if (!isSupported()) throw IllegalStateException(tr("Pocket TTS 需要 Android 9 或更高版本；请使用 Piper 或系统语音。"))
        if (!isInstalled(ctx, voice)) throw IllegalStateException(tr("请先下载西班牙语基础语音"))
        val options = TextToSpeechOptions(
            baseOptions = BaseOptions.builder()
                .setModelAssetPath(packFile(ctx).absolutePath)
                .setDelegate(Delegate.CPU)
                .build(),
            defaultVoiceId = bundleVoiceId(voice),
            defaultLocale = "es-ES",
            speakingRate = speed.coerceIn(0.5f, 2.0f),
            cacheDir = ctx.cacheDir.absolutePath,
        )
        val tts = TextToSpeech.create(options)
        try {
            val parts = ArrayList<FloatArray>(chunks.size)
            var sr = SAMPLE_RATE
            chunks.forEachIndexed { i, text ->
                if (isCancelled()) throw java.util.concurrent.CancellationException()
                val result = tts.synthesize(
                    text,
                    SynthesisOptions(voiceId = bundleVoiceId(voice), locale = "es-ES"),
                )
                if (result.samples.isEmpty()) throw java.io.IOException(tr("基础语音没有生成音频"))
                sr = result.sampleRateHz.takeIf { it > 0 } ?: SAMPLE_RATE
                parts += result.samples
                onProgress(i + 1, chunks.size, (i + 1).toFloat() / chunks.size)
            }
            // Pausa breve entre frases (0,25 s), igual que Piper
            val pause = FloatArray((sr * 0.25f).toInt())
            val total = parts.sumOf { it.size } + pause.size * (parts.size - 1).coerceAtLeast(0)
            val out = FloatArray(total)
            var o = 0
            parts.forEachIndexed { i, p ->
                System.arraycopy(p, 0, out, o, p.size); o += p.size
                if (i < parts.size - 1) o += pause.size
            }
            return TtsAudio(out, sr)
        } finally {
            runCatching { tts.close() }
        }
    }
}
