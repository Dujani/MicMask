package com.taocrypt.micmask.tts

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import android.content.Context
import com.taocrypt.micmask.L
import com.taocrypt.micmask.repo.ModelRepo
import com.taocrypt.micmask.tr
import org.json.JSONObject
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.LongBuffer
import java.text.Normalizer
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

/**
 * Motor 3 (fase C): Chatterbox Multilingual en español, modo calidad.
 *
 * Verificación 2026-12-16 (detalle y fuentes en docs/tts-fase-c.md):
 *  - El ajuste fino es-mx-latam de Resemble AI solo existe como pesos
 *    PyTorch/safetensors (~3,2 GB): no hay paquete Android ONNX/GGUF de ese
 *    ajuste. Lo viable hoy es el multilingüe genérico con etiqueta [es].
 *  - GGUF q4_k_m suma 496.257.344 bytes, pero su runtime Android es
 *    codec.cpp/llama.rn (React Native), sin librería Kotlin reutilizable:
 *    integrarlo exigiría compilar llama.cpp+codec.cpp nativos en la app.
 *  - ONNX q4 de un solo archivo por grafo suma 828.667.325 bytes con
 *    tokenizador y voz por defecto, y corre con el ONNX Runtime que la app
 *    ya trae. Es la ruta implementada: codificador de voz de referencia
 *    (voz por defecto del paquete), embed_tokens, modelo de lenguaje con
 *    KV-cache y decodificador condicional, tal como documenta la tarjeta
 *    ONNX de la comunidad. La clonación a la voz del usuario sigue
 *    haciéndose convirtiendo después con RVC/MeanVC2.
 *  - Licencia MIT (Resemble AI; cuantización q4 de ipsilondev sobre la
 *    exportación onnx-community). Proyecto retirado como investigación en
 *    agosto de 2026: sin mantenimiento ni soporte.
 *
 * Nada va en la APK ni en el repo: descarga de un toque con tamaño y
 * SHA-256 fijados por archivo, verificados antes de usarse. Es un motor
 * pesado para frases preparadas, no tiempo real; velocidad y memoria se
 * medirán en el RedMagic, sin promesas.
 */
object ChatterboxProvider : TtsProvider {
    override val id = "chatterbox"
    override val labelKey = "Chatterbox（质量模式）"
    override val clonesDirectly: Boolean = false

    const val HF_REV = "aa4a29a4535badd08b38d55e17112a2bce9a84f0"
    private const val HF_BASE =
        "https://huggingface.co/ipsilondev/chatterbox-multilingual-ONNX-q4/resolve/$HF_REV"
    const val SAMPLE_RATE = 24000
    const val START_SPEECH = 6561L
    const val STOP_SPEECH = 6562L

    /** Archivos del paquete, en orden de descarga. */
    val FILES: List<TtsPackFile> = listOf(
        TtsPackFile(
            "speech_encoder.onnx", "$HF_BASE/onnx/speech_encoder.onnx",
            180_077_492L, "7d32d3d75572c76cb7cd9e0489932fc758e242780c85ecd16bf6a3c2f0744838",
        ),
        TtsPackFile(
            "embed_tokens.onnx", "$HF_BASE/onnx/embed_tokens.onnx",
            68_420_479L, "b213e0cf547c2de64146de96781ae8742a130fe54e1f577bc7e5ec6cfb39be06",
        ),
        TtsPackFile(
            "language_model.onnx", "$HF_BASE/onnx/language_model.onnx",
            353_810_438L, "d4f8bde071758d8e869a5b78e16d78d17c55ec594d445781f29e1ebcf39f1865",
        ),
        TtsPackFile(
            "conditional_decoder.onnx", "$HF_BASE/onnx/conditional_decoder.onnx",
            225_572_798L, "0a7fae0f1c2a94f02e4a30e15242b9119be7b4b0428306e0dd9038e05328b85e",
        ),
        TtsPackFile(
            "tokenizer.json", "$HF_BASE/tokenizer.json",
            71_798L, "29d48c4a178f6af3ad5130097c34744639e9294847b38a7b912c8c68027cb819",
        ),
        TtsPackFile(
            "default_voice.wav", "$HF_BASE/default_voice.wav",
            714_320L, "3ebc531cdaba358a327099c1c4f0448026719957bcf4d8e9868767f227e02f4e",
        ),
    )
    val PACK_BYTES: Long get() = FILES.sumOf { it.sizeBytes }

