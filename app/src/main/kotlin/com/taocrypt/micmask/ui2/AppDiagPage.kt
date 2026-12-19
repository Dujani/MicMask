package com.taocrypt.micmask.ui2

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.taocrypt.micmask.AppDiag
import com.taocrypt.micmask.AppDiagProbe
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * No. 51 frente A: diagnóstico por aplicación (WhatsApp / Discord / Telegram /
 * COD Mobile / llamada normal). Estado real leído por [AppDiagProbe], prueba
 * guiada por destino y resultado registrado por el usuario (MicMask no puede
 * oír lo que escucha la otra persona), historial persistente e informe
 * compartible/exportable sin secretos.
 */
@Composable
fun AppDiagPage(vm: MainViewModel, open: (String) -> Unit) {
    val ctx = LocalContext.current
    var snap by remember { mutableStateOf(AppDiagProbe.collect(ctx)) }
    var entries by remember { mutableStateOf(AppDiagProbe.load(ctx)) }
    var chosen by remember { mutableStateOf<Map<String, AppDiag.Result>>(emptyMap()) }
    var notes by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var clearAsk by remember { mutableStateOf(false) }

    // Al volver de la otra aplicación (tras la prueba) el estado se relee solo.
    val lifeOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifeOwner) {
        val obs = androidx.lifecycle.LifecycleEventObserver { _, e ->
            if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) snap = AppDiagProbe.collect(ctx)
        }
        lifeOwner.lifecycle.addObserver(obs)
        onDispose { lifeOwner.lifecycle.removeObserver(obs) }
    }

    fun reportText(): String {
        val s = AppDiagProbe.collect(ctx); snap = s
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
        return AppDiag.report(
            labels = AppDiag.Labels(
                title = tr("界面：Diagnóstico por aplicación"),
                generated = tr("界面：Generado"),
                app = tr("界面：Aplicación"),
                device = tr("界面：Dispositivo"),
                mode = tr("界面：Modo de ejecución"),
                shizuku = "Shizuku",
                live = tr("界面：Cambio de voz en vivo"),
                latency = tr("界面：Latencia medida"),
                unmeasured = tr("界面：Sin medir"),
                targets = tr("界面：Aplicaciones"),
                installed = tr("界面：Instalada"),
                notInstalled = tr("界面：No instalada"),
                mic = tr("界面：Micrófono objetivo"),
                lastResult = tr("界面：Último resultado"),
                noResult = tr("界面：Sin registrar todavía"),
                history = tr("界面：Historial"),
                note = tr("界面：Nota"),
                noSecrets = tr("界面：El informe solo lleva versión, dispositivo, estados, resultados y tus notas saneadas. No incluye claves API, tokens ni contraseñas."),
            ),
            generatedAt = fmt.format(java.util.Date()),
            appVersion = s.appVersion, device = s.device,
            modeText = modeText(s.modeId), shizukuText = shizukuText(s.shizukuId),
            liveOn = s.liveOn, latencyMs = s.latencyMs,
            targets = s.targets.map { t ->
                AppDiag.TargetLine(
                    label = targetLabel(t.target.id), pkg = t.target.pkg,
                    installed = t.installed, micText = micText(t.micId),
                    lastResultText = AppDiag.lastFor(entries, t.target.id)?.let {
                        "${resultText(it.result)} · ${fmt.format(java.util.Date(it.atMs))}"
                    },
                )
            },
            entries = entries,
            resultText = { resultText(it) },
            targetLabel = { targetLabel(it) },
            formatTime = { fmt.format(java.util.Date(it)) },
        )
    }

    val exporter = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/plain")) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val ok = runCatching {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(reportText().toByteArray()) }
                ?: error("sin salida")
        }.isSuccess
        Toast.makeText(ctx, if (ok) tr("界面：Informe exportado") else tr("界面：No se pudo exportar el informe"),
            Toast.LENGTH_SHORT).show()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()
        .padding(bottom = 24.dp)) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()
        Text(tr("界面：Comprueba WhatsApp, Discord, Telegram, COD Mobile y la llamada normal con una prueba guiada en cada aplicación. MicMask muestra el estado real de Shizuku, el micrófono objetivo y la latencia medida; el resultado lo registras tú, porque MicMask no puede oír lo que escucha la otra persona."),
            fontSize = persFontSize(15f), color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp))

        // ------------------------------------------------ estado real ahora
        SmallTitle(tr("界面：Estado real ahora"), Modifier.semantics { heading() })
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                DiagLine(tr("界面：Modo de ejecución"), modeText(snap.modeId))
                DiagLine("Shizuku", shizukuText(snap.shizukuId))
                DiagLine(tr("界面：Cambio de voz en vivo"),
                    if (snap.liveOn) tr("界面：Activado") else tr("界面：Detenido"))
                DiagLine(tr("界面：Latencia medida"),
                    snap.latencyMs?.let { "$it ms" } ?: tr("界面：Sin medir (activa el cambio de voz y habla; no se estima)"))
                DiagLine(tr("界面：Alcance del micrófono"),
                    if (snap.scopeAuto) tr("界面：Automático (cualquier aplicación que grabe)")
                    else tr("界面：Manual (aplicaciones objetivo)"))
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(tr("界面：Actualizar estado"), onClick = { snap = AppDiagProbe.collect(ctx) },
                        modifier = Modifier.weight(1f))
                    if (snap.shizukuId == "not_permitted")
                        TextButton(tr("界面：Autorizar Shizuku"), onClick = { vm.requestShizuku() },
                            modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }

        // ------------------------------------------------------- por destino
        for (t in snap.targets) {
            val id = t.target.id
            val label = targetLabel(id)
            SmallTitle(label, Modifier.semantics { heading() })
            Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DiagLine(tr("界面：Aplicación"), when {
                        t.target.pkg == null -> tr("界面：Sin paquete: aplicación de teléfono del sistema")
                        t.installed == true -> tr("界面：Instalada") +
                            (t.versionName?.let { " $it" } ?: "") + " (${t.target.pkg})"
                        else -> tr("界面：No instalada") + " (${t.target.pkg})"
                    })
                    DiagLine(tr("界面：Micrófono objetivo"), micText(t.micId))
                    val last = AppDiag.lastFor(entries, id)
                    DiagLine(tr("界面：Último resultado"), last?.let {
                        resultText(it.result) + " · " +
                            java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                                .format(java.util.Date(it.atMs)) +
                            if (it.note.isNotEmpty()) " · ${it.note}" else ""
                    } ?: tr("界面：Sin registrar todavía"))

                    Text(tr("界面：Prueba guiada"), fontSize = persFontSize(15f),
                        fontWeight = persFontWeight(FontWeight.SemiBold),
                        modifier = Modifier.padding(top = 8.dp).semantics { heading() })
                    Text(stepsText(id), fontSize = persFontSize(15f),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary)

                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (t.target.pkg == null || t.installed == true)
                            TextButton(tr("界面：Abrir {0}", label), onClick = { openTarget(ctx, t.target.pkg) },
                                modifier = Modifier.weight(1f))
                        if (t.micId == "not_selected")
                            TextButton(tr("界面：Aplicaciones objetivo"), onClick = { open("whitelist") },
                                modifier = Modifier.weight(1f))
                    }

                    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (r in AppDiag.Result.entries) {
                            val on = chosen[id] == r
                            TextButton(resultText(r), onClick = { chosen = chosen + (id to r) },
                                modifier = Modifier.weight(1f).semantics {
                                    selected = on
                                    contentDescription = "${resultText(r)}: $label"
                                },
                                colors = if (on) ButtonDefaults.textButtonColorsPrimary() else null)
                        }
                    }
                    TextField(value = notes[id].orEmpty(),
                        onValueChange = { notes = notes + (id to it.take(AppDiag.MAX_NOTE)) },
                        label = tr("界面：Nota (opcional, sin claves ni contraseñas)"),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                    TextButton(tr("界面：Guardar resultado"), onClick = {
                        val r = chosen[id]
                        if (r == null) {
                            Toast.makeText(ctx, tr("界面：Elige Funcionó, Parcial o No funcionó antes de guardar"),
                                Toast.LENGTH_SHORT).show()
                        } else {
                            val fresh = AppDiagProbe.collect(ctx); snap = fresh
                            entries = AppDiagProbe.record(ctx, fresh, id, r, notes[id].orEmpty())
                            chosen = chosen - id; notes = notes - id
                            Toast.makeText(ctx, tr("界面：Resultado guardado"), Toast.LENGTH_SHORT).show()
                        }
                    }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        .semantics { contentDescription = "${tr("界面：Guardar resultado")}: $label" },
                        colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }

        // ---------------------------------------------------------- historial
        SmallTitle(tr("界面：Historial"), Modifier.semantics { heading() })
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (entries.isEmpty())
                    Text(tr("界面：Sin registrar todavía"), fontSize = persFontSize(15f),
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                val fmt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                for (e in entries.asReversed().take(20)) {
                    Text("${fmt.format(java.util.Date(e.atMs))} · ${targetLabel(e.targetId)} · " +
                        "${resultText(e.result)} · Shizuku: ${e.shizukuId} · " +
                        "${tr("界面：Latencia medida")}: " +
                        if (e.latencyMs > 0) "${e.latencyMs} ms" else tr("界面：Sin medir"),
                        fontSize = persFontSize(14f))
                    if (e.note.isNotEmpty())
                        Text("${tr("界面：Nota")}: ${e.note}", fontSize = persFontSize(14f),
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                }
                if (entries.isNotEmpty())
                    TextButton(if (clearAsk) tr("界面：Toca otra vez para borrar el historial")
                        else tr("界面：Borrar historial"), onClick = {
                        if (clearAsk) { AppDiagProbe.clear(ctx); entries = emptyList(); clearAsk = false }
                        else clearAsk = true
                    }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }

        // ------------------------------------------------------------- informe
        SmallTitle(tr("界面：Informe sin secretos"), Modifier.semantics { heading() })
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("界面：El informe solo lleva versión, dispositivo, estados, resultados y tus notas saneadas. No incluye claves API, tokens ni contraseñas."),
                    fontSize = persFontSize(15f), color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(tr("界面：Compartir informe"), onClick = {
                        runCatching {
                            ctx.startActivity(Intent.createChooser(
                                Intent(Intent.ACTION_SEND).setType("text/plain")
                                    .putExtra(Intent.EXTRA_SUBJECT, tr("界面：Diagnóstico por aplicación"))
                                    .putExtra(Intent.EXTRA_TEXT, reportText()),
                                tr("界面：Compartir informe")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        }
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                    TextButton(tr("界面：Exportar informe (.txt)"), onClick = {
                        exporter.launch("micmask-diagnostico.txt")
                    }, modifier = Modifier.weight(1f))
                }
                TextButton(tr("界面：Copiar informe"), onClick = {
                    val cm = ctx.getSystemService(ClipboardManager::class.java)
                    cm.setPrimaryClip(ClipData.newPlainText(tr("界面：Diagnóstico por aplicación"), reportText()))
                    Toast.makeText(ctx, tr("界面：Informe copiado"), Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun DiagLine(label: String, value: String) {
    Text("$label: $value", fontSize = persFontSize(15f),
        modifier = Modifier.semantics { contentDescription = "$label: $value" })
}

private fun targetLabel(id: String): String = when (id) {
    "whatsapp" -> "WhatsApp"
    "discord" -> "Discord"
    "telegram" -> "Telegram"
    "cod" -> "COD Mobile"
    else -> tr("界面：Llamada normal")
}

private fun resultText(r: AppDiag.Result): String = when (r) {
    AppDiag.Result.WORKED -> tr("界面：Funcionó")
    AppDiag.Result.PARTIAL -> tr("界面：Parcial")
    AppDiag.Result.FAILED -> tr("界面：No funcionó")
}

private fun modeText(id: String): String = when (id) {
    "priv" -> tr("界面：Sistema (priv-app)")
    "root" -> "ROOT"
    "normal" -> tr("界面：Normal (altavoz)")
    else -> "Shizuku"
}

private fun shizukuText(id: String): String = when (id) {
    "not_installed" -> tr("界面：Shizuku no está instalado")
    "not_running" -> tr("界面：Shizuku está instalado pero su servicio no está en marcha")
    "pre_v11" -> tr("界面：Shizuku es demasiado antiguo (anterior a v11)")
    "not_permitted" -> tr("界面：Shizuku está en marcha pero MicMask no tiene permiso")
    "compat_blocked" -> tr("界面：Shizuku no oficial bloqueado: su lanzador cierra el inyector (registrado en este teléfono)")
    "shell_no_route" -> tr("界面：Este teléfono no permite inyectar el micrófono por shell, sin MODIFY_AUDIO_ROUTING (registrado)")
    else -> tr("界面：Shizuku en marcha y autorizado para MicMask")
}

private fun micText(id: String): String = when (id) {
    "auto" -> tr("界面：Automático: se toma al grabar")
    "selected" -> tr("界面：Seleccionada en Aplicaciones objetivo")
    "zygisk" -> tr("界面：En la lista de suministro en proceso")
    "selected_zygisk" -> tr("界面：Seleccionada y en suministro en proceso")
    "call_system" -> tr("界面：La llamada del sistema no se puede seleccionar como objetivo; puede no funcionar")
    else -> tr("界面：No seleccionada: elige esta aplicación en Aplicaciones objetivo o usa alcance automático")
}

private fun stepsText(id: String): String = when (id) {
    "whatsapp" -> tr("界面：1. Activa el cambio de voz en MicMask con tu voz.\n2. Abre WhatsApp y haz una llamada o graba una nota de voz a alguien de confianza.\n3. Pregunta si se oye la voz cambiada, tu voz real o silencio.\n4. Vuelve aquí y registra el resultado.")
    "discord" -> tr("界面：1. Activa el cambio de voz en MicMask con tu voz.\n2. Abre Discord, entra en un canal de voz o usa la prueba de micrófono de Ajustes.\n3. Comprueba si se oye la voz cambiada, tu voz real o silencio.\n4. Vuelve aquí y registra el resultado.")
    "telegram" -> tr("界面：1. Activa el cambio de voz en MicMask con tu voz.\n2. Abre Telegram y haz una llamada o graba un mensaje de voz a alguien de confianza.\n3. Pregunta si se oye la voz cambiada, tu voz real o silencio.\n4. Vuelve aquí y registra el resultado.")
    "cod" -> tr("界面：1. Activa el cambio de voz en MicMask con tu voz y usa auriculares.\n2. Abre COD Mobile, entra en una sala o partida y activa el chat de voz del equipo.\n3. Pregunta a tu equipo si se oye la voz cambiada, tu voz real o silencio.\n4. Vuelve aquí y registra el resultado.")
    else -> tr("界面：1. Activa el cambio de voz en MicMask con tu voz.\n2. Haz una llamada normal a alguien de confianza.\n3. Pregunta si se oye la voz cambiada, tu voz real o silencio. Aviso honesto: la aplicación de teléfono del sistema no se puede elegir como objetivo y en muchos teléfonos la voz cambiada no entra en la llamada del operador.\n4. Vuelve aquí y registra el resultado.")
}

private fun openTarget(ctx: Context, pkg: String?) {
    val intent = if (pkg == null) Intent(Intent.ACTION_DIAL)
        else ctx.packageManager.getLaunchIntentForPackage(pkg) ?: return
    runCatching { ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
