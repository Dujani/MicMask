package com.taocrypt.micmask

import com.taocrypt.micmask.online.ProviderTeam
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** No. 34: equipo multi-proveedor, roles, plan honesto y A/B. */
class Fase34EquipoTest {
    @Test fun rolesReales() {
        assertTrue(ProviderTeam.Role.RECONOCIMIENTO in ProviderTeam.rolesOf("deepgram"))
        assertEquals(setOf(ProviderTeam.Role.ANALISIS), ProviderTeam.rolesOf("claude"))
        assertTrue(ProviderTeam.Role.TTS_CLONACION in ProviderTeam.rolesOf("elevenlabs"))
    }
    @Test fun unPrincipalPorRolYPersistencia() {
        var team = ProviderTeam.withSlot(emptyMap(), "deepgram", ProviderTeam.Slot.PRINCIPAL)
        team = ProviderTeam.withSlot(team, "openai", ProviderTeam.Slot.PRINCIPAL)
        assertEquals(ProviderTeam.Slot.APOYO, team["deepgram"])
        assertEquals(team, ProviderTeam.deserialize(ProviderTeam.serialize(team)))
        assertTrue(ProviderTeam.withSlot(team, "openai", null).containsKey("deepgram"))
    }
    @Test fun planSoloConectadosConClave() {
        val team = mapOf("deepgram" to ProviderTeam.Slot.PRINCIPAL,
            "elevenlabs" to ProviderTeam.Slot.APOYO)
        val plan = ProviderTeam.plan(team) { it == "deepgram" }
        assertTrue(plan.first { it.providerId == "deepgram" }.runnable)
        assertFalse(plan.first { it.providerId == "elevenlabs" }.runnable)
    }
    @Test fun acuerdoYCoste() {
        assertEquals(100, ProviderTeam.agreement("hola mundo", "hola mundo"))
        assertEquals(0, ProviderTeam.agreement("hola", "adios"))
        assertTrue((ProviderTeam.sttCostUsd("deepgram", 60.0) ?: 0.0) > 0.0)
        assertEquals(null, ProviderTeam.sttCostUsd("claude", 60.0))
    }
}
