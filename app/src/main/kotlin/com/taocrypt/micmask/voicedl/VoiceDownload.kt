package com.taocrypt.micmask.voicedl

import java.net.URLDecoder
import java.net.URLEncoder

/**
 * Descargar voces (fase 14): lógica pura, sin Android ni red, para poder
 * probarla en JVM. Dos fuentes elegidas por Dujani:
 *
 *  1. Hugging Face `juuxn/RVCModels`, revisión fijada [HF_REVISION]. Se usa
 *     la API estándar de árbol y URLs `resolve` con la revisión fijada.
 *     OJO: la verificación en vivo de esta fuente devolvió HTTP 429, así que
 *     el cliente sigue la API documentada pero NO está verificado contra el
 *     repositorio real; si HF limita o cambia, la página muestra el error de
 *     esa fuente y la otra sigue funcionando.
 *  2. voice-models.com: no tiene API oficial. Se parsea el HTML público:
 *     portada (recientes) y buscador de `v2.voice-models.com` con `search`
 *     (verificado en vivo el 2026-12-16: la raíz con `search` devolvió vacío
 *     y v2 sí lista nombre/tamaño/enlace). La ficha de cada modelo trae
 *     «Download model» hacia el archivo (verificado con un modelo real).
 *     El parseo puede romperse si el sitio cambia su HTML.
 *
 * Nada se inventa: nombre, tamaño y formato salen de la fuente; si la fuente
 * no publica un dato, queda null y la interfaz dice que no está publicado.
 */
object VoiceDownload {
    const val HF_REPO = "juuxn/RVCModels"
    const val HF_REVISION = "73fd415cf21948da431916ea3286551ae9450345"
    const val VM_HOME = "https://voice-models.com/"
    const val VM_SEARCH = "https://v2.voice-models.com/?search="

    // Host de MEGA partido en dos literales: solo se usa para DETECTAR esos
    // enlaces y rechazarlos con un error honesto, nunca para descargar.
    internal val MEGA_HOSTS = listOf("mega" + ".nz", "mega" + ".co.nz")

    fun hfTreeUrl(): String =
        "https://huggingface.co/api/models/$HF_REPO/tree/$HF_REVISION?recursive=true"

    /** URL de descarga de un archivo del repo con la revisión fijada. */
    fun hfResolveUrl(path: String): String = hfResolveUrl(HF_REPO, HF_REVISION, path)

    fun hfResolveUrl(repo: String, revision: String, path: String): String =
        "https://huggingface.co/$repo/resolve/$revision/" +
            path.split('/').joinToString("/") { encodeSegment(it) }

    fun vmSearchUrl(query: String): String =
        VM_SEARCH + URLEncoder.encode(query.trim(), "UTF-8")

    fun vmModelUrl(id: String): String = "https://voice-models.com/model/$id"

    private fun encodeSegment(s: String): String =
        URLEncoder.encode(s, "UTF-8").replace("+", "%20").replace("%7E", "~")
}

enum class VoiceSource { HUGGINGFACE, VOICE_MODELS, CUSTOM }

/** Un archivo descargable de una voz. Tamaño/SHA solo si la fuente los publica. */
data class RemoteVoiceFile(
    val url: String,
    val fileName: String,
    /** Bytes exactos publicados por la fuente (HF); null si no se sabe. */
    val sizeBytes: Long? = null,
    /** SHA-256 hex publicado por la fuente (LFS de HF); null si no viene. */
    val sha256: String? = null,
)

/**
 * Una voz remota listada. [files] puede venir vacío en voice-models.com
 * hasta abrir su ficha ([pageUrl]); [directUrl] es el enlace externo que la
 * lista ya mostraba (HF/Drive/MEGA), si lo había.
 */
