package com.taocrypt.micmask.voicedl

import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Red de «Descargar voces» (fase 14). Bloqueante: llamar desde IO.
 * Cada fuente falla por separado: el error de Hugging Face no tumba
 * voice-models.com ni al revés. Nada se descarga hasta que la interfaz
 * llama a [download] tras el consentimiento del usuario.
 */
object VoiceDownloadNet {

    enum class ErrorKind { MEGA, HTML_PAGE, SIZE_MISMATCH, SHA_MISMATCH, NO_LINK, HTTP, NETWORK }

    class VoiceDownloadException(
        val kind: ErrorKind,
        message: String,
        val expected: Long = -1,
        val actual: Long = -1,
    ) : IOException(message)

    data class Catalog(
        val voices: List<RemoteVoice>,
        val hfError: String? = null,
        val vmError: String? = null,
        val customErrors: List<String> = emptyList(),
    )

    // El árbol de HF se cachea 10 min: buscar no debe repetir la petición
    // (la verificación en vivo ya devolvió un 429; no hay que insistir).
    @Volatile private var hfCache: List<RemoteVoice>? = null
    @Volatile private var hfCacheMs: Long = 0

    /**
     * Catálogo combinado. Sin búsqueda: recientes de voice-models.com +
     * todo el repo HF fijado. Con búsqueda: buscador v2 de voice-models.com
     * + filtro local sobre el repo HF ya descargado.
     */
    fun fetchCatalog(query: String, forceRefresh: Boolean = false, customSources: List<String> = emptyList()): Catalog {
        var hfError: String? = null
        var vmError: String? = null
        val hf = runCatching { hfVoices(forceRefresh) }
            .onFailure { hfError = describe(it) }.getOrDefault(emptyList())
        val vm = runCatching {
            val url = if (query.isBlank()) VoiceDownload.VM_HOME else VoiceDownload.vmSearchUrl(query)
            parseVoiceModelsList(fetchText(url))
        }.onFailure { vmError = describe(it) }.getOrDefault(emptyList())
        val q = query.trim()
        val hfFiltered = if (q.isBlank()) hf else hf.filter {
            it.name.contains(q, true) || it.detail.contains(q, true)
        }
        // Con búsqueda, primero los resultados del buscador; sin búsqueda,
        // primero el repo fijado y luego los recientes.
        // Fuentes agregadas con +: cada una falla por separado y sus voces
        // se anexan a la lista (filtradas por la búsqueda si la hay).
        val customErrors = ArrayList<String>()
        val custom = ArrayList<RemoteVoice>()
        for (raw in customSources) {
            val src = parseCustomSource(raw) ?: continue
            runCatching { fetchCustom(src) }
                .onSuccess { custom += it }
                .onFailure { customErrors += src.label + ": " + describe(it) }
        }
        val customFiltered = if (q.isBlank()) custom else custom.filter {
            it.name.contains(q, true) || it.detail.contains(q, true)
        }
        val voices = (if (q.isBlank()) hfFiltered + vm else vm + hfFiltered) + customFiltered
        return Catalog(voices.distinctBy { it.id }, hfError, vmError, customErrors)
    }

    private fun fetchCustom(src: CustomSource): List<RemoteVoice> = when (src) {
        is CustomSource.HfRepo ->
            parseHfTree(fetchText(src.treeUrl()), src.repo, src.revision, VoiceSource.CUSTOM)
                .map { it.copy(detail = listOf(src.label, it.detail).filter { d -> d.isNotBlank() }.joinToString(" · ")) }
        is CustomSource.VoiceModels ->
            if (src.modelId != null) listOfNotNull(customDirectVoice(src))
            else parseVoiceModelsList(fetchText(src.url))
                .map { it.copy(source = VoiceSource.CUSTOM, detail = src.label) }
        is CustomSource.DirectFile -> listOfNotNull(customDirectVoice(src))
        is CustomSource.Page -> {
            // Página cualquiera agregada (No. 38): se lee su HTML y se busca
            // enlace de descarga + samples originales. Sin enlace usable no
            // se inventa ninguna voz: error honesto de esa fuente.
            val html = fetchText(src.url)
            val links = parseVoiceModelDetail(html)
            val usable = links.firstOrNull { !isMegaUrl(it) }
                ?: throw VoiceDownloadException(ErrorKind.NO_LINK,
                    "Esa página no trae enlace de descarga de una voz")
            val name = pageTitle(html).ifBlank { fileNameOfUrl(usable, "voz").substringBeforeLast('.') }
            listOf(RemoteVoice(
                id = "custom:" + src.url, name = name, source = VoiceSource.CUSTOM,
                format = formatOfUrl(usable), pageUrl = src.url, directUrl = usable,
                detail = src.label,
                sampleFiles = parseOfficialSampleLinks(html, src.url),
            ))
        }
    }

