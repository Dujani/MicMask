package com.taocrypt.micmask

/**
 * No. 51 frente A: diagnóstico por aplicación (WhatsApp / Discord / Telegram /
 * COD Mobile / llamada normal). Lógica pura, sin Android ni tr(): la sonda
 * real vive en [AppDiagProbe] y los textos en ui2/AppDiagPage (claves
 * 界面：… en es/en; el resto de idiomas cae a inglés por la cadena de I18n).
 *
 * Honestidad: aquí no se inventa ningún estado. La latencia solo existe si el
 * motor la midió en vivo; si no, queda «sin medir». El resultado de cada
 * prueba guiada lo registra el usuario (funcionó / parcial / no funcionó):
 * MicMask no puede oír lo que escucha la otra persona en la otra aplicación.
 */
object AppDiag {

    /** Destinos del diagnóstico: mismos id/paquete que [AutoAppRules.TARGETS]. */
    data class Target(val id: String, val pkg: String?)
    val TARGETS = listOf(
        Target("whatsapp", "com.whatsapp"),
        Target("discord", "com.discord"),
        Target("telegram", "org.telegram.messenger"),
        Target("cod", "com.activision.callofduty.shooter"),
        Target("llamada_normal", null),
    )
    fun target(id: String): Target? = TARGETS.firstOrNull { it.id == id }

    enum class Result(val id: String) {
        WORKED("worked"), PARTIAL("partial"), FAILED("failed");
        companion object { fun from(id: String): Result? = entries.firstOrNull { it.id == id } }
    }

    /**
     * Una prueba registrada por el usuario, con la foto del estado real en ese
     * momento (Shizuku, micrófono objetivo y latencia medida o -1 = sin medir).
     */
    data class Entry(
        val targetId: String,
        val result: Result,
        val atMs: Long,
        val latencyMs: Long,
        val shizukuId: String,
        val micId: String,
        val note: String,
    )

    const val MAX_ENTRIES = 100
    const val MAX_NOTE = 500
    const val PREF_KEY = "app_diag_v1"

    // ---------------------------------------------------------------- estado

    /**
     * Estado real de Shizuku (no del modo elegido): instalado, en marcha,
     * versión antigua, permiso, bloqueos recordados por el inyector.
     * [compatBlocked]/[shellNoRoute] son los registros existentes de
     * ShizukuCompatGate/ShellRouteGate: si están, inyectar no va a funcionar
     * aunque Shizuku responda y esté autorizado.
     */
    fun shizukuId(
        installed: Boolean, running: Boolean, preV11: Boolean, permitted: Boolean,
        compatBlocked: Boolean, shellNoRoute: Boolean,
    ): String = when {
        !installed && !running -> "not_installed"
        !running -> "not_running"
        preV11 -> "pre_v11"
        !permitted -> "not_permitted"
        compatBlocked -> "compat_blocked"
        shellNoRoute -> "shell_no_route"
        else -> "granted"
    }

    /** Modo de ejecución elegido/efectivo, aparte del estado de Shizuku. */
    fun modeId(priv: Boolean, root: Boolean, forceNormal: Boolean): String = when {
        priv -> "priv"
        forceNormal -> "normal"
        root -> "root"
        else -> "shizuku"
    }

    /**
     * Micrófono objetivo para un destino: alcance automático, seleccionado en
     * «Aplicaciones objetivo», en la lista de suministro en proceso (Zygisk),
     * ambos, o no seleccionado. La llamada normal no tiene paquete objetivo:
     * la aplicación de teléfono del sistema no se puede seleccionar.
     * [injectTokens]/[zygTokens] aceptan «paquete» y «paquete@usuario».
     */
    fun micId(pkg: String?, scopeAuto: Boolean, injectTokens: Collection<String>, zygTokens: Collection<String>): String {
        if (pkg == null) return "call_system"
        if (scopeAuto) return "auto"
        fun has(tokens: Collection<String>) = tokens.any { it.trim().substringBefore('@') == pkg }
        val sel = has(injectTokens); val zyg = has(zygTokens)
        return when {
            sel && zyg -> "selected_zygisk"
            sel -> "selected"
            zyg -> "zygisk"
            else -> "not_selected"
        }
    }

    /**
     * Latencia medida por el motor en vivo (MicInjector.perfEst, ms) solo si
     * el cambio de voz está activo y hay bloques de inferencia (perfRtf >= 0).
     * En cualquier otro caso null = sin medir; nunca se estima.
     */
    fun measuredLatencyMs(liveOn: Boolean, perfRtf: Float, perfEstMs: Long): Long? =
        if (liveOn && perfRtf >= 0f && perfEstMs > 0L) perfEstMs else null

    // ------------------------------------------------------------ persistencia

    private fun esc(s: String): String = s.replace("\\", "\\\\").replace("|", "\\p")
        .replace("\n", "\\n").replace("\r", "")

