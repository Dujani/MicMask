package com.taocrypt.micmask.translate

import android.content.Context
import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.languageid.LanguageIdentification
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import com.taocrypt.micmask.L
import com.taocrypt.micmask.repo.ModelRepo
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.tts.TtsPackFile
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.FloatBuffer
import java.nio.LongBuffer
import kotlin.math.max

/**
 * Traducción bidireccional local (fase 7), por frases, sin prometer tiempo real.
 *
 * Reconocimiento: Whisper base multilingüe int8 vía sherpa-onnx (el mismo AAR
 * de Piper), paquete descargable de un toque desde la revisión fijada de
 * csukuangfj/sherpa-onnx-whisper-base con tamaño + SHA-256 verificados.
 *
 * Traducción de texto, DOS motores seleccionables por el usuario:
 *  - ML Kit (Google): 59 idiomas, ~30 MB por idioma, detección automática,
 *    offline tras descargar los paquetes. Los paquetes los descarga ML Kit
 *    desde Google al tocar el botón; no hay SHA propio que verificar ahí.
 *  - Opus-MT abierto (Helsinki-NLP, Apache-2.0/CC BY 4.0): ONNX int8 de
 *    Xenova en revisión fijada, solo español⇄inglés, sin Google, con
 *    tamaño + SHA-256 verificados por archivo antes de usar.
 *
 * Nada va dentro de la APK ni del repositorio. Detalle: docs/traduccion-local.md.
 */
object TranslateEngine {

    const val ENGINE_MLKIT = "mlkit"
    const val ENGINE_OPUS = "opus"

    /** Idiomas ofrecidos (código corto). ML Kit los soporta todos; Opus solo es/en. */
    val LANGUAGES = listOf("es", "en", "pt", "fr", "de", "it", "ja", "zh")

    fun opusSupports(src: String, dst: String): Boolean =
        (src == "es" && dst == "en") || (src == "en" && dst == "es")

    // ---------------------------------------------------------------- paquetes
    private const val WHISPER_REV = "bb53ee204431c90d314c1cc08d28d23e5b7927cc"
    private const val WHISPER_HF =
        "https://huggingface.co/csukuangfj/sherpa-onnx-whisper-base/resolve/$WHISPER_REV"

    val WHISPER_FILES = listOf(
        TtsPackFile(
            "base-encoder.int8.onnx", "$WHISPER_HF/base-encoder.int8.onnx",
            29_120_534L, "0b8fb1304b6109976038efff5ace81720e00386f3ff6b54ee8c75291ca0a1e11",
        ),
        TtsPackFile(
            "base-decoder.int8.onnx", "$WHISPER_HF/base-decoder.int8.onnx",
            130_672_026L, "9759d217388a01b3a4c7c15533201067b48ae819c4daafc8624e64b9409dc02d",
        ),
        TtsPackFile(
            "base-tokens.txt", "$WHISPER_HF/base-tokens.txt",
            816_730L, "b34b360dbb493e781e479794586d661700670d65564001f23024971d1f2fa126",
        ),
    )
    val whisperBytes: Long get() = WHISPER_FILES.sumOf { it.sizeBytes }

    private const val OPUS_ES_EN_REV = "eadfd7c658a9d8929ac3b8e996b68a68e2c7d480"
    private const val OPUS_EN_ES_REV = "4b002a4c7edd54a7ced58877258b87f7efd3f892"

    /** Archivos de una dirección Opus-MT; el nombre local lleva la dirección. */
    fun opusFiles(src: String, dst: String): List<TtsPackFile> {
        val repo: String
        val rev: String
        val encSha: String
        val decSha: String
        when {
            src == "es" && dst == "en" -> {
                repo = "Xenova/opus-mt-es-en"; rev = OPUS_ES_EN_REV
                encSha = "c01e70f8455efc350831aa2af7ed187b16829241f0018ba07d1ba643a391bc18"
                decSha = "4cd91ab30240d295ce907b5100826031838c672005e57e524d711122d75605fa"
            }
            src == "en" && dst == "es" -> {
                repo = "Xenova/opus-mt-en-es"; rev = OPUS_EN_ES_REV
                encSha = "03434edd1147e6c49e22066e9dc5888235e99cc35a6711d1c4ea5b06455d5da9"
                decSha = "58ee5ddd6e22d1693d8722b90c1486afb93700a4376cf28fd74175052ad530ae"
            }
            else -> return emptyList()
        }
        val hf = "https://huggingface.co/$repo/resolve/$rev"
        val tag = "$src-$dst"
        return listOf(
            TtsPackFile(
                "opus-$tag-encoder.onnx", "$hf/onnx/encoder_model_quantized.onnx",
                52_899_742L, encSha,
            ),
            TtsPackFile(
                "opus-$tag-decoder.onnx", "$hf/onnx/decoder_model_merged_quantized.onnx",
                60_212_804L, decSha,
            ),
            TtsPackFile(
                "opus-$tag-tokenizer.json", "$hf/tokenizer.json",
                6_262_682L, "285eb29e7155ee48851a77960797813f86a125f70d2c1a124f613f1fbd2b19c3",
            ),
        )
    }

