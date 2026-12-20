package com.taocrypt.micmask.voicedl

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.runBlocking

/**
 * Cola de descargas de voces (fase 24): varias voces a la vez en segundo
 * plano, sin bloquear la interfaz y sin cancelarse al retroceder de
 * pantalla. Lógica pura (sin Android) para probarla en JVM; la capa
 * Android (servicio en primer plano + prefs) vive en VoiceDownloadService.
 *
 * Reglas:
 *  - Máximo [MAX_CONCURRENT] descargas simultáneas; el resto espera en
 *    cola en el orden en que se encoló.
 *  - La descarga es bloqueante y reanudable (`.part` de
 *    [VoiceDownloadNet.download]); pausar/cancelar interrumpe el hilo.
 *  - La instalación/descompresión es SECUENCIAL, en orden de finalización
 *    de la descarga (un solo hilo instalador = mutex): nunca se mezclan
 *    dos importaciones. El instalador lo registra la interfaz
 *    ([installer]) porque necesita el ViewModel; si todavía no hay
 *    instalador (p. ej. el proceso renació por el servicio), el trabajo
 *    espera en estado INSTALLING sin perder lo descargado.
 *  - Los trabajos no terminados se persisten vía [VoiceJobStore] y se
 *    restauran con [restore] al iniciar la app o el servicio.
 */

enum class VoiceJobState { QUEUED, DOWNLOADING, PAUSED, INSTALLING, DONE, ERROR }

/** Petición de parada en curso sobre una descarga activa. */
enum class VoiceStopRequest { NONE, PAUSE, CANCEL }

data class VoiceDownloadJob(
    /** = RemoteVoice.id; encolar la misma voz dos veces no duplica. */
    val id: String,
    val voice: RemoteVoice,
    val state: VoiceJobState,
    val doneBytes: Long = 0L,
    val totalBytes: Long? = null,
    /** true mientras espera su turno de instalación (aún no instalando). */
    val installQueued: Boolean = false,
    val stopRequest: VoiceStopRequest = VoiceStopRequest.NONE,
    /** Tipo de error de la fuente (MEGA/HTML/tamaño/SHA…); null si no aplica. */
    val errorKind: VoiceDownloadNet.ErrorKind? = null,
    val errorMessage: String? = null,
    val errorExpected: Long = -1L,
    val errorActual: Long = -1L,
    /** true si el error fue al instalar, no al descargar. */
    val errorInstalling: Boolean = false,
    /** Orden de encolado (estable entre restauraciones). */
    val seq: Long = 0L,
    /** Mayor % mostrado: la barra nunca retrocede ni parpadea (No. 40). */
    val peakPercent: Int = 0,
) {
    val percent: Int?
        get() {
            val raw = totalBytes?.takeIf { it > 0 }
                ?.let { ((doneBytes * 100) / it).toInt().coerceIn(0, 100) }
                ?: return peakPercent.takeIf { it > 0 }
            // 100 solo al terminar de verdad; descargando/instalando, 99.
            val capped = if (state == VoiceJobState.DONE) raw else minOf(raw, 99)
            return maxOf(capped, minOf(peakPercent, if (state == VoiceJobState.DONE) 100 else 99))
        }
    val pageUrl: String? get() = voice.pageUrl ?: voice.directUrl
    val unfinished: Boolean
        get() = state != VoiceJobState.DONE && state != VoiceJobState.ERROR
}

/** Persistencia de trabajos no terminados (prefs en Android, memoria en tests). */
interface VoiceJobStore {
    fun load(): String?
    fun save(text: String)
}

/** Trabajo tal como se persiste: voz completa + archivos ya resueltos. */
data class PersistedVoiceJob(
    val voice: RemoteVoice,
    val resolvedFiles: List<RemoteVoiceFile>? = null,
    val state: VoiceJobState = VoiceJobState.QUEUED,
    val doneBytes: Long = 0L,
    val totalBytes: Long? = null,
    val seq: Long = 0L,
)

