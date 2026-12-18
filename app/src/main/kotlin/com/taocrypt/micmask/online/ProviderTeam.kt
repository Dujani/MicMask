package com.taocrypt.micmask.online

/**
 * No. 34: equipo de proveedores ONLINE que se ayudan entre sí.
 * Roles por función real de su API; principal/apoyo por proveedor.
 * La cadena solo ejecuta APIs conectadas (phraseReady) con clave,
 * consentimiento y puerta de pago; lo demás se declara no conectado.
 */
object ProviderTeam {
    enum class Role { RECONOCIMIENTO, ANALISIS, TTS_CLONACION }
    enum class Slot { PRINCIPAL, APOYO }

    fun rolesOf(id: String): Set<Role> = when (id) {
        "deepgram" -> setOf(Role.RECONOCIMIENTO, Role.TTS_CLONACION)
        "openai" -> setOf(Role.RECONOCIMIENTO)
        "claude", "hume", "speechace", "behavioral" -> setOf(Role.ANALISIS)
        "assemblyai", "gladia" -> setOf(Role.RECONOCIMIENTO, Role.ANALISIS)
        "speechmatics" -> setOf(Role.RECONOCIMIENTO)
        "azure", "google", "amazon" -> setOf(Role.RECONOCIMIENTO, Role.TTS_CLONACION)
        else -> setOf(Role.TTS_CLONACION) // elevenlabs, fish, cartesia, resemble, playht, inworld
    }

    fun roleLabel(r: Role): String = when (r) {
        Role.RECONOCIMIENTO -> "Reconocimiento"
        Role.ANALISIS -> "Análisis"
        Role.TTS_CLONACION -> "TTS/clonación"
    }

    /** Serializa id=PRINCIPAL/APOYO separados por comas (persistencia). */
    fun serialize(team: Map<String, Slot>): String =
        team.entries.joinToString(",") { "${it.key}=${it.value.name}" }

    fun deserialize(s: String?): Map<String, Slot> =
        s.orEmpty().split(",").mapNotNull { part ->
            val kv = part.split("=", limit = 2)
            if (kv.size != 2) null else runCatching {
                kv[0] to Slot.valueOf(kv[1])
            }.getOrNull()
        }.toMap()

    /** Un solo principal por rol: al fijar principal, el anterior pasa a apoyo. */
    fun withSlot(team: Map<String, Slot>, id: String, slot: Slot?): Map<String, Slot> {
        val out = team.toMutableMap()
        if (slot == null) { out.remove(id); return out }
        if (slot == Slot.PRINCIPAL) {
            val roles = rolesOf(id)
            out.keys.toList().forEach { other ->
                if (other != id && out[other] == Slot.PRINCIPAL &&
                    rolesOf(other).intersect(roles).isNotEmpty()
                ) out[other] = Slot.APOYO
            }
        }
        out[id] = slot
        return out
    }

    data class Step(val providerId: String, val role: Role, val slot: Slot,
                    val runnable: Boolean, val reason: String)

    /** Plan de cadena honesto: ejecutable solo si conectado y con clave. */
    fun plan(team: Map<String, Slot>, hasKey: (String) -> Boolean): List<Step> =
        team.entries.flatMap { (id, slot) ->
            val prov = Providers.ALL.firstOrNull { it.id == id }
            rolesOf(id).map { role ->
                val runnable = prov?.phraseReady == true && hasKey(id)
                val reason = when {
                    prov == null -> "proveedor desconocido"
                    !prov.phraseReady -> "envío no conectado en la app: no se envía nada"
                    !hasKey(id) -> "sin clave guardada"
                    else -> "conectado"
                }
                Step(id, role, slot, runnable, reason)
            }
        }.sortedWith(compareBy({ it.role.ordinal }, { it.slot.ordinal }))

    /** Acuerdo A/B entre dos transcripciones: % de palabras comunes. */
    fun agreement(a: String, b: String): Int {
        fun words(s: String) = s.lowercase().split(Regex("[^\\p{L}\\p{N}]+"))
            .filter { it.isNotEmpty() }.toSet()
        val wa = words(a); val wb = words(b)
        if (wa.isEmpty() || wb.isEmpty()) return 0
        return (wa.intersect(wb).size * 100) / maxOf(wa.size, wb.size)
    }

    /** Coste estimado USD de reconocimiento con tarifa pública conocida. */
    fun sttCostUsd(id: String, seconds: Double): Double? = when (id) {
        "deepgram" -> seconds / 60.0 * 0.0043
        "openai" -> seconds / 60.0 * 0.0045
        else -> null
    }
}
