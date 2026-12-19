package com.taocrypt.micmask.online

import android.content.Context
import com.taocrypt.micmask.tr
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom

/**
 * No. 44: motor FreeLLMAPI interno (tashfeenahmed/freellmapi, MIT) dentro
 * de MicMask. Sin URL ni clave que escribir: la cuenta local del motor y
 * su clave unificada se generan automáticamente en el teléfono y viven
 * cifradas (OnlineEngine/Keystore), nunca en pantalla, chat ni logs.
 * Al activar el interruptor se detectan los agentes desde las claves ya
 * guardadas en Online y se sincronizan en el motor; si un agente agota
 * tokens/cuota (429/5xx), el propio motor pasa al siguiente agente/modelo.
 * No crea cuota: suma los niveles gratuitos de las claves del usuario.
 * Audio no conectado: el reconocimiento sigue con el proveedor elegido.
 */
object FreeLlmApi {
    const val PROVIDER_ID = "freellmapi"
    private const val BASE = FreeLlmEngineService.BASE
    private const val EMAIL_LOCAL = "micmask@example.com"

    /** Proveedor MicMask -> plataforma FreeLLMAPI (solo LLM compatibles). */
    val PLATFORM_BY_PROVIDER = mapOf(
        "openai" to "openai",
        "claude" to "anthropic",
        "google" to "google",
    )

    /** Plataforma sugerida por prefijo de clave; "" si ambiguo. */
    fun detectPlatform(key: String): String {
        val k = key.trim()
        return when {
            k.startsWith("sk-ant-") -> "anthropic"
            k.startsWith("sk-or-") -> "openrouter"
            k.startsWith("sk-proj-") -> "openai"
            k.startsWith("gsk_") -> "groq"
            k.startsWith("AIza") -> "google"
            k.startsWith("hf_") -> "huggingface"
            k.startsWith("xai-") -> "xai"
            k.startsWith("pplx-") -> "perplexity"
            k.startsWith("nvapi-") -> "nvidia"
            k.startsWith("csk-") -> "cerebras"
            k.startsWith("fw_") -> "fireworks"
            k.startsWith("ghp_") || k.startsWith("github_pat_") -> "github"
            else -> ""
        }
    }

    data class AgentKey(val platform: String, val key: String, val label: String)

    /** No. 45: tipo de servidor del Panel de control (persistido). */
    enum class ServerType { ONLINE, ANDROID, HIBRIDO;
        companion object { fun fromStored(v: String?) = entries.firstOrNull { it.name == v } ?: ONLINE }
    }
    /** Solo ONLINE e HÍBRIDO dejan participar agentes API con clave propia. */
    fun onlineAgentsParticipate(t: ServerType) = t != ServerType.ANDROID
    /** IA local Android: sin runtime/modelo local conectado en MicMask. */
    fun androidLocalReady() = false

    data class Catalog(val endpoints: Int, val providers: Int)
    /**
     * Catálogo del repositorio/motor (proveedores/endpoints/modelos
     * listados) NO es agentes utilizables: sin clave compatible guardada
     * en Online de MicMask no dan tokens ni chat. Nunca claves ajenas.
     */
    fun parseCatalog(json: String): Catalog {
        val endpoints = Regex("\"id\"\\s*:\\s*(?:\\d+|\"[^\"]+\")").findAll(json).count()
        val providers = Regex("\"platform\"\\s*:\\s*\"([^\"]+)\"").findAll(json)
            .map { it.groupValues[1] }.distinct().count()
        return Catalog(endpoints, providers)
    }
    /**
     * No. 45: proveedores sin clave del motor embebido (verificado en el
     * bundle: Kilo 200 req/h por IP anónimo, Pollinations, LLM7, OVH y
     * AI Horde). Se auto-registran con el sentinel interno "no-key" del
     * propio motor; no es clave de nadie ni del usuario.
     */
    val KEYLESS_PLATFORMS = listOf("kilo", "pollinations", "llm7", "ovh", "aihorde")
    const val KEYLESS_SENTINEL = "no-key"
    fun keylessPlan(): List<AgentKey> = KEYLESS_PLATFORMS.map {
        AgentKey(it, KEYLESS_SENTINEL, "micmask-keyless-$it") }
    /** Utilizables = agentes con clave propia; catálogo aparte. */
    fun usableProviders(agents: List<String>) = agents.distinct().size
    fun formatUptime(totalSec: Long): String {
        val s = totalSec.coerceAtLeast(0)
        return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    }