    private val VOICES = listOf(
        TtsVoice(
            id = "chatterbox-es",
            languageTag = "es",
            labelKey = "西班牙语（Chatterbox 质量）",
            files = FILES,
            license = "MIT (Resemble AI)",
            licenseUrl = "https://github.com/resemble-ai/chatterbox",
            sampleRate = SAMPLE_RATE,
        ),
    )

    override fun languages(): List<String> = listOf("es")
    override fun voices(ctx: Context): List<TtsVoice> = VOICES
    internal fun catalog(): List<TtsVoice> = VOICES

    fun dir(ctx: Context): File = File(ctx.filesDir, "tts/chatterbox")
    private fun file(ctx: Context, name: String) = File(dir(ctx), name)

    override fun isInstalled(ctx: Context, voice: TtsVoice): Boolean =
        FILES.all { val f = file(ctx, it.name); f.isFile && f.length() == it.sizeBytes }

    override fun download(
        ctx: Context, voice: TtsVoice,
        onProgress: (Float) -> Unit, isCancelled: () -> Boolean,
    ) {
        val d = dir(ctx).apply { mkdirs() }
        var done = 0L
        for (pack in FILES) {
            if (isCancelled()) throw java.util.concurrent.CancellationException()
            val dst = File(d, pack.name)
            if (!(dst.isFile && dst.length() == pack.sizeBytes)) {
                val base = done
                ModelRepo.downloadDirect(listOf(pack.url), dst, pack.sha256, pack.sizeBytes) { p ->
                    onProgress(((base + p * pack.sizeBytes) / PACK_BYTES.toFloat()).coerceIn(0f, 1f))
                }
            }
            done += pack.sizeBytes
            onProgress((done / PACK_BYTES.toFloat()).coerceIn(0f, 1f))
        }
        if (!isInstalled(ctx, voice)) throw java.io.IOException(tr("语音包不完整，请重试"))
        onProgress(1f)
        L.i("Chatterbox: paquete ONNX q4 descargado y verificado ($PACK_BYTES bytes)")
    }

    override fun delete(ctx: Context, voice: TtsVoice): Long {
        var freed = 0L
        for (pack in FILES) {
            val f = file(ctx, pack.name)
            if (f.isFile) { freed += f.length(); f.delete() }
        }
        return freed
    }

    // ---- Lógica pura (probada en unit tests) ----

