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

    /**
     * No. 58: carpeta por voz EXACTA. Antes era solo el nombre saneado y
     * dos voces que saneaban igual (espacios/acentos/símbolos) compartían
     * samples originales y caché: al elegir otra voz sonaban los de la
     * anterior o dejaban de funcionar. Ahora el nombre lleva huella del
     * id exacto; la carpeta antigua solo se lee si la nueva está vacía
     * (migración) y se borra con la voz.
     */
    fun voiceDirName(voice: String): String =
        VoiceSamples.sanitizeVoice(voice) + "__" + sha256Hex(voice).take(10)

    fun sha256Hex(text: String): String =
        java.security.MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    fun dir(ctx: Context, voice: String): File =
        File(File(ctx.filesDir, "official-samples"), voiceDirName(voice))

    private fun legacyDir(ctx: Context, voice: String): File =
        File(File(ctx.filesDir, "official-samples"), VoiceSamples.sanitizeVoice(voice))

    private fun audioIn(d: File): List<File> =
        d.listFiles()?.filter {
            it.isFile && it.length() > 0 && isAudioPath(it.name) &&
                !it.name.endsWith(".part", true) && !it.name.endsWith(".tmp", true)
        }?.sortedBy { it.name.lowercase() } ?: emptyList()

    /** Samples originales guardados de ESTA voz, en orden de nombre. */
    fun list(ctx: Context, voice: String): List<File> =
        audioIn(dir(ctx, voice)).ifEmpty { audioIn(legacyDir(ctx, voice)) }

    /** Origen declarado (fuente · ficha), o null si no hay samples. */
    fun origin(ctx: Context, voice: String): String? =
        listOf(dir(ctx, voice), legacyDir(ctx, voice)).firstNotNullOfOrNull { d ->
            File(d, "origin.txt").takeIf { it.isFile }
                ?.readText()?.trim()?.ifBlank { null }
        }

    /** Cobertura real por tipo: cuántos botones tienen original hablado/cantado. */
    fun coverage(files: List<File>): Pair<Int, Int> {
        val byKey = assignToKeys(files)
        return byKey.keys.count { it.kind == VoiceSamples.Kind.SPEAKING } to
            byKey.keys.count { it.kind == VoiceSamples.Kind.SINGING }
    }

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
        listOf(dir(ctx, voice), legacyDir(ctx, voice)).firstNotNullOfOrNull { d ->
            val f = File(d, "source.json")
            if (!f.isFile) null
            else com.taocrypt.micmask.voicedl.VoiceJobCodec.decode(f.readText())
                .firstOrNull()?.voice
        }
    }.getOrNull()

    fun deleteForVoice(ctx: Context, voice: String): Boolean {
        var ok = true
        for (d in listOf(dir(ctx, voice), legacyDir(ctx, voice)))
            if (d.exists()) ok = d.deleteRecursively() && ok
        return ok
    }

    /**
     * Guarda [files] como samples originales de [voice] declarando su
     * origen. Solo audio; se copian tal cual. Devuelve cuántos quedaron.
     */
    fun save(ctx: Context, voice: String, files: List<File>, origin: String): Int {
        val audio = files.filter {
            it.isFile && it.length() > 0 && isAudioPath(it.name) &&
                !it.name.endsWith(".part", true)
        }
        if (audio.isEmpty() || voice.isBlank()) return 0
        val d = dir(ctx, voice).apply { mkdirs() }
        // No. 58: reemplazar, nunca mezclar. Antes los originales de una
        // descarga anterior quedaban junto a los nuevos de otra ficha y
        // los botones reproducían una mezcla. Se conserva source.json.
        d.listFiles()?.filter { it.isFile && it.name != "source.json" }
            ?.forEach { runCatching { it.delete() } }
        var n = 0
        val used = HashSet<String>()
        for (f in audio) {
            var name = f.name.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            if (!used.add(name.lowercase())) {
                val stem = name.substringBeforeLast('.'); val ext = name.substringAfterLast('.', "")
                var i = 2
                while (!used.add("${stem}_$i.$ext".lowercase())) i++
                name = "${stem}_$i.$ext"
            }
            val dst = File(d, name)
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
                val usedNames = HashSet<String>()
                for (e in entries) {
                    if (e.name.contains("__MACOSX")) continue
                    // No. 58: conservar carpetas en el nombre
                    // (samples2/ = femenina, singing/ = cantados); antes
                    // se perdían y todo caía en hablado masculino, además
                    // de pisarse archivos con el mismo nombre base.
                    var name = e.name.trim('/').replace('/', '_')
                        .replace(Regex("[\\\\:*?\"<>|]"), "_")
                    if (name.isBlank()) continue
                    if (!usedNames.add(name.lowercase())) {
                        val stem = name.substringBeforeLast('.')
                        val ext = name.substringAfterLast('.', "")
                        var i = 2
                        while (!usedNames.add("${stem}_$i.$ext".lowercase())) i++
                        name = "${stem}_$i.$ext"
                    }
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
        // Temporal por voz exacta y limpio: el compartido mezclaba
        // archivos con el mismo nombre entre voces.
        val tmp = File(ctx.cacheDir, "official-samples-tmp/" + voiceDirName(installedVoice))
        tmp.deleteRecursively(); tmp.mkdirs()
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
            val kind = if ("sing" in n || "cant" in n || "song" in n ||
                "cancion" in n || "canción" in n || "melod" in n) VoiceSamples.Kind.SINGING
                else VoiceSamples.Kind.SPEAKING
            val pitch = Regex("\\.p([+-]?\\d+)(?=\\.|_)").find(n)?.groupValues?.get(1)?.toIntOrNull()
                ?: Regex("(?:^|[_-])p([+-]\\d+)(?=[_.-])").find(n)?.groupValues?.get(1)?.toIntOrNull()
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