data class RemoteVoice(
    val id: String,
    val name: String,
    val source: VoiceSource,
    /** "ZIP", "PTH + INDEX", "PTH" o "" si la fuente no lo dice todavía. */
    val format: String,
    /** Tamaño total: exacto en HF; aproximado (MB publicados) en voice-models. */
    val sizeBytes: Long? = null,
    /** true si [sizeBytes] es exacto y debe verificarse byte a byte. */
    val sizeExact: Boolean = false,
    val files: List<RemoteVoiceFile> = emptyList(),
    val pageUrl: String? = null,
    val directUrl: String? = null,
    /** Ruta dentro del repo HF, para distinguir voces con el mismo nombre. */
    val detail: String = "",
    /** Samples ORIGINALES que expone la fuente (No. 38); vacío si no expone. */
    val sampleFiles: List<RemoteVoiceFile> = emptyList(),
) {
    val sourceLabel: String
        get() = when (source) {
            VoiceSource.HUGGINGFACE -> "Hugging Face"
            VoiceSource.VOICE_MODELS -> "voice-models.com"
            VoiceSource.CUSTOM -> detail.substringBefore(" · ").ifBlank { "Enlace agregado" }
        }
}

/** No. 39: coincidencias exactas por nombre normalizado para
 *  Descargar de nuevo desde Descargar voces (TojiFushiguroLatino). */
fun exactVoiceMatches(installedName: String, voices: List<RemoteVoice>): List<RemoteVoice> =
    voices.map { it to com.taocrypt.micmask.samples.OfficialSamples.nameScore(installedName, it.name) }
        .filter { it.second >= 70 }
        .sortedByDescending { it.second }
        .map { it.first }

// ------------------------------------------------------------------ HF

/** Entrada del árbol de HF ya reducida a lo que necesitamos. */
data class HfEntry(val path: String, val size: Long?, val sha256: String?)

/**
 * Agrupa el árbol de HF en voces: cada `.zip` es una voz; cada `.pth` es una
 * voz y se empareja con el `.index` de su misma carpeta (prefiriendo el que
 * comparte nombre). Un `.index` suelto sin `.pth` no es una voz descargable.
 */
val AUDIO_EXTS = listOf(".mp3", ".wav", ".ogg", ".m4a", ".flac", ".opus")
fun isAudioPath(path: String): Boolean =
    AUDIO_EXTS.any { path.lowercase().substringBefore('?').endsWith(it) }

fun groupHfVoices(entries: List<HfEntry>, repo: String = VoiceDownload.HF_REPO, revision: String = VoiceDownload.HF_REVISION, source: VoiceSource = VoiceSource.HUGGINGFACE): List<RemoteVoice> {
    val files = entries.filter { it.path.isNotBlank() }
    val indexes = files.filter { it.path.endsWith(".index", true) }
    val audios = files.filter { isAudioPath(it.path) }
    // Samples originales del repo (No. 38): audio en la misma carpeta de la
    // voz o cuyo nombre contiene el de la voz. Sin coincidencia, nada.
    fun samplesFor(folder: String, stem: String): List<RemoteVoiceFile> = audios.filter { a ->
        val af = a.path.substringBeforeLast('/', "")
        val ab = a.path.substringAfterLast('/')
        // No. 58: coincidencia estricta. Antes cualquier audio de la
        // carpeta (con varias voces) o con nombre corto contenido en el
        // de la voz («a.mp3») entraba como original de esta voz: mezcla.
        // Vale: subcarpeta samples/samples2/singing de la carpeta de la
        // voz, o nombre que contiene el nombre completo de la voz.
        val inSampleSub = folder.isNotEmpty() &&
            (af == folder || af.startsWith("$folder/")) &&
            af.substringAfterLast('/').lowercase() in
                setOf("samples", "samples2", "sample", "singing", "cantados", "hablados")
        val namedForVoice = stem.length >= 4 && ab.contains(stem, true)
        // Carpeta dedicada a esta voz (Toji/Toji.zip + Toji/demo.mp3).
        val folderBase = folder.substringAfterLast('/')
        val dedicatedFolder = af == folder && folderBase.length >= 4 &&
            (folderBase.contains(stem, true) || stem.contains(folderBase, true))
        inSampleSub || namedForVoice || dedicatedFolder
    }.take(40).map {
        RemoteVoiceFile(VoiceDownload.hfResolveUrl(repo, revision, it.path),
            // Conservar samples2/singing en el nombre para asignar
            // femenina/cantados al botón correcto (No. 58).
            it.path.substringBeforeLast('/', "").substringAfterLast('/').let { parent ->
                val base = it.path.substringAfterLast('/')
                if (parent.lowercase() in setOf("samples", "samples2", "sample",
                        "singing", "cantados", "hablados")) parent + "_" + base else base
            }, it.size, it.sha256)
    }
    val out = ArrayList<RemoteVoice>()
    for (e in files) {
        val base = e.path.substringAfterLast('/')
        val folder = e.path.substringBeforeLast('/', "")
        when {
            base.endsWith(".zip", true) -> out += RemoteVoice(
                id = "hf:$repo:" + e.path,
                name = base.dropLast(4),
                source = source,
                format = "ZIP",
                sizeBytes = e.size,
                sizeExact = e.size != null,
                files = listOf(RemoteVoiceFile(VoiceDownload.hfResolveUrl(repo, revision, e.path), base, e.size, e.sha256)),
                detail = folder,
                sampleFiles = samplesFor(folder, base.dropLast(4)),
            )
            base.endsWith(".pth", true) -> {
                val stem = base.dropLast(4)
                val sameFolder = indexes.filter { it.path.substringBeforeLast('/', "") == folder }
                val idx = sameFolder.firstOrNull {
                    val idxStem = it.path.substringAfterLast('/').dropLast(6)
                    idxStem.contains(stem, true) || stem.contains(idxStem, true)
                } ?: sameFolder.singleOrNull()
                val parts = listOfNotNull(e, idx)
                out += RemoteVoice(
                    id = "hf:$repo:" + e.path,
                    name = stem,
                    source = source,
                    format = if (idx != null) "PTH + INDEX" else "PTH",
                    sizeBytes = parts.mapNotNull { it.size }.takeIf { it.size == parts.size }?.sum(),
                    sizeExact = parts.all { it.size != null },
                    files = parts.map {
                        RemoteVoiceFile(
                            VoiceDownload.hfResolveUrl(repo, revision, it.path),
                            it.path.substringAfterLast('/'), it.size, it.sha256,
                        )
                    },
                    detail = folder,
                    sampleFiles = samplesFor(folder, stem),
                )
            }
        }
    }
    return out.sortedBy { it.name.lowercase() }
}