    fun opusBytes(src: String, dst: String): Long = opusFiles(src, dst).sumOf { it.sizeBytes }

    fun dir(ctx: Context): File = File(ctx.filesDir, "translate")

    private fun installed(ctx: Context, files: List<TtsPackFile>): Boolean =
        files.isNotEmpty() && files.all {
            val f = File(dir(ctx), it.name)
            f.isFile && f.length() == it.sizeBytes
        }

    fun whisperInstalled(ctx: Context): Boolean = installed(ctx, WHISPER_FILES)
    fun opusInstalled(ctx: Context, src: String, dst: String): Boolean =
        installed(ctx, opusFiles(src, dst))

    /** Descarga de un toque con verificación tamaño + SHA-256 por archivo. */
    private fun downloadPack(
        ctx: Context,
        files: List<TtsPackFile>,
        onProgress: (Float) -> Unit,
        isCancelled: () -> Boolean,
    ) {
        val d = dir(ctx).apply { mkdirs() }
        val total = files.sumOf { it.sizeBytes }.toFloat().coerceAtLeast(1f)
        var done = 0L
        for (f in files) {
            if (isCancelled()) throw java.util.concurrent.CancellationException()
            val dst = File(d, f.name)
            if (!(dst.isFile && dst.length() == f.sizeBytes)) {
                ModelRepo.downloadDirect(listOf(f.url), dst, f.sha256, f.sizeBytes) { p ->
                    onProgress(((done + p * f.sizeBytes) / total).coerceIn(0f, 1f))
                }
            }
            done += f.sizeBytes
            onProgress((done / total).coerceIn(0f, 1f))
        }
    }

    /** Elimina Whisper (compartido análisis/traducción; se puede re-descargar). */
    fun deleteWhisper(ctx: Context): Boolean {
        for (f in WHISPER_FILES)
            com.taocrypt.micmask.repo.ModelRepo.deleteWithPartial(File(dir(ctx), f.name))
        return !whisperInstalled(ctx)
    }

    /** No. 28: al cancelar, fuera el paquete Opus-MT entero y su parcial. */
    fun deleteOpus(ctx: Context, src: String, dst: String): Boolean {
        for (f in opusFiles(src, dst))
            com.taocrypt.micmask.repo.ModelRepo.deleteWithPartial(File(dir(ctx), f.name))
        return !opusInstalled(ctx, src, dst)
    }

    fun downloadWhisper(ctx: Context, onProgress: (Float) -> Unit, isCancelled: () -> Boolean) {
        downloadPack(ctx, WHISPER_FILES, onProgress, isCancelled)
        if (!whisperInstalled(ctx)) throw java.io.IOException(tr("El paquete de reconocimiento quedó incompleto; inténtalo otra vez."))
        L.i("Traducción: Whisper base descargado y verificado")
    }

    fun downloadOpus(
        ctx: Context, src: String, dst: String,
        onProgress: (Float) -> Unit, isCancelled: () -> Boolean,
    ) {
        val files = opusFiles(src, dst)
        if (files.isEmpty()) throw IllegalStateException(
            tr("Opus-MT solo traduce español ⇄ inglés. Para otros idiomas elige ML Kit."),
        )
        downloadPack(ctx, files, onProgress, isCancelled)
        if (!opusInstalled(ctx, src, dst)) throw java.io.IOException(tr("El paquete Opus-MT quedó incompleto; inténtalo otra vez."))
        L.i("Traducción: Opus-MT $src→$dst descargado y verificado")
    }

    // ---------------------------------------------------------------- Whisper ASR
    data class AsrResult(val text: String, val lang: String)

