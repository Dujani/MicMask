package com.taocrypt.micmask

import com.taocrypt.micmask.voicedl.PersistedVoiceJob
import com.taocrypt.micmask.voicedl.RemoteVoice
import com.taocrypt.micmask.voicedl.RemoteVoiceFile
import com.taocrypt.micmask.voicedl.VoiceDownloadNet
import com.taocrypt.micmask.voicedl.VoiceDownloadQueue
import com.taocrypt.micmask.voicedl.VoiceJobCodec
import com.taocrypt.micmask.voicedl.VoiceJobState
import com.taocrypt.micmask.voicedl.VoiceJobStore
import com.taocrypt.micmask.voicedl.VoiceSource
import java.io.File
import java.nio.file.Files
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * Fase 24: cola de descargas de voces en segundo plano. Descargador e
 * instalador falsos con compuertas por voz para controlar el orden real
 * de finalización sin red.
 */
class Fase24DownloadQueueTest {

    private class MemStore : VoiceJobStore {
        @Volatile var text: String? = null
        override fun load(): String? = text
        override fun save(text: String) { this.text = text }
    }

    private fun voice(name: String, size: Long = 1_000_000L) = RemoteVoice(
        id = "hf:test/$name.zip", name = name, source = VoiceSource.HUGGINGFACE,
        format = "ZIP", sizeBytes = size, sizeExact = true,
        files = listOf(RemoteVoiceFile("https://example.invalid/$name.zip", "$name.zip", size, "a".repeat(64))),
        detail = "test",
    )

    private fun tempDir(): File = Files.createTempDirectory("fase24-queue").toFile()

