package com.taocrypt.micmask.samples

import android.content.Context
import com.taocrypt.micmask.L
import com.taocrypt.micmask.voicedl.RemoteVoice
import com.taocrypt.micmask.voicedl.VoiceDownloadNet
import com.taocrypt.micmask.voicedl.isAudioPath
import java.io.File
import java.util.zip.ZipFile

/**
 * Samples ORIGINALES de la fuente (No. 38): los que expone la ficha/repo/ZIP
 * de cada voz, descargados y guardados tal cual, sin convertir ni
 * regenerar. Viven en filesDir/official-samples/<voz>/ con origin.txt
 * (fuente, ficha y nombre remoto) para declarar de dónde salieron. Si la
 * fuente no expone samples, no hay carpeta y la interfaz lo dice; el
 * respaldo son los samples generados localmente (No. 36), etiquetados.
 */
object OfficialSamples {

    fun dir(ctx: Context, voice: String): File =
        File(File(ctx.filesDir, "official-samples"), VoiceSamples.sanitizeVoice(voice))

    /** Samples originales guardados de la voz, en orden de nombre. */
    fun list(ctx: Context, voice: String): List<File> =
        dir(ctx, voice).listFiles()
            ?.filter { it.isFile && it.length() > 0 && isAudioPath(it.name) }
            ?.sortedBy { it.name.lowercase() } ?: emptyList()

    /** Origen declarado (fuente · ficha), o null si no hay samples. */
    fun origin(ctx: Context, voice: String): String? =
        File(dir(ctx, voice), "origin.txt").takeIf { it.isFile }
            ?.readText()?.trim()?.ifBlank { null }

    /** Fuente guardada de la voz (para DESCARGAR DE NUEVO), o null. */
    fun saveSource(ctx: Context, voice: String, remote: RemoteVoice) {
        if (voice.isBlank()) return
        runCatching {
            val d = dir(ctx, voice).apply { mkdirs() }
            File(d, "source.json").writeText(
                com.taocrypt.micmask.voicedl.VoiceJobCodec.encode(
                    listOf(com.taocrypt.micmask.voicedl.PersistedVoiceJob(remote))))
        }.onFailure { L.w("official-samples: no se guardó fuente de $voice: ${it.message}") }
    }

    fun loadSource(ctx: Context, voice: String): RemoteVoice? = runCatching {
        val f = File(dir(ctx, voice), "source.json")
        if (!f.isFile) null
        else com.taocrypt.micmask.voicedl.VoiceJobCodec.decode(f.readText())
            .firstOrNull()?.voice
    }.getOrNull()

    fun deleteForVoice(ctx: Context, voice: String): Boolean {
        val d = dir(ctx, voice)
        return !d.exists() || d.deleteRecursively()
    }

