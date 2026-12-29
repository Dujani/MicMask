import java.util.Properties
import java.io.FileInputStream
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.taocrypt.micmask"
    compileSdk = 37

    defaultConfig {
        applicationId = if (project.hasProperty("pruebas42")) "com.taocrypt.micmask.pruebas42" else "com.taocrypt.micmask"
        minSdk = 26
        targetSdk = 34
        versionCode = 269
        versionName = "2.1.4-alpha.13-es.64"
        // Beacon 后台（公告 / 推荐位 / 匿名统计 / 反馈）：CI 从 Secrets 注入，源码与本地构建为空 → SDK 关闭
        fun env(k: String) = (System.getenv(k) ?: "").replace("\\", "").replace("\"", "")
        buildConfigField("String", "BEACON_URL", "\"${env("BEACON_URL")}\"")
        buildConfigField("String", "BEACON_APP_ID", "\"${env("BEACON_APP_ID")}\"")
        buildConfigField("String", "BEACON_KEY", "\"${env("BEACON_KEY")}\"")
        // 构建标识（CI 提交 + 运行号；本地构建为 local+构建时间秒，同 versionCode 的本地测试包互相升级也会重启旧注入进程）：App 连上注入进程时比对，同 versionCode 的测试包升级后也能认出旧注入进程并重启它
        buildConfigField("boolean", "PRUEBAS42", if (project.hasProperty("pruebas42")) "true" else "false")
        manifestPlaceholders["appLabel"] = if (project.hasProperty("pruebas42")) "MicMask Pruebas No. 42" else "MicMask"
        buildConfigField("String", "BUILD_STAMP", "\"${env("GITHUB_SHA").take(12).ifEmpty { "local" + (System.currentTimeMillis() / 1000) }}-${env("GITHUB_RUN_ID")}\"")
        ndk {
            // 只出 arm64-v8a（ONNX Runtime 与原生声码器 libmicmask_vocoder.so）
            // No. 30: -PvisualCi añade x86_64 solo para el emulador efímero de CI visual; la APK publicada sigue arm64.
            abiFilters += if (project.hasProperty("visualCi")) listOf("x86_64") else listOf("arm64-v8a")
        }
        if (!project.hasProperty("visualCi")) externalNativeBuild {
            cmake {
                arguments += listOf("-DANDROID_STL=c++_static")
            }
        }
    }

    // 原生 NEON fp16 声码器（app/src/main/cpp，内核移植自 nasuiyile/mobile-rvc，MIT）
    ndkVersion = "28.2.13676358"
    if (!project.hasProperty("visualCi")) externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    // 签名：读 -PsigningProps=xxx.properties（storeFile/storePassword/keyAlias/keyPassword）
    val signingProps = (project.findProperty("signingProps") as String?)?.let { path ->
        Properties().apply { FileInputStream(path).use { load(it) } }
    }
    signingConfigs {
        if (signingProps != null) create("taocrypt") {
            storeFile = file(signingProps.getProperty("storeFile"))
            storePassword = signingProps.getProperty("storePassword")
            keyAlias = signingProps.getProperty("keyAlias")
            keyPassword = signingProps.getProperty("keyPassword")
            storeType = "pkcs12"
        }
    }
    buildTypes {
        if (signingProps != null) {
            getByName("debug") { signingConfig = signingConfigs.getByName("taocrypt") }
            getByName("release") { signingConfig = signingConfigs.getByName("taocrypt") }
        }
    }

    lint {
        // CI 发版不因 lint 中断
        checkReleaseBuilds = false
        abortOnError = false
        // round5：-PlintNewApiOnly=true 时只查 NewApi（CI 报告用：minSdk 26，查启动路径上的 API 28+ 调用）
        if (project.hasProperty("lintNewApiOnly")) { checkOnly += "NewApi"; xmlReport = true; textReport = true }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }


    buildFeatures {
        compose = true
        // 调试通路（TTS 无人值守等）依赖 BuildConfig.DEBUG
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
            excludes += "/META-INF/DEPENDENCIES"
        }
        jniLibs {
            // 全量包体积已经很大，原生库保持压缩（解包到 lib 目录，不影响加载）
            useLegacyPackaging = true
        }
    }

    // 全量包：把 model_assets/{models,tts} 一起打进 APK，用户装完首次启动自动导入。
    // -PbundleModels=true   → 全量包（约 950 MB，懒人一键）
    // 不加参数              → 轻量包（约 63 MB，开发调试用，模型自己 adb push）
    val bundleModels = (project.findProperty("bundleModels") as String?)?.toBoolean() ?: false
    androidResources {
        // 模型是已压缩过的二进制，再压一遍纯属浪费时间，还会让 openFd() 拿不到长度
        noCompress += listOf("onnx", "bin", "data", "refbin")
    }
    if (bundleModels) {
        sourceSets["main"].assets.srcDir("${rootProject.projectDir}/model_assets")
    }
    // 远程连接（Tailscale，实验，第 5 轮）：插件的 Kotlin 加载器 + 与传音协议的适配层（plugins/tailscale/kotlin，与电脑版共用同一份源码）；
    // 插件库本身（.so）在线下载、不打包进 APK
    // AGP 内置 Kotlin 不编译 java 源目录里的 .kt：必须加到 kotlin 源目录（第 5 轮只在 bt 副本里把文件复制进 app/src 编译过，CI 才暴露）
    sourceSets["main"].kotlin.srcDir("${rootProject.projectDir}/plugins/tailscale/kotlin")
}

