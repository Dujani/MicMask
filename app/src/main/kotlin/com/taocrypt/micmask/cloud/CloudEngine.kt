package com.taocrypt.micmask.cloud

import android.content.Context
import android.util.Base64
import com.taocrypt.micmask.online.OnlineEngine
import com.taocrypt.micmask.tr
import java.net.HttpURLConnection
import java.net.URL

/**
 * Entorno NUBE propia (fase 10): tres opciones seleccionables por el usuario.
 *  - [CASA]: su computadora en red local o Tailscale, sin abrir puertos.
 *  - [RENTADO]: su servidor rentado (VPS, GPU opcional) con HTTPS.
 *  - [SIN_SERVIDOR]: preparado honesto; no se envía nada a ningún sitio.
 * El token lo introduce él y se guarda cifrado con el Keystore (por destino),
 * igual que las claves ONLINE. Bloqueo maestro de externos y consentimiento
 * de sesión antes de enviar audio, como en ONLINE.
 */
object CloudEngine {

    const val CASA = "casa"
    const val RENTADO = "rentado"
    const val SIN_SERVIDOR = "sin-servidor"
    val MODES = listOf(CASA, RENTADO, SIN_SERVIDOR)

    /** Clave de almacenamiento cifrado del token según destino. */
    fun tokenSlot(mode: String): String = "cloud_$mode"

    fun saveToken(ctx: Context, mode: String, token: String) =
        OnlineEngine.saveKey(ctx, tokenSlot(mode), token)

    fun hasToken(ctx: Context, mode: String): Boolean =
        OnlineEngine.hasKey(ctx, tokenSlot(mode))

    fun deleteToken(ctx: Context, mode: String) =
        OnlineEngine.deleteKey(ctx, tokenSlot(mode))

    internal fun loadToken(ctx: Context, mode: String): String? =
        OnlineEngine.loadKey(ctx, tokenSlot(mode))

    // ---------------------------------------------------------------- lógica pura

    /**
     * URL base validada desde dirección/puerto/HTTPS escritos por el usuario.
     * Acepta IP local, nombre de red local y dominio Tailscale/VPS; rechaza
     * esquemas pegados, rutas, credenciales y puertos fuera de rango.
     * Devuelve null si no es válida.
     */
    fun baseUrl(host: String, port: Int, https: Boolean): String? {
        val h = host.trim().lowercase()
        if (h.isEmpty() || h.contains("://") || h.contains("/") || h.contains("@") ||
            h.contains(":") || h.contains(" ") || h.startsWith(".") || h.endsWith(".")
        ) return null
        if (!h.all { it.isLetterOrDigit() || it == '.' || it == '-' || it == '_' }) return null
        if (port !in 1..65535) return null
        val scheme = if (https) "https" else "http"
        val defaultPort = if (https) 443 else 80
        return if (port == defaultPort) "$scheme://$h" else "$scheme://$h:$port"
    }

    /** Puerto por defecto de cada destino (casa: backend; rentado: HTTPS). */
    fun defaultPort(mode: String): Int = if (mode == RENTADO) 443 else 8765

    fun defaultHttps(mode: String): Boolean = mode == RENTADO

    /**
     * Motivo por el que no se puede enviar, o null si se puede. En
     * «sin servidor» nunca se envía: es la opción preparada honesta.
     */
    fun sendBlockReason(
        mode: String, blocked: Boolean, consent: Boolean, audio: Boolean,
        hasToken: Boolean, host: String, port: Int, https: Boolean,
    ): String? = when {
        mode == SIN_SERVIDOR ->
            tr("Sin servidor todavía: esta opción está preparada y no envía nada. Elige Casa o Rentado cuando tengas tu servidor.")
        blocked ->
            tr("Servicios externos bloqueados. Desbloquea y consiente el envío para usar tu NUBE.")
        audio && !consent ->
            tr("Marca el consentimiento para enviar tu audio a tu servidor.")
        baseUrl(host, port, https) == null ->
            tr("Dirección o puerto no válidos. Escribe solo la IP o el dominio, sin https:// ni rutas.")
        !hasToken ->
            tr("Primero guarda el token de tu servidor.")
        else -> null
    }

