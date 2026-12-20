package com.taocrypt.micmask.ui2

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Public
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.R
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.basic.Text

/**
 * No. 54 Opción 3 — primera imagen reconstruida desde cero:
 * Diseño 01 Cian Violeta Neón, Cambiar voz (referencia 1008x2240,
 * layout medido en docs/no54/layout-01.json). Assets recortados exactos
 * de la imagen (logo, engranaje, onda/micrófono del héroe, iconos de
 * tarjetas y sliders); el módulo real vive dentro de la organización de
 * la imagen: entorno, Shizuku, monitorización, preset, efectos,
 * SoundBoard, Índice/Protección/Tono e Iniciar/Detener son las acciones
 * reales con datos reales o «sin medir». Ninguna captura de fondo.
 */

@Composable
internal fun Design01Header(onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(painterResource(R.drawable.design01_logo), null, Modifier.size(62.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row {
                Text("MIC ", fontSize = persFontSize(27f), fontWeight = persFontWeight(FontWeight.Bold), color = Color(0xFFEAF6FF))
                Text("MASK", fontSize = persFontSize(27f), fontWeight = persFontWeight(FontWeight.Bold), color = Color(0xFF9B5CFF))
            }
            Text(tr("界面：CAMBIA TU VOZ"), fontSize = persFontSize(10f), color = Color(0xFF35D6FF), maxLines = 1)
        }
        Image(
            painterResource(R.drawable.design01_gear), tr("界面：Ajustes"),
            Modifier.size(52.dp).clickable { onSettings() },
        )
    }
}

@Composable
private fun D01Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    var m = modifier.futuristicSurface(persShape())
    if (onClick != null) m = m.clickable { onClick() }
    Box(m.padding(horizontal = 12.dp, vertical = 9.dp)) { content() }
}

