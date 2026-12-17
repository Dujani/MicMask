package com.taocrypt.micmask.ui2

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon as MiuixIcon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.window.WindowDialog as MiuixWindowDialog
import kotlin.math.roundToInt

/**
 * Componentes propios No. 25 con la misma firma usada por las pantallas.
 * Sustituyen a los de Miuix en botones, tarjetas, diálogos, campos, iconos y
 * controles para que fondo/contorno/forma/transparencia no dependan de cada
 * pantalla: botones sin fondo por defecto, solo contorno.
 */

@Composable
private fun isPrimaryColors(colors: Any?): Boolean =
    colors != null && (colors == ButtonDefaults.textButtonColorsPrimary() ||
        colors == ButtonDefaults.buttonColorsPrimary())

/**
 * No. 28: degradado de tarjeta del diseño (tarjeta → acento oscuro en
 * diagonal, con el material marcando la intensidad). En el diseño 0 y en
 * materiales mate/pastel sin degradado se conserva el color plano.
 */
@Composable
internal fun designCardBrush(): Brush? {
    val cfg = persConfig(); val c = persColors(); val pal = CurrentDesign.palette
    if (pal.number == 0 || !pal.structure.gradient) return null
    val endAlpha = (when (pal.material) {
        DesignMaterial.NEON_GLASS -> 0.62f
        DesignMaterial.GLASS, DesignMaterial.PEARL -> 0.45f
        DesignMaterial.METAL, DesignMaterial.CARBON -> 0.55f
        else -> 0.50f
    }) * cfg.cardAlpha / 100f
    return Brush.linearGradient(listOf(
        c.card,
        androidx.compose.ui.graphics.lerp(c.card, c.accentDark, 0.45f)
            .copy(alpha = cfg.cardAlpha / 100f),
        c.accentDark.copy(alpha = if (c.light) endAlpha * 0.7f else endAlpha),
    ))
}

/** Degradado acento → secundario del botón principal (forma CTA del diseño). */
@Composable
internal fun designAccentBrush(alpha: Float = 1f): Brush {
    val c = persColors()
    return Brush.horizontalGradient(listOf(
        c.accent.copy(alpha = alpha), c.glow.copy(alpha = alpha)))
}