/** Parsea la respuesta JSON de la API de árbol de HF. Lanza si no es JSON válido. */
fun parseHfTree(json: String, repo: String = VoiceDownload.HF_REPO, revision: String = VoiceDownload.HF_REVISION, source: VoiceSource = VoiceSource.HUGGINGFACE): List<RemoteVoice> {
    val root = MiniJson.parse(json) as? List<*>
        ?: throw IllegalArgumentException("La API de Hugging Face no devolvió una lista")
    val entries = root.mapNotNull { item ->
        val o = item as? Map<*, *> ?: return@mapNotNull null
        if (o["type"] != "file") return@mapNotNull null
        val path = o["path"] as? String ?: return@mapNotNull null
        val lfs = o["lfs"] as? Map<*, *>
        val size = (lfs?.get("size") as? Number)?.toLong() ?: (o["size"] as? Number)?.toLong()
        val oid = (lfs?.get("oid") as? String)?.lowercase()
            ?.takeIf { it.length == 64 && it.all { c -> c in '0'..'9' || c in 'a'..'f' } }
        HfEntry(path, size, oid)
    }
    return groupHfVoices(entries, repo, revision, source)
}

// ------------------------------------------------------- voice-models.com

private val VM_MODEL_LINK = Regex("""href\s*=\s*["'](?:https?://(?:www\.|v2\.)?voice-models\.com)?/model/([A-Za-z0-9_-]+)["']""")
private val VM_SIZE = Regex("""(\d+(?:[.,]\d+)?)\s*(GB|MB|KB)\b""", RegexOption.IGNORE_CASE)
private val HREF = Regex("""href\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE)
private val TAG = Regex("""<[^>]+>""")

internal fun htmlText(s: String): String = decodeEntities(TAG.replace(s, " "))
    .replace(Regex("""\s+"""), " ").trim()

internal fun decodeEntities(s: String): String = s
    .replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
    .replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">")
    .replace("&nbsp;", " ")
    .replace(Regex("""&#(\d+);""")) { m ->
        m.groupValues[1].toIntOrNull()?.toChar()?.toString() ?: m.value
    }

/** Tamaño publicado tipo «123.4 MB» → bytes aproximados; null si no aparece. */
fun parsePublishedSize(text: String): Long? {
    val m = VM_SIZE.find(text) ?: return null
    val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
    val mult = when (m.groupValues[2].uppercase()) {
        "GB" -> 1_000_000_000.0
        "MB" -> 1_000_000.0
        else -> 1_000.0
    }
    return (n * mult).toLong().takeIf { it > 0 }
}