dependencies {
    implementation(project(":core"))
    implementation(project(":beacon"))

    implementation(platform("androidx.compose:compose-bom:2026.03.01"))
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.core:core-splashscreen:1.0.1")
    implementation("androidx.activity:activity-compose:1.12.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("top.yukonga.miuix.kmp:miuix-ui:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-icons:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-blur:0.9.4")
    implementation("top.yukonga.miuix.kmp:miuix-preference:0.9.4")
    // 柔光玻璃底栏 / 宽屏侧栏 / 模糊顶栏 / 下拉面板的背景模糊（Apache-2.0）：Android 12+ 走 RenderEffect 真模糊，更低版本退化为半透明底色。
    // 1.7.3 与 NetPilot 同版本；要求 Compose UI 1.12（miuix 0.9.4 已带）、Kotlin stdlib 2.3.20+、minSdk 23（本项目 26）。许可见 NOTICE.md
    implementation("dev.chrisbanes.haze:haze:1.7.3")
    // No. 42 OMEGA 300: presets de material cristal del mismo motor Haze
    // (Apache-2.0), usados de verdad en navegación, top bar y desplegables.
    implementation("dev.chrisbanes.haze:haze-materials:1.7.3")
    // No. 42 OMEGA 300: motor externo de animación vectorial Lottie
    // (Apache-2.0), composición local res/raw/omega_wave.json en el héroe
    // de los diseños 01–30; sin red ni descarga posterior.
    implementation("com.airbnb.android:lottie-compose:6.7.1")
    // No. 42 OMEGA 300: motor 3D externo real SceneView + Google
    // Filament (Apache-2.0), físicamente en la APK con sus .so; escena
    // PBR visible en el héroe de los diseños 01–30, sin red.
    implementation("io.github.sceneview:sceneview:4.81.0")
    // 录音 / 合成两页要用到 Mic、Stop、GraphicEq 这些不在 icons-core 里的图标
    implementation("androidx.compose.material:material-icons-extended")

    // Shizuku：以 shell 身份跑「麦克风注入」服务（AudioPolicy MIX_ROLE_INJECTOR）
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    // ONNX Runtime Android（带 QNN EP 的版本，只有 arm64-v8a）。
    // 高通 QNN 运行库（com.qualcomm.qti:qnn-runtime）不随 App 分发：其许可不允许单独分发，且与 GPL 合并分发有冲突；
    // 用户需要 NPU 时在 App 内同意许可后从官方 Maven 仓库按需下载（QnnPack.kt）。
    implementation("com.microsoft.onnxruntime:onnxruntime-android-qnn:1.29.0") { exclude(group = "com.qualcomm.qti") }

    // 人声分离高质量档（nvs-p-v5，3.0.2 测试中）：ExecuTorch Android 运行时直接跑 NeriPlayer 发布的原版 .pte（XNNPACK，CPU）。
    // Maven Central 官方 AAR（BSD-3-Clause），版本钉 1.5.1：与 .pte（头 ET12）导出 / 上游 NeriPlayer CPU 运行时（nvs-runtime-executorch-1.5.1）/
    // 评估用的 Python executorch 同一版本。带 arm64-v8a、x86_64 两个 libexecutorch.so，abiFilters 只留 arm64-v8a；
    // 依赖 fbjni 0.7.0（libfbjni.so + libc++_shared.so，Apache-2.0）与 SoLoader nativeloader 0.10.5（Apache-2.0）。模型权重不进 APK。许可见 NOTICE.md
    implementation("org.pytorch:executorch-android:1.5.1")

    // 软件回声消除（WebRTC AEC3，可选功能默认关）：Kotlin/JNI 绑定。3.0.x 换到 groupId cn.enaium.webrtc 的 1.0.4-rolling.pRJneQThJ
    // （修了 32/48 kHz 分频带，上游提交 b493670；Maven 上这个坐标目前只有这一个版本，钉死它）；旧坐标 cn.enaium.webrtc.aec3:1.0.3 不分频带。
    // AAR 带 4 个 ABI 的 .so，上面 abiFilters 只留 arm64-v8a，
    // 发布的 .so 带调试段（约 12 MB），靠 CI 装了 NDK 时 AGP 的 strip 降到约 1.5 MB。许可见 NOTICE.md
    implementation("cn.enaium.webrtc:webrtc-aec3-kmp-android:1.0.4-rolling.pRJneQThJ")

    // 天玑 NPU 声码器（2.1.4-alpha.7 起，测试中）：LiteRT CompiledModel + Google Maven 的联发科 NPU 运行时
    // （libLiteRtDispatch_MediaTek / libLiteRtCompilerPlugin_MediaTek，Apache-2.0；NeuronAdapter 用手机系统自带的，不随包）。
    // 版本与 perftest-1.3 实测一致（K70 至尊版 MT6989 / 2506BPN68G MT6991 都跑通）。flatbuffers-java 用来在手机上直接写 .tflite。
    implementation("com.google.ai.edge.litert:litert:2.4.2")
    implementation("com.google.ai.edge.litert:litert-npu-runtime-mediatek:2.4.2")
    // fb-crash-2240：WorkManager 由 LiteRT（ai-delivery → asset-delivery）间接带进来，MicMask 自己不用。显式依赖同版本 2.9.1，
    // 只为让 MicMaskApp 实现 Configuration.Provider（清单里去掉了启动自动初始化，改按需初始化 + 只记日志的初始化异常处理）
    implementation("androidx.work:work-runtime:2.9.1")
    implementation("com.google.flatbuffers:flatbuffers-java:24.3.25")
    // 传音 MicMask 自有协议的 Opus 编解码：Concentus（libopus 纯 Java 移植，BSD-3-Clause），电脑版共用
    implementation("io.github.jaredmdobson:concentus:1.0.2")

    // 声纹聚焦（Alkove Focus，可选功能默认关，Apache-2.0）：钉 0.5.0。AAR 带 arm64-v8a / x86_64 两个 .so，abiFilters 只留 arm64-v8a。
    // 模型（.alk）不打包，运行时按 AlkoveStore 里钉的 revision 下载；升级 SDK 时同步更新 AlkoveStore.MODELS。许可见 NOTICE.md
    implementation("ai.alkove:alkove:0.5.0")

    // 传音二维码配对（Apache-2.0）：zxing core 生成 / 解码二维码；zxing-android-embedded 提供扫码界面（Camera1 预览，体积小，不引入 CameraX）。
    // embedded 4.3.0 默认依赖 core 3.4.1，这里显式钉 3.5.3（同一 API，修复若干解码问题）。许可见 NOTICE.md
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0") { isTransitive = false }

    // Piper en español (fase A texto→voz clonada): sherpa-onnx 1.13.8, AAR oficial
    // static-link (ONNX Runtime enlazado dentro de libsherpa-onnx-jni.so, sin duplicar
    // libonnxruntime.so con el de arriba). No va en el repo: la tarea downloadSherpaAar
    // lo baja de la release oficial y verifica su SHA-256 antes de compilar.
    // Licencias: sherpa-onnx Apache-2.0, ONNX Runtime MIT, espeak-ng GPL-3.0-or-later
    // (compatible con MicMask GPL-3.0). Detalle en docs/tts-fase-a.md.
    implementation(files("libs/sherpa-onnx-static-link-onnxruntime-1.13.8.aar"))

    // Pocket TTS en español (fase B): MediaPipe tasks-audio 1.4.0 (Apache-2.0)
    // ejecuta el paquete LiteRT .litertlm descargable (voces predefinidas
    // lola/alba; sin clonación nativa en Android, ver docs/tts-fase-b.md).
    // Su AAR declara minSdk 28: en Android 8/8.1 el motor se marca no
    // disponible en PocketProvider y el manifiesto usa overrideLibrary.
    implementation("com.google.mediapipe:tasks-audio:1.4.0")

    // Traducción local (fase 7): ML Kit Translate + Language ID (Google),
    // seleccionable junto a Opus-MT abierto. Paquetes de idioma ~30 MB se
    // descargan de un toque desde Google y luego funcionan sin internet.
    implementation("com.google.mlkit:translate:17.0.3")
    implementation("com.google.mlkit:language-id:17.0.6")

    testImplementation("junit:junit:4.13.2")
    // org.json real en JVM: el stub de android.jar lanza "Stub!" y los
    // parsers del actualizador se prueban con fixtures de releases reales.
    testImplementation("org.json:json:20240303")
    debugImplementation("androidx.compose.ui:ui-tooling")
}

// 使用教程：构建时把 docs/manual.md 复制成生成的 assets/manual.md（只有一份源文件，App 内置副本永远与仓库一致）
abstract class CopyManual : DefaultTask() {
    @get:InputFile abstract val src: RegularFileProperty
    @get:InputFile abstract val srcEs: RegularFileProperty
    @get:OutputDirectory abstract val outDir: DirectoryProperty
    @TaskAction fun run() {
        val d = outDir.get().asFile
        d.mkdirs()
        src.get().asFile.copyTo(File(d, "manual.md"), overwrite = true)
        // Manual en español (corrección 2026-12-16): la app lo sirve con idioma español
        srcEs.get().asFile.copyTo(File(d, "manual.es.md"), overwrite = true)
    }
}
val copyManual = tasks.register<CopyManual>("copyManual") {
    src.set(rootProject.layout.projectDirectory.file("docs/manual.md"))
    srcEs.set(rootProject.layout.projectDirectory.file("docs/manual.es.md"))
}
androidComponents {
    onVariants { v -> v.sources.assets?.addGeneratedSourceDirectory(copyManual, CopyManual::outDir) }
}

kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21) }
}

