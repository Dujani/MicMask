package com.taocrypt.micmask

/**
 * AUTOMÁTICO (fase 22): elige LOCAL / ONLINE / NUBE por privacidad, latencia,
 * coste, clave y estado real del servidor. Privacidad primero: con el bloqueo
 * maestro o sin consentimiento nunca sale nada del teléfono. Fallback honesto
 * a LOCAL explicando el motivo.
 */
object AutoEnv {
    enum class Choice { LOCAL, ONLINE, NUBE }
    data class Decision(val choice: Choice, val reasonKey: String)

    fun decide(
        blocked: Boolean, consent: Boolean,
        hasOnlineKey: Boolean,
        cloudMode: String, cloudHost: String, cloudConnected: Boolean, cloudLatencyMs: Long,
    ): Decision {
        if (blocked) return Decision(Choice.LOCAL, "界面：Bloqueo maestro activo: todo queda en el teléfono")
        if (!consent) return Decision(Choice.LOCAL, "界面：Sin consentimiento para enviar fuera: se usa LOCAL")
        val cloudReady = cloudMode != "sin-servidor" && cloudHost.isNotBlank() && cloudConnected
        if (cloudReady && (cloudLatencyMs < 0 || cloudLatencyMs <= 1500))
            return Decision(Choice.NUBE, "界面：Tu servidor está conectado: más privado que ONLINE y sin coste por uso")
        if (hasOnlineKey)
            return Decision(Choice.ONLINE, "界面：Hay clave ONLINE y el servidor propio no está disponible")
        return Decision(Choice.LOCAL, "界面：Sin clave ONLINE ni servidor conectado: se usa LOCAL")
    }
}