    /** Cuerpo JSON de la frase (texto y/o audio WAV en base64). */
    fun phraseBody(text: String, srcLang: String, dstLang: String, wav: ByteArray?): String {
        val audio = if (wav == null) "" else Base64.encodeToString(wav, Base64.NO_WRAP)
        return "{\"text\":\"${OnlineEngine.jsonEscape(text)}\"," +
            "\"src\":\"$srcLang\",\"dst\":\"$dstLang\",\"audio_b64\":\"$audio\"}"
    }

    /** Cuerpo sin Android (para pruebas de lógica pura). */
    fun phraseBodyText(text: String, srcLang: String, dstLang: String): String =
        "{\"text\":\"${OnlineEngine.jsonEscape(text)}\"," +
            "\"src\":\"$srcLang\",\"dst\":\"$dstLang\",\"audio_b64\":\"\"}"

    data class ServerStatus(
        val version: String,
        val gpuAvailable: Boolean,
        val gpuName: String,
        val modelCount: Int,
        val asr: Boolean,
        val translate: Boolean,
        val tts: Boolean,
        /** Módulos NUBE instalados de verdad en el servidor (ids). */
        val modulesInstalled: Set<String> = emptySet(),
        /** RAM total del servidor en bytes (-1 = no informada). */
        val ramTotalBytes: Long = -1L,
    )

    private fun jsonBool(json: String, field: String): Boolean {
        val i = json.indexOf("\"$field\"")
        if (i < 0) return false
        val rest = json.substring(i + field.length + 2).trimStart(' ', ':', '\t', '\n', '\r')
        return rest.startsWith("true")
    }

    /** Lee el estado real que devuelve /api/v1/status (sin inventar nada). */
    fun parseStatus(json: String): ServerStatus {
        val models = Regex("\"name\"\\s*:").findAll(
            json.substringAfter("\"models\"", ""),
        ).count()
        return ServerStatus(
            version = OnlineEngine.extractJsonString(json, "version") ?: "",
            gpuAvailable = jsonBool(json.substringAfter("\"gpu\"", ""), "available"),
            gpuName = OnlineEngine.extractJsonString(
                json.substringAfter("\"gpu\"", "").substringBefore("\"engines\""), "name",
            ) ?: "",
            modelCount = models,
            asr = jsonBool(json.substringAfter("\"asr\"", ""), "available"),
            translate = jsonBool(json.substringAfter("\"translate\"", ""), "available"),
            tts = jsonBool(json.substringAfter("\"tts\"", ""), "available"),
            modulesInstalled = parseModules(json),
            ramTotalBytes = Regex("\"total_bytes\"\\s*:\\s*(\\d+)")
                .find(json.substringAfter("\"ram\"", ""))?.groupValues?.get(1)?.toLongOrNull() ?: -1L,
        )
    }

    /** Ids de módulos con "installed": true en /api/v1/status. */
    fun parseModules(json: String): Set<String> {
        val part = json.substringAfter("\"modules\"", "")
        return Regex("\"id\"\\s*:\\s*\"([^\"]+)\"\\s*,\\s*\"installed\"\\s*:\\s*true")
            .findAll(part).map { it.groupValues[1] }.toSet()
    }

    /** Mensaje claro en español según código HTTP de tu servidor. */
    fun httpError(code: Int, detail: String?): String {
        if (!detail.isNullOrBlank()) return detail
        return when (code) {
            401, 403 -> tr("Token no válido. Copia el token de tu servidor en la aplicación.")
            413 -> tr("La frase es demasiado larga para tu servidor (413). Graba una frase más corta.")
            429 -> tr("Límite de frases por minuto alcanzado en tu servidor (429). Espera un poco.")
            504 -> tr("Tu servidor superó su tiempo límite (504). Prueba un audio más corto.")
            in 500..599 -> tr("Tu servidor tiene un fallo temporal ({0}). Revisa sus registros.", code)
            else -> tr("Tu servidor respondió con error {0}.", code)
        }
    }

    // ------------------------------------------------- Seed-VC (No. 51 B)
    // Solo servidor NUBE Casa/Rentado: experimental, repositorio archivado,
    // nunca local en el teléfono y nunca presentado como estable. Sin
    // servidor configurado la pantalla muestra PRÓXIMAMENTE en rojo con el
    // motivo de [seedVcUnavailableReason] y no se envía nada.

