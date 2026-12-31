package com.vis.expressivekeyboard.settings

import com.vis.expressivekeyboard.data.Tr
import com.vis.expressivekeyboard.data.tr
import com.vis.expressivekeyboard.R
import com.vis.expressivekeyboard.ui.Sym
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.togetherWith
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vis.expressivekeyboard.ai.AiEngine
import com.vis.expressivekeyboard.ai.AiState
import com.vis.expressivekeyboard.ai.AiTask
import com.vis.expressivekeyboard.ai.ModelCatalog
import com.vis.expressivekeyboard.data.Pref
import com.vis.expressivekeyboard.data.Prefs
import com.vis.expressivekeyboard.engine.UserDictionary
import com.vis.expressivekeyboard.keyboard.Layouts
import com.vis.expressivekeyboard.ui.KeyboardTheme
import com.vis.expressivekeyboard.ui.Themes
import com.vis.expressivekeyboard.ui.buildScheme
import com.vis.expressivekeyboard.ui.isDarkMode
import com.vis.expressivekeyboard.ui.keyColors
import com.vis.expressivekeyboard.update.UpdateState
import com.vis.expressivekeyboard.update.Updater
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

class SettingsActivity : ComponentActivity() {
    val tab = androidx.compose.runtime.mutableIntStateOf(0)
    val askMic = androidx.compose.runtime.mutableStateOf(false)
    val askPhotos = androidx.compose.runtime.mutableStateOf(false)
    val page = androidx.compose.runtime.mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handle(intent)
        setContent { KeyboardTheme { SettingsScreen(this) } }
        if (Prefs.autoUpdate.value && Updater.state.value == UpdateState.IDLE) Updater.check()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(i: Intent?) {
        i ?: return
        if (i.hasExtra("tab")) {
            tab.intValue = i.getIntExtra("tab", 0)
            page.value = if (tab.intValue == 3) "voice" else null
        }
        if (i.getBooleanExtra("request_mic", false)) { askMic.value = true; tab.intValue = 3; page.value = "voice" }
        if (i.getBooleanExtra("request_photos", false)) { askPhotos.value = true; page.value = "clipboard" }
        i.getStringExtra("page")?.let { tab.intValue = 0; page.value = it }
    }

    override fun onResume() {
        super.onResume()
        AiEngine.refreshState()
        com.vis.expressivekeyboard.voice.VoiceEngine.refreshState()
    }
}

private fun imeEnabled(ctx: Context): Boolean =
    ctx.getSystemService(InputMethodManager::class.java).enabledInputMethodList.any { it.packageName == ctx.packageName }