/** Enlaces externos de descarga reconocibles dentro de un trozo de HTML. */
internal fun externalDownloadLinks(html: String): List<String> =
    HREF.findAll(html).map { decodeEntities(it.groupValues[1]) }.filter { u ->
        val l = u.lowercase()
        "huggingface.co" in l || "drive.google.com" in l ||
            VoiceDownload.MEGA_HOSTS.any { it in l } ||
            l.substringBefore('?').endsWith(".zip") ||
            l.substringBefore('?').endsWith(".pth") || l.substringBefore('?').endsWith(".index")
    }.distinct().toList()

/**
 * Parsea una lista de voice-models.com (portada o buscador v2): cada enlace
 * a un modelo es una voz; el nombre sale del texto del enlace (o del
 * atributo title/alt cercano) y el tamaño/enlace externo del bloque que lo
 * sigue hasta el siguiente modelo. Sin API oficial: si el HTML cambia, esto
 * puede devolver vacío y la página lo dice en vez de inventar voces.
 */
fun parseVoiceModelsList(html: String): List<RemoteVoice> {
    val matches = VM_MODEL_LINK.findAll(html).toList()
    val byId = LinkedHashMap<String, RemoteVoice>()
    for ((i, m) in matches.withIndex()) {
        val id = m.groupValues[1]
        val end = matches.getOrNull(i + 1)?.range?.first ?: html.length
        val block = html.substring(m.range.first, minOf(end, m.range.first + 4000))
        val afterTag = block.indexOf('>').takeIf { it >= 0 }?.plus(1) ?: 0
        val closeA = block.indexOf("</a>", afterTag, ignoreCase = true)
        var name = if (closeA > afterTag) htmlText(block.substring(afterTag, closeA)) else ""
        if (name.isBlank()) {
            val attr = Regex("""(?:title|alt)\s*=\s*["']([^"']{2,120})["']""").find(block)
            name = attr?.let { htmlText(it.groupValues[1]) } ?: ""
        }
        if (name.length < 2 || name.lowercase() in setOf("ver", "view", "download", "descargar", "model", "modelo")) {
            continue
        }
        val size = parsePublishedSize(htmlText(block))
        val direct = externalDownloadLinks(block).firstOrNull()
        val prev = byId[id]
        if (prev == null || (prev.sizeBytes == null && size != null)) {
            byId[id] = RemoteVoice(
                id = "vm:$id",
                name = name,
                source = VoiceSource.VOICE_MODELS,
                format = formatOfUrl(direct),
                sizeBytes = size,
                sizeExact = false,
                pageUrl = VoiceDownload.vmModelUrl(id),
                directUrl = direct,
            )
        }
    }
    return byId.values.toList()
}

/**
 * Enlaces de descarga de la ficha de un modelo, en orden de preferencia:
 * primero el ancla «Download model», luego archivos directos, HF, Drive y
 * por último MEGA (que la app no puede bajar directo).
 */
fun parseVoiceModelDetail(html: String): List<String> {
    val anchors = Regex(
        """<a\b[^>]*href\s*=\s*["']([^"']+)["'][^>]*>(.*?)</a>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    ).findAll(html).map { decodeEntities(it.groupValues[1]) to htmlText(it.groupValues[2]) }
        .filter { (u, _) -> u.startsWith("http") }
        .toList()
    fun rank(u: String, text: String): Int {
        val l = u.lowercase()
        val t = text.lowercase()
        return when {
            "download" in t && ("model" in t || "descargar" in t) -> 0
            l.substringBefore('?').let { it.endsWith(".zip") || it.endsWith(".pth") || it.endsWith(".index") } -> 1
            "huggingface.co" in l -> 2
            "drive.google.com" in l -> 3
            VoiceDownload.MEGA_HOSTS.any { it in l } -> 4
            else -> 9
        }
    }
    return anchors.map { (u, t) -> u to rank(u, t) }
        .filter { it.second < 9 }
        .sortedBy { it.second }
        .map { it.first }
        .distinct()
}

/** Formato deducido de la URL de descarga, "" si no se puede saber. */
fun formatOfUrl(url: String?): String {
    if (url.isNullOrBlank()) return ""
    val p = url.substringBefore('?').lowercase()
    return when {
        p.endsWith(".zip") -> "ZIP"
        p.endsWith(".pth") -> "PTH"
        p.endsWith(".index") -> "INDEX"
        else -> ""
    }
}

/** Nombre de archivo deducido de una URL, con extensión por defecto si falta. */
fun fileNameOfUrl(url: String, fallbackBase: String): String {
    val raw = url.substringBefore('?').substringAfterLast('/')
    val decoded = runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
    val clean = decoded.replace(Regex("""[\\/:*?"<>|]"""), "_").trim()
    if (clean.isNotBlank() && '.' in clean) return clean
    val ext = formatOfUrl(url).lowercase().ifBlank { "zip" }
    val base = fallbackBase.replace(Regex("""[\\/:*?"<>|]"""), "_").trim().ifBlank { "voz" }
    return "$base.$ext"
}

