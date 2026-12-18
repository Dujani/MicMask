package com.taocrypt.micmask.ui2

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height as heightMod
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width as widthMod
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import com.taocrypt.micmask.R
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taocrypt.micmask.BuildConfig
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.link.LinkHub
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.basic.Text
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Diseño ordenado por Dujani 2026-12-16: Normal imágenes 1-4, Avanzada imágenes 5-8.
// Negro grafito, bordes rojo suave, TODOS los iconos verdes en contorno hexagonal sin fondo,
// tarjetas de esquinas recortadas. Valores de ejemplo de las imágenes NO se copian: datos
// reales o «sin medir»; funciones inexistentes «En preparación» con la misma tarjeta.
// Fase 22: colores del diseño elegido en Temas → Diseño (getters sobre estado Compose)
internal val DesignBg @Composable get() = persColors().bg
internal val DesignCard @Composable get() = persColors().card
internal val DesignRed @Composable get() = persColors().accent
internal val DesignRedDark @Composable get() = persColors().accentDark
internal val DesignGreen @Composable get() = persColors().icon
internal val DesignText @Composable get() = persColors().text
internal val DesignMuted @Composable get() = persColors().muted

// Fase 24: estructura del diseño elegido (formas, borde, padding, degradado).
// El diseño 0 reproduce exactamente lo anterior: cutShape 4/16, hexágono, borde 1, padding 14.
private val designStruct get() = CurrentDesign.palette.structure
@Composable private fun designBorder(scale: Float = 1f) = persBorderWidth(scale)
private fun designPad(base: Float, factor: Float) = (base + (designStruct.cardPaddingDp - 14f) * factor).dp

/** Forma de tarjetas, botones y selectores: diseño elegido o forma de Personalización. */
@Composable
private fun designShape(): Shape = persShape()

/** Fondo de tarjeta: degradado del diseño o color de Personalización, con su transparencia. */
@Composable
private fun Modifier.designCardBackground(): Modifier {
    val brush = designCardBrush()
    return if (brush != null) background(brush) else background(persColors().card)
}

@Composable
private fun Modifier.designSurfaceBackground(): Modifier = background(persColors().surface)

/** Contorno de icono del diseño centrado en [center] con radio [r] (hexágono en el diseño 0). */
private fun designIconPath(shape: DesignIconShape, center: Offset, r: Float): Path {
    val p = Path()
    fun polygon(n: Int, rotDeg: Float = 0f, radius: Float = r) {
        for (i in 0 until n) {
            val a = (2 * PI / n * i - PI / 2 + rotDeg * PI / 180).toFloat()
            val x = center.x + radius * cos(a); val y = center.y + radius * sin(a)
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
    }
    when (shape) {
        DesignIconShape.HEXAGON -> polygon(6)
        DesignIconShape.OCTAGON -> polygon(8, 22.5f)
        DesignIconShape.PENTAGON -> polygon(5)
        DesignIconShape.DIAMOND -> polygon(4)
        DesignIconShape.TRIANGLE -> polygon(3)
        DesignIconShape.CIRCLE -> p.addOval(Rect(center.x - r, center.y - r, center.x + r, center.y + r))
        DesignIconShape.SQUARE -> {
            val h = r * 0.88f
            p.addRect(Rect(center.x - h, center.y - h, center.x + h, center.y + h))
        }
        DesignIconShape.ROUNDED_SQUARE -> {
            val h = r * 0.88f
            p.addRoundRect(RoundRect(Rect(center.x - h, center.y - h, center.x + h, center.y + h),
                CornerRadius(r * 0.38f)))
        }
        DesignIconShape.ARCH -> {
            p.moveTo(center.x - r, center.y + r)
            p.lineTo(center.x - r, center.y)
            p.arcTo(Rect(center.x - r, center.y - r, center.x + r, center.y + r), 180f, 180f, false)
            p.lineTo(center.x + r, center.y + r)
            p.close()
        }
        DesignIconShape.SHIELD -> {
            p.moveTo(center.x - r * 0.85f, center.y - r * 0.9f)
            p.cubicTo(center.x - r * 0.3f, center.y - r * 0.62f, center.x + r * 0.3f, center.y - r * 0.62f,
                center.x + r * 0.85f, center.y - r * 0.9f)
            p.cubicTo(center.x + r * 0.88f, center.y - r * 0.1f, center.x + r * 0.55f, center.y + r * 0.55f,
                center.x, center.y + r)
            p.cubicTo(center.x - r * 0.55f, center.y + r * 0.55f, center.x - r * 0.88f, center.y - r * 0.1f,
                center.x - r * 0.85f, center.y - r * 0.9f)
            p.close()
        }
        DesignIconShape.DROP -> {
            p.moveTo(center.x, center.y - r)
            p.cubicTo(center.x + r * 0.75f, center.y - r * 0.1f, center.x + r * 0.85f, center.y + r * 0.35f,
                center.x + r * 0.55f, center.y + r * 0.72f)
            p.cubicTo(center.x + r * 0.3f, center.y + r, center.x - r * 0.3f, center.y + r,
                center.x - r * 0.55f, center.y + r * 0.72f)
            p.cubicTo(center.x - r * 0.85f, center.y + r * 0.35f, center.x - r * 0.75f, center.y - r * 0.1f,
                center.x, center.y - r)
            p.close()
        }
        DesignIconShape.STAR -> {
            for (i in 0 until 10) {
                val rad = if (i % 2 == 0) r else r * 0.48f
                val a = (PI / 5 * i - PI / 2).toFloat()
                val x = center.x + rad * cos(a); val y = center.y + rad * sin(a)
                if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
            }
            p.close()
        }
    }
    return p
}

/** Dibuja el contorno de icono del diseño con su resplandor y grosor de borde. */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDesignIconOutline(
    color: Color, glowAlpha: Float, inset: Float = 2f,
    iconShape: DesignIconShape = designStruct.iconShape, borderFactor: Float = 1f,
) {
    val r = size.minDimension / 2f - inset
    val path = designIconPath(iconShape, Offset(size.width / 2f, size.height / 2f), r)
    drawPath(path, color.copy(alpha = glowAlpha), style = Stroke(width = 7f * designStruct.borderDp * borderFactor))
    drawPath(path, color, style = Stroke(width = 2.4f * designStruct.borderDp * borderFactor))
}

@Composable
internal fun HexIcon(icon: ImageVector, desc: String?, size: androidx.compose.ui.unit.Dp = 52.dp, tint: Color? = null) {
    val c = persColors(); val iconShape = persIconShape(); val borderFactor = persConfig().borderScale / 100f
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) { drawDesignIconOutline(c.contour, CurrentDesign.palette.glowAlpha, iconShape = iconShape, borderFactor = borderFactor) }
        Icon(icon, desc, tint = tint ?: c.icon, modifier = Modifier.size(size * 0.46f))
    }
}

@Composable
private fun DesignCardBox(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = designShape()
    // No. 32 relieve calcado: sombra de acento, borde degradado acento→resplandor
    // y brillo interior superior, como el relieve de las referencias 01–30.
    val pc = persColors()
    var m = modifier.shadow(if (CurrentDesign.palette.light) 4.dp else EjemploTokens.GLOW_BLUR_DP.dp, shape,
            ambientColor = pc.accent.copy(alpha = CurrentDesign.palette.glowAlpha),
            spotColor = pc.glow.copy(alpha = CurrentDesign.palette.glowAlpha))
        .clip(shape).designCardBackground()
        .border(designBorder(), Brush.verticalGradient(listOf(
            pc.glow.copy(alpha = EjemploTokens.ACTIVE_GLOW_ALPHA),
            pc.contour.copy(alpha = EjemploTokens.LINE_ALPHA),
            pc.accent.copy(alpha = EjemploTokens.ACTIVE_GLOW_ALPHA))), shape)
    if (onClick != null) m = m.clickable { onClick() }
    // Columna, no Box: varias filas nunca se enciman (captura es.27).
    Box(m) {
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(
            Color.White.copy(alpha = if (CurrentDesign.palette.light) 0.35f else EjemploTokens.INSET_GLOW_ALPHA),
            Color.Transparent, Color.Black.copy(alpha = 0.18f)))))
        Box(Modifier.padding(designStruct.cardPaddingDp.dp)) { Column { content() } }
    }
}

