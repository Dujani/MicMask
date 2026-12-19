package com.taocrypt.micmask.ui2

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.tr
import com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer
import com.taocrypt.micmask.ui2.chrome.GlassDropdownPreference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.roundToInt

private val PersPad = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp)

@Composable
private fun sectionLabel(section: PersSection): String = when (section) {
    PersSection.GLOBAL -> tr("界面：General")
    PersSection.VOICE_CHANGE -> tr("界面：Cambiar voz")
    PersSection.LINK -> tr("界面：Transmitir")
    PersSection.VOICE -> tr("界面：Voz")
    PersSection.SETTINGS -> tr("界面：Ajustes")
    PersSection.DIALOGS -> tr("界面：Diálogos")
    PersSection.FLOATING -> tr("界面：Flotante")
}

@Composable
private fun PersSliderRow(
    label: String,
    value: Int,
    range: IntRange,
    suffix: String = "",
    onChange: (Int) -> Unit,
) {
    val cfg = persConfig(); val c = persColors()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = cfg.textStyle(17f, PERS_CAT_GENERAL, 500, c.text), color = c.text)
            Text("$value$suffix", style = cfg.textStyle(14f, PERS_CAT_DESC, 600, c.accent), color = c.accent)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(range.first, range.last)) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = (range.last - range.first - 1).coerceAtLeast(0),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersColorRow(label: String, value: Long, onChange: (Long) -> Unit) {
    val cfg = persConfig(); val c = persColors(); val shape = persShape()
    var picker by remember { mutableStateOf(false) }
    val swatches = listOf(
        0xFF000000L, 0xFF151114L, 0xFFFFFFFFL, 0xFFF2EDEAL, 0xFFB9A8A4L,
        0xFFFF1F4DL, 0xFF00FF9DL, 0xFF00E5FFL, 0xFF2979FFL, 0xFF7C4DFFL,
        0xFFFF4081L, 0xFFFF8F00L, 0xFFFFC400L, 0xFF00C853L, 0xFF26A69AL,
        0xFF8FAE5AL, 0xFFD88C6AL, 0xFF90CAF9L,
    )
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), style = cfg.textStyle(17f, PERS_CAT_GENERAL, 500, c.text), color = c.text)
            TextButton(
                tr("界面：Heredar diseño") + if (value == -1L) " ✓" else "",
                onClick = { onChange(-1L) }, minHeight = 40.dp,
                colors = if (value == -1L) ButtonDefaults.textButtonColorsPrimary() else null,
            )
        }
        // No. 37: HEREDAR DISEÑO separado, arriba de los colores.
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            swatches.forEach { argb ->
                val selected = value == argb
                Box(
                    Modifier.size(36.dp).clip(shape).background(Color(argb.toInt()))
                        .border(persBorderWidth(if (selected) 3f else 1f), if (selected) c.accent else c.contour, shape)
                        .clickable { onChange(argb) }
                )
            }
            // Botón final, mismo tamaño: color personalizado libre.
            val custom = value != -1L && value !in swatches
            Box(
                Modifier.size(36.dp).clip(shape)
                    .background(
                        if (custom) Brush.linearGradient(listOf(Color(value.toInt()), Color(value.toInt())))
                        else Brush.sweepGradient(listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red))
                    )
                    .border(persBorderWidth(if (custom) 3f else 1f), if (custom) c.accent else c.contour, shape)
                    .clickable { picker = true },
                contentAlignment = Alignment.Center,
            ) {
                Text("+", style = cfg.textStyle(20f, PERS_CAT_BUTTON, 700, Color.White), color = Color.White)
            }
        }
    }
    if (picker) {
        PersCustomColorDialog(
            initial = if (value == -1L) c.accent else Color(value.toInt()),
            onDismiss = { picker = false },
            onApply = { argb -> picker = false; onChange(argb) },
        )
    }
}

