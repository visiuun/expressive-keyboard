package com.vis.expressivekeyboard.data

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.vis.expressivekeyboard.BuildConfig
import java.util.Locale

/**
 * The app's own text, in the language picked in settings or the phone's. Reading it is Compose snapshot
 * state, so the settings and the keyboard change at once, on every Android version.
 */
object Tr {
    /** Every language the app is translated into. Follows the values-xx folders. */
    val languages: List<Locale> = BuildConfig.LANGUAGES.split(',').map(Locale::forLanguageTag)

    private lateinit var app: Context
    internal var res by mutableStateOf<Resources?>(null)
        private set

    fun init(ctx: Context) {
        app = ctx.applicationContext
        refresh()
    }

    /** Call after the picked language or the phone's configuration changes. */
    fun refresh() {
        val tag = Prefs.appLanguage.value
        res = if (tag.isEmpty()) app.createConfigurationContext(Configuration(app.resources.configuration)).resources
        else app.createConfigurationContext(
            Configuration(app.resources.configuration).apply { setLocales(LocaleList(Locale.forLanguageTag(tag))) },
        ).resources
    }

    fun choose(tag: String) {
        Prefs.appLanguage.value = tag
        refresh()
    }

    /** "Français": a language in that language. */
    fun name(l: Locale): String = l.getDisplayName(l).replaceFirstChar { it.titlecase(l) }

    /** The name of a theme, shape, font or palette ("theme_ocean"), or [fallback] when there's no text for it. */
    @android.annotation.SuppressLint("DiscouragedApi")
    fun named(key: String, fallback: String): String {
        val r = res ?: return fallback
        val id = r.getIdentifier(key.lowercase(Locale.ROOT), "string", app.packageName)
        return if (id == 0) fallback else r.getString(id)
    }
}

fun tr(@StringRes id: Int, vararg args: Any): String {
    val r = Tr.res ?: return ""
    return if (args.isEmpty()) r.getString(id) else r.getString(id, *args)
}
