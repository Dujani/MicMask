package com.taocrypt.micmask.ui2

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
import androidx.compose.runtime.collectAsState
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
import com.taocrypt.micmask.voicedl.VoiceDownloads
import com.taocrypt.micmask.voicedl.formatVoiceSize
import com.taocrypt.micmask.voicedl.parseCustomSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text

/**
 * Descargar voces (fase 14): lista larga de las dos fuentes de Dujani
 * (Hugging Face juuxn/RVCModels con revisión fijada y voice-models.com).
 * Cada fuente falla por separado sin tumbar la otra. Nada se descarga
 * hasta tocar una voz y aceptar el aviso de derechos. Fase 24: al aceptar,
 * la voz entra en la cola de segundo plano (hasta 3 descargas a la vez,
 * instalación secuencial, persistente al retroceder o cerrar la app) y se
 * puede seguir tocando otras voces; el progreso real por bytes se ve en
 * las barras de arriba y en la notificación. Se verifica contra
 * tamaño/SHA-256 cuando la fuente los publica y se importa con el flujo
 * validado, activando la voz nueva si aparece.
 */
/** No. 39: voz intentada en Descargar de nuevo sin fuente guardada;
 *  al abrir Descargar voces se busca y preselecciona su ficha. */
object RedownloadTarget {
    @Volatile var installedName: String? = null
    @Volatile var label: String? = null
}

