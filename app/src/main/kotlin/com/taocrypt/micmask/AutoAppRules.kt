package com.taocrypt.micmask

import android.content.Context

/**
 * AUTOMÁTICO por aplicación (fase 22): cada app y la llamada normal tienen su
 * regla de red (Automático/Local/Online/Nube) y prioridad. La llamada normal
 * es un destino propio, distinto de las apps. El bloqueo maestro y el
 * consentimiento mandan siempre: ninguna regla envía fuera sin ellos.
 */
object AutoAppRules {
    data class Target(val id: String, val label: String, val pkg: String?)
    val TARGETS = listOf(
        Target("llamada_normal", "界面：Llamada normal", null),
        Target("whatsapp", "WhatsApp", "com.whatsapp"),
        Target("discord", "Discord", "com.discord"),
        Target("telegram", "Telegram", "org.telegram.messenger"),
        Target("cod", "Call of Duty Mobile", "com.activision.callofduty.shooter"),
    )
    /** 0 Automático, 1 Local, 2 Online, 3 Nube */
    fun rule(ctx: Context, id: String) =
        ctx.getSharedPreferences("ui", 0).getInt("auto_rule_$id", 0)
    fun priority(ctx: Context, id: String) =
        ctx.getSharedPreferences("ui", 0).getInt("auto_prio_$id", 3)
    fun set(ctx: Context, id: String, rule: Int, priority: Int) {
        ctx.getSharedPreferences("ui", 0).edit()
            .putInt("auto_rule_$id", rule).putInt("auto_prio_$id", priority.coerceIn(1, 5)).apply()
    }

    /** Decisión para un destino: regla forzada si es viable; si no, AUTOMÁTICO. */
    fun decideFor(ctx: Context, id: String, blocked: Boolean, consent: Boolean,
                  hasOnlineKey: Boolean, cloudMode: String, cloudHost: String,
                  cloudConnected: Boolean, cloudLatencyMs: Long): AutoEnv.Decision {
        val auto = AutoEnv.decide(blocked, consent, hasOnlineKey, cloudMode, cloudHost,
            cloudConnected, cloudLatencyMs)
        if (blocked || !consent) return auto
        return when (rule(ctx, id)) {
            1 -> AutoEnv.Decision(AutoEnv.Choice.LOCAL, "界面：Regla de esta aplicación: LOCAL")
            2 -> if (hasOnlineKey) AutoEnv.Decision(AutoEnv.Choice.ONLINE,
                    "界面：Regla de esta aplicación: ONLINE")
                 else auto
            3 -> if (cloudMode != "sin-servidor" && cloudHost.isNotBlank() && cloudConnected)
                    AutoEnv.Decision(AutoEnv.Choice.NUBE, "界面：Regla de esta aplicación: NUBE")
                 else auto
            else -> auto
        }
    }
}