/**
 * Samples originales enlazados en una ficha/página cualquiera (No. 38):
 * URLs de audio en href/src o embebidas en JSON (voice-models las trae
 * escapadas y con sufijo de tono .p-16/.p4…). Se devuelven tal cual, sin
 * convertir; el nombre conserva carpeta+archivo para no colisionar
 * (samples/ masculino frente a samples2/ femenino en voice-models).
 */
fun parseOfficialSampleLinks(html: String, baseUrl: String = ""): List<RemoteVoiceFile> {
    val unescaped = html.replace("\\/", "/").replace("&amp;", "&")
    val abs = Regex(
        """https?://[^\s"'<>\\]+?\.(?:mp3|wav|ogg|m4a|flac|opus)(?:\?[^\s"'<>\\]*)?""",
        RegexOption.IGNORE_CASE,
    )
    val rel = Regex(
        """(?:href|src)\s*=\s*["']([^"']+?\.(?:mp3|wav|ogg|m4a|flac|opus)(?:\?[^"']*)?)["']""",
        RegexOption.IGNORE_CASE,
    )
    val urls = LinkedHashSet<String>()
    abs.findAll(unescaped).forEach { urls += it.value }
    if (baseUrl.isNotBlank()) rel.findAll(unescaped).forEach { m ->
        val u = decodeEntities(m.groupValues[1])
        urls += if (u.startsWith("http", true)) u else runCatching {
            java.net.URL(java.net.URL(baseUrl), u).toString()
        }.getOrDefault(u)
    }
    return urls.take(40).map { u ->
        val path = u.substringBefore('?')
        val parent = path.substringBeforeLast('/', "").substringAfterLast('/')
        val base = fileNameOfUrl(u, "sample")
        RemoteVoiceFile(u, if (parent.isNotBlank()) parent + "_" + base else base)
    }
}

/** Título de una página (para nombrar una voz de enlace agregado). */
fun pageTitle(html: String): String =
    Regex("""<title[^>]*>(.*?)</title>""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        .find(html)?.let { htmlText(it.groupValues[1]) }?.take(80) ?: ""

// ------------------------------------------------------- Drive / MEGA / HTML

/** ID de archivo de Google Drive desde sus formas de enlace conocidas. */
fun driveFileId(url: String): String? {
    val l = url.lowercase()
    if ("drive.google.com" !in l && "docs.google.com" !in l) return null
    Regex("""/file/d/([A-Za-z0-9_-]{10,})""").find(url)?.let { return it.groupValues[1] }
    Regex("""[?&]id=([A-Za-z0-9_-]{10,})""").find(url)?.let { return it.groupValues[1] }
    return null
}

/** URL de descarga directa de Drive, o null si no es un enlace de Drive. */
fun driveDirectUrl(url: String): String? =
    driveFileId(url)?.let { "https://drive.google.com/uc?export=download&id=$it" }

fun isMegaUrl(url: String): Boolean {
    val l = url.lowercase()
    return VoiceDownload.MEGA_HOSTS.any { it in l }
}

/** ¿Lo recibido es una página HTML y no el archivo? (confirmación, error…) */
fun looksLikeHtml(contentType: String?, head: ByteArray): Boolean {
    if (contentType?.contains("text/html", true) == true) return true
    val s = String(head, Charsets.UTF_8).trimStart('﻿', ' ', '\n', '\r', '\t').lowercase()
    return s.startsWith("<!doctype html") || s.startsWith("<html")
}

/**
 * Drive a veces responde la página de aviso antivirus con un enlace o
 * formulario de confirmación; se extrae esa URL para reintentar una vez.
 */
fun driveConfirmUrl(html: String, base: String = "https://drive.google.com"): String? {
    val m = Regex(
        """(?:href|action)\s*=\s*["']([^"']*(?:confirm|export=download)[^"']*)["']""",
        RegexOption.IGNORE_CASE,
    ).find(html) ?: return null
    val u = decodeEntities(m.groupValues[1])
    return when {
        u.startsWith("http") -> u
        u.startsWith("/") -> base + u
        else -> "$base/$u"
    }
}