/** Cabecera común: logo hexagonal, MicMask AI Español, botón Normal/Avanzada y título de pestaña. */
@Composable
internal fun DesignHeader(page: Int, mode: UiMode, onToggleMode: () -> Unit, status: String, statusSub: String) {
    val titles = listOf(tr("界面：Cambiar voz"), tr("界面：Transmitir"), tr("界面：Voz"), tr("界面：Ajustes"))
    val kickers = listOf(tr("界面：VOZ EN TIEMPO REAL"), tr("界面：VOZ EN TIEMPO REAL"), tr("界面：BIBLIOTECA Y HERRAMIENTAS"), tr("界面：CONFIGURACIÓN"))
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(painterResource(R.drawable.float_logo), null, Modifier.size(52.dp))
            Spacer(Modifier.widthMod(10.dp))
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("MICMASK ", fontSize = persFontSize(24f), fontWeight = persFontWeight(FontWeight(designStruct.titleWeight)), color = DesignText)
                    Text("AI", fontSize = persFontSize(24f), fontWeight = persFontWeight(FontWeight(designStruct.titleWeight)), color = DesignGreen)
                    Spacer(Modifier.widthMod(10.dp))
                    // UN SOLO botón junto a «AI», centrado arriba: muestra el modo actual
                    // (NORMAL/AVANZADA); al presionarlo cambia al otro y otra vez vuelve.
                    Box(Modifier.clip(persShape()).clickable { onToggleMode() }) {
                        HexIcon(Icons.Outlined.SwapHoriz,
                            if (mode == UiMode.NORMAL) "NORMAL" else "AVANZADA", 44.dp)
                    }
                }
                Text(tr("界面：ESPAÑOL"), fontSize = persFontSize(10f), color = DesignRed)
            }
            Spacer(Modifier.weight(1f))
            HexIcon(Icons.Outlined.Notifications, null, 52.dp)
            Spacer(Modifier.widthMod(8.dp))
            HexIcon(Icons.Outlined.Bolt, null, 52.dp)
        }
        Spacer(Modifier.heightMod(14.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(kickers[page], fontSize = persFontSize(11f), color = DesignMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(titles[page], fontSize = (32f * designStruct.titleScale).sp,
                        fontWeight = persFontWeight(FontWeight(designStruct.titleWeight)), color = DesignText)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(Modifier.clip(designShape()).border(designBorder(), DesignGreen.copy(alpha = 0.7f), designShape())
                    .padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(persShape()).background(DesignGreen))
                    Spacer(Modifier.widthMod(6.dp))
                    Text(status, fontSize = persFontSize(14f), color = DesignGreen)
                }
                Text(statusSub, fontSize = persFontSize(14f), color = DesignMuted, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

@Composable
private fun EnvSelector(vm: MainViewModel, open: (String) -> Unit) {
    val labels = listOf("LOCAL", "ONLINE", tr("界面：NUBE"), tr("界面：AUTOMÁTICO"))
    val icons = listOf(Icons.Outlined.Memory, Icons.Outlined.Public, Icons.Outlined.Cloud, Icons.Outlined.AutoAwesome)
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp).clip(designShape())
        .border(designBorder(), DesignRed.copy(alpha = 0.6f), designShape()).designCardBackground().padding(designPad(4f, 0.25f))) {
        labels.forEachIndexed { i, label ->
            val enabled = UiModeLogic.environmentEnabled(i)
            Row(Modifier.weight(1f).clip(designShape())
                .background(persColors().buttonBg)
                .border(designBorder(if (enabled) 1.5f else 1f), if (enabled) DesignGreen else persColors().contour.copy(alpha = 0.45f), designShape())
                .clickable { if (i == 1) open("online") else if (i == 2 || i == 3) open("cloud") else if (!enabled) vm.toast(tr("界面：En preparación: este entorno aún no está implementado")) }
                .padding(vertical = 6.dp), horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically) {
                Icon(icons[i], null, tint = DesignGreen, modifier = Modifier.size(16.dp))
                Spacer(Modifier.widthMod(4.dp))
                Text(label, fontSize = persFontSize(14f, PERS_CAT_BUTTON), fontWeight = persFontWeight(FontWeight.SemiBold),
                    color = if (enabled) DesignText else DesignMuted, maxLines = 1)
            }
        }
    }
}

@Composable
private fun AccessTile(icon: ImageVector, label: String, sub: String = "", on: Boolean = false,
                       modifier: Modifier = Modifier, onClick: () -> Unit) =
    AccessTileContent(label, sub, on, modifier, onClick) { HexIcon(icon, label, 44.dp) }

@Composable
private fun AccessTileContent(label: String, sub: String = "", on: Boolean = false,
                       modifier: Modifier = Modifier, onClick: () -> Unit,
                       iconContent: @Composable () -> Unit) {
    // No. 34: sin puntito de color; selección = borde y texto en acento.
    Column(modifier.clip(designShape())
        .border(designBorder(if (on) 1.5f else 1f),
            if (on) DesignGreen else persColors().contour.copy(alpha = 0.55f), designShape())
        .designCardBackground().clickable { onClick() }.padding(vertical = designPad(8f, 0.5f), horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        iconContent()
        Spacer(Modifier.heightMod(4.dp))
        Text(label, fontSize = persFontSize(11f, PERS_CAT_BUTTON),
            color = if (on) DesignGreen else DesignText,
            fontWeight = if (on) persFontWeight(FontWeight.SemiBold)
                else persFontWeight(FontWeight.Normal),
            textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
        if (sub.isNotEmpty()) Text(sub, fontSize = persFontSize(10f),
            color = if (on) DesignGreen else DesignMuted,
            textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun BigSlider(title: String, desc: String, value: Float, icon: ImageVector, modifier: Modifier, onChange: (Float) -> Unit) {
    DesignCardBox(modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            HexIcon(icon, title, 52.dp)
            Text(title, fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText,
                modifier = Modifier.padding(top = 8.dp))
            Text(desc, fontSize = persFontSize(14f), color = DesignMuted, textAlign = TextAlign.Center)
            Text("%.2f".format(value), fontSize = persFontSize(30f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignRed,
                modifier = Modifier.padding(vertical = 6.dp))
            Slider(value = value.coerceIn(0f, 1f), onValueChange = onChange, valueRange = 0f..1f)
        }
    }
}


/**
 * No. 31 vía A: distribución de Cambiar voz reconstruida desde las
 * referencias 01–30 (medidas en la hoja de contacto de los dos ZIP):
 * cabecera → héroe grande con onda y forma del diseño → selector de
 * 4 modos → tarjetas de acceso/efecto → sliders → monitor → CTA ancho
 * → navegación. En 01–04, 06 y 11 la referencia pone el selector de
 * modo primero y el CTA como héroe; en el resto manda el héroe.
 * Solo cambia la distribución visual: Iniciar/Detener, modos, Shizuku,
 * Monitorización, Preset, Efectos, SoundBoard, Índice, Protección y
 * Tono son las acciones reales de siempre, con datos reales o
 * «sin medir». El diseño 0 conserva su distribución actual intacta.
 */
@Composable
private fun RefHero(vm: MainViewModel, st: UiState, mine: Boolean, onStart: () -> Unit) {
    val pc = persColors(); val pal = CurrentDesign.palette
    DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.clip(designShape()).border(designBorder(), DesignGreen.copy(alpha = 0.7f), designShape())
                    .padding(horizontal = 10.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(DesignGreen))
                    Spacer(Modifier.widthMod(6.dp))
                    Text(if (mine) tr("界面：EN VIVO") else tr("界面：EN ESPERA"),
                        fontSize = persFontSize(11f), color = DesignGreen, maxLines = 1)
                }
                Spacer(Modifier.weight(1f))
                Text(tr("界面：Latencia") + ": " + if (st.livePerf.isNotEmpty()) st.livePerf else tr("界面：sin medir"),
                    fontSize = persFontSize(11f), color = DesignMuted, maxLines = 1,
                    overflow = TextOverflow.Ellipsis)
            }
            Box(Modifier.size(196.dp).clickable { onStart() }, contentAlignment = Alignment.Center) {
                val heroShape = if (persConfig().shape == 0) pal.hero else persIconShape()
                val pBorder = persConfig().borderScale / 100f
                Canvas(Modifier.size(196.dp)) {
                    val r = size.minDimension / 2f - 6f
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawWaveBars(c, size.width * 1.9f, size.height * 0.42f, pc.glow.copy(alpha = 0.5f))
                    val path = designOutlinePath(heroShape, c, r * 0.72f)
                    val inner = designOutlinePath(heroShape, c, r * 0.60f)
                    drawPath(path, Brush.radialGradient(
                        listOf(pc.accentDark.copy(alpha = 0.65f), pc.card.copy(alpha = 0.3f)),
                        center = c, radius = r))
                    drawPath(path, (if (mine) pc.icon else pc.contour).copy(alpha = pal.glowAlpha),
                        style = Stroke(width = 14f * designStruct.borderDp * pBorder))
                    drawPath(path, if (mine) pc.icon else pc.contour,
                        style = Stroke(width = 3.2f * designStruct.borderDp * pBorder))
                    drawPath(inner, pc.glow.copy(alpha = 0.6f),
                        style = Stroke(width = 1.8f * designStruct.borderDp * pBorder))
                }
                Icon(Icons.Outlined.Mic, null, tint = if (mine) DesignGreen else DesignText,
                    modifier = Modifier.size(56.dp))
            }
            Text(if (st.liveVoice.isEmpty()) tr("界面：Sin voz") else vm.voiceLabel(st.liveVoice),
                fontSize = persFontSize(24f), fontWeight = persFontWeight(FontWeight(designStruct.titleWeight)),
                color = DesignText, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center)
            Text(tr("界面：Voz activa") + " · RVC · RMVPE", fontSize = persFontSize(11f),
                color = DesignGreen, maxLines = 1)
        }
    }
}

@Composable
private fun RefEnvSelector(vm: MainViewModel, open: (String) -> Unit) {
    val labels = listOf("LOCAL", "ONLINE", tr("界面：NUBE"), tr("界面：AUTOMÁTICO"))
    val icons = listOf(Icons.Outlined.PhoneAndroid, Icons.Outlined.Public,
        Icons.Outlined.Cloud, Icons.Outlined.AutoAwesome)
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        labels.forEachIndexed { i, label ->
            val enabled = UiModeLogic.environmentEnabled(i)
            val pc = persColors()
            Column(Modifier.weight(1f).clip(designShape())
                .background(if (i == 0) Brush.horizontalGradient(listOf(pc.accent, pc.glow))
                    else Brush.horizontalGradient(listOf(pc.card, pc.card)))
                .border(designBorder(if (i == 0) 1.5f else 1f),
                    if (i == 0) pc.glow else pc.contour.copy(alpha = 0.55f), designShape())
                .clickable { if (i == 1) open("online") else if (i == 2 || i == 3) open("cloud")
                    else if (!enabled) vm.toast(tr("界面：En preparación: este entorno aún no está implementado")) }
                .padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(icons[i], null, tint = if (i == 0) DesignText else DesignGreen,
                    modifier = Modifier.size(26.dp))
                Spacer(Modifier.heightMod(4.dp))
                Text(label, fontSize = persFontSize(11f, PERS_CAT_BUTTON),
                    fontWeight = persFontWeight(FontWeight.SemiBold),
                    color = if (enabled || i == 0) DesignText else DesignMuted,
                    maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun RefSliders(vm: MainViewModel, st: UiState) {
    DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column {
            @Composable fun row(label: String, valueText: String, v: Float,
                                range: ClosedFloatingPointRange<Float>, on: (Float) -> Unit) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, fontSize = persFontSize(12f), color = DesignText,
                        modifier = Modifier.widthMod(118.dp), maxLines = 1, softWrap = false)
                    Box(Modifier.weight(1f)) { Slider(value = v, onValueChange = on, valueRange = range) }
                    Text(valueText, fontSize = persFontSize(14f),
                        fontWeight = persFontWeight(FontWeight.Bold), color = DesignGreen,
                        modifier = Modifier.widthMod(52.dp), textAlign = TextAlign.End, maxLines = 1)
                }
            }
            row(tr("界面：Índice"), "${(st.indexRate * 100).toInt()}%",
                st.indexRate.coerceIn(0f, 1f), 0f..1f) { vm.setIndexRate(it) }
            row(tr("界面：Protección"), "${(st.protect * 100).toInt()}%",
                st.protect.coerceIn(0f, 1f), 0f..1f) { vm.setProtect(it) }
            row(tr("界面：Tono"), "%+.1f".format(st.aiSemis),
                st.aiSemis.coerceIn(-24f, 24f), -24f..24f) { vm.setAiSemis(it) }
        }
    }
}

@Composable
private fun RefMonitor(vm: MainViewModel, st: UiState, mine: Boolean) {
    DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HexIcon(Icons.Outlined.Memory, null, 44.dp)
                Spacer(Modifier.widthMod(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("NPU · " + tr("界面：Monitorización"), fontSize = persFontSize(17f),
                        fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText, maxLines = 1)
                    Text(if (vm.aiHubNpu()) "Snapdragon" else tr("界面：Sin usar"),
                        fontSize = persFontSize(11f), color = DesignMuted, maxLines = 1)
                }
                Text(if (mine) "● " + tr("界面：EN VIVO") else tr("界面：EN ESPERA"),
                    fontSize = persFontSize(11f), color = DesignGreen, maxLines = 1)
            }
            if (mine) PerfMetricsLine()
            Text("⚡ " + tr("界面：Latencia") + ": " +
                if (st.livePerf.isNotEmpty()) st.livePerf else tr("界面：sin medir"),
                fontSize = persFontSize(14f), color = DesignRed, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun RefCta(mine: Boolean, onStart: () -> Unit) {
    val pc = persColors()
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(designShape())
        .background(Brush.horizontalGradient(listOf(pc.accentDark, pc.accent, pc.glow)))
        .border(designBorder(1.5f), pc.glow, designShape())
        .clickable { onStart() }.padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Mic, null, tint = DesignText, modifier = Modifier.size(30.dp))
                Spacer(Modifier.widthMod(10.dp))
                Text(if (mine) tr("界面：Detener") else tr("界面：Iniciar"),
                    fontSize = persFontSize(28f, PERS_CAT_BUTTON),
                    fontWeight = persFontWeight(FontWeight.Bold), color = DesignText)
            }
            Text(if (mine) tr("界面：Cambio de voz activo") else tr("界面：Activar cambio de voz"),
                fontSize = persFontSize(11f), color = DesignText)
        }
    }
}

