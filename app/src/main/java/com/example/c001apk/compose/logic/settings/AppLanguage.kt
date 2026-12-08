package com.example.c001apk.compose.logic.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.os.LocaleList
import androidx.annotation.StringRes
import com.example.c001apk.compose.c001Application
import java.util.Locale

// 空标签跟随系统，其余按 BCP 47 标签覆盖。
object AppLanguage {
    const val SYSTEM = ""
    const val CHINESE = "zh-Hans"
    const val CHINESE_TRADITIONAL = "zh-Hant"
    const val ENGLISH = "en"
    const val JAPANESE = "ja"
    const val KOREAN = "ko"

    private const val PREFS = "app_language"
    private const val KEY = "tag"

    @Volatile
    private var cachedTag: String? = null

    @Volatile
    private var cachedAppWrapped: Pair<String, Context>? = null

    fun current(context: Context): String {
        cachedTag?.let { return it }
        val tag = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, SYSTEM).orEmpty()
        val resolved = if (tag == "zh") CHINESE else tag
        cachedTag = resolved
        return resolved
    }

    fun set(context: Context, tag: String) {
        val resolved = if (tag == "zh") CHINESE else tag
        cachedTag = resolved
        cachedAppWrapped = null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).apply()
    }

    fun wrap(base: Context, tag: String = current(base)): Context {
        if (tag.isEmpty()) return base
        if (base === c001Application) {
            cachedAppWrapped?.let { (cached, ctx) ->
                if (cached == tag) return ctx
            }
        }
        val locale = Locale.forLanguageTag(tag)
        val configuration = Configuration(base.resources.configuration)
        configuration.setLocale(locale)
        configuration.setLocales(LocaleList(locale))
        val wrapped = base.createConfigurationContext(configuration)
        if (base === c001Application) {
            cachedAppWrapped = tag to wrapped
        }
        return wrapped
    }

    fun getString(@StringRes resId: Int, vararg formatArgs: Any): String =
        wrap(c001Application).getString(resId, *formatArgs)

    fun Context.findActivity(): Activity? =
        generateSequence(this) { (it as? ContextWrapper)?.baseContext }
            .firstOrNull { it is Activity } as? Activity
}