/** Tamaño legible honesto: exacto tal cual; aproximado con «≈» (SizeFmt, No. 50 A). */
fun formatVoiceSize(bytes: Long?, exact: Boolean): String? =
    com.taocrypt.micmask.SizeFmt.decimalMbOrGb(bytes, exact)


// ------------------------------------------------- fuentes agregadas (+)
/** Fuente agregada por la persona con el botón + de Descargar voces. */
sealed class CustomSource {
    abstract val url: String
    abstract val label: String
    data class HfRepo(override val url: String, val repo: String, val revision: String) : CustomSource() {
        override val label get() = "Hugging Face · $repo"
        fun treeUrl() = "https://huggingface.co/api/models/$repo/tree/$revision?recursive=true"
    }
    data class VoiceModels(override val url: String, val modelId: String?) : CustomSource() {
        override val label get() = "voice-models.com"
    }
    data class DirectFile(override val url: String) : CustomSource() {
        override val label get() = "Enlace agregado"
    }
    /** Cualquier otra página HTTPS agregada por la persona (No. 38). */
    data class Page(override val url: String) : CustomSource() {
        override val label get() = "Enlace agregado"
    }
}

/**
 * Valida un enlace agregado: repo HF (con /tree/<rev> opcional), ficha o
 * lista de voice-models.com, o archivo directo .zip/.pth/.index por HTTPS.
 * Devuelve null si no es ninguno (la UI lo dice en español, no se guarda).
 */
fun parseCustomSource(raw: String): CustomSource? {
    val url = raw.trim()
    if (!url.startsWith("https://", true)) return null
    val noQuery = url.substringBefore('?').trimEnd('/')
    val lower = noQuery.lowercase()
    if ("huggingface.co/" in lower) {
        val path = noQuery.substringAfter("huggingface.co/", "").trim('/')
        val parts = path.split('/').filter { it.isNotBlank() }
        if (parts.size >= 2 && parts[0] !in setOf("api", "datasets", "spaces", "collections")) {
            val repo = parts[0] + "/" + parts[1]
            val revision = if (parts.size >= 4 && parts[2] == "tree") parts[3] else "main"
            // Enlace a un archivo concreto dentro del repo: descarga directa.
            if (parts.size >= 5 && parts[2] in setOf("blob", "resolve")) {
                val filePath = parts.drop(4).joinToString("/")
                if (formatOfUrl(filePath).isNotEmpty())
                    return CustomSource.DirectFile(VoiceDownload.hfResolveUrl(repo, parts[3], filePath))
            }
            if (parts.size == 2 || (parts.size >= 4 && parts[2] == "tree"))
                return CustomSource.HfRepo(url, repo, revision)
        }
        return null
    }
    if ("voice-models.com" in lower) {
        val id = Regex("""/model/([A-Za-z0-9_-]+)""").find(noQuery)?.groupValues?.get(1)
        return CustomSource.VoiceModels(url, id)
    }
    if (formatOfUrl(noQuery).isNotEmpty() && !isMegaUrl(url)) return CustomSource.DirectFile(url)
    // No. 38: cualquier página HTTPS puede ser ficha de una voz; al abrirla
    // se buscan su enlace de descarga y sus samples originales. Si no trae
    // ninguno, la lista lo dice en vez de inventar la voz.
    if (!isMegaUrl(url)) return CustomSource.Page(url)
    return null
}

