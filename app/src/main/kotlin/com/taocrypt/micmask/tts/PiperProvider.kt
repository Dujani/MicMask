package com.taocrypt.micmask.tts

import android.content.Context
import com.k2fsa.sherpa.onnx.OfflineTts
import com.k2fsa.sherpa.onnx.OfflineTtsConfig
import com.k2fsa.sherpa.onnx.OfflineTtsModelConfig
import com.k2fsa.sherpa.onnx.OfflineTtsVitsModelConfig
import com.taocrypt.micmask.L
import com.taocrypt.micmask.repo.ModelRepo
import com.taocrypt.micmask.tr
import java.io.File
import java.util.zip.ZipInputStream

/**
 * Motor 1 (fase A): Piper en español vía sherpa-onnx 1.13.8 (AAR static-link,
 * ver docs/tts-fase-a.md). Las voces NO van en la APK ni en el repo: se
 * descargan bajo demanda desde Hugging Face (rhasspy/piper-voices) en una
 * revisión fijada, con tamaño y SHA-256 fijados y verificados antes de usar.
 *
 * Voces con licencia limpia verificada en su MODEL_CARD actual:
 *  - es_ES-davefx-medium (masculina): dataset CC0, base rdh CC0.
 *  - es_ES-sharvard-medium (0 = masculina, 1 = femenina): dataset CC BY 3.0,
 *    base hifi_tts_92 CC BY 4.0. Atribución en docs/tts-fase-a.md y en la app.
 * Ojo: los paquetes vits-piper-* de sherpa-onnx traen copias viejas de estas
 * voces ajustadas desde Lessac (licencia de investigación no comercial), así
 * que NO se usan; solo se toma de sherpa el espeak-ng-data genérico (GPL-3.0,
 * compatible con MicMask GPL-3.0) y el runtime.
 *
 * No hay hoy una voz es_MX con licencia limpia en el catálogo oficial
 * (claude-high: base no documentada; ald: derechos del hablante dudosos),
 * así que el español de esta fase es es_ES y se dice tal cual en la app.
 */
object PiperProvider : TtsProvider {
    override val id = "piper"
    override val labelKey = "Piper（离线西班牙语）"

    /** Revisión fijada de rhasspy/piper-voices en Hugging Face. */
    private const val HF_REV = "614fc090ceb399b07c52e6c9e4c8cc6523a44b9f"
    private const val HF = "https://huggingface.co/rhasspy/piper-voices/resolve/$HF_REV"

    /** Datos de fonemización espeak-ng (compartidos por todas las voces Piper). */
    private val ESPEAK = TtsPackFile(
        name = "espeak-ng-data.zip",
        url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/tts-models/espeak-ng-data.zip",
        sizeBytes = 9_037_020L,
        sha256 = "bc4525eafe31b4e3f5e43aea495f3169e97dd2544f1bbfe95514ce8a61baee39",
    )

    private val DAVEFX_FILES = listOf(
        TtsPackFile(
            "es_ES-davefx-medium.onnx",
            "$HF/es/es_ES/davefx/medium/es_ES-davefx-medium.onnx",
            63_221_984L,
            "d2c9224e122321aac3c33343957fff4d0f465226cb74c66b0f520ca3f8c0dd07",
        ),
        TtsPackFile(
            "es_ES-davefx-medium.onnx.json",
            "$HF/es/es_ES/davefx/medium/es_ES-davefx-medium.onnx.json",
            6_175L,
            "7d82d069eccca0f87963bd23c33166fe1ef6d24a6b231543931bfe692397f256",
        ),
        ESPEAK,
    )

    private val SHARVARD_FILES = listOf(
        TtsPackFile(
            "es_ES-sharvard-medium.onnx",
            "$HF/es/es_ES/sharvard/medium/es_ES-sharvard-medium.onnx",
            76_753_841L,
            "234dc4cf0fdb53ccb76b9b2c4d7ef1330364762674c1b78c1b62d8608c528a54",
        ),
        TtsPackFile(
            "es_ES-sharvard-medium.onnx.json",
            "$HF/es/es_ES/sharvard/medium/es_ES-sharvard-medium.onnx.json",
            6_160L,
            "c3d92a576c2fb5ac5120c9feeb6dd09e6577a564e20c75b91981ee1ceb441a90",
        ),
        ESPEAK,
    )

