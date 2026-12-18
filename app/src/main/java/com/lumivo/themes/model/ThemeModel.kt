package com.lumivo.themes.model

import org.json.JSONObject

enum class IconShape(val label: String) {
    CIRCLE("Circle"), SQUIRCLE("Squircle"), ROUNDED_SQUARE("Square"), TEARDROP("Teardrop")
}

enum class IconStyle(val label: String) {
    ORIGINAL("Original"), THEMED("Themed"), OUTLINE("Outline")
}

enum class FontChoice(val label: String) {
    MODERN("Modern"), THIN("Thin"), CONDENSED("Condensed"), SERIF("Serif"), MONO("Mono"), HANDWRITTEN("Handwritten")
}

enum class ClockStyle(val label: String) {
    BOLD("Bold"), THIN("Thin"), STACKED("Stacked"), CARD("Card")
}

/** Where a theme's wallpaper comes from. */
sealed class WallpaperSource {
    /** Drawn by the app in code (see WallpaperArt). */
    data class Builtin(val artId: String) : WallpaperSource()

    /** An image file saved on the phone (downloaded themes). */
    data class File(val path: String) : WallpaperSource()
}

/** Everything that makes up one theme. Colors are ARGB ints. */
data class ThemeSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val isDark: Boolean,
    val background: Int,
    val surface: Int,
    val accent: Int,
    val text: Int,
    val secondaryText: Int,
    val label: Int,
    val iconShape: IconShape,
    val iconStyle: IconStyle,
    val font: FontChoice,
    val clockStyle: ClockStyle,
    val wallpaper: WallpaperSource,
    val isDownloaded: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("name", name); put("tagline", tagline); put("isDark", isDark)
        put("background", background); put("surface", surface); put("accent", accent)
        put("text", text); put("secondaryText", secondaryText); put("label", label)
        put("iconShape", iconShape.name); put("iconStyle", iconStyle.name)
        put("font", font.name); put("clockStyle", clockStyle.name)
        when (wallpaper) {
            is WallpaperSource.Builtin -> put("wallpaperArt", wallpaper.artId)
            is WallpaperSource.File -> put("wallpaperFile", wallpaper.path)
        }
    }

    companion object {
        fun fromJson(o: JSONObject): ThemeSpec = ThemeSpec(
            id = o.getString("id"),
            name = o.getString("name"),
            tagline = o.optString("tagline", ""),
            isDark = o.optBoolean("isDark", true),
            background = o.getInt("background"),
            surface = o.getInt("surface"),
            accent = o.getInt("accent"),
            text = o.getInt("text"),
            secondaryText = o.getInt("secondaryText"),
            label = o.getInt("label"),
            iconShape = enumOr(o.optString("iconShape"), IconShape.CIRCLE),
            iconStyle = enumOr(o.optString("iconStyle"), IconStyle.ORIGINAL),
            font = enumOr(o.optString("font"), FontChoice.MODERN),
            clockStyle = enumOr(o.optString("clockStyle"), ClockStyle.BOLD),
            wallpaper = if (o.has("wallpaperFile")) WallpaperSource.File(o.getString("wallpaperFile"))
            else WallpaperSource.Builtin(o.optString("wallpaperArt", "dark_minimal")),
            isDownloaded = true,
        )
    }
}

inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T =
    runCatching { enumValueOf<T>(name ?: "") }.getOrDefault(fallback)

/** The user's personal tweaks on top of a theme. Null = use the theme's own value. */
data class Customization(
    val accent: Int? = null,
    val iconShape: IconShape? = null,
    val iconStyle: IconStyle? = null,
    val font: FontChoice? = null,
    val clockStyle: ClockStyle? = null,
    val columns: Int = 4,
    val showLabels: Boolean = true,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        accent?.let { put("accent", it) }
        iconShape?.let { put("iconShape", it.name) }
        iconStyle?.let { put("iconStyle", it.name) }
        font?.let { put("font", it.name) }
        clockStyle?.let { put("clockStyle", it.name) }
        put("columns", columns)
        put("showLabels", showLabels)
    }

    companion object {
        fun fromJson(o: JSONObject): Customization = Customization(
            accent = if (o.has("accent")) o.getInt("accent") else null,
            iconShape = if (o.has("iconShape")) enumOr(o.getString("iconShape"), IconShape.CIRCLE) else null,
            iconStyle = if (o.has("iconStyle")) enumOr(o.getString("iconStyle"), IconStyle.ORIGINAL) else null,
            font = if (o.has("font")) enumOr(o.getString("font"), FontChoice.MODERN) else null,
            clockStyle = if (o.has("clockStyle")) enumOr(o.getString("clockStyle"), ClockStyle.BOLD) else null,
            columns = o.optInt("columns", 4).coerceIn(3, 6),
            showLabels = o.optBoolean("showLabels", true),
        )
    }
}

/** A theme with the user's customization merged in. This is what the UI draws. */
data class EffectiveTheme(
    val spec: ThemeSpec,
    val accent: Int,
    val iconShape: IconShape,
    val iconStyle: IconStyle,
    val font: FontChoice,
    val clockStyle: ClockStyle,
    val columns: Int,
    val showLabels: Boolean,
)

fun ThemeSpec.customized(c: Customization): EffectiveTheme = EffectiveTheme(
    spec = this,
    accent = c.accent ?: accent,
    iconShape = c.iconShape ?: iconShape,
    iconStyle = c.iconStyle ?: iconStyle,
    font = c.font ?: font,
    clockStyle = c.clockStyle ?: clockStyle,
    columns = c.columns,
    showLabels = c.showLabels,
)
