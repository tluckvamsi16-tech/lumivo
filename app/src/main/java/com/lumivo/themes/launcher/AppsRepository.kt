package com.lumivo.themes.launcher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Process
import android.provider.MediaStore
import android.provider.Settings

data class AppEntry(
    val label: String,
    val packageName: String,
    val className: String,
    val icon: Drawable,
) {
    val key: String get() = "$packageName/$className"
}

object AppsRepository {

    fun load(context: Context): List<AppEntry> {
        val la = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val density = context.resources.displayMetrics.densityDpi
        return la.getActivityList(null, Process.myUserHandle())
            .map {
                AppEntry(
                    label = it.label?.toString() ?: it.componentName.packageName,
                    packageName = it.componentName.packageName,
                    className = it.componentName.className,
                    icon = it.getIcon(density),
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    /** Phone, Messages, Browser, Camera — whatever apps this phone uses for them. */
    fun defaultDock(context: Context, apps: List<AppEntry>, count: Int): List<AppEntry> {
        val pm = context.packageManager
        val intents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MESSAGING),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_BROWSER),
            Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA),
        )
        val result = mutableListOf<AppEntry>()
        intents.forEach { intent ->
            val pkg = runCatching {
                val def = pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo?.packageName
                if (def != null && def != "android") def
                else pm.queryIntentActivities(intent, 0).firstOrNull()?.activityInfo?.packageName
            }.getOrNull()
            apps.firstOrNull { it.packageName == pkg }?.let { if (it !in result) result.add(it) }
        }
        apps.forEach { if (result.size < count && it !in result && it.packageName != context.packageName) result.add(it) }
        return result.take(count)
    }

    fun launch(context: Context, app: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setComponent(ComponentName(app.packageName, app.className))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        runCatching { context.startActivity(intent) }
    }

    fun openAppInfo(context: Context, app: AppEntry) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", app.packageName, null))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun uninstall(context: Context, app: AppEntry) {
        @Suppress("DEPRECATION")
        val intent = Intent(Intent.ACTION_DELETE, Uri.parse("package:${app.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