@Composable
internal fun VoiceDownloadPage(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val targetName = remember { RedownloadTarget.installedName }
    val targetLabel = remember { RedownloadTarget.label ?: targetName }
    var query by remember { mutableStateOf(targetLabel ?: "") }
    var preselectedId by remember { mutableStateOf<String?>(null) }
    var targetChecked by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var catalog by remember { mutableStateOf<VoiceDownloadNet.Catalog?>(null) }
    var consent by remember { mutableStateOf<RemoteVoice?>(null) }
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

    LaunchedEffect(Unit) { load(targetLabel ?: "") }

    // Fase 24: aceptar encola en segundo plano y no bloquea la pantalla;
    // se pueden encolar más voces seguidas y retroceder sin cancelar.
    LaunchedEffect(vm) {
        VoiceDownloads.setInstaller(ctx) { voice, files, samples -> installDownloadedVoice(vm, voice, files, samples) }
    }

    fun startDownload(voice: RemoteVoice) {
        consent = null
        // Descargar de nuevo: borrar primero la voz instalada sin residuos.
        targetName?.let { vm.deleteVoice(it) }
        RedownloadTarget.installedName = null; RedownloadTarget.label = null
        VoiceDownloads.enqueue(ctx, voice)
    }

    val jobsNow by remember { VoiceDownloads.init(ctx).jobs }
        .collectAsState()
    val targetInstalling = targetName != null && jobsNow.any { j ->
        j.unfinished && com.taocrypt.micmask.samples.OfficialSamples
            .matchesName(targetName, j.voice.name)
    }
    val voices = catalog?.voices.orEmpty()
    val exactMatches = remember(voices, targetName) {
        if (targetName == null) emptyList()
        else com.taocrypt.micmask.voicedl.exactVoiceMatches(targetName, voices)
    }
    LaunchedEffect(catalog, loading) {
        if (targetName != null && !loading && catalog != null && !targetChecked) {
            targetChecked = true
            if (exactMatches.size == 1) {
                preselectedId = exactMatches[0].id
                consent = exactMatches[0]
            }
        }
    }
    LazyColumn(
        Modifier.fillMaxSize().navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item { com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer() }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Text(
                    tr("Busca y descarga voces RVC de terceros. Nada se descarga hasta que toques una voz y aceptes."),
                    fontSize = persFontSize(14f), color = DesignMuted,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    tr("界面：Puedes encolar varias voces (hasta 3 descargas a la vez): siguen en segundo plano aunque salgas de esta pantalla, y se instalan una a una en orden de finalización."),
                    fontSize = persFontSize(14f), color = DesignMuted,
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
                        Modifier.futuristicButton(persShape(), selected = true)
                            .clickable { showAddSource = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        Text("+", fontSize = persFontSize(17f), color = DesignText)
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier.futuristicButton(persShape(), selected = true)
                            .clickable { if (!loading) load(query.trim()) }
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                    ) {
                        Text(tr("Buscar"), fontSize = persFontSize(17f), color = DesignText)
                    }
                }
            }
        }
        // Barras sincronizadas de la cola, arriba bajo la descripción.
        item {
            VoiceDownloadBars(vm, Modifier.fillMaxWidth().padding(horizontal = 20.dp))
        }
        if (targetName != null) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Text(tr("界面：Descargar de nuevo «{0}»: se busca su ficha automáticamente.", targetLabel ?: targetName),
                        fontSize = persFontSize(14f), color = DesignGreen)
                    if (!loading && targetChecked) Text(
                        when {
                            targetInstalling -> tr("界面：Esa voz ya se está descargando o instalando; sigue su progreso arriba.")
                            exactMatches.size == 1 -> tr("界面：Ficha exacta preseleccionada: {0}", exactMatches[0].name)
                            exactMatches.size > 1 -> tr("界面：Varias fichas con ese nombre: elige una de la lista.")
                            else -> tr("界面：No se encontró esa voz en las fuentes; no se borró nada.")
                        }, fontSize = persFontSize(14f),
                        color = if (exactMatches.isEmpty() && !targetInstalling) DesignRed else DesignMuted)
                }
            }
        }
        if (loading) {
            item {
                Text(
                    tr("Cargando voces de las fuentes…"),
                    fontSize = persFontSize(17f), color = DesignMuted,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        catalog?.hfError?.let { err ->
            item {
                Text(
                    tr("Hugging Face no respondió: {0}", err),
                    fontSize = persFontSize(14f), color = DesignRed,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        catalog?.vmError?.let { err ->
            item {
                Text(
                    tr("voice-models.com no respondió: {0}", err),
                    fontSize = persFontSize(14f), color = DesignRed,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        catalog?.customErrors?.forEach { err ->
            item {
                Text(tr("Fuente agregada no respondió: {0}", err),
                    fontSize = persFontSize(14f), color = DesignRed,
                    modifier = Modifier.padding(horizontal = 20.dp))
            }
        }
        if (customSources.isNotEmpty()) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                    Text(tr("Fuentes agregadas"), fontSize = persFontSize(14f), color = DesignMuted)
                    customSources.forEach { src ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(parseCustomSource(src)?.label ?: src, fontSize = persFontSize(14f),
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
                    fontSize = persFontSize(14f), color = DesignMuted,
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
                        fontSize = persFontSize(17f), color = DesignMuted,
                    )
                    Spacer(Modifier.height(8.dp))
                    TextButton(tr("Reintentar"), onClick = { load(searched, force = true) })
                }
            }
        }
        items(voices, key = { it.id }) { voice ->
            VoiceCard(onClick = { consent = voice }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HexIcon(Icons.Outlined.CloudDownload, null, 52.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        if (voice.id == preselectedId) Text(tr("界面：PRESELECCIONADA"),
                            fontSize = persFontSize(13f), color = DesignGreen)
                        Text(
                            voice.name, fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold),
                            color = DesignText, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                        val size = formatVoiceSize(voice.sizeBytes, voice.sizeExact)
                            ?: tr("Tamaño no publicado")
                        val format = voice.format.ifBlank { tr("Formato en la ficha") }
                        Text(
                            listOf(voice.sourceLabel, format, size, voice.detail)
                                .filter { it.isNotBlank() }.joinToString(" · "),
                            fontSize = persFontSize(14f), color = DesignMuted,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("›", fontSize = persFontSize(28f), color = DesignGreen)
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }

    if (showAddSource) {
        WindowDialog(show = true, title = tr("Agregar fuente de voces"),
            onDismissRequest = { showAddSource = false }) {
            Text(tr("Pega un enlace de un repositorio de Hugging Face, de voice-models.com o un ZIP directo de una voz. Sus voces se anexarán a la lista. Solo se descarga lo que toques y aceptes."),
                fontSize = persFontSize(14f))
            Spacer(Modifier.height(10.dp))
            TextField(value = newSourceUrl, onValueChange = { newSourceUrl = it; addSourceError = null },
                label = tr("Enlace de la fuente"), singleLine = true, modifier = Modifier.fillMaxWidth())
            addSourceError?.let { Text(it, fontSize = persFontSize(14f), color = DesignRed,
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
                fontSize = persFontSize(17f),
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

}

/** Tarjeta con el mismo formato visual que Importar ZIP en la biblioteca. */
@Composable
private fun VoiceCard(onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = persShape()
    var m = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        .futuristicSurface(shape)
    if (onClick != null) m = m.clickable { onClick() }
    // Columna, no Box: varias filas nunca se enciman (captura es.27).
    Box(m.padding(14.dp)) { Column { content() } }
}