private fun imeSelected(ctx: Context): Boolean =
    Settings.Secure.getString(ctx.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)?.startsWith(ctx.packageName + "/") == true

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(activity: SettingsActivity) {
    val cs = MaterialTheme.colorScheme
    var tab by activity.tab
    var page by activity.page
    var trySheet by remember { mutableStateOf(false) }
    val micLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        com.vis.expressivekeyboard.voice.VoiceEngine.refreshState()
    }
    val photosLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(activity.askPhotos.value) {
        if (activity.askPhotos.value) { activity.askPhotos.value = false; photosLauncher.launch(com.vis.expressivekeyboard.data.RecentImages.permission()) }
    }
    LaunchedEffect(activity.askMic.value) {
        if (activity.askMic.value) { activity.askMic.value = false; micLauncher.launch(android.Manifest.permission.RECORD_AUDIO) }
    }
    val pages = settingsPages(onRequestMic = { micLauncher.launch(android.Manifest.permission.RECORD_AUDIO) })
    val current = pages.firstOrNull { it.id == page }
    androidx.activity.compose.BackHandler(enabled = page != null) { page = null }
    val titles = listOf("Expressive Keyboard", tr(R.string.nav_style), tr(R.string.nav_typing), tr(R.string.nav_ai_voice))
    Box(Modifier.fillMaxSize()) {
        androidx.compose.animation.AnimatedContent(
            targetState = page to tab,
            transitionSpec = {
                val deeper = targetState.first != null && initialState.first == null
                val back = targetState.first == null && initialState.first != null
                val dir = when {
                    deeper -> 1
                    back -> -1
                    else -> if (targetState.second > initialState.second) 1 else -1
                }
                (androidx.compose.animation.slideInHorizontally { it / 5 * dir } + androidx.compose.animation.fadeIn()) togetherWith
                    (androidx.compose.animation.slideOutHorizontally { -it / 5 * dir } + androidx.compose.animation.fadeOut())
            },
            label = "nav",
        ) { (pg, t) ->
            val def = pages.firstOrNull { it.id == pg }
            val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
            Scaffold(
                modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
                containerColor = cs.surfaceContainer,
                topBar = {
                    LargeFlexibleTopAppBar(
                        title = { Text(def?.title ?: titles[t]) },
                        subtitle = { Text(if (def != null) def.summary() else if (t == 0) tr(R.string.app_tagline) else "Expressive Keyboard") },
                        navigationIcon = {
                            if (def != null) IconButton(onClick = { page = null }) { Icon(Sym.ArrowBack, tr(R.string.back)) }
                        },
                        scrollBehavior = scroll,
                        colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.surfaceContainer, scrolledContainerColor = cs.surfaceContainerHigh),
                    )
                },
            ) { pad ->
                if (def != null) {
                    Column(
                        Modifier.fillMaxSize().verticalScroll(androidx.compose.foundation.rememberScrollState())
                            .padding(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding(), bottom = pad.calculateBottomPadding() + 110.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) { def.content() }
                } else {
                    LazyColumn(
                        Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = pad.calculateTopPadding() + 4.dp, bottom = pad.calculateBottomPadding() + 128.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        when (t) {
                            0 -> {
                                if (Updater.state.value in listOf(UpdateState.AVAILABLE, UpdateState.DOWNLOADING, UpdateState.INSTALLING)) {
                                    item { UpdateCard() }
                                    item { Spacer(Modifier.height(12.dp)) }
                                }
                                item { SetupCard() }
                                item { Spacer(Modifier.height(12.dp)) }
                                item { QuickTiles { page = it } }
                                item { Spacer(Modifier.height(12.dp)) }
                                item { MenuGroup(pages.filter { it.id in listOf("language", "about") }) { page = it } }
                            }
                            1 -> item { MenuGroup(pages.filter { it.id in listOf("colors", "keys", "layout", "toolbar") }) { page = it } }
                            2 -> item { MenuGroup(pages.filter { it.id in listOf("languages", "correction", "gestures", "feedback", "clipboard") }) { page = it } }
                            else -> item { MenuGroup(pages.filter { it.id in listOf("voice", "ai") }) { page = it } }
                        }
                    }
                }
            }
        }
        // the "try typing" button stays on every page; the tab pill only on the main tabs
        PillNavBar(
            selected = tab, onSelect = { tab = it }, onFab = { trySheet = true },
            showNav = current == null, modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
    if (trySheet) TrySheet { trySheet = false }
}

@Composable
internal fun SectionTitle(t: String) {
    Text(
        t, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
        modifier = Modifier.padding(start = 12.dp, top = 22.dp, bottom = 8.dp),
    )
}

// --------------------------------------------------------------- grouped list containers (Android 16 style)

/** Inline on purpose: the rows are collected first, so a change that adds or removes one has to rebuild them all. */
@Composable
internal inline fun Group(content: @Composable GroupScope.() -> Unit) {
    val items = mutableListOf<@Composable (Int, Int) -> Unit>()
    GroupScope(items).content()
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        items.forEachIndexed { i, c -> c(i, items.size) }
    }
}

class GroupScope(val items: MutableList<@Composable (Int, Int) -> Unit>) {
    fun item(c: @Composable () -> Unit) { items += { i, n -> GroupCell(i, n) { c() } } }
}

@Composable
internal fun GroupCell(i: Int, n: Int, content: @Composable () -> Unit) {
    val big = 24.dp; val small = 6.dp
    val shape = RoundedCornerShape(
        topStart = if (i == 0) big else small, topEnd = if (i == 0) big else small,
        bottomStart = if (i == n - 1) big else small, bottomEnd = if (i == n - 1) big else small,
    )
    Surface(shape = shape, color = MaterialTheme.colorScheme.surfaceContainerLowest.let {
        if (isDarkMode()) MaterialTheme.colorScheme.surfaceContainerHigh else it
    }, modifier = Modifier.fillMaxWidth()) { content() }
}

@Composable
internal fun SwitchRow(title: String, subtitle: String? = null, pref: Pref<Boolean>, enabled: Boolean = true) {
    Row(
        Modifier.fillMaxWidth().clickable(enabled = enabled) { pref.value = !pref.value }.padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.4f))
            if (subtitle != null) Text(subtitle, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled) 1f else 0.4f))
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = pref.value, onCheckedChange = { pref.value = it }, enabled = enabled, thumbContent = if (pref.value) {
            { Icon(Sym.Check, null, Modifier.size(16.dp)) }
        } else null)
    }
}

@Composable
internal fun SliderRow(title: String, value: Float, range: ClosedFloatingPointRange<Float>, label: String, steps: Int = 0, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row {
            Text(title, fontSize = 16.sp, modifier = Modifier.weight(1f))
            Text(label, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range, steps = steps)
    }
}

@Composable
internal fun ChoiceRow(title: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Text(title, fontSize = 16.sp)
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)) {
            options.forEachIndexed { i, o ->
                ToggleButton(
                    checked = selected == i,
                    onCheckedChange = { onSelect(i) },
                    modifier = Modifier.weight(1f),
                    shapes = when (i) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                ) { Text(o, fontSize = 13.sp, maxLines = 1) }
            }
        }
    }
}

// --------------------------------------------------------------- setup