    private val VOICES = listOf(
        TtsVoice(
            id = "es_ES-sharvard-medium-f",
            languageTag = "es-ES",
            labelKey = "西班牙语女声（Sharvard）",
            gender = "female",
            files = SHARVARD_FILES,
            license = "CC BY 3.0 (dataset Sharvard) + CC BY 4.0 (base hifi_tts_92)",
            licenseUrl = "https://creativecommons.org/licenses/by/3.0/",
            sampleRate = 22050,
            speakerId = 1,
        ),
        TtsVoice(
            id = "es_ES-davefx-medium",
            languageTag = "es-ES",
            labelKey = "西班牙语男声（Davefx）",
            gender = "male",
            files = DAVEFX_FILES,
            license = "CC0 (dataset y base rdh)",
            licenseUrl = "https://creativecommons.org/publicdomain/zero/1.0/",
            sampleRate = 22050,
            speakerId = 0,
        ),
        TtsVoice(
            id = "es_ES-sharvard-medium-m",
            languageTag = "es-ES",
            labelKey = "西班牙语男声（Sharvard）",
            gender = "male",
            files = SHARVARD_FILES,
            license = "CC BY 3.0 (dataset Sharvard) + CC BY 4.0 (base hifi_tts_92)",
            licenseUrl = "https://creativecommons.org/licenses/by/3.0/",
            sampleRate = 22050,
            speakerId = 0,
        ),
    )

    override fun languages(): List<String> = listOf("es-ES")
    override fun voices(ctx: Context): List<TtsVoice> = VOICES

    /** Catálogo sin contexto, para pruebas y tamaños únicos (No. 49 B42). */
    internal fun catalog(): List<TtsVoice> = VOICES

    fun dir(ctx: Context): File = File(ctx.filesDir, "tts/piper")
    private fun espeakDir(ctx: Context): File = File(dir(ctx), "espeak-ng-data")
    private fun modelFile(ctx: Context, voice: TtsVoice): File =
        File(dir(ctx), voice.files.first { it.name.endsWith(".onnx") }.name)
    private fun jsonFile(ctx: Context, voice: TtsVoice): File =
        File(dir(ctx), voice.files.first { it.name.endsWith(".onnx.json") }.name)
    private fun tokensFile(ctx: Context, voice: TtsVoice): File =
        File(dir(ctx), voice.files.first { it.name.endsWith(".onnx") }.name.removeSuffix(".onnx") + ".tokens.txt")

    override fun isInstalled(ctx: Context, voice: TtsVoice): Boolean {
        val model = voice.files.firstOrNull { it.name.endsWith(".onnx") } ?: return false
        val mf = File(dir(ctx), model.name)
        return mf.isFile && mf.length() == model.sizeBytes &&
            jsonFile(ctx, voice).isFile &&
            File(espeakDir(ctx), "phondata").isFile &&
            File(espeakDir(ctx), "es_dict").isFile
    }

    override fun download(ctx: Context, voice: TtsVoice, onProgress: (Float) -> Unit, isCancelled: () -> Boolean) {
        val d = dir(ctx).apply { mkdirs() }
        val total = voice.downloadBytes.toFloat().coerceAtLeast(1f)
        var done = 0L
        for (f in voice.files) {
            if (isCancelled()) throw java.util.concurrent.CancellationException()
            if (f.name == ESPEAK.name && File(espeakDir(ctx), "phondata").isFile) {
                done += f.sizeBytes; onProgress(done / total); continue
            }
            val dst = File(d, f.name)
            if (!(dst.isFile && dst.length() == f.sizeBytes)) {
                // downloadDirect verifica tamaño + SHA-256 y solo renombra si cuadra
                ModelRepo.downloadDirect(listOf(f.url), dst, f.sha256, f.sizeBytes) { p ->
                    onProgress(((done + p * f.sizeBytes) / total).coerceIn(0f, 1f))
                }
            }
            if (f.name == ESPEAK.name) {
                extractEspeak(ctx, dst)
                dst.delete() // el zip ya no hace falta; queda la carpeta extraída
            }
            done += f.sizeBytes
            onProgress((done / total).coerceIn(0f, 1f))
        }
        writeTokens(ctx, voice)
        if (!isInstalled(ctx, voice)) throw java.io.IOException(tr("语音包不完整，请重试"))
        L.i("Piper: voz ${voice.id} descargada y verificada")
    }