    /**
     * Plan de sincronización puro: de las claves guardadas en Online
     * (proveedor -> clave, sin registrarlas) a agentes del motor.
     * Sin claves compatibles devuelve lista vacía (estado honesto).
     */
    fun planAgents(stored: Map<String, String>): List<AgentKey> {
        val out = LinkedHashMap<String, AgentKey>()
        for ((provider, key) in stored) {
            if (key.isBlank() || provider == PROVIDER_ID) continue
            val platform = PLATFORM_BY_PROVIDER[provider]
                ?: detectPlatform(key).ifEmpty { null } ?: continue
            // Varias claves por plataforma: etiqueta por proveedor origen.
            out["$platform|$provider"] = AgentKey(platform, key.trim(), "micmask-$provider")
        }
        return out.values.toList()
    }

    fun chatBody(model: String, system: String, user: String): String =
        "{\"model\":\"" + OnlineEngine.jsonEscape(model.ifBlank { "auto" }) +
        "\",\"temperature\":0,\"messages\":[{\"role\":\"system\",\"content\":\"" +
        OnlineEngine.jsonEscape(system) +
        "\"},{\"role\":\"user\",\"content\":\"" +
        OnlineEngine.jsonEscape(user) + "\"}]}"

    fun parseModelIds(json: String): List<String> =
        Regex("\"id\"\\s*:\\s*\"([^\"]+)\"").findAll(json)
            .map { it.groupValues[1] }.distinct().toList()

    /** Modelo/agente real que reporta la respuesta; "" si no lo reporta. */
    fun parseUsedModel(json: String): String =
        OnlineEngine.extractJsonString(json, "model")?.trim().orEmpty()

    fun httpError(code: Int): String = when (code) {
        401, 403 -> tr("El motor FreeLLMAPI interno rechazó la sesión automática ({0}). Desactiva y vuelve a activarlo.", code)
        404 -> tr("El motor FreeLLMAPI interno no encontró el modelo (404).")
        429 -> tr("Todos tus agentes FreeLLMAPI alcanzaron su límite gratuito (429). Espera o añade otra clave en Online.")
        in 500..599 -> tr("El motor FreeLLMAPI interno falló ({0}). Revisa que tus claves de Online sigan válidas.", code)
        else -> tr("FreeLLMAPI interno respondió con error {0}.", code)
    }

    // ---- HTTP local (solo 127.0.0.1) ----

    private data class Resp(val code: Int, val body: String, val cookie: String?)

    private fun request(method: String, path: String, body: String? = null,
                        bearer: String? = null, cookie: String? = null,
                        readTimeoutMs: Int = 30_000): Resp {
        val conn = URL(BASE + path).openConnection() as HttpURLConnection
        try {
            conn.requestMethod = method
            conn.connectTimeout = 10_000
            conn.readTimeout = readTimeoutMs
            conn.setRequestProperty("Accept", "application/json")
            if (!bearer.isNullOrEmpty()) conn.setRequestProperty("Authorization", "Bearer $bearer")
            if (!cookie.isNullOrEmpty()) conn.setRequestProperty("Cookie", cookie)
            if (body != null) {
                conn.setRequestProperty("Content-Type", "application/json")
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code >= 400) conn.errorStream else conn.inputStream
            val text = stream?.use { String(it.readBytes(), Charsets.UTF_8) } ?: ""
            val setCookie = conn.headerFields.entries
                .firstOrNull { it.key?.equals("Set-Cookie", true) == true }
                ?.value?.joinToString("; ") { it.substringBefore(';').trim() }
            return Resp(code, text, setCookie)
        } catch (e: java.io.IOException) {
            throw IllegalStateException(tr(
                "El motor FreeLLMAPI interno no responde. Desactiva y vuelve a activarlo."))
        } finally { conn.disconnect() }
    }

    @Volatile private var sessionToken: String? = null
    @Volatile private var sessionCookie: String? = null
    @Volatile private var unifiedKey: String? = null

    fun resetSession() { sessionToken = null; sessionCookie = null; unifiedKey = null }

    private fun jsonField(json: String, vararg names: String): String? =
        names.firstNotNullOfOrNull { OnlineEngine.extractJsonString(json, it) }