@Composable
private fun ReferenceVoicePage(vm: MainViewModel, st: UiState, open: (String) -> Unit,
                               goTab: (Int) -> Unit, mine: Boolean) {
    val onStart: () -> Unit = {
        when {
            mine -> vm.startMode(0)
            st.liveVoice.isEmpty() -> { vm.toast(tr("界面：Primero descarga o importa una voz en la pestaña Voz")); goTab(2) }
            else -> { vm.toast(tr("界面：Iniciando cambio de voz…")); vm.startMode(0) }
        }
    }
    // No. 33: distribución pantalla por pantalla de las referencias 1-30:
    // héroe con onda en los 30 (antes 01-04/06/11 no lo tenían), selector
    // de modo, cuadrícula de efectos/accesos 3x2 como en las láminas,
    // sliders, monitor, CTA ancho y fila de estado con datos reales.
    val modeFirst = CurrentDesign.palette.number in setOf(1, 2, 3, 4, 6, 11)
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (modeFirst) {
            RefEnvSelector(vm, open)
            RefHero(vm, st, mine, onStart)
        } else {
            RefHero(vm, st, mine, onStart)
            RefEnvSelector(vm, open)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccessTile(Icons.Outlined.WaterDrop, "Shizuku", on = !st.speakerMode, modifier = Modifier.weight(1f)) {
                vm.toast(if (st.speakerMode) tr("界面：Shizuku no autorizado: modo normal") else tr("界面：Shizuku activo"))
            }
            AccessTile(Icons.Outlined.Headphones, tr("界面：Monitorización"), on = st.liveMonitor, modifier = Modifier.weight(1f)) {
                vm.requestLiveMonitor(!st.liveMonitor)
            }
            AccessTileContent(tr("界面：Preset {0}", com.taocrypt.micmask.DeviceBrand.currentBrand()),
                sub = com.taocrypt.micmask.DeviceBrand.currentModelName(), modifier = Modifier.weight(1f),
                onClick = { vm.applyRedMagicPreset() }) {
                BrandHexIcon(com.taocrypt.micmask.DeviceBrand.currentBrand(), 44.dp)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccessTile(Icons.Outlined.AutoAwesome, tr("界面：Efectos"), modifier = Modifier.weight(1f)) { vm.setVoiceTab(1) }
            AccessTile(Icons.Outlined.GraphicEq, "SoundBoard", modifier = Modifier.weight(1f)) { goTab(2) }
            AccessTile(Icons.Outlined.Mic, tr("界面：Voz activa"), on = mine, modifier = Modifier.weight(1f)) { goTab(2) }
        }
        RefSliders(vm, st)
        RefMonitor(vm, st, mine)
        RefCta(mine, onStart)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccessTile(Icons.Outlined.WaterDrop, "Shizuku",
                on = !st.speakerMode, modifier = Modifier.weight(1f)) {
                vm.toast(if (st.speakerMode) tr("界面：Shizuku no autorizado: modo normal") else tr("界面：Shizuku activo"))
            }
            AccessTile(Icons.Outlined.PhoneAndroid, "LOCAL", on = true, modifier = Modifier.weight(1f)) { }
            AccessTile(Icons.Outlined.Memory, if (vm.aiHubNpu()) "NPU" else tr("界面：Sin usar"),
                on = vm.aiHubNpu(), modifier = Modifier.weight(1f)) { goTab(3) }
            // No. 34: ALTAVOZ cuarto botón — oír la voz procesada por el
            // altavoz (como un vídeo); sin seleccionar se transmite sin
            // oírse. Estado persistido (monitor), aviso/forzar sin
            // auriculares y anti-feedback AEC/ganancia/corte.
            AccessTile(Icons.Outlined.VolumeUp, tr("界面：Altavoz"),
                on = st.liveMonitor, modifier = Modifier.weight(1f)) {
                vm.requestLiveMonitor(!st.liveMonitor)
            }
        }
    }
}