    /**
     * Transcribe una frase (16 kHz mono). [langHint] vacío = Whisper detecta el
     * idioma; el idioma detectado vuelve en [AsrResult.lang] si el modelo lo da.
     */
    fun transcribe(ctx: Context, samples16k: FloatArray, langHint: String): AsrResult {
        if (!whisperInstalled(ctx)) throw IllegalStateException(
            tr("Primero descarga el reconocimiento de voz (Whisper)."),
        )
        if (samples16k.size < 1600) throw IllegalStateException(tr("La grabación es demasiado corta."))
        val d = dir(ctx)
        val config = OfflineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = 16000, featureDim = 80),
            modelConfig = OfflineModelConfig(
                whisper = OfflineWhisperModelConfig(
                    encoder = File(d, "base-encoder.int8.onnx").absolutePath,
                    decoder = File(d, "base-decoder.int8.onnx").absolutePath,
                    language = langHint,
                    task = "transcribe",
                ),
                tokens = File(d, "base-tokens.txt").absolutePath,
                numThreads = Runtime.getRuntime().availableProcessors().coerceIn(2, 4),
                debug = false,
                provider = "cpu",
            ),
            decodingMethod = "greedy_search",
        )
        val recognizer = OfflineRecognizer(assetManager = null, config = config)
        try {
            val stream = recognizer.createStream()
            try {
                stream.acceptWaveform(samples16k, 16000)
                recognizer.decode(stream)
                val r = recognizer.getResult(stream)
                val text = r.text.trim()
                if (text.isEmpty()) throw java.io.IOException(
                    tr("No se entendió la frase. Habla más cerca del micrófono e inténtalo otra vez."),
                )
                return AsrResult(text, r.lang.trim().lowercase())
            } finally {
                runCatching { stream.release() }
            }
        } finally {
            runCatching { recognizer.release() }
        }
    }

    // ---------------------------------------------------------------- ML Kit
    private fun mlkitLang(code: String): String =
        TranslateLanguage.fromLanguageTag(code)
            ?: throw IllegalStateException(tr("Idioma no soportado por ML Kit: {0}", code))

    /** ¿Están descargados los paquetes ML Kit de ambos idiomas? (bloqueante) */
    fun mlkitInstalled(src: String, dst: String): Boolean {
        val manager = RemoteModelManager.getInstance()
        val downloaded = Tasks.await(manager.getDownloadedModels(TranslateRemoteModel::class.java))
        val have = downloaded.map { it.language }.toSet()
        return mlkitLang(src) in have && mlkitLang(dst) in have
    }

    /**
     * Descarga de un toque de los paquetes ML Kit (los baja Google; ML Kit no
     * da porcentaje, así que el progreso es honesto: sin porcentaje inventado).
     */
    fun downloadMlkit(src: String, dst: String) {
        val manager = RemoteModelManager.getInstance()
        val conditions = DownloadConditions.Builder().build()
        for (code in listOf(src, dst).distinct()) {
            val model = TranslateRemoteModel.Builder(mlkitLang(code)).build()
            Tasks.await(manager.download(model, conditions))
        }
        L.i("Traducción: paquetes ML Kit $src/$dst descargados")
    }

    /** Detección automática de idioma del texto (ML Kit Language ID, en el teléfono). */
    fun detectLanguage(text: String): String {
        val id = LanguageIdentification.getClient()
        try {
            val tag = Tasks.await(id.identifyLanguage(text))
            return if (tag == "und") "" else tag.lowercase().substringBefore('-')
        } finally {
            runCatching { id.close() }
        }
    }

    fun translateMlkit(text: String, src: String, dst: String): String {
        val options = TranslatorOptions.Builder()
            .setSourceLanguage(mlkitLang(src))
            .setTargetLanguage(mlkitLang(dst))
            .build()
        val translator = Translation.getClient(options)
        try {
            Tasks.await(translator.downloadModelIfNeeded(DownloadConditions.Builder().build()))
            val out = Tasks.await(translator.translate(text)).trim()
            if (out.isEmpty()) throw java.io.IOException(tr("ML Kit no devolvió traducción."))
            return out
        } finally {
            runCatching { translator.close() }
        }
    }

    // ---------------------------------------------------------------- Opus-MT
    /**
     * Tokenizador unigram (SentencePiece) desde tokenizer.json de Xenova:
     * vocabulario [pieza, puntuación], metaspace ▁. Viterbi por máxima
     * puntuación; desconocidos → <unk> (id 1). Lógica pura salvo el JSON.
     */
    class UnigramTokenizer(vocab: List<Pair<String, Float>>) {
        private val pieces: List<String> = vocab.map { it.first }
        private val scores: FloatArray = FloatArray(vocab.size) { vocab[it].second }
        private val byPiece: Map<String, Int> =
            vocab.mapIndexed { i, p -> p.first to i }.toMap()
        private val maxPieceLen: Int = pieces.maxOfOrNull { it.length } ?: 1

        fun encode(text: String): LongArray {
            val norm = text.trim().replace(Regex("\\s+"), " ")
            if (norm.isEmpty()) return longArrayOf(EOS)
            val s = "▁" + norm.replace(' ', '▁')
            val n = s.length
            val best = FloatArray(n + 1) { Float.NEGATIVE_INFINITY }
            val prev = IntArray(n + 1) { -1 }
            val prevId = IntArray(n + 1) { UNK }
            best[0] = 0f
            for (i in 0 until n) {
                if (best[i] == Float.NEGATIVE_INFINITY) continue
                var matched = false
                val maxLen = minOf(maxPieceLen, n - i)
                for (len in 1..maxLen) {
                    val id = byPiece[s.substring(i, i + len)] ?: continue
                    matched = true
                    val cand = best[i] + scores[id]
                    if (cand > best[i + len]) {
                        best[i + len] = cand; prev[i + len] = i; prevId[i + len] = id
                    }
                }
                if (!matched) {
                    // Carácter desconocido: un <unk> con penalización, sin atascarse.
                    val cand = best[i] - 20f
                    if (cand > best[i + 1]) {
                        best[i + 1] = cand; prev[i + 1] = i; prevId[i + 1] = UNK
                    }
                }
            }
            val ids = ArrayList<Long>()
            var at = n
            while (at > 0) {
                ids += prevId[at].toLong()
                at = if (prev[at] >= 0) prev[at] else at - 1
            }
            ids.reverse()
            ids += EOS
            return ids.toLongArray()
        }

        fun decode(ids: List<Long>): String {
            val sb = StringBuilder()
            for (id in ids) {
                if (id == EOS || id == PAD) continue
                val piece = pieces.getOrNull(id.toInt()) ?: continue
                if (piece == "<unk>") continue
                sb.append(piece)
            }
            return sb.toString().replace('▁', ' ').trim()
        }

        companion object {
            const val EOS = 0L
            const val UNK = 1
            const val PAD = 65000L
            const val DECODER_START = 65000L

            fun fromFile(file: File): UnigramTokenizer {
                val root = JSONObject(file.readText())
                val vocabJson = root.getJSONObject("model").getJSONArray("vocab")
                val vocab = ArrayList<Pair<String, Float>>(vocabJson.length())
                for (i in 0 until vocabJson.length()) {
                    val e = vocabJson.getJSONArray(i)
                    vocab += e.getString(0) to e.getDouble(1).toFloat()
                }
                return UnigramTokenizer(vocab)
            }
        }
    }

    /** Heurística es/en para texto escrito con Opus-MT y origen automático. */
    fun guessEsEn(text: String): String {
        val words = text.lowercase().split(Regex("[^\\p{L}]+")).filter { it.isNotEmpty() }.toSet()
        val es = setOf("el", "la", "los", "las", "de", "que", "en", "y", "es", "un", "una", "por", "para", "con", "no", "se", "del", "al", "lo", "como", "más", "pero", "sus", "le", "ya", "este", "esta", "hola", "gracias")
        val en = setOf("the", "of", "and", "to", "in", "is", "you", "that", "it", "he", "was", "for", "on", "are", "with", "as", "i", "his", "they", "be", "at", "one", "have", "this", "from", "hello", "thanks", "please")
        val esHits = words.count { it in es } + if (text.any { it in "áéíóúñ¿¡" }) 2 else 0
        val enHits = words.count { it in en }
        return if (enHits > esHits) "en" else "es"
    }

    private fun session(env: OrtEnvironment, file: File): OrtSession =
        env.createSession(
            file.absolutePath,
            OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                setIntraOpNumThreads(max(2, Runtime.getRuntime().availableProcessors() / 2))
            },
        )

    /**
     * Traducción Opus-MT con decodificador fusionado (KV-cache), greedy.
     * Las entradas se construyen desde los nombres reales de la sesión para
     * no depender de una variante concreta del export.
     */
    fun translateOpus(
        ctx: Context, text: String, src: String, dst: String,
        isCancelled: () -> Boolean,
    ): String {
        if (!opusSupports(src, dst)) throw IllegalStateException(
            tr("Opus-MT solo traduce español ⇄ inglés. Para otros idiomas elige ML Kit."),
        )
        if (!opusInstalled(ctx, src, dst)) throw IllegalStateException(
            tr("Primero descarga el paquete Opus-MT de esta dirección."),
        )
        val tag = "$src-$dst"
        val d = dir(ctx)
        val tokenizer = UnigramTokenizer.fromFile(File(d, "opus-$tag-tokenizer.json"))
        val srcIds = tokenizer.encode(text)
        val env = OrtEnvironment.getEnvironment()

        // Codificador: input_ids + attention_mask → last_hidden_state.
        val hidden: Pair<FloatArray, LongArray>
        session(env, File(d, "opus-$tag-encoder.onnx")).use { enc ->
            val inputs = HashMap<String, OnnxTensor>()
            val owned = ArrayList<OnnxTensor>()
            fun put(name: String, t: OnnxTensor) { inputs[name] = t; owned += t }
            put(
                "input_ids",
                OnnxTensor.createTensor(env, LongBuffer.wrap(srcIds), longArrayOf(1, srcIds.size.toLong())),
            )
            if ("attention_mask" in enc.inputNames) put(
                "attention_mask",
                OnnxTensor.createTensor(
                    env, LongBuffer.wrap(LongArray(srcIds.size) { 1L }),
                    longArrayOf(1, srcIds.size.toLong()),
                ),
            )
            try {
                enc.run(inputs).use { r ->
                    val t = r.get("last_hidden_state").get() as OnnxTensor
                    val b = t.floatBuffer.duplicate()
                    hidden = FloatArray(b.remaining()).also { b.get(it) } to t.info.shape
                }
            } finally {
                owned.forEach { it.close() }
            }
        }

        // Decodificador fusionado: primer paso sin caché, luego token a token.
        val generated = ArrayList<Long>()
        session(env, File(d, "opus-$tag-decoder.onnx")).use { dec ->
            var past: OrtSession.Result? = null
            var stepIds = longArrayOf(UnigramTokenizer.DECODER_START)
            try {
                for (step in 0 until 128) {
                    if (isCancelled()) throw java.util.concurrent.CancellationException()
                    val inputs = HashMap<String, OnnxTensor>()
                    val owned = ArrayList<OnnxTensor>()
                    fun put(name: String, t: OnnxTensor) { inputs[name] = t; owned += t }
                    put(
                        "input_ids",
                        OnnxTensor.createTensor(env, LongBuffer.wrap(stepIds), longArrayOf(1, stepIds.size.toLong())),
                    )
                    put(
                        "encoder_hidden_states",
                        OnnxTensor.createTensor(env, FloatBuffer.wrap(hidden.first), hidden.second),
                    )
                    if ("encoder_attention_mask" in dec.inputNames) put(
                        "encoder_attention_mask",
                        OnnxTensor.createTensor(
                            env, LongBuffer.wrap(LongArray(srcIds.size) { 1L }),
                            longArrayOf(1, srcIds.size.toLong()),
                        ),
                    )
                    if ("use_cache_branch" in dec.inputNames) put(
                        "use_cache_branch",
                        OnnxTensor.createTensor(
                            env,
                            ByteBuffer.wrap(byteArrayOf(if (past == null) 0 else 1)),
                            longArrayOf(1),
                            ai.onnxruntime.OnnxJavaType.BOOL,
                        ),
                    )
                    for (name in dec.inputNames) {
                        if (!name.startsWith("past_key_values.")) continue
                        val presentName = "present." + name.removePrefix("past_key_values.")
                        val prev = past
                        if (prev != null && prev.get(presentName).isPresent) {
                            inputs[name] = prev.get(presentName).get() as OnnxTensor
                        } else {
                            // Marian base: 8 cabezas, dim 64; caché vacía en el primer paso.
                            put(
                                name,
                                OnnxTensor.createTensor(
                                    env, FloatBuffer.wrap(FloatArray(0)), longArrayOf(1, 8, 0, 64),
                                ),
                            )
                        }
                    }
                    val result = try {
                        dec.run(inputs)
                    } finally {
                        owned.forEach { it.close() }
                    }
                    past?.close()
                    past = result
                    val logitsTensor = result.get("logits").get() as OnnxTensor
                    val shape = logitsTensor.info.shape
                    val vocabSize = shape[shape.size - 1].toInt()
                    val buf = logitsTensor.floatBuffer.duplicate()
                    val logits = FloatArray(buf.remaining()).also { buf.get(it) }
                    var next = 0
                    var nextScore = Float.NEGATIVE_INFINITY
                    val base = logits.size - vocabSize
                    for (i in 0 until vocabSize) {
                        if (i.toLong() == UnigramTokenizer.PAD) continue
                        val v = logits[base + i]
                        if (v > nextScore) { nextScore = v; next = i }
                    }
                    if (next.toLong() == UnigramTokenizer.EOS) break
                    generated += next.toLong()
                    stepIds = longArrayOf(next.toLong())
                }
            } finally {
                past?.close()
            }
        }
        val out = tokenizer.decode(generated)
        if (out.isEmpty()) throw java.io.IOException(tr("Opus-MT no devolvió traducción."))
        return out
    }
}