    private fun hfVoices(forceRefresh: Boolean): List<RemoteVoice> {
        val cached = hfCache
        if (!forceRefresh && cached != null &&
            System.currentTimeMillis() - hfCacheMs < 10 * 60 * 1000
        ) return cached
        val voices = parseHfTree(fetchText(VoiceDownload.hfTreeUrl()))
        hfCache = voices
        hfCacheMs = System.currentTimeMillis()
        return voices
    }

    private fun describe(e: Throwable): String = when (e) {
        is VoiceDownloadException -> e.message ?: e.kind.name
        is IOException -> e.message ?: "Error de red"
        else -> e.message ?: e.javaClass.simpleName
    }

    /** GET de texto siguiendo redirecciones; error HTTP honesto con su código. */
    fun fetchText(url: String): String {
        val conn = openFollowing(url)
        try {
            return conn.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
        } finally {
            conn.disconnect()
        }
    }

    private fun openFollowing(url: String, rangeFrom: Long = 0L): HttpURLConnection {
        var current = url
        repeat(8) {
            val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = 20_000
                readTimeout = 60_000
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "MicMask (Android; descargar voces)")
                setRequestProperty("Accept", "*/*")
                if (rangeFrom > 0) setRequestProperty("Range", "bytes=$rangeFrom-")
            }
            val code = try {
                conn.responseCode
            } catch (e: IOException) {
                conn.disconnect()
                throw VoiceDownloadException(ErrorKind.NETWORK, e.message ?: "Error de red")
            }
            when {
                code in 300..399 -> {
                    val loc = conn.getHeaderField("Location")
                    conn.disconnect()
                    if (loc.isNullOrBlank()) {
                        throw VoiceDownloadException(ErrorKind.HTTP, "HTTP $code sin destino")
                    }
                    current = URL(URL(current), loc).toString()
                }
                code == 200 || code == 206 -> return conn
                else -> {
                    conn.disconnect()
                    throw VoiceDownloadException(
                        ErrorKind.HTTP,
                        if (code == 429) "HTTP 429 (la fuente limita las peticiones; espera un poco y reintenta)"
                        else "HTTP $code",
                    )
                }
            }
        }
        throw VoiceDownloadException(ErrorKind.HTTP, "Demasiadas redirecciones")
    }

    /**
     * Archivos reales de una voz: los de HF ya vienen resueltos; en
     * voice-models.com se abre la ficha y se elige el primer enlace
     * descargable (directo/HF/Drive). Si solo hay MEGA, error honesto.
     */
    fun resolveFiles(voice: RemoteVoice): List<RemoteVoiceFile> {
        if (voice.files.isNotEmpty()) return voice.files
        val candidates = ArrayList<String>()
        voice.directUrl?.let { candidates += it }
        voice.pageUrl?.let { page ->
            val links = parseVoiceModelDetail(fetchText(page))
            for (l in links) if (l !in candidates) candidates += l
        }
        if (candidates.isEmpty()) {
            throw VoiceDownloadException(ErrorKind.NO_LINK, "Sin enlace de descarga en la ficha")
        }
        val usable = candidates.firstOrNull { !isMegaUrl(it) }
            ?: throw VoiceDownloadException(ErrorKind.MEGA, "Solo hay enlace de MEGA")
        val url = hfBlobToResolve(driveDirectUrl(usable) ?: usable)
        return listOf(RemoteVoiceFile(url, fileNameOfUrl(usable, voice.name)))
    }

    /**
     * Samples ORIGINALES de una voz (No. 38), de cualquier fuente: los ya
     * resueltos en el catálogo (HF) o los enlazados en su ficha/página
     * (voice-models, enlace agregado…). Vacío si la fuente no expone
     * ninguno: se declara, no se inventa.
     */
    fun resolveSampleFiles(voice: RemoteVoice): List<RemoteVoiceFile> {
        if (voice.sampleFiles.isNotEmpty()) return voice.sampleFiles
        val page = voice.pageUrl ?: return emptyList()
        return parseOfficialSampleLinks(fetchText(page), page)
    }

    /** Enlace HF de vista (blob) → enlace de descarga (resolve). */
    fun hfBlobToResolve(url: String): String =
        if ("huggingface.co" in url.lowercase()) url.replace("/blob/", "/resolve/") else url

    /**
     * Descarga los archivos a [dir] con progreso real por bytes
     * ([onProgress] recibe bytes bajados y total si se conoce). Verifica
     * tamaño exacto y SHA-256 cuando la fuente los publicó; si no coinciden,
     * borra lo bajado y lanza el error sin importar nada.
     */
    fun download(
        files: List<RemoteVoiceFile>,
        dir: File,
        onProgress: (doneBytes: Long, totalBytes: Long?) -> Unit,
    ): List<File> {
        dir.mkdirs()
        val knownTotal = files.mapNotNull { it.sizeBytes }
            .takeIf { it.size == files.size }?.sum()
        var doneBefore = 0L
        val out = ArrayList<File>()
        for (file in files) {
            val dst = File(dir, file.fileName)
            downloadOne(file, dst) { done, len ->
                // No. 40: con varios archivos y tamaños desconocidos el
                // total del archivo actual hacía saltar a 100 en cada uno
                // y parpadear; solo hay total si se conoce el conjunto o
                // es un único archivo. Si no, bytes sin % inventado.
                val total = knownTotal ?: if (files.size == 1) len else null
                onProgress(doneBefore + done, total)
            }
            doneBefore += dst.length()
            out += dst
        }
        onProgress(doneBefore, knownTotal ?: if (files.size == 1) doneBefore else null)
        return out
    }

    /**
     * Descarga reanudable (fase 16): el `.part` persiste; al reintentar se
     * pide Range desde lo ya bajado y se valida Content-Range. Si el
     * servidor ignora el Range (200) se reinicia sin concatenar. La
     * detección de página HTML/Drive solo corre al empezar de cero.
     * Reintentos de red con backoff exponencial conservando el parcial.
     */
    private fun downloadOne(
        file: RemoteVoiceFile,
        dst: File,
        onProgress: (doneBytes: Long, contentLength: Long?) -> Unit,
    ) {
        if (isMegaUrl(file.url)) {
            throw VoiceDownloadException(ErrorKind.MEGA, "Enlace de MEGA")
        }
        var url = hfBlobToResolve(driveDirectUrl(file.url) ?: file.url)
        // No. 57: tamaño conocido y fuente directa -> motor común por
        // tramos en paralelo con reanudación. Drive conserva su vía con
        // detección de página de confirmación.
        val knownSize = file.sizeBytes
        if (knownSize != null && knownSize > 0 && "drive.google.com" !in url) {
            val partFast = File(dst.parentFile, dst.name + ".part")
            if (partFast.length() > knownSize) partFast.delete()
            var attemptFast = 0
            while (true) {
                try {
                    com.taocrypt.micmask.repo.FastDownload.download(url, partFast, knownSize) { done ->
                        onProgress(done, knownSize)
                    }
                    break
                } catch (e: InterruptedException) { throw e
                } catch (e: IOException) {
                    if (attemptFast >= com.taocrypt.micmask.repo.ResumableDownload.MAX_RETRIES ||
                        !com.taocrypt.micmask.repo.ResumableDownload.retryable(e))
                        throw VoiceDownloadException(ErrorKind.NETWORK, e.message ?: "Error de red")
                    attemptFast++
                    Thread.sleep(com.taocrypt.micmask.repo.ResumableDownload.backoffMs(attemptFast))
                }
            }
            if (file.sha256 != null) {
                val gotSha = com.taocrypt.micmask.repo.ResumableDownload.sha256Hex(partFast)
                if (!gotSha.equals(file.sha256, true)) {
                    partFast.delete()
                    throw VoiceDownloadException(ErrorKind.SHA_MISMATCH, "SHA-256 no coincide")
                }
            }
            dst.delete()
            if (!partFast.renameTo(dst)) { partFast.copyTo(dst, overwrite = true); partFast.delete() }
            onProgress(knownSize, knownSize)
            return
        }
        var driveRetried = false
        val part = File(dst.parentFile, dst.name + ".part")
        if (file.sizeBytes != null && part.length() > file.sizeBytes) part.delete()
        var attempt = 0
        // Parcial ya completo: verificar y renombrar sin pedir Range imposible.
        while (!(file.sizeBytes != null && part.isFile && part.length() == file.sizeBytes)) {
            var done = if (part.isFile) part.length() else 0L
            try {
                val conn = openFollowing(url, done)
                try {
                    val code = conn.responseCode
                    if (code == 206 && !com.taocrypt.micmask.repo.ResumableDownload.contentRangeOk(
                            conn.getHeaderField("Content-Range"), done, file.sizeBytes ?: 0L))
                        throw VoiceDownloadException(ErrorKind.NETWORK,
                            "Content-Range no válido: ${conn.getHeaderField("Content-Range")} (pedido desde $done)")
                    if (code == 200 && done > 0) { part.delete(); done = 0L }
                    val remaining = conn.contentLengthLong.takeIf { it > 0 }
                    val contentLength = remaining?.let { done + it } ?: file.sizeBytes
                    val input = conn.inputStream.buffered(1 shl 16)
                    var head = ByteArray(0)
                    if (done == 0L) {
                        // Primera lectura: detectar página HTML (confirmación de
                        // Drive, error del sitio…) antes de guardar nada como voz.
                        val buf0 = ByteArray(8192)
                        var headLen = 0
                        while (headLen < buf0.size) {
                            val n = input.read(buf0, headLen, buf0.size - headLen)
                            if (n < 0) break
                            headLen += n
                            if (headLen >= 512) break
                        }
                        head = buf0.copyOf(headLen)
                        if (looksLikeHtml(conn.contentType, head)) {
                            val html = String(head, Charsets.UTF_8) +
                                String(input.readBytes(), Charsets.UTF_8)
                            val confirm = if (!driveRetried) driveConfirmUrl(html) else null
                            if (confirm != null && (driveFileId(url) != null || "drive.google.com" in url)) {
                                driveRetried = true
                                url = confirm
                                continue
                            }
                            throw VoiceDownloadException(
                                ErrorKind.HTML_PAGE,
                                "La fuente devolvió una página web en vez del archivo",
                            )
                        }
                    }
                    onProgress(done, contentLength)
                    java.io.FileOutputStream(part, done > 0).buffered(1 shl 16).use { os ->
                        if (head.isNotEmpty()) {
                            os.write(head); done += head.size
                            onProgress(done, contentLength)
                        }
                        done = com.taocrypt.micmask.repo.ResumableDownload.pump(input, os, done) {
                            onProgress(it, contentLength)
                        }
                    }
                    if (contentLength != null && done != contentLength)
                        throw java.io.EOFException("descarga cortada: $done de $contentLength")
                } finally {
                    conn.disconnect()
                }
                break
            } catch (e: InterruptedException) { throw e
            } catch (e: VoiceDownloadException) {
                if (e.kind != ErrorKind.NETWORK || attempt >= com.taocrypt.micmask.repo.ResumableDownload.MAX_RETRIES) throw e
                attempt++; Thread.sleep(com.taocrypt.micmask.repo.ResumableDownload.backoffMs(attempt))
            } catch (e: IOException) {
                if (attempt >= com.taocrypt.micmask.repo.ResumableDownload.MAX_RETRIES ||
                    !com.taocrypt.micmask.repo.ResumableDownload.retryable(e))
                    throw VoiceDownloadException(ErrorKind.NETWORK, e.message ?: "Error de red")
                attempt++; Thread.sleep(com.taocrypt.micmask.repo.ResumableDownload.backoffMs(attempt))
            }
        }
        val done = part.length()
        if (file.sizeBytes != null && done != file.sizeBytes) {
            part.delete()
            throw VoiceDownloadException(
                ErrorKind.SIZE_MISMATCH,
                "Tamaño no coincide",
                expected = file.sizeBytes, actual = done,
            )
        }
        if (file.sha256 != null) {
            val got = com.taocrypt.micmask.repo.ResumableDownload.sha256Hex(part)
            if (!got.equals(file.sha256, true)) {
                part.delete()
                throw VoiceDownloadException(ErrorKind.SHA_MISMATCH, "SHA-256 no coincide")
            }
        }
        dst.delete()
        if (!part.renameTo(dst)) {
            part.copyTo(dst, overwrite = true)
            part.delete()
        }
    }
}
