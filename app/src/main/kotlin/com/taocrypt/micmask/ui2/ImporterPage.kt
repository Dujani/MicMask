package com.taocrypt.micmask.ui2

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.UniversalImport
import com.taocrypt.micmask.readNBytesCompat
import com.taocrypt.micmask.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Importador universal honesto (fase 6): elige archivos, la app lee solo la
 * cabecera (64 KB) y dice formato real, arquitectura, tamaño, memoria
 * estimada y compatibilidad antes de importar nada. Lo incompatible se
 * rechaza en español y el original queda intacto. El ZIP sigue siendo el
 * flujo principal. Catálogo local con peso real y descarga de un toque por
 * los flujos existentes (SHA-256 verificado).
 */
@Composable
internal fun ImporterPage(vm: MainViewModel, st: UiState, open: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    data class Row(val uri: Uri, val name: String, val d: UniversalImport.Detection)
    var rows by remember { mutableStateOf<List<Row>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }

    fun fmt(bytes: Long): String = when {
        bytes >= 1L shl 30 -> "%.2f GiB".format(bytes / (1L shl 30).toDouble())
        bytes >= 1L shl 20 -> "%.1f MiB".format(bytes / (1L shl 20).toDouble())
        bytes >= 1L shl 10 -> "%.1f KiB".format(bytes / (1L shl 10).toDouble())
        else -> "$bytes B"
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            rows = withContext(Dispatchers.IO) {
                uris.mapNotNull { u ->
                    runCatching {
                        var name = u.lastPathSegment.orEmpty().substringAfterLast('/')
                        var size = -1L
                        ctx.contentResolver.query(u, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                            ?.use { c -> if (c.moveToFirst()) { name = c.getString(0) ?: name; size = c.getLong(1) } }
                        val head = ctx.contentResolver.openInputStream(u)!!.use { it.readNBytesCompat(65536) }
                        if (size < 0) size = head.size.toLong()
                        Row(u, name, UniversalImport.detect(name, head, size))
                    }.getOrNull()
                }
            }
            busy = false
        }
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding()
        .padding(top = 12.dp, bottom = 24.dp)) {
        com.taocrypt.micmask.ui2.chrome.ChromeTopSpacer()
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("通用导入器"), fontWeight = persFontWeight(FontWeight.Medium))
                Text(tr("按文件头识别，不只看扩展名。先分析再导入：不兼容的会用西班牙语说明原因，原文件保持不变。ZIP 仍是主要方式。"),
                    fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 4.dp))
                Spacer(Modifier.height(10.dp))
                Text(if (busy) tr("正在分析…") else tr("选择文件分析"),
                    Modifier.clip(persShape()).clickable(enabled = !busy) { picker.launch(arrayOf("*/*")) }
                        .padding(vertical = 6.dp),
                    fontSize = persFontSize(17f), color = MiuixTheme.colorScheme.primary)
                for (r in rows) {
                    Spacer(Modifier.height(10.dp))
                    Text(r.name, fontSize = persFontSize(17f), fontWeight = persFontWeight(FontWeight.Medium))
                    Text("${r.d.architecture} · ${fmt(r.d.sizeBytes)} · ${tr("预计内存")} ${fmt(r.d.memoryBytes)}",
                        fontSize = persFontSize(14f), color = Dim)
                    if (r.d.extensionMismatch)
                        Text(tr("扩展名与文件头不一致，以文件头为准。"), fontSize = persFontSize(14f), color = Dim)
                    Text(tr(r.d.reasonKey), fontSize = persFontSize(14f),
                        color = if (UniversalImport.importable(r.d.verdict)) MiuixTheme.colorScheme.primary else Dim)
                }
                val ok = rows.filter { UniversalImport.importable(it.d.verdict) }
                if (ok.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text(tr("导入兼容的 {0} 个", ok.size),
                        Modifier.clip(persShape()).clickable { vm.importModelFiles(ok.map { it.uri }) }
                            .padding(vertical = 6.dp),
                        fontSize = persFontSize(17f), color = MiuixTheme.colorScheme.primary)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Card(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            Column(Modifier.padding(16.dp)) {
                Text(tr("本地模型目录"), fontWeight = persFontWeight(FontWeight.Medium))
                Text(tr("真实大小写在代码里；点一下自动下载并校验 SHA-256。"),
                    fontSize = persFontSize(14f), color = Dim, modifier = Modifier.padding(top = 4.dp))
                for (e in UniversalImport.CATALOG) {
                    Spacer(Modifier.height(10.dp))
                    Text(tr(e.nameKey), fontSize = persFontSize(17f))
                    Text("${e.engine} · ${fmt(e.sizeBytes)}", fontSize = persFontSize(14f), color = Dim)
                    Text(if (e.route == "tts2") tr("Abrir") else tr("下载"), Modifier.clip(persShape()).clickable {
                        when (e.route) {
                            "mv2" -> vm.mv2ModelDownload()
                            else -> open(e.route)
                        }
                    }.padding(vertical = 4.dp), fontSize = persFontSize(14f), color = MiuixTheme.colorScheme.primary)
                }
            }
        }
    }
}
