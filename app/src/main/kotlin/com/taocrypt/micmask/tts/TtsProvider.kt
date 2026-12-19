package com.taocrypt.micmask.tts

import android.content.Context
import java.io.File

/**
 * Arquitectura de proveedores de texto→voz (fase A; preparada para Pocket TTS
 * en la fase B y Chatterbox en la fase C sin cambiar la pantalla).
 *
 * Un proveedor ofrece idiomas y voces base. La voz base lee el texto y el
 * resultado se convierte después a la voz clonada elegida (RVC importada o
 * huella MeanVC2) con los motores que ya trae MicMask; en fases B/C el
 * proveedor podrá clonar directamente y la conversión será opcional
 * ([TtsProvider.clonesDirectly]).
 *
 * Los paquetes de voz/modelo NO van dentro de la APK ni del repositorio:
 * se descargan bajo demanda desde la URL oficial fijada en el manifiesto,
 * con tamaño y SHA-256 fijados, y se verifican antes de usarse.
 * Sin botones decorativos: si un proveedor no está instalado, la pantalla
 * muestra «sin descargar» y el botón de descarga real.
 */

/** Un archivo descargable de un paquete, con tamaño y SHA-256 fijados. */
data class TtsPackFile(
    val name: String,
    val url: String,
    val sizeBytes: Long,
    val sha256: String,
) {
    init {
        require(name.isNotBlank() && !name.contains('/') && !name.contains('\\')) { "nombre de archivo no válido: $name" }
        require(url.startsWith("https://")) { "la URL del paquete debe ser https: $url" }
        require(sizeBytes > 0) { "tamaño no válido para $name" }
        require(sha256.matches(Regex("[0-9a-fA-F]{64}"))) { "SHA-256 no válido para $name" }
    }
}

/** Una voz base ofrecida por un proveedor. */
data class TtsVoice(
    /** Id estable dentro del proveedor, p. ej. «es_MX-claude-high». */
    val id: String,
    /** Etiqueta BCP-47 del idioma, p. ej. «es-MX». Español primero en la UI. */
    val languageTag: String,
    /** Clave china para tr() con el nombre visible (sistema i18n existente). */
    val labelKey: String,
    /** «female» / «male» / «» si no consta. */
    val gender: String = "",
    /** Archivos a descargar; vacío = no necesita descarga (TTS del sistema). */
    val files: List<TtsPackFile> = emptyList(),
    /** Licencia de la voz/modelo tal como la declara la fuente oficial. */
    val license: String = "",
    val licenseUrl: String = "",
    /** Frecuencia de muestreo nativa de la síntesis. */
    val sampleRate: Int = 22050,
    /** Hablante dentro del modelo (sharvard: 0 = masculino, 1 = femenino). */
    val speakerId: Int = 0,
) {
    val downloadBytes: Long get() = files.sumOf { it.sizeBytes }
    val needsDownload: Boolean get() = files.isNotEmpty()
}

/** Audio sintetizado: muestras mono en [-1, 1]. */
class TtsAudio(val samples: FloatArray, val sampleRate: Int) {
    val seconds: Float get() = if (sampleRate > 0) samples.size.toFloat() / sampleRate else 0f
}

/** Estados honestos del flujo texto→voz clonada. */
sealed interface TtsFlowState {
    data object Idle : TtsFlowState
    data class Downloading(val voiceId: String, val progress: Float) : TtsFlowState
    data class Synthesizing(val chunk: Int, val chunks: Int, val progress: Float, val origin: String = "tts2", val text: String = "") : TtsFlowState
    data class Converting(val progress: Float, val origin: String = "tts2", val text: String = "") : TtsFlowState
    data class Done(val file: File, val seconds: Float, val elapsedMs: Long, val converted: Boolean, val origin: String = "tts2", val text: String = "") : TtsFlowState
    data class Error(val message: String, val origin: String = "tts2", val text: String = "") : TtsFlowState
    data object Cancelled : TtsFlowState
}

/** ¿El estado permite iniciar una generación nueva? (lógica pura, probada) */
fun TtsFlowState.canStart(): Boolean = when (this) {
    is TtsFlowState.Downloading, is TtsFlowState.Synthesizing, is TtsFlowState.Converting -> false
    else -> true
}

/**
 * Proveedor de síntesis. Los métodos bloqueantes se llaman desde un hilo de
 * fondo (Dispatchers.Default/IO en el ViewModel) y deben respetar
 * [isCancelled] entre trozos/archivos.
 */
interface TtsProvider {
    /** Id estable: «piper», «system», después «pocket», «chatterbox». */
    val id: String
    /** Clave china para tr() con el nombre visible del motor. */
    val labelKey: String
    /** true si clona la voz destino directamente (fases B/C); fase A: false. */
    val clonesDirectly: Boolean get() = false

    /** Idiomas ofrecidos, español primero. */
    fun languages(): List<String>

    /** Voces base del proveedor (para el sistema: las instaladas en el teléfono). */
    fun voices(ctx: Context): List<TtsVoice>

    /** ¿La voz está lista para sintetizar sin descargar nada? */
    fun isInstalled(ctx: Context, voice: TtsVoice): Boolean

    /**
     * Descarga y verifica el paquete de la voz (tamaño + SHA-256 por archivo).
     * Lanza excepción con mensaje en español si la red o la verificación fallan;
     * no deja archivos a medias utilizables.
     */
    fun download(ctx: Context, voice: TtsVoice, onProgress: (Float) -> Unit, isCancelled: () -> Boolean)

    /** Borra el paquete descargado de la voz. Devuelve bytes liberados. */
    fun delete(ctx: Context, voice: TtsVoice): Long

    /**
     * Sintetiza los trozos ya normalizados y devuelve el audio concatenado
     * con una pausa breve entre frases. [speed] 1.0 = normal.
     */
    fun synthesize(
        ctx: Context,
        voice: TtsVoice,
        chunks: List<String>,
        speed: Float,
        onProgress: (chunk: Int, chunks: Int, progress: Float) -> Unit,
        isCancelled: () -> Boolean,
    ): TtsAudio
}

/** Registro de proveedores disponibles en esta fase. */
object TtsProviders {
    fun all(): List<TtsProvider> = listOf(PiperProvider, PocketProvider, ChatterboxProvider, SystemTtsProvider)
    fun byId(id: String): TtsProvider = all().firstOrNull { it.id == id } ?: PiperProvider
}
