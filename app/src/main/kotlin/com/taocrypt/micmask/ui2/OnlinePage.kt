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
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.SwitchPreference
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
            Modifier.clip(RoundedCornerShape(12.dp))
                .background(
                    if (selected) MiuixTheme.colorScheme.primary
                    else MiuixTheme.colorScheme.secondaryContainer,
                )
                .clickable(enabled = !busy) { onClick() }
                .padding(horizontal = 12.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                label, fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) MiuixTheme.colorScheme.onPrimary
                else MiuixTheme.colorScheme.onSecondaryContainer,
            )
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .navigationBarsPadding().padding(bottom = 24.dp),
    ) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()
        Text(
            tr("Habla o escribe una frase y el proveedor elegido la reconoce y traduce; se lee con tu voz clonada. Tu audio y tu texto salen del teléfono solo si desbloqueas y consientes. Precios públicos verificados el 2026-12-16; pueden cambiar."),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp), fontSize = 14.sp, color = Dim,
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
                    summary = tr("Necesario para grabar y enviar la frase. Se retira al bloquear o cerrar la aplicación."),
                )
            }
        }

        // ---- Catálogo de proveedores Online (No. 23) ----
        SmallTitle(tr("Proveedor ONLINE"))
        Text(tr("Tarjetas con función real de su API, gratuito/cuota y precio orientativo. Tu clave se guarda cifrada por proveedor; antes de pagar, la aplicación se detiene y pregunta."),
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 14.sp, color = Dim)
        com.taocrypt.micmask.online.Providers.ALL.forEach { prov ->
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(prov.name, fontSize = 17.sp,
                                fontWeight = if (on.provider == prov.id) FontWeight.SemiBold else FontWeight.Normal)
                            Text(tr(prov.functionKey), fontSize = 14.sp, color = Dim)
                        }
                        Text(
                            if (on.providerKeys[prov.id] == true) tr("Con clave") else tr("Sin clave"),
                            fontSize = 14.sp,
                            color = if (on.providerKeys[prov.id] == true)
                                MiuixTheme.colorScheme.primary else Dim)
                    }
                    Text(tr(prov.freeKey), fontSize = 14.sp, color = Dim,
                        modifier = Modifier.padding(top = 6.dp))
                    Text(tr(prov.priceKey), fontSize = 14.sp, color = Dim)
                    if (prov.noteKey.isNotEmpty())
                        Text(tr(prov.noteKey), fontSize = 11.sp, color = Dim)
                    if (prov.id == "claude") {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.taocrypt.micmask.online.Providers.CLAUDE_MODELS.forEach { (id, label) ->
                                Chip(label, on.claudeModel == id) { vm.onSetClaudeModel(id) }
                            }
                        }
                    }
                    if (prov.id == "deepgram" && on.provider == "deepgram") {
                        Spacer(Modifier.height(8.dp))
                        Text(tr("Voz base Aura-2"), fontSize = 14.sp, color = Dim)
                        Row(Modifier.padding(top = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Chip(tr("Femenina"), on.feminine) { vm.onSetFeminine(true) }
                            Chip(tr("Masculina"), !on.feminine) { vm.onSetFeminine(false) }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        if (on.provider == prov.id) tr("Seleccionado") else tr("Seleccionar"),
                        onClick = { vm.onSetProvider(prov.id); keyInput = "" },
                        enabled = !busy && on.provider != prov.id,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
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
                    Text(tr("Clave guardada cifrada en el teléfono (••••)."), fontSize = 14.sp)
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
                        Modifier.padding(top = 6.dp), fontSize = 14.sp, color = Dim,
                    )
                } else {
                    Text(
                        tr("Crea tu clave en la consola de {0} y pégala aquí. Se guarda cifrada con el Keystore de Android; nunca se muestra ni se registra.", providerName),
                        fontSize = 14.sp, color = Dim,
                    )
                    Spacer(Modifier.height(10.dp))
                    val onSurface = MiuixTheme.colorScheme.onSurface
                    androidx.compose.foundation.text.BasicTextField(
                        value = keyInput, onValueChange = { keyInput = it.trim() },
                        textStyle = androidx.compose.ui.text.TextStyle(
                            fontSize = 17.sp, lineHeight = 22.sp, color = onSurface,
                        ),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true, modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box {
                                if (keyInput.isEmpty()) {
                                    Text(tr("Pega tu clave aquí…"), fontSize = 17.sp, color = Dim)
                                }
                                inner()
                            }
                        },
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(
                        tr("Guardar clave cifrada"),
                        onClick = { vm.onSaveKey(keyInput); keyInput = "" },
                        enabled = !busy && keyInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                    )
                }
            }
        }

        // ---- Idiomas ----
        SmallTitle(tr("Idiomas"))
        Card(Modifier.fillMaxWidth().padding(Pad2)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("Desde"), fontSize = 14.sp, color = Dim)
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
                Text(tr("Hacia"), fontSize = 14.sp, color = Dim)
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
                        fontSize = 14.sp,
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
                        Modifier.padding(top = 6.dp), fontSize = 14.sp, color = Dim,
                    )
                }
                msg?.let {
                    Text(it, Modifier.padding(top = 8.dp), fontSize = 14.sp, color = Dim)
                }
                Spacer(Modifier.height(14.dp))
                val onSurface = MiuixTheme.colorScheme.onSurface
                androidx.compose.foundation.text.BasicTextField(
                    value = on.inputText, onValueChange = { vm.onSetInput(it) },
                    textStyle = androidx.compose.ui.text.TextStyle(
                        fontSize = 17.sp, lineHeight = 24.sp, color = onSurface,
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(MiuixTheme.colorScheme.primary),
                    minLines = 2, maxLines = 5, modifier = Modifier.fillMaxWidth(),
                    decorationBox = { inner ->
                        Box {
                            if (on.inputText.isEmpty()) {
                                Text(tr("O escribe la frase aquí…"), fontSize = 17.sp, color = Dim)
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
                    Text(on.status, Modifier.padding(top = 8.dp), fontSize = 14.sp, color = Dim)
                }
                if (on.error.isNotEmpty()) {
                    Text(on.error, Modifier.padding(top = 8.dp), fontSize = 14.sp, color = Color(0xFFE5484D))
                }
            }
        }

        // ---- Resultado ----
        if (on.recognized.isNotEmpty() || on.translated.isNotEmpty()) {
            SmallTitle(tr("Resultado"))
            Card(Modifier.fillMaxWidth().padding(Pad2)) {
                Column(Modifier.padding(16.dp)) {
                    if (on.recognized.isNotEmpty()) {
                        Text(tr("Escuchado: {0}", on.recognized), fontSize = 17.sp)
                        Spacer(Modifier.height(8.dp))
                    }
                    if (on.translated.isNotEmpty()) {
                        Text(on.translated, fontSize = 17.sp, fontWeight = FontWeight.Medium)
                        if (on.elapsedMs >= 0) {
                            Text(
                                tr("Traducido en {0} segundos con {1}.",
                                    "%.1f".format(on.elapsedMs / 1000.0), providerName),
                                Modifier.padding(top = 6.dp), fontSize = 14.sp, color = Dim,
                            )
                        }
                    }
                    when (val flow = t2.flow) {
                        is TtsFlowState.Synthesizing, is TtsFlowState.Converting -> {
                            Spacer(Modifier.height(10.dp))
                            Text(tr("正在转换为你的语音…"), fontSize = 14.sp, color = Dim)
                        }
                        is TtsFlowState.Error -> {
                            Spacer(Modifier.height(10.dp))
                            Text(flow.message, fontSize = 14.sp, color = Color(0xFFE5484D))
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
                                    onClick = { clip.stop(); vm.tts2SendToMic() },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.textButtonColorsPrimary(),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton("WAV", onClick = { vm.tts2Export(AudioFormats.WAV) },
                                    modifier = Modifier.weight(1f))
                                TextButton("M4A", onClick = { vm.tts2Export(AudioFormats.M4A) },
                                    modifier = Modifier.weight(1f))
                                TextButton("OGG", onClick = { vm.tts2Export(AudioFormats.OGG) },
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
