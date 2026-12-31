package com.vis.expressivekeyboard.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vis.expressivekeyboard.R
import com.vis.expressivekeyboard.data.Prefs
import com.vis.expressivekeyboard.data.Tool
import com.vis.expressivekeyboard.data.Tr
import com.vis.expressivekeyboard.data.tr
import com.vis.expressivekeyboard.ui.Sym
import com.vis.expressivekeyboard.ui.toolIcon
import com.vis.expressivekeyboard.ui.toolName
import com.vis.expressivekeyboard.voice.VoiceApps
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
private fun RadioRow(title: String, subtitle: String? = null, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onSelect).padding(horizontal = 18.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        RadioButton(selected = selected, onClick = onSelect)
    }
}

@Composable
private fun Note(text: String) {
    Text(text, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(18.dp))
}

// --------------------------------------------------------------- app language

internal fun appLanguageName(): String =
    Prefs.appLanguage.value.let { if (it.isEmpty()) tr(R.string.language_system) else Tr.name(Locale.forLanguageTag(it)) }

@Composable
internal fun AppLanguagePage() {
    Group {
        item { Note(tr(R.string.language_note)) }
        item { RadioRow(tr(R.string.language_system), selected = Prefs.appLanguage.value.isEmpty()) { Tr.choose("") } }
        Tr.languages.forEach { l ->
            val tag = l.toLanguageTag()
            item { RadioRow(Tr.name(l), selected = Prefs.appLanguage.value == tag) { Tr.choose(tag) } }
        }
    }
}

// --------------------------------------------------------------- toolbar

@Composable
internal fun ToolbarPage() {
    val shown = Tool.shown()
    fun move(from: Int, to: Int) = Tool.show(shown.toMutableList().apply { add(to, removeAt(from)) })
    Group {
        item { Note(tr(R.string.toolbar_note)) }
        (shown + Tool.entries.filter { it !in shown }).forEach { tool ->
            item {
                val i = shown.indexOf(tool)
                Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(toolIcon(tool), null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(14.dp))
                    Text(toolName(tool), fontSize = 16.sp, modifier = Modifier.weight(1f))
                    if (i >= 0) {
                        IconButton(onClick = { move(i, i - 1) }, enabled = i > 0) {
                            Icon(Sym.ArrowDown, tr(R.string.move_up), Modifier.rotate(180f))
                        }
                        IconButton(onClick = { move(i, i + 1) }, enabled = i < shown.lastIndex) {
                            Icon(Sym.ArrowDown, tr(R.string.move_down))
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    Switch(checked = i >= 0, onCheckedChange = { on -> Tool.show(if (on) shown + tool else shown - tool) })
                }
            }
        }
    }
    if (Prefs.toolbar.value != Tool.DEFAULT) TextButton(onClick = { Prefs.toolbar.value = Tool.DEFAULT }) { Text(tr(R.string.restore_default)) }
}

// --------------------------------------------------------------- voice typing app

@Composable
internal fun VoiceSourceGroup() {
    val ctx = LocalContext.current
    var apps by remember { mutableStateOf(VoiceApps.list(ctx)) }
    LaunchedEffect(Unit) {
        // apps get turned on in the phone's settings while this page is open
        while (true) {
            val now = VoiceApps.list(ctx)
            if (now.map { it.id } != apps.map { it.id }) apps = now
            // the picked app was uninstalled or turned off: back to the built-in one
            if (now.none { it.id == Prefs.voiceApp.value }) Prefs.voiceApp.value = ""
            delay(1000)
        }
    }
    SectionTitle(tr(R.string.voice_source))
    Group {
        item { RadioRow(tr(R.string.voice_builtin), tr(R.string.voice_builtin_sub), Prefs.voiceApp.value.isEmpty()) { Prefs.voiceApp.value = "" } }
        apps.forEach { a ->
            item { RadioRow(a.name, tr(R.string.voice_external_sub), Prefs.voiceApp.value == a.id) { Prefs.voiceApp.value = a.id } }
        }
        if (apps.isEmpty()) item {
            Column(Modifier.fillMaxWidth()) {
                Note(tr(R.string.voice_external_none))
                TextButton(
                    onClick = { ctx.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                ) { Text(tr(R.string.keyboard_settings)) }
            }
        }
    }
}
