package com.taocrypt.micmask

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import micmask.core.Resampler
import micmask.core.Wav
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max

/**
 * 音频输入输出。
 *
 * 输入：WAV 直接解析；mp3/m4a/aac/flac/ogg 走 MediaExtractor + MediaCodec 解码成 PCM。
 *       解码后统一下混为单声道，并重采样到 16k（HuBERT / RMVPE 的输入采样率）。
 * 输出：40k 单声道 WAV；优先落到系统「音乐/MicMask」，失败则落到应用外部私有目录。
 */
object AudioIo {

    const val TARGET_SR = 16000

    /**
     * No. 49 (B12): única cabecera WAV PCM16 mono (44 bytes). Antes estaba
     * copiada en buildWav, MeanVc2Clip, QuickRecService, SoundBoard y
     * OnlineEngine.wavBytes, cada una con su sampleRate/datos: una
     * divergencia (byteRate, blockAlign, tamaños) producía WAV que otros
     * reproductores/servicios rechazan o reproducen a otra velocidad.
     * Bytes idénticos a los de las cinco copias para igual sr y dataLen.
     */
    internal fun wavHeader(sampleRate: Int, dataLen: Int): ByteArray {
        val bb = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        bb.put("RIFF".toByteArray(Charsets.US_ASCII)); bb.putInt(36 + dataLen)
        bb.put("WAVE".toByteArray(Charsets.US_ASCII))
        bb.put("fmt ".toByteArray(Charsets.US_ASCII)); bb.putInt(16)
        bb.putShort(1); bb.putShort(1)
        bb.putInt(sampleRate); bb.putInt(sampleRate * 2)
        bb.putShort(2); bb.putShort(16)
        bb.put("data".toByteArray(Charsets.US_ASCII)); bb.putInt(dataLen)
        return bb.array()
    }

    class Decoded(val samples: FloatArray, val sampleRate: Int, val originRate: Int, val sourceName: String)

