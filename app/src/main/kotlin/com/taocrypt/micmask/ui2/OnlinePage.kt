package com.taocrypt.micmask.ui2

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.app.ActivityManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taocrypt.micmask.AudioFormats
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.Recorder
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.tts.TtsFlowState
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Entorno ONLINE (fase 8): Deepgram y OpenAI, ambos seleccionables.
 * Bloqueado por defecto; tu clave se guarda cifrada en el teléfono y el
 * audio solo se envía con tu consentimiento explícito de la sesión.
 */
@Composable
internal fun OnlinePage(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val on by vm.online.collectAsStateWithLifecycle()
    val t2 by vm.tts2.collectAsStateWithLifecycle()
    val recorder = remember { Recorder(ctx) }
    val recState by recorder.state.collectAsStateWithLifecycle()
    val clip = remember { ClipPlayer() }
    var msg by remember { mutableStateOf<String?>(null) }
    var keyInput by remember { mutableStateOf("") }
    DisposableEffect(Unit) { onDispose { recorder.release(); clip.stop() } }
    LaunchedEffect(Unit) { vm.onRefresh(); vm.tts2Refresh() }

    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) msg = recorder.start() else vm.toast(tr("没有麦克风权限，无法录音"))
    }
    val busy = on.busy.isNotEmpty()
    val providerName = com.taocrypt.micmask.online.Providers.byId(on.provider).name

    fun langName(code: String): String = when (code) {
        "auto" -> tr("Automático"); "es" -> tr("Español"); "en" -> tr("Inglés")
        "pt" -> tr("Portugués"); "fr" -> tr("Francés"); "de" -> tr("Alemán")
        "it" -> tr("Italiano"); "ja" -> tr("Japonés"); "zh" -> tr("Chino")
        else -> code
    }

    @Composable
    fun Chip(label: String, selected: Boolean, onClick: () -> Unit) {
        Box(
            Modifier.clip(persShape())
                .background(
                    if (selected) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.secondaryContainer,
                )
                .clickable(enabled = !busy) { onClick() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label, fontSize = persFontSize(14f),
                fontWeight = if (selected) persFontWeight(FontWeight.SemiBold) else persFontWeight(FontWeight.Normal),
                color = if (selected) MiuixTheme.colorScheme.onPrimary
                else MiuixTheme.colorScheme.onSecondaryContainer,
            )
        }
    }

    // No. 45: Panel de control FreeLLMAPI con datos reales del motor interno.
    @Composable
    fun Gauge(label: String, pct: Int?, detail: String, proximamente: Boolean) {
        Column(horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 4.dp)) {
            Box(contentAlignment = Alignment.Center) {
                val track = MiuixTheme.colorScheme.secondaryContainer
                val arc = MiuixTheme.colorScheme.primary
                Canvas(Modifier.padding(2.dp).size(96.dp)) {
                    drawArc(track, 135f, 270f, false,
                        style = Stroke(width = 10f))
                    if (pct != null) drawArc(arc, 135f, 270f * pct.coerceIn(0, 100) / 100f,
                        false, style = Stroke(width = 10f))
                }
                Text(if (pct != null) "$pct %" else "—", fontSize = persFontSize(17f),
                    fontWeight = persFontWeight(FontWeight.SemiBold))
            }
            Text(label, fontSize = persFontSize(14f),
                fontWeight = persFontWeight(FontWeight.SemiBold))
            Text(detail, fontSize = persFontSize(11f), color = Dim)
            if (proximamente) Text(tr("PRÓXIMAMENTE"), fontSize = persFontSize(11f),
                color = Color(0xFFE5484D), fontWeight = persFontWeight(FontWeight.SemiBold))
        }
    }

    @Composable
    fun FreeLlmPanel() {
        var tick by remember { mutableStateOf(0) }
        var pingMs by remember { mutableStateOf(-1L) }
        var cpuPct by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(on.freeLlmOn) {
            var lastCpu = android.os.Process.getElapsedCpuTime()
            var lastWall = android.os.SystemClock.elapsedRealtime()
            while (true) {
                kotlinx.coroutines.delay(1000)
                tick++
                if (on.freeLlmOn) {
                    pingMs = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        com.taocrypt.micmask.online.FreeLlmEngineService.pingMs() }
                    val cpu = android.os.Process.getElapsedCpuTime()
                    val wall = android.os.SystemClock.elapsedRealtime()
                    val cores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
                    if (wall > lastWall) cpuPct =
                        (((cpu - lastCpu).toFloat() / (wall - lastWall)) / cores * 100)
                            .toInt().coerceIn(0, 100)
                    lastCpu = cpu; lastWall = wall
                } else { pingMs = -1L; cpuPct = null }
            }
        }
        val estadoMotor = if (!on.freeLlmOn) "DETENIDO"
            else com.taocrypt.micmask.online.FreeLlmEngineService.estado
        val mem = remember(tick) {
            val am = ctx.getSystemService(ActivityManager::class.java)
            val mi = ActivityManager.MemoryInfo(); am?.getMemoryInfo(mi); mi }
        val ramPct = if (mem.totalMem > 0)
            ((mem.totalMem - mem.availMem) * 100 / mem.totalMem).toInt() else null
        val ramGb = "%.1f / %.1f GB".format(
            (mem.totalMem - mem.availMem) / 1073741824.0, mem.totalMem / 1073741824.0)
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(tr("Panel de control"), fontSize = persFontSize(20f),
                    fontWeight = persFontWeight(FontWeight.SemiBold))
                Text(tr("Gestiona tu servidor local y tus modelos de IA en un solo lugar"),
                    fontSize = persFontSize(11f), color = Dim)
            }
            Chip("v" + com.taocrypt.micmask.BuildConfig.VERSION_NAME
                .substringAfterLast("es."), false) {}
        }
        Spacer(Modifier.height(8.dp))
        Text(tr("Servidor local"), fontSize = persFontSize(11f), color = Dim)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("FreeLLMAPI", fontSize = persFontSize(20f),
                fontWeight = persFontWeight(FontWeight.SemiBold),
                modifier = Modifier.weight(1f))
            Chip(tr(estadoMotor), estadoMotor == "ACTIVO") {}
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Box(Modifier.weight(1f)) {
                Gauge("CPU", cpuPct,
                    if (cpuPct != null) tr("proceso MicMask") else tr("sin datos"),
                    cpuPct == null)
            }
            Box(Modifier.weight(1f)) { Gauge("RAM", ramPct, ramGb, false) }
        }
        Spacer(Modifier.height(8.dp))
        Text(tr("Servidor local online"), fontSize = persFontSize(14f),
            fontWeight = persFontWeight(FontWeight.SemiBold))
        Text("http://127.0.0.1:3217/v1", fontSize = persFontSize(14f),
            color = MiuixTheme.colorScheme.primary)
        Text(when {
            !on.freeLlmOn -> tr("Sin iniciar")
            on.freeLlmAgents.isEmpty() -> tr("Sin agentes utilizables todavía")
            else -> tr("Agentes utilizables detectados")
        }, fontSize = persFontSize(11f), color = Dim)
        Text(tr("Tiempo activo {0}",
            com.taocrypt.micmask.online.FreeLlmApi.formatUptime(
                com.taocrypt.micmask.online.FreeLlmEngineService.tiempoActivoSeg())),
            Modifier.padding(top = 4.dp), fontSize = persFontSize(14f))
        Text(tr("{0} peticiones al motor", on.freeLlmRequests),
            fontSize = persFontSize(14f))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