typealias VoiceResolveFn = (RemoteVoice) -> List<RemoteVoiceFile>
typealias VoiceDownloadFn = (List<RemoteVoiceFile>, File, (Long, Long?) -> Unit) -> List<File>

class VoiceDownloadQueue(
    /** Carpeta base; cada voz baja a baseDir/<id saneado>, como antes. */
    private val baseDir: File,
    private val store: VoiceJobStore? = null,
    private val maxConcurrent: Int = MAX_CONCURRENT,
    private val resolve: VoiceResolveFn = VoiceDownloadNet::resolveFiles,
    private val download: VoiceDownloadFn = { files, dir, progress ->
        VoiceDownloadNet.download(files, dir, progress)
    },
) {
    companion object {
        const val MAX_CONCURRENT = 3
        fun dirNameFor(voiceId: String): String =
            voiceId.replace(Regex("[^A-Za-z0-9_-]"), "_")
    }

    private class Entry(
        var job: VoiceDownloadJob,
        var resolved: List<RemoteVoiceFile>? = null,
    ) {
        var thread: Thread? = null
        var downloadedFiles: List<File> = emptyList()
        /** Samples originales descargados de la fuente (No. 38). */
        var sampleFiles: List<File> = emptyList()
        var installStarted: Boolean = false
    }

    private val lock = Any()
    private val entries = LinkedHashMap<String, Entry>()
    private val installQueue = ArrayDeque<Entry>()
    private var installThread: Thread? = null
    private var nextSeq = 1L
    private var restored = false
    private var lastPersistMs = 0L

    private val _jobs = MutableStateFlow<List<VoiceDownloadJob>>(emptyList())
    val jobs: StateFlow<List<VoiceDownloadJob>> = _jobs.asStateFlow()

    /**
     * Instalador registrado por la interfaz (usa el ViewModel:
     * importModelFiles esperando a que `importing` termine). Se ejecuta
     * en el hilo instalador único, un trabajo cada vez. Si es null, los
     * trabajos descargados esperan en INSTALLING sin perderse.
     */
    @Volatile var installer: (suspend (RemoteVoice, List<File>, List<File>) -> Unit)? = null
        set(value) {
            field = value
            if (value != null) synchronized(lock) { startInstallThreadLocked() }
        }

    fun job(id: String): VoiceDownloadJob? = synchronized(lock) { entries[id]?.job }

    val hasUnfinished: Boolean get() = jobs.value.any { it.unfinished }

    /**
     * Restaura los trabajos no terminados persistidos y reanuda lo que
     * estaba en cola/descargando (el `.part` reanuda por Range). Los que
     * estaban instalando con los archivos ya en disco van directos a
     * instalación; si falta algún archivo, vuelven a la cola.
     */
    fun restore() {
        val toSchedule: Boolean
        synchronized(lock) {
            if (restored) return
            restored = true
            val persisted = VoiceJobCodec.decode(store?.load())
            for (p in persisted.sortedBy { it.seq }) {
                if (entries.containsKey(p.voice.id)) continue
                val dir = dirFor(p.voice.id)
                val resolved = p.resolvedFiles ?: p.voice.files.takeIf { it.isNotEmpty() }
                val filesOnDisk = resolved?.map { File(dir, it.fileName) }
                val allOnDisk = filesOnDisk != null && filesOnDisk.isNotEmpty() &&
                    filesOnDisk.all { it.isFile && it.length() > 0 }
                val state = when {
                    p.state == VoiceJobState.PAUSED -> VoiceJobState.PAUSED
                    p.state == VoiceJobState.INSTALLING && allOnDisk -> VoiceJobState.INSTALLING
                    else -> VoiceJobState.QUEUED
                }
                val done = when {
                    state == VoiceJobState.INSTALLING ->
                        filesOnDisk!!.sumOf { it.length() }
                    resolved != null -> existingBytes(dir, resolved)
                    else -> p.doneBytes
                }
                val entry = Entry(
                    VoiceDownloadJob(
                        id = p.voice.id, voice = p.voice, state = state,
                        doneBytes = done,
                        totalBytes = p.totalBytes ?: p.voice.sizeBytes,
                        installQueued = state == VoiceJobState.INSTALLING,
                        seq = p.seq,
                    ),
                    resolved = p.resolvedFiles,
                )
                if (state == VoiceJobState.INSTALLING) {
                    entry.downloadedFiles = filesOnDisk!!
                    // No. 58: tras reiniciar, los originales ya bajados
                    // siguen en disco; antes se perdían al instalar.
                    entry.sampleFiles = File(dir, "official-samples").listFiles()
                        ?.filter { it.isFile && it.length() > 0 && isAudioPath(it.name) }
                        ?: emptyList()
                    installQueue.addLast(entry)
                }
                entries[p.voice.id] = entry
                if (p.seq >= nextSeq) nextSeq = p.seq + 1
            }
            publishLocked()
            toSchedule = entries.isNotEmpty()
            if (toSchedule) {
                scheduleLocked()
                startInstallThreadLocked()
            }
        }
    }

    /**
     * Encola una voz y devuelve su trabajo. Si ya hay un trabajo activo
     * para esa voz lo devuelve tal cual (si estaba en pausa, lo reanuda:
     * tocarla otra vez y aceptar es pedirla de nuevo); si estaba en error
     * lo reintenta; si ya terminó, crea uno nuevo al final de la cola.
     */
    fun enqueue(voice: RemoteVoice): VoiceDownloadJob {
        synchronized(lock) {
            val existing = entries[voice.id]
            if (existing != null) {
                when (existing.job.state) {
                    VoiceJobState.QUEUED, VoiceJobState.DOWNLOADING,
                    VoiceJobState.INSTALLING -> return existing.job
                    VoiceJobState.PAUSED -> {
                        existing.job = existing.job.copy(state = VoiceJobState.QUEUED)
                        publishLocked(); scheduleLocked()
                        return existing.job
                    }
                    VoiceJobState.ERROR -> {
                        existing.job = existing.job.copy(
                            state = VoiceJobState.QUEUED, errorKind = null,
                            errorMessage = null, errorExpected = -1, errorActual = -1,
                            errorInstalling = false,
                        )
                        publishLocked(); scheduleLocked()
                        return existing.job
                    }
                    VoiceJobState.DONE -> entries.remove(voice.id)
                }
            }
            val entry = Entry(
                VoiceDownloadJob(
                    id = voice.id, voice = voice, state = VoiceJobState.QUEUED,
                    totalBytes = voice.sizeBytes, seq = nextSeq++,
                ),
                resolved = voice.files.takeIf { it.isNotEmpty() },
            )
            entries[voice.id] = entry
            publishLocked()
            scheduleLocked()
            return entry.job
        }
    }

    /** Pausa: en cola pasa a PAUSED; descargando interrumpe el hilo (el .part queda). */
    fun pause(id: String): Boolean {
        synchronized(lock) {
            val e = entries[id] ?: return false
            return when (e.job.state) {
                VoiceJobState.QUEUED -> {
                    e.job = e.job.copy(state = VoiceJobState.PAUSED)
                    publishLocked(); true
                }
                VoiceJobState.DOWNLOADING -> {
                    if (e.job.stopRequest != VoiceStopRequest.NONE) return false
                    e.job = e.job.copy(stopRequest = VoiceStopRequest.PAUSE)
                    publishLocked()
                    e.thread?.interrupt()
                    true
                }
                else -> false
            }
        }
    }

    /** Reanuda un trabajo en pausa (vuelve a la cola; el .part continúa). */
    fun resume(id: String): Boolean {
        synchronized(lock) {
            val e = entries[id] ?: return false
            if (e.job.state != VoiceJobState.PAUSED) return false
            e.job = e.job.copy(state = VoiceJobState.QUEUED)
            publishLocked(); scheduleLocked()
            return true
        }
    }

    /** Reintenta un trabajo en error conservando el parcial descargado. */
    fun retry(id: String): Boolean {
        synchronized(lock) {
            val e = entries[id] ?: return false
            if (e.job.state != VoiceJobState.ERROR) return false
            e.job = e.job.copy(
                state = VoiceJobState.QUEUED, errorKind = null, errorMessage = null,
                errorExpected = -1, errorActual = -1, errorInstalling = false,
            )
            publishLocked(); scheduleLocked()
            return true
        }
    }

    /**
     * Cancela y borra lo descargado/parcial de esa voz. Descargando
     * interrumpe el hilo y el trabajo desaparece cuando el hilo confirma;
     * instalando solo se puede cancelar si aún espera turno (la
     * importación en curso no se puede parar).
     */
    fun cancel(id: String): Boolean {
        var dirToDelete: File? = null
        synchronized(lock) {
            val e = entries[id] ?: return false
            when (e.job.state) {
                VoiceJobState.DOWNLOADING -> {
                    if (e.job.stopRequest == VoiceStopRequest.CANCEL) return false
                    e.job = e.job.copy(stopRequest = VoiceStopRequest.CANCEL)
                    publishLocked()
                    e.thread?.interrupt()
                    return true
                }
                VoiceJobState.INSTALLING -> {
                    if (e.installStarted) return false
                    installQueue.remove(e)
                    entries.remove(id)
                    dirToDelete = dirFor(id)
                    publishLocked()
                }
                else -> {
                    entries.remove(id)
                    dirToDelete = dirFor(id)
                    publishLocked()
                }
            }
        }
        dirToDelete?.deleteRecursively()
        return true
    }

    /** Quita de la lista un trabajo terminado (hecho/error) sin borrar archivos. */
    fun dismiss(id: String): Boolean {
        synchronized(lock) {
            val e = entries[id] ?: return false
            if (e.job.state != VoiceJobState.DONE && e.job.state != VoiceJobState.ERROR) return false
            entries.remove(id)
            publishLocked()
            return true
        }
    }

    fun pauseAll() {
        val ids = synchronized(lock) {
            entries.values.filter {
                it.job.state == VoiceJobState.QUEUED || it.job.state == VoiceJobState.DOWNLOADING
            }.map { it.job.id }
        }
        ids.forEach { pause(it) }
    }

    fun resumeAll() {
        val ids = synchronized(lock) {
            entries.values.filter { it.job.state == VoiceJobState.PAUSED }.map { it.job.id }
        }
        ids.forEach { resume(it) }
    }

    fun cancelAll() {
        val ids = synchronized(lock) {
            entries.values.filter { it.job.unfinished }.map { it.job.id }
        }
        ids.forEach { cancel(it) }
    }

    // ------------------------------------------------------------ interno

    private fun dirFor(voiceId: String): File = File(baseDir, dirNameFor(voiceId))

    /** Bytes ya en disco de una voz (archivos completos + .part). */
    private fun existingBytes(dir: File, files: List<RemoteVoiceFile>): Long =
        files.sumOf { f ->
            val dst = File(dir, f.fileName)
            val part = File(dir, f.fileName + ".part")
            when {
                dst.isFile -> dst.length()
                part.isFile -> part.length()
                else -> 0L
            }
        }

    /** Arranca descargas en cola hasta el máximo simultáneo. Con lock tomado. */
    private fun scheduleLocked() {
        var active = entries.values.count { it.job.state == VoiceJobState.DOWNLOADING }
        if (active >= maxConcurrent) return
        val waiting = entries.values
            .filter { it.job.state == VoiceJobState.QUEUED }
            .sortedBy { it.job.seq }
        for (e in waiting) {
            if (active >= maxConcurrent) break
            e.job = e.job.copy(state = VoiceJobState.DOWNLOADING, stopRequest = VoiceStopRequest.NONE)
            val t = Thread({ runDownload(e) }, "voice-dl-" + e.job.voice.name.take(24))
            t.isDaemon = true
            e.thread = t
            active++
            t.start()
        }
        publishLocked()
    }

    private fun runDownload(e: Entry) {
        try {
            val files = e.resolved ?: resolve(e.job.voice).also { resolved ->
                synchronized(lock) {
                    e.resolved = resolved
                    if (e.job.totalBytes == null) {
                        val known = resolved.mapNotNull { it.sizeBytes }
                            .takeIf { it.size == resolved.size }?.sum()
                        if (known != null) e.job = e.job.copy(totalBytes = known)
                    }
                    publishLocked()
                }
            }
            // Pausa/cancelación pedida mientras se resolvía el enlace.
            if (checkStopBeforeDownload(e)) return
            val dir = dirFor(e.job.id)
            val onDisk = files.map { File(dir, it.fileName) }
            // Archivos ya completos de una vez anterior (dst solo aparece
            // tras verificar tamaño/SHA en downloadOne): no se rebajan.
            val alreadyComplete = onDisk.isNotEmpty() && files.indices.all { i ->
                val f = onDisk[i]
                f.isFile && f.length() > 0 &&
                    (files[i].sizeBytes == null || f.length() == files[i].sizeBytes)
            }
            val downloaded = if (alreadyComplete) onDisk else download(files, dir) { done, total ->
                onProgress(e, done, total)
            }
            // No. 38: siempre también los samples ORIGINALES de la fuente,
            // de cualquier página/fuente/enlace. Si la fuente no expone o
            // fallan, la voz se instala igual y la interfaz lo declara.
            val modelBytes = downloaded.sumOf { it.length() }
            val samplesDir = File(dir, "official-samples")
            val samples = runCatching {
                val sampleFiles = VoiceDownloadNet.resolveSampleFiles(e.job.voice)
                if (sampleFiles.isEmpty()) emptyList()
                else download(sampleFiles, samplesDir) { done, total ->
                    onProgress(e, modelBytes + done, total?.let { modelBytes + it })
                }
            }.getOrElse {
                if (it is InterruptedException) throw it
                // No. 58: solo completos; un .part guardado como
                // original no se reproduce (MediaPlayer falla).
                samplesDir.listFiles()?.filter { f ->
                    f.isFile && f.length() > 0 && isAudioPath(f.name)
                } ?: emptyList()
            }
            synchronized(lock) {
                e.thread = null
                when (e.job.stopRequest) {
                    VoiceStopRequest.PAUSE -> {
                        val total = downloaded.sumOf { it.length() }
                        e.job = e.job.copy(
                            state = VoiceJobState.PAUSED, stopRequest = VoiceStopRequest.NONE,
                            doneBytes = total, totalBytes = e.job.totalBytes ?: total,
                        )
                    }
                    VoiceStopRequest.CANCEL -> {
                        entries.remove(e.job.id)
                        dir.deleteRecursively()
                    }
                    VoiceStopRequest.NONE -> {
                        val total = downloaded.sumOf { it.length() }
                        e.downloadedFiles = downloaded
                        e.sampleFiles = samples
                        e.job = e.job.copy(
                            state = VoiceJobState.INSTALLING, installQueued = true,
                            doneBytes = total, totalBytes = e.job.totalBytes ?: total,
                        )
                        installQueue.addLast(e)
                        startInstallThreadLocked()
                    }
                }
                publishLocked()
                scheduleLocked()
            }
        } catch (ie: InterruptedException) {
            onDownloadStopped(e)
        } catch (ex: VoiceDownloadNet.VoiceDownloadException) {
            onDownloadError(e, ex.kind, ex.message, ex.expected, ex.actual)
        } catch (ex: Exception) {
            // Interrupción envuelta por alguna capa intermedia.
            if (e.job.stopRequest != VoiceStopRequest.NONE &&
                (ex is InterruptedException || ex.cause is InterruptedException)
            ) onDownloadStopped(e)
            else onDownloadError(e, null, ex.message ?: ex.javaClass.simpleName, -1, -1)
        }
    }

    /** true si había parada pedida y ya quedó aplicada (no descargar). */
    private fun checkStopBeforeDownload(e: Entry): Boolean {
        synchronized(lock) {
            return when (e.job.stopRequest) {
                VoiceStopRequest.NONE -> false
                VoiceStopRequest.PAUSE -> {
                    e.thread = null
                    e.job = e.job.copy(
                        state = VoiceJobState.PAUSED, stopRequest = VoiceStopRequest.NONE,
                    )
                    publishLocked(); scheduleLocked(); true
                }
                VoiceStopRequest.CANCEL -> {
                    e.thread = null
                    entries.remove(e.job.id)
                    dirFor(e.job.id).deleteRecursively()
                    publishLocked(); scheduleLocked(); true
                }
            }
        }
    }

    private fun onProgress(e: Entry, done: Long, total: Long?) {
        synchronized(lock) {
            if (entries[e.job.id] !== e || e.job.state != VoiceJobState.DOWNLOADING) return
            val now = System.currentTimeMillis()
            val pctBefore = e.job.percent
            // Bytes y total monótonos: la fase de samples suma total y un
            // reinicio de archivo no debe hacer retroceder la barra.
            val doneMono = maxOf(e.job.doneBytes, done)
            val totalMono = listOfNotNull(total, e.job.totalBytes).maxOrNull()
                ?.let { maxOf(it, doneMono) }
            e.job = e.job.copy(doneBytes = doneMono, totalBytes = totalMono)
            e.job.percent?.let { pct ->
                if (pct > e.job.peakPercent) e.job = e.job.copy(peakPercent = pct)
            }
            // Publicar al cambiar el % o cada 250 ms (bytes en la barra);
            // persistir como mucho cada 2 s (el .part manda al restaurar).
            if (e.job.percent != pctBefore || now - lastPublishMs >= 250) {
                publishLocked(persist = now - lastPersistMs >= 2_000)
            }
        }
    }

    private var lastPublishMs = 0L

    private fun onDownloadStopped(e: Entry) {
        synchronized(lock) {
            e.thread = null
            when (e.job.stopRequest) {
                VoiceStopRequest.CANCEL -> {
                    entries.remove(e.job.id)
                    dirFor(e.job.id).deleteRecursively()
                }
                else -> {
                    // PAUSE (o interrupción sin petición: se deja en pausa,
                    // reanudable, nunca se pierde el parcial).
                    val resolved = e.resolved
                    val done = if (resolved != null) existingBytes(dirFor(e.job.id), resolved)
                    else e.job.doneBytes
                    e.job = e.job.copy(
                        state = VoiceJobState.PAUSED, stopRequest = VoiceStopRequest.NONE,
                        doneBytes = done,
                    )
                }
            }
            publishLocked()
            scheduleLocked()
        }
    }

    private fun onDownloadError(
        e: Entry, kind: VoiceDownloadNet.ErrorKind?, message: String?,
        expected: Long, actual: Long,
    ) {
        // Si la parada llegó a la vez que el error, manda la parada.
        if (e.job.stopRequest != VoiceStopRequest.NONE) {
            onDownloadStopped(e)
            return
        }
        synchronized(lock) {
            e.thread = null
            e.job = e.job.copy(
                state = VoiceJobState.ERROR, errorKind = kind, errorMessage = message,
                errorExpected = expected, errorActual = actual, errorInstalling = false,
            )
            publishLocked()
            scheduleLocked()
        }
    }

    /** Un solo hilo instalador: instalación secuencial en orden de llegada. */
    private fun startInstallThreadLocked() {
        if (installThread != null || installQueue.isEmpty()) return
        val t = Thread({ runInstallLoop() }, "voice-dl-install")
        t.isDaemon = true
        installThread = t
        t.start()
    }

    private fun runInstallLoop() {
        while (true) {
            val e = synchronized(lock) {
                val first = installQueue.firstOrNull()
                if (first == null) installThread = null
                first
            } ?: return
            // Esperar instalador (la interfaz lo registra con el ViewModel)
            // sin bloquear descargas; si cancelan mientras espera, salir.
            var inst = installer
            while (inst == null) {
                val stillQueued = synchronized(lock) { installQueue.contains(e) }
                if (!stillQueued) break
                try {
                    Thread.sleep(250)
                } catch (ie: InterruptedException) {
                    // Nadie interrumpe este hilo; seguir esperando.
                }
                inst = installer
            }
            val proceed = synchronized(lock) {
                if (!installQueue.contains(e) || inst == null) {
                    false
                } else {
                    e.installStarted = true
                    e.job = e.job.copy(installQueued = false)
                    publishLocked()
                    true
                }
            }
            if (proceed && inst != null) {
                val failure = runCatching {
                    runBlocking { inst(e.job.voice, e.downloadedFiles, e.sampleFiles) }
                }
                    .exceptionOrNull()
                synchronized(lock) {
                    e.installStarted = false
                    e.job = if (failure == null) {
                        e.job.copy(state = VoiceJobState.DONE, installQueued = false)
                    } else {
                        e.job.copy(
                            state = VoiceJobState.ERROR, installQueued = false,
                            errorKind = null, errorInstalling = true,
                            errorMessage = failure.message ?: failure.javaClass.simpleName,
                        )
                    }
                }
            }
            synchronized(lock) {
                installQueue.remove(e)
                publishLocked()
            }
        }
    }

    /** Publica la lista y persiste los no terminados. Con lock tomado. */
    private fun publishLocked(persist: Boolean = true) {
        lastPublishMs = System.currentTimeMillis()
        _jobs.value = entries.values.sortedBy { it.job.seq }.map { it.job }
        val storeRef = store
        if (persist && storeRef != null) {
            lastPersistMs = lastPublishMs
            val unfinished = entries.values
                .filter { it.job.unfinished }
                .sortedBy { it.job.seq }
                .map { e ->
                    PersistedVoiceJob(
                        voice = e.job.voice, resolvedFiles = e.resolved,
                        state = e.job.state, doneBytes = e.job.doneBytes,
                        totalBytes = e.job.totalBytes, seq = e.job.seq,
                    )
                }
            runCatching { storeRef.save(VoiceJobCodec.encode(unfinished)) }
        }
    }
}

