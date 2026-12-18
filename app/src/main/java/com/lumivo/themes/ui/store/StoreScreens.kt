@file:OptIn(ExperimentalMaterial3Api::class)

package com.lumivo.themes.ui.store

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumivo.themes.data.ApplyStatus
import com.lumivo.themes.data.HomeAppHelper
import com.lumivo.themes.data.OnlineCatalog
import com.lumivo.themes.data.RemoteTheme
import com.lumivo.themes.data.ThemeApplier
import com.lumivo.themes.data.ThemeStore
import com.lumivo.themes.launcher.AppEntry
import com.lumivo.themes.launcher.AppsRepository
import com.lumivo.themes.launcher.IconLook
import com.lumivo.themes.launcher.IconRenderer
import com.lumivo.themes.model.ClockStyle
import com.lumivo.themes.model.Customization
import com.lumivo.themes.model.FontChoice
import com.lumivo.themes.model.IconShape
import com.lumivo.themes.model.IconStyle
import com.lumivo.themes.model.ThemeSpec
import com.lumivo.themes.model.customized
import com.lumivo.themes.ui.PhonePreview
import com.lumivo.themes.ui.ThumbnailCache
import com.lumivo.themes.ui.fontFamilyFor
import com.lumivo.themes.ui.shapeFor
import com.lumivo.themes.ui.toColor
import com.lumivo.themes.wallpaper.BitmapUtil
import com.lumivo.themes.wallpaper.WallpaperTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Brand = Color(0xFFA78BFA)
private val BrandPink = Color(0xFFF472B6)

@Composable
fun StoreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Brand,
            onPrimary = Color(0xFF1A1033),
            secondary = BrandPink,
            background = Color(0xFF0F0D1A),
            onBackground = Color(0xFFF3F0FF),
            surface = Color(0xFF0F0D1A),
            onSurface = Color(0xFFF3F0FF),
            surfaceVariant = Color(0xFF221E36),
            onSurfaceVariant = Color(0xFFBDB6D9),
            surfaceContainer = Color(0xFF1A1729),
            surfaceContainerHigh = Color(0xFF221E36),
            secondaryContainer = Color(0xFF3A2F66),
            onSecondaryContainer = Color(0xFFF3F0FF),
        ),
        content = content,
    )
}

// ---------------- shared helpers ----------------

@Composable
private fun rememberIconBitmaps(apps: List<AppEntry>, look: IconLook, size: Dp): List<ImageBitmap> {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val state = produceState(initialValue = emptyList<ImageBitmap>(), apps, look, px) {
        value = withContext(Dispatchers.Default) { apps.map { IconRenderer.render(it, px, look).asImageBitmap() } }
    }
    return state.value
}

@Composable
private fun rememberThumbnail(spec: ThemeSpec): ImageBitmap? {
    val context = LocalContext.current
    val state = produceState<ImageBitmap?>(initialValue = null, spec.id, spec.wallpaper) {
        value = withContext(Dispatchers.Default) { ThumbnailCache.get(context, spec) }
    }
    return state.value
}

private object RemotePreviewCache {
    val map = HashMap<String, ImageBitmap>()
}

@Composable
private fun rememberRemotePreview(url: String): ImageBitmap? {
    val state = produceState(initialValue = RemotePreviewCache.map[url], url) {
        if (value == null) {
            value = runCatching {
                val bytes = OnlineCatalog.fetchBytes(url)
                withContext(Dispatchers.Default) { BitmapUtil.decodeBytes(bytes, 360, 780)?.asImageBitmap() }
            }.getOrNull()?.also { RemotePreviewCache.map[url] = it }
        }
    }
    return state.value
}

private fun toast(context: Context, msg: String) = Toast.makeText(context, msg, Toast.LENGTH_LONG).show()

// ---------------- app root ----------------