@Composable
internal fun SetupCard() {
    val ctx = LocalContext.current
    var enabled by remember { mutableStateOf(imeEnabled(ctx)) }
    var selected by remember { mutableStateOf(imeSelected(ctx)) }
    LaunchedEffect(Unit) {
        while (true) { enabled = imeEnabled(ctx); selected = imeSelected(ctx); delay(700) }
    }
    val cs = MaterialTheme.colorScheme
    val done = enabled && selected
    val rot by animateFloatAsState(if (done) 360f else 0f, MaterialTheme.motionScheme.slowSpatialSpec(), label = "rot")
    Surface(shape = RoundedCornerShape(32.dp), color = if (done) cs.primaryContainer else cs.tertiaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).rotate(rot).clip(MaterialShapes.Cookie9Sided.toShape()).background(if (done) cs.primary else cs.tertiary), contentAlignment = Alignment.Center) {
                    Icon(if (done) Sym.Check else Sym.Keyboard, null, tint = if (done) cs.onPrimary else cs.onTertiary, modifier = Modifier.rotate(-rot))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(if (done) tr(R.string.setup_done) else tr(R.string.setup_todo), fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (done) tr(R.string.setup_done_sub) else tr(R.string.setup_todo_sub),
                        fontSize = 14.sp, color = (if (done) cs.onPrimaryContainer else cs.onTertiaryContainer).copy(alpha = 0.8f),
                    )
                }
            }
            if (!done) {
                Spacer(Modifier.height(16.dp))
                StepButton(1, tr(R.string.setup_enable), enabled) { ctx.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                Spacer(Modifier.height(8.dp))
                StepButton(2, tr(R.string.setup_switch), selected, enabledButton = enabled) {
                    ctx.getSystemService(InputMethodManager::class.java).showInputMethodPicker()
                }
            }
        }
    }
}

@Composable
private fun StepButton(n: Int, label: String, done: Boolean, enabledButton: Boolean = true, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    if (done) {
        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Sym.CheckCircle, null, tint = cs.primary)
            Spacer(Modifier.width(10.dp))
            Text(label, color = cs.onTertiaryContainer)
        }
    } else {
        Button(onClick = onClick, enabled = enabledButton, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            Text("$n.  $label", fontSize = 15.sp)
        }
    }
}

@Composable
private fun TryItField() {
    var text by remember { mutableStateOf("") }
    OutlinedTextField(
        value = text, onValueChange = { text = it },
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        label = { Text("Try it here") },
        shape = RoundedCornerShape(20.dp),
        minLines = 2,
    )
}

// --------------------------------------------------------------- theme

@Composable
internal fun ThemeGallery() {
    val ctx = LocalContext.current
    val dark = isDarkMode()
    val oled = Prefs.oled.value
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
        items(Themes.all, key = { it.id }) { spec ->
            if (spec.seed == null && android.os.Build.VERSION.SDK_INT < 31) return@items
            val scheme = remember(spec.id, dark, oled, Prefs.customSeed.value, Prefs.customStyle.value) { buildScheme(ctx, spec.id, dark, oled) }
            val kc = remember(scheme, dark, oled) { keyColors(scheme, dark, oled, true) }
            val selected = Prefs.theme.value == spec.id
            val corner by animateDpAsState(if (selected) 34.dp else 18.dp, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "tc")
            val border by animateColorAsState(if (selected) scheme.primary else Color.Transparent, label = "tb")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(width = 112.dp, height = 96.dp).clip(RoundedCornerShape(corner))
                        .border(3.dp, border, RoundedCornerShape(corner))
                        .background(kc.background)
                        .clickable { Prefs.theme.value = spec.id }
                        .padding(9.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(3) { r ->
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                val n = if (r == 2) 4 else 6
                                repeat(n) { c ->
                                    val isFunc = r == 2 && (c == 0)
                                    val isAccent = r == 2 && c == n - 1
                                    Box(
                                        Modifier.size(width = if (r == 2 && (c == 1 || c == 2)) 22.dp else 12.dp, height = 18.dp)
                                            .clip(RoundedCornerShape(if (isAccent) 9.dp else 4.dp))
                                            .background(if (isAccent) kc.accent else if (isFunc) kc.func else kc.key),
                                    )
                                }
                            }
                        }
                    }
                    if (selected) Box(
                        Modifier.align(Alignment.TopEnd).size(22.dp).clip(CircleShape).background(scheme.primary),
                        contentAlignment = Alignment.Center,
                    ) { Icon(Sym.Check, null, tint = scheme.onPrimary, modifier = Modifier.size(14.dp)) }
                }
                Text(Tr.named("theme_${spec.id}", spec.name), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp), fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            }
        }
    }
    Spacer(Modifier.height(10.dp))
}