/** Selector libre No. 37: HSV + RGB + HEX, con vista previa y aplicar/cancelar. */
@Composable
private fun PersCustomColorDialog(initial: Color, onDismiss: () -> Unit, onApply: (Long) -> Unit) {
    val cfg = persConfig(); val c = persColors(); val shape = persShape()
    var hue by remember { mutableFloatStateOf(0f) }
    var sat by remember { mutableFloatStateOf(1f) }
    var bri by remember { mutableFloatStateOf(1f) }
    var red by remember { mutableFloatStateOf(initial.red * 255f) }
    var green by remember { mutableFloatStateOf(initial.green * 255f) }
    var blue by remember { mutableFloatStateOf(initial.blue * 255f) }
    var hex by remember { mutableStateOf("%06X".format(initial.toArgb() and 0xFFFFFF)) }
    fun fromRgb(r: Float, g: Float, b: Float) {
        red = r; green = g; blue = b
        val hsv = FloatArray(3)
        android.graphics.Color.RGBToHSV(r.roundToInt(), g.roundToInt(), b.roundToInt(), hsv)
        hue = hsv[0]; sat = hsv[1]; bri = hsv[2]
        hex = "%02X%02X%02X".format(r.roundToInt(), g.roundToInt(), b.roundToInt())
    }
    fun fromHsv(h: Float, s2: Float, v: Float) {
        hue = h; sat = s2; bri = v
        val argb = android.graphics.Color.HSVToColor(floatArrayOf(h, s2, v))
        red = android.graphics.Color.red(argb).toFloat()
        green = android.graphics.Color.green(argb).toFloat()
        blue = android.graphics.Color.blue(argb).toFloat()
        hex = "%06X".format(argb and 0xFFFFFF)
    }
    remember { fromRgb(red, green, blue); true }
    val chosen = Color(red.roundToInt(), green.roundToInt(), blue.roundToInt())
    WindowDialog(show = true, title = tr("界面：Color personalizado"), onDismissRequest = onDismiss) {
        Column {
            Box(
                Modifier.fillMaxWidth().height(56.dp).clip(shape).background(chosen)
                    .border(persBorderWidth(1.5f), c.contour, shape),
                contentAlignment = Alignment.Center,
            ) {
                Text("#$hex", style = cfg.textStyle(17f, PERS_CAT_BUTTON, 700, Color.White), color = Color.White)
            }
            Spacer(Modifier.height(8.dp))
            PersSliderRow(tr("界面：Tono"), hue.roundToInt(), 0..360) { fromHsv(it.toFloat(), sat, bri) }
            PersSliderRow(tr("界面：Saturación"), (sat * 100).roundToInt(), 0..100, "%") { fromHsv(hue, it / 100f, bri) }
            PersSliderRow(tr("界面：Brillo"), (bri * 100).roundToInt(), 0..100, "%") { fromHsv(hue, sat, it / 100f) }
            PersSliderRow("R", red.roundToInt(), 0..255) { fromRgb(it.toFloat(), green, blue) }
            PersSliderRow("G", green.roundToInt(), 0..255) { fromRgb(red, it.toFloat(), blue) }
            PersSliderRow("B", blue.roundToInt(), 0..255) { fromRgb(red, green, it.toFloat()) }
            TextField(
                value = hex,
                onValueChange = { raw ->
                    val clean = raw.uppercase().filter { it in "0123456789ABCDEF" }.take(6)
                    hex = clean
                    if (clean.length == 6) {
                        val v = clean.toInt(16)
                        fromRgb(((v shr 16) and 0xFF).toFloat(), ((v shr 8) and 0xFF).toFloat(), (v and 0xFF).toFloat())
                        hex = clean
                    }
                },
                label = "HEX", singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(tr("界面：Cancelar"), onClick = onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    tr("界面：Aplicar color"),
                    onClick = { onApply(0xFF000000L or (chosen.toArgb().toLong() and 0xFFFFFFL)) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
internal fun PersonalizationPage() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var targetName by rememberSaveable { mutableStateOf(PersSection.GLOBAL.name) }
    val target = PersSection.entries.firstOrNull { it.name == targetName } ?: PersSection.GLOBAL
    var profileName by remember { mutableStateOf("") }
    var pendingExport by rememberSaveable { mutableStateOf<String?>(null) }
    var previewSlider by remember { mutableFloatStateOf(0.6f) }
    var previewSwitch by remember { mutableStateOf(true) }
    var previewButton by remember { mutableStateOf(1) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val text = pendingExport
        pendingExport = null
        if (uri != null && text == null) Toast.makeText(ctx,
            tr("No se pudo exportar: vuelve a tocar Exportar."), Toast.LENGTH_SHORT).show()
        if (uri != null && text != null) scope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) }
                        ?: error("sin salida")
                }.isSuccess
            }
            Toast.makeText(ctx, tr(if (ok) "界面：Perfil exportado" else "界面：Archivo de perfil no válido"), Toast.LENGTH_SHORT).show()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val text = withContext(Dispatchers.IO) {
                runCatching {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
            }
            val imported = text?.let { PersonalizationStore.importProfile(ctx, it) }
            Toast.makeText(
                ctx,
                tr(if (imported != null) "界面：Perfil importado" else "界面：Archivo de perfil no válido"),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    val cfg = PersonalizationStore.effective(target)
    val own = PersonalizationStore.isOwn(target)
    fun update(transform: (PersConfig) -> PersConfig) {
        if (target != PersSection.GLOBAL && !PersonalizationStore.isOwn(target)) {
            PersonalizationStore.setOwn(ctx, target, true)
        }
        PersonalizationStore.update(ctx, target, transform(PersonalizationStore.effective(target)))
    }
    // No. 37: un color general se propaga a los apartados propios para que
    // se aplique en TODA la interfaz; heredar (-1) también se propaga.
    fun updateColor(transform: (PersConfig) -> PersConfig) {
        update(transform)
        if (target == PersSection.GLOBAL) {
            PersSection.entries.filter { it != PersSection.GLOBAL && PersonalizationStore.isOwn(it) }
                .forEach { sec ->
                    PersonalizationStore.update(ctx, sec, transform(PersonalizationStore.effective(sec)))
                }
        }
    }

    PersonalizationPreviewScope(cfg) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()) {
        ChromeTopSpacer()
        Card(Modifier.fillMaxWidth().padding(PersPad)) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    tr("界面：Se aplica en vivo a toda la interfaz: pantallas, menús, diálogos, navegación y flotante."),
                    fontSize = persFontSize(14f, PERS_CAT_DESC), color = persColors().muted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Justify,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    tr("界面：Los botones no tienen fondo por defecto: solo contorno. Baja la transparencia si quieres relleno."),
                    fontSize = persFontSize(14f, PERS_CAT_DESC), color = persColors().muted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Justify,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Selector del apartado que se está editando.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PersSection.entries.forEach { sec ->
                val selected = target == sec
                val c = persColors(); val shape = persShape()
                Box(
                    Modifier.clip(shape).background(c.buttonBg)
                        .border(persBorderWidth(if (selected) 2f else 1f), if (selected) c.accent else c.contour, shape)
                        .clickable { targetName = sec.name }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        sectionLabel(sec),
                        style = persConfig().textStyle(17f, PERS_CAT_BUTTON, if (selected) 700 else 500,
                            if (selected) c.accent else c.text),
                        color = if (selected) c.accent else c.text,
                    )
                }
            }
        }

        if (target != PersSection.GLOBAL) {
            Card(Modifier.fillMaxWidth().padding(PersPad)) {
                SwitchPreference(
                    checked = own,
                    onCheckedChange = { PersonalizationStore.setOwn(ctx, target, it) },
                    title = tr("界面：Personalizar este apartado"),
                    summary = tr("界面：Heredar el general"),
                )
            }
        }

        // Vista previa en vivo con la configuración exacta del apartado elegido.
        SmallTitle(tr("界面：Vista previa en vivo"))
        PersonalizationPreviewScope(cfg) {
            val c = persColors()
            Card(Modifier.fillMaxWidth().padding(PersPad)) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HexIcon(Icons.Outlined.Palette, null, 52.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tr("界面：Ejemplo de título"), fontSize = persFontSize(20f, PERS_CAT_TITLE),
                                fontWeight = persFontWeight(FontWeight.Bold), color = c.text)
                            Text(tr("界面：Ejemplo de descripción de la interfaz."),
                                fontSize = persFontSize(14f, PERS_CAT_DESC), color = c.muted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Justify,
                                modifier = Modifier.fillMaxWidth())
                        }
                        Switch(previewSwitch, { previewSwitch = it })
                    }
                    Spacer(Modifier.height(10.dp))
                    // No. 26: vista previa funcional de verdad — la barra mueve
                    // el valor y su relleno, el interruptor cambia de estado y
                    // los botones se seleccionan; el estado se lee debajo.
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(tr("界面：Ejemplo"), Modifier.weight(1f),
                            fontSize = persFontSize(15f), color = c.text)
                        Text("${(previewSlider * 100).roundToInt()}%",
                            fontSize = persFontSize(14f, PERS_CAT_DESC),
                            fontWeight = persFontWeight(FontWeight.Bold), color = c.accent)
                    }
                    Slider(previewSlider, { previewSlider = it }, valueRange = 0f..1f)
                    LinearProgressIndicator(progress = previewSlider)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            tr("界面：Botón") + " 1" + if (previewButton == 1) " ✓" else "",
                            onClick = { previewButton = 1 }, modifier = Modifier.weight(1f),
                            colors = if (previewButton == 1) ButtonDefaults.textButtonColorsPrimary() else null)
                        TextButton(
                            tr("界面：Botón") + " 2" + if (previewButton == 2) " ✓" else "",
                            onClick = { previewButton = 2 }, modifier = Modifier.weight(1f),
                            colors = if (previewButton == 2) ButtonDefaults.textButtonColorsPrimary() else null)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr("界面：Ejemplo: {0}% · interruptor {1} · botón {2} seleccionado",
                            (previewSlider * 100).roundToInt(),
                            tr(if (previewSwitch) "界面：activado" else "界面：desactivado"),
                            previewButton),
                        fontSize = persFontSize(14f, PERS_CAT_DESC), color = c.muted,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }

        // 1. Letra
        SmallTitle("1. " + tr("界面：Letra"))
        Card(Modifier.fillMaxWidth().padding(PersPad)) {
            Column {
                GlassDropdownPreference(
                    items = listOf(tr("界面：Sistema"), tr("界面：Sans"), tr("界面：Serif"),
                        tr("界面：Monoespaciada"), tr("界面：Manuscrita")),
                    selectedIndex = cfg.fontFamily, title = tr("界面：Tipo de letra"),
                    onSelectedIndexChange = { update { c -> c.copy(fontFamily = it) } },
                )
                GlassDropdownPreference(
                    items = listOf(tr("界面：Normal"), tr("界面：Cursiva"), tr("界面：Negrita"),
                        tr("界面：Negrita cursiva")),
                    selectedIndex = cfg.fontStyle, title = tr("界面：Estilo de letra"),
                    onSelectedIndexChange = { update { c -> c.copy(fontStyle = it) } },
                )
                PersSliderRow(tr("界面：Tamaño general"), cfg.generalScale, 70..140, "%") {
                    update { c -> c.copy(generalScale = it) }
                }
                PersSliderRow(tr("界面：Tamaño de títulos"), cfg.titleScale, 70..150, "%") {
                    update { c -> c.copy(titleScale = it) }
                }
                PersSliderRow(tr("界面：Tamaño de descripciones"), cfg.descScale, 70..150, "%") {
                    update { c -> c.copy(descScale = it) }
                }
                PersSliderRow(tr("界面：Tamaño de botones"), cfg.buttonScale, 70..150, "%") {
                    update { c -> c.copy(buttonScale = it) }
                }
                PersSliderRow(tr("界面：Peso de letra"), cfg.fontWeight, 300..900) {
                    update { c -> c.copy(fontWeight = it) }
                }
                PersSliderRow(tr("界面：Espaciado de letra"), cfg.letterSpacing, -5..25) {
                    update { c -> c.copy(letterSpacing = it) }
                }
            }
        }

        // 2. Compactación
        SmallTitle("2. " + tr("界面：Compactación"))
        Card(Modifier.fillMaxWidth().padding(PersPad)) {
            GlassDropdownPreference(
                items = listOf(tr("界面：Compacto"), tr("界面：Medio"), tr("界面：Amplio")),
                selectedIndex = cfg.compaction, title = tr("界面：Densidad de la interfaz"),
                onSelectedIndexChange = { update { c -> c.copy(compaction = it) } },
            )
        }

        // 3. Contornos y formas
        SmallTitle("3. " + tr("界面：Contornos y formas"))
        Card(Modifier.fillMaxWidth().padding(PersPad)) {
            Column {
                GlassDropdownPreference(
                    items = listOf(tr("界面：Diseño"), tr("界面：Cuadrado"), tr("界面：Rectangular"),
                        tr("界面：Redondeado"), tr("界面：Hexagonal")),
                    selectedIndex = cfg.shape, title = tr("界面：Forma"),
                    onSelectedIndexChange = { update { c -> c.copy(shape = it) } },
                )
                PersSliderRow(tr("界面：Redondez"), cfg.roundness, 0..100) {
                    update { c -> c.copy(roundness = it) }
                }
                PersSliderRow(tr("界面：Grosor del contorno"), cfg.borderScale, 0..300, "%") {
                    update { c -> c.copy(borderScale = it) }
                }
                PersColorRow(tr("界面：Color del contorno"), cfg.contour) {
                    updateColor { c -> c.copy(contour = it) }
                }
            }
        }

        // 4. Colores y fondos
        SmallTitle("4. " + tr("界面：Colores y fondos"))
        Card(Modifier.fillMaxWidth().padding(PersPad)) {
            Column {
                PersColorRow(tr("界面：Fondo"), cfg.bg) { updateColor { c -> c.copy(bg = it) } }
                PersColorRow(tr("界面：Tarjetas"), cfg.card) { updateColor { c -> c.copy(card = it) } }
                PersColorRow(tr("界面：Texto"), cfg.text) { updateColor { c -> c.copy(text = it) } }
                PersColorRow(tr("界面：Descripciones"), cfg.muted) { updateColor { c -> c.copy(muted = it) } }
                PersColorRow(tr("界面：Acento"), cfg.accent) { updateColor { c -> c.copy(accent = it) } }
                PersColorRow(tr("界面：Iconos"), cfg.icon) { updateColor { c -> c.copy(icon = it) } }
                PersColorRow(tr("界面：Fondo de botones"), cfg.buttonBg) { v -> updateColor { c -> c.copy(buttonBg = v, buttonBgAlpha = if (v == -1L) 0 else 100) } }
                PersColorRow(tr("界面：Texto de botones"), cfg.buttonText) { updateColor { c -> c.copy(buttonText = it) } }
                // Transparencia 0–100: 100 = totalmente transparente (botones
                // sin fondo por defecto), 0 = fondo sólido. Internamente se
                // guarda la opacidad (100 − transparencia).
                PersSliderRow(tr("界面：Transparencia del fondo de botones"), 100 - cfg.buttonBgAlpha, 0..100) {
                    update { c -> c.copy(buttonBgAlpha = 100 - it) }
                }
                PersSliderRow(tr("界面：Transparencia de tarjetas"), 100 - cfg.cardAlpha, 0..100) {
                    update { c -> c.copy(cardAlpha = 100 - it) }
                }
                PersSliderRow(tr("界面：Transparencia de diálogos y barras"), 100 - cfg.surfaceAlpha, 0..100) {
                    update { c -> c.copy(surfaceAlpha = 100 - it) }
                }
            }
        }

        // 5. Por apartado
        SmallTitle("5. " + tr("界面：Por apartado"))
        Card(Modifier.fillMaxWidth().padding(PersPad)) {
            Column {
                PersSection.entries.filter { it != PersSection.GLOBAL }.forEach { sec ->
                    Row(
                        Modifier.fillMaxWidth().clickable { targetName = sec.name }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(sectionLabel(sec), fontSize = persFontSize(17f),
                                fontWeight = persFontWeight(FontWeight.Medium), color = persColors().text)
                            Text(
                                tr(if (PersonalizationStore.isOwn(sec)) "界面：Personalizar este apartado" else "界面：Heredar el general"),
                                fontSize = persFontSize(14f, PERS_CAT_DESC), color = persColors().muted,
                            )
                        }
                        Switch(
                            checked = PersonalizationStore.isOwn(sec),
                            onCheckedChange = { PersonalizationStore.setOwn(ctx, sec, it) },
                        )
                    }
                }
            }
        }

        // 6. Perfiles
        SmallTitle("6. " + tr("界面：Perfiles"))
        Card(Modifier.fillMaxWidth().padding(PersPad)) {
            Column(Modifier.padding(16.dp)) {
                TextField(
                    value = profileName, onValueChange = { profileName = it.take(60) },
                    label = tr("界面：Nombre del perfil"), singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(tr("界面：Guardar perfil"), onClick = {
                        PersonalizationStore.saveProfile(ctx, profileName)
                        Toast.makeText(ctx, tr("界面：Perfil guardado"), Toast.LENGTH_SHORT).show()
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                    TextButton(tr("界面：Exportar"), onClick = {
                        val name = profileName.trim().ifBlank { tr("界面：Perfiles") }
                        pendingExport = PersProfile(
                            name, CurrentDesign.index,
                            PersonalizationStore.global, PersonalizationStore.overrides,
                        ).exportText()
                        exportLauncher.launch("micmask-personalizacion.json")
                    }, modifier = Modifier.weight(1f))
                    TextButton(tr("界面：Importar"), onClick = {
                        importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                    }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                if (PersonalizationStore.profiles.isEmpty()) {
                    Text(tr("界面：Sin perfiles guardados"), fontSize = persFontSize(14f, PERS_CAT_DESC),
                        color = persColors().muted)
                } else {
                    PersonalizationStore.profiles.forEach { profile ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(profile.name, Modifier.weight(1f), fontSize = persFontSize(17f),
                                fontWeight = persFontWeight(FontWeight.Medium), color = persColors().text)
                            TextButton(tr("界面：Aplicar perfil"), onClick = {
                                PersonalizationStore.applyProfile(ctx, profile)
                                Toast.makeText(ctx, tr("界面：Perfil aplicado"), Toast.LENGTH_SHORT).show()
                            }, minHeight = 40.dp)
                            TextButton(tr("界面：Exportar"), onClick = {
                                pendingExport = profile.exportText()
                                exportLauncher.launch("micmask-personalizacion.json")
                            }, minHeight = 40.dp)
                            TextButton(tr("界面：Eliminar perfil"), onClick = {
                                PersonalizationStore.deleteProfile(ctx, profile.name)
                                Toast.makeText(ctx, tr("界面：Perfil eliminado"), Toast.LENGTH_SHORT).show()
                            }, minHeight = 40.dp)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                TextButton(tr("界面：Restablecer"), onClick = {
                    PersonalizationStore.reset(ctx, target)
                    Toast.makeText(ctx, tr("界面：Personalización restablecida"), Toast.LENGTH_SHORT).show()
                }, modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(24.dp))
    }
    }
}