/**
 * Serialización de trabajos a texto para prefs. JSON escrito a mano y
 * leído con MiniJson (org.json es un stub en los tests JVM). Si el texto
 * está corrupto devuelve vacío: mejor perder la cola guardada que no
 * poder abrir la app.
 */
object VoiceJobCodec {

    fun encode(jobs: List<PersistedVoiceJob>): String {
        val b = StringBuilder()
        b.append("{\"v\":1,\"jobs\":[")
        jobs.forEachIndexed { i, j ->
            if (i > 0) b.append(',')
            b.append("{\"seq\":").append(j.seq)
            b.append(",\"state\":").append(str(j.state.name))
            b.append(",\"done\":").append(j.doneBytes)
            b.append(",\"total\":").append(j.totalBytes?.toString() ?: "null")
            b.append(",\"voice\":").append(voiceJson(j.voice))
            b.append(",\"resolved\":")
            if (j.resolvedFiles == null) b.append("null")
            else b.append(j.resolvedFiles.joinToString(",", "[", "]") { fileJson(it) })
            b.append('}')
        }
        b.append("]}")
        return b.toString()
    }

    fun decode(text: String?): List<PersistedVoiceJob> {
        if (text.isNullOrBlank()) return emptyList()
        return runCatching {
            val root = MiniJson.parse(text) as? Map<*, *> ?: return emptyList()
            val list = root["jobs"] as? List<*> ?: return emptyList()
            list.mapNotNull { item ->
                val o = item as? Map<*, *> ?: return@mapNotNull null
                val voice = voiceFrom(o["voice"] as? Map<*, *>) ?: return@mapNotNull null
                val state = runCatching {
                    VoiceJobState.valueOf(o["state"] as? String ?: "")
                }.getOrDefault(VoiceJobState.QUEUED)
                if (state == VoiceJobState.DONE || state == VoiceJobState.ERROR) {
                    return@mapNotNull null
                }
                PersistedVoiceJob(
                    voice = voice,
                    resolvedFiles = (o["resolved"] as? List<*>)?.mapNotNull {
                        fileFrom(it as? Map<*, *>)
                    },
                    state = state,
                    doneBytes = (o["done"] as? Number)?.toLong() ?: 0L,
                    totalBytes = (o["total"] as? Number)?.toLong(),
                    seq = (o["seq"] as? Number)?.toLong() ?: 0L,
                )
            }
        }.getOrDefault(emptyList())
    }