    fun displayName(ctx: Context, uri: Uri): String {
        try {
            ctx.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) return c.getString(idx) ?: "audio"
            }
        } catch (_: Exception) {
        }
        return uri.lastPathSegment ?: "audio"
    }

    /** Pista de audio de un archivo local (audio o vídeo), para elegir si hay varias. */
    class TrackInfo(val index: Int, val mime: String, val language: String?, val channels: Int, val sampleRate: Int) {
        val label: String get() = UniversalAudio.codecLabel(mime)
    }

    /** Lista las pistas de audio sin decodificar; vacío si Android no reconoce el contenedor. */
    fun probeAudioTracks(ctx: Context, uri: Uri): List<TrackInfo> = runCatching {
        val ex = MediaExtractor()
        try {
            openExtractor(ctx, uri, ex)
            (0 until ex.trackCount).mapNotNull { i ->
                val f = ex.getTrackFormat(i); val mime = f.getString(MediaFormat.KEY_MIME) ?: return@mapNotNull null
                if (!mime.startsWith("audio/")) null else TrackInfo(i, mime,
                    runCatching { f.getString(MediaFormat.KEY_LANGUAGE) }.getOrNull()?.takeIf { it.isNotBlank() && it != "und" },
                    runCatching { f.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }.getOrDefault(1),
                    runCatching { f.getInteger(MediaFormat.KEY_SAMPLE_RATE) }.getOrDefault(0))
            }
        } finally { ex.release() }
    }.getOrDefault(emptyList())

    private fun openExtractor(ctx: Context, uri: Uri, ex: MediaExtractor) {
        // Por descriptor: un vídeo grande no se carga entero en memoria.
        val pfd = ctx.contentResolver.openFileDescriptor(uri, "r")
        if (pfd != null) { pfd.use { ex.setDataSource(it.fileDescriptor) }; return }
        ex.setDataSource(ctx, uri, null)
    }

    /**
     * Decodifica cualquier audio/vídeo local que Android sepa decodificar a mono 16 kHz:
     * WAV, MP3, M4A/AAC, FLAC, OGG/Opus, AMR/AWB y la pista de audio de MP4/MKV/WebM/MOV/3GP
     * (WMA/AC-3/ALAC solo si el dispositivo trae ese códec). Nada se sube a ningún servidor.
     * @param trackIndex pista elegida; -1 = primera pista de audio.
     */
    fun decodeTo16k(ctx: Context, uri: Uri, maxSec: Int = 0, trackIndex: Int = -1): Decoded {
        val name = displayName(ctx, uri)
        val d = try {
            decodeWithCodec(ctx, uri, maxSec, trackIndex)
        } catch (t: Throwable) {
            // WAV que el extractor no acepte: parser propio, solo si no es enorme.
            val bytes = runCatching { ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() } }.getOrNull()
            val isWav = bytes != null && bytes.size > 12 && bytes.size < 256 * 1024 * 1024 &&
                String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" && String(bytes, 8, 4, Charsets.US_ASCII) == "WAVE"
            if (!isWav) throw t
            val w = Wav.read(bytes!!)
            val lim = if (maxSec > 0) maxSec.toLong() * w.sampleRate else Long.MAX_VALUE
            (if (w.samples.size > lim) w.samples.copyOf(lim.toInt()) else w.samples) to w.sampleRate
        }
        val mono16k = if (d.second == TARGET_SR) d.first else Resampler.convert(d.first, d.second, TARGET_SR)
        return Decoded(preprocess16k(mono16k), TARGET_SR, d.second, name)
    }

    /**
     * 预处理：去直流 + 峰值归一化到 0.95。录音和文件解码必须走同一套处理。
     * @param maxGain 增益上限，录音路径传约 +30dB，避免把底噪拉满；文件路径不限制。
     */
    fun preprocess16k(
        samples: FloatArray,
        inPlace: Boolean = true,
        maxGain: Float = Float.MAX_VALUE,
    ): FloatArray {
        val out = if (inPlace) samples else samples.copyOf()
        var mean = 0.0
        for (v in out) mean += v
        mean /= max(1, out.size)
        var peak = 1e-6f
        for (v in out) {
            val a = abs(v - mean).toFloat()
            if (a > peak) peak = a
        }
        val gain = (0.95f / peak).coerceAtMost(maxGain)
        val meanF = mean.toFloat()
        for (i in out.indices) out[i] = (out[i] - meanF) * gain
        return out
    }

    /** MediaExtractor + MediaCodec → mono float. PCM16, float y 8 bits según salida del códec. */
    private fun decodeWithCodec(ctx: Context, uri: Uri, maxSec: Int = 0, trackIndex: Int = -1): Pair<FloatArray, Int> {
        val extractor = MediaExtractor()
        try {
            try { openExtractor(ctx, uri, extractor) } catch (t: Throwable) {
                throw IllegalStateException(tr("Android no reconoce este archivo o su códec. Prueba con WAV, MP3, M4A, FLAC, OGG/Opus, AMR o un vídeo MP4/MKV/WebM/MOV/3GP con pista de audio compatible."), t)
            }
            var chosen = -1; var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i); val mime = f.getString(MediaFormat.KEY_MIME) ?: continue
                if (!mime.startsWith("audio/")) continue
                if (trackIndex < 0 || i == trackIndex) { chosen = i; format = f; break }
            }
            if (chosen < 0 || format == null) throw IllegalStateException(tr("El archivo no tiene pista de audio"))
            extractor.selectTrack(chosen)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            val codec = try { MediaCodec.createDecoderByType(mime) } catch (t: Throwable) {
                throw IllegalStateException(tr("Códec no soportado por Android en este teléfono: {0}. Convierte el archivo a MP3, M4A, WAV u OGG e inténtalo de nuevo.", UniversalAudio.codecLabel(mime)), t)
            }
            try {
                codec.configure(format, null, null, 0); codec.start()
                var sampleRate = runCatching { format.getInteger(MediaFormat.KEY_SAMPLE_RATE) }.getOrDefault(TARGET_SR)
                var channels = max(1, runCatching { format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }.getOrDefault(1))
                var pcmEncoding = android.media.AudioFormat.ENCODING_PCM_16BIT
                var out = FloatArray(1 shl 18); var n = 0
                val info = MediaCodec.BufferInfo(); var sawInEos = false; var sawOutEos = false
                while (!sawOutEos) {
                    if (!sawInEos) {
                        val inIdx = codec.dequeueInputBuffer(10_000)
                        if (inIdx >= 0) {
                            val inBuf = codec.getInputBuffer(inIdx)!!
                            val sz = extractor.readSampleData(inBuf, 0)
                            if (sz < 0) { codec.queueInputBuffer(inIdx, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM); sawInEos = true }
                            else { codec.queueInputBuffer(inIdx, 0, sz, extractor.sampleTime, 0); extractor.advance() }
                        }
                    }
                    val outIdx = codec.dequeueOutputBuffer(info, 10_000)
                    if (outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        val nf = codec.outputFormat
                        sampleRate = runCatching { nf.getInteger(MediaFormat.KEY_SAMPLE_RATE) }.getOrDefault(sampleRate)
                        channels = max(1, runCatching { nf.getInteger(MediaFormat.KEY_CHANNEL_COUNT) }.getOrDefault(channels))
                        pcmEncoding = runCatching { nf.getInteger(MediaFormat.KEY_PCM_ENCODING) }.getOrDefault(pcmEncoding)
                    } else if (outIdx >= 0) {
                        if (info.size > 0) {
                            val buf = codec.getOutputBuffer(outIdx)!!
                            buf.position(info.offset); buf.limit(info.offset + info.size)
                            val bb = buf.order(ByteOrder.nativeOrder())
                            val count = when (pcmEncoding) {
                                android.media.AudioFormat.ENCODING_PCM_FLOAT -> bb.remaining() / 4
                                android.media.AudioFormat.ENCODING_PCM_8BIT -> bb.remaining()
                                else -> bb.remaining() / 2
                            }
                            if (n + count > out.size) out = out.copyOf(maxOf(out.size * 2, n + count))
                            when (pcmEncoding) {
                                android.media.AudioFormat.ENCODING_PCM_FLOAT -> bb.asFloatBuffer().get(out, n, count)
                                android.media.AudioFormat.ENCODING_PCM_8BIT -> for (k in 0 until count) out[n + k] = ((bb.get().toInt() and 0xFF) - 128) / 128f
                                else -> { val sb = bb.asShortBuffer(); for (k in 0 until count) out[n + k] = sb.get() / 32768f }
                            }
                            n += count
                            if (maxSec > 0 && n.toLong() >= maxSec.toLong() * sampleRate * channels) sawOutEos = true
                        }
                        codec.releaseOutputBuffer(outIdx, false)
                        if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) sawOutEos = true
                    }
                }
                if (n == 0) throw IllegalStateException(tr("No se pudo extraer audio de este archivo; puede que su códec no esté soportado en este teléfono."))
                val frames = n / channels; val mono = FloatArray(frames)
                for (f in 0 until frames) { var acc = 0f; for (c in 0 until channels) acc += out[f * channels + c]; mono[f] = acc / channels }
                return mono to sampleRate
            } finally { runCatching { codec.stop() }; codec.release() }
        } finally { extractor.release() }
    }

    /** 录音落盘目录：外部私有目录/recordings（外部不可用时退回内部） */
    fun recordingsDir(ctx: Context): File =
        File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "recordings").also { it.mkdirs() }

    /**
     * 只写 App 私有目录的 WAV（不进系统媒体库）。
     *
     * 用于录音这类「中间素材」：用户不需要在系统音乐 App 里看到几十条试录片段，
     * 但要能在应用内回放和再次作为输入。
     */
    fun saveLocalWav(
        ctx: Context,
        samples: FloatArray,
        sampleRate: Int,
        subDir: String,
        baseName: String,
        normalize: Boolean = true,
        maxGain: Float = Float.MAX_VALUE,
    ): File {
        val dir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, subDir).also { it.mkdirs() }
        val f = File(dir, "$baseName.wav")
        val data = if (normalize) preprocess16k(samples.copyOf(), inPlace = true, maxGain = maxGain) else samples
        // 传 peak = 实际峰值，避免 Wav.write 内部再做一次归一化把 maxGain 的限制抹掉
        var mx = 1e-9f
        for (s in data) if (abs(s) > mx) mx = abs(s)
        Wav.write(f, data, sampleRate, peak = minOf(0.95f, mx))
        return f
    }

    /** 列出某个 App 子目录里的 wav，按修改时间倒序（新录的排前面） */
    fun listWavs(ctx: Context, subDir: String): List<File> {
        val dir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, subDir)
        return dir.listFiles()
            ?.filter { it.isFile && it.extension.equals("wav", ignoreCase = true) }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    class SaveResult(val file: File, val displayPath: String, val mediaUri: Uri?)

    /** 保存 40k 单声道 WAV。总是先落本地文件（用于播放/分享），再尝试复制进系统「音乐/MicMask」。 */
    fun saveWav(ctx: Context, samples: FloatArray, sampleRate: Int, baseName: String): SaveResult {
        val bytes = buildWav(samples, sampleRate, 0.95f)
        val fileName = "$baseName.wav"

        val dir = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "output").also { it.mkdirs() }
        val f = File(dir, fileName)
        f.writeBytes(bytes)

        var uri: Uri? = null
        var display = f.absolutePath
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Audio.Media.MIME_TYPE, "audio/wav")
                    put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/MicMask")
                    put(MediaStore.Audio.Media.IS_MUSIC, 1)
                }
                val u = ctx.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                if (u != null) {
                    ctx.contentResolver.openOutputStream(u)?.use { it.write(bytes) }
                    uri = u
                    display = tr("音乐/MicMask/{0}", fileName)
                }
            } catch (_: Exception) {
            }
        }
        return SaveResult(f, display, uri)
    }

    private fun buildWav(samples: FloatArray, sampleRate: Int, peak: Float): ByteArray {
        var maxAbs = 1e-9f
        for (s in samples) if (abs(s) > maxAbs) maxAbs = abs(s)
        val gain = peak / maxAbs
        val dataLen = samples.size * 2
        val bb = ByteBuffer.allocate(44 + dataLen).order(ByteOrder.LITTLE_ENDIAN)
        bb.put(wavHeader(sampleRate, dataLen))
        for (s in samples) {
            val v = (s * gain).coerceIn(-1f, 1f)
            bb.putShort((v * 32767f).toInt().toShort())
        }
        return bb.array()
    }

    // ---------------------------------------------------------------- 文件变声体验（P3）

    /** 不解码，先读时长（秒）；读不到返回 null。用来在解码前拦截超长音频 */
    fun probeDurationSec(ctx: Context, uri: Uri): Float? = runCatching {
        val r = android.media.MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            r.extractMetadata(android.media.MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()?.let { it / 1000f }
        } finally { runCatching { r.release() } }
    }.getOrNull()

    /** 输入波形缩略图：分 [bins] 段取峰值（0..1） */
    fun waveOf(x: FloatArray, bins: Int = 160): FloatArray {
        if (x.isEmpty()) return FloatArray(0)
        val out = FloatArray(bins); var mx = 1e-6f
        for (b in 0 until bins) {
            val a = (x.size.toLong() * b / bins).toInt(); val e = maxOf(a + 1, (x.size.toLong() * (b + 1) / bins).toInt())
            var p = 0f; var i = a; while (i < e && i < x.size) { val v = abs(x[i]); if (v > p) p = v; i++ }
            out[b] = p; if (p > mx) mx = p
        }
        for (b in 0 until bins) out[b] /= mx
        return out
    }

    fun outputDir(ctx: Context): File = File(ctx.getExternalFilesDir(null) ?: ctx.filesDir, "output").also { it.mkdirs() }

    /** 结果历史：output/ 里的 wav/m4a，新→旧 */
    fun listOutputs(ctx: Context): List<File> = outputDir(ctx).listFiles()
        ?.filter { it.isFile && it.extension.lowercase() in AudioFormats.OUTPUT_EXTENSIONS && !it.name.startsWith("autorun") }
        ?.sortedByDescending { it.lastModified() } ?: emptyList()

    /** LRU：只留最近 [keep] 条（App 内副本；已存进「音乐/MicMask」的不动） */
    fun pruneOutputs(ctx: Context, keep: Int = 30): Int {
        val old = listOutputs(ctx).drop(keep)
        old.forEach { it.delete() }
        return old.size
    }

    /**
     * WAV → M4A（AAC-LC 单声道 128 kbps），用系统 MediaCodec + MediaMuxer，不引第三方编码库。
     * AAC 不支持 40 kHz，先重采样到 48 kHz。
     */
    fun encodeM4a(src: File, dst: File, bitRate: Int = 128_000) =
        encode(src, dst, android.media.MediaFormat.MIMETYPE_AUDIO_AAC, bitRate,
            android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4, aac = true)

    /**
     * WAV → OGG/Opus (单声道 64 kbps, fork en español), con el codificador Opus del sistema.
     * Necesita Android 10+ (API 29): muxer OGG y codificador Opus del sistema, sin terceros.
     */
    fun encodeOggOpus(src: File, dst: File, bitRate: Int = 64_000) {
        if (!AudioFormats.oggSupported(Build.VERSION.SDK_INT))
            throw IllegalStateException(tr("OGG/Opus 需要 Android 10 以上"))
        encode(src, dst, android.media.MediaFormat.MIMETYPE_AUDIO_OPUS, bitRate,
            android.media.MediaMuxer.OutputFormat.MUXER_OUTPUT_OGG, aac = false)
    }

    private fun encode(src: File, dst: File, mime: String, bitRate: Int, muxFormat: Int, aac: Boolean) {
        val w = Wav.read(src)
        val sr = 48000
        val pcm = if (w.sampleRate == sr) w.samples else micmask.core.Resampler.convert(w.samples, w.sampleRate, sr)
        val fmt = android.media.MediaFormat.createAudioFormat(mime, sr, 1).apply {
            if (aac) setInteger(android.media.MediaFormat.KEY_AAC_PROFILE, android.media.MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(android.media.MediaFormat.KEY_BIT_RATE, bitRate)
            setInteger(android.media.MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
        }
        val enc = android.media.MediaCodec.createEncoderByType(mime)
        enc.configure(fmt, null, null, android.media.MediaCodec.CONFIGURE_FLAG_ENCODE)
        enc.start()
        val mux = android.media.MediaMuxer(dst.absolutePath, muxFormat)
        var track = -1; var muxing = false
        val info = android.media.MediaCodec.BufferInfo()
        var pos = 0; var inDone = false; var outDone = false
        try {
            while (!outDone) {
                if (!inDone) {
                    val ii = enc.dequeueInputBuffer(10_000)
                    if (ii >= 0) {
                        val buf = enc.getInputBuffer(ii)!!; buf.clear()
                        val n = minOf(buf.remaining() / 2, pcm.size - pos)
                        val bb = buf.order(ByteOrder.LITTLE_ENDIAN)
                        for (k in 0 until n) bb.putShort((pcm[pos + k].coerceIn(-1f, 1f) * 32767f).toInt().toShort())
                        val ptsUs = pos * 1_000_000L / sr
                        pos += n
                        if (pos >= pcm.size) { enc.queueInputBuffer(ii, 0, n * 2, ptsUs, android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM); inDone = true }
                        else enc.queueInputBuffer(ii, 0, n * 2, ptsUs, 0)
                    }
                }
                val oi = enc.dequeueOutputBuffer(info, 10_000)
                when {
                    oi == android.media.MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> { track = mux.addTrack(enc.outputFormat); mux.start(); muxing = true }
                    oi >= 0 -> {
                        val ob = enc.getOutputBuffer(oi)!!
                        if (info.flags and android.media.MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0) info.size = 0
                        if (info.size > 0 && muxing) { ob.position(info.offset); ob.limit(info.offset + info.size); mux.writeSampleData(track, ob, info) }
                        enc.releaseOutputBuffer(oi, false)
                        if (info.flags and android.media.MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) outDone = true
                    }
                }
            }
        } finally {
            runCatching { enc.stop() }; runCatching { enc.release() }
            runCatching { if (muxing) mux.stop() }; runCatching { mux.release() }
        }
    }

    /** 把 App 内文件复制进系统「音乐/MicMask」，返回显示路径（Android 10 以下返回 null） */
    fun copyToMusic(ctx: Context, f: File, mime: String): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            val values = ContentValues().apply {
                put(MediaStore.Audio.Media.DISPLAY_NAME, f.name)
                put(MediaStore.Audio.Media.MIME_TYPE, mime)
                put(MediaStore.Audio.Media.RELATIVE_PATH, Environment.DIRECTORY_MUSIC + "/MicMask")
                put(MediaStore.Audio.Media.IS_MUSIC, 1)
            }
            val u = ctx.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            ctx.contentResolver.openOutputStream(u)?.use { o -> f.inputStream().use { it.copyTo(o) } }
            tr("音乐/MicMask/{0}", f.name)
        }.getOrNull()
    }
}
