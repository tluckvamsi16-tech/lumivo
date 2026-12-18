package com.lumivo.themes.data

import android.content.Context
import android.graphics.Color
import com.lumivo.themes.BuildConfig
import com.lumivo.themes.model.ClockStyle
import com.lumivo.themes.model.FontChoice
import com.lumivo.themes.model.IconShape
import com.lumivo.themes.model.IconStyle
import com.lumivo.themes.model.ThemeSpec
import com.lumivo.themes.model.WallpaperSource
import com.lumivo.themes.model.enumOr
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** A theme listed in the online catalog, not yet downloaded. */
data class RemoteTheme(
    val spec: ThemeSpec,
    val wallpaperUrl: String,
    val previewUrl: String,
)

/**
 * Reads catalog/catalog.json from your GitHub repo. To add a new online theme,
 * put its wallpaper in catalog/wallpapers/ and add an entry to catalog.json — no app update needed.
 */
object OnlineCatalog {

    val catalogUrl: String get() = BuildConfig.CATALOG_URL

    private suspend fun getBytes(url: String): ByteArray = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 15_000
        conn.readTimeout = 30_000
        conn.instanceFollowRedirects = true
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw IOException("Server replied $code")
            conn.inputStream.use { it.readBytes() }
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchBytes(url: String): ByteArray = getBytes(url)

    suspend fun load(): List<RemoteTheme> {
        val base = catalogUrl
        if (base.isBlank()) throw IOException("Online themes are available in builds made on GitHub.")
        val json = JSONObject(String(getBytes(base)))
        val arr = json.getJSONArray("themes")
        return (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            fun color(key: String, fallback: String) = Color.parseColor(o.optString(key, fallback))
            val spec = ThemeSpec(
                id = "online_" + o.getString("id"),
                name = o.getString("name"),
                tagline = o.optString("tagline", ""),
                isDark = o.optBoolean("isDark", true),
                background = color("background", "#000000"),
                surface = color("surface", "#222222"),
                accent = color("accent", "#FFFFFF"),
                text = color("text", "#FFFFFF"),
                secondaryText = color("secondaryText", "#BBBBBB"),
                label = color("label", "#FFFFFF"),
                iconShape = enumOr(o.optString("iconShape"), IconShape.CIRCLE),
                iconStyle = enumOr(o.optString("iconStyle"), IconStyle.THEMED),
                font = enumOr(o.optString("font"), FontChoice.MODERN),
                clockStyle = enumOr(o.optString("clockStyle"), ClockStyle.BOLD),
                wallpaper = WallpaperSource.Builtin("dark_minimal"),
                isDownloaded = true,
            )
            RemoteTheme(
                spec = spec,
                wallpaperUrl = URL(URL(base), o.getString("wallpaper")).toString(),
                previewUrl = URL(URL(base), o.optString("preview", o.getString("wallpaper"))).toString(),
            )
        }
    }

    /** Downloads the wallpaper and saves the theme so it appears in the Themes tab. */
    suspend fun download(context: Context, remote: RemoteTheme): ThemeSpec {
        val bytes = getBytes(remote.wallpaperUrl)
        val file = withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, "themes").apply { mkdirs() }
            File(dir, "${remote.spec.id}.img").apply { writeBytes(bytes) }
        }
        val spec = remote.spec.copy(wallpaper = WallpaperSource.File(file.absolutePath))
        ThemeStore.addDownloaded(spec)
        return spec
    }
}