    private fun voiceJson(v: RemoteVoice): String {
        val b = StringBuilder("{")
        b.append("\"id\":").append(str(v.id))
        b.append(",\"name\":").append(str(v.name))
        b.append(",\"source\":").append(str(v.source.name))
        b.append(",\"format\":").append(str(v.format))
        b.append(",\"sizeBytes\":").append(v.sizeBytes?.toString() ?: "null")
        b.append(",\"sizeExact\":").append(v.sizeExact)
        b.append(",\"files\":").append(v.files.joinToString(",", "[", "]") { fileJson(it) })
        b.append(",\"pageUrl\":").append(v.pageUrl?.let { str(it) } ?: "null")
        b.append(",\"directUrl\":").append(v.directUrl?.let { str(it) } ?: "null")
        b.append(",\"detail\":").append(str(v.detail))
        b.append(",\"sampleFiles\":").append(v.sampleFiles.joinToString(",", "[", "]") { fileJson(it) })
        b.append('}')
        return b.toString()
    }

    private fun fileJson(f: RemoteVoiceFile): String {
        val b = StringBuilder("{")
        b.append("\"url\":").append(str(f.url))
        b.append(",\"fileName\":").append(str(f.fileName))
        b.append(",\"sizeBytes\":").append(f.sizeBytes?.toString() ?: "null")
        b.append(",\"sha256\":").append(f.sha256?.let { str(it) } ?: "null")
        b.append('}')
        return b.toString()
    }

