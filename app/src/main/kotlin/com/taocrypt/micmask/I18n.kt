package com.taocrypt.micmask

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

/**
 * 运行时界面翻译。源码里的中文字面量就是 key（插值写成 {0}{1}…），
 * 英文从 assets/i18n/en.json 查表，西班牙文从 assets/i18n/es.json 查表。
 *
 * - 语言设置：prefs "ui" 的 int "lang"：0 跟随系统（中文→中文、西班牙语→西班牙文、其余→英文）、
 *   1 简体中文、2 English、3 Español
 * - 回退链：西班牙文 → 英文 → 中文；英文 → 中文。西班牙文缺条目时不直接露中文（有英文就用英文）
 * - 状态放在 Compose mutableState 里：Compose 里调用 [tr] 的地方切换语言后会自动重组
 * - shell 进程（注入服务）不调用 [init]，始终是中文；日志不翻译
 */
object I18n {
    const val PREFS = "ui"
    const val KEY = "lang"

    /** 0 跟随系统 1 简体中文 2 English 3 Español */
    var lang by mutableIntStateOf(0); private set
    /** 当前是否英文（已结合系统语言算好） */
    var english by mutableStateOf(false); private set
    /** 当前是否西班牙文（已结合系统语言算好） */
    var spanish by mutableStateOf(false); private set

    @Volatile private var en: Map<String, String> = emptyMap()
    @Volatile private var es: Map<String, String> = emptyMap()
    @Volatile private var loaded = false

    private fun load(app: Context, name: String): Map<String, String> = runCatching {
        val o = org.json.JSONObject(app.assets.open("i18n/$name").bufferedReader().use { it.readText() })
        val m = HashMap<String, String>(o.length() * 2)
        o.keys().forEach { k -> m[k] = o.optString(k) }
        m
    }.getOrElse { L.w("加载翻译 $name 失败：${it.message}"); emptyMap() }

    fun init(ctx: Context) {
        val app = ctx.applicationContext ?: ctx
        if (!loaded) synchronized(this) {
            if (!loaded) {
                en = load(app, "en.json")
                es = load(app, "es.json")
                loaded = true
            }
        }
        apply(app.getSharedPreferences(PREFS, 0).getInt(KEY, 0))
    }

    /** 切换语言并保存 */
    fun set(ctx: Context, v: Int) {
        ctx.applicationContext.getSharedPreferences(PREFS, 0).edit().putInt(KEY, v).apply()
        apply(v)
    }

    private fun apply(v: Int) {
        lang = v
        val sys = Locale.getDefault().language
        spanish = when (v) {
            3 -> true
            1, 2 -> false
            else -> sys == "es"
        }
        english = when (v) {
            2 -> true
            1, 3 -> false
            else -> sys != "zh" && sys != "es"
        }
    }

    fun tr(zh: String, vararg a: Any?): String {
        var s = when {
            spanish -> es[zh]?.takeIf { it.isNotEmpty() } ?: en[zh]?.takeIf { it.isNotEmpty() } ?: zh
            english -> en[zh]?.takeIf { it.isNotEmpty() } ?: zh
            else -> zh
        }
        if (a.isNotEmpty()) for (i in a.indices) s = s.replace("{$i}", a[i].toString())
        return s
    }
}

/** 界面文字：中文模板 → 当前语言。占位符 {0}{1}… 依次替换为参数。 */
fun tr(zh: String, vararg a: Any?): String = I18n.tr(zh, *a)
