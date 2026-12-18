package com.lumivo.themes.ui.launcher

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.lumivo.themes.MainActivity
import com.lumivo.themes.data.ThemeStore
import com.lumivo.themes.launcher.AppEntry
import com.lumivo.themes.launcher.AppsRepository
import com.lumivo.themes.launcher.IconLook
import com.lumivo.themes.launcher.IconRenderer
import com.lumivo.themes.model.BuiltinThemes
import com.lumivo.themes.model.ClockStyle
import com.lumivo.themes.model.EffectiveTheme
import com.lumivo.themes.model.customized
import com.lumivo.themes.ui.AppLabel
import com.lumivo.themes.ui.ClockWidget
import com.lumivo.themes.ui.fontFamilyFor
import com.lumivo.themes.ui.toColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.withContext

@Composable
fun HomeScreen(homePressed: Flow<Unit>, resumeTick: StateFlow<Int>) {
    val context = LocalContext.current
    val applied by ThemeStore.applied.collectAsState()
    val downloaded by ThemeStore.downloaded.collectAsState()
    val pinnedKeys by ThemeStore.pinned.collectAsState()
    val tick by resumeTick.collectAsState()

    val spec = remember(applied, downloaded) { ThemeStore.find(applied.themeId) ?: BuiltinThemes.default }
    val theme = remember(spec, applied) { spec.customized(applied.customization) }
    val look = IconLook.of(theme)

    var apps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    LaunchedEffect(tick) {
        apps = withContext(Dispatchers.IO) { AppsRepository.load(context) }
    }

    val iconPx = with(LocalDensity.current) { 54.dp.roundToPx() }
    val icons = remember { mutableStateMapOf<String, ImageBitmap>() }
    LaunchedEffect(apps, look) {
        val rendered = withContext(Dispatchers.Default) {
            apps.associate { it.key to IconRenderer.render(it, iconPx, look).asImageBitmap() }
        }
        icons.clear()
        icons.putAll(rendered)
    }

    // Status bar icons: dark on light themes, light on dark themes.
    val view = LocalView.current
    LaunchedEffect(spec.isDark) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !spec.isDark
            isAppearanceLightNavigationBars = !spec.isDark
        }
    }

    var drawerOpen by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { homePressed.collect { drawerOpen = false } }
    BackHandler(enabled = true) { drawerOpen = false }

    val openStore = {
        context.startActivity(Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    val dock = remember(apps) { AppsRepository.defaultDock(context, apps, 4) }
    val pinned = remember(apps, pinnedKeys, dock) {
        pinnedKeys.mapNotNull { k -> apps.firstOrNull { it.key == k } }.filterNot { it in dock }
    }

    Box(Modifier.fillMaxSize()) {
        var dragTotal by remember { mutableStateOf(0f) }
        Column(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragTotal < -120f) drawerOpen = true
                            dragTotal = 0f
                        },
                        onVerticalDrag = { _, amount -> dragTotal += amount },
                    )
                }
                .systemBarsPadding()
                .padding(horizontal = 18.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                IconButton(onClick = openStore) {
                    Icon(Icons.Filled.Settings, contentDescription = "Themes", tint = theme.spec.text.toColor().copy(alpha = 0.7f))
                }
            }
            Box(
                Modifier.fillMaxWidth(),
                contentAlignment = if (theme.clockStyle == ClockStyle.THIN) Alignment.TopCenter else Alignment.TopStart,
            ) {
                ClockWidget(theme)
            }
            Spacer(Modifier.weight(1f))

            if (pinned.isEmpty()) {
                Text(
                    "Swipe up for all apps. Long-press an app there to pin it here.",
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    style = TextStyle(color = theme.spec.label.toColor().copy(alpha = 0.75f), fontSize = 13.sp, fontFamily = fontFamilyFor(theme.font)),
                )
            } else {
                pinned.take(theme.columns * 4).chunked(theme.columns).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        row.forEach { app ->
                            AppCell(app, icons[app.key], theme, Modifier.weight(1f), isPinned = true)
                        }
                        repeat(theme.columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(theme.spec.surface.toColor().copy(alpha = 0.30f))
                    .padding(vertical = 10.dp),
            ) {
                dock.forEach { app ->
                    AppCell(app, icons[app.key], theme, Modifier.weight(1f), showLabel = false, isPinned = false)
                }
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                IconButton(onClick = { drawerOpen = true }) {
                    Icon(Icons.Filled.KeyboardArrowUp, contentDescription = "All apps", tint = theme.spec.label.toColor().copy(alpha = 0.8f))
                }
            }
        }

        AnimatedVisibility(
            visible = drawerOpen,
            enter = slideInVertically { it / 3 } + fadeIn(),
            exit = slideOutVertically { it / 3 } + fadeOut(),
        ) {
            AppDrawer(apps, icons, theme, onClose = { drawerOpen = false })
        }
    }
}