    /** Cuenta local automática: contraseña generada y guardada cifrada. */
    @Synchronized
    private fun ensureSession(ctx: Context) {
        if (sessionToken != null || sessionCookie != null) return
        val status = request("GET", "/api/auth/status")
        check(status.code in 200..299) { httpError(status.code) }
        val needsSetup = status.body.contains("\"needsSetup\":true") ||
            status.body.contains("\"needs_setup\":true")
        val eng = OnlineEngine
        if (needsSetup) {
            val password = generatePassword()
            // Guardar antes de crear la cuenta, cifrada con Keystore.
            eng.saveKey(ctx, "freellmapi-motor-pass", password)
            val r = request("POST", "/api/auth/setup",
                "{\"email\":\"$EMAIL_LOCAL\",\"password\":\"" +
                    OnlineEngine.jsonEscape(password) + "\"}")
            check(r.code in 200..299) { httpError(r.code) }
            saveSession(r)
            if (sessionToken == null && sessionCookie == null) login(password)
        } else {
            val password = eng.loadKey(ctx, "freellmapi-motor-pass")
                ?: throw IllegalStateException(tr(
                    "El motor interno ya estaba configurado sin credenciales guardadas. Borra los datos de la aplicación para reconfigurarlo."))
            login(password)
        }
    }

    private fun login(password: String) {
        val r = request("POST", "/api/auth/login",
            "{\"email\":\"$EMAIL_LOCAL\",\"password\":\"" +
                OnlineEngine.jsonEscape(password) + "\"}")
        check(r.code in 200..299) { httpError(r.code) }
        saveSession(r)
        check(sessionToken != null || sessionCookie != null) {
            tr("El motor interno no devolvió sesión automática.")
        }
    }

    private fun saveSession(r: Resp) {
        sessionToken = jsonField(r.body, "token", "sessionToken", "accessToken",
            "access_token", "authToken", "jwt")
        if (!r.cookie.isNullOrEmpty()) sessionCookie = r.cookie
    }

    private fun generatePassword(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789!#$%&*+-=?"
        val rnd = SecureRandom()
        return buildString { repeat(32) { append(alphabet[rnd.nextInt(alphabet.length)]) } }
    }

    private fun authed(ctx: Context, method: String, path: String,
                       body: String? = null): Resp {
        ensureSession(ctx)
        var r = request(method, path, body, sessionToken, sessionCookie)
        if (r.code == 401) {
            resetSession(); ensureSession(ctx)
            r = request(method, path, body, sessionToken, sessionCookie)
        }
        return r
    }

    /** Clave unificada interna automática (solo memoria, nunca visible). */
    private fun unified(ctx: Context): String {
        unifiedKey?.let { return it }
        val r = authed(ctx, "GET", "/api/settings/api-key")
        check(r.code in 200..299) { httpError(r.code) }
        val key = jsonField(r.body, "apiKey", "api_key", "key")
            ?: throw IllegalStateException(tr("El motor interno no devolvió su clave automática."))
        unifiedKey = key
        return key
    }

    data class SyncResult(val agents: List<String>, val models: List<String>,
                          val catalog: Catalog = Catalog(0, 0),
                          val keylessAgents: List<String> = emptyList(),
                          val keyAgents: List<String> = emptyList())

