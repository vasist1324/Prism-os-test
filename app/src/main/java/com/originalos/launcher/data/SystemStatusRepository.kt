package com.originalos.launcher.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Process
import android.provider.Settings

data class SystemStatus(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val isOnline: Boolean,
    val isWifi: Boolean,
    val hasUsageAccess: Boolean,
    val canWriteBrightness: Boolean,
    val brightnessFraction: Float
)

class SystemStatusRepository(private val context: Context) {

    fun readSystemStatus(): SystemStatus {
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = context.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val isOnline = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true

        val rawBrightness = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS)
        }.getOrDefault(128)

        return SystemStatus(
            batteryPercent = batteryPct,
            isCharging = isCharging,
            isOnline = isOnline,
            isWifi = isWifi,
            hasUsageAccess = hasUsageStatsPermission(),
            canWriteBrightness = Settings.System.canWrite(context),
            brightnessFraction = (rawBrightness.coerceIn(10, 255) / 255f)
        )
    }

    /**
     * Writes real system screen brightness only when Settings.System.canWrite is granted.
     * Returns true if applied, false if permission is missing (never fakes it).
     */
    fun setSystemBrightness(fraction: Float): Boolean {
        if (!Settings.System.canWrite(context)) return false
        val value = (fraction.coerceIn(0.04f, 1f) * 255f).toInt().coerceIn(10, 255)
        return runCatching {
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
            )
            Settings.System.putInt(
                context.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS,
                value
            )
            true
        }.getOrDefault(false)
    }

    fun hasUsageStatsPermission(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun loadRecentActivePackages(windowMs: Long = 10 * 60 * 1000L): Set<String> {
        if (!hasUsageStatsPermission()) return emptySet()
        val usm = context.getSystemService(UsageStatsManager::class.java) ?: return emptySet()
        val end = System.currentTimeMillis()
        val start = end - windowMs
        val events = usm.queryEvents(start, end)
        val active = linkedSetOf<String>()
        val event = UsageEvents.Event()
        val selfPkg = context.packageName

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != selfPkg &&
                event.eventType == UsageEvents.Event.ACTIVITY_RESUMED
            ) {
                active.add(event.packageName)
            }
        }
        return active
    }

    fun openUsageAccessSettings() {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
    }

    fun openWriteSettingsPermission() {
        val intent = Intent(
            Settings.ACTION_MANAGE_WRITE_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(intent) }
    }

    fun openInternetPanel() {
        val panelIntent = Intent(Settings.Panel.ACTION_INTERNET_CONNECTIVITY).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        val fallbackIntent = Intent(Settings.ACTION_WIFI_SETTINGS).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { context.startActivity(panelIntent) }
            .onFailure { runCatching { context.startActivity(fallbackIntent) } }
    }
}