    /**
     * Guarda [files] como samples originales de [voice] declarando su
     * origen. Solo audio; se copian tal cual. Devuelve cuántos quedaron.
     */
    fun save(ctx: Context, voice: String, files: List<File>, origin: String): Int {
        val audio = files.filter { it.isFile && it.length() > 0 && isAudioPath(it.name) }
        if (audio.isEmpty() || voice.isBlank()) return 0
        val d = dir(ctx, voice).apply { mkdirs() }
        var n = 0
        for (f in audio) {
            val dst = File(d, f.name.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
            runCatching {
                if (dst.absolutePath != f.absolutePath) f.copyTo(dst, overwrite = true)
                if (dst.length() > 0) n++
            }.onFailure { L.w("official-samples: no se guardó ${f.name}: ${it.message}") }
        }
        if (n > 0) runCatching { File(d, "origin.txt").writeText(origin) }
        L.i("official-samples voz=$voice guardados=$n origen=$origin")
        return n
    }

    /** Audio dentro de un ZIP descargado = samples originales de esa voz. */
    fun extractFromZip(zip: File, into: File): List<File> {
        if (!zip.name.endsWith(".zip", true) || !zip.isFile) return emptyList()
        val out = ArrayList<File>()
        runCatching {
            ZipFile(zip).use { z ->
                val entries = z.entries().toList()
                    .filter { !it.isDirectory && isAudioPath(it.name) && it.size in 1..50_000_000 }
                    .take(40)
                into.mkdirs()
                for (e in entries) {
                    val name = e.name.substringAfterLast('/')
                        .replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    if (name.isBlank()) continue
                    val dst = File(into, name)
                    z.getInputStream(e).use { ins ->
                        dst.outputStream().use { ins.copyTo(it, 1 shl 16) }
                    }
                    if (dst.length() > 0) out += dst
                }
            }
        }.onFailure { L.w("official-samples: ZIP ${zip.name} sin samples legibles: ${it.message}") }
        return out
    }

    /**
     * Descarga los samples originales de [remote] y los guarda para la voz
     * instalada [installedVoice]. Progreso real por bytes cuando la fuente
     * publica tamaño; si no, bytes bajados. Devuelve cuántos quedaron
     * (0 = la fuente no expone samples). Bloqueante: llamar desde IO.
     */
    fun downloadFor(
        ctx: Context,
        remote: RemoteVoice,
        installedVoice: String,
        onProgress: (doneBytes: Long, totalBytes: Long?) -> Unit = { _, _ -> },
    ): Int {
        saveSource(ctx, installedVoice, remote)
        val sampleFiles = VoiceDownloadNet.resolveSampleFiles(remote)
        if (sampleFiles.isEmpty()) return 0
        val tmp = File(ctx.cacheDir, "official-samples-tmp").apply { mkdirs() }
        val downloaded = VoiceDownloadNet.download(sampleFiles, tmp, onProgress)
        val origin = listOf(remote.sourceLabel, remote.pageUrl ?: remote.directUrl ?: "")
            .filter { it.isNotBlank() }.joinToString(" · ")
        val n = save(ctx, installedVoice, downloaded, origin)
        downloaded.forEach { runCatching { it.delete() } }
        return n
    }

    /** Nombre comparable para vincular voz instalada ↔ ficha (sin símbolos). */
    fun normalizeName(name: String): String =
        name.lowercase().filter { it.isLetterOrDigit() }

    private fun nameTokens(name: String): List<String> =
        name.replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), " ")
            .lowercase().split(Regex("[^a-z0-9áéíóúñ]+"))
            .filter { it.isNotBlank() && it !in setOf("rvc", "model", "modelo", "voice", "voz", "zip") }

    /**
     * Coincidencia instalada ↔ ficha (No. 40): TojiFushiguroLatino debe
     * casar con «Toji Fushiguro Latino», «Toji Fushiguro (Latino) RVC» o
     * títulos con sufijos, sin casar con un «Toji» suelto ni otra voz.
     * 100 exacto normalizado; >=70 se considera la misma voz.
     */
    fun nameScore(installed: String, candidate: String): Int {
        val a = normalizeName(installed); val b = normalizeName(candidate)
        if (a.isBlank() || b.isBlank()) return 0
        if (a == b) return 100
        val (short, long) = if (a.length <= b.length) a to b else b to a
        if (short.length >= 8 && long.contains(short) &&
            short.length.toDouble() / long.length >= 0.45) return 92
        val ta = nameTokens(installed).toSet(); val tb = nameTokens(candidate).toSet()
        if (ta.isNotEmpty() && tb.isNotEmpty()) {
            if ((ta.size >= 2 && ta.all { it in tb }) || (tb.size >= 2 && tb.all { it in ta })) return 88
            val inter = ta.intersect(tb).size
            val jaccard = inter.toDouble() / ta.union(tb).size
            if (inter >= 2 && jaccard >= 0.6) return 70 + (jaccard * 15).toInt()
        }
        val prefix = a.commonPrefixWith(b).length
        if (prefix >= 10 && prefix.toDouble() / maxOf(a.length, b.length) >= 0.7) return 75
        return 0
    }

    fun matchesName(installed: String, candidate: String): Boolean =
        nameScore(installed, candidate) >= 70

    /**
     * Asigna cada sample original a su botón de tono (No. 40): en
     * voice-models `samples/` = masculina y `samples2/` = femenina, el
     * tono va en el sufijo `.p-16`/`.p4` (sin sufijo = 0). Cantados solo
     * si el nombre lo dice; si no, hablados. Sin tono legible se asigna
     * en orden a los tonos libres de su grupo. Nunca se inventa un
     * original: los huecos quedan para el generado local etiquetado.
     */
    fun assignToKeys(files: List<File>): Map<VoiceSamples.SampleKey, File> {
        val out = LinkedHashMap<VoiceSamples.SampleKey, File>()
        val sinTono = ArrayList<Pair<VoiceSamples.Kind, VoiceSamples.Sex>>()
        val pendientes = ArrayList<File>()
        for (f in files) {
            val n = f.name.lowercase()
            val sex = if ("samples2" in n || "sample2" in n || "female" in n ||
                "femenin" in n || "woman" in n) VoiceSamples.Sex.FEMALE
                else VoiceSamples.Sex.MALE
            val kind = if ("sing" in n || "cant" in n) VoiceSamples.Kind.SINGING
                else VoiceSamples.Kind.SPEAKING
            val pitch = Regex("\\.p([+-]?\\d+)(?=\\.|_)").find(n)?.groupValues?.get(1)?.toIntOrNull()
                ?: Regex("pitch[_-]?([+-]?\\d+)").find(n)?.groupValues?.get(1)?.toIntOrNull()
                ?: Regex("_([+-]\\d+)\\.[a-z0-9]+$").find(n)?.groupValues?.get(1)?.toIntOrNull()
                ?: if (Regex("\\.p\\d").containsMatchIn(n)) null else 0
            if (pitch != null && pitch in VoiceSamples.PITCHES) {
                out.putIfAbsent(VoiceSamples.SampleKey(kind, sex, pitch), f)
            } else { sinTono += kind to sex; pendientes += f }
        }
        pendientes.forEachIndexed { i, f ->
            val (kind, sex) = sinTono[i]
            val libre = VoiceSamples.PITCHES.firstOrNull {
                VoiceSamples.SampleKey(kind, sex, it) !in out
            }
            if (libre != null) out[VoiceSamples.SampleKey(kind, sex, libre)] = f
        }
        return out
    }
}