@Composable
private fun AppDrawer(apps: List<AppEntry>, icons: Map<String, ImageBitmap>, theme: EffectiveTheme, onClose: () -> Unit) {
    var query by remember { mutableStateOf("") }
    val shown = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
    }
    val bg = theme.spec.background.toColor().copy(alpha = 0.94f)
    val textColor = if (theme.spec.isDark) Color.White else theme.spec.text.toColor()
    val drawerTheme = theme.copy(spec = theme.spec.copy(label = textColor.toArgb()))
    Column(
        Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.weight(1f),
                singleLine = true,
                placeholder = { Text("Search apps", fontFamily = fontFamilyFor(theme.font)) },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = textColor,
                    unfocusedTextColor = textColor,
                    focusedBorderColor = theme.accent.toColor(),
                    unfocusedBorderColor = textColor.copy(alpha = 0.3f),
                    cursorColor = theme.accent.toColor(),
                    focusedLeadingIconColor = textColor.copy(alpha = 0.7f),
                    unfocusedLeadingIconColor = textColor.copy(alpha = 0.7f),
                    focusedPlaceholderColor = textColor.copy(alpha = 0.5f),
                    unfocusedPlaceholderColor = textColor.copy(alpha = 0.5f),
                ),
            )
            Spacer(Modifier.width(6.dp))
            IconButton(onClick = onClose) { Icon(Icons.Filled.Close, contentDescription = "Close", tint = textColor) }
        }
        LazyVerticalGrid(columns = GridCells.Fixed(theme.columns), modifier = Modifier.fillMaxSize()) {
            items(shown, key = { it.key }) { app ->
                AppCell(app, icons[app.key], drawerTheme, Modifier.padding(vertical = 10.dp), isPinned = null)
            }
        }
    }
}

/**
 * One app icon with its label. Long-press for options.
 * [isPinned]: true = on home grid, false = in dock, null = in app drawer.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(
    app: AppEntry,
    icon: ImageBitmap?,
    theme: EffectiveTheme,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true,
    isPinned: Boolean?,
) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    val pinnedKeys by ThemeStore.pinned.collectAsState()
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .combinedClickable(
                    onClick = { AppsRepository.launch(context, app) },
                    onLongClick = { menu = true },
                )
                .padding(4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (icon != null) {
                Image(icon, contentDescription = app.label, modifier = Modifier.size(54.dp))
            } else {
                Box(Modifier.size(54.dp))
            }
            if (showLabel && theme.showLabels) {
                Spacer(Modifier.height(4.dp))
                AppLabel(
                    app.label,
                    color = theme.spec.label.toColor(),
                    dark = theme.spec.label.toColor().luminanceIsLight(),
                    family = fontFamilyFor(theme.font),
                    modifier = Modifier.width(72.dp),
                )
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (isPinned != false) {
                val pinnedNow = app.key in pinnedKeys
                DropdownMenuItem(
                    text = { Text(if (pinnedNow) "Remove from home" else "Pin to home") },
                    onClick = { ThemeStore.togglePin(app.key); menu = false },
                )
            }
            DropdownMenuItem(text = { Text("App info") }, onClick = { AppsRepository.openAppInfo(context, app); menu = false })
            DropdownMenuItem(text = { Text("Uninstall") }, onClick = { AppsRepository.uninstall(context, app); menu = false })
        }
    }
}

/** Light label text needs a shadow to stay readable on busy wallpapers. */
private fun Color.luminanceIsLight(): Boolean = (0.299f * red + 0.587f * green + 0.114f * blue) > 0.6f