private val SWATCHES = listOf(
    0xFF6750A4, 0xFF3D5AFE, 0xFF0061A4, 0xFF00838F, 0xFF00897B, 0xFF2E7D32, 0xFF7CB342, 0xFFC0CA33,
    0xFFFFB300, 0xFFFF6E40, 0xFFD32F2F, 0xFFC2185B, 0xFFE040FB, 0xFF8D6E63, 0xFF607D8B, 0xFF212121,
    0xFF4FC3F7, 0xFF1DE9B6, 0xFF76FF03, 0xFFFFEA00, 0xFFFF5A36, 0xFFFF4081, 0xFF7C4DFF, 0xFF283593,
    0xFF880E4F, 0xFF4E342E, 0xFF827717, 0xFF006064, 0xFFFFAB91, 0xFFB39DDB, 0xFFA5D6A7, 0xFF9E9E9E,
).map { it.toInt() }

// --------------------------------------------------------------- sub-pages

@Composable
internal fun ColorsPage() {
    val cs = MaterialTheme.colorScheme
    SectionTitle(tr(R.string.theme))
    ThemeGallery()
    Group {
        item { ChoiceRow(tr(R.string.dark_mode), listOf(tr(R.string.system), tr(R.string.light), tr(R.string.dark)), Prefs.darkMode.value) { Prefs.darkMode.value = it } }
        item { SwitchRow(tr(R.string.oled), tr(R.string.oled_sub), Prefs.oled) }
    }
    SectionTitle(tr(R.string.custom_color))
    Group {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SWATCHES.forEach { c ->
                        val sel = Prefs.theme.value == "custom" && Prefs.customSeed.value == c
                        val corner by animateDpAsState(if (sel) 12.dp else 20.dp, MaterialTheme.motionScheme.fastSpatialSpec(), label = "sw")
                        Box(
                            Modifier.size(40.dp).clip(RoundedCornerShape(corner)).background(Color(c))
                                .clickable { Prefs.customSeed.value = c; Prefs.theme.value = "custom" },
                            contentAlignment = Alignment.Center,
                        ) { if (sel) Icon(Sym.Check, null, tint = Color.White, modifier = Modifier.size(18.dp)) }
                    }
                }
                Spacer(Modifier.height(12.dp))
                val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(Prefs.customSeed.value, it) }
                Text(tr(R.string.hue), fontSize = 13.sp, color = cs.onSurfaceVariant)
                Slider(
                    value = hsv[0], valueRange = 0f..360f,
                    onValueChange = { h ->
                        Prefs.customSeed.value = android.graphics.Color.HSVToColor(floatArrayOf(h, Prefs.customSat.value.coerceAtLeast(0.05f), hsv[2].coerceAtLeast(0.55f)))
                        Prefs.theme.value = "custom"
                    },
                )
                Text(tr(R.string.saturation), fontSize = 13.sp, color = cs.onSurfaceVariant)
                Slider(
                    value = hsv[1], valueRange = 0.05f..1f,
                    onValueChange = { v ->
                        Prefs.customSat.value = v
                        Prefs.customSeed.value = android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], v, hsv[2].coerceAtLeast(0.55f)))
                        Prefs.theme.value = "custom"
                    },
                )
                Text(tr(R.string.brightness), fontSize = 13.sp, color = cs.onSurfaceVariant)
                Slider(
                    value = hsv[2], valueRange = 0.15f..1f,
                    onValueChange = { v ->
                        Prefs.customSeed.value = android.graphics.Color.HSVToColor(floatArrayOf(hsv[0], hsv[1], v))
                        Prefs.theme.value = "custom"
                    },
                )
                Text(tr(R.string.palette_style), fontSize = 13.sp, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.vis.expressivekeyboard.ui.CUSTOM_STYLES.forEach { st ->
                        ToggleButton(checked = Prefs.customStyle.value == st, onCheckedChange = { Prefs.customStyle.value = st; Prefs.theme.value = "custom" }) {
                            Text(Tr.named("palette_$st", st), fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
    BackgroundImageSection()
}

@Composable
internal fun BackgroundImageSection() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            if (!com.vis.expressivekeyboard.ui.BgImage.import(ctx, uri)) android.widget.Toast.makeText(ctx, tr(R.string.image_load_failed), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    val has = Prefs.bgImage.value != 0
    SectionTitle(tr(R.string.bg_image))
    Group {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { picker.launch(androidx.activity.result.PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                    Text(if (has) tr(R.string.change_image) else tr(R.string.choose_image))
                }
                if (has) OutlinedButton(onClick = { com.vis.expressivekeyboard.ui.BgImage.clear(ctx) }) { Text(tr(R.string.remove)) }
            }
        }
        if (has) {
            item { SliderRow(tr(R.string.blur), Prefs.bgBlur.value, 0f..1f, "${(Prefs.bgBlur.value * 100).toInt()}%") { Prefs.bgBlur.value = it } }
            item { SliderRow(tr(R.string.darken), Prefs.bgDim.value, 0f..0.9f, "${(Prefs.bgDim.value * 100).toInt()}%") { Prefs.bgDim.value = it } }
            item { SliderRow(tr(R.string.saturation), Prefs.bgSaturation.value, 0f..2f, "${(Prefs.bgSaturation.value * 100).toInt()}%") { Prefs.bgSaturation.value = it } }
            item { SliderRow(tr(R.string.key_opacity), Prefs.keyOpacity.value, 0f..1f, "${(Prefs.keyOpacity.value * 100).toInt()}%") { Prefs.keyOpacity.value = it } }
        }
    }
}

@Composable
internal fun KeysPage() {
    val cs = MaterialTheme.colorScheme
    SectionTitle(tr(R.string.enter_key))
    Group {
        item {
            LazyRow(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(com.vis.expressivekeyboard.ui.KeyShapes.enter, key = { it.first }) { (id, name) ->
                    val sel = Prefs.enterShape.value == id
                    val bg by animateColorAsState(if (sel) cs.secondaryContainer else Color.Transparent, label = "es")
                    Column(
                        Modifier.clip(RoundedCornerShape(18.dp)).background(bg).clickable { Prefs.enterShape.value = id }.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        val shape = com.vis.expressivekeyboard.ui.KeyShapes.enterShape(id)
                        Box(
                            Modifier.size(width = if (shape == null) 64.dp else 48.dp, height = 48.dp).clip(shape ?: RoundedCornerShape(50)).background(cs.primary),
                            contentAlignment = Alignment.Center,
                        ) { Icon(Sym.KeyboardReturn, null, tint = cs.onPrimary, modifier = Modifier.size(22.dp)) }
                        Text(Tr.named("shape_$id", name), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
    }
    SectionTitle(tr(R.string.shapes))
    Group {
        item {
            val opts = listOf("rounded", "square", "pill")
            ChoiceRow(tr(R.string.space_bar), listOf(tr(R.string.rounded), tr(R.string.square), tr(R.string.pill)), opts.indexOf(Prefs.spaceShape.value).coerceAtLeast(0)) { Prefs.spaceShape.value = opts[it] }
        }
        item {
            val opts = listOf("rounded", "pill", "square")
            ChoiceRow(tr(R.string.func_keys), listOf(tr(R.string.rounded), tr(R.string.pill), tr(R.string.square)), opts.indexOf(Prefs.funcShape.value).coerceAtLeast(0)) { Prefs.funcShape.value = opts[it] }
        }
        item { SliderRow(tr(R.string.roundness), Prefs.roundness.value, 0.2f..2.0f, "${(Prefs.roundness.value * 100).toInt()}%") { Prefs.roundness.value = it } }
        item {
            val sel = if (Prefs.keyBorders.value) 0 else if (Prefs.keyOutline.value) 1 else 2
            ChoiceRow(tr(R.string.key_style), listOf(tr(R.string.filled), tr(R.string.outlined), tr(R.string.none)), sel) {
                Prefs.keyBorders.value = it == 0
                Prefs.keyOutline.value = it == 1
            }
        }
        item {
            val sharp = Prefs.roundness.value < 0.35f
            ChoiceRow(tr(R.string.edges), listOf(tr(R.string.sharp), tr(R.string.rounded), tr(R.string.round)), if (sharp) 0 else if (Prefs.roundness.value < 1.4f) 1 else 2) {
                Prefs.roundness.value = listOf(0.2f, 0.65555555f, 2.0f)[it]
                Prefs.funcShape.value = listOf("square", "rounded", "pill")[it]
                Prefs.spaceShape.value = listOf("square", "rounded", "pill")[it]
            }
        }
    }
    SectionTitle(tr(R.string.labels))
    Group {
        item { SliderRow(tr(R.string.label_size), Prefs.labelSize.value, 0.8f..1.3f, "${(Prefs.labelSize.value * 100).toInt()}%") { Prefs.labelSize.value = it } }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Text(tr(R.string.font_style), fontSize = 16.sp)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    com.vis.expressivekeyboard.ui.KEY_FONTS.forEach { (id, name) ->
                        ToggleButton(checked = Prefs.keyFont.value == id, onCheckedChange = { Prefs.keyFont.value = id }) {
                            Text(
                                Tr.named("font_$id", name), fontSize = 14.sp,
                                fontFamily = com.vis.expressivekeyboard.ui.keyFontFamily(id),
                                fontWeight = com.vis.expressivekeyboard.ui.keyFontWeight(id, true),
                            )
                        }
                    }
                }
            }
        }
        if (com.vis.expressivekeyboard.ui.isFlexFont(Prefs.keyFont.value)) item {
            ChoiceRow(tr(R.string.font_edges), listOf(tr(R.string.sharp), tr(R.string.rounded)), if (Prefs.fontRound.value) 1 else 0) { Prefs.fontRound.value = it == 1 }
        }
        item { SwitchRow(tr(R.string.bold_labels), pref = Prefs.boldLabels) }
        item { SwitchRow(tr(R.string.number_hints), pref = Prefs.showHints) }
        item { SwitchRow(tr(R.string.key_popup), pref = Prefs.keyPopup) }
    }
}

@Composable
internal fun LetterLayoutPicker() {
    FlowRow(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Layouts.LETTER_LAYOUTS.forEach { (id, name) ->
            ToggleButton(checked = Prefs.layout.value == id, onCheckedChange = { Prefs.layout.value = id }) { Text(name) }
        }
    }
}

@Composable
internal fun LayoutPage() {
    SectionTitle(tr(R.string.layout))
    Group {
        item {
            LetterLayoutPicker()
        }
        item { SwitchRow(tr(R.string.number_row), tr(R.string.number_row_sub), Prefs.numberRow) }
        item { SwitchRow(tr(R.string.emoji_key), tr(R.string.emoji_key_sub), Prefs.showEmojiKey) }
    }
    SectionTitle(tr(R.string.size_position))
    Group {
        item { SliderRow(tr(R.string.kb_height), Prefs.keyHeight.value, 0.8f..1.35f, "${(Prefs.keyHeight.value * 100).toInt()}%") { Prefs.keyHeight.value = it } }
        item { SliderRow(tr(R.string.space_below), Prefs.bottomOffset.value, 0.3f..1.6f, "${(Prefs.bottomOffset.value * 100).toInt()}%") { Prefs.bottomOffset.value = it } }
        item { ChoiceRow(tr(R.string.one_handed_mode), listOf(tr(R.string.off), tr(R.string.left), tr(R.string.right)), Prefs.oneHanded.value.coerceIn(0, 2)) { Prefs.oneHanded.value = it } }
    }
}

@Composable
internal fun GesturesPage() {
    Group {
        item { SwitchRow(tr(R.string.glide), tr(R.string.glide_sub), Prefs.swipeTyping) }
        item { SwitchRow(tr(R.string.glide_trail), pref = Prefs.swipeTrail, enabled = Prefs.swipeTyping.value) }
        item { SwitchRow(tr(R.string.space_cursor), tr(R.string.space_cursor_sub), Prefs.spaceCursor) }
        item { SwitchRow(tr(R.string.swipe_delete), tr(R.string.swipe_delete_sub), Prefs.deleteSwipe) }
        item { SliderRow(tr(R.string.long_press_delay), Prefs.longPressDelay.value.toFloat(), 150f..700f, "${Prefs.longPressDelay.value} ms") { Prefs.longPressDelay.value = it.toInt() } }
    }
}

@Composable
internal fun CorrectionPage() {
    var learned by remember { mutableStateOf(UserDictionary.learnedCount()) }
    SectionTitle(tr(R.string.suggestions))
    Group {
        item { SwitchRow(tr(R.string.strip), pref = Prefs.suggestions) }
        item { SwitchRow(tr(R.string.autocorrect), tr(R.string.autocorrect_sub), Prefs.autocorrect) }
        item { SwitchRow(tr(R.string.space_after_pick), pref = Prefs.autoSpace) }
        item { SwitchRow(tr(R.string.block_offensive), pref = Prefs.blockOffensive) }
    }
    SectionTitle(tr(R.string.writing))
    Group {
        item { SwitchRow(tr(R.string.auto_cap), pref = Prefs.autoCap) }
        item { SwitchRow(tr(R.string.double_space), tr(R.string.double_space_sub), Prefs.doubleSpacePeriod) }
        item { SwitchRow(tr(R.string.smart_punct), tr(R.string.smart_punct_sub), Prefs.smartPunct) }
    }
    SectionTitle(tr(R.string.personal_dict))
    Group {
        item { SwitchRow(tr(R.string.learn_words), tr(R.string.learn_words_sub), Prefs.learnWords) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr(R.string.learned_words), fontSize = 16.sp)
                    Text(tr(R.string.learned_count, learned), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { UserDictionary.clear(); learned = 0 }) { Text(tr(R.string.clear)) }
            }
        }
    }
}

@Composable
internal fun FeedbackPage() {
    Group {
        item { SwitchRow(tr(R.string.vibrate_key), pref = Prefs.haptics) }
        item {
            SliderRow(tr(R.string.vibration_strength), Prefs.hapticStrength.value, 0f..1f, "${(Prefs.hapticStrength.value * 100).toInt()}%") { Prefs.hapticStrength.value = it }
        }
        item { SwitchRow(tr(R.string.sound_key), pref = Prefs.sound) }
        item { SliderRow(tr(R.string.sound_volume), Prefs.soundVolume.value, 0f..1f, "${(Prefs.soundVolume.value * 100).toInt()}%") { Prefs.soundVolume.value = it } }
    }
}

@Composable
internal fun ClipboardPage() {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var granted by remember { mutableStateOf(com.vis.expressivekeyboard.data.RecentImages.hasPermission(ctx)) }
    Group {
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr(R.string.recent_photos), fontSize = 16.sp)
                    Text(if (granted) tr(R.string.recent_photos_on) else tr(R.string.recent_photos_off), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (!granted) FilledTonalButton(onClick = { launcher.launch(com.vis.expressivekeyboard.data.RecentImages.permission()); granted = true }) { Text(tr(R.string.allow)) }
            }
        }
        item { SwitchRow(tr(R.string.clip_history), tr(R.string.clip_history_sub), Prefs.clipboardHistory) }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr(R.string.saved_items), fontSize = 16.sp)
                    Text(tr(R.string.saved_items_count, com.vis.expressivekeyboard.data.ClipboardStore.items.size), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { com.vis.expressivekeyboard.data.ClipboardStore.clearUnpinned() }) { Text(tr(R.string.clear)) }
            }
        }
    }
}