// Descarga el AAR de sherpa-onnx 1.13.8 (static-link) desde la release oficial de
// k2-fsa/sherpa-onnx y verifica tamaño + SHA-256 fijados. Si ya está y cuadra, no baja nada.
// El AAR no se guarda en git (app/libs/*.aar está en .gitignore).
abstract class DownloadSherpaAar : DefaultTask() {
    @get:OutputFile abstract val out: RegularFileProperty
    @TaskAction fun run() {
        val url = "https://github.com/k2-fsa/sherpa-onnx/releases/download/v1.13.8/sherpa-onnx-static-link-onnxruntime-1.13.8.aar"
        val expectedSize = 38_691_998L
        val expectedSha = "b22c3fc1b6a45666d28892bb2f7694beeb77a8362d7ebd77c1a5431ec9435471"
        val f = out.get().asFile
        fun sha256(file: File): String {
            val md = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(1 shl 20)
                while (true) { val n = input.read(buf); if (n < 0) break; md.update(buf, 0, n) }
            }
            return md.digest().joinToString("") { "%02x".format(it) }
        }
        if (f.isFile && f.length() == expectedSize && sha256(f) == expectedSha) return
        f.parentFile.mkdirs()
        val tmp = File(f.path + ".part")
        var lastError: Exception? = null
        repeat(3) { attempt ->
            try {
                val conn = URL(url).openConnection() as HttpURLConnection
                conn.connectTimeout = 30_000; conn.readTimeout = 120_000
                conn.instanceFollowRedirects = true
                conn.inputStream.use { input -> tmp.outputStream().use { input.copyTo(it, 1 shl 20) } }
                if (tmp.length() != expectedSize) throw IOException("tamaño ${tmp.length()} != $expectedSize")
                val sha = sha256(tmp)
                if (sha != expectedSha) throw IOException("SHA-256 no cuadra: $sha")
                f.delete()
                if (!tmp.renameTo(f)) throw IOException("no se pudo mover el AAR a ${f.path}")
                return
            } catch (e: Exception) {
                lastError = e
                logger.warn("downloadSherpaAar intento ${attempt + 1} falló: ${e.message}")
                Thread.sleep(2_000)
            }
        }
        throw GradleException("No se pudo descargar sherpa-onnx 1.13.8 desde $url", lastError)
    }
}
val downloadSherpaAar = tasks.register<DownloadSherpaAar>("downloadSherpaAar") {
    out.set(layout.projectDirectory.file("libs/sherpa-onnx-static-link-onnxruntime-1.13.8.aar"))
    // Sin up-to-date de Gradle: la propia tarea comprueba hash y sale al instante si cuadra
    outputs.upToDateWhen { false }
}
tasks.named("preBuild") { dependsOn(downloadSherpaAar) }