Chip(if (pingMs >= 0) tr("Red {0} ms", pingMs) else tr("Red sin datos"),
                false) {}
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Tipo de servidor"), fontSize = persFontSize(17f),
                fontWeight = persFontWeight(FontWeight.SemiBold),
                modifier = Modifier.weight(1f))
            Text(tr("Cambiar"), fontSize = persFontSize(14f),
                color = MiuixTheme.colorScheme.primary)
        }
        val tipo = on.freeLlmServerType
        @Composable
        fun RowScope.ServerCard(id: String, titulo: String, subtitulo: String,
                       detalle: String, proximamente: Boolean) {
            val sel = tipo == id
            Box(Modifier.weight(1f).clip(persShape())
                .background(if (sel) MiuixTheme.colorScheme.primaryContainer
                    else MiuixTheme.colorScheme.secondaryContainer)
                .border(if (sel) 2.dp else 1.dp,
                    if (sel) MiuixTheme.colorScheme.primary else Dim, persShape())
                .clickable(enabled = !busy) { vm.onSetFreeLlmServerType(id) }
                .padding(8.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (sel) "✓" else "○", fontSize = persFontSize(17f),
                        color = MiuixTheme.colorScheme.primary)
                    Text(tr(titulo), fontSize = persFontSize(11f),
                        fontWeight = persFontWeight(FontWeight.SemiBold))
                    Text(tr(subtitulo), fontSize = persFontSize(11f),
                        color = MiuixTheme.colorScheme.primary)
                    if (proximamente) Text(tr("PRÓXIMAMENTE"),
                        fontSize = persFontSize(11f), color = Color(0xFFE5484D),
                        fontWeight = persFontWeight(FontWeight.SemiBold))
                    Text(tr(detalle), fontSize = persFontSize(11f), color = Dim)
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ServerCard("ONLINE", "Servidor local", "online",
                if (on.freeLlmAgents.isEmpty()) "Sin claves conectadas"
                else "Agentes con tu clave", false)
            ServerCard("ANDROID", "Servidor local", "Android",
                "Sin IA local instalada", true)
            ServerCard("HIBRIDO", "Servidor híbrido", "Online ahora",
                "Local aún no conectado", true)
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Familia Endpoints"), fontSize = persFontSize(17f),
                fontWeight = persFontWeight(FontWeight.SemiBold),
                modifier = Modifier.weight(1f))
            Text(tr("{0} modelos utilizables", on.freeLlmModels.size),
                fontSize = persFontSize(11f), color = Dim)
        }
        Text(tr("Catálogo del repositorio: {0} endpoints conocidos y {1} proveedores listados. Son catálogo, no agentes utilizables: sin tu clave compatible guardada en Online no dan tokens ni chat.",
            on.freeLlmCatalogEndpoints, on.freeLlmCatalogProviders),
            Modifier.padding(top = 4.dp), fontSize = persFontSize(11f), color = Dim)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Column(Modifier.weight(1f).clip(persShape())
                .background(MiuixTheme.colorScheme.secondaryContainer).padding(12.dp)) {
                Text(tr("Endpoints"), fontSize = persFontSize(14f),
                    fontWeight = persFontWeight(FontWeight.SemiBold))
                Text("/v1/chat/completions · /v1/models",
                    fontSize = persFontSize(14f), color = Dim)
                Text(tr("Rutas del motor interno"),
                    fontSize = persFontSize(11f), color = Dim)
            }
            Column(Modifier.weight(1f).clip(persShape())
                .background(MiuixTheme.colorScheme.secondaryContainer).padding(12.dp)) {
                Text(tr("Agentes utilizables"), fontSize = persFontSize(14f),
                    fontWeight = persFontWeight(FontWeight.SemiBold))
                Text(on.freeLlmAgents.size.toString(), fontSize = persFontSize(20f),
                    fontWeight = persFontWeight(FontWeight.SemiBold))
                Text(tr("Sin clave: {0}", on.freeLlmKeylessAgents.joinToString()
                    .ifEmpty { tr("ninguno") }),
                    fontSize = persFontSize(11f), color = Dim)
                Text(tr("Con tu clave: {0}", on.freeLlmKeyAgents.joinToString()
                    .ifEmpty { tr("sin configurar") }),
                    fontSize = persFontSize(11f), color = Dim)
            }
        }
    }


    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .navigationBarsPadding().padding(bottom = 24.dp),
    ) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()
        Text(
            tr("Habla o escribe una frase y el proveedor elegido la reconoce y traduce; se lee con tu voz clonada. Tu audio y tu texto salen del teléfono solo si desbloqueas y consientes. Precios públicos verificados el 2026-12-16; pueden cambiar."),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = persFontSize(14f), color = Dim,
        )

        // ---- Bloqueo maestro de externos ----
        SmallTitle(tr("Servicios externos"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column {
                SwitchPreference(
                    checked = on.blocked,
                    onCheckedChange = { vm.onSetBlocked(it) },
                    title = tr("Bloquear servicios externos"),
                    summary = if (on.blocked) {
                        tr("Bloqueado: ONLINE no envía nada, ni audio ni clave.")
                    } else {
                        tr("Desbloqueado: ONLINE puede conectar con el proveedor elegido.")
                    },
                )
                SwitchPreference(
                    checked = on.consent,
                    onCheckedChange = { vm.onSetConsent(it) },
                    title = tr("Consiento enviar mi audio"),
                    summary = tr("Un solo consentimiento compartido con NUBE: vale para tu proveedor ONLINE y tu servidor NUBE. Se retira al bloquear o cerrar la aplicación."),
                )
            }
        }

        // ---- Catálogo de proveedores Online (No. 23) ----
        SmallTitle(tr("Proveedor ONLINE"))
        Text(tr("Tarjetas con función real de su API, gratuito/cuota y precio orientativo. Tu clave se guarda cifrada por proveedor; antes de pagar, la aplicación se detiene y pregunta."),
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = persFontSize(14f), color = Dim)
        com.taocrypt.micmask.online.Providers.ALL.forEach { prov ->
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(prov.name, fontSize = persFontSize(17f),
                                fontWeight = if (on.provider == prov.id) persFontWeight(FontWeight.SemiBold) else persFontWeight(FontWeight.Normal))
                            Text(tr(prov.functionKey), fontSize = persFontSize(14f), color = Dim)
                        }
                        Text(
                            if (on.providerKeys[prov.id] == true) tr("Con clave") else tr("Sin clave"),
                            fontSize = persFontSize(14f),
                            color = if (on.providerKeys[prov.id] == true)
                                MiuixTheme.colorScheme.primary else Dim)
                    }
                    Text(tr(prov.freeKey), fontSize = persFontSize(14f), color = Dim,
                        modifier = Modifier.padding(top = 6.dp))
                    Text(tr(prov.priceKey), fontSize = persFontSize(14f), color = Dim)
                    if (prov.noteKey.isNotEmpty())
                        Text(tr(prov.noteKey), fontSize = persFontSize(11f), color = Dim)
                    if (prov.id == "claude") {
                        Spacer(Modifier.height(8.dp))
                        // No. 34: modelos detectados vía API; sin clave, conocidos.
                        val models = if (on.claudeModels.isNotEmpty())
                            on.claudeModels.map { it to it.removePrefix("claude-")
                                .replace('-', ' ').replaceFirstChar { c -> c.uppercase() } }
                        else com.taocrypt.micmask.online.Providers.CLAUDE_MODELS
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            models.chunked(3).forEach { row ->
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    row.forEach { (id, label) ->
                                        Chip(label, on.claudeModel == id) { vm.onSetClaudeModel(id) }
                                    }
                                }
                            }
                        }
                        Text(if (on.claudeModels.isNotEmpty())
                                tr("Modelos detectados vía API el {0}.", on.claudeModelsDate)
                            else tr("Modelos conocidos; al guardar tu clave se detectan los disponibles de verdad."),
                            Modifier.padding(top = 6.dp), fontSize = persFontSize(11f), color = Dim)
                    }
                    if (prov.id == "deepgram" && on.provider == "deepgram") {
                        Spacer(Modifier.height(8.dp))
                        Text(tr("Voz base Aura-2"), fontSize = persFontSize(14f), color = Dim)
                        Row(Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip(tr("Femenina"), on.feminine) { vm.onSetFeminine(true) }
                            Chip(tr("Masculina"), !on.feminine) { vm.onSetFeminine(false) }
                        }
                    }
                    // No. 34 equipo: rol real + principal/apoyo, selección múltiple.
                    Spacer(Modifier.height(8.dp))
                    Text(tr("Equipo: {0}", com.taocrypt.micmask.online.ProviderTeam
                        .rolesOf(prov.id).joinToString(" + ") {
                            tr(com.taocrypt.micmask.online.ProviderTeam.roleLabel(it)) } +
                        if (prov.phraseReady) "" else " · " +
                            tr("envío no conectado: no se envía nada")),
                        fontSize = persFontSize(11f), color = Dim)
                    Row(Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip(tr("Principal"),
                            on.team[prov.id] == com.taocrypt.micmask.online.ProviderTeam.Slot.PRINCIPAL) {
                            vm.onSetTeamSlot(prov.id,
                                com.taocrypt.micmask.online.ProviderTeam.Slot.PRINCIPAL) }
                        Chip(tr("Apoyo"),
                            on.team[prov.id] == com.taocrypt.micmask.online.ProviderTeam.Slot.APOYO) {
                            vm.onSetTeamSlot(prov.id,
                                com.taocrypt.micmask.online.ProviderTeam.Slot.APOYO) }
                        if (on.team.containsKey(prov.id))
                            Chip(tr("Quitar"), false) { vm.onSetTeamSlot(prov.id, null) }
                    }
                    // No. 46 (A44): un solo mecanismo — el Principal del
                    // equipo es el proveedor seleccionado; sin botón aparte.
                    if (on.provider == prov.id) {
                        Spacer(Modifier.height(8.dp))
                        Text(tr("Proveedor principal actual"), fontSize = persFontSize(14f),
                            color = MiuixTheme.colorScheme.primary)
                    }
                    if (on.providerKeys[prov.id] == true) {
                        var askDelete by androidx.compose.runtime.remember(prov.id) {
                            androidx.compose.runtime.mutableStateOf(false) }
                        Row(Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(tr("Probar conexión"),
                                onClick = { vm.onTestConnection(prov.id) },
                                enabled = !busy && !on.blocked, modifier = Modifier.weight(1f))
                            TextButton(tr("Borrar clave"),
                                onClick = { askDelete = true },
                                enabled = !busy, modifier = Modifier.weight(1f))
                        }
                        if (askDelete) Row(Modifier.padding(top = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("¿Borrar la clave de {0}?", prov.name),
                                Modifier.weight(1f), fontSize = persFontSize(14f),
                                color = Color(0xFFE5484D))
                            TextButton(tr("Borrar"), onClick = {
                                askDelete = false; vm.onDeleteKey(prov.id) })
                            TextButton(tr("取消"), onClick = { askDelete = false })
                        }
                    }
                }
            }
        }
        // No. 34 resumen del equipo + comparación A/B de la última cadena.
        SmallTitle(tr("Equipo de proveedores"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("Varios proveedores se ayudan: reconocimiento principal y de apoyo se comparan A/B (acuerdo, latencia y coste estimado) y si el principal falla manda el apoyo. Solo se ejecuta lo conectado con tu clave, consentimiento y confirmación de pago; lo no conectado se declara y no se envía nada."),
                    fontSize = persFontSize(14f), color = Dim)
                if (on.team.isEmpty())
                    Text(tr("Sin equipo: se usa solo el proveedor seleccionado."),
                        Modifier.padding(top = 6.dp), fontSize = persFontSize(14f))
                else on.team.entries.forEach { (id, slot) ->
                    Text(com.taocrypt.micmask.online.Providers.byId(id).name + " · " +
                        tr(if (slot == com.taocrypt.micmask.online.ProviderTeam.Slot.PRINCIPAL)
                            "Principal" else "Apoyo") + " · " +
                        com.taocrypt.micmask.online.ProviderTeam.rolesOf(id)
                            .joinToString(" + ") {
                                tr(com.taocrypt.micmask.online.ProviderTeam.roleLabel(it)) },
                        Modifier.padding(top = 4.dp), fontSize = persFontSize(14f))
                }
                if (on.teamReport.isNotEmpty())
                    Text(on.teamReport, Modifier.padding(top = 8.dp),
                        fontSize = persFontSize(14f), color = Dim)
            }
        }
        // No. 46 (A44): quién procesa de verdad, según el resolutor único.
        SmallTitle(tr("Quién procesa"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                val eff = com.taocrypt.micmask.online.EffectiveExecutor.resolve(
                    on.provider, on.team, on.freeLlmOn, on.freeLlmModel) {
                    on.providerKeys[it] == true }
                Text(tr("Reconocimiento: {0}", eff.recognition), fontSize = persFontSize(14f))
                Text(tr("Texto y análisis: {0}", eff.text),
                    Modifier.padding(top = 4.dp), fontSize = persFontSize(14f))
                Text(tr("Voz: {0}", if (eff.voice == "local") tr("local clonada") else eff.voice),
                    Modifier.padding(top = 4.dp), fontSize = persFontSize(14f))
                Text(tr("El Principal del equipo es el proveedor seleccionado. Con dos o más reconocimientos ejecutables manda el equipo; con FreeLLMAPI activo el texto va por sus agentes y el audio sigue con el Principal o el equipo."),
                    Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim)
            }
        }
        // No. 44: motor FreeLLMAPI interno; solo interruptor y estado real.
        SmallTitle(tr("FREELLMAPI"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                SwitchPreference(
                    checked = on.freeLlmOn,
                    onCheckedChange = { vm.onSetFreeLlm(it) },
                    title = tr("Activar FreeLLMAPI"),
                    summary = if (on.freeLlmOn)
                        tr("Activado: el motor interno detecta tus agentes y el texto/análisis ONLINE va por ellos. El audio sigue con tu proveedor elegido.")
                    else tr("Desactivado: motor detenido, tus proveedores como antes, cero llamadas a FreeLLMAPI."),
                )
                Text(tr("Motor FreeLLMAPI dentro de MicMask: sin URL ni clave que escribir. Al activarlo se conecta solo, detecta los agentes de tus claves guardadas en Online y, si un agente agota sus tokens, pasa automáticamente al siguiente. No es una bolsa automática de cuota y no se promete cuota. Audio FreeLLMAPI no conectado: no se simula."),
                    Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim)
                FreeLlmPanel()
                if (on.freeLlmLastUsed.isNotEmpty())
                    Text(tr("Último modelo usado: {0}", on.freeLlmLastUsed),
                        Modifier.padding(top = 4.dp), fontSize = persFontSize(14f), color = Dim)
                if (on.freeLlmLastProvider.isNotEmpty() || on.freeLlmLastLatencyMs > 0)
                    Text(tr("Último proveedor: {0} · {1} ms · {2} tokens",
                        on.freeLlmLastProvider.ifEmpty { "—" },
                        on.freeLlmLastLatencyMs, on.freeLlmLastTokens),
                        Modifier.padding(top = 4.dp), fontSize = persFontSize(14f), color = Dim)
                Spacer(Modifier.height(10.dp))
                Text(tr("Modelo: auto o uno real detectado por el motor"), fontSize = persFontSize(14f), color = Dim)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip("auto", on.freeLlmModel == "auto") { vm.onSetFreeLlmModel("auto") }
                }
                if (on.freeLlmModels.size > 12)
                    Text(tr("+{0} modelos más", on.freeLlmModels.size - 12),
                        Modifier.padding(top = 4.dp), fontSize = persFontSize(11f), color = Dim)
                if (on.freeLlmModels.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        on.freeLlmModels.take(12).chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                row.forEach { m -> Chip(m, on.freeLlmModel == m) {
                                    vm.onSetFreeLlmModel(m) } }
                            }
                        }
                    }
                }
                if (on.freeLlmStatus.isNotEmpty())
                    Text(on.freeLlmStatus, Modifier.padding(top = 8.dp),
                        fontSize = persFontSize(14f), color = Dim)
            }
        }
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            SwitchPreference(
                checked = on.payConfirmed,
                onCheckedChange = { vm.onSetPayConfirmed(it) },
                title = tr("Confirmo el uso de pago"),
                summary = tr("Sin esta confirmación no se envía nada a proveedores de pago. Si se acaba lo gratuito, la aplicación se detiene y pregunta; nunca pasa a pago sola."),
            )
        }

        // ---- Clave del proveedor ----
        SmallTitle(tr("Tu clave de {0}", providerName))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                if (on.hasKey) {
                    Text(tr("Clave guardada cifrada en el teléfono (••••)."), fontSize = persFontSize(14f))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            if (on.busy == "test") tr("Probando…") else tr("Probar conexión"),
                            onClick = { vm.onTestConnection() },
                            enabled = !busy && !on.blocked,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                        TextButton(
                            tr("Borrar clave"),
                            onClick = { vm.onDeleteKey() },
                            enabled = !busy,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (on.blocked) Text(
                        tr("Desbloquea los servicios externos para probar la conexión."),
                        Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                } else {
                    // No. 46 (A42): un solo campo de clave en la pantalla,
                    // el de abajo; esta tarjeta solo declara el estado.
                    Text(
                        tr("Sin clave guardada para {0}. Pégala en el campo único de abajo: se identifica a qué IA pertenece y se guarda cifrada; nunca se muestra ni se registra.", providerName),
                        fontSize = persFontSize(14f), color = Dim,
                    )
                }
            }
        }

        // No. 34: pegar una o varias claves (coma) con contorno visible.
        SmallTitle(tr("Pega tu clave aquí"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("Una clave o varias separadas por coma para las IA seleccionadas en el equipo. Se identifica a qué IA pertenece cada una por prefijo o validación segura; las ambiguas te piden confirmación, no se adivina."),
                    fontSize = persFontSize(14f), color = Dim)
                Spacer(Modifier.height(10.dp))
                val onSurface2 = MiuixTheme.colorScheme.onSurface
                Box(Modifier.fillMaxWidth().clip(persShape())
                    .background(MiuixTheme.colorScheme.secondaryContainer)
                    .border(1.5.dp,
                        MiuixTheme.colorScheme.primary, persShape())
                    .padding(horizontal = 12.dp, vertical = 12.dp)) {
                    androidx.compose.foundation.text.BasicTextField(
                        value = keyInput, onValueChange = { keyInput = it },
                        textStyle = persConfig().textStyle(17f, PERS_CAT_GENERAL, color = onSurface2),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box {
                                if (keyInput.isEmpty())
                                    Text(tr("PEGA TU CLAVE AQUÍ"), fontSize = persFontSize(17f), color = Dim)
                                inner()
                            }
                        },
                    )
                }
                Spacer(Modifier.height(10.dp))
                TextButton(
                    tr("Guardar clave cifrada"),
                    onClick = { vm.onSaveKeys(keyInput); keyInput = "" },
                    enabled = !busy && keyInput.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                if (on.keyReport.isNotEmpty())
                    Text(on.keyReport, Modifier.padding(top = 8.dp),
                        fontSize = persFontSize(14f), color = Dim)
                on.pendingKeys.forEachIndexed { idx, pend ->
                    Spacer(Modifier.height(10.dp))
                    Text(tr("Clave {0}: ¿a qué IA pertenece?", pend.masked),
                        fontSize = persFontSize(14f))
                    Row(Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        pend.candidateIds.forEach { id ->
                            Chip(com.taocrypt.micmask.online.Providers.byId(id).name, false) {
                                vm.onConfirmPendingKey(idx, id)
                            }
                        }
                    }
                }
            }
        }

        // ---- Idiomas ----
        SmallTitle(tr("Idiomas"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("Desde"), fontSize = persFontSize(14f), color = Dim)
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Chip(langName("auto"), on.srcLang == "auto") { vm.onSetSrc("auto") }
                    Chip(langName("es"), on.srcLang == "es") { vm.onSetSrc("es") }
                    Chip(langName("en"), on.srcLang == "en") { vm.onSetSrc("en") }
                }
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("pt", "fr", "de", "it", "ja", "zh").forEach { code ->
                        Chip(langName(code), on.srcLang == code) { vm.onSetSrc(code) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(tr("Hacia"), fontSize = persFontSize(14f), color = Dim)
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("es", "en", "pt", "fr").forEach { code ->
                        Chip(langName(code), on.dstLang == code) { vm.onSetDst(code) }
                    }
                }
                Row(
                    Modifier.padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf("de", "it", "ja", "zh").forEach { code ->
                        Chip(langName(code), on.dstLang == code) { vm.onSetDst(code) }
                    }
                }
            }
        }

        // ---- Frase ----
        SmallTitle(tr("Frase"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                if (recState.recording) {
                    Text(
                        tr("录音中：{0} 秒 · 电平 {1}% · 峰值 {2}%",
                            "%.1f".format(recState.elapsedMs / 1000f),
                            (recState.level * 100).toInt(), (recState.peakLevel * 100).toInt()),
                        fontSize = persFontSize(14f),
                    )
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(progress = recState.level)
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        tr("Detener y enviar a {0}", providerName),
                        onClick = {
                            val r = recorder.stop()
                            if (r == null) msg = tr("La grabación es demasiado corta.")
                            else vm.onRun(r.samples16k)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                } else {
                    TextButton(
                        tr("Grabar frase"),
                        onClick = {
                            when {
                                on.blocked -> msg = tr("Servicios externos bloqueados. Desbloquea primero.")
                                !on.consent -> msg = tr("Marca el consentimiento para enviar tu audio.")
                                !on.hasKey -> msg = tr("Primero guarda tu clave del proveedor.")
                                vm.hasMicPermission() -> msg = recorder.start()
                                else -> perm.launch(android.Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        enabled = !busy && !st.liveOn,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    if (st.liveOn) Text(
                        tr("先停止实时变声再录。"),
                        Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                }
                msg?.let {
                    Text(it, Modifier.padding(top = 8.dp), fontSize = persFontSize(14f), color = Dim)
                }
                Spacer(Modifier.height(14.dp))
                val onSurface = MiuixTheme.colorScheme.onSurface
                androidx.compose.foundation.text.BasicTextField(
                    value = on.inputText, onValueChange = { vm.onSetInput(it) },
                    textStyle = persConfig().textStyle(17f, PERS_CAT_GENERAL, color = onSurface),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
                    minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (on.inputText.isEmpty()) {
                                Text(tr("O escribe la frase aquí…"), fontSize = persFontSize(17f), color = Dim)
                            }
                            inner()
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))
                TextButton(
                    if (busy) tr("Enviando…") else tr("Traducir ONLINE y leer con mi voz"),
                    onClick = { vm.onRun(null) },
                    enabled = !busy && on.inputText.isNotBlank() && !on.blocked && on.hasKey,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                if (on.status.isNotEmpty()) {
                    Text(on.status, Modifier.padding(top = 8.dp), fontSize = persFontSize(14f), color = Dim)
                }
                if (on.error.isNotEmpty()) {
                    Text(on.error, Modifier.padding(top = 8.dp), fontSize = persFontSize(14f), color = Color(0xFFE5484D))
                }
            }
        }

        // ---- Resultado ----
        if (on.recognized.isNotEmpty() || on.translated.isNotEmpty()) {
            SmallTitle(tr("Resultado"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    if (on.recognized.isNotEmpty()) {
                        Text(tr("Escuchado: {0}", on.recognized), fontSize = persFontSize(17f))
                        Spacer(Modifier.height(8.dp))
                    }
                    if (on.translated.isNotEmpty()) {
                        Text(on.translated, fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.Medium))
                        if (on.elapsedMs >= 0) {
                            Text(
                                tr("Traducido en {0} segundos con {1}.",
                                    "%.1f".format(on.elapsedMs / 1000.0), providerName),
                                Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                            )
                        }
                    }
                    when (val flow = t2.flow.takeIf { f -> when (f) {
                            is TtsFlowState.Synthesizing -> f.origin == "online"
                            is TtsFlowState.Converting -> f.origin == "online"
                            is TtsFlowState.Error -> f.origin == "online"
                            is TtsFlowState.Done -> f.origin == "online"
                            else -> false
                        } } ?: TtsFlowState.Idle) {
                        is TtsFlowState.Synthesizing, is TtsFlowState.Converting -> {
                            Spacer(Modifier.height(10.dp))
                            Text(tr("正在转换为你的语音…"), fontSize = persFontSize(14f), color = Dim)
                        }
                        is TtsFlowState.Error -> {
                            Spacer(Modifier.height(10.dp))
                            Text(flow.message, fontSize = persFontSize(14f), color = Color(0xFFE5484D))
                        }
                        is TtsFlowState.Done -> {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(
                                    if (clip.isPlaying("online")) tr("停止") else tr("试听"),
                                    onClick = { clip.toggle(ctx, "online", flow.file) },
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    tr("送麦"),
                                    onClick = { clip.stop(); vm.tts2SendToMic("online") },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton("WAV", onClick = { vm.tts2Export(AudioFormats.WAV, "online") },
                                    modifier = Modifier.weight(1f))
                                TextButton("M4A", onClick = { vm.tts2Export(AudioFormats.M4A, "online") },
                                    modifier = Modifier.weight(1f))
                                TextButton("OGG", onClick = { vm.tts2Export(AudioFormats.OGG, "online") },
                                    modifier = Modifier.weight(1f))
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }
}
