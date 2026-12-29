# QNN HTP 后端垫片（原型，未接入构建）

`qnnshim.c`：ORT QNN EP 的 `backend_path` 指向它编出的 so；它加载真正的 libQnnHtp.so，把 HTP 接口提供者函数表里的 graphCreate
就地换成包装函数，在每次 graphCreate 时按环境变量 `MM_QNN_GCFG`（如 `15=0`、`15=0,16=1`）追加 HTP 自定义图配置：

- 15 = QNN_HTP_GRAPH_CONFIG_OPTION_ADVANCED_ACTIVATION_FUSION（0 = 禁用 Conv + 高级激活融合，与 onnxruntime-qnn PR #1315 的
  `disable_htp_advanced_activation_fusion=1` 等价）
- 16 = QNN_HTP_GRAPH_CONFIG_OPTION_HIGH_PRECISION_SIGMOID（1 = 高精度 Sigmoid；ORT 未暴露）

`MM_QNN_HTP_REAL` 指定真库路径（缺省：垫片同目录的 libQnnHtp.so）。不设 `MM_QNN_GCFG` 时原样调用。
只在首次编译时起作用；从 EP 上下文缓存加载不调用 graphCreate。

Android 编译（沙箱验证可编，9.4 KB）：
`$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/clang --target=aarch64-linux-android26 -O2 -shared -fPIC -o libMicMaskQnnShim.so qnnshim.c -ldl -llog`

`sandbox/`：x86 HTP 模拟验证用（onnxruntime-qnn v2.9.0 linux-x64 包 + onnxruntime-linux-x64 1.30.0，qemu-user 跑在 aarch64 沙箱）：
drv.c（ORT C API 驱动，插件 EP），run_small.sh / run_maskhead.sh / guard.sh（内存守护）/ cmp.py / mkcmp.py / mk_maskhead.py。
结果见 docs/notes/ort-qnn-fusion-eval-2026-12-29.md。

思路参考 zoompilot/jetlink android/qnn/htp_no_activation_fusion.c（MIT），代码为重写（不复制 QnnInterface_t，改为就地替换函数指针）。