    /** Descomprime espeak-ng-data.zip rechazando rutas fuera de la carpeta destino. */
    private fun extractEspeak(ctx: Context, zip: File) {
        val target = espeakDir(ctx)
        val tmp = File(dir(ctx), "espeak-ng-data.tmp")
        tmp.deleteRecursively(); tmp.mkdirs()
        ZipInputStream(zip.inputStream().buffered(1 shl 20)).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                val rel = e.name.removePrefix("espeak-ng-data/")
                if (rel.isBlank() || e.isDirectory) continue
                val out = File(tmp, rel)
                if (!com.taocrypt.micmask.PathGuard.inside(tmp, out)) {
                    throw java.io.IOException(tr("数据包包含不安全的路径：{0}", e.name))
                }
                out.parentFile?.mkdirs()
                out.outputStream().use { z.copyTo(it, 1 shl 20) }
            }
        }
        if (!File(tmp, "phondata").isFile) throw java.io.IOException(tr("发音数据包不完整"))
        target.deleteRecursively()
        if (!tmp.renameTo(target)) throw java.io.IOException(tr("无法安装发音数据包"))
    }

    private fun writeTokens(ctx: Context, voice: TtsVoice) {
        val jf = jsonFile(ctx, voice)
        if (!jf.isFile) return
        tokensFile(ctx, voice).writeText(PiperTokens.tokensText(jf.readText()))
    }

    override fun delete(ctx: Context, voice: TtsVoice): Long {
        var freed = 0L
        // Solo los archivos propios de esta voz; espeak-ng-data es compartido y se queda
        // (lo usa cualquier otra voz Piper; son ~17 MB extraídos).
        for (f in voice.files) {
            if (f.name == ESPEAK.name) continue
            // Sharvard M/F comparten modelo: borrar una borra el paquete de ambas (se avisa en la UI)
            freed += com.taocrypt.micmask.repo.ModelRepo.deleteWithPartial(File(dir(ctx), f.name))
        }
        tokensFile(ctx, voice).let { if (it.isFile) { freed += it.length(); it.delete() } }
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
        if (!isInstalled(ctx, voice)) throw IllegalStateException(tr("请先下载西班牙语基础语音"))
        if (!tokensFile(ctx, voice).isFile) writeTokens(ctx, voice)
        val vits = OfflineTtsVitsModelConfig(
            model = modelFile(ctx, voice).absolutePath,
            lexicon = "",
            tokens = tokensFile(ctx, voice).absolutePath,
            dataDir = espeakDir(ctx).absolutePath,
            dictDir = "",
            noiseScale = 0.5f,
            noiseScaleW = 0.333f,
            lengthScale = 1.0f,
        )
        val config = OfflineTtsConfig(
            model = OfflineTtsModelConfig(
                vits = vits,
                numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
                debug = false,
                provider = "cpu",
            ),
        )
        val tts = OfflineTts(assetManager = null, config = config)
        try {
            val sr = tts.sampleRate()
            val parts = ArrayList<FloatArray>(chunks.size)
            chunks.forEachIndexed { i, text ->
                if (isCancelled()) throw java.util.concurrent.CancellationException()
                val audio = tts.generate(text, voice.speakerId, speed.coerceIn(0.5f, 2.0f))
                if (audio.samples.isEmpty()) throw java.io.IOException(tr("基础语音没有生成音频"))
                parts += audio.samples
                onProgress(i + 1, chunks.size, (i + 1).toFloat() / chunks.size)
            }
            // Pausa breve entre frases (0,25 s) para que no suene pegado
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
            runCatching { tts.release() }
        }
    }
}