    private fun voiceFrom(o: Map<*, *>?): RemoteVoice? {
        if (o == null) return null
        val id = o["id"] as? String ?: return null
        val name = o["name"] as? String ?: return null
        return RemoteVoice(
            id = id,
            name = name,
            source = runCatching { VoiceSource.valueOf(o["source"] as? String ?: "") }
                .getOrDefault(VoiceSource.CUSTOM),
            format = o["format"] as? String ?: "",
            sizeBytes = (o["sizeBytes"] as? Number)?.toLong(),
            sizeExact = o["sizeExact"] as? Boolean ?: false,
            files = (o["files"] as? List<*>)?.mapNotNull { fileFrom(it as? Map<*, *>) }
                ?: emptyList(),
            pageUrl = o["pageUrl"] as? String,
            directUrl = o["directUrl"] as? String,
            detail = o["detail"] as? String ?: "",
            sampleFiles = (o["sampleFiles"] as? List<*>)?.mapNotNull {
                fileFrom(it as? Map<*, *>)
            } ?: emptyList(),
        )
    }

    private fun fileFrom(o: Map<*, *>?): RemoteVoiceFile? {
        if (o == null) return null
        val url = o["url"] as? String ?: return null
        val fileName = o["fileName"] as? String ?: return null
        return RemoteVoiceFile(
            url = url, fileName = fileName,
            sizeBytes = (o["sizeBytes"] as? Number)?.toLong(),
            sha256 = o["sha256"] as? String,
        )
    }

    private fun str(s: String): String = com.taocrypt.micmask.JsonText.quote(s)
}
