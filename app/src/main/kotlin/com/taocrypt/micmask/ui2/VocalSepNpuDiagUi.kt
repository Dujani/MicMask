package com.taocrypt.micmask.ui2

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.taocrypt.micmask.MainViewModel
import com.taocrypt.micmask.VocalSepNpuDiag
import com.taocrypt.micmask.tr
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.window.WindowDialog

/**
 * test6：「NPU 分离精度诊断」弹窗（入口在文件变声页「分离用 NPU」开关下，开发者向）。
 * 没在跑：说明 + 三个按钮（逐段定位 / QNN 选项组合 / 全部，各写预计耗时）+ 取消；在跑：进度 +「停止诊断」+「后台运行」（关弹窗，诊断继续）；
 * 跑完：结果摘要 +「知道了」。test7：加「GELU 写法与区域」；点任一项先提示预计耗时，确认后才开始。弹窗开着、诊断在跑时保持屏幕常亮（诊断要十几分钟，熄屏后系统可能把 App 放到后台限速）。
 */
@Composable
internal fun VocalSepNpuDiagDialog(vm: MainViewModel, busy: Boolean, onDismiss: () -> Unit) {
    val prog by VocalSepNpuDiag.progress.collectAsState()
    val sum by VocalSepNpuDiag.summary.collectAsState()
    val view = LocalView.current
    var pending by remember { mutableStateOf<Int?>(null) }
    DisposableEffect(prog != null) {
        val on = prog != null
        if (on) view.keepScreenOn = true
        onDispose { if (on) view.keepScreenOn = false }
    }
    WindowDialog(show = true, title = tr("NPU 分离精度诊断"), onDismissRequest = onDismiss) {
        val p = prog
        val s = sum
        when {
            p != null -> {
                Text(p, fontSize = 14.sp)
                Text(tr("诊断进行中，请让 App 留在前台、屏幕保持打开。每一步的结果都会写进日志。"), fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                TextButton(tr("停止诊断"), onClick = { vm.sepNpuDiagCancel() }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
                TextButton(tr("后台运行"), onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.textButtonColorsPrimary())
            }
            s != null -> {
                Column(Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) { Text(s, fontSize = 13.sp) }
                TextButton(tr("再诊断一次"), onClick = { VocalSepNpuDiag.summary.value = null }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
                TextButton(tr("知道了"), onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.textButtonColorsPrimary())
            }
            pending != null -> {
                val md = pending ?: VocalSepNpuDiag.ALL
                Text(tr("将运行「{0}」，预计 {1}。", VocalSepNpuDiag.modeName(md), VocalSepNpuDiag.estimate(md)), fontSize = 14.sp)
                Text(tr("期间请让 App 留在前台、屏幕保持打开，不能转换；可以随时停止，已完成的部分照样写进日志。"), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                if (busy) Text(tr("正在转换，等转换结束后再诊断。"), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                TextButton(tr("开始诊断"), onClick = { pending = null; vm.sepNpuDiagStart(md) }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp), colors = ButtonDefaults.textButtonColorsPrimary())
                TextButton(tr("返回"), onClick = { pending = null }, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
            else -> {
                Text(tr("给开发者定位「分离用 NPU」精度不够的原因用，不影响正常使用，也不改变 NPU 的校验结论。"), fontSize = 14.sp)
                Text(tr("逐段定位：把分离模型按块截成若干段，每段在 NPU 上编译运行一遍，和 CPU 结果比较，找出误差从哪一段开始变大。"), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Text(tr("QNN 选项组合：整个模型换几种 NPU 设置各编译运行一次（关掉 fp16 精度、最高优化级别、把 GELU / Softmax / LayerNorm 留在 CPU），比较精度和速度。"), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Text(tr("GELU 写法与区域：把模型里的 GELU 换成几种写法（含只改掩码部分的混合写法）各编译运行一次，再把掩码部分的 GELU 留在 CPU 作对照，比较精度和速度。"), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                Text(tr("诊断期间不能转换；可以随时停止。编译的临时文件跑完会删除。结果写进日志，跑完后请在日志页导出日志发给开发者。"), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                if (busy) Text(tr("正在转换，等转换结束后再诊断。"), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                TextButton(tr("逐段定位（{0}）", VocalSepNpuDiag.estimate(VocalSepNpuDiag.BLOCKS)), onClick = { pending = VocalSepNpuDiag.BLOCKS }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp))
                TextButton(tr("QNN 选项组合（{0}）", VocalSepNpuDiag.estimate(VocalSepNpuDiag.OPTIONS)), onClick = { pending = VocalSepNpuDiag.OPTIONS }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                TextButton(tr("GELU 写法与区域（{0}）", VocalSepNpuDiag.estimate(VocalSepNpuDiag.GELU)), onClick = { pending = VocalSepNpuDiag.GELU }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                TextButton(tr("全部（{0}）", VocalSepNpuDiag.estimate(VocalSepNpuDiag.ALL)), onClick = { pending = VocalSepNpuDiag.ALL }, enabled = !busy,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                TextButton(tr("取消"), onClick = onDismiss, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.textButtonColorsPrimary())
            }
        }
    }
}
