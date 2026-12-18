package com.lumivo.themes.ui

import android.content.Context
import android.graphics.Typeface
import android.os.BatteryManager
import android.text.format.DateFormat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lumivo.themes.model.ClockStyle
import com.lumivo.themes.model.EffectiveTheme
import com.lumivo.themes.model.FontChoice
import com.lumivo.themes.model.IconShape
import com.lumivo.themes.model.ThemeSpec
import com.lumivo.themes.model.WallpaperSource
import com.lumivo.themes.launcher.IconShapes
import com.lumivo.themes.wallpaper.BitmapUtil
import com.lumivo.themes.wallpaper.WallpaperArt
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun Int.toColor(): Color = Color(this)

fun fontFamilyFor(choice: FontChoice): FontFamily = when (choice) {
    FontChoice.MODERN -> FontFamily.SansSerif
    FontChoice.THIN -> FontFamily(Typeface.create("sans-serif-light", Typeface.NORMAL))
    FontChoice.CONDENSED -> FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD))
    FontChoice.SERIF -> FontFamily.Serif
    FontChoice.MONO -> FontFamily.Monospace
    FontChoice.HANDWRITTEN -> FontFamily.Cursive
}

fun shapeFor(shape: IconShape): Shape = GenericShape { size, _ ->
    addPath(IconShapes.path(shape, size.minDimension).asComposePath())
}

/** Small wallpaper previews, cached so the theme list scrolls smoothly. */
object ThumbnailCache {
    private val cache = HashMap<String, ImageBitmap>()

    fun get(context: Context, spec: ThemeSpec): ImageBitmap {
        synchronized(cache) { cache[spec.id]?.let { return it } }
        val w = 360
        val h = 780
        val bmp = when (val src = spec.wallpaper) {
            is WallpaperSource.Builtin -> WallpaperArt.render(src.artId, w, h)
            is WallpaperSource.File -> BitmapUtil.decodeFile(src.path, w, h)?.let { BitmapUtil.centerCrop(it, w, h) }
                ?: WallpaperArt.render("dark_minimal", w, h)
        }
        val img = bmp.asImageBitmap()
        synchronized(cache) { cache[spec.id] = img }
        return img
    }
}

@Composable
fun rememberNow(): Long {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000L - now % 60_000L + 50L)
        }
    }
    return now
}

private fun batteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
    return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
}

/** The themed clock widget. [scale] shrinks it for previews. */
@Composable
fun ClockWidget(theme: EffectiveTheme, modifier: Modifier = Modifier, scale: Float = 1f) {
    val context = LocalContext.current
    val now = rememberNow()
    val is24 = DateFormat.is24HourFormat(context)
    val date = Date(now)
    val hours = SimpleDateFormat(if (is24) "HH" else "h", Locale.getDefault()).format(date)
    val minutes = SimpleDateFormat("mm", Locale.getDefault()).format(date)
    val dateText = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(date)
    val family = fontFamilyFor(theme.font)
    val text = theme.spec.text.toColor()
    val secondary = theme.spec.secondaryText.toColor()
    val accent = theme.accent.toColor()
    val shadow = if (theme.spec.isDark || theme.spec.text == theme.spec.label) Shadow(Color.Black.copy(alpha = 0.35f), Offset(0f, 2f), 8f) else null

    fun s(v: Int): TextUnit = (v * scale).sp
    fun style(size: Int, weight: FontWeight, color: Color) =
        TextStyle(fontFamily = family, fontSize = s(size), fontWeight = weight, color = color, shadow = shadow, lineHeight = s((size * 1.05f).toInt()))

    when (theme.clockStyle) {
        ClockStyle.BOLD -> Column(modifier) {
            Text("$hours:$minutes", style = style(76, FontWeight.Bold, text))
            Text(dateText, style = style(17, FontWeight.Medium, secondary))
        }
        ClockStyle.THIN -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$hours:$minutes", style = style(96, FontWeight.Light, text))
            Text(dateText.uppercase(), style = style(13, FontWeight.Normal, secondary).copy(letterSpacing = (3 * scale).sp))
        }
        ClockStyle.STACKED -> Column(modifier) {
            Text(hours.padStart(2, '0'), style = style(92, FontWeight.Bold, accent))
            Text(minutes, style = style(92, FontWeight.Bold, text))
            Text(dateText, style = style(16, FontWeight.Medium, secondary))
        }
        ClockStyle.CARD -> Column(
            modifier
                .clip(RoundedCornerShape((24 * scale).dp))
                .background(theme.spec.surface.toColor().copy(alpha = 0.55f))
                .padding((20 * scale).dp)
        ) {
            Text("$hours:$minutes", style = style(58, FontWeight.Medium, if (theme.spec.isDark) text else theme.spec.text.toColor()))
            Text(dateText, style = style(15, FontWeight.Normal, secondary))
            Spacer(Modifier.height((6 * scale).dp))
            Text("Battery ${batteryPercent(context)}%", style = style(13, FontWeight.Normal, accent))
        }
    }
}

/** A mini phone showing how a theme will look. */
@Composable
fun PhonePreview(
    theme: EffectiveTheme,
    wallpaper: ImageBitmap?,
    icons: List<ImageBitmap>,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val corner = if (compact) 16.dp else 28.dp
    Box(
        modifier
            .aspectRatio(9f / 19.5f)
            .clip(RoundedCornerShape(corner))
            .background(theme.spec.background.toColor())
            .border(if (compact) 1.dp else 3.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(corner))
    ) {
        if (wallpaper != null) {
            Image(wallpaper, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(horizontal = if (compact) 8.dp else 14.dp, vertical = if (compact) 14.dp else 26.dp)
        ) {
            val centered = theme.clockStyle == ClockStyle.THIN
            Box(Modifier.fillMaxWidth(), contentAlignment = if (centered) Alignment.TopCenter else Alignment.TopStart) {
                ClockWidget(theme, scale = if (compact) 0.26f else 0.45f)
            }
            Spacer(Modifier.weight(1f))
            val perRow = 4
            val iconSize = if (compact) 18.dp else 34.dp
            icons.take(if (compact) 4 else 8).chunked(perRow).forEach { row ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = if (compact) 3.dp else 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    row.forEach { Image(it, contentDescription = null, modifier = Modifier.size(iconSize)) }
                }
            }
        }
    }
}

@Composable
fun AppLabel(text: String, color: Color, dark: Boolean, family: FontFamily, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = TextStyle(
            fontFamily = family,
            fontSize = 12.sp,
            color = color,
            shadow = if (dark) Shadow(Color.Black.copy(alpha = 0.6f), Offset(0f, 1f), 4f) else null,
        ),
    )
}