@Composable
fun TextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: Any? = null,
    textStyle: TextStyle? = null,
    minWidth: Dp = 0.dp,
    minHeight: Dp = 48.dp,
    insideMargin: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
) {
    val cfg = persConfig(); val c = persColors(); val shape = persShape()
    val primary = isPrimaryColors(colors)
    val contour = if (primary) c.accent else c.contour
    val fg = if (cfg.buttonText != -1L) c.buttonText else if (primary) c.accent else c.text
    val primaryBrush = if (primary && cfg.buttonBgAlpha == 0 && CurrentDesign.palette.number != 0)
        designAccentBrush(0.16f) else null
    Box(
        modifier.defaultMinSize(minWidth = minWidth, minHeight = minHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape)
            .then(if (primaryBrush != null) Modifier.background(primaryBrush) else Modifier.background(c.buttonBg))
            .border(persBorderWidth(if (primary) 1.5f else 1f), contour, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(insideMargin),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = textStyle ?: cfg.textStyle(17f, PERS_CAT_BUTTON, if (primary) 600 else 500, fg),
            color = fg, textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: Any? = null,
    minWidth: Dp = 0.dp,
    minHeight: Dp = 48.dp,
    insideMargin: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val c = persColors(); val shape = persShape(); val primary = isPrimaryColors(colors)
    Row(
        modifier.defaultMinSize(minWidth = minWidth, minHeight = minHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape).background(c.buttonBg)
            .border(persBorderWidth(if (primary) 1.5f else 1f), if (primary) c.accent else c.contour, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(insideMargin),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    cornerRadius: Dp? = null,
    insideMargin: PaddingValues = PaddingValues(0.dp),
    colors: Any? = null,
    content: @Composable () -> Unit,
) {
    val cfg = persConfig(); val c = persColors(); val shape = persShape()
    var m = modifier.clip(shape)
    val brush = designCardBrush()
    m = if (brush != null) m.background(brush) else m.background(c.card)
    m = m.border(persBorderWidth(),
        c.contour.copy(alpha = 0.45f + CurrentDesign.palette.glowAlpha * 0.6f), shape)
    if (onClick != null) m = m.clickable(role = Role.Button, onClick = onClick)
    // No. 28 (captura es.27): el contenido va en COLUMNA, nunca en Box.
    // Box apila los hijos uno encima de otro: las tarjetas con varias
    // filas (Ajustes del cambio de voz, Otro…) salían encimadas. La
    // tarjeta crece en altura con su contenido, sin recortar ni encimar,
    // en los 20 diseños y el actual. Margen seguro No. 26 conservado.
    Box(m.padding(persSafeInset()).padding(insideMargin)) {
        Column { content() }
    }
}

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minWidth: Dp = 40.dp,
    minHeight: Dp = 40.dp,
    content: @Composable () -> Unit,
) {
    val c = persColors(); val shape = persShape()
    Box(
        modifier.defaultMinSize(minWidth = minWidth, minHeight = minHeight)
            .alpha(if (enabled) 1f else 0.45f)
            .clip(shape).background(c.buttonBg)
            .border(persBorderWidth(), c.contour, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun TextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = false,
    enabled: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
) {
    val c = persColors(); val shape = persShape()
    Box(modifier.clip(shape).background(c.card).border(persBorderWidth(), c.contour.copy(alpha = 0.7f), shape)) {
        MiuixTextField(
            value = value, onValueChange = onValueChange, label = label,
            modifier = Modifier.fillMaxWidth(), singleLine = singleLine, enabled = enabled,
            minLines = minLines, maxLines = maxLines, keyboardOptions = keyboardOptions,
            visualTransformation = visualTransformation,
        )
    }
}

@Composable
fun WindowDialog(
    show: Boolean,
    title: String,
    summary: String? = null,
    onDismissRequest: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    if (!show) return
    PersonalizationScope(PersSection.DIALOGS) {
        val c = persColors(); val shape = persShape()
        MiuixWindowDialog(show = true, title = title, summary = summary, onDismissRequest = onDismissRequest) {
            Box(
                Modifier.clip(shape)
                    .background(Brush.linearGradient(listOf(c.surface, c.bgEnd)))
                    .border(persBorderWidth(1.25f), c.contour.copy(alpha = 0.75f), shape)
                    .padding(12.dp)
            ) { Column { content() } }
        }
    }
}

@Composable
fun Icon(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val cfg = persConfig(); val c = persColors()
    MiuixIcon(
        imageVector, contentDescription, modifier,
        tint = if (cfg.icon != -1L) c.icon else if (tint == Color.Unspecified) c.icon else tint,
    )
}

@Composable
fun Icon(
    painter: Painter,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = Color.Unspecified,
) {
    val cfg = persConfig(); val c = persColors()
    MiuixIcon(
        painter, contentDescription, modifier,
        tint = if (cfg.icon != -1L) c.icon else if (tint == Color.Unspecified) c.icon else tint,
    )
}

@Composable
fun SmallTitle(text: String, modifier: Modifier = Modifier) {
    val cfg = persConfig(); val c = persColors()
    Text(
        text,
        modifier = modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 8.dp),
        style = cfg.textStyle(14f, PERS_CAT_TITLE, 600, c.muted),
        color = c.muted, textAlign = TextAlign.Center,
    )
}

@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val c = persColors(); val shape = persShape()
    Box(
        modifier.width(52.dp).height(32.dp).alpha(if (enabled) 1f else 0.45f)
            .clip(shape).background(c.buttonBg)
            .border(persBorderWidth(1.25f), if (checked) c.accent else c.contour, shape)
            .clickable(enabled = enabled && onCheckedChange != null, role = Role.Switch) {
                onCheckedChange?.invoke(!checked)
            }
            .padding(3.dp),
        contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(
            Modifier.size(24.dp).clip(shape)
                .then(if (checked) Modifier.background(designAccentBrush())
                      else Modifier.background(c.muted))
                .border(persBorderWidth(), if (checked) c.accent else c.contour, shape)
        )
    }
}

@Composable
fun Checkbox(
    state: ToggleableState,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val cfg = persConfig(); val c = persColors(); val shape = persShape()
    val on = state == ToggleableState.On
    Box(
        modifier.size(26.dp).alpha(if (enabled) 1f else 0.45f)
            .clip(shape).background(c.buttonBg)
            .border(persBorderWidth(1.25f), if (on) c.accent else c.contour, shape)
            .clickable(enabled = enabled && onClick != null, role = Role.Checkbox) { onClick?.invoke() },
        contentAlignment = Alignment.Center,
    ) {
        if (state != ToggleableState.Off) Text(
            if (on) "✓" else "–",
            style = cfg.textStyle(17f, PERS_CAT_BUTTON, 700, c.accent), color = c.accent,
        )
    }
}

@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    onValueChangeFinished: (() -> Unit)? = null,
) {
    val c = persColors(); val shape = persShape()
    val curValue by rememberUpdatedState(value)
    val curRange by rememberUpdatedState(valueRange)
    val curSteps by rememberUpdatedState(steps)
    val curEnabled by rememberUpdatedState(enabled)
    val curChange by rememberUpdatedState(onValueChange)
    val curFinished by rememberUpdatedState(onValueChangeFinished)
    fun setFromFraction(f: Float) {
        if (!curEnabled) return
        val r = curRange
        var v = r.start + f.coerceIn(0f, 1f) * (r.endInclusive - r.start)
        if (curSteps > 0) {
            val step = (r.endInclusive - r.start) / (curSteps + 1)
            if (step > 0f) v = r.start + ((v - r.start) / step).roundToInt() * step
        }
        curChange(v.coerceIn(r.start, r.endInclusive))
    }
    BoxWithConstraints(
        modifier.fillMaxWidth().height(36.dp).alpha(if (enabled) 1f else 0.45f)
            .pointerInput(enabled) {
                detectTapGestures(onTap = { setFromFraction(it.x / size.width); curFinished?.invoke() })
            }
            .pointerInput(enabled) {
                detectHorizontalDragGestures(
                    onDragStart = { setFromFraction(it.x / size.width) },
                    onHorizontalDrag = { change, _ -> change.consume(); setFromFraction(change.position.x / size.width) },
                    onDragEnd = { curFinished?.invoke() },
                    onDragCancel = { curFinished?.invoke() },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val fraction = if (valueRange.endInclusive == valueRange.start) 0f
            else ((value - valueRange.start) / (valueRange.endInclusive - valueRange.start)).coerceIn(0f, 1f)
        Box(
            Modifier.fillMaxWidth().height(6.dp).clip(shape).background(c.buttonBg)
                .border(persBorderWidth(), c.contour.copy(alpha = 0.65f), shape)
        )
        Box(
            Modifier.fillMaxWidth(fraction).height(6.dp).clip(shape)
                .background(designAccentBrush())
        )
        Box(
            Modifier.offset(x = (maxWidth - 24.dp) * fraction).size(24.dp).clip(shape)
                .background(c.card).border(persBorderWidth(1.5f), c.accent, shape)
        )
    }
}

@Composable
fun LinearProgressIndicator(progress: Float? = null, modifier: Modifier = Modifier) {
    val c = persColors(); val shape = persShape()
    Box(
        modifier.fillMaxWidth().height(6.dp).clip(shape).background(c.buttonBg)
            .border(persBorderWidth(), c.contour.copy(alpha = 0.55f), shape)
    ) {
        if (progress != null) {
            Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().clip(shape).background(designAccentBrush()))
        } else {
            val t = rememberInfiniteTransition(label = "persProgress")
            val x by t.animateFloat(
                initialValue = -0.35f, targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                label = "persProgressX",
            )
            BoxWithConstraints(Modifier.fillMaxWidth().fillMaxHeight()) {
                Box(
                    Modifier.offset(x = maxWidth * x).fillMaxWidth(0.35f).fillMaxHeight()
                        .clip(shape).background(designAccentBrush())
                )
            }
        }
    }
}

@Composable
fun ArrowPreference(
    title: String,
    summary: String? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val cfg = persConfig(); val c = persColors()
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled && onClick != null, role = Role.Button) { onClick?.invoke() }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Texto con peso: crece en altura; la flecha reserva su espacio.
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = cfg.textStyle(17f, PERS_CAT_GENERAL, 500, c.text), color = c.text,
                textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    summary, style = cfg.textStyle(14f, PERS_CAT_DESC, 400, c.muted), color = c.muted,
                    textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Box(Modifier.width(24.dp), contentAlignment = Alignment.Center) {
            Text("›", style = cfg.textStyle(24f, PERS_CAT_TITLE, 600, c.icon), color = c.icon)
        }
    }
}

@Composable
fun SwitchPreference(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val cfg = persConfig(); val c = persColors()
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp).alpha(if (enabled) 1f else 0.45f)
            .clickable(enabled = enabled && onCheckedChange != null, role = Role.Switch) {
                onCheckedChange?.invoke(!checked)
            }
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Texto con peso: crece en altura; el interruptor (52 dp) reserva
        // su espacio a la derecha y nunca tapa título ni descripción.
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = cfg.textStyle(17f, PERS_CAT_GENERAL, 500, c.text), color = c.text,
                textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    summary, style = cfg.textStyle(14f, PERS_CAT_DESC, 400, c.muted), color = c.muted,
                    textAlign = TextAlign.Justify, modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Switch(checked, onCheckedChange, enabled = enabled)
    }
}

/** No. 26: línea de peso/velocidad/ETA de una descarga; vacía si aún no hay
 *  bytes medidos (nunca inventa cifras). */
internal fun dlInfoText(done: Long, total: Long, bytesPerSec: Long): String {
    if (total <= 0L) return ""
    val r = com.taocrypt.micmask.repo.ResumableDownload
    return com.taocrypt.micmask.tr(
        "界面：{0} MB de {1} MB · {2} MB/s · quedan unos {3}",
        r.mb(done), r.mb(total), r.mb(bytesPerSec),
        r.etaText(r.etaSec(done, total, bytesPerSec)),
    )
}
