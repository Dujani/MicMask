package com.taocrypt.micmask.ui2

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.voicedl.RemoteVoice
import com.taocrypt.micmask.voicedl.VoiceDownloadNet
import com.taocrypt.micmask.voicedl.formatVoiceSize
import com.taocrypt.micmask.voicedl.parseCustomSource
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * Descargar voces (fase 14): lista larga de las dos fuentes de Dujani
 * (Hugging Face juuxn/RVCModels con revisión fijada y voice-models.com).
 * Cada fuente falla por separado sin tumbar la otra. Nada se descarga
 * hasta tocar una voz y aceptar el aviso de derechos; la descarga muestra
 * progreso real por bytes, se verifica contra tamaño/SHA-256 cuando la
 * fuente los publica y se importa con el flujo validado, activando la voz
 * nueva si aparece.
 */
@Composable
internal fun VoiceDownloadPage(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var searched by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var catalog by remember { mutableStateOf<VoiceDownloadNet.Catalog?>(null) }
    var consent by remember { mutableStateOf<RemoteVoice?>(null) }
    var downloadingName by remember { mutableStateOf<String?>(null) }
    var downloadPercent by remember { mutableStateOf<Int?>(null) }
    var downloadMb by remember { mutableStateOf(0.0) }
    var status by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var errorPageUrl by remember { mutableStateOf<String?>(null) }
    // Fuentes agregadas con + (fase 17), guardadas en el teléfono.
    val prefs = remember { ctx.getSharedPreferences("voice_sources", 0) }
    var customSources by remember {
        mutableStateOf(prefs.getString("urls", "").orEmpty().split("\n").filter { it.isNotBlank() })
    }
    var showAddSource by remember { mutableStateOf(false) }
    var newSourceUrl by remember { mutableStateOf("") }
    var addSourceError by remember { mutableStateOf<String?>(null) }
    fun saveSources(list: List<String>) {
        customSources = list
        prefs.edit().putString("urls", list.joinToString("\n")).apply()
    }

    fun load(q: String, force: Boolean = false) {
        loading = true
        searched = q
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching { VoiceDownloadNet.fetchCatalog(q, force, customSources) }
            }
            catalog = result.getOrElse {
                VoiceDownloadNet.Catalog(emptyList(), hfError = it.message, vmError = it.message)
            }
            loading = false
        }
    }

    LaunchedEffect(Unit) { load("") }

    fun startDownload(voice: RemoteVoice) {
        consent = null
        downloadingName = voice.name
        downloadPercent = null
        downloadMb = 0.0
        status = tr("Preparando la descarga de «{0}»…", voice.name)
        scope.launch {
            try {
                val files = withContext(Dispatchers.IO) {
                    val resolved = VoiceDownloadNet.resolveFiles(voice)
                    val dir = File(
                        ctx.cacheDir,
                        "voice-downloads/" + voice.id.replace(Regex("[^A-Za-z0-9_-]"), "_"),
                    )
                    var lastShown = -1
                    VoiceDownloadNet.download(resolved, dir) { done, total ->
                        downloadMb = done / 1_000_000.0
                        val pct = total?.takeIf { it > 0 }
                            ?.let { ((done * 100) / it).toInt().coerceIn(0, 100) }
                        if (pct != null && pct != lastShown) {
                            lastShown = pct
                            downloadPercent = pct
                        }
                    }
                }
                status = tr("«{0}» descargada: importando y activando si es nueva…", voice.name)
                vm.importModelFiles(files.map { Uri.fromFile(it) }, activateNewVoice = true)
            } catch (e: VoiceDownloadNet.VoiceDownloadException) {
                errorMsg = when (e.kind) {
                    VoiceDownloadNet.ErrorKind.MEGA ->
                        tr("Esa voz está alojada en MEGA y MicMask no puede descargarla directamente. Abre la ficha, descárgala desde allí y luego impórtala con Importar ZIP.")
                    VoiceDownloadNet.ErrorKind.HTML_PAGE ->
                        tr("La fuente devolvió una página web en vez del archivo (puede pedir confirmación o haber cambiado). Abre la ficha para descargarla manualmente e impórtala con Importar ZIP.")
                    VoiceDownloadNet.ErrorKind.SIZE_MISMATCH ->
                        tr("La descarga no coincide con el tamaño publicado por la fuente ({0} bytes esperados, {1} recibidos). No se importó nada.", e.expected, e.actual)
                    VoiceDownloadNet.ErrorKind.SHA_MISMATCH ->
                        tr("La descarga no coincide con el SHA-256 publicado por la fuente. No se importó nada.")
                    VoiceDownloadNet.ErrorKind.NO_LINK ->
                        tr("No se encontró un enlace de descarga en la ficha. Abre la ficha para verla.")
                    else -> tr("Error de la fuente o de red: {0}", e.message ?: "")
                }
                errorPageUrl = voice.pageUrl ?: voice.directUrl
                status = null
            } catch (e: Exception) {
                errorMsg = tr("Error de la fuente o de red: {0}", e.message ?: e.javaClass.simpleName)
                errorPageUrl = voice.pageUrl ?: voice.directUrl
                status = null
            } finally {
                downloadingName = null
                downloadPercent = null
            }
        }
    }

    val voices = catalog?.voices.orEmpty()
    LazyColumn(
        Modifier.fillMaxSize().background(DesignBg).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer() }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text(
                    tr("Busca y descarga voces RVC de terceros. Nada se descarga hasta que toques una voz y aceptes."),
                    fontSize = 14.sp, color = DesignMuted,
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextField(
                        value = query, onValueChange = { query = it },
                        label = tr("Buscar en Hugging Face y voice-models.com"),
                        singleLine = true, modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(DesignGreen.copy(alpha = 0.22f))
                            .border(1.5.dp, DesignGreen, RoundedCornerShape(12.dp))
                            .clickable { showAddSource = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text("+", fontSize = 17.sp, color = DesignText)
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(DesignGreen.copy(alpha = 0.22f))
                            .border(1.5.dp, DesignGreen, RoundedCornerShape(12.dp))
                            .clickable { if (!loading) load(query.trim()) }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                    ) {
                        Text(tr("Buscar"), fontSize = 17.sp, color = DesignText)
                    }
                }
            }
        }
        if (downloadingName != null || status != null) {
            item {
                VoiceCard {
                    Column {
                        Text(
                            when {
                                downloadingName != null && downloadPercent != null ->
                                    tr("Descargando «{0}»: {1}%", downloadingName!!, downloadPercent!!)
                                downloadingName != null ->
                                    tr("Descargando «{0}»: {1} MB", downloadingName!!, "%.1f".format(downloadMb))
                                else -> status ?: ""
                            },
                            fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = DesignText,
                        )
                        if (downloadingName != null) {
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(progress = downloadPercent?.let { it / 100f })
                        }
                    }
                }
            }
        }
        if (loading) {
            item {
                Text(
                    tr("Cargando voces de las fuentes…"),
                    fontSize = 17.sp, color = DesignMuted,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        catalog?.hfError?.let { err ->
            item {
                Text(
                    tr("Hugging Face no respondió: {0}", err),
                    fontSize = 14.sp, color = DesignRed,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        catalog?.vmError?.let { err ->
            item {
                Text(
                    tr("voice-models.com no respondió: {0}", err),
                    fontSize = 14.sp, color = DesignRed,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        catalog?.customErrors?.forEach { err ->
            item {
                Text(tr("Fuente agregada no respondió: {0}", err),
                    fontSize = 14.sp, color = DesignRed,
                    modifier = Modifier.padding(horizontal = 20.dp))
            }
        }
        if (customSources.isNotEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Text(tr("Fuentes agregadas"), fontSize = 14.sp, color = DesignMuted)
                    customSources.forEach { src ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(parseCustomSource(src)?.label ?: src, fontSize = 14.sp,
                                color = DesignText, modifier = Modifier.weight(1f),
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            TextButton(tr("Quitar"), onClick = {
                                saveSources(customSources - src); load(searched, force = true)
                            })
                        }
                    }
                }
            }
        }
        if (!loading && voices.isNotEmpty()) {
            item {
                Text(
                    tr("{0} voces", voices.size),
                    fontSize = 14.sp, color = DesignMuted,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        if (!loading && voices.isEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Text(
                        if (searched.isBlank()) {
                            tr("Todavía no hay voces para mostrar. Revisa tu conexión y reintenta.")
                        } else {
                            tr("Sin resultados para «{0}» en las fuentes que respondieron.", searched)
                        },
                        fontSize = 17.sp, color = DesignMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(tr("Reintentar"), onClick = { load(searched, force = true) })
                }
            }
        }
        items(voices, key = { it.id }) { voice ->
            VoiceCard(onClick = { if (downloadingName == null && !st.importing) consent = voice }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HexIcon(Icons.Outlined.CloudDownload, null, 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            voice.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold,
                            color = DesignText, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        val size = formatVoiceSize(voice.sizeBytes, voice.sizeExact)
                            ?: tr("Tamaño no publicado")
                        val format = voice.format.ifBlank { tr("Formato en la ficha") }
                        Text(
                            listOf(voice.sourceLabel, format, size, voice.detail)
                                .filter { it.isNotBlank() }.joinToString(" · "),
                            fontSize = 14.sp, color = DesignMuted,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("›", fontSize = 28.sp, color = DesignGreen)
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showAddSource) {
        WindowDialog(show = true, title = tr("Agregar fuente de voces"),
            onDismissRequest = { showAddSource = false }) {
            Text(tr("Pega un enlace de un repositorio de Hugging Face, de voice-models.com o un ZIP directo de una voz. Sus voces se anexarán a la lista. Solo se descarga lo que toques y aceptes."),
                fontSize = 14.sp)
            Spacer(Modifier.height(10.dp))
            TextField(value = newSourceUrl, onValueChange = { newSourceUrl = it; addSourceError = null },
                label = tr("Enlace de la fuente"), singleLine = true, modifier = Modifier.fillMaxWidth())
            addSourceError?.let { Text(it, fontSize = 14.sp, color = DesignRed,
                modifier = Modifier.padding(top = 6.dp)) }
            TextButton(tr("Agregar"), onClick = {
                val parsed = parseCustomSource(newSourceUrl)
                when {
                    parsed == null -> addSourceError =
                        tr("Ese enlace no es válido: debe ser HTTPS de Hugging Face, voice-models.com o un archivo .zip/.pth/.index directo.")
                    newSourceUrl.trim() in customSources ->
                        addSourceError = tr("Esa fuente ya está agregada.")
                    else -> {
                        saveSources(customSources + newSourceUrl.trim())
                        newSourceUrl = ""; showAddSource = false
                        load(searched, force = true)
                    }
                }
            }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = ButtonDefaults.textButtonColorsPrimary())
            TextButton(tr("取消"), onClick = { showAddSource = false },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
        }
    }

    consent?.let { voice ->
        WindowDialog(
            show = true, title = tr("Voces de terceros"),
            onDismissRequest = { consent = null },
        ) {
            Text(
                tr(
                    "«{0}» es una voz subida por terceros a {1}. MicMask no la incluye ni la redistribuye en su repositorio: se descarga directamente de la fuente a tu teléfono. Descárgala solo si tienes permiso o derecho a usar esa voz; el uso que hagas de ella es tu responsabilidad.",
                    voice.name, voice.sourceLabel,
                ),
                fontSize = 17.sp,
            )
            TextButton(
                tr("下载"), onClick = { startDownload(voice) },
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = ButtonDefaults.textButtonColorsPrimary(),
            )
            TextButton(
                tr("取消"), onClick = { consent = null },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }

    errorMsg?.let { msg ->
        WindowDialog(
            show = true, title = tr("No se pudo descargar"),
            onDismissRequest = { errorMsg = null; errorPageUrl = null },
        ) {
            Text(msg, fontSize = 17.sp)
            errorPageUrl?.let { url ->
                TextButton(
                    tr("Abrir ficha"), onClick = { openUrl(ctx, url) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
            TextButton(
                tr("Cerrar"), onClick = { errorMsg = null; errorPageUrl = null },
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

/** Tarjeta con el mismo formato visual que Importar ZIP en la biblioteca. */
@Composable
private fun VoiceCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomEnd = 4.dp, bottomStart = 16.dp)
    var m = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        .clip(shape).background(DesignCard).border(1.dp, DesignRed.copy(alpha = 0.55f), shape)
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(14.dp)) { content() }
}
