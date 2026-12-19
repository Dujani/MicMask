package com.taocrypt.micmask.ui2

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
 * Entorno NUBE propia (fase 10): tres opciones seleccionables — computadora
 * de casa, servidor rentado y preparada sin servidor todavía. El bloqueo
 * maestro es el mismo de ONLINE; el token se guarda cifrado en el teléfono
 * y el audio solo se envía con consentimiento explícito de la sesión.
 */
@Composable
internal fun CloudPage(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val cl by vm.cloud.collectAsStateWithLifecycle()
    val on by vm.online.collectAsStateWithLifecycle()
    val t2 by vm.tts2.collectAsStateWithLifecycle()
    val recorder = remember { Recorder(ctx) }
    val recState by recorder.state.collectAsStateWithLifecycle()
    val clip = remember { ClipPlayer() }
    var msg by remember { mutableStateOf<String?>(null) }
    var tokenInput by remember { mutableStateOf("") }
    var hostInput by remember(cl.mode) { mutableStateOf(cl.host) }
    var portInput by remember(cl.mode) { mutableStateOf(cl.port.toString()) }
    DisposableEffect(Unit) { onDispose { recorder.release(); clip.stop() } }
    LaunchedEffect(Unit) { vm.clRefresh(); vm.tts2Refresh() }

    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) msg = recorder.start() else vm.toast(tr("没有麦克风权限，无法录音"))
    }
    val seedVcSourcePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()) { vm.clSeedVcPickSource(it) }
    val seedVcReferencePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()) { vm.clSeedVcPickReference(it) }
    val busy = cl.busy.isNotEmpty()
    val noServer = cl.mode == "sin-servidor"

    @Composable
    fun Chip(label: String, selected: Boolean, onClick: () -> Unit) =
        LangChip(label, selected, busy = busy, onClick = onClick)

    @Composable
    fun Field(
        value: String, placeholder: String, password: Boolean = false,
        numeric: Boolean = false, onChange: (String) -> Unit,
    ) {
        val onSurface = MiuixTheme.colorScheme.onSurface
        androidx.compose.foundation.text.BasicTextField(
            value = value, onValueChange = onChange,
            textStyle = persConfig().textStyle(17f, PERS_CAT_GENERAL, color = onSurface),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
            visualTransformation = if (password) PasswordVisualTransformation()
            else androidx.compose.ui.text.input.VisualTransformation.None,
            keyboardOptions = KeyboardOptions(
                keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text,
            ),
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box {
                    if (value.isEmpty()) Text(placeholder, fontSize = persFontSize(17f), color = Dim)
                    inner()
                }
            },
        )
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .navigationBarsPadding().padding(bottom = 24.dp),
    ) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()
        Text(
            tr("Tu propio servidor reconoce y traduce la frase y se lee con tu voz clonada, sin depender de una nube comercial. Elige dónde corre: en tu casa, en un servidor rentado o déjalo preparado sin servidor todavía."),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = persFontSize(14f), color = Dim,
        )

        // ---- AUTOMÁTICO: elección real con motivo ----
        AnchorBox("cloud-auto") { SmallTitle(tr("界面：AUTOMÁTICO")) }
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            var autoTick by remember { mutableStateOf(0) }
            val cm = ctx.getSystemService(android.net.ConnectivityManager::class.java)
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            val network = when {
                caps == null -> "none"
                caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
                else -> "datos"
            }
            val batt = ctx.getSystemService(android.os.BatteryManager::class.java)
                ?.getIntProperty(android.os.BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: 100
            val decision = remember(autoTick, on.blocked, cl.consent, on.consent, on.hasKey,
                cl.mode, cl.host, cl.connected, cl.latencyMs) {
                com.taocrypt.micmask.AutoEnv.decide(
                    blocked = on.blocked, consent = cl.consent || on.consent,
                    hasOnlineKey = on.hasKey, cloudMode = cl.mode, cloudHost = cl.host,
                    cloudConnected = cl.connected, cloudLatencyMs = cl.latencyMs,
                    priority = com.taocrypt.micmask.AutoEnv.priority(ctx),
                    spendLimit = com.taocrypt.micmask.AutoEnv.spendLimit(ctx),
                    network = network, batteryLow = batt in 0..15,
                    learned = com.taocrypt.micmask.AutoEnv.learned(ctx, st.liveVoice),
                    hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY))
                    .also { d ->
                        val prev = com.taocrypt.micmask.AutoEnv.history(ctx).firstOrNull()
                            ?.split("|")?.getOrNull(1)
                        com.taocrypt.micmask.AutoEnv.record(ctx, d)
                        if (prev != null && prev != d.choice.name)
                            vm.toast(tr("界面：Cambió a") + " " + d.choice.name + ": " + tr(d.reasonKey))
                    }
            }
            Column(Modifier.padding(16.dp)) {
                Text(tr("界面：Elegido") + ": " + when (decision.choice) {
                    com.taocrypt.micmask.AutoEnv.Choice.LOCAL -> "LOCAL"
                    com.taocrypt.micmask.AutoEnv.Choice.ONLINE -> "ONLINE"
                    com.taocrypt.micmask.AutoEnv.Choice.NUBE -> tr("界面：NUBE")
                }, fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold))
                Text(tr(decision.reasonKey), fontSize = persFontSize(14f), color = Dim,
                    modifier = Modifier.padding(top = 4.dp))
                Text(tr("界面：Prioridad"), fontSize = persFontSize(14f), color = Dim,
                    modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to tr("界面：Privacidad"), 1 to tr("界面：Latencia"),
                        2 to tr("界面：Calidad"), 3 to tr("界面：Costo")).forEach { (v, label) ->
                        Chip(label, com.taocrypt.micmask.AutoEnv.priority(ctx) == v) {
                            com.taocrypt.micmask.AutoEnv.setPriority(ctx, v); autoTick++ }
                    }
                }
                Text(tr("界面：Límite de gasto mensual (usos ONLINE)"), fontSize = persFontSize(14f), color = Dim,
                    modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0 to tr("界面：Sin límite"), 50 to "50", 200 to "200", 1000 to "1000")
                        .forEach { (v, label) ->
                            Chip(label, com.taocrypt.micmask.AutoEnv.spendLimit(ctx) == v) {
                                com.taocrypt.micmask.AutoEnv.setSpendLimit(ctx, v); autoTick++ }
                        }
                }
                Text(tr("界面：Bloqueo manual de sesión en"), fontSize = persFontSize(14f), color = Dim,
                    modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip(tr("界面：Apagada"), com.taocrypt.micmask.AutoEnv.sessionLock == null) {
                        com.taocrypt.micmask.AutoEnv.sessionLock = null; autoTick++ }
                    com.taocrypt.micmask.AutoEnv.Choice.entries.forEach { c ->
                        Chip(c.name, com.taocrypt.micmask.AutoEnv.sessionLock == c) {
                            com.taocrypt.micmask.AutoEnv.sessionLock = c; autoTick++ }
                    }
                }
                Text(tr("界面：Perfiles"), fontSize = persFontSize(14f), color = Dim,
                    modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Chip(tr("界面：Juego"), false) {
                        com.taocrypt.micmask.AutoEnv.setPriority(ctx, 1)
                        com.taocrypt.micmask.AutoAppRules.set(ctx, "cod", 1, 5); autoTick++ }
                    Chip(tr("界面：Llamada"), false) {
                        com.taocrypt.micmask.AutoEnv.setPriority(ctx, 0)
                        com.taocrypt.micmask.AutoAppRules.set(ctx, "llamada_normal", 1, 5); autoTick++ }
                    Chip(tr("界面：Transmisión"), false) {
                        com.taocrypt.micmask.AutoEnv.setPriority(ctx, 2); autoTick++ }
                }
                val histAll = remember(autoTick) { com.taocrypt.micmask.AutoEnv.history(ctx) }
                Text(tr("界面：Estadísticas") + ": LOCAL " +
                    histAll.count { it.contains("|LOCAL|") } + " · ONLINE " +
                    histAll.count { it.contains("|ONLINE|") } + " · " + tr("界面：NUBE") + " " +
                    histAll.count { it.contains("|NUBE|") } + " · " +
                    tr("界面：Usos ONLINE este mes") + " " +
                    com.taocrypt.micmask.AutoEnv.onlineUses(ctx) +
                    if (cl.latencyMs >= 0) " · " + cl.latencyMs + " ms" else "",
                    fontSize = persFontSize(11f), color = Dim, modifier = Modifier.padding(top = 8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(tr("界面：Restablecer aprendizaje"), onClick = {
                        com.taocrypt.micmask.AutoEnv.resetLearning(ctx)
                        vm.toast(tr("界面：Aprendizaje restablecido")); autoTick++ })
                }
                val hist = histAll
                if (hist.isNotEmpty()) {
                    Text(tr("界面：Historial de decisiones"), fontSize = persFontSize(14f), color = Dim,
                        modifier = Modifier.padding(top = 8.dp))
                    hist.take(5).forEach { line ->
                        val parts = line.split("|", limit = 3)
                        Text(java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.US)
                            .format(java.util.Date(parts[0].toLongOrNull() ?: 0L)) +
                            " · " + parts.getOrElse(1) { "" } + " · " +
                            tr(parts.getOrElse(2) { "" }), fontSize = persFontSize(11f), color = Dim)
                    }
                }
            }
        }

        // ---- AUTOMÁTICO por aplicación (llamada normal = destino propio) ----
        SmallTitle(tr("界面：Automático por aplicación"))
        Text(tr("La regla por aplicación manda sobre el AUTOMÁTICO general para esa aplicación."),
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = persFontSize(14f), color = Dim)
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(vertical = 8.dp)) {
                var tick by remember { mutableStateOf(0) }
                com.taocrypt.micmask.AutoAppRules.TARGETS.forEach { t ->
                    val rule = remember(tick, t.id) { com.taocrypt.micmask.AutoAppRules.rule(ctx, t.id) }
                    val prio = remember(tick, t.id) { com.taocrypt.micmask.AutoAppRules.priority(ctx, t.id) }
                    val dec = com.taocrypt.micmask.AutoAppRules.decideFor(ctx, t.id,
                        on.blocked, cl.consent || on.consent, on.hasKey, cl.mode, cl.host,
                        cl.connected, cl.latencyMs)
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Text(if (t.label.startsWith("界面：")) tr(t.label) else t.label,
                            fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold))
                        Text(tr("界面：Elegido") + ": " + dec.choice.name + " · " + tr(dec.reasonKey),
                            fontSize = persFontSize(14f), color = Dim)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp)) {
                            listOf(0 to tr("界面：AUTOMÁTICO"), 1 to "LOCAL", 2 to "ONLINE",
                                3 to tr("界面：NUBE")).forEach { (v, label) ->
                                Chip(label, rule == v) {
                                    com.taocrypt.micmask.AutoAppRules.set(ctx, t.id, v, prio); tick++
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)) {
                            Text(tr("界面：Prioridad"), fontSize = persFontSize(14f), color = Dim)
                            (1..5).forEach { p ->
                                Chip("$p", prio == p) {
                                    com.taocrypt.micmask.AutoAppRules.set(ctx, t.id, rule, p); tick++
                                }
                            }
                        }
                    }
                }
            }
        }

        // ---- Bloqueo maestro de externos (el mismo de ONLINE) ----
        SmallTitle(tr("Servicios externos"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column {
                SwitchPreference(
                    checked = on.blocked,
                    onCheckedChange = { vm.onSetBlocked(it) },
                    title = tr("Bloquear servicios externos"),
                    summary = if (on.blocked) {
                        tr("Bloqueado: NUBE no envía nada, ni audio ni token.")
                    } else {
                        tr("Desbloqueado: NUBE puede conectar con tu servidor elegido.")
                    },
                )
                SwitchPreference(
                    checked = cl.consent,
                    onCheckedChange = { vm.clSetConsent(it) },
                    title = tr("Consiento enviar mi audio"),
                    summary = tr("Un solo consentimiento compartido con ONLINE: vale para tu servidor NUBE y tu proveedor ONLINE. Se retira al bloquear o cerrar la aplicación."),
                )
            }
        }

        // ---- Las tres opciones, cada una seleccionable ----
        AnchorBox("cloud-server") { SmallTitle(tr("Dónde corre tu servidor")) }
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f)) {
                        Chip(tr("Casa"), cl.mode == "casa") { vm.clSetMode("casa"); tokenInput = "" }
                    }
                    Box(Modifier.weight(1f)) {
                        Chip(tr("Rentado"), cl.mode == "rentado") { vm.clSetMode("rentado"); tokenInput = "" }
                    }
                    Box(Modifier.weight(1f)) {
                        Chip(tr("Sin servidor"), noServer) { vm.clSetMode("sin-servidor"); tokenInput = "" }
                    }
                }
                Text(
                    when (cl.mode) {
                        "casa" -> tr("Casa: el servidor corre en tu computadora y el teléfono llega por tu red local o Tailscale, sin abrir puertos a internet. CPU basta para frases; GPU solo si la tienes.")
                        "rentado" -> tr("Rentado: el servidor corre en tu VPS con HTTPS y tu dominio; GPU opcional para reconocimiento y voz más rápidos. El gasto del servidor es tuyo, la aplicación no contrata nada.")
                        else -> tr("Sin servidor todavía: todo queda preparado y no se envía nada a ningún sitio. Cuando tengas tu computadora o tu servidor listo, elige Casa o Rentado y pega su token.")
                    },
                    Modifier.padding(top = 10.dp), fontSize = persFontSize(14f), color = Dim,
                )
            }
        }

        // ---- Seed-VC (No. 51 B): solo servidor Casa/Rentado ----
        // Experimental, repositorio archivado, nunca local ni estable. Sin
        // servidor configurado: PRÓXIMAMENTE en rojo con motivo, botón
        // pulsable que lo explica y nada se envía.
        SmallTitle(tr("Seed-VC (solo servidor, experimental)"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                val seedVcUnavailable = com.taocrypt.micmask.cloud.CloudEngine
                    .seedVcUnavailableReason(
                        cl.mode, cl.hasToken, cl.host, cl.port, cl.https,
                        cl.connected, cl.modulesInstalled)
                Text(
                    tr("Convierte el timbre de un audio al de una referencia usando Seed-VC en tu servidor Casa o Rentado. Nunca corre en el teléfono: es experimental, su repositorio está archivado y no es estable (GPL-3.0)."),
                    fontSize = persFontSize(14f), color = Dim,
                )
                if (seedVcUnavailable != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(tr("PRÓXIMAMENTE"), fontSize = persFontSize(14f),
                        color = Color(0xFFE5484D),
                        fontWeight = persFontWeight(FontWeight.SemiBold))
                    Text(seedVcUnavailable, Modifier.padding(top = 4.dp),
                        fontSize = persFontSize(14f), color = Color(0xFFE5484D))
                } else if (!cl.connected) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("Servidor configurado, sin comprobar: si Seed-VC no está instalado en tu servidor, responderá con su error completo."),
                        fontSize = persFontSize(14f), color = Dim,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(
                        tr("Elegir audio de origen"),
                        onClick = { seedVcSourcePicker.launch(arrayOf("audio/*")) },
                        enabled = !busy, modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        tr("Elegir referencia de timbre"),
                        onClick = { seedVcReferencePicker.launch(arrayOf("audio/*")) },
                        enabled = !busy, modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    tr("Origen: {0}", cl.seedVcSourceName.ifEmpty { tr("sin elegir") }) +
                        " · " + tr("Referencia: {0}",
                            cl.seedVcReferenceName.ifEmpty { tr("sin elegir") }),
                    Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                )
                Spacer(Modifier.height(10.dp))
                TextButton(
                    if (cl.busy == "seedvc") tr("Convirtiendo en tu servidor…")
                    else tr("Convertir con Seed-VC en mi servidor"),
                    onClick = { vm.clSeedVcConvert() },
                    enabled = !busy, modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
                if (cl.busy == "seedvc") {
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = if (cl.seedVcPercent >= 0)
                            cl.seedVcPercent / 100f else null)
                    Text(
                        (if (cl.seedVcPercent >= 0) "${cl.seedVcPercent} % · " else "") +
                            tr("Esperando: {0} s", cl.seedVcWaitSec),
                        Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                    )
                }
                if (cl.seedVcStatus.isNotEmpty()) {
                    Text(cl.seedVcStatus, Modifier.padding(top = 8.dp),
                        fontSize = persFontSize(14f), color = Dim)
                }
                if (cl.seedVcError.isNotEmpty()) {
                    Text(cl.seedVcError, Modifier.padding(top = 8.dp),
                        fontSize = persFontSize(14f), color = Color(0xFFE5484D))
                }
                if (cl.seedVcFile.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        if (clip.isPlaying("seedvc")) tr("停止") else tr("试听"),
                        onClick = {
                            clip.toggle(ctx, "seedvc", java.io.File(cl.seedVcFile))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }

        if (noServer) {
            SmallTitle(tr("Preparado sin servidor"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        tr("El servidor viene en la carpeta backend del repositorio (FastAPI y Docker). Guía en español en docs/nube-propia.md: casa por red local o Tailscale sin abrir puertos, o rentado con HTTPS. Al arrancarlo genera su token; lo pegas aquí eligiendo Casa o Rentado."),
                        fontSize = persFontSize(14f), color = Dim,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        tr("Estado: no conectado · Latencia: sin medir"),
                        fontSize = persFontSize(14f),
                    )
                }
            }
        } else {
            // ---- Dirección, puerto y token ----
            SmallTitle(tr("Tu servidor"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        if (cl.mode == "casa") {
                            tr("Dirección de tu computadora en tu red local o Tailscale (solo la IP o el nombre, sin https://).")
                        } else {
                            tr("Dominio de tu servidor rentado (solo el dominio, sin https://).")
                        },
                        fontSize = persFontSize(14f), color = Dim,
                    )
                    Spacer(Modifier.height(8.dp))
                    Field(hostInput, if (cl.mode == "casa") "192.168.1.50" else "nube.example.com") {
                        hostInput = it.trim(); vm.clSetHost(it)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(tr("Puerto"), fontSize = persFontSize(14f), color = Dim)
                    Spacer(Modifier.height(6.dp))
                    Field(portInput, cl.port.toString(), numeric = true) {
                        portInput = it.filter { c -> c.isDigit() }.take(5); vm.clSetPort(portInput)
                    }
                    SwitchPreference(
                        checked = cl.https,
                        onCheckedChange = { vm.clSetHttps(it) },
                        title = tr("Usar HTTPS"),
                        summary = if (cl.mode == "rentado") {
                            tr("Recomendado en servidor rentado: el proxy inverso incluido pone el certificado.")
                        } else {
                            tr("En casa por red local o Tailscale puede ir sin HTTPS; actívalo solo si tu servidor lo ofrece.")
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                    if (cl.hasToken) {
                        Text(tr("Token guardado cifrado en el teléfono (••••)."), fontSize = persFontSize(14f))
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(
                                if (cl.busy == "test") tr("Probando…") else tr("Probar conexión"),
                                onClick = { vm.clTestConnection() },
                                enabled = !busy && !on.blocked,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.textButtonColorsPrimary(),
                            )
                            TextButton(
                                tr("Borrar token"),
                                onClick = { vm.clDeleteToken() },
                                enabled = !busy,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (on.blocked) Text(
                            tr("Desbloquea los servicios externos para probar la conexión."),
                            Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                        )
                    } else {
                        Text(
                            tr("Pega el token que generó tu servidor (archivo data/token.txt). Se guarda cifrado con el Keystore de Android; nunca se muestra ni se registra."),
                            fontSize = persFontSize(14f), color = Dim,
                        )
                        Spacer(Modifier.height(10.dp))
                        Field(tokenInput, tr("Pega tu token aquí…"), password = true) {
                            tokenInput = it.trim()
                        }
                        Spacer(Modifier.height(10.dp))
                        TextButton(
                            tr("Guardar token cifrado"),
                            onClick = { vm.clSaveToken(tokenInput); tokenInput = "" },
                            enabled = !busy && tokenInput.isNotBlank(),
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (cl.connected) {
                            tr("Estado: conectado · Servidor {0} · {1} · Modelos: {2} · Motores: {3} · Latencia: {4} ms",
                                cl.serverVersion, cl.gpuText, cl.modelCount, cl.enginesText, cl.latencyMs)
                        } else {
                            tr("Estado: no conectado · Latencia: sin medir")
                        },
                        fontSize = persFontSize(14f), color = Dim,
                    )
                }
            }

            // ---- Módulos NUBE uno por uno (No. 23) ----
            SmallTitle(tr("Módulos de tu servidor"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    Text(
                        when {
                            noServer -> tr("Sin servidor: los módulos se instalan uno por uno en tu Casa o Rentado con Docker; aquí se verá cuáles están instalados de verdad.")
                            cl.connected -> tr("Conectado") + " · " + cl.gpuText +
                                (if (cl.ramText.isNotEmpty()) " · " + cl.ramText else "") +
                                " · " + tr("Latencia: {0} ms", cl.latencyMs)
                            else -> tr("Configurado, sin conectar: prueba la conexión para ver módulos, GPU, RAM y latencia reales.")
                        },
                        fontSize = persFontSize(14f), color = Dim,
                    )
                    Spacer(Modifier.height(8.dp))
                    com.taocrypt.micmask.models.EngineCatalog.CLOUD_MODULES.forEach { m ->
                        val installed = cl.connected && m.id in cl.modulesInstalled
                        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(m.name + " · " + tr(m.functionKey), fontSize = persFontSize(14f))
                                Text(tr(m.noteKey) + " · " + m.license,
                                    fontSize = persFontSize(11f), color = Dim)
                            }
                            Text(
                                when {
                                    noServer -> tr("Sin servidor")
                                    !cl.connected -> tr("Sin comprobar")
                                    installed -> tr("Instalado")
                                    else -> tr("No instalado")
                                },
                                fontSize = persFontSize(14f),
                                color = if (installed) MiuixTheme.colorScheme.primary else Dim,
                            )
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
                        Chip(langName("auto"), cl.srcLang == "auto") { vm.clSetSrc("auto") }
                        Chip(langName("es"), cl.srcLang == "es") { vm.clSetSrc("es") }
                        Chip(langName("en"), cl.srcLang == "en") { vm.clSetSrc("en") }
                    }
                    Row(
                        Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LangSrcExtra.forEach { code ->
                            Chip(langName(code), cl.srcLang == code) { vm.clSetSrc(code) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(tr("Hacia"), fontSize = persFontSize(14f), color = Dim)
                    Row(
                        Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LangDstRow1.forEach { code ->
                            Chip(langName(code), cl.dstLang == code) { vm.clSetDst(code) }
                        }
                    }
                    Row(
                        Modifier.padding(top = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LangDstRow2.forEach { code ->
                            Chip(langName(code), cl.dstLang == code) { vm.clSetDst(code) }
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
                            tr("Detener y enviar a mi servidor"),
                            onClick = {
                                val r = recorder.stop()
                                if (r == null) msg = tr("La grabación es demasiado corta.")
                                else vm.clRun(r.samples16k)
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
                                    !cl.consent -> msg = tr("Marca el consentimiento para enviar tu audio.")
                                    !cl.hasToken -> msg = tr("Primero guarda el token de tu servidor.")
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
                        value = cl.inputText, onValueChange = { vm.clSetInput(it) },
                        textStyle = persConfig().textStyle(17f, PERS_CAT_GENERAL, color = onSurface),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
                        minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box {
                                if (cl.inputText.isEmpty()) {
                                    Text(tr("O escribe la frase aquí…"), fontSize = persFontSize(17f), color = Dim)
                                }
                                inner()
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        if (busy) tr("Enviando…") else tr("Enviar a mi NUBE y leer con mi voz"),
                        onClick = { vm.clRun(null) },
                        enabled = !busy && cl.inputText.isNotBlank() && !on.blocked && cl.hasToken,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                    if (cl.status.isNotEmpty()) {
                        Text(cl.status, Modifier.padding(top = 8.dp), fontSize = persFontSize(14f), color = Dim)
                    }
                    if (cl.error.isNotEmpty()) {
                        Text(cl.error, Modifier.padding(top = 8.dp), fontSize = persFontSize(14f), color = Color(0xFFE5484D))
                    }
                }
            }

            // ---- Resultado ----
            if (cl.recognized.isNotEmpty() || cl.translated.isNotEmpty()) {
                SmallTitle(tr("Resultado"))
                Card(Modifier.fillMaxWidth().padding(Pad2)) {
                    Column(Modifier.padding(16.dp)) {
                        if (cl.recognized.isNotEmpty()) {
                            Text(tr("Escuchado: {0}", cl.recognized), fontSize = persFontSize(17f))
                            Spacer(Modifier.height(8.dp))
                        }
                        if (cl.translated.isNotEmpty()) {
                            Text(cl.translated, fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.Medium))
                            if (cl.elapsedMs >= 0) {
                                Text(
                                    tr("Procesado en {0} segundos en tu servidor.",
                                        "%.1f".format(cl.elapsedMs / 1000.0)),
                                    Modifier.padding(top = 6.dp), fontSize = persFontSize(14f), color = Dim,
                                )
                            }
                        }
                        when (val flow = t2.flow.takeIf { f -> when (f) {
                            is TtsFlowState.Synthesizing -> f.origin == "cloud"
                            is TtsFlowState.Converting -> f.origin == "cloud"
                            is TtsFlowState.Error -> f.origin == "cloud"
                            is TtsFlowState.Done -> f.origin == "cloud"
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
                                        if (clip.isPlaying("cloud")) tr("停止") else tr("试听"),
                                        onClick = { clip.toggle(ctx, "cloud", flow.file) },
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(
                                        tr("送麦"),
                                        onClick = { clip.stop(); vm.tts2SendToMic("cloud") },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.textButtonColorsPrimary(),
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextButton("WAV", onClick = { vm.tts2Export(AudioFormats.WAV, "cloud") },
                                        modifier = Modifier.weight(1f))
                                    TextButton("M4A", onClick = { vm.tts2Export(AudioFormats.M4A, "cloud") },
                                        modifier = Modifier.weight(1f))
                                    TextButton("OGG", onClick = { vm.tts2Export(AudioFormats.OGG, "cloud") },
                                        modifier = Modifier.weight(1f))
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
        if (noServer && cl.error.isNotEmpty()) {
            Text(cl.error, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                fontSize = persFontSize(14f), color = Color(0xFFE5484D))
        }
    }
}
