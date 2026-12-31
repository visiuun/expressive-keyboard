package com.vis.expressivekeyboard.voice

import android.content.Context
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.inputmethod.InputMethodInfo
import android.view.inputmethod.InputMethodManager
import android.view.inputmethod.InputMethodSubtype
import com.vis.expressivekeyboard.data.Prefs

/** Other voice typing apps on the phone (FUTO Voice Input, Google's...). Android runs them as keyboards with a "voice" mode. */
object VoiceApps {
    class App(val id: String, val name: String, val subtype: InputMethodSubtype)

    fun list(ctx: Context): List<App> =
        ctx.getSystemService(InputMethodManager::class.java).enabledInputMethodList
            .filter { it.packageName != ctx.packageName }
            .mapNotNull { info -> voiceSubtype(info)?.let { App(info.id, info.loadLabel(ctx.packageManager).toString(), it) } }

    /** The app picked in settings, or null when the built-in voice typing is used (or the app is gone). */
    fun picked(ctx: Context): App? =
        Prefs.voiceApp.value.takeIf { it.isNotEmpty() }?.let { id -> list(ctx).firstOrNull { it.id == id } }

    private fun voiceSubtype(info: InputMethodInfo): InputMethodSubtype? =
        (0 until info.subtypeCount).map { info.getSubtypeAt(it) }.firstOrNull { it.mode == "voice" }

    /** Hands typing over to [app]. It gives the keyboard back when it's done. */
    fun open(ime: InputMethodService, app: App) {
        if (Build.VERSION.SDK_INT >= 28) ime.switchInputMethod(app.id, app.subtype)
        else @Suppress("DEPRECATION") ime.switchInputMethod(app.id)
    }
}