// --------------------------------------------------------------- AI

internal fun fmtSize(b: Long): String = if (b > 1_000_000_000) tr(R.string.size_gb, b / 1e9) else tr(R.string.size_mb, b / 1_000_000)

@Composable
internal fun AdaptiveKeysGroup() {
    val cs = MaterialTheme.colorScheme
    val ak = com.vis.expressivekeyboard.data.AdaptiveKeys
    ak.version.intValue
    val on = Prefs.adaptiveKeys.value
    val learned = ak.learnedKeys()
    val fixes = ak.corrections()
    SectionTitle(tr(R.string.experimental))
    Group {
        item {
            SwitchRow(
                tr(R.string.adaptive),
                tr(R.string.adaptive_sub),
                Prefs.adaptiveKeys,
            )
        }
        if (on || learned > 0) item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (learned == 0) tr(R.string.nothing_learned) else tr(R.string.fixes_learned, fixes, learned),
                    fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f),
                )
                if (learned > 0) TextButton(onClick = { ak.reset() }) { Text(tr(R.string.reset)) }
            }
        }
    }
}

@Composable
internal fun AiGroup() {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val state = AiEngine.state.value
    var installed by remember { mutableStateOf(AiEngine.installedModels()) }
    LaunchedEffect(state, Prefs.modelPath.value) { installed = AiEngine.installedModels() }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) AiEngine.importModel(uri)
    }
    if (!AiEngine.supported) {
        Group {
            item {
                Column(Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(tr(R.string.ai_unsupported), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        tr(R.string.ai_unsupported_sub),
                        fontSize = 13.sp, color = cs.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }
    Group {
        item {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(44.dp).clip(MaterialShapes.Sunny.toShape()).background(cs.primary), contentAlignment = Alignment.Center) {
                        Icon(Sym.AutoAwesome, null, tint = cs.onPrimary)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(AiEngine.modelDisplayName(), fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            when (state) {
                                AiState.NO_MODEL -> tr(R.string.ai_no_model)
                                AiState.DOWNLOADING -> tr(R.string.downloading_pct, (AiEngine.progress.floatValue * 100).toInt())
                                AiState.IMPORTING -> tr(R.string.importing_pct, (AiEngine.progress.floatValue * 100).toInt())
                                AiState.LOADING -> tr(R.string.loading_memory)
                                AiState.READY -> tr(R.string.ai_ready)
                                AiState.IDLE -> tr(R.string.ai_idle)
                                AiState.ERROR -> AiEngine.message.value
                            },
                            fontSize = 13.sp, color = cs.onSurfaceVariant,
                        )
                    }
                    if (state == AiState.LOADING) LoadingIndicator(Modifier.size(36.dp))
                }
                if (state == AiState.DOWNLOADING || state == AiState.IMPORTING) {
                    Spacer(Modifier.height(14.dp))
                    LinearWavyProgressIndicator(progress = { AiEngine.progress.floatValue }, modifier = Modifier.fillMaxWidth())
                    if (state == AiState.DOWNLOADING) TextButton(onClick = { AiEngine.cancelDownload() }) { Text(tr(R.string.cancel_download)) }
                }
            }
        }
        ModelCatalog.models.forEach { m ->
            item {
                val file = File(AiEngine.modelsDir(), m.fileName)
                val isInstalled = installed.any { it.name == m.fileName }
                val active = Prefs.modelPath.value == file.absolutePath
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(m.name, fontSize = 16.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                            if (active) {
                                Spacer(Modifier.width(6.dp))
                                Icon(Sym.CheckCircle, null, tint = cs.primary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Text("${m.description} · ${fmtSize(m.sizeBytes)}", fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    when {
                        isInstalled && !active -> FilledTonalButton(onClick = { AiEngine.selectModel(file) }) { Text(tr(R.string.use)) }
                        isInstalled -> IconButton(onClick = { AiEngine.deleteModel(file) }) { Icon(Sym.Delete, tr(R.string.delete)) }
                        else -> FilledTonalButton(onClick = { AiEngine.startDownload(m) }, enabled = state != AiState.DOWNLOADING) {
                            Icon(Sym.Download, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr(R.string.get))
                        }
                    }
                }
            }
        }
        installed.filter { f -> ModelCatalog.models.none { it.fileName == f.name } }.forEach { f ->
            item {
                val active = Prefs.modelPath.value == f.absolutePath
                Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(f.name, fontSize = 15.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
                        Text(tr(R.string.imported_size, fmtSize(f.length())), fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    if (!active) FilledTonalButton(onClick = { AiEngine.selectModel(f) }) { Text(tr(R.string.use)) }
                    IconButton(onClick = { AiEngine.deleteModel(f) }) { Icon(Sym.Delete, tr(R.string.delete)) }
                }
            }
        }
        item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr(R.string.import_model), fontSize = 16.sp)
                    Text(tr(R.string.import_model_sub), fontSize = 13.sp, color = cs.onSurfaceVariant)
                }
                OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                    Icon(Sym.FileOpen, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text(tr(R.string.import_btn))
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    Group {
        item { SwitchRow(tr(R.string.ai_features), tr(R.string.ai_features_sub), Prefs.aiEnabled) }
        item {
            SwitchRow(
                tr(R.string.sentence_fix),
                tr(R.string.sentence_fix_sub),
                Prefs.aiSentenceFix, enabled = Prefs.aiEnabled.value,
            )
        }
        item {
            SwitchRow(
                tr(R.string.sentence_auto),
                tr(R.string.sentence_auto_sub),
                Prefs.aiAutoApply, enabled = Prefs.aiEnabled.value && Prefs.aiSentenceFix.value,
            )
        }
        item {
            SwitchRow(
                tr(R.string.ai_predict),
                tr(R.string.ai_predict_sub),
                Prefs.aiPredictions, enabled = Prefs.aiEnabled.value,
            )
        }
        item { ChoiceRow(tr(R.string.run_on), listOf("CPU", "GPU"), if (Prefs.aiBackend.value == "gpu") 1 else 0) { Prefs.aiBackend.value = if (it == 1) "gpu" else "cpu"; AiEngine.reset() } }
        item {
            var open by remember { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { open = !open }) {
                        Text(tr(R.string.diagnostics), fontSize = 16.sp)
                        Text(if (open) tr(R.string.tap_hide) else tr(R.string.tap_show_log), fontSize = 13.sp, color = cs.onSurfaceVariant)
                    }
                    TextButton(onClick = { AiEngine.reset() }) { Text(tr(R.string.reset_ai)) }
                }
                if (open) {
                    val clip = LocalContext.current.getSystemService(android.content.ClipboardManager::class.java)
                    val text = AiEngine.diag.joinToString("\n").ifEmpty { tr(R.string.no_ai_activity) }
                    Text(text, fontSize = 11.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                    TextButton(onClick = { clip.setPrimaryClip(android.content.ClipData.newPlainText("AI log", text)) }) { Text(tr(R.string.copy_log)) }
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    AiTestCard()
    @Suppress("UNUSED_EXPRESSION") ctx
}

private object AiTestState {
    val output = mutableStateOf<String?>(null)
    val busy = mutableStateOf(false)
    val ms = mutableStateOf(0L)
}

@Composable
private fun AiTestCard() {
    val cs = MaterialTheme.colorScheme
    var input by remember { mutableStateOf("me and him goes to the libary yesterday becuase we was need some book") }
    val samples = listOf(
        "me and him goes to the libary yesterday becuase we was need some book",
        "ieri sono andato al mare con i mio amici e abbiamo mangiato un gelato buonisimo",
        "mañana voy a ir a la playa con mis amigo si no llueve",
    )
    var output by AiTestState.output
    var busy by AiTestState.busy
    var ms by AiTestState.ms
    Surface(shape = RoundedCornerShape(24.dp), color = cs.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp)) {
            Text(tr(R.string.ai_test), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = cs.onSecondaryContainer)
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                listOf("EN", "IT", "ES").forEachIndexed { i, l -> TextButton(onClick = { input = samples[i] }) { Text(l) } }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(enabled = !busy && AiEngine.hasModel(), onClick = {
                    busy = true; output = null
                    AiEngine.workScope.launch {
                        val t0 = System.currentTimeMillis()
                        output = AiEngine.process(input, AiTask.FIX)
                            ?: (AiEngine.message.value.ifEmpty { tr(R.string.no_result) } + "\nModel said: " + AiEngine.lastRaw.value.ifEmpty { "(nothing)" })
                        ms = System.currentTimeMillis() - t0
                        busy = false
                    }
                }) { Text(tr(R.string.fix_it)) }
                Spacer(Modifier.width(12.dp))
                if (busy) LoadingIndicator(Modifier.size(36.dp))
                if (!AiEngine.hasModel()) Text(tr(R.string.install_model_first), fontSize = 13.sp, color = cs.onSecondaryContainer)
            }
            output?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, fontSize = 15.sp, color = cs.onSecondaryContainer)
                Text(tr(R.string.ai_test_ms, ms), fontSize = 12.sp, color = cs.onSecondaryContainer.copy(alpha = 0.7f))
            }
        }
    }
}

@Composable
internal fun AboutGroup() {
    UpdateGroup()
    SectionTitle(tr(R.string.about))
    Group {
        item {
            Column(Modifier.fillMaxWidth().padding(18.dp)) {
                Text("Expressive Keyboard ${com.vis.expressivekeyboard.BuildConfig.VERSION_NAME}", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("by Visiuun · github.com/visiuun/expressive-keyboard", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(8.dp))
                Text(
                    tr(R.string.about_text),
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Text(tr(R.string.license_text), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