    private fun await(desc: String, timeoutMs: Long = 10_000, cond: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (cond()) return
            Thread.sleep(10)
        }
        fail("timeout esperando: $desc")
    }

    /** Descargador falso: bloquea hasta liberar la voz; la interrupción lo para. */
    private class FakeDownloader {
        val started = Collections.synchronizedList(ArrayList<String>())
        val active = AtomicInteger(0)
        val maxActive = AtomicInteger(0)
        val attempts = ConcurrentHashMap<String, AtomicInteger>()
        @Volatile var blockAll = true
        val released = ConcurrentHashMap.newKeySet<String>()
        @Volatile var failure: VoiceDownloadNet.VoiceDownloadException? = null

        fun download(
            files: List<RemoteVoiceFile>, dir: File,
            progress: (Long, Long?) -> Unit,
        ): List<File> {
            val name = files.first().fileName.removeSuffix(".zip")
            attempts.computeIfAbsent(name) { AtomicInteger(0) }.incrementAndGet()
            started += name
            val now = active.incrementAndGet()
            maxActive.updateAndGet { maxOf(it, now) }
            try {
                dir.mkdirs()
                // Parcial como el .part real, para comprobar cancelación.
                File(dir, files.first().fileName + ".part").writeBytes(ByteArray(500_000))
                progress(500_000L, files.first().sizeBytes)
                while (blockAll && name !in released) {
                    if (Thread.currentThread().isInterrupted) throw InterruptedException()
                    Thread.sleep(5)
                }
                failure?.let { throw it }
                val dst = File(dir, files.first().fileName)
                dst.writeBytes(ByteArray(1024))
                File(dir, files.first().fileName + ".part").delete()
                progress(files.first().sizeBytes ?: 1024L, files.first().sizeBytes)
                return listOf(dst)
            } finally {
                active.decrementAndGet()
            }
        }
    }

    @Test fun maximoTresDescargasSimultaneasYRestoEnCola() {
        val fake = FakeDownloader()
        val installed = Collections.synchronizedList(ArrayList<String>())
        val q = VoiceDownloadQueue(tempDir(), MemStore(), download = fake::download)
        q.installer = { _, files, _ -> installed += files.first().name.removeSuffix(".zip") }
        val names = listOf("A", "B", "C", "D", "E")
        names.forEach { q.enqueue(voice(it)) }
        await("3 descargas arrancadas") { fake.started.size == 3 }
        Thread.sleep(150)
        assertEquals(3, fake.maxActive.get())
        assertEquals(3, q.jobs.value.count { it.state == VoiceJobState.DOWNLOADING })
        assertEquals(
            listOf("D", "E"),
            q.jobs.value.filter { it.state == VoiceJobState.QUEUED }.map { it.voice.name },
        )
        // Liberar una deja entrar a la siguiente de la cola.
        fake.released += "A"
        await("D entra tras terminar A") { "D" in fake.started }
        assertEquals(3, fake.maxActive.get())
        fake.blockAll = false
        await("todas hechas") { q.jobs.value.all { it.state == VoiceJobState.DONE } }
        assertEquals(names.toSet(), installed.toSet())
        assertFalse(q.hasUnfinished)
    }

    @Test fun instalacionSecuencialEnOrdenDeFinalizacion() {
        val fake = FakeDownloader()
        val installOrder = Collections.synchronizedList(ArrayList<String>())
        val installingNow = AtomicInteger(0)
        val maxInstalling = AtomicInteger(0)
        val q = VoiceDownloadQueue(tempDir(), MemStore(), download = fake::download)
        q.installer = { _, files, _ ->
            val now = installingNow.incrementAndGet()
            maxInstalling.updateAndGet { maxOf(it, now) }
            Thread.sleep(80)
            installOrder += files.first().name.removeSuffix(".zip")
            installingNow.decrementAndGet()
        }
        q.enqueue(voice("Primera"))
        q.enqueue(voice("Segunda"))
        await("ambas descargando") { fake.started.size == 2 }
        // Termina antes la segunda encolada: se instala antes.
        fake.released += "Segunda"
        await("Segunda instalada") { installOrder == listOf("Segunda") }
        fake.released += "Primera"
        await("ambas hechas") { q.jobs.value.all { it.state == VoiceJobState.DONE } }
        assertEquals(listOf("Segunda", "Primera"), installOrder)
        assertEquals(1, maxInstalling.get())
    }

    @Test fun sinInstaladorEsperaEnInstalandoYNoSePierde() {
        val fake = FakeDownloader().apply { blockAll = false }
        val q = VoiceDownloadQueue(tempDir(), MemStore(), download = fake::download)
        q.enqueue(voice("Espera"))
        await("instalando en espera") {
            q.jobs.value.first().state == VoiceJobState.INSTALLING &&
                q.jobs.value.first().installQueued
        }
        val installed = Collections.synchronizedList(ArrayList<String>())
        q.installer = { _, files, _ -> installed += files.first().name }
        await("hecha tras registrar instalador") {
            q.jobs.value.first().state == VoiceJobState.DONE
        }
        assertEquals(listOf("Espera.zip"), installed)
    }

    @Test fun pausarInterrumpeYReanudarContinua() {
        val fake = FakeDownloader()
        val q = VoiceDownloadQueue(tempDir(), MemStore(), download = fake::download)
        q.installer = { _, _, _ -> }
        val job = q.enqueue(voice("Pausable"))
        await("descargando") { "Pausable" in fake.started }
        assertTrue(q.pause(job.id))
        await("en pausa") { q.job(job.id)?.state == VoiceJobState.PAUSED }
        assertEquals(500_000L, q.job(job.id)?.doneBytes)
        fake.released += "Pausable"
        assertTrue(q.resume(job.id))
        await("hecha tras reanudar") { q.job(job.id)?.state == VoiceJobState.DONE }
        assertEquals(2, fake.attempts["Pausable"]?.get())
    }

    @Test fun cancelarDescargandoBorraParcialYQuitaTrabajo() {
        val base = tempDir()
        val fake = FakeDownloader()
        val q = VoiceDownloadQueue(base, MemStore(), download = fake::download)
        q.installer = { _, _, _ -> }
        val job = q.enqueue(voice("Cancelable"))
        await("descargando") { "Cancelable" in fake.started }
        assertTrue(q.cancel(job.id))
        await("trabajo retirado") { q.job(job.id) == null }
        assertFalse(File(base, VoiceDownloadQueue.dirNameFor(job.id)).exists())
    }

    @Test fun errorDeFuenteQuedaEnElTrabajoYReintentoReanuda() {
        val fake = FakeDownloader().apply {
            blockAll = false
            failure = VoiceDownloadNet.VoiceDownloadException(
                VoiceDownloadNet.ErrorKind.MEGA, "Solo hay enlace de MEGA",
            )
        }
        val q = VoiceDownloadQueue(tempDir(), MemStore(), download = fake::download)
        q.installer = { _, _, _ -> }
        val job = q.enqueue(voice("Mega"))
        await("error") { q.job(job.id)?.state == VoiceJobState.ERROR }
        assertEquals(VoiceDownloadNet.ErrorKind.MEGA, q.job(job.id)?.errorKind)
        assertFalse(q.hasUnfinished)
        fake.failure = null
        assertTrue(q.retry(job.id))
        await("hecha tras reintentar") { q.job(job.id)?.state == VoiceJobState.DONE }
        assertNull(q.job(job.id)?.errorKind)
    }

    @Test fun encolarLaMismaVozNoDuplica() {
        val fake = FakeDownloader()
        val q = VoiceDownloadQueue(tempDir(), MemStore(), download = fake::download)
        q.installer = { _, _, _ -> }
        q.enqueue(voice("Unica"))
        q.enqueue(voice("Unica"))
        assertEquals(1, q.jobs.value.size)
        q.cancelAll()
        await("cola vacía") { q.jobs.value.isEmpty() }
    }

    @Test fun codecIdaYVueltaConTodosLosCampos() {
        val v = RemoteVoice(
            id = "vm:abc123", name = "Voz «rara» \"con\" \\ símbolos\n",
            source = VoiceSource.VOICE_MODELS, format = "",
            sizeBytes = 123_456_789L, sizeExact = false,
            files = emptyList(), pageUrl = "https://voice-models.com/model/abc123",
            directUrl = "https://drive.google.com/file/d/xyz", detail = "carpeta · detalle",
        )
        val resolved = listOf(
            RemoteVoiceFile("https://example.invalid/a.zip?x=1&y=2", "a.zip", 999L, "b".repeat(64)),
            RemoteVoiceFile("https://example.invalid/b.index", "b.index", null, null),
        )
        val jobs = listOf(
            PersistedVoiceJob(v, resolved, VoiceJobState.PAUSED, 42L, 123_456_789L, 7L),
            PersistedVoiceJob(voice("Otra"), null, VoiceJobState.QUEUED, 0L, null, 8L),
        )
        assertEquals(jobs, VoiceJobCodec.decode(VoiceJobCodec.encode(jobs)))
        assertEquals(emptyList<PersistedVoiceJob>(), VoiceJobCodec.decode(null))
        assertEquals(emptyList<PersistedVoiceJob>(), VoiceJobCodec.decode("{corrupto"))
        // Hechos/errores no se restauran aunque alguien los persista.
        val done = listOf(PersistedVoiceJob(voice("Hecha"), null, VoiceJobState.DONE, 1L, 1L, 1L))
        assertEquals(emptyList<PersistedVoiceJob>(), VoiceJobCodec.decode(VoiceJobCodec.encode(done)))
    }

    @Test fun restaurarReanudaColaYPausaYNoPersisteTerminados() {
        val base = tempDir()
        val store = MemStore()
        val fake1 = FakeDownloader()
        val q1 = VoiceDownloadQueue(base, store, maxConcurrent = 1, download = fake1::download)
        q1.installer = { _, _, _ -> }
        q1.enqueue(voice("Activa"))
        val enCola = q1.enqueue(voice("EnCola"))
        await("Activa descargando") { "Activa" in fake1.started }
        assertTrue(q1.pause(enCola.id))
        await("EnCola en pausa") { q1.job(enCola.id)?.state == VoiceJobState.PAUSED }
        assertTrue(store.text!!.contains("Activa"))
        assertTrue(store.text!!.contains("EnCola"))

        // «Muerte del proceso»: cola nueva sobre las mismas prefs/carpeta.
        val fake2 = FakeDownloader()
        val q2 = VoiceDownloadQueue(base, store, maxConcurrent = 1, download = fake2::download)
        q2.installer = { _, _, _ -> }
        q2.restore()
        await("Activa reanudada") { "Activa" in fake2.started }
        assertEquals(VoiceJobState.PAUSED, q2.jobs.value.first { it.voice.name == "EnCola" }.state)
        fake2.released += "Activa"
        await("Activa hecha") {
            q2.jobs.value.first { it.voice.name == "Activa" }.state == VoiceJobState.DONE
        }
        // Lo terminado sale de lo persistido; lo pausado se queda.
        assertFalse(store.text!!.contains("Activa"))
        assertTrue(store.text!!.contains("EnCola"))

        q2.cancelAll()
        q2.dismiss(voice("Activa").id)
        q1.cancelAll()
        await("colas vacías") { q1.jobs.value.isEmpty() && q2.jobs.value.isEmpty() }
    }

    @Test fun restaurarInstalandoConArchivosEnDiscoNoRebaja() {
        val base = tempDir()
        val store = MemStore()
        val v = voice("YaBajada")
        val dir = File(base, VoiceDownloadQueue.dirNameFor(v.id)).apply { mkdirs() }
        File(dir, "YaBajada.zip").writeBytes(ByteArray(2048))
        store.text = VoiceJobCodec.encode(
            listOf(PersistedVoiceJob(v, v.files, VoiceJobState.INSTALLING, 2048L, v.sizeBytes, 3L)),
        )
        val fake = FakeDownloader()
        val q = VoiceDownloadQueue(base, store, download = fake::download)
        val installed = Collections.synchronizedList(ArrayList<String>())
        q.installer = { _, files, _ -> installed += files.first().name }
        q.restore()
        await("hecha sin rebajar") { q.jobs.value.first().state == VoiceJobState.DONE }
        assertTrue(fake.started.isEmpty())
        assertEquals(listOf("YaBajada.zip"), installed)
    }
}