    const val SEED_VC_MODULE = "seed-vc"
    const val SEED_VC_ENDPOINT = "/api/v1/modules/seed-vc/convert"
    const val SEED_VC_MAX_SOURCE_SEC = 120
    const val SEED_VC_MAX_REFERENCE_SEC = 30

    data class SeedVcParams(
        val diffusionSteps: Int = 25,
        val lengthAdjust: Double = 1.0,
        val inferenceCfgRate: Double = 0.7,
        val f0Condition: Boolean = false,
        val autoF0Adjust: Boolean = false,
        val semiToneShift: Int = 0,
    )

    /** Error de parámetros fuera de rango, o null si son válidos. */
    fun seedVcParamsError(p: SeedVcParams): String? = when {
        p.diffusionSteps !in 1..100 ->
            tr("Pasos de difusión Seed-VC fuera de rango (1-100): {0}.", p.diffusionSteps)
        p.lengthAdjust !in 0.5..2.0 ->
            tr("Ajuste de longitud Seed-VC fuera de rango (0.5-2.0): {0}.", p.lengthAdjust)
        p.inferenceCfgRate !in 0.0..1.0 ->
            tr("Tasa CFG Seed-VC fuera de rango (0.0-1.0): {0}.", p.inferenceCfgRate)
        p.semiToneShift !in -12..12 ->
            tr("Desplazamiento de tono Seed-VC fuera de rango (-12 a 12): {0}.", p.semiToneShift)
        else -> null
    }

    /**
     * Motivo por el que Seed-VC aún no está disponible (PRÓXIMAMENTE), o
     * null si hay servidor Casa/Rentado configurado. Si el servidor ya
     * respondió y no detecta el módulo, también es PRÓXIMAMENTE con motivo;
     * si aún no se ha comprobado, se permite intentar y el servidor decide
     * con su error completo.
     */
    fun seedVcUnavailableReason(
        mode: String, hasToken: Boolean, host: String, port: Int, https: Boolean,
        connected: Boolean, modulesInstalled: Set<String>,
    ): String? = when {
        mode == SIN_SERVIDOR -> tr(
            "Seed-VC solo corre en tu servidor NUBE Casa o Rentado, nunca en el teléfono. " +
                "Elige Casa o Rentado y configura tu servidor para usarlo.")
        baseUrl(host, port, https) == null -> tr(
            "Seed-VC necesita tu servidor Casa o Rentado configurado: escribe su dirección " +
                "y puerto válidos. Sin servidor no se envía nada.")
        !hasToken -> tr(
            "Seed-VC necesita tu servidor Casa o Rentado configurado: guarda primero el " +
                "token de tu servidor. Sin servidor no se envía nada.")
        connected && SEED_VC_MODULE !in modulesInstalled -> tr(
            "Tu servidor respondió pero no detecta Seed-VC instalado. Instálalo en tu " +
                "Casa o Rentado y fija MICMASK_SEEDVC_DIR en el backend (ver docs/nube-propia.md).")
        else -> null
    }

    /**
     * Motivo por el que no se puede convertir ahora, o null si se puede.
     * Respeta el bloqueo maestro de externos y el consentimiento, igual
     * que el resto de NUBE: sin eso no sale audio del teléfono.
     */
    fun seedVcBlockReason(
        mode: String, blocked: Boolean, consent: Boolean, hasToken: Boolean,
        host: String, port: Int, https: Boolean,
        connected: Boolean, modulesInstalled: Set<String>,
        hasSource: Boolean, hasReference: Boolean,
    ): String? = seedVcUnavailableReason(
        mode, hasToken, host, port, https, connected, modulesInstalled,
    ) ?: when {
        blocked -> tr("Servicios externos bloqueados. Desbloquea y consiente el envío para usar tu NUBE.")
        !consent -> tr("Marca el consentimiento para enviar tu audio a tu servidor.")
        !hasSource -> tr("Elige primero el audio de origen que quieres convertir con Seed-VC.")
        !hasReference -> tr("Elige el audio de referencia con el timbre destino para Seed-VC.")
        else -> null
    }

