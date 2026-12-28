package com.taocrypt.micmask.ui2

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * AstraF0 音高模型的下载确认框与「还缺模型」提示（实时 AI 变声「音高算法」和文件变声页「音高算法」共用，口径同 FCPE）。
 * 模型只从已添加的模型仓库下载（清单 pitch 段），不进 APK、不写死地址。
 */
@Composable
internal fun AstraF0DownloadDialog(vm: MainViewModel, onDismiss: () -> Unit, onStart: () -> Unit = {}, onDone: (Boolean) -> Unit) {
    WindowDialog(show = true, title = tr("下载 AstraF0 音高模型"), onDismissRequest = onDismiss) {
        Text(tr("AstraF0 需要从已添加的模型仓库额外下载约 4.4 MB 的模型（MIT 许可，来自 KdaiP/AstraF0，由 MicMask 转成 ONNX），下载后校验完整性，只存在本机。"), fontSize = 14.sp)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            TextButton(tr("取消"), onClick = onDismiss, modifier = Modifier.weight(1f))
            TextButton(tr("下载"), onClick = { onDismiss(); onStart(); vm.astraDownload(onDone) }, modifier = Modifier.weight(1f),
                colors = ButtonDefaults.textButtonColorsPrimary())
        }
    }
}

/** 仓库里拿不到 AstraF0（没有启用的仓库 / 仓库清单里没有）：仍用 RMVPE */
@Composable
internal fun AstraF0MissDialog(vm: MainViewModel) {
    val miss by vm.astraMiss.collectAsStateWithLifecycle()
    miss?.let { noRepo ->
        WindowDialog(show = true, title = tr("还缺 AstraF0 模型"), onDismissRequest = { vm.dismissAstraMiss() }) {
            Text(if (noRepo) tr("AstraF0 音高模型和基础模型一样，要从模型仓库下载，这台手机上还没有添加（或已全部关闭）模型仓库。\n\n请先到「设置 → 模型仓库」添加官方模型仓库，再回来选 AstraF0。现在仍用 RMVPE。")
                 else tr("已添加的模型仓库里没有 AstraF0 音高模型。\n\n请先到「设置 → 模型仓库」添加官方模型仓库（官方仓库提供 AstraF0），再回来选 AstraF0。现在仍用 RMVPE。"), fontSize = 14.sp)
            TextButton(tr("知道了"), onClick = { vm.dismissAstraMiss() }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                colors = ButtonDefaults.textButtonColorsPrimary())
        }
    }
}