@Composable
fun StoreApp(resumeTick: StateFlow<Int>) {
    val context = LocalContext.current
    var openThemeId by rememberSaveable { mutableStateOf<String?>(null) }
    var sampleApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    LaunchedEffect(Unit) {
        sampleApps = withContext(Dispatchers.IO) {
            val all = AppsRepository.load(context)
            AppsRepository.defaultDock(context, all, 8)
        }
    }
    val tick by resumeTick.collectAsState()
    val isDefaultHome = remember(tick) { HomeAppHelper.isDefault(context) }

    val id = openThemeId
    if (id == null) {
        StoreHome(sampleApps, isDefaultHome, onOpen = { openThemeId = it })
    } else {
        BackHandler { openThemeId = null }
        ThemeDetail(id, sampleApps, isDefaultHome, onBack = { openThemeId = null })
    }
}

@Composable
private fun rememberSetHomeLauncher(): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (!HomeAppHelper.isDefault(context)) {
            runCatching { context.startActivity(HomeAppHelper.settingsIntent()) }
        }
    }
    return {
        runCatching { launcher.launch(HomeAppHelper.requestIntent(context)) }
            .onFailure { runCatching { context.startActivity(HomeAppHelper.settingsIntent()) } }
    }
}

// ---------------- home: Themes + Online tabs ----------------

@Composable
private fun StoreHome(sampleApps: List<AppEntry>, isDefaultHome: Boolean, onOpen: (String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val setHome = rememberSetHomeLauncher()
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Text("Lumivo", fontSize = 30.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
            Text("Themes for your whole phone", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        }
        if (!isDefaultHome) {
            Card(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Set Lumivo as your home app to get themed icons, clock and app drawer.",
                        modifier = Modifier.weight(1f),
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = setHome) { Text("Set now") }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        TabRow(selectedTabIndex = tab, containerColor = MaterialTheme.colorScheme.background) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Themes") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Online") })
        }
        when (tab) {
            0 -> ThemesGrid(sampleApps, onOpen)
            else -> OnlineList(onOpen)
        }
    }
}

@Composable
private fun ThemesGrid(sampleApps: List<AppEntry>, onOpen: (String) -> Unit) {
    val applied by ThemeStore.applied.collectAsState()
    val downloaded by ThemeStore.downloaded.collectAsState()
    val builtin = remember { com.lumivo.themes.model.BuiltinThemes.all }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(150.dp),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.navigationBarsPadding(),
    ) {
        items(builtin, key = { it.id }) { spec ->
            ThemeCard(spec, sampleApps, applied.themeId == spec.id, if (applied.themeId == spec.id) applied.customization else Customization()) { onOpen(spec.id) }
        }
        if (downloaded.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("Downloaded", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            items(downloaded, key = { it.id }) { spec ->
                ThemeCard(spec, sampleApps, applied.themeId == spec.id, if (applied.themeId == spec.id) applied.customization else Customization()) { onOpen(spec.id) }
            }
        }
    }
}