/** Imagen 1 (Normal) y 5 (Avanzada): Cambiar voz. */
@Composable
internal fun DesignVoicePage(vm: MainViewModel, st: UiState, mode: UiMode, open: (String) -> Unit, goTab: (Int) -> Unit) {
    val mine = st.liveOn && st.liveMode == 0
    // Medición preparada para lectura por ADB (autorizada por Dujani 2026-12-16, sin instalar
    // por ADB ni capturas): registro claro sin datos personales con motor, NPU, Shizuku y
    // latencia real del motor si hay datos, o «sin medir».
    LaunchedEffect(mode, st.liveOn, st.livePerf) {
        runCatching { com.taocrypt.micmask.L.i(
            "UI-MEDICION modo=" + (if (mode == UiMode.ADVANCED) "AVANZADA" else "NORMAL") +
            " motor=RVC/RMVPE npu=" + (if (vm.aiHubNpu()) "si" else "no") +
            " shizuku=" + (if (st.speakerMode) "no-autorizado" else "activo") +
            " enVivo=" + mine + " latencia=" + st.livePerf.ifEmpty { "sin medir" }) }
    }
    if (mode == UiMode.NORMAL && CurrentDesign.palette.number in 1..30) {
        ReferenceVoicePage(vm, st, open, goTab, mine)
        return
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        EnvSelector(vm, open)
        Spacer(Modifier.heightMod(16.dp))
        if (mode == UiMode.NORMAL) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigSlider(tr("界面：Índice"), tr("界面：Afecta similitud de la voz"), st.indexRate, Icons.Outlined.Tune,
                    Modifier.weight(1f)) { vm.setIndexRate(it) }
                // Botón central Iniciar/Detener real con la forma del diseño (hexagonal en el diseño 0;
                // corrección Dujani: debe funcionar o guiar)
                Box(Modifier.size(168.dp).clickable {
                    when {
                        mine -> vm.startMode(0)
                        st.liveVoice.isEmpty() -> { vm.toast(tr("界面：Primero descarga o importa una voz en la pestaña Voz")); goTab(2) }
                        else -> { vm.toast(tr("界面：Iniciando cambio de voz…")); vm.startMode(0) }
                    }
                }, contentAlignment = Alignment.Center) {
                    val pc = persColors(); val pBorder = persConfig().borderScale / 100f
                    // No. 28: héroe con la forma de la imagen del diseño
                    // (hexágono/octógono/círculo…), doble contorno con
                    // resplandor y onda detrás, como en el paquete oficial.
                    val heroShape = if (persConfig().shape == 0) CurrentDesign.palette.hero
                        else persIconShape()
                    Canvas(Modifier.size(168.dp)) {
                        val r = size.minDimension / 2f - 4f
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val path = designOutlinePath(heroShape, c, r)
                        val inner = designOutlinePath(heroShape, c, r * 0.86f)
                        drawPath(path, Brush.radialGradient(
                            listOf(pc.accentDark.copy(alpha = 0.55f), pc.card.copy(alpha = 0.25f)),
                            center = c, radius = r))
                        drawWaveBars(c, size.width * 0.78f, size.height * 0.30f,
                            pc.glow.copy(alpha = 0.35f))
                        drawPath(path, (if (mine) pc.icon else pc.contour)
                            .copy(alpha = CurrentDesign.palette.glowAlpha),
                            style = Stroke(width = 12f * designStruct.borderDp * pBorder))
                        drawPath(path, if (mine) pc.icon else pc.contour,
                            style = Stroke(width = 3f * designStruct.borderDp * pBorder))
                        drawPath(inner, pc.glow.copy(alpha = 0.55f),
                            style = Stroke(width = 1.6f * designStruct.borderDp * pBorder))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Outlined.PowerSettingsNew, null, tint = if (mine) DesignGreen else DesignText, modifier = Modifier.size(34.dp))
                        Text(if (mine) tr("界面：Detener") else tr("界面：Iniciar"), fontSize = persFontSize(24f, PERS_CAT_BUTTON),
                            fontWeight = persFontWeight(FontWeight.Bold), color = DesignText)
                        Text(if (mine) tr("界面：Cambio de voz activo") else tr("界面：Activar cambio de voz"),
                            fontSize = persFontSize(14f), color = DesignMuted)
                    }
                }
                BigSlider(tr("界面：Protección"), tr("界面：Evita artefactos y respiraciones"), st.protect, Icons.Outlined.Shield,
                    Modifier.weight(1f)) { vm.setProtect(it) }
            }
            Text(tr("界面：Pulsa para empezar a transformar tu voz"), fontSize = persFontSize(14f), color = DesignMuted,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccessTile(Icons.Outlined.WaterDrop, "Shizuku", on = !st.speakerMode, modifier = Modifier.weight(1f)) {
                    vm.toast(if (st.speakerMode) tr("界面：Shizuku no autorizado: modo normal") else tr("界面：Shizuku activo"))
                }
                AccessTile(Icons.Outlined.Headphones, tr("界面：Monitorización"), on = st.liveMonitor, modifier = Modifier.weight(1f)) {
                    vm.requestLiveMonitor(!st.liveMonitor)
                }
                AccessTileContent(tr("界面：Preset {0}", com.taocrypt.micmask.DeviceBrand.currentBrand()),
                    sub = com.taocrypt.micmask.DeviceBrand.currentModelName(), modifier = Modifier.weight(1f),
                    onClick = { vm.applyRedMagicPreset() }) {
                    BrandHexIcon(com.taocrypt.micmask.DeviceBrand.currentBrand(), 44.dp)
                }
                AccessTile(Icons.Outlined.AutoAwesome, tr("界面：Efectos"), modifier = Modifier.weight(1f)) { vm.setVoiceTab(1) }
                AccessTile(Icons.Outlined.GraphicEq, "SoundBoard", modifier = Modifier.weight(1f)) { goTab(2) }
            }
        } else {
            // Panel profesional (imagen 5): datos reales o «sin medir»
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DesignCardBox(Modifier.weight(1f)) { Column {
                    Text(tr("界面：Motor"), fontSize = persFontSize(14f), color = DesignMuted)
                    Text("RVC · RMVPE", fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText) } }
                DesignCardBox(Modifier.weight(1f)) { Column {
                    Text("NPU", fontSize = persFontSize(14f), color = DesignMuted)
                    Text(if (vm.aiHubNpu()) "Snapdragon" else tr("界面：Sin usar"), fontSize = persFontSize(17f),
                        fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText) } }
                DesignCardBox(Modifier.weight(1f)) { Column {
                    Text(tr("界面：Latencia"), fontSize = persFontSize(14f), color = DesignMuted)
                    Text(if (st.livePerf.isNotEmpty()) st.livePerf else tr("界面：sin medir"), fontSize = persFontSize(17f),
                        fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignRed, maxLines = 1, overflow = TextOverflow.Ellipsis) } }
            }
            Spacer(Modifier.heightMod(10.dp))
            DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HexIcon(Icons.Outlined.GraphicEq, null, 52.dp)
                        Spacer(Modifier.widthMod(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tr("界面：FORMA DE ONDA EN VIVO"), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText)
                            Text(tr("界面：ENTRADA → PROCESADA"), fontSize = persFontSize(11f), color = DesignMuted)
                        }
                        Text(if (mine) "● " + tr("界面：EN DIRECTO") else tr("界面：Sin señal"), fontSize = persFontSize(14f), color = DesignGreen)
                    }
                    // Onda solo con nivel real de grabación; sin datos, estado vacío honesto
                    if (st.recLevel > 0f) {
                        val waveColor = DesignGreen
                        Canvas(Modifier.fillMaxWidth().heightMod(90.dp).padding(top = 8.dp)) {
                            val n = 48; val w = size.width / n
                            for (i in 0 until n) {
                                val h = (st.recLevel * (0.35f + 0.65f * kotlin.math.abs(sin(i * 0.7f)))) * size.height
                                drawLine(waveColor, Offset(i * w + w / 2, (size.height - h) / 2),
                                    Offset(i * w + w / 2, (size.height + h) / 2), strokeWidth = w * 0.55f)
                            }
                        }
                    } else Text(tr("界面：Sin datos de audio todavía: inicia el cambio de voz o graba para ver la onda real."),
                        fontSize = persFontSize(14f), color = DesignMuted, modifier = Modifier.padding(top = 10.dp))
                }
            }
            Spacer(Modifier.heightMod(10.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigSlider(tr("界面：Índice"), tr("界面：CONVERSIÓN DE VOZ"), st.indexRate, Icons.Outlined.GraphicEq,
                    Modifier.weight(1f)) { vm.setIndexRate(it) }
                BigSlider(tr("界面：Protección"), tr("界面：ESTABILIDAD"), st.protect, Icons.Outlined.Shield,
                    Modifier.weight(1f)) { vm.setProtect(it) }
            }
            Spacer(Modifier.heightMod(10.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DesignCardBox(Modifier.weight(1f)) { Column {
                    Text(tr("界面：Tono"), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText)
                    Text("PITCH / FORMANTE", fontSize = persFontSize(11f), color = DesignMuted)
                    Text(tr("界面：{0} semitonos", "%+.1f".format(st.aiSemis)), fontSize = persFontSize(20f),
                        fontWeight = persFontWeight(FontWeight.Bold), color = DesignGreen)
                    Slider(value = st.aiSemis.coerceIn(-24f, 24f), onValueChange = { vm.setAiSemis(it) }, valueRange = -24f..24f)
                } }
                DesignCardBox(Modifier.weight(1f)) { Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ALKOVE FOCUS", fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText)
                            Text(tr("界面：ENFOQUE DE VOZ"), fontSize = persFontSize(11f), color = DesignMuted)
                        }
                        Switch(checked = vm.vpMode() == 2, onCheckedChange = { vm.setVpMode(if (it) 2 else 0) {} })
                    }
                    Text(tr("界面：Aislamiento del entorno"), fontSize = persFontSize(14f), color = DesignMuted,
                        modifier = Modifier.padding(top = 8.dp))
                    Text(tr("界面：Reduce ruido y realza voz."), fontSize = persFontSize(14f), color = DesignMuted)
                } }
            }
            Spacer(Modifier.heightMod(10.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AccessTile(Icons.Outlined.AutoAwesome, tr("界面：Efectos"), tr("界面：CADENA FX"), modifier = Modifier.weight(1f)) { vm.setVoiceTab(1) }
                AccessTile(Icons.Outlined.GraphicEq, "SoundBoard", tr("界面：ATAJOS RÁPIDOS"), modifier = Modifier.weight(1f)) { goTab(2) }
                AccessTile(Icons.Outlined.Headphones, tr("界面：Monitorización"), on = st.liveMonitor, modifier = Modifier.weight(1f)) {
                    vm.requestLiveMonitor(!st.liveMonitor) }
            }
            Spacer(Modifier.heightMod(12.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1.4f).clip(designShape()).background(persColors().buttonBg)
                    .border(designBorder(1.5f), DesignGreen, designShape())
                    .clickable { if (!mine) { if (st.liveVoice.isEmpty()) { vm.toast(tr("界面：Primero descarga o importa una voz en la pestaña Voz")); goTab(2) } else vm.startMode(0) } }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text("⏻ " + tr("界面：Iniciar"), fontSize = persFontSize(17f, PERS_CAT_BUTTON), fontWeight = persFontWeight(FontWeight.Bold), color = DesignGreen)
                }
                Box(Modifier.weight(1f).clip(designShape()).border(designBorder(), persColors().contour, designShape()).background(persColors().buttonBg)
                    .clickable { if (mine) vm.startMode(0) }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text("■ " + tr("界面：Detener"), fontSize = persFontSize(17f, PERS_CAT_BUTTON), fontWeight = persFontWeight(FontWeight.SemiBold), color = persColors().buttonText)
                }
            }
        }
        Spacer(Modifier.heightMod(14.dp))
        DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HexIcon(Icons.Outlined.Mic, null, 52.dp)
                Spacer(Modifier.widthMod(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("界面：Voz activa") + " · " + (if (st.liveVoice.isEmpty()) tr("界面：Sin voz") else vm.voiceLabel(st.liveVoice)) + " · RVC · RMVPE",
                        fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText, maxLines = 1,
                        overflow = TextOverflow.Ellipsis)
                    if (st.liveMsg.isNotEmpty()) Text(st.liveMsg, fontSize = persFontSize(14f), color = DesignGreen, maxLines = 2)
                    Text("⚡ " + tr("界面：Latencia") + ": " + if (st.livePerf.isNotEmpty()) st.livePerf else tr("界面：sin medir"),
                        fontSize = persFontSize(14f), color = DesignRed, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(if (mine) "● " + tr("界面：EN VIVO") else tr("界面：EN ESPERA"), fontSize = persFontSize(14f), color = DesignGreen)
            }
        }
    }
}

