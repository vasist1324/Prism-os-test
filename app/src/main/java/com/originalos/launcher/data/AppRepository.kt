package com.originalos.launcher.data

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager

sealed interface AppLaunchResult {
    data class WindowRequested(val bounds: PixelBounds) : AppLaunchResult
    data class FullscreenFallback(val reason: String) : AppLaunchResult
    data class Failed(val reason: String) : AppLaunchResult
}

class AppRepository(private val context: Context) {

    fun loadInstalledApps(): List<AppEntry> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val resolved = pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        val selfPackage = context.packageName

        return resolved
            .asSequence()
            .filter { it.activityInfo.packageName != selfPackage }
            .map { info ->
                AppEntry(
                    label = info.loadLabel(pm).toString(),
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                    icon = runCatching { info.loadIcon(pm) }.getOrNull()
                )
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun launchApp(app: AppEntry): Boolean {
        return runCatching {
            context.startActivity(createLaunchIntent(app))
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(app: AppEntry): Boolean {
        return runCatching {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:${app.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /** Requests a real Android freeform task. Android may ignore bounds if the system lacks support. */
    fun launchAppInWindow(app: AppEntry): AppLaunchResult {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT)) {
            return fullscreenFallback(app, "Android does not advertise freeform window support.")
        }

        return try {
            val displayBounds = context.getSystemService(WindowManager::class.java)
                ?.currentWindowMetrics?.bounds
                ?: return fullscreenFallback(app, "Android did not provide display bounds.")
            val requestedBounds = centeredWindowBounds(displayBounds.width(), displayBounds.height())
            val options = ActivityOptions.makeBasic().setLaunchBounds(
                Rect(
                    requestedBounds.left,
                    requestedBounds.top,
                    requestedBounds.right,
                    requestedBounds.bottom
                )
            )
            context.startActivity(createLaunchIntent(app), options.toBundle())
            AppLaunchResult.WindowRequested(requestedBounds)
        } catch (error: Exception) {
            fullscreenFallback(app, error.message ?: "Android rejected the windowed launch.")
        }
    }

    private fun fullscreenFallback(app: AppEntry, reason: String): AppLaunchResult =
        if (launchApp(app)) AppLaunchResult.FullscreenFallback(reason)
        else AppLaunchResult.Failed(reason)

    private fun createLaunchIntent(app: AppEntry) = Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_LAUNCHER)
        component = ComponentName(app.packageName, app.activityName)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
    }
}
