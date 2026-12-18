package com.lumivo.themes.data

import android.content.Context
import android.content.SharedPreferences
import com.lumivo.themes.model.BuiltinThemes
import com.lumivo.themes.model.Customization
import com.lumivo.themes.model.ThemeSpec
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class AppliedTheme(val themeId: String, val customization: Customization)

/**
 * Saves which theme is applied, the user's customization, pinned apps and downloaded themes.
 * Both the theme store and the home screen read from here, so changes show up instantly.
 */
object ThemeStore {
    private lateinit var prefs: SharedPreferences

    private val _applied = MutableStateFlow(AppliedTheme(BuiltinThemes.default.id, Customization()))
    val applied: StateFlow<AppliedTheme> = _applied.asStateFlow()

    private val _downloaded = MutableStateFlow<List<ThemeSpec>>(emptyList())
    val downloaded: StateFlow<List<ThemeSpec>> = _downloaded.asStateFlow()

    private val _pinned = MutableStateFlow<List<String>>(emptyList())
    val pinned: StateFlow<List<String>> = _pinned.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences("lumivo", Context.MODE_PRIVATE)
        val themeId = prefs.getString("applied_theme", BuiltinThemes.default.id) ?: BuiltinThemes.default.id
        val custom = prefs.getString("customization", null)?.let {
            runCatching { Customization.fromJson(JSONObject(it)) }.getOrNull()
        } ?: Customization()
        _applied.value = AppliedTheme(themeId, custom)

        _downloaded.value = prefs.getString("downloaded", null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { ThemeSpec.fromJson(arr.getJSONObject(it)) }
            }.getOrNull()
        } ?: emptyList()

        _pinned.value = prefs.getString("pinned", null)?.let { raw ->
            runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).map { arr.getString(it) }
            }.getOrNull()
        } ?: emptyList()
    }

    fun allThemes(): List<ThemeSpec> = BuiltinThemes.all + _downloaded.value

    fun find(id: String): ThemeSpec? = allThemes().firstOrNull { it.id == id }

    fun currentSpec(): ThemeSpec = find(_applied.value.themeId) ?: BuiltinThemes.default

    fun apply(themeId: String, customization: Customization) {
        _applied.value = AppliedTheme(themeId, customization)
        prefs.edit()
            .putString("applied_theme", themeId)
            .putString("customization", customization.toJson().toString())
            .apply()
    }

    fun addDownloaded(spec: ThemeSpec) {
        val list = _downloaded.value.filterNot { it.id == spec.id } + spec
        saveDownloaded(list)
    }

    fun removeDownloaded(spec: ThemeSpec) {
        (spec.wallpaper as? com.lumivo.themes.model.WallpaperSource.File)?.let { File(it.path).delete() }
        saveDownloaded(_downloaded.value.filterNot { it.id == spec.id })
        if (_applied.value.themeId == spec.id) apply(BuiltinThemes.default.id, Customization())
    }

    private fun saveDownloaded(list: List<ThemeSpec>) {
        _downloaded.value = list
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("downloaded", arr.toString()).apply()
    }

    fun togglePin(componentKey: String) {
        val list = _pinned.value
        val next = if (componentKey in list) list - componentKey else list + componentKey
        _pinned.value = next
        val arr = JSONArray()
        next.forEach { arr.put(it) }
        prefs.edit().putString("pinned", arr.toString()).apply()
    }
}