/** Imagen 2 (Normal) y 6 (Avanzada): Transmitir. */
@Composable
internal fun DesignLinkPage(vm: MainViewModel, st: UiState, mode: UiMode, open: (String) -> Unit) {
    val ls by LinkHub.state.collectAsStateWithLifecycle()
    val connected = ls.rxPeer != null || ls.txOn
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        EnvSelector(vm, open)
        Spacer(Modifier.heightMod(14.dp))
        DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text((if (connected) "● " + tr("界面：Conectado") else "● " + tr("界面：Sin conectar")) + " · " + tr("界面：Red local"),
                    fontSize = persFontSize(14f), color = if (connected) DesignGreen else DesignRed)
                Text(tr("界面：Vincular otro dispositivo"), fontSize = persFontSize(24f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 8.dp))
                Text(tr("界面：Muestra este código para conectar y transmitir tu voz en tiempo real"),
                    fontSize = persFontSize(14f), color = DesignMuted, textAlign = TextAlign.Center)
                Spacer(Modifier.heightMod(12.dp))
                val qr = remember(ls.addrs, ls.code, ls.name) { runCatching { LinkHub.pairUri() }.getOrDefault("") }
                if (qr.isNotEmpty()) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { QrImage(qr, Modifier.size(210.dp)) }
                else Text(tr("界面：Activa «Este teléfono recibe» para generar tu código real."), fontSize = persFontSize(14f), color = DesignMuted)
                if (ls.code.isNotEmpty()) {
                    Text(tr("界面：Código de vinculación"), fontSize = persFontSize(14f), color = DesignMuted,
                        modifier = Modifier.padding(top = 10.dp))
                    Text(ls.code, fontSize = persFontSize(20f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignGreen, textAlign = TextAlign.Center)
                }
            }
        }
        Spacer(Modifier.heightMod(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DesignCardBox(Modifier.weight(1f), onClick = { if (ls.txOn) LinkHub.stopSend() else vm.toast(tr("界面：Elige un dispositivo abajo para enviar")) }) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { HexIcon(Icons.Outlined.Upload, null, 52.dp)
                    Text(tr("界面：Este teléfono envía"), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(tr("界面：Envía la voz transformada"), fontSize = persFontSize(14f), color = DesignMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) } }
            DesignCardBox(Modifier.weight(1f), onClick = { LinkHub.setReceive(!ls.rxWant) }) {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { HexIcon(Icons.Outlined.CloudUpload, null, 52.dp)
                    Text(tr("界面：Este teléfono recibe"), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Text(tr("界面：Recibe la voz de otro dispositivo"), fontSize = persFontSize(14f), color = DesignMuted, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    } }
        }
        Spacer(Modifier.heightMod(12.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccessTile(Icons.Outlined.QrCodeScanner, tr("界面：Escanear código"), tr("界面：Vincular como receptor"), modifier = Modifier.weight(1f)) {
                vm.toast(tr("界面：Usa «Escanear» en la tarjeta de envío de abajo")) }
            AccessTile(Icons.Outlined.Link, tr("界面：Crear enlace"), tr("界面：Compartir conexión"), modifier = Modifier.weight(1f)) {
                vm.toast(tr("界面：Tu código real está arriba")) }
            AccessTile(Icons.Outlined.Apps, tr("界面：Aplicaciones objetivo"), tr("界面：Elige dónde transmitir"), modifier = Modifier.weight(1f)) { open("whitelist") }
            AccessTile(Icons.Outlined.PhoneAndroid, tr("界面：Ventana flotante"), tr("界面：Control superpuesto"), modifier = Modifier.weight(1f)) {
                vm.setLiveFloat(!st.liveFloat) }
        }
        if (mode == UiMode.ADVANCED) {
            Spacer(Modifier.heightMod(12.dp))
            DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column {
                    Text(tr("界面：Calidad de audio"), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText)
                    Text(tr("界面：Equilibrio entre nitidez y latencia"), fontSize = persFontSize(14f), color = DesignMuted)
                    Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Cableado real al códec existente: Alta=PCM, Equilibrada/Ahorro=Opus
                        listOf(tr("界面：Alta") to 1, tr("界面：Equilibrada") to 0, tr("界面：Ahorro") to 0).forEach { (label, codec) ->
                            val sel = LinkHub.codecPref() == codec && label != tr("界面：Ahorro")
                            Box(Modifier.weight(1f).clip(designShape())
                                .background(persColors().buttonBg)
                                .border(designBorder(if (sel) 1.5f else 1f), if (sel) DesignGreen else persColors().contour.copy(alpha = 0.5f), designShape())
                                .clickable { LinkHub.setCodecPref(codec) }.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center) {
                                Text(label, fontSize = persFontSize(14f, PERS_CAT_BUTTON), color = if (sel) DesignGreen else persColors().buttonText) }
                        }
                    }
                }
            }
            Spacer(Modifier.heightMod(10.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DesignCardBox(Modifier.weight(1f)) { Column {
                    Text(tr("界面：Latencia de red"), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText)
                    Text(if (connected) tr("界面：Conectado") else "● " + tr("界面：sin conectar"), fontSize = persFontSize(14f), color = DesignRed) } }
                DesignCardBox(Modifier.weight(1f)) { Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("界面：Solo red local"), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText)
                        Text(tr("界面：Bloquea conexiones externas"), fontSize = persFontSize(14f), color = DesignMuted) }
                    Switch(checked = true, onCheckedChange = { if (!it) vm.toast(tr("界面：En preparación: los externos siguen bloqueados")) })
                } }
            }
        }
        Spacer(Modifier.heightMod(12.dp))
        DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HexIcon(Icons.Outlined.Mic, null, 52.dp)
                Spacer(Modifier.widthMod(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("界面：Red local") + " · Wi-Fi", fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText)
                    Text("⚡ " + tr("界面：Latencia") + ": " + if (connected) tr("界面：conectado") else tr("界面：sin conectar"),
                        fontSize = persFontSize(14f), color = DesignRed)
                }
                Text(if (connected) tr("界面：CONECTADO") else tr("界面：SIN CONEXIÓN"), fontSize = persFontSize(14f),
                    color = if (connected) DesignGreen else DesignRed)
            }
        }
    }
}

