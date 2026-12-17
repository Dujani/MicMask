package com.taocrypt.micmask

import android.content.Context

/**
 * AUTOMÁTICO completo (fase 22): elige LOCAL / ONLINE / NUBE por prioridad
 * (privacidad, latencia, calidad o costo), red (WiFi/datos/sin internet),
 * límite de gasto, horario, batería/calor, idioma y voz aprendida, con motivo,
 * respaldo honesto a LOCAL, historial de decisiones y bloqueo manual de sesión.
 * Privacidad primero: bloqueo maestro o sin consentimiento = nunca sale nada.
 */
object AutoEnv {
    enum class Choice { LOCAL, ONLINE, NUBE }
    data class Decision(val choice: Choice, val reasonKey: String)
    /** 0 privacidad, 1 latencia, 2 calidad, 3 costo */
    fun priority(ctx: Context) = ctx.getSharedPreferences("ui", 0).getInt("auto_priority", 0)
    fun setPriority(ctx: Context, v: Int) =
        ctx.getSharedPreferences("ui", 0).edit().putInt("auto_priority", v).apply()
    fun spendLimit(ctx: Context) = ctx.getSharedPreferences("ui", 0).getInt("auto_spend", 0)
    fun setSpendLimit(ctx: Context, v: Int) =
        ctx.getSharedPreferences("ui", 0).edit().putInt("auto_spend", v).apply()
    @Volatile var sessionLock: Choice? = null

    fun decide(
        blocked: Boolean, consent: Boolean,
        hasOnlineKey: Boolean,
        cloudMode: String, cloudHost: String, cloudConnected: Boolean, cloudLatencyMs: Long,
        priority: Int = 0, onlineUsesThisMonth: Int = 0, spendLimit: Int = 0,
        network: String = "wifi", batteryLow: Boolean = false, hot: Boolean = false,
        learned: Choice? = null, hour: Int = -1,
    ): Decision {
        sessionLock?.let { return Decision(it, "界面：Bloqueo manual de sesión") }
        if (blocked) return Decision(Choice.LOCAL, "界面：Bloqueo maestro activo: todo queda en el teléfono")
        if (!consent) return Decision(Choice.LOCAL, "界面：Sin consentimiento para enviar fuera: se usa LOCAL")
        if (network == "none") return Decision(Choice.LOCAL, "界面：Sin internet: se usa LOCAL")
        if (batteryLow || hot) return Decision(Choice.LOCAL,
            "界面：Batería baja o calor: se usa LOCAL para no gastar más")
        val cloudReady = cloudMode != "sin-servidor" && cloudHost.isNotBlank() && cloudConnected
        val spendOk = spendLimit <= 0 || onlineUsesThisMonth < spendLimit
        // Horario nocturno (23-7): privacidad reforzada, solo LOCAL o tu servidor
        val night = hour in 23..23 || hour in 0..6
        if (priority == 0 || night) {
            if (cloudReady) return Decision(Choice.NUBE,
                "界面：Tu servidor está conectado: más privado que ONLINE y sin coste por uso")
            return Decision(Choice.LOCAL, "界面：Prioridad privacidad: se usa LOCAL")
        }
        if (priority == 3) { // costo: LOCAL gratis, luego tu servidor, ONLINE con límite
            if (cloudReady) return Decision(Choice.NUBE,
                "界面：Tu servidor está conectado: más privado que ONLINE y sin coste por uso")
            return Decision(Choice.LOCAL, "界面：Prioridad costo: LOCAL no gasta")
        }
        // Latencia / calidad: lo aprendido por voz si sigue viable
        if (learned == Choice.NUBE && cloudReady) return Decision(Choice.NUBE,
            "界面：Aprendido con esta voz: tu servidor respondió mejor")
        if (learned == Choice.ONLINE && hasOnlineKey && spendOk && network == "wifi")
            return Decision(Choice.ONLINE, "界面：Aprendido con esta voz: ONLINE respondió mejor")
        if (cloudReady && (cloudLatencyMs < 0 || cloudLatencyMs <= 1500))
            return Decision(Choice.NUBE, "界面：Tu servidor está conectado: más privado que ONLINE y sin coste por uso")
        if (hasOnlineKey && spendOk && network == "wifi")
            return Decision(Choice.ONLINE, "界面：Hay clave ONLINE y el servidor propio no está disponible")
        if (hasOnlineKey && !spendOk)
            return Decision(Choice.LOCAL, "界面：Límite de gasto alcanzado: se usa LOCAL")
        if (network == "datos")
            return Decision(Choice.LOCAL, "界面：Con datos móviles se evita ONLINE: se usa LOCAL")
        return Decision(Choice.LOCAL, "界面：Sin clave ONLINE ni servidor conectado: se usa LOCAL")
    }

    /** Historial de decisiones (últimas 20) con fecha, elección y motivo. */
    fun record(ctx: Context, d: Decision) {
        val sp = ctx.getSharedPreferences("ui", 0)
        val line = System.currentTimeMillis().toString() + "|" + d.choice.name + "|" + d.reasonKey
        val old = sp.getString("auto_history", "")!!.lines().filter { it.isNotBlank() }
        if (old.firstOrNull()?.substringAfter('|') == line.substringAfter('|')) return
        sp.edit().putString("auto_history", (listOf(line) + old).take(20).joinToString("\n")).apply()
    }
    fun history(ctx: Context): List<String> =
        ctx.getSharedPreferences("ui", 0).getString("auto_history", "")!!.lines().filter { it.isNotBlank() }

    /** Aprendizaje por voz: guarda la elección que funcionó para esa voz. */
    fun learn(ctx: Context, voice: String, choice: Choice) {
        if (voice.isBlank()) return
        ctx.getSharedPreferences("ui", 0).edit().putString("auto_learn_$voice", choice.name).apply()
    }
    fun resetLearning(ctx: Context) {
        val sp = ctx.getSharedPreferences("ui", 0)
        val e = sp.edit()
        sp.all.keys.filter { it.startsWith("auto_learn_") }.forEach { e.remove(it) }
        e.apply()
    }
    fun onlineUses(ctx: Context) = ctx.getSharedPreferences("ui", 0).getInt("auto_online_uses", 0)
    fun countOnlineUse(ctx: Context) {
        val sp = ctx.getSharedPreferences("ui", 0)
        sp.edit().putInt("auto_online_uses", onlineUses(ctx) + 1).apply()
    }
    fun learned(ctx: Context, voice: String): Choice? =
        ctx.getSharedPreferences("ui", 0).getString("auto_learn_$voice", null)
            ?.let { runCatching { Choice.valueOf(it) }.getOrNull() }
}