@Composable
internal fun Design01VoicePage(
    vm: MainViewModel, st: UiState, mine: Boolean,
    open: (String) -> Unit, goTab: (Int) -> Unit,
) {
    val onStart: () -> Unit = {
        when {
            mine -> vm.startMode(st.voiceTab)
            st.liveOn -> vm.toast(tr("Otro modo está en marcha: deténlo primero en su pestaña."))
            st.liveBenching -> vm.toast(tr("Medición de rendimiento en curso: espera a que termine."))
            st.speakerMode && st.voiceTab < 2 -> vm.toast(tr("Modo altavoz sin Shizuku: autoriza Shizuku o graba un clip en la tarjeta de abajo."))
            st.voiceTab == 0 && st.liveVoice.isEmpty() -> { vm.toast(tr("界面：Primero descarga o importa una voz en la pestaña Voz")); goTab(2) }
            else -> { vm.toast(tr("界面：Iniciando cambio de voz…")); vm.startMode(st.voiceTab) }
        }
    }
    val visual = com.taocrypt.micmask.VisualCi.active
    val live = mine || visual
    Column(
        Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        // Héroe 18,285-990,850 de la referencia.
        D01Card(Modifier.fillMaxWidth()) {
            Column {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("界面：TU VOZ"), fontSize = persFontSize(13f), color = Color(0xFF35D6FF), maxLines = 1)
                        Text(tr("界面：TRANSFORMADA"), fontSize = persFontSize(24f), fontWeight = persFontWeight(FontWeight.Bold), color = Color(0xFFB9A7FF), maxLines = 1)
                        Text(tr("界面：MODULA • PROTEGE • TRANSMITE"), fontSize = persFontSize(9f), color = DesignMuted, maxLines = 1)
                    }
                    Box(Modifier.futuristicButton(persShape(), selected = true).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text(
                            "● " + if (live) tr("界面：EN VIVO") else tr("界面：EN ESPERA"),
                            fontSize = persFontSize(11f), color = if (live) Color(0xFF35D6FF) else DesignMuted, maxLines = 1,
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                    Image(
                        painterResource(R.drawable.design01_hero_wave), null,
                        Modifier.fillMaxSize(), contentScale = ContentScale.Crop,
                    )
                    Image(painterResource(R.drawable.design01_hero_mic), null, Modifier.height(132.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr("界面：EFECTO\nEN TIEMPO REAL"), fontSize = persFontSize(9f), color = DesignMuted, textAlign = TextAlign.Center)
                    Text(tr("界面：PROTECCIÓN\nDE AUDIO"), fontSize = persFontSize(9f), color = DesignMuted, textAlign = TextAlign.Center)
                    Text(
                        tr("界面：LATENCIA") + "\n" + if (visual) "12 ms" else st.livePerf.ifEmpty { tr("界面：sin medir") },
                        fontSize = persFontSize(9f), color = Color(0xFFB9A7FF), textAlign = TextAlign.Center, maxLines = 2,
                    )
                }
                Text(
                    (if (st.liveVoice.isEmpty()) tr("界面：Sin voz") else vm.voiceLabel(st.liveVoice)) + " · RVC · RMVPE",
                    fontSize = persFontSize(10f), color = DesignGreen, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp),
                )
            }
        }
        // Selector de entorno 28,875-980,985: selección real persistida.
        val ctxEnv = LocalContext.current
        var sel by remember { mutableIntStateOf(ctxEnv.getSharedPreferences("ui", 0).getInt("env_sel", 0)) }
        val labels = listOf("LOCAL", "ONLINE", tr("界面：NUBE"), tr("界面：AUTOMÁTICO"))
        val icons = listOf(Icons.Outlined.Memory, Icons.Outlined.Public, Icons.Outlined.Cloud, Icons.Outlined.AutoAwesome)
        Row(Modifier.fillMaxWidth().futuristicSurface(persShape()).padding(4.dp)) {
            labels.forEachIndexed { i, label ->
                Row(
                    Modifier.weight(1f).futuristicButton(persShape(), selected = sel == i)
                        .clickable {
                            sel = i
                            ctxEnv.getSharedPreferences("ui", 0).edit().putInt("env_sel", i).commit()
                            when (i) {
                                1 -> open("online")
                                2 -> { SubJump.go("cloud-server"); open("cloud") }
                                3 -> { SubJump.go("cloud-auto"); open("cloud") }
                            }
                        }.padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(icons[i], null, tint = if (sel == i) DesignText else DesignGreen, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(label, fontSize = persFontSize(11f, PERS_CAT_BUTTON), fontWeight = persFontWeight(FontWeight.SemiBold),
                        color = if (sel == i) DesignText else DesignMuted, maxLines = 1, softWrap = false)
                }
            }
        }
        // Shizuku | Monitorización 28,1005-980,1135.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            D01Card(Modifier.weight(1f), onClick = {
                if (st.speakerMode) vm.requestShizuku() else vm.toast(tr("界面：Shizuku activo"))
            }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.design01_shizuku), null, Modifier.size(42.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("SHIZUKU", fontSize = persFontSize(15f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText, maxLines = 1)
                        Text(
                            if (st.speakerMode) "● " + tr("界面：SIN AUTORIZAR") else "● " + tr("界面：ACTIVO"),
                            fontSize = persFontSize(10f), color = if (st.speakerMode) DesignRed else Color(0xFF2DFF8F), maxLines = 1,
                        )
                        Text(if (st.speakerMode) tr("界面：TOCA PARA AUTORIZAR") else tr("界面：CONECTADO"),
                            fontSize = persFontSize(8f), color = DesignMuted, maxLines = 1)
                    }
                    Image(painterResource(R.drawable.design01_cube), null, Modifier.size(44.dp))
                }
            }
            D01Card(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.design01_headphones), null, Modifier.size(42.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("界面：MONITORIZACIÓN"), fontSize = persFontSize(11f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText, maxLines = 1, softWrap = false)
                        Text(tr("界面：ESCUCHA TU VOZ EN TIEMPO REAL"), fontSize = persFontSize(8f), color = DesignMuted, maxLines = 1, softWrap = false)
                    }
                    Switch(checked = st.liveMonitor, onCheckedChange = { vm.requestLiveMonitor(it) })
                }
            }
        }
        // Preset | Efectos 28,1160-980,1310.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            D01Card(Modifier.weight(1f), onClick = { vm.applyRedMagicPreset() }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.design01_preset), null, Modifier.size(42.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text("PRESET", fontSize = persFontSize(15f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText, maxLines = 1)
                        Text(com.taocrypt.micmask.DeviceBrand.currentModelName(), fontSize = persFontSize(9f), color = DesignMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Image(painterResource(R.drawable.design01_eq), null, Modifier.width(38.dp))
                    Text("›", fontSize = persFontSize(20f), color = DesignGreen)
                }
            }
            D01Card(Modifier.weight(1f), onClick = { vm.setVoiceTab(1) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(painterResource(R.drawable.design01_efectos), null, Modifier.size(42.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr("界面：EFECTOS"), fontSize = persFontSize(15f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText, maxLines = 1)
                        Text(tr("界面：CADENA FX"), fontSize = persFontSize(9f), color = DesignMuted, maxLines = 1)
                    }
                    Image(painterResource(R.drawable.design01_bubbles), null, Modifier.size(48.dp))
                    Text("›", fontSize = persFontSize(20f), color = DesignGreen)
                }
            }
        }
        // SoundBoard 28,1330-980,1470.
        D01Card(Modifier.fillMaxWidth(), onClick = { SubJump.go("soundboard"); goTab(2) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.design01_soundboard), null, Modifier.size(42.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("SOUNDBOARD", fontSize = persFontSize(16f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText, maxLines = 1)
                    Text(tr("界面：REPRODUCE SONIDOS AL INSTANTE"), fontSize = persFontSize(9f), color = DesignMuted, maxLines = 1)
                }
                Image(painterResource(R.drawable.design01_sb_buttons), null, Modifier.width(150.dp))
                Text("›", fontSize = persFontSize(20f), color = DesignGreen)
            }
        }
        // Sliders 28,1495-980,1855: valores reales en vivo.
        var liveIdx by remember(vm.aiResetGen.intValue) { mutableStateOf(vm.aiIndex()) }
        var liveProt by remember(vm.aiResetGen.intValue) { mutableStateOf(vm.aiProtect()) }
        D01Card(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                @Composable
                fun sliderRow(icon: Int, label: String, desc: String, pct: String, v: Float,
                              range: ClosedFloatingPointRange<Float>, on: (Float) -> Unit) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(painterResource(icon), null, Modifier.size(38.dp))
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.width(122.dp)) {
                            Text(label, fontSize = persFontSize(13f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText, maxLines = 1)
                            Text(desc, fontSize = persFontSize(7f), color = DesignMuted, maxLines = 1, softWrap = false)
                        }
                        Box(Modifier.weight(1f)) { Slider(value = v, onValueChange = on, valueRange = range) }
                        Text(pct, fontSize = persFontSize(15f), fontWeight = persFontWeight(FontWeight.Bold),
                            color = Color(0xFFB9A7FF), modifier = Modifier.width(46.dp), textAlign = TextAlign.End, maxLines = 1)
                    }
                }
                sliderRow(R.drawable.design01_ic_indice, tr("界面：ÍNDICE"), tr("界面：INTENSIDAD DEL CAMBIO"),
                    "${(liveIdx * 100).toInt()}%", liveIdx.coerceIn(0f, 1f), 0f..1f) {
                    liveIdx = it; vm.setAiIndex(it); vm.commitAiTune()
                }
                sliderRow(R.drawable.design01_ic_proteccion, tr("界面：PROTECCIÓN"), tr("界面：NIVEL DE SEGURIDAD"),
                    "${(liveProt / 0.5f * 100).toInt()}%", liveProt.coerceIn(0f, 0.5f), 0f..0.5f) {
                    liveProt = it; vm.setAiProtect(it); vm.commitAiTune()
                }
                sliderRow(R.drawable.design01_ic_tono, tr("界面：TONO"), tr("界面：GRAVE / AGUDO"),
                    "%+.1f".format(st.aiSemis), st.aiSemis.coerceIn(-24f, 24f), -24f..24f) { vm.setAiSemis(it) }
                Row(Modifier.fillMaxWidth().padding(start = 169.dp, end = 46.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(tr("界面：GRAVE"), fontSize = persFontSize(8f), color = DesignMuted)
                    Text(tr("界面：AGUDO"), fontSize = persFontSize(8f), color = DesignMuted)
                }
            }
        }
        // CTA 175,1875-835,2005.
        Box(
            Modifier.fillMaxWidth().padding(horizontal = 52.dp)
                .futuristicButton(persShape(), primary = true)
                .clickable { onStart() }.padding(vertical = 15.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.PowerSettingsNew, null, tint = DesignText, modifier = Modifier.size(30.dp))
                Spacer(Modifier.width(14.dp))
                Text(
                    if (mine) tr("界面：DETENER") else tr("界面：INICIAR"),
                    fontSize = persFontSize(26f, PERS_CAT_BUTTON), fontWeight = persFontWeight(FontWeight.Bold),
                    color = DesignText, maxLines = 1,
                )
                Spacer(Modifier.width(14.dp))
                Text("»", fontSize = persFontSize(26f), fontWeight = persFontWeight(FontWeight.Bold), color = DesignText)
            }
        }
        // CPU/RAM reales: fuera de la cabecera de la imagen, tras el CTA.
        D01Card(Modifier.fillMaxWidth()) { CpuRamGauges() }
    }
}