/** Imagen 3 (Normal) y 7 (Avanzada): Voz. */
@Composable
internal fun DesignVoiceLibPage(vm: MainViewModel, st: UiState, mode: UiMode, open: (String) -> Unit, goTab: (Int) -> Unit) {
    val query = "" // fase 14: sin buscador local; los filtros siguen
    var filter by remember { mutableIntStateOf(0) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) vm.importModelFiles(uris)
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp), onClick = { picker.launch(arrayOf("*/*")) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HexIcon(Icons.Outlined.Folder, null, 52.dp)
                Spacer(Modifier.widthMod(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("界面：Importar ZIP"), fontSize = persFontSize(22f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText)
                    Text(tr("界面：Añade paquetes de voces RVC"), fontSize = persFontSize(14f), color = DesignMuted)
                }
                Text("›", fontSize = persFontSize(28f), color = DesignGreen)
            }
        }
        Spacer(Modifier.heightMod(12.dp))
        // Fase 14: el buscador local se sustituye por «Descargar voces», mismo
        // formato que Importar ZIP; el buscador vive dentro de esa página.
        DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp), onClick = { open("voicedownload") }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HexIcon(Icons.Outlined.CloudDownload, null, 52.dp)
                Spacer(Modifier.widthMod(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("界面：Descargar voces"), fontSize = persFontSize(22f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText)
                    Text(tr("界面：Desde Hugging Face y voice-models.com"), fontSize = persFontSize(14f), color = DesignMuted)
                }
                Text("›", fontSize = persFontSize(28f), color = DesignGreen)
            }
        }
        // Fase 24: barras de descarga sincronizadas también en Voz
        VoiceDownloadBars(vm, Modifier.padding(horizontal = 20.dp, vertical = 6.dp))
        Spacer(Modifier.heightMod(10.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(tr("界面：Todos"), tr("界面：Español"), tr("界面：Masculina"), tr("界面：Femenina")).forEachIndexed { i, label ->
                Box(Modifier.weight(1f).clip(designShape())
                    .background(persColors().buttonBg)
                    .border(designBorder(1.5f), if (filter == i) DesignGreen else persColors().contour.copy(alpha = 0.6f), designShape())
                    .clickable { filter = i }.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                    Text(label, fontSize = persFontSize(17f, PERS_CAT_BUTTON), color = if (filter == i) DesignGreen else persColors().buttonText) }
            }
        }
        Spacer(Modifier.heightMod(12.dp))
        val tools = mutableListOf<Triple<ImageVector, String, () -> Unit>>()
        if (mode == UiMode.ADVANCED) tools += Triple(Icons.Outlined.Storage, tr("界面：Repositorio de voces")) { goTab(0) }
        tools += Triple(Icons.Outlined.GraphicEq, tr("界面：Texto a voz clonada")) { open("tts2") }
        tools += Triple(Icons.Outlined.Fingerprint, tr("界面：Extraer timbre")) { open("mv2extract") }
        tools += Triple(Icons.Outlined.Article, tr("界面：Cambiar voz de archivo")) { open("file") }
        tools += Triple(Icons.Outlined.Mic, tr("界面：Grabación rápida")) { open("mv2extract") }
        tools += Triple(Icons.Outlined.Language, tr("Traducción local")) { open("translate") }
        tools += Triple(Icons.Outlined.Storage, tr("通用导入器")) { open("importer") }
        tools += Triple(Icons.Outlined.Public, tr("ONLINE (Deepgram u OpenAI)")) { open("online") }
        tools += Triple(Icons.Outlined.Cloud, tr("界面：NUBE")) { open("cloud") }
        tools += Triple(Icons.Outlined.Speed, tr("本地加强")) { open("localstudio") }
        if (mode == UiMode.ADVANCED) {
            tools += Triple(Icons.Outlined.People, tr("界面：Perfiles de voz")) { open("localstudio") }
            tools += Triple(Icons.Outlined.GraphicEq, tr("界面：Comparador A/B")) { open("localstudio") }
            tools += Triple(Icons.Outlined.SportsEsports, tr("界面：Presets por juego")) { open("localstudio") }
        }
        tools.chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { (icon, label, act) ->
                    AccessTile(icon, label, modifier = Modifier.weight(1f)) { act() }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.heightMod(10.dp))
        }
        if (mode == UiMode.ADVANCED) {
            DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp), onClick = { open("file") }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    HexIcon(Icons.Outlined.Upload, null, 52.dp)
                    Spacer(Modifier.widthMod(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("界面：Exportar WAV · M4A · OGG"), fontSize = persFontSize(19f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText)
                        Text(tr("界面：Guarda tu audio final"), fontSize = persFontSize(14f), color = DesignMuted)
                    }
                    Text("›", fontSize = persFontSize(26f), color = DesignGreen)
                }
            }
            Spacer(Modifier.heightMod(12.dp))
        }
        val voices = st.liveVoices.filter { v ->
            val name = vm.voiceLabel(v)
            (query.isBlank() || name.contains(query, true)) && when (filter) {
                2 -> name.contains("masc", true) || name.contains("male", true) || name.contains("hombre", true)
                3 -> name.contains("fem", true) || name.contains("female", true) || name.contains("mujer", true)
                else -> true
            }
        }
        if (voices.isEmpty()) Text(tr("界面：Todavía no hay voces: importa un ZIP o descarga del repositorio."),
            fontSize = persFontSize(14f), color = DesignMuted, modifier = Modifier.padding(horizontal = 20.dp))
        var deleteAsk by remember { mutableStateOf<String?>(null) }
        // No. 38: DESCARGAR DE NUEVO junto a Activar/Usar y Eliminar.
        var redownloadAsk by remember { mutableStateOf<String?>(null) }
        var redownloadLink by remember { mutableStateOf("") }
        var redownloadError by remember { mutableStateOf<String?>(null) }
        var redownloadBusy by remember { mutableStateOf(false) }
        var redownloadUseLink by remember { mutableStateOf(false) }
        val ctx38 = LocalContext.current
        val scope38 = rememberCoroutineScope()
        val jobs38 by remember {
            com.taocrypt.micmask.voicedl.VoiceDownloads.init(ctx38).jobs
        }.collectAsState()
        fun startRedownload(v: String, remote: com.taocrypt.micmask.voicedl.RemoteVoice) {
            // Primero borrado completo sin residuos; luego descarga voz +
            // samples originales con progreso en la tarjeta (cola).
            vm.deleteVoice(v)
            com.taocrypt.micmask.voicedl.VoiceDownloads.enqueue(ctx38, remote)
            vm.toast(tr("界面：Descargando de nuevo «{0}» con sus samples originales…", remote.name))
        }
        voices.forEach { v ->
            val officialCount = remember(v, jobs38) {
                com.taocrypt.micmask.samples.OfficialSamples.list(ctx38, v).size
            }
            val job38 = jobs38.firstOrNull { j ->
                com.taocrypt.micmask.samples.OfficialSamples.normalizeName(j.voice.name) ==
                    com.taocrypt.micmask.samples.OfficialSamples.normalizeName(v) && j.unfinished
            }
            DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 10.dp)) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        HexIcon(Icons.Outlined.GraphicEq, null, 52.dp)
                        Spacer(Modifier.widthMod(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(vm.voiceLabel(v), fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("RVC · " + tr("界面：Compatible"), fontSize = persFontSize(14f), color = DesignGreen)
                        }
                    }
                    Spacer(Modifier.heightMod(10.dp))
                    // Fila principal: mismo tamaño/estilo, texto centrado.
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        @Composable
                        fun voiceBtn(label: String, color: Color, border: Color, act: () -> Unit) {
                            Box(Modifier.weight(1f).clip(designShape()).background(persColors().buttonBg)
                                .border(designBorder(1.5f), border, designShape())
                                .clickable { act() }.padding(horizontal = 4.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center) {
                                Text(label, fontSize = persFontSize(15f, PERS_CAT_BUTTON), color = color,
                                    textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                        voiceBtn(if (v == st.liveVoice) tr("界面：Activa") else tr("界面：Usar"),
                            if (v == st.liveVoice) DesignGreen else persColors().buttonText,
                            if (v == st.liveVoice) DesignGreen else persColors().contour) { vm.setLiveVoice(v) }
                        voiceBtn(tr("界面：Descargar de nuevo"), persColors().buttonText,
                            persColors().contour) {
                            redownloadLink = ""; redownloadError = null; redownloadUseLink = false; redownloadAsk = v
                        }
                        voiceBtn(tr("界面：Eliminar"), DesignRed, DesignRed) { deleteAsk = v }
                    }
                    Spacer(Modifier.heightMod(6.dp))
                    Text(
                        if (officialCount > 0) tr("界面：OFICIALES {0}", officialCount)
                        else tr("界面：SIN SAMPLES ORIGINALES"),
                        fontSize = persFontSize(13f),
                        color = if (officialCount > 0) DesignGreen else DesignMuted,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    job38?.let { j ->
                        Spacer(Modifier.heightMod(6.dp))
                        LinearProgressIndicator(progress = j.percent?.let { it / 100f })
                        Text(voiceJobStatusText(j, jobs38), fontSize = persFontSize(13f),
                            color = DesignMuted, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth())
                    }
                }
            }
        }
        redownloadAsk?.let { v ->
            val savedSource = remember(v) {
                com.taocrypt.micmask.samples.OfficialSamples.loadSource(ctx38, v)
            }
            WindowDialog(show = true,
                title = tr("界面：Descargar de nuevo"),
                onDismissRequest = { if (!redownloadBusy) redownloadAsk = null }) {
                Text(tr("界面：«{0}» se borrará por completo (modelo, índice, samples, caché, preset y registros, sin residuos) y se descargará de nuevo desde cero con sus samples originales. Si la descarga falla, la voz quedará borrada y podrás reintentar desde Descargar voces.",
                    vm.voiceLabel(v)), fontSize = persFontSize(15f))
                if (savedSource == null) {
                    Spacer(Modifier.heightMod(8.dp))
                    Text(tr("界面：Esta voz no tiene fuente guardada. Elige cómo vincularla; sin ficha no se borra nada.",
                        ), fontSize = persFontSize(14f), color = DesignMuted)
                    Spacer(Modifier.heightMod(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(tr("界面：ENLACE DE LA VOZ"),
                            onClick = { redownloadUseLink = true },
                            modifier = Modifier.weight(1f), minHeight = 36.dp,
                            insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                            colors = if (redownloadUseLink) top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary() else null)
                        TextButton(tr("界面：DESCARGAR DESDE DESCARGAR VOCES"),
                            onClick = {
                                RedownloadTarget.installedName = v
                                RedownloadTarget.label = vm.voiceLabel(v)
                                redownloadAsk = null
                                open("voicedownload")
                            },
                            modifier = Modifier.weight(1f), minHeight = 36.dp,
                            insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 5.dp))
                    }
                    if (redownloadUseLink) {
                        Spacer(Modifier.heightMod(8.dp))
                        TextField(value = redownloadLink,
                            onValueChange = { redownloadLink = it; redownloadError = null },
                            label = tr("界面：Enlace de la voz"), singleLine = true,
                            modifier = Modifier.fillMaxWidth().heightMod(48.dp))
                    }
                } else {
                    Spacer(Modifier.heightMod(8.dp))
                    Text(tr("界面：Origen: {0}", savedSource.sourceLabel +
                        (savedSource.pageUrl?.let { " · $it" } ?: "")),
                        fontSize = persFontSize(14f), color = DesignMuted)
                }
                redownloadError?.let {
                    Spacer(Modifier.heightMod(8.dp))
                    Text(it, fontSize = persFontSize(14f), color = DesignRed)
                }
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    if (redownloadBusy) tr("界面：Descargando samples originales… {0}%", 0)
                    else tr("界面：Descargar"),
                    onClick = {
                        if (savedSource != null) {
                            redownloadAsk = null; startRedownload(v, savedSource)
                        } else {
                            val link = redownloadLink.trim()
                            if (com.taocrypt.micmask.voicedl.parseCustomSource(link) == null) {
                                redownloadError = tr("界面：Ese enlace no es válido: debe ser HTTPS.")
                            } else {
                                redownloadBusy = true; redownloadError = null
                                scope38.launch {
                                    val found = runCatching {
                                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                            com.taocrypt.micmask.voicedl.VoiceDownloadNet
                                                .fetchCatalog("", customSources = listOf(link)).voices
                                        }
                                    }.getOrDefault(emptyList())
                                    redownloadBusy = false
                                    val norm = com.taocrypt.micmask.samples.OfficialSamples.normalizeName(v)
                                    val pick = found.firstOrNull {
                                        com.taocrypt.micmask.samples.OfficialSamples.normalizeName(it.name) == norm
                                    } ?: found.singleOrNull()
                                    if (pick == null) {
                                        redownloadError = tr("界面：No se encontró esa voz en el enlace; no se borró nada. Revisa el enlace o elige la ficha en Descargar voces.")
                                    } else {
                                        redownloadAsk = null; startRedownload(v, pick)
                                    }
                                }
                            }
                        }
                    },
                    enabled = !redownloadBusy && (savedSource != null || redownloadUseLink),
                    modifier = Modifier.weight(1f), minHeight = 36.dp,
                    insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 5.dp),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary())
                TextButton(tr("取消"),
                    onClick = { redownloadAsk = null },
                    enabled = !redownloadBusy,
                    modifier = Modifier.weight(1f), minHeight = 36.dp,
                    insideMargin = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 5.dp))
                }
            }
        }
        deleteAsk?.let { v ->
            WindowDialog(show = true,
                title = tr("界面：Eliminar voz"),
                onDismissRequest = { deleteAsk = null }) {
                Text(tr("界面：«{0}» se eliminará definitivamente de la aplicación: modelo, índice, caché, preset y samples, sin residuos. No se puede recuperar.", vm.voiceLabel(v)), fontSize = persFontSize(17f))
                TextButton(tr("界面：Eliminar definitivamente"),
                    onClick = { deleteAsk = null; vm.deleteVoice(v) },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                    colors = top.yukonga.miuix.kmp.basic.ButtonDefaults.textButtonColorsPrimary())
                TextButton(tr("取消"),
                    onClick = { deleteAsk = null },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
    }
}

/** Imagen 4 (Normal) y 8 (Avanzada): Ajustes en tarjetas de dos columnas por grupos. */
@Composable
internal fun DesignSettingsPage(vm: MainViewModel, st: UiState, mode: UiMode, open: (String) -> Unit, goTab: (Int) -> Unit) {
    val on by vm.online.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxWidth().padding(bottom = 14.dp)) {
        DesignCardBox(Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                HexIcon(Icons.Outlined.Lock, null, 52.dp)
                Spacer(Modifier.widthMod(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("界面：Entorno") + ": LOCAL · " + if (on.blocked) tr("界面：Servicios externos bloqueados")
                        else tr("Desbloqueado: ONLINE puede conectar con el proveedor elegido."),
                        fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText)
                    Text(tr("界面：Todo el procesamiento se realiza en tu dispositivo"), fontSize = persFontSize(14f), color = DesignMuted)
                }
                Switch(checked = on.blocked, onCheckedChange = { vm.onSetBlocked(it) })
            }
        }
        @Composable fun group(title: String, items: List<Triple<ImageVector, String, () -> Unit>>) {
            Text(title, fontSize = persFontSize(18f), fontWeight = persFontWeight(FontWeight.SemiBold), color = DesignText,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp))
            items.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (icon, label, act) ->
                        if (label.startsWith("Preset")) AccessTileContent(label, modifier = Modifier.weight(1f), onClick = act) {
                            BrandHexIcon(com.taocrypt.micmask.DeviceBrand.currentBrand(), 44.dp)
                        } else AccessTile(icon, label, modifier = Modifier.weight(1f)) { act() }
                    }
                    if (row.size == 1) Spacer(Modifier.weight(1f))
                }
                Spacer(Modifier.heightMod(10.dp))
            }
        }
        val voiceItems = mutableListOf(
            Triple(Icons.Outlined.Tune, tr("界面：Calidad y voz")) { goTab(0) },
            Triple(Icons.Outlined.PhoneAndroid, tr("界面：Preset {0}", com.taocrypt.micmask.DeviceBrand.currentBrand()) + " " + com.taocrypt.micmask.DeviceBrand.currentModelName()) { vm.applyRedMagicPreset() },
            Triple(Icons.Outlined.Apps, tr("界面：Aplicaciones objetivo")) { open("whitelist") })
        if (mode == UiMode.ADVANCED) voiceItems += Triple(Icons.Outlined.GraphicEq, tr("界面：Panel profesional")) { goTab(0) }
        group(tr("界面：Voz"), voiceItems)
        val appItems = mutableListOf(
            Triple(Icons.Outlined.Language, tr("界面：Idioma")) { open("theme") },
            Triple(Icons.Outlined.Palette, tr("界面：Apariencia")) { open("theme") },
            Triple(Icons.Outlined.Storage, tr("界面：Recursos y modelos")) { open("resources") },
            Triple(Icons.Outlined.CloudUpload, tr("界面：Copia de seguridad")) { goTab(3) },
            Triple(Icons.Outlined.Refresh, tr("界面：Actualizaciones")) { open("about") })
        if (mode == UiMode.ADVANCED) appItems += Triple(Icons.Outlined.Speed, tr("界面：Rendimiento")) { open("localstudio") }
        group(tr("界面：Aplicación"), appItems)
        val helpItems = mutableListOf(
            Triple(Icons.Outlined.Book, tr("界面：Manual")) { open("manual") },
            Triple(Icons.Outlined.Shield, tr("界面：Privacidad")) { open("privacy") },
            Triple(Icons.Outlined.Article, tr("界面：Registros")) { open("logs") },
            Triple(Icons.Outlined.Info, tr("界面：Acerca de") + " v" + BuildConfig.VERSION_NAME) { open("about") })
        if (mode == UiMode.ADVANCED) helpItems.add(3, Triple(Icons.Outlined.Bolt, tr("界面：Diagnóstico")) { open("logs") })
        group(tr("界面：Ayuda"), helpItems)
    }
}