    /** Cuerpo JSON del endpoint Seed-VC (WAV en base64 + parámetros). */
    fun seedVcBody(sourceB64: String, referenceB64: String, p: SeedVcParams): String =
        "{\"source_b64\":\"$sourceB64\",\"reference_b64\":\"$referenceB64\"," +
            "\"diffusion_steps\":${p.diffusionSteps},\"length_adjust\":${p.lengthAdjust}," +
            "\"inference_cfg_rate\":${p.inferenceCfgRate},\"f0_condition\":${p.f0Condition}," +
            "\"auto_f0_adjust\":${p.autoF0Adjust},\"semi_tone_shift\":${p.semiToneShift}}"

    fun isWav(bytes: ByteArray): Boolean = bytes.size >= 44 &&
        String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
        String(bytes, 8, 4, Charsets.US_ASCII) == "WAVE"

    data class SeedVcResult(val audioWav: ByteArray, val elapsedMs: Long, val note: String)

    /** Resultado real del servidor; sin audio válido es error completo. */
    fun parseSeedVcResult(json: String): SeedVcResult {
        val audioB64 = OnlineEngine.extractJsonString(json, "audio_b64") ?: ""
        val audio = if (audioB64.isEmpty()) null
        else runCatching { java.util.Base64.getMimeDecoder().decode(audioB64) }.getOrNull()
        if (audio == null || !isWav(audio)) throw IllegalStateException(
            tr("Tu servidor no devolvió un audio WAV válido de Seed-VC."))
        val elapsed = Regex("\"elapsed_ms\"\\s*:\\s*(\\d+)").find(json)
            ?.groupValues?.get(1)?.toLongOrNull() ?: -1L
        return SeedVcResult(audio, elapsed,
            OnlineEngine.extractJsonString(json, "note") ?: "")
    }

    enum class SeedVcPhase { PREPARING, UPLOADING, PROCESSING, DOWNLOADING, DONE }

    /**
     * Progreso real: [percent] 0-100 solo de bytes subidos/descargados de
     * verdad; en PROCESSING es null (indeterminado, con segundos de espera
     * en pantalla) y 100 solo al terminar con el resultado válido.
     */
    data class SeedVcProgress(
        val phase: SeedVcPhase, val percent: Int?, val doneBytes: Long, val totalBytes: Long,
    )