    private fun unesc(s: String): String {
        val out = StringBuilder(s.length); var i = 0
        while (i < s.length) {
            val c = s[i]
            if (c == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    'p' -> { out.append('|'); i += 2 }
                    'n' -> { out.append('\n'); i += 2 }
                    '\\' -> { out.append('\\'); i += 2 }
                    else -> { out.append(c); i++ }
                }
            } else { out.append(c); i++ }
        }
        return out.toString()
    }

    /** Nota saneada antes de guardar y antes de exportar (defensa en profundidad). */
    fun sanitizeNote(note: String): String = redact(note.trim().take(MAX_NOTE))

    fun encode(entries: List<Entry>): String = entries.takeLast(MAX_ENTRIES).joinToString("\n") { e ->
        listOf("v1", e.targetId, e.result.id, e.atMs.toString(), e.latencyMs.toString(),
            e.shizukuId, e.micId, esc(sanitizeNote(e.note))).joinToString("|")
    }

    /** Tolerante: líneas dañadas o de destinos/resultados desconocidos se saltan. */
    fun decode(text: String?): List<Entry> {
        if (text.isNullOrBlank()) return emptyList()
        return text.lineSequence().mapNotNull { line ->
            val p = line.split("|", limit = 8)
            if (p.size < 8 || p[0] != "v1") return@mapNotNull null
            val result = Result.from(p[2]) ?: return@mapNotNull null
            if (target(p[1]) == null) return@mapNotNull null
            Entry(p[1], result, p[3].toLongOrNull() ?: return@mapNotNull null,
                p[4].toLongOrNull() ?: -1L, p[5], p[6], unesc(p[7]))
        }.toList().takeLast(MAX_ENTRIES)
    }

    /** Añade una entrada (nota saneada, historial acotado). */
    fun add(entries: List<Entry>, e: Entry): List<Entry> =
        (entries + e.copy(note = sanitizeNote(e.note))).takeLast(MAX_ENTRIES)

    fun lastFor(entries: List<Entry>, targetId: String): Entry? =
        entries.lastOrNull { it.targetId == targetId }

    // ---------------------------------------------------------------- informe

    private val secretPatterns = listOf(
        // clave/valor: api_key=…, token: …, contraseña=…, authorization=…
        Regex("""(?i)\b(api[_ -]?key|access[_ -]?token|token|password|passwd|secret|clave|contraseña|authorization)\b\s*[:=]\s*\S+""")
            to "$1=[OCULTO]",
        Regex("""(?i)\bbearer\s+\S+""") to "Bearer [OCULTO]",
        // formatos conocidos de claves
        Regex("""\b(sk-[A-Za-z0-9_-]{8,}|ghp_[A-Za-z0-9]{8,}|github_pat_[A-Za-z0-9_]{8,}|xox[baprs]-[A-Za-z0-9-]{8,}|AIza[A-Za-z0-9_-]{8,})\b""")
            to "[OCULTO]",
        // hexadecimal largo (posible clave/huella): no hace falta en una nota
        Regex("""\b[0-9a-fA-F]{32,}\b""") to "[OCULTO]",
    )

    /** Oculta posibles secretos escritos por el usuario en la nota. */
    fun redact(text: String): String =
        secretPatterns.fold(text) { acc, (re, rep) -> re.replace(acc, rep) }

    /** Textos del informe ya localizados por la interfaz (tr). */
    data class Labels(
        val title: String, val generated: String, val app: String, val device: String,
        val mode: String, val shizuku: String, val live: String, val latency: String,
        val unmeasured: String, val targets: String, val installed: String,
        val notInstalled: String, val mic: String, val lastResult: String,
        val noResult: String, val history: String, val note: String, val noSecrets: String,
    )

    data class TargetLine(
        val label: String, val pkg: String?, val installed: Boolean?,
        val micText: String, val lastResultText: String?,
    )

    /**
     * Informe exportable/compartible. Solo contiene los campos pasados aquí
     * (versión, dispositivo, estados, resultados y notas saneadas): ninguna
     * clave API, token ni contraseña de MicMask se lee ni se incluye.
     */
    fun report(
        labels: Labels, generatedAt: String, appVersion: String, device: String,
        modeText: String, shizukuText: String, liveOn: Boolean, latencyMs: Long?,
        targets: List<TargetLine>, entries: List<Entry>,
        resultText: (Result) -> String, targetLabel: (String) -> String,
        formatTime: (Long) -> String,
    ): String {
        val sb = StringBuilder()
        sb.appendLine(labels.title)
        sb.appendLine("${labels.generated}: $generatedAt")
        sb.appendLine("${labels.app}: $appVersion")
        sb.appendLine("${labels.device}: $device")
        sb.appendLine("${labels.mode}: $modeText")
        sb.appendLine("${labels.shizuku}: $shizukuText")
        sb.appendLine("${labels.live}: ${if (liveOn) "ON" else "OFF"}")
        sb.appendLine("${labels.latency}: ${latencyMs?.let { "$it ms" } ?: labels.unmeasured}")
        sb.appendLine()
        sb.appendLine(labels.targets)
        for (t in targets) {
            val inst = when (t.installed) {
                true -> labels.installed; false -> labels.notInstalled; null -> "-"
            }
            sb.appendLine("- ${t.label}${t.pkg?.let { " ($it)" } ?: ""}: $inst · ${labels.mic}: ${t.micText} · " +
                "${labels.lastResult}: ${t.lastResultText ?: labels.noResult}")
        }
        sb.appendLine()
        sb.appendLine(labels.history)
        if (entries.isEmpty()) sb.appendLine("- ${labels.noResult}")
        for (e in entries.asReversed()) {
            sb.appendLine("- ${formatTime(e.atMs)} · ${targetLabel(e.targetId)} · ${resultText(e.result)} · " +
                "${labels.shizuku}: ${e.shizukuId} · ${labels.mic}: ${e.micId} · " +
                "${labels.latency}: ${if (e.latencyMs > 0) "${e.latencyMs} ms" else labels.unmeasured}")
            val note = sanitizeNote(e.note)
            if (note.isNotEmpty()) sb.appendLine("  ${labels.note}: $note")
        }
        sb.appendLine()
        sb.appendLine(labels.noSecrets)
        return sb.toString()
    }
}
