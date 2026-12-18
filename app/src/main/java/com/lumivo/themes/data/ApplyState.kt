package com.lumivo.themes.data

import android.content.Context
import android.content.Intent
import android.app.role.RoleManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.content.pm.PackageManager
import com.lumivo.themes.model.Customization
import com.lumivo.themes.model.ThemeSpec
import com.lumivo.themes.wallpaper.WallpaperApplier
import com.lumivo.themes.wallpaper.WallpaperTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class ApplyStatus {
    data object Idle : ApplyStatus()
    data object Working : ApplyStatus()
    data object Done : ApplyStatus()
    data class Failed(val message: String) : ApplyStatus()
}

/**
 * Applies a theme in the background. It runs outside the screen on purpose: on Android 12+
 * a new wallpaper recolors the system, which can restart the screen mid-way.
 */
object ThemeApplier {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _status = MutableStateFlow<ApplyStatus>(ApplyStatus.Idle)
    val status: StateFlow<ApplyStatus> = _status.asStateFlow()

    fun apply(context: Context, spec: ThemeSpec, customization: Customization, customWallpaper: Uri?, target: WallpaperTarget) {
        val app = context.applicationContext
        ThemeStore.apply(spec.id, customization)
        _status.value = ApplyStatus.Working
        scope.launch {
            _status.value = try {
                WallpaperApplier.apply(app, spec, customWallpaper, target)
                ApplyStatus.Done
            } catch (e: Throwable) {
                ApplyStatus.Failed(e.message ?: "Could not set the wallpaper")
            }
        }
    }

    fun reset() {
        _status.value = ApplyStatus.Idle
    }
}

object HomeAppHelper {
    fun isDefault(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val info = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        return info?.activityInfo?.packageName == context.packageName
    }

    /** The system screen that asks the user to make Lumivo the home app. */
    fun requestIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val rm = context.getSystemService(RoleManager::class.java)
            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                return rm.createRequestRoleIntent(RoleManager.ROLE_HOME)
            }
        }
        return settingsIntent()
    }

    fun settingsIntent(): Intent = Intent(Settings.ACTION_HOME_SETTINGS)
}