    /**
     * Sincroniza agentes desde las claves guardadas en Online y detecta
     * modelos reales. Idempotente: borra claves micmask-* anteriores del
     * motor y registra las actuales. Sin claves compatibles, agents vacío.
     */
    fun syncAgents(ctx: Context, includeOnline: Boolean = true): SyncResult {
        val eng = OnlineEngine
        val stored = Providers.ALL.mapNotNull { p ->
            eng.loadKey(ctx, p.id)?.let { p.id to it }
        }.toMap()
        val plan = if (includeOnline) planAgents(stored) else emptyList()
        // Limpiar registros anteriores creados por MicMask.
        val existing = authed(ctx, "GET", "/api/keys")
        if (existing.code in 200..299) {
            Regex("\"id\"\\s*:\\s*(\\d+)[^}]*\"label\"\\s*:\\s*\"micmask-[^\"]*\"")
                .findAll(existing.body).forEach { m ->
                    runCatching { authed(ctx, "DELETE", "/api/keys/" + m.groupValues[1]) }
                }
            Regex("\"label\"\\s*:\\s*\"micmask-[^\"]*\"[^}]*\"id\"\\s*:\\s*(\\d+)")
                .findAll(existing.body).forEach { m ->
                    runCatching { authed(ctx, "DELETE", "/api/keys/" + m.groupValues[1]) }
                }
        }
        val agents = mutableListOf<String>()
        val keylessAgents = mutableListOf<String>()
        if (includeOnline) for (agent in keylessPlan()) {
            val body = "{\"platform\":\"" + OnlineEngine.jsonEscape(agent.platform) +
                "\",\"apiKey\":\"" + KEYLESS_SENTINEL +
                "\",\"label\":\"" + OnlineEngine.jsonEscape(agent.label) + "\"}"
            val r = authed(ctx, "POST", "/api/keys", body)
            if (r.code in 200..299) { agents += agent.platform; keylessAgents += agent.platform }
        }
        val keyAgents = mutableListOf<String>()
        for (agent in plan) {
            val body = "{\"platform\":\"" + OnlineEngine.jsonEscape(agent.platform) +
                "\",\"apiKey\":\"" + OnlineEngine.jsonEscape(agent.key) +
                "\",\"label\":\"" + OnlineEngine.jsonEscape(agent.label) + "\"}"
            val r = authed(ctx, "POST", "/api/keys", body)
            if (r.code in 200..299) { agents += agent.platform; keyAgents += agent.platform }
        }
        val models = if (agents.isEmpty()) emptyList() else listModels(ctx)
        // Catálogo listado por el motor: informativo, no utilizable sin clave.
        val catalog = runCatching {
            val r = authed(ctx, "GET", "/api/models")
            if (r.code in 200..299) parseCatalog(r.body) else Catalog(0, 0)
        }.getOrDefault(Catalog(0, 0))
        return SyncResult(agents.distinct(), models, catalog,
            keylessAgents.distinct(), keyAgents.distinct())
    }

    fun listModels(ctx: Context): List<String> {
        val r = request("GET", "/v1/models", bearer = unified(ctx))
        check(r.code in 200..299) { httpError(r.code) }
        return parseModelIds(r.body)
    }

    data class ChatResult(val text: String, val usedModel: String,
                          val provider: String = "", val totalTokens: Int = 0)
    fun parseProvider(json: String): String =
        (OnlineEngine.extractJsonString(json, "provider")
            ?: OnlineEngine.extractJsonString(json, "platform"))?.trim().orEmpty()
    fun parseTotalTokens(json: String): Int =
        Regex("\"total_tokens\"\\s*:\\s*(\\d+)").find(json)
            ?.groupValues?.get(1)?.toIntOrNull() ?: 0

    /** Chat con failover del motor: 429/cuota pasa solo al siguiente agente. */
    fun chat(ctx: Context, model: String, system: String, user: String): ChatResult {
        var r = request("POST", "/v1/chat/completions",
            chatBody(model, system, user), bearer = unified(ctx), readTimeoutMs = 120_000)
        if (r.code == 401) {
            unifiedKey = null
            r = request("POST", "/v1/chat/completions",
                chatBody(model, system, user), bearer = unified(ctx), readTimeoutMs = 120_000)
        }
        check(r.code in 200..299) { httpError(r.code) }
        val text = OnlineEngine.extractJsonString(r.body, "content")?.trim()
            ?: throw IllegalStateException(tr("FreeLLMAPI interno no devolvió texto."))
        return ChatResult(text, parseUsedModel(r.body), parseProvider(r.body),
            parseTotalTokens(r.body))
    }

    fun translate(ctx: Context, model: String, text: String,
                  srcLang: String, dstLang: String): ChatResult =
        chat(ctx, model,
            "Translate the user text from $srcLang to $dstLang. " +
            "Reply with only the translation, no quotes, no explanation.", text)

    fun analyze(ctx: Context, model: String, text: String): ChatResult =
        chat(ctx, model,
            "Analiza esta transcripción de voz en español: acento probable " +
            "(con cautela), pronunciación descrita, expresividad y ajustes " +
            "recomendados para clonación. Responde en español, breve y en lista.", text)

    /** Espera a que el motor responda /api/ping (arranque automático). */
    fun waitReady(timeoutMs: Long = 60_000): Boolean {
        val inicio = System.currentTimeMillis()
        while (System.currentTimeMillis() - inicio < timeoutMs) {
            if (FreeLlmEngineService.ping()) return true
            if (FreeLlmEngineService.estado == "ERROR") return false
            Thread.sleep(1000)
        }
        return FreeLlmEngineService.ping()
    }
}