    /** Texto tal como lo espera el tokenizador multilingüe V2: minúsculas + NFKD + [es]. */
    fun prepareText(text: String): String =
        "[es]" + Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFKD)

    /** position_ids del ejemplo oficial: >= START_SPEECH → 0; resto índice-1. */
    fun positionIds(inputIds: LongArray): LongArray =
        LongArray(inputIds.size) { i -> if (inputIds[i] >= START_SPEECH) 0L else (i - 1).toLong() }

    /** Argmax con penalización de repetición sobre los tokens ya generados. */
    fun nextToken(logits: FloatArray, generated: List<Long>, penalty: Float = 1.2f): Long {
        val scores = logits.copyOf()
        for (id in generated.toSet()) {
            val i = id.toInt()
            if (i in scores.indices) {
                scores[i] = if (scores[i] < 0f) scores[i] * penalty else scores[i] / penalty
            }
        }
        var best = 0
        for (i in scores.indices) if (scores[i] > scores[best]) best = i
        return best.toLong()
    }

    /** Tope de tokens de voz por frase (~25 tokens/s a 24 kHz, 960 muestras/token). */
    fun maxTokens(text: String): Int = min(768, max(160, text.length * 4))

    /**
     * BPE del tokenizador (vocabulario de caracteres, merges por rango).
     * Los tokens añadidos ([es], [SPACE], …) se reconocen antes de trocear.
     */
    fun bpeEncode(
        text: String,
        vocab: Map<String, Int>,
        merges: List<Pair<String, String>>,
        added: Map<String, Int>,
    ): List<Long> {
        val ranks = HashMap<Pair<String, String>, Int>(merges.size * 2)
        merges.forEachIndexed { i, p -> ranks.putIfAbsent(p, i) }
        val unk = (added["[UNK]"] ?: vocab["[UNK]"] ?: 1).toLong()
        val out = ArrayList<Long>()
        var rest = text.replace(" ", "[SPACE]")
        val addedByLen = added.keys.sortedByDescending { it.length }
        while (rest.isNotEmpty()) {
            val hit = addedByLen.firstOrNull { rest.startsWith(it) }
            if (hit != null) {
                out += added.getValue(hit).toLong()
                rest = rest.substring(hit.length)
                continue
            }
            val nextAdded = addedByLen.map { rest.indexOf(it) }.filter { it > 0 }.minOrNull()
                ?: rest.length
            val segment = rest.substring(0, nextAdded)
            rest = rest.substring(nextAdded)
            var symbols = segment.map { it.toString() }.toMutableList()
            while (symbols.size > 1) {
                var bestRank = Int.MAX_VALUE
                var bestAt = -1
                for (i in 0 until symbols.size - 1) {
                    val r = ranks[symbols[i] to symbols[i + 1]] ?: continue
                    if (r < bestRank) { bestRank = r; bestAt = i }
                }
                if (bestAt < 0) break
                symbols[bestAt] = symbols[bestAt] + symbols[bestAt + 1]
                symbols.removeAt(bestAt + 1)
            }
            for (s in symbols) out += (vocab[s] ?: unk.toInt()).toLong()
        }
        return out
    }

    // ---- Síntesis ONNX ----

    private class Tokenizer(file: File) {
        private val vocab: Map<String, Int>
        private val merges: List<Pair<String, String>>
        private val added: Map<String, Int>

        init {
            val root = JSONObject(file.readText())
            val model = root.getJSONObject("model")
            val v = model.getJSONObject("vocab")
            vocab = v.keys().asSequence().associateWith { v.getInt(it) }
            val m = model.getJSONArray("merges")
            merges = (0 until m.length()).map {
                val parts = m.getString(it).split(" ")
                parts[0] to parts[1]
            }
            val a = root.getJSONArray("added_tokens")
            added = (0 until a.length()).associate {
                val o = a.getJSONObject(it); o.getString("content") to o.getInt("id")
            }
        }

        /** [EXAGGERATION] <s> texto </s> <START_SPEECH> <START_SPEECH>, como la plantilla. */
        fun encode(text: String): LongArray {
            val ids = bpeEncode(prepareText(text), vocab, merges, added)
            return longArrayOf(6563L, 255L) + ids.toLongArray() + longArrayOf(0L, START_SPEECH, START_SPEECH)
        }
    }

    /** Lee un WAV PCM/float y lo deja mono a 24 kHz en [-1,1]. */
    internal fun readWav24k(file: File): FloatArray {
        val bytes = file.readBytes()
        require(bytes.size > 44 && String(bytes, 0, 4) == "RIFF") { "WAV no válido" }
        var fmt = 1; var channels = 1; var rate = SAMPLE_RATE; var bits = 16
        var dataOff = -1; var dataLen = 0
        var p = 12
        while (p + 8 <= bytes.size) {
            val id = String(bytes, p, 4)
            val len = ByteBuffer.wrap(bytes, p + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (id == "fmt ") {
                val b = ByteBuffer.wrap(bytes, p + 8, min(len, 16)).order(ByteOrder.LITTLE_ENDIAN)
                fmt = b.short.toInt(); channels = b.short.toInt(); rate = b.int
                b.int; b.short; bits = b.short.toInt()
            } else if (id == "data") {
                dataOff = p + 8; dataLen = min(len, bytes.size - dataOff)
            }
            p += 8 + len + (len % 2)
        }
        require(dataOff >= 0 && channels >= 1) { "WAV sin datos" }
        val bytesPer = max(1, bits / 8)
        val frames = dataLen / (bytesPer * channels)
        val buf = ByteBuffer.wrap(bytes, dataOff, dataLen).order(ByteOrder.LITTLE_ENDIAN)
        val mono = FloatArray(frames)
        for (i in 0 until frames) {
            var sum = 0f
            for (c in 0 until channels) {
                sum += when {
                    fmt == 3 && bits == 32 -> buf.float
                    bits == 16 -> buf.short / 32768f
                    bits == 24 -> {
                        val v = (buf.get().toInt() and 0xFF) or
                            ((buf.get().toInt() and 0xFF) shl 8) or (buf.get().toInt() shl 16)
                        v / 8388608f
                    }
                    bits == 32 -> buf.int / 2147483648f
                    bits == 8 -> ((buf.get().toInt() and 0xFF) - 128) / 128f
                    else -> throw IllegalStateException("WAV no soportado: fmt=$fmt bits=$bits")
                }
            }
            mono[i] = sum / channels
        }
        if (rate == SAMPLE_RATE) return mono
        val n = (mono.size.toLong() * SAMPLE_RATE / rate).toInt()
        return FloatArray(n) { i ->
            val x = i.toFloat() * rate / SAMPLE_RATE
            val i0 = x.toInt().coerceIn(0, mono.size - 1)
            val i1 = min(i0 + 1, mono.size - 1)
            mono[i0] + (mono[i1] - mono[i0]) * (x - i0)
        }
    }

    private fun session(env: OrtEnvironment, file: File): OrtSession =
        env.createSession(
            file.absolutePath,
            OrtSession.SessionOptions().apply {
                setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT)
                setIntraOpNumThreads(max(2, Runtime.getRuntime().availableProcessors() / 2))
            },
        )

    private fun OrtSession.Result.floats(name: String): Pair<FloatArray, LongArray> {
        val t = get(name).get() as OnnxTensor
        val b = t.floatBuffer.duplicate()
        return FloatArray(b.remaining()).also { b.get(it) } to t.info.shape
    }

    private fun OrtSession.Result.longs(name: String): Pair<LongArray, LongArray> {
        val t = get(name).get() as OnnxTensor
        val b = t.longBuffer.duplicate()
        return LongArray(b.remaining()).also { b.get(it) } to t.info.shape
    }

    override fun synthesize(
        ctx: Context, voice: TtsVoice, chunks: List<String>, speed: Float,
        onProgress: (chunk: Int, chunks: Int, progress: Float) -> Unit,
        isCancelled: () -> Boolean,
    ): TtsAudio {
        if (!isInstalled(ctx, voice)) throw IllegalStateException(tr("请先下载西班牙语基础语音"))
        val env = OrtEnvironment.getEnvironment()
        val tokenizer = Tokenizer(file(ctx, "tokenizer.json"))
        val reference = readWav24k(file(ctx, "default_voice.wav"))

        // 1) Condición de la voz de referencia (una vez para todas las frases).
        val condEmb: Pair<FloatArray, LongArray>
        val promptTokens: LongArray
        val speakerEmb: Pair<FloatArray, LongArray>
        val speakerFeat: Pair<FloatArray, LongArray>
        session(env, file(ctx, "speech_encoder.onnx")).use { enc ->
            OnnxTensor.createTensor(
                env, FloatBuffer.wrap(reference), longArrayOf(1, reference.size.toLong()),
            ).use { input ->
                enc.run(mapOf("audio_values" to input)).use { r ->
                    condEmb = r.floats("audio_features")
                    promptTokens = r.longs("audio_tokens").first
                    speakerEmb = r.floats("speaker_embeddings")
                    speakerFeat = r.floats("speaker_features")
                }
            }
        }

        val parts = ArrayList<FloatArray>(chunks.size)
        session(env, file(ctx, "embed_tokens.onnx")).use { embed ->
            session(env, file(ctx, "language_model.onnx")).use { lm ->
                chunks.forEachIndexed { index, text ->
                    if (isCancelled()) throw java.util.concurrent.CancellationException()
                    val speechTokens = generateTokens(
                        env, embed, lm, tokenizer, condEmb, text, isCancelled,
                    ) { frac ->
                        onProgress(index, chunks.size, (index + frac) / chunks.size)
                    }
                    val all = promptTokens + speechTokens
                    session(env, file(ctx, "conditional_decoder.onnx")).use { dec ->
                        val inputs = mapOf(
                            "speech_tokens" to OnnxTensor.createTensor(
                                env, LongBuffer.wrap(all), longArrayOf(1, all.size.toLong()),
                            ),
                            "speaker_embeddings" to OnnxTensor.createTensor(
                                env, FloatBuffer.wrap(speakerEmb.first), speakerEmb.second,
                            ),
                            "speaker_features" to OnnxTensor.createTensor(
                                env, FloatBuffer.wrap(speakerFeat.first), speakerFeat.second,
                            ),
                        )
                        try {
                            dec.run(inputs).use { r ->
                                var wav = r.floats("waveform").first
                                // V3/V2: el último token no se escucha (960 muestras).
                                if (wav.size > 960) wav = wav.copyOf(wav.size - 960)
                                if (wav.isEmpty()) throw java.io.IOException(tr("基础语音没有生成音频"))
                                parts += wav
                            }
                        } finally {
                            inputs.values.forEach { it.close() }
                        }
                    }
                    onProgress(index + 1, chunks.size, (index + 1).toFloat() / chunks.size)
                }
            }
        }

        val pause = FloatArray((SAMPLE_RATE * 0.25f).toInt())
        val total = parts.sumOf { it.size } + pause.size * (parts.size - 1).coerceAtLeast(0)
        val out = FloatArray(total)
        var o = 0
        parts.forEachIndexed { i, part ->
            System.arraycopy(part, 0, out, o, part.size); o += part.size
            if (i < parts.size - 1) o += pause.size
        }
        return TtsAudio(out, SAMPLE_RATE)
    }

    /** Bucle autorregresivo con KV-cache; devuelve tokens de voz sin START/STOP. */
    private fun generateTokens(
        env: OrtEnvironment,
        embed: OrtSession,
        lm: OrtSession,
        tokenizer: Tokenizer,
        condEmb: Pair<FloatArray, LongArray>,
        text: String,
        isCancelled: () -> Boolean,
        onFrac: (Float) -> Unit,
    ): LongArray {
        val inputIds = tokenizer.encode(text)
        var ids = inputIds
        var positions = positionIds(inputIds)
        val generated = arrayListOf(START_SPEECH)
        val cap = maxTokens(text)
        var past: OrtSession.Result? = null
        var pastLen = 0
        try {
            for (step in 0 until cap) {
                if (isCancelled()) throw java.util.concurrent.CancellationException()
                val embeds: Pair<FloatArray, LongArray>
                val embedInputs = mapOf(
                    "input_ids" to OnnxTensor.createTensor(
                        env, LongBuffer.wrap(ids), longArrayOf(1, ids.size.toLong()),
                    ),
                    "position_ids" to OnnxTensor.createTensor(
                        env, LongBuffer.wrap(positions), longArrayOf(1, positions.size.toLong()),
                    ),
                    "exaggeration" to OnnxTensor.createTensor(
                        env, FloatBuffer.wrap(floatArrayOf(0.5f)), longArrayOf(1),
                    ),
                )
                try {
                    embed.run(embedInputs).use { r -> embeds = r.floats("inputs_embeds") }
                } finally {
                    embedInputs.values.forEach { it.close() }
                }

                val hidden = embeds.second[2].toInt()
                val seq = embeds.second[1].toInt()
                val inputs = HashMap<String, OnnxTensor>()
                val owned = ArrayList<OnnxTensor>()
                if (step == 0) {
                    val condSeq = condEmb.second[1].toInt()
                    val joined = FloatArray((condSeq + seq) * hidden)
                    System.arraycopy(condEmb.first, 0, joined, 0, condEmb.first.size)
                    System.arraycopy(embeds.first, 0, joined, condEmb.first.size, embeds.first.size)
                    val t = OnnxTensor.createTensor(
                        env, FloatBuffer.wrap(joined), longArrayOf(1, (condSeq + seq).toLong(), hidden.toLong()),
                    )
                    inputs["inputs_embeds"] = t; owned += t
                    val mask = OnnxTensor.createTensor(
                        env, LongBuffer.wrap(LongArray(condSeq + seq) { 1L }),
                        longArrayOf(1, (condSeq + seq).toLong()),
                    )
                    inputs["attention_mask"] = mask; owned += mask
                    for (layer in 0 until 30) for (kv in listOf("key", "value")) {
                        val empty = OnnxTensor.createTensor(
                            env, FloatBuffer.wrap(FloatArray(0)), longArrayOf(1, 16, 0, 64),
                        )
                        inputs["past_key_values.$layer.$kv"] = empty; owned += empty
                    }
                    pastLen = condSeq + seq
                } else {
                    val t = OnnxTensor.createTensor(env, FloatBuffer.wrap(embeds.first), embeds.second)
                    inputs["inputs_embeds"] = t; owned += t
                    val mask = OnnxTensor.createTensor(
                        env, LongBuffer.wrap(LongArray(pastLen + seq) { 1L }),
                        longArrayOf(1, (pastLen + seq).toLong()),
                    )
                    inputs["attention_mask"] = mask; owned += mask
                    val prev = past!!
                    for (layer in 0 until 30) for (kv in listOf("key", "value")) {
                        inputs["past_key_values.$layer.$kv"] =
                            prev.get("present.$layer.$kv").get() as OnnxTensor
                    }
                    pastLen += seq
                }

                val result = try {
                    lm.run(inputs)
                } finally {
                    owned.forEach { it.close() }
                }
                past?.close()
                past = result
                val (logits, shape) = result.floats("logits")
                val vocabSize = shape[2].toInt()
                val last = logits.copyOfRange(logits.size - vocabSize, logits.size)
                val next = nextToken(last, generated)
                onFrac(min(0.95f, (step + 1).toFloat() / cap))
                if (next == STOP_SPEECH) break
                generated += next
                ids = longArrayOf(next)
                positions = longArrayOf((step + 1).toLong())
            }
        } finally {
            past?.close()
        }
        // Sin el START inicial; el STOP no se añadió.
        return generated.drop(1).toLongArray()
    }
}