    /**
     * Conversión Seed-VC en tu servidor Casa/Rentado. [sourceWav] y
     * [referenceWav] ya van como WAV; el servidor ejecuta su Seed-VC real
     * o responde su error completo (sin configurar, fallo, tiempo límite).
     */
    fun seedVcConvert(
        base: String, token: String, sourceWav: ByteArray, referenceWav: ByteArray,
        params: SeedVcParams, onProgress: (SeedVcProgress) -> Unit,
    ): SeedVcResult {
        seedVcParamsError(params)?.let { throw IllegalStateException(it) }
        if (!isWav(sourceWav)) throw IllegalStateException(
            tr("El audio de origen no es un WAV válido para Seed-VC."))
        if (!isWav(referenceWav)) throw IllegalStateException(
            tr("El audio de referencia no es un WAV válido para Seed-VC."))
        onProgress(SeedVcProgress(SeedVcPhase.PREPARING, null, 0, 0))
        val body = seedVcBody(
            java.util.Base64.getEncoder().encodeToString(sourceWav),
            java.util.Base64.getEncoder().encodeToString(referenceWav), params,
        ).toByteArray(Charsets.UTF_8)
        val conn = URL(base + SEED_VC_ENDPOINT).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15_000
            // Seed-VC en CPU puede tardar minutos; el límite real lo pone el
            // servidor (MICMASK_SEEDVC_TIMEOUT_S) y responde 504 si se pasa.
            conn.readTimeout = 1_800_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true
            conn.setFixedLengthStreamingMode(body.size)
            conn.outputStream.use { out ->
                var sent = 0
                while (sent < body.size) {
                    val n = minOf(64 * 1024, body.size - sent)
                    out.write(body, sent, n)
                    sent += n
                    onProgress(SeedVcProgress(
                        SeedVcPhase.UPLOADING, sent * 100 / body.size,
                        sent.toLong(), body.size.toLong()))
                }
            }
            onProgress(SeedVcProgress(SeedVcPhase.PROCESSING, null, 0, 0))
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val total = conn.contentLengthLong
            val buf = java.io.ByteArrayOutputStream()
            var received = 0L
            stream?.use { input ->
                val chunk = ByteArray(64 * 1024)
                while (true) {
                    val n = input.read(chunk)
                    if (n < 0) break
                    buf.write(chunk, 0, n)
                    received += n
                    if (code in 200..299) onProgress(SeedVcProgress(
                        SeedVcPhase.DOWNLOADING,
                        if (total > 0) (received * 100 / total).toInt().coerceIn(0, 99) else null,
                        received, total))
                }
            }
            val text = buf.toString(Charsets.UTF_8.name())
            if (code !in 200..299) {
                val detail = OnlineEngine.extractJsonString(text, "detail")
                throw IllegalStateException(
                    tr("Seed-VC en tu servidor respondió con error {0}: {1}",
                        code, httpError(code, detail)))
            }
            val result = parseSeedVcResult(text)
            onProgress(SeedVcProgress(SeedVcPhase.DONE, 100, received, total))
            return result
        } catch (e: java.io.IOException) {
            throw IllegalStateException(
                tr("Sin conexión con tu servidor para Seed-VC. Revisa la dirección, que esté " +
                    "encendido y la misma red o Tailscale. Detalle: {0}",
                    e.message ?: e.javaClass.simpleName))
        } finally {
            conn.disconnect()
        }
    }

    // ---------------------------------------------------------------- red

    private fun request(
        base: String, token: String, method: String, path: String, body: ByteArray? = null,
    ): String {
        val conn = URL(base + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 15_000
            conn.readTimeout = 120_000
            conn.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json")
                conn.outputStream.use { it.write(body) }
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                val detail = runCatching {
                    conn.errorStream?.bufferedReader()?.readText()
                }.getOrNull()?.let { OnlineEngine.extractJsonString(it, "detail") }
                throw IllegalStateException(httpError(code, detail))
            }
            return conn.inputStream.bufferedReader().readText()
        } catch (e: java.io.IOException) {
            throw IllegalStateException(
                tr("Sin conexión con tu servidor. Revisa la dirección, que esté encendido y la misma red o Tailscale."),
            )
        } finally {
            conn.disconnect()
        }
    }

    /** Estado real del servidor + latencia medida de ida y vuelta. */
    fun fetchStatus(base: String, token: String): Pair<ServerStatus, Long> {
        val t0 = System.currentTimeMillis()
        val json = request(base, token, "GET", "/api/v1/status")
        return parseStatus(json) to (System.currentTimeMillis() - t0)
    }

    data class PhraseResult(
        val recognized: String,
        val translated: String,
        val audioWav: ByteArray?,
        val audioNote: String,
        val elapsedMs: Long,
    )

    /** Frase a tu servidor: reconoce, traduce y (si hay Piper) da voz base. */
    fun phrase(
        base: String, token: String, text: String,
        srcLang: String, dstLang: String, samples16k: FloatArray?,
    ): PhraseResult {
        val wav = samples16k?.let { OnlineEngine.wavBytes(it) }
        val json = request(
            base, token, "POST", "/api/v1/phrase",
            phraseBody(text, srcLang, dstLang, wav).toByteArray(Charsets.UTF_8),
        )
        val audioB64 = OnlineEngine.extractJsonString(json, "audio_b64") ?: ""
        val elapsed = Regex("\"elapsed_ms\"\\s*:\\s*(\\d+)").find(json)
            ?.groupValues?.get(1)?.toLongOrNull() ?: -1L
        return PhraseResult(
            recognized = OnlineEngine.extractJsonString(json, "recognized") ?: "",
            translated = OnlineEngine.extractJsonString(json, "translated")
                ?: throw IllegalStateException(tr("Tu servidor no devolvió la traducción.")),
            audioWav = if (audioB64.isEmpty()) null
            else runCatching { Base64.decode(audioB64, Base64.DEFAULT) }.getOrNull(),
            audioNote = OnlineEngine.extractJsonString(json, "audio_note") ?: "",
            elapsedMs = elapsed,
        )
    }
}