@Composable
private fun ThemeCard(spec: ThemeSpec, sampleApps: List<AppEntry>, isApplied: Boolean, custom: Customization, onClick: () -> Unit) {
    val theme = spec.customized(custom)
    val thumb = rememberThumbnail(spec)
    val icons = rememberIconBitmaps(sampleApps.take(4), IconLook.of(theme), 18.dp)
    Column(
        Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box {
            PhonePreview(theme, thumb, icons, Modifier.fillMaxWidth(), compact = true)
            if (isApplied) {
                Row(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Brand)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF1A1033), modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Applied", fontSize = 11.sp, color = Color(0xFF1A1033), fontWeight = FontWeight.Bold)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(spec.name, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
        Text(spec.tagline, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private sealed class OnlineState {
    data object Loading : OnlineState()
    data class Error(val message: String) : OnlineState()
    data class Loaded(val themes: List<RemoteTheme>) : OnlineState()
}

@Composable
private fun OnlineList(onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reload by remember { mutableIntStateOf(0) }
    val state by produceState<OnlineState>(initialValue = OnlineState.Loading, reload) {
        value = OnlineState.Loading
        value = runCatching { OnlineCatalog.load() }
            .fold({ OnlineState.Loaded(it) }, { OnlineState.Error(it.message ?: "Could not load online themes") })
    }
    val downloaded by ThemeStore.downloaded.collectAsState()
    var downloading by remember { mutableStateOf<String?>(null) }

    when (val s = state) {
        OnlineState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is OnlineState.Error -> Column(
            Modifier
                .fillMaxSize()
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(s.message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = { reload++ }) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Try again")
            }
        }
        is OnlineState.Loaded -> LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.navigationBarsPadding(),
        ) {
            if (s.themes.isEmpty()) item { Text("No online themes yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(s.themes, key = { it.spec.id }) { remote ->
                val isDownloaded = downloaded.any { it.id == remote.spec.id }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        val preview = rememberRemotePreview(remote.previewUrl)
                        Box(
                            Modifier
                                .width(80.dp)
                                .height(173.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(remote.spec.background.toColor())
                        ) {
                            if (preview != null) Image(preview, null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(remote.spec.name, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Text(remote.spec.tagline, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(12.dp))
                            when {
                                isDownloaded -> OutlinedButton(onClick = { onOpen(remote.spec.id) }) { Text("Open") }
                                downloading == remote.spec.id -> CircularProgressIndicator(Modifier.size(28.dp))
                                else -> Button(onClick = {
                                    downloading = remote.spec.id
                                    scope.launch {
                                        runCatching { OnlineCatalog.download(context, remote) }
                                            .onSuccess { toast(context, "${it.name} added to Themes") }
                                            .onFailure { toast(context, "Download failed: ${it.message}") }
                                        downloading = null
                                    }
                                }) { Text("Download") }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ---------------- theme detail + customization ----------------

private val accentChoices: List<Int?> = listOf(
    null, 0xFFFFFFFF, 0xFFE03A3A, 0xFFFF8A3D, 0xFFFFD27A, 0xFF5EF2B8,
    0xFF22D3EE, 0xFF3B82F6, 0xFF8B5CF6, 0xFFEC4899, 0xFF111111,
).map { it?.toInt() }

@Composable
private fun ThemeDetail(themeId: String, sampleApps: List<AppEntry>, isDefaultHome: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloaded by ThemeStore.downloaded.collectAsState()
    val spec = remember(themeId, downloaded) { ThemeStore.find(themeId) }
    if (spec == null) {
        LaunchedEffect(Unit) { onBack() }
        return
    }
    val applied by ThemeStore.applied.collectAsState()
    var custom by remember(themeId) {
        mutableStateOf(if (applied.themeId == themeId) applied.customization else Customization())
    }
    var customUri by remember { mutableStateOf<Uri?>(null) }
    var customPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var target by remember { mutableStateOf(WallpaperTarget.BOTH) }
    val status by ThemeApplier.status.collectAsState()
    val setHome = rememberSetHomeLauncher()

    val theme = spec.customized(custom)
    val thumb = customPreview ?: rememberThumbnail(spec)
    val icons = rememberIconBitmaps(sampleApps, IconLook.of(theme), 34.dp)

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            customUri = uri
            scope.launch {
                customPreview = withContext(Dispatchers.IO) {
                    BitmapUtil.decodeUri(context, uri, 540, 1170)?.let { BitmapUtil.centerCrop(it, 360, 780).asImageBitmap() }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(spec.name) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                },
                actions = {
                    if (spec.isDownloaded) {
                        IconButton(onClick = { ThemeStore.removeDownloaded(spec); onBack() }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete theme")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        bottomBar = {
            Column(
                Modifier
                    .background(MaterialTheme.colorScheme.background)
                    .navigationBarsPadding()
                    .padding(16.dp)
            ) {
                Button(
                    onClick = { ThemeApplier.apply(context, spec, custom, customUri, target) },
                    enabled = status != ApplyStatus.Working,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand),
                ) {
                    if (status == ApplyStatus.Working) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Color(0xFF1A1033), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("Applying...")
                    } else {
                        Text("Apply theme", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
    ) { padding ->
        LazyColumn(contentPadding = padding) {
            item {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    PhonePreview(theme, thumb, icons, Modifier.width(230.dp))
                    Spacer(Modifier.height(10.dp))
                    Text(spec.tagline, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                }
            }
            item {
                Section("Accent color") {
                    ChipRow {
                        accentChoices.forEach { choice ->
                            val color = (choice ?: spec.accent).toColor()
                            val selected = custom.accent == choice
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                        .border(
                                            if (selected) BorderStroke(3.dp, Brand) else BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                            CircleShape,
                                        )
                                        .clickable { custom = custom.copy(accent = choice) }
                                )
                                if (choice == null) Text("Theme", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            item {
                Section("Icon shape") {
                    ChipRow {
                        IconShape.entries.forEach { shape ->
                            FilterChip(
                                selected = theme.iconShape == shape,
                                onClick = { custom = custom.copy(iconShape = shape) },
                                label = { Text(shape.label) },
                                leadingIcon = {
                                    Box(
                                        Modifier
                                            .size(18.dp)
                                            .clip(shapeFor(shape))
                                            .background(theme.accent.toColor())
                                    )
                                },
                            )
                        }
                    }
                }
            }
            item {
                Section("Icon style") {
                    ChipRow {
                        IconStyle.entries.forEach { style ->
                            FilterChip(
                                selected = theme.iconStyle == style,
                                onClick = { custom = custom.copy(iconStyle = style) },
                                label = { Text(style.label) },
                            )
                        }
                    }
                }
            }
            item {
                Section("Font") {
                    ChipRow {
                        FontChoice.entries.forEach { font ->
                            FilterChip(
                                selected = theme.font == font,
                                onClick = { custom = custom.copy(font = font) },
                                label = { Text("Aa  ${font.label}", fontFamily = fontFamilyFor(font)) },
                            )
                        }
                    }
                }
            }
            item {
                Section("Clock") {
                    ChipRow {
                        ClockStyle.entries.forEach { clock ->
                            FilterChip(
                                selected = theme.clockStyle == clock,
                                onClick = { custom = custom.copy(clockStyle = clock) },
                                label = { Text(clock.label) },
                            )
                        }
                    }
                }
            }
            item {
                Section("Home screen") {
                    ChipRow {
                        listOf(4, 5).forEach { n ->
                            FilterChip(
                                selected = custom.columns == n,
                                onClick = { custom = custom.copy(columns = n) },
                                label = { Text("$n columns") },
                            )
                        }
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Show app names", modifier = Modifier.weight(1f))
                        Switch(checked = custom.showLabels, onCheckedChange = { custom = custom.copy(showLabels = it) })
                    }
                }
            }
            item {
                Section("Wallpaper") {
                    ChipRow {
                        FilterChip(
                            selected = customUri == null,
                            onClick = { customUri = null; customPreview = null },
                            label = { Text("Theme art") },
                        )
                        FilterChip(
                            selected = customUri != null,
                            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            label = { Text("My photo") },
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Apply wallpaper to", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ChipRow {
                        WallpaperTarget.entries.forEach { t ->
                            FilterChip(selected = target == t, onClick = { target = t }, label = { Text(t.label) })
                        }
                    }
                }
            }
            item {
                TextButton(
                    onClick = { custom = Customization(); customUri = null; customPreview = null },
                    modifier = Modifier.padding(horizontal = 12.dp),
                ) { Text("Reset to theme defaults") }
                Spacer(Modifier.height(12.dp))
            }
        }
    }

    when (val s = status) {
        ApplyStatus.Done -> AlertDialog(
            onDismissRequest = { ThemeApplier.reset() },
            title = { Text("Theme applied") },
            text = {
                Text(
                    if (isDefaultHome) "Your wallpaper, home screen and colors are updated. Press Home to see it."
                    else "Your wallpaper is set, and on Android 12+ your system colors will match it. " +
                        "Set Lumivo as your home app to also get the themed icons, clock and app drawer."
                )
            },
            confirmButton = {
                if (isDefaultHome) {
                    TextButton(onClick = { ThemeApplier.reset() }) { Text("Done") }
                } else {
                    TextButton(onClick = { ThemeApplier.reset(); setHome() }) { Text("Set as home app") }
                }
            },
            dismissButton = {
                if (!isDefaultHome) TextButton(onClick = { ThemeApplier.reset() }) { Text("Later") }
            },
        )
        is ApplyStatus.Failed -> AlertDialog(
            onDismissRequest = { ThemeApplier.reset() },
            title = { Text("Couldn't apply") },
            text = { Text(s.message) },
            confirmButton = { TextButton(onClick = { ThemeApplier.reset() }) { Text("OK") } },
        )
        else -> Unit
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    ) {
        Text(title, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground, fontSize = 15.sp)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) { content() }
}
