package com.taocrypt.micmask.tts

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.taocrypt.micmask.L
import com.taocrypt.micmask.tr
import micmask.core.Wav
import java.io.File
import java.util.Locale
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Respaldo sin descarga: TTS del sistema Android.
 * Español primero; también ofrece los demás idiomas/vozes instalados en el
 * teléfono. La calidad y la entonación dependen de la voz del sistema; el
 * resultado se convierte después a la voz clonada igual que con Piper.
 *
 * Nota honesta: algunas voces del sistema necesitan conexión para sonar
 * (la API lo marca con FEATURE_NETWORK_SYNTHESIS); se indica en la etiqueta.
 */
object SystemTtsProvider : TtsProvider {
    override val id = "system"
    override val labelKey = "系统语音（无需下载）"

    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var ready = false
    @Volatile private var cachedVoices: List<TtsVoice> = emptyList()

    private val FALLBACK = TtsVoice(
        id = "system:es",
        languageTag = "es",
        labelKey = "系统西班牙语语音",
        license = "",
        sampleRate = 22050,
    )

    /** Inicializa el motor del sistema (bloqueante, máx. 10 s). Llamar en hilo de fondo. */
    @Synchronized
    fun ensureInit(ctx: Context): Boolean {
        if (ready && tts != null) return true
        val latch = CountDownLatch(1)
        var ok = false
        val engine = TextToSpeech(ctx.applicationContext) { status ->
            ok = status == TextToSpeech.SUCCESS
            latch.countDown()
        }
        if (!latch.await(10, TimeUnit.SECONDS) || !ok) {
            runCatching { engine.shutdown() }
            L.w("TTS del sistema no inicializó")
            return false
        }
        tts = engine
        ready = true
        cachedVoices = readVoices(engine)
        L.i("TTS del sistema listo: ${cachedVoices.size} voces")
        return true
    }

    private fun readVoices(engine: TextToSpeech): List<TtsVoice> {
        val all = runCatching { engine.voices?.toList() }.getOrNull().orEmpty()
        if (all.isEmpty()) return listOf(FALLBACK)
        val mapped = all.map { v ->
            val tag = v.locale.toLanguageTag()
            val net = v.features?.contains(TextToSpeech.Engine.KEY_FEATURE_NETWORK_SYNTHESIS) == true
            TtsVoice(
                id = "system:${v.name}",
                languageTag = tag,
                // Nombre real de la voz del sistema; no pasa por tr() porque es un dato del teléfono.
                // Se guarda en labelKey y la UI lo muestra tal cual si empieza por «system:» en el id.
                labelKey = v.name + if (net) " · " + tr("需要网络") else "",
                gender = "",
                sampleRate = 22050,
            )
        }
        // Español primero, luego el resto por idioma y nombre
        return mapped.sortedWith(compareBy({ if (it.languageTag.startsWith("es")) 0 else 1 }, { it.languageTag }, { it.id }))
    }

    override fun languages(): List<String> =
        (listOf("es") + cachedVoices.map { it.languageTag.substringBefore('-') }).distinct()

    override fun voices(ctx: Context): List<TtsVoice> =
        cachedVoices.ifEmpty { listOf(FALLBACK) }

    override fun isInstalled(ctx: Context, voice: TtsVoice): Boolean = true

    override fun download(ctx: Context, voice: TtsVoice, onProgress: (Float) -> Unit, isCancelled: () -> Boolean) {
        onProgress(1f) // no descarga nada
    }

    override fun delete(ctx: Context, voice: TtsVoice): Long = 0L

    override fun synthesize(
        ctx: Context,
        voice: TtsVoice,
        chunks: List<String>,
        speed: Float,
        onProgress: (chunk: Int, chunks: Int, progress: Float) -> Unit,
        isCancelled: () -> Boolean,
    ): TtsAudio {
        if (!ensureInit(ctx)) throw IllegalStateException(tr("此手机没有可用的系统语音"))
        val engine = tts ?: throw IllegalStateException(tr("此手机没有可用的系统语音"))
        synchronized(this) {
            val sysVoice = engine.voices?.firstOrNull { "system:${it.name}" == voice.id }
            if (sysVoice != null) {
                engine.voice = sysVoice
            } else {
                val loc = Locale.forLanguageTag(voice.languageTag.ifBlank { "es" })
                val r = engine.setLanguage(loc)
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                    throw IllegalStateException(tr("手机没有安装 {0} 的语音；请下载 Piper 西班牙语语音或在设置里安装该语言", voice.languageTag))
                }
            }
            engine.setSpeechRate(speed.coerceIn(0.5f, 2.0f))
            engine.setPitch(1.0f)

            val dir = File(ctx.cacheDir, "tts-system").apply { mkdirs() }
            val parts = ArrayList<Pair<FloatArray, Int>>(chunks.size)
            chunks.forEachIndexed { i, text ->
                if (isCancelled()) throw java.util.concurrent.CancellationException()
                val f = File(dir, "chunk_$i.wav")
                f.delete()
                val latch = CountDownLatch(1)
                var error: String? = null
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) {}
                    override fun onDone(id: String?) { latch.countDown() }
                    @Deprecated("deprecated in Java")
                    override fun onError(id: String?) { error = "error"; latch.countDown() }
                    override fun onError(id: String?, code: Int) { error = "error $code"; latch.countDown() }
                })
                val params = Bundle()
                val r = engine.synthesizeToFile(text, params, f, "micmask-tts-$i")
                if (r != TextToSpeech.SUCCESS) throw java.io.IOException(tr("系统语音拒绝了这段文字"))
                if (!latch.await(60, TimeUnit.SECONDS)) throw java.io.IOException(tr("系统语音耗时过长"))
                if (error != null || !f.isFile || f.length() < 100) {
                    throw java.io.IOException(tr("系统语音没有生成音频（{0}）", error ?: "sin archivo"))
                }
                val wav = Wav.read(f)
                parts += wav.samples to wav.sampleRate
                f.delete()
                onProgress(i + 1, chunks.size, (i + 1).toFloat() / chunks.size)
            }
            val sr = parts.first().second
            val pause = FloatArray((sr * 0.25f).toInt())
            val total = parts.sumOf { it.first.size } + pause.size * (parts.size - 1).coerceAtLeast(0)
            val out = FloatArray(total)
            var o = 0
            parts.forEachIndexed { i, (samples, _) ->
                System.arraycopy(samples, 0, out, o, samples.size); o += samples.size
                if (i < parts.size - 1) o += pause.size
            }
            return TtsAudio(out, sr)
        }
    }
}