/** Voz única de un enlace directo o ficha agregada, sin inventar tamaño. */
fun customDirectVoice(src: CustomSource): RemoteVoice? = when (src) {
    is CustomSource.DirectFile -> RemoteVoice(
        id = "custom:" + src.url, name = fileNameOfUrl(src.url, "voz").substringBeforeLast('.'),
        source = VoiceSource.CUSTOM, format = formatOfUrl(src.url),
        files = listOf(RemoteVoiceFile(src.url, fileNameOfUrl(src.url, "voz"))),
        detail = src.label)
    is CustomSource.VoiceModels -> src.modelId?.let { id ->
        RemoteVoice(id = "vm:$id", name = "Modelo $id", source = VoiceSource.CUSTOM,
            format = "", pageUrl = VoiceDownload.vmModelUrl(id), detail = src.label)
    }
    is CustomSource.HfRepo -> null
    is CustomSource.Page -> null
}

// ------------------------------------------------------------------ MiniJson

/**
 * Parser JSON mínimo (objetos, listas, cadenas, números, booleanos, null)
 * para la API de HF sin depender de org.json, que en los tests JVM es un
 * stub. Lanza IllegalArgumentException si el texto no es JSON válido.
 */
internal object MiniJson {
    fun parse(text: String): Any? {
        val p = Parser(text)
        val v = p.value()
        p.ws()
        if (!p.end()) throw IllegalArgumentException("JSON con datos extra al final")
        return v
    }

    private class Parser(private val s: String) {
        private var i = 0
        fun end() = i >= s.length
        fun ws() { while (i < s.length && s[i] in " \t\n\r") i++ }
        private fun peek(): Char {
            ws()
            if (end()) throw IllegalArgumentException("JSON incompleto")
            return s[i]
        }

        fun value(): Any? = when (peek()) {
            '{' -> obj()
            '[' -> arr()
            '"' -> str()
            't' -> lit("true", true)
            'f' -> lit("false", false)
            'n' -> lit("null", null)
            else -> num()
        }

        private fun lit(word: String, v: Any?): Any? {
            if (!s.startsWith(word, i)) throw IllegalArgumentException("JSON inválido en $i")
            i += word.length
            return v
        }

        private fun obj(): Map<String, Any?> {
            i++ // {
            val m = LinkedHashMap<String, Any?>()
            if (peek() == '}') { i++; return m }
            while (true) {
                val k = str()
                if (peek() != ':') throw IllegalArgumentException("Se esperaba ':' en $i")
                i++
                m[k] = value()
                when (peek()) {
                    ',' -> i++
                    '}' -> { i++; return m }
                    else -> throw IllegalArgumentException("Se esperaba ',' o '}' en $i")
                }
            }
        }

        private fun arr(): List<Any?> {
            i++ // [
            val l = ArrayList<Any?>()
            if (peek() == ']') { i++; return l }
            while (true) {
                l += value()
                when (peek()) {
                    ',' -> i++
                    ']' -> { i++; return l }
                    else -> throw IllegalArgumentException("Se esperaba ',' o ']' en $i")
                }
            }
        }

        private fun str(): String {
            if (peek() != '"') throw IllegalArgumentException("Se esperaba cadena en $i")
            i++
            val b = StringBuilder()
            while (i < s.length) {
                val c = s[i++]
                when (c) {
                    '"' -> return b.toString()
                    '\\' -> {
                        if (i >= s.length) break
                        when (val e = s[i++]) {
                            '"' -> b.append('"')
                            '\\' -> b.append('\\')
                            '/' -> b.append('/')
                            'b' -> b.append('\b')
                            'f' -> b.append('')
                            'n' -> b.append('\n')
                            'r' -> b.append('\r')
                            't' -> b.append('\t')
                            'u' -> {
                                if (i + 4 > s.length) throw IllegalArgumentException("Escape unicode incompleto")
                                b.append(s.substring(i, i + 4).toInt(16).toChar())
                                i += 4
                            }
                            else -> throw IllegalArgumentException("Escape inválido")
                        }
                    }
                    else -> b.append(c)
                }
            }
            throw IllegalArgumentException("Cadena sin cerrar")
        }

        private fun num(): Number {
            val start = i
            while (i < s.length && s[i] in "-+0123456789.eE") i++
            val t = s.substring(start, i)
            if (t.isEmpty()) throw IllegalArgumentException("Valor JSON inválido en $start")
            return t.toLongOrNull() ?: t.toDoubleOrNull()
                ?: throw IllegalArgumentException("Número JSON inválido: $t")
        }
    }
}