/** Barra inferior con la forma de navegación del diseño (fase 24).
 *  Diseño 0 intacto: cada acción con su contorno hexagonal individual, sin contorno universal.
 *  Selección: elemento verde -> resaltado rojo carmesí; resto verde neón. */
@Composable
private fun designNavBarShape(): Shape = if (persConfig().shape != 0) persShape() else when (designStruct.navShape) {
    DesignNavShape.PILL_BAR -> persShape()
    DesignNavShape.SHARP_BAR -> persShape()
    DesignNavShape.ROUND_BAR -> persShape()
    DesignNavShape.ARCH_BAR -> persShape()
    DesignNavShape.BEVEL_BAR -> designShape()
    DesignNavShape.ASYM_BAR -> persShape()
    else -> designShape()
}

@Composable
internal fun DesignBottomBar(page: Int, onClick: (Int) -> Unit) {
    val items = listOf(Icons.Outlined.Mic to tr("界面：Cambiar voz"), Icons.Outlined.Link to tr("界面：Transmitir"),
        Icons.Outlined.GraphicEq to tr("界面：Voz"), Icons.Outlined.Settings to tr("界面：Ajustes"))
    val nav = designStruct.navShape

    @Composable
    fun item(i: Int, modifier: Modifier = Modifier) {
        val (icon, label) = items[i]
        val sel = page == i
        Column(modifier.clickable { onClick(i) }
            .padding(horizontal = 6.dp, vertical = if (nav == DesignNavShape.FLOATING) 6.dp else 0.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            val pc = persColors(); val pIconShape = persIconShape(); val pBorder = persConfig().borderScale / 100f
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(56.dp)) {
                    drawDesignIconOutline(if (sel) pc.accent else pc.icon,
                        glowAlpha = if (sel) 0.35f else 0.18f, inset = 3f,
                        iconShape = pIconShape, borderFactor = pBorder)
                }
                Icon(icon, label, tint = pc.icon, modifier = Modifier.size(26.dp))
            }
            Text(label, fontSize = persFontSize(14f, PERS_CAT_BUTTON), color = if (sel) pc.accent else pc.muted, maxLines = 1)
            if (nav == DesignNavShape.MINIMAL_LINE) {
                Spacer(Modifier.heightMod(4.dp))
                Box(Modifier.widthMod(28.dp).heightMod(3.dp).clip(persShape())
                    .background(if (sel) DesignRed else Color.Transparent))
            }
        }
    }

    when (nav) {
        DesignNavShape.HEX_ITEMS -> Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween) {
            items.indices.forEach { item(it) }
        }
        DesignNavShape.FLOATING -> Row(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items.indices.forEach { i ->
                val sel = page == i
                val shape = designShape()
                val chip = Modifier.weight(1f).clip(shape)
                    .then(Modifier.background(persColors().buttonBg))
                    .border(designBorder(if (sel) 1.5f else 1f), if (sel) DesignRed else persColors().contour.copy(alpha = 0.55f), shape)
                item(i, chip)
            }
        }
        DesignNavShape.MINIMAL_LINE -> Column(
            Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            Box(Modifier.fillMaxWidth().heightMod(designBorder())
                .background(DesignRed.copy(alpha = 0.55f)))
            Spacer(Modifier.heightMod(6.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                items.indices.forEach { item(it) }
            }
        }
        else -> Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 10.dp)) {
            val shape = designNavBarShape()
            Row(Modifier.fillMaxWidth().clip(shape).designSurfaceBackground()
                .border(designBorder(), persColors().contour.copy(alpha = 0.55f), shape)
                .padding(horizontal = 8.dp, vertical = 6.dp)) {
                items.indices.forEach { item(it, Modifier.weight(1f)) }
            }
        }
    }
}
