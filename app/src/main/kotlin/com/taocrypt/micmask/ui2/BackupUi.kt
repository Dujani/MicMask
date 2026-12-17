package com.taocrypt.micmask.ui2

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.L
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.UiState
import com.taocrypt.micmask.backup.BackupCodec
import com.taocrypt.micmask.backup.BackupManager
import com.taocrypt.micmask.tr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.window.WindowDialog

private fun sizeText(b: Long) = if (b >= 1048576) "%.1f MB".format(b / 1048576.0) else "${(b + 1023) / 1024} KB"

/** 设置 → 其他 →「备份与恢复」（电池白名单下面）：纯本地，SAF 选位置，单个 zip，不含模型 */
@Composable
fun BackupRestorePreference(vm: MainViewModel, st: UiState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var menu by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf<String?>(null) }
    var pending by remember { mutableStateOf<BackupCodec.Unpacked?>(null) }
    var restarted by remember { mutableStateOf(false) }
    var restorePassFor by remember { mutableStateOf<java.io.File?>(null) }
    var restorePass by remember { mutableStateOf("") }

    val saver = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = tr("正在备份…")
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { BackupManager.backup(ctx, uri) } }
            busy = null
            r.onSuccess { d ->
                vm.toast(tr("备份完成：{0} 项设置、{1} 个文件，共 {2}", d.manifest.prefs.values.sum(), d.manifest.roots.values.sumOf { it.files }, sizeText(d.bytes)))
            }.onFailure {
                L.w("备份与恢复：备份失败 ${it.javaClass.simpleName}")
                vm.toast(tr("备份失败：{0}", it.message ?: it.javaClass.simpleName))
            }
        }
    }
    val opener = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = tr("正在读取备份…")
        scope.launch {
            val r = withContext(Dispatchers.IO) { runCatching { BackupManager.inspect(ctx, uri) } }
            busy = null
            r.onSuccess { pending = it }.onFailure {
                L.w("备份与恢复：读取备份失败 ${it.javaClass.simpleName}")
                vm.toast(if (it is BackupCodec.BadBackup) tr("不是有效的 MicMask 备份文件") else tr("读取备份失败：{0}", it.message ?: it.javaClass.simpleName))
            }
        }
    }

    ArrowPreference(title = tr("备份与恢复"), summary = tr("把设置、预设、音效、声纹等备份到本地文件，不含模型"), onClick = { menu = true })

    if (menu) WindowDialog(show = true, title = tr("备份与恢复"),
        summary = tr("备份全部自定义内容：设置、用户预设、模型仓库地址、音色别名与排序、音效、声纹录入、常用语音。不含模型和音色文件，也不含日志、录音和输出。文件只保存在你选的位置，不会上传。"),
        onDismissRequest = { if (busy == null) menu = false }) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp)
            .verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            busy?.let { Text(it, fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(bottom = 8.dp)) }
            BackupPlusSection(vm) { file ->
                if (file.name.endsWith(".mmbk")) restorePassFor = file else {
                    busy = tr("正在读取备份…")
                    scope.launch {
                        val r = withContext(Dispatchers.IO) { runCatching {
                            BackupManager.inspect(ctx, android.net.Uri.fromFile(file)) } }
                        busy = null
                        r.onSuccess { pending = it }.onFailure {
                            vm.toast(tr("读取备份失败：{0}", it.message ?: it.javaClass.simpleName)) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TextButton(tr("备份到文件"), enabled = busy == null, onClick = { saver.launch(BackupManager.defaultName()) }, modifier = Modifier.weight(1f))
                TextButton(tr("从文件恢复"), enabled = busy == null, onClick = { opener.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*")) }, modifier = Modifier.weight(1f))
            }
            TextButton(tr("关闭"), enabled = busy == null, onClick = { menu = false }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = ButtonDefaults.textButtonColorsPrimary())
        }
    }

    restorePassFor?.let { file ->
        WindowDialog(show = true, title = tr("界面：Contraseña de la copia"),
            onDismissRequest = { restorePassFor = null }) {
            Column {
                top.yukonga.miuix.kmp.basic.TextField(value = restorePass,
                    onValueChange = { restorePass = it }, label = tr("界面：Contraseña"),
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth())
                TextButton(tr("界面：Restaurar"), modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.textButtonColorsPrimary(), onClick = {
                        val pass = restorePass; restorePassFor = null; restorePass = ""
                        busy = tr("正在读取备份…")
                        scope.launch {
                            val r = withContext(Dispatchers.IO) { runCatching {
                                val zip = com.taocrypt.micmask.backup.BackupPlus.decryptToTemp(ctx, file, pass)
                                BackupManager.inspect(ctx, android.net.Uri.fromFile(zip)) } }
                            busy = null
                            r.onSuccess { pending = it }.onFailure {
                                vm.toast(tr("界面：Contraseña incorrecta o copia dañada")) }
                        }
                    })
            }
        }
    }

    pending?.let { u ->
        val m = u.manifest
        val running = st.liveOn || com.taocrypt.micmask.inject.MicInjector.liveOn
        val c = m.counts
        WindowDialog(show = true, title = tr("从备份恢复"), onDismissRequest = { if (busy == null) { pending = null; BackupManager.discard(ctx) } }) {
            Column {
                val lines = buildList {
                    add(tr("备份时间：{0}", m.createdAt.ifBlank { "?" }))
                    add(tr("来自版本：{0}", m.appVersionName))
                    add(tr("设置项：{0} 个（其中用户预设 {1} 个、模型仓库 {2} 个、音色别名 {3} 个）",
                        u.prefs.values.sumOf { it.size }, c["userPresets"] ?: 0, c["repos"] ?: 0, c["voiceAliases"] ?: 0))
                    add(tr("音效 {0} 个文件 · 声纹 {1} 个文件 · 常用语音 {2} 个文件",
                        u.files["sounds"].orEmpty().size, u.files["voiceprint"].orEmpty().size, u.files["tts_library"].orEmpty().size))
                }
                Text(lines.joinToString("\n"), fontSize = 17.sp)
                if (BackupManager.fromNewer(m)) Text(tr("这个备份来自更新的版本，本机版本不认识的设置会被忽略，其余照常恢复。"),
                    fontSize = 14.sp, color = MiuixTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                if (running) Text(tr("变声正在运行，恢复前会先停止变声。"), fontSize = 14.sp, color = MiuixTheme.colorScheme.error, modifier = Modifier.padding(top = 8.dp))
                Text(tr("恢复会覆盖本机当前的设置、预设、音效、声纹和常用语音（已下载的模型不受影响），完成后需要重启 App。"),
                    fontSize = 14.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.padding(top = 8.dp))
                busy?.let { Text(it, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp)) }
                Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    TextButton(tr("取消"), enabled = busy == null, onClick = { pending = null; BackupManager.discard(ctx) }, modifier = Modifier.weight(1f))
                    TextButton(tr("界面：Fusionar"), enabled = busy == null, onClick = {
                        if (running) vm.stopAll()
                        busy = tr("正在恢复…")
                        scope.launch {
                            val r = withContext(Dispatchers.IO) { runCatching { BackupManager.apply(ctx, u, merge = true) } }
                            busy = null; pending = null
                            r.onSuccess { menu = false; restarted = true }.onFailure {
                                BackupManager.discard(ctx)
                                vm.toast(tr("恢复失败：{0}。部分内容可能已写入，建议重新恢复一次", it.message ?: it.javaClass.simpleName)) }
                        }
                    }, modifier = Modifier.weight(1f))
                    TextButton(tr("界面：Reemplazar"), enabled = busy == null, onClick = {
                        if (running) { L.i("备份与恢复：恢复前停止变声"); vm.stopAll() }
                        busy = tr("正在恢复…")
                        scope.launch {
                            val r = withContext(Dispatchers.IO) { runCatching { BackupManager.apply(ctx, u) } }
                            busy = null; pending = null
                            r.onSuccess { menu = false; restarted = true }.onFailure {
                                L.w("备份与恢复：恢复失败 ${it.javaClass.simpleName}")
                                BackupManager.discard(ctx)
                                vm.toast(tr("恢复失败：{0}。部分内容可能已写入，建议重新恢复一次", it.message ?: it.javaClass.simpleName))
                            }
                        }
                    }, modifier = Modifier.weight(1f), colors = ButtonDefaults.textButtonColorsPrimary())
                }
            }
        }
    }

    // 恢复完成：必须重启（内存里的设置还是旧的，继续用可能把旧值写回去），不给关闭
    if (restarted) WindowDialog(show = true, title = tr("恢复完成"), summary = tr("需要重启 App 才能生效。"), onDismissRequest = {}) {
        TextButton(tr("立即重启"), onClick = { BackupManager.restart(ctx) }, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColorsPrimary())
    }
}

/** Fase 22: copia completa/ligera cifrada, destinos, automática e historial. */
@Composable
internal fun BackupPlusSection(vm: MainViewModel, onRestoreFile: (java.io.File) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var complete by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var dest by remember { mutableStateOf("local") }
    var busy by remember { mutableStateOf(false) }
    var tick by remember { mutableStateOf(0) }
    var days by remember { mutableStateOf(com.taocrypt.micmask.backup.BackupPlus.autoFreqDays(ctx)) }
    var wifi by remember { mutableStateOf(ctx.getSharedPreferences("ui", 0).getBoolean("bk_wifi", false)) }
    var changes by remember { mutableStateOf(ctx.getSharedPreferences("ui", 0).getBoolean("bk_changes", false)) }
    var beforeUpd by remember { mutableStateOf(ctx.getSharedPreferences("ui", 0).getBoolean("bk_before_update", false)) }
    var reminder by remember { mutableStateOf(ctx.getSharedPreferences("ui", 0).getBoolean("bk_reminder", false)) }
    var limit by remember { mutableStateOf(com.taocrypt.micmask.backup.BackupPlus.limit(ctx)) }
    var davUrl by remember { mutableStateOf(ctx.getSharedPreferences("ui", 0).getString("bk_dav_url", "") ?: "") }
    var davUser by remember { mutableStateOf(ctx.getSharedPreferences("ui", 0).getString("bk_dav_user", "") ?: "") }
    var davPass by remember { mutableStateOf("") }
    val destLabels = listOf("local" to tr("界面：Local"), "drive" to "Google Drive", "telegram" to "Telegram",
        "casa" to tr("界面：Casa"), "rentado" to tr("界面：Rentado"), "webdav" to "WebDAV", "nextcloud" to "Nextcloud")
    Column {
        Text(tr("界面：Crear copia"), fontSize = 17.sp, color = MiuixTheme.colorScheme.onSurface)
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(tr("界面：Completa"), Modifier.weight(1f), fontSize = 14.sp)
            top.yukonga.miuix.kmp.basic.Switch(checked = complete, onCheckedChange = { complete = it })
            Text(tr("界面：Ligera"), fontSize = 14.sp, modifier = Modifier.padding(start = 8.dp))
        }
        top.yukonga.miuix.kmp.basic.TextField(value = password, onValueChange = { password = it },
            label = tr("界面：Contraseña de cifrado (opcional)"),
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth())
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            destLabels.forEach { (id, label) ->
                TextButton(label, enabled = !busy, onClick = { dest = id },
                    colors = if (dest == id) ButtonDefaults.textButtonColorsPrimary()
                    else ButtonDefaults.textButtonColors())
            }
        }
        if (dest in listOf("webdav", "nextcloud", "casa", "rentado")) {
            top.yukonga.miuix.kmp.basic.TextField(value = davUrl, onValueChange = { davUrl = it },
                label = tr("界面：URL del destino (https)"), modifier = Modifier.fillMaxWidth())
            top.yukonga.miuix.kmp.basic.TextField(value = davUser, onValueChange = { davUser = it },
                label = tr("界面：Usuario"), modifier = Modifier.fillMaxWidth())
            top.yukonga.miuix.kmp.basic.TextField(value = davPass, onValueChange = { davPass = it },
                label = tr("界面：Contraseña de la cuenta"),
                visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth())
        }
        TextButton(tr("界面：Crear copia ahora"), enabled = !busy, modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.textButtonColorsPrimary(), onClick = {
                busy = true
                scope.launch {
                    val r = withContext(Dispatchers.IO) { runCatching {
                        val f = com.taocrypt.micmask.backup.BackupPlus.create(ctx, complete, password, dest)
                        if (dest in listOf("webdav", "nextcloud", "casa", "rentado") && davUrl.isNotBlank()) {
                            ctx.getSharedPreferences("ui", 0).edit().putString("bk_dav_url", davUrl)
                                .putString("bk_dav_user", davUser).apply()
                            val code = com.taocrypt.micmask.backup.BackupPlus.upload(davUrl, davUser, davPass, f)
                            if (code !in 200..299) error("HTTP $code")
                        }
                        f
                    } }
                    busy = false; tick++
                    r.onSuccess { f ->
                        vm.toast(tr("界面：Copia creada: {0}", f.name))
                        if (dest == "drive" || dest == "telegram") {
                            val uri = androidx.core.content.FileProvider.getUriForFile(ctx,
                                ctx.packageName + ".files", f)
                            val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "application/octet-stream"; putExtra(android.content.Intent.EXTRA_STREAM, uri)
                                addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                if (dest == "telegram") setPackage("org.telegram.messenger")
                                if (dest == "drive") setPackage("com.google.android.apps.docs")
                            }
                            runCatching { ctx.startActivity(android.content.Intent.createChooser(send, f.name)) }
                                .onFailure { vm.toast(tr("界面：Conecta tu cuenta en la app de destino")) }
                        }
                    }.onFailure { vm.toast(tr("界面：Error al crear la copia: {0}", it.message ?: "")) }
                }
            })
        Text(tr("界面：Automática"), fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(0 to tr("界面：Apagada"), 1 to tr("界面：Diaria"), 7 to tr("界面：Semanal"), 30 to tr("界面：Mensual"))
                .forEach { (d, label) ->
                    TextButton(label, onClick = { days = d
                        com.taocrypt.micmask.backup.BackupPlus.setAuto(ctx, d, wifi, changes, beforeUpd, reminder) },
                        colors = if (days == d) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors())
                }
        }
        @Composable fun sw(label: String, v: Boolean, set: (Boolean) -> Unit) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), fontSize = 14.sp)
                top.yukonga.miuix.kmp.basic.Switch(checked = v, onCheckedChange = {
                    set(it); com.taocrypt.micmask.backup.BackupPlus.setAuto(ctx, days, wifi, changes, beforeUpd, reminder)
                })
            }
        }
        sw(tr("界面：Solo con WiFi"), wifi) { wifi = it }
        sw(tr("界面：Solo si hay cambios"), changes) { changes = it }
        sw(tr("界面：Antes de actualizar"), beforeUpd) { beforeUpd = it }
        sw(tr("界面：Recordatorio"), reminder) { reminder = it }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Text(tr("界面：Límite historial"), fontSize = 14.sp)
            listOf(3, 5, 10).forEach { n ->
                TextButton("$n", onClick = { limit = n
                    com.taocrypt.micmask.backup.BackupPlus.setLimit(ctx, n)
                    com.taocrypt.micmask.backup.BackupPlus.prune(ctx); tick++ },
                    colors = if (limit == n) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors())
            }
        }
        Text(tr("界面：Historial"), fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp))
        val hist = remember(tick) { com.taocrypt.micmask.backup.BackupPlus.history(ctx) }
        if (hist.isEmpty()) Text(tr("界面：Sin copias todavía"), fontSize = 14.sp)
        hist.forEach { f ->
            val meta = com.taocrypt.micmask.backup.BackupPlus.meta(f)
            Column(Modifier.padding(vertical = 4.dp)) {
                Text(f.name, fontSize = 14.sp)
                Text(java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US)
                    .format(java.util.Date(f.lastModified())) + " · " + sizeText(f.length()) +
                    " · " + (meta["destino"] ?: "local"), fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(tr("界面：Verificar"), onClick = {
                        scope.launch { val ok = withContext(Dispatchers.IO) {
                            com.taocrypt.micmask.backup.BackupPlus.verify(f) }
                            vm.toast(if (ok) tr("界面：Copia verificada") else tr("界面：La copia no coincide (dañada)")) }
                    })
                    TextButton(tr("界面：Restaurar"), onClick = { onRestoreFile(f) })
                    TextButton(tr("界面：Compartir"), onClick = {
                        val uri = androidx.core.content.FileProvider.getUriForFile(ctx,
                            ctx.packageName + ".files", f)
                        val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                            type = "application/octet-stream"; putExtra(android.content.Intent.EXTRA_STREAM, uri)
                            addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        ctx.startActivity(android.content.Intent.createChooser(send, f.name))
                    })
                    TextButton(tr("界面：Borrar"), onClick = {
                        com.taocrypt.micmask.backup.BackupPlus.delete(f); tick++ })
                }
            }
        }
    }
}
