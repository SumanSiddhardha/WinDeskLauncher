package com.windesk.launcher.util

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.Immutable

@Immutable
data class DiagnosticsSnapshot(
    val deviceModel: String,
    val socInfo: String,
    val androidVersion: String,
    val sdkInt: Int,
    val totalRamGb: String,
    val displayResolution: String,
    val activeRefreshHz: String,
    val maxRefreshHz: String,
    val hasFreeformFeature: Boolean,
    val globalFreeformFlag: Int,
    val forceResizableFlag: Int,
    val nonResizableMultiWindowFlag: Int,
    val isDefaultHome: Boolean,
    val adbCommands: List<Pair<String, String>>
)

object DiagnosticsInfo {
    fun collect(activity: Activity): DiagnosticsSnapshot {
        val pm = activity.packageManager
        val am = activity.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val ramGb = String.format("%.1f GB", memInfo.totalMem / (1024.0 * 1024.0 * 1024.0))

        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        }
        val activeHz = display?.mode?.refreshRate ?: 60f
        val maxHz = display?.supportedModes?.maxOfOrNull { it.refreshRate } ?: activeHz
        val dm = activity.resources.displayMetrics

        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val defaultHomePkg = pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
            ?.activityInfo?.packageName
        val isDefaultHome = defaultHomePkg == activity.packageName

        val soc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.takeIf { it != Build.UNKNOWN && it.isNotBlank() } ?: Build.HARDWARE
        } else {
            Build.HARDWARE
        }

        val freeformFlag = getGlobalInt(activity, "enable_freeform_support")
        val resizableFlag = getGlobalInt(activity, "force_resizable_activities")
        val nonResizableFlag = getGlobalInt(activity, "enable_non_resizable_multi_window")

        val commands = listOf(
            "Enable freeform windows" to "adb shell settings put global enable_freeform_support 1",
            "Force resizable activities" to "adb shell settings put global force_resizable_activities 1",
            "Allow non-resizable multi-window" to "adb shell settings put global enable_non_resizable_multi_window 1",
            "Enable desktop windowing (if supported)" to "adb shell settings put global force_desktop_mode_on_external_displays 1",
            "Set WinDesk as default launcher" to "adb shell cmd package set-home-activity com.windesk.launcher/.MainActivity"
        )

        return DiagnosticsSnapshot(
            deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}",
            socInfo = soc,
            androidVersion = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            totalRamGb = ramGb,
            displayResolution = "${dm.widthPixels} × ${dm.heightPixels}",
            activeRefreshHz = String.format("%.0f Hz", activeHz),
            maxRefreshHz = String.format("%.0f Hz", maxHz),
            hasFreeformFeature = pm.hasSystemFeature(PackageManager.FEATURE_FREEFORM_WINDOW_MANAGEMENT),
            globalFreeformFlag = freeformFlag,
            forceResizableFlag = resizableFlag,
            nonResizableMultiWindowFlag = nonResizableFlag,
            isDefaultHome = isDefaultHome,
            adbCommands = commands
        )
    }

    private fun getGlobalInt(context: Context, key: String): Int {
        return try {
            Settings.Global.getInt(context.contentResolver, key, -1)
        } catch (_: Exception) {
            -1
        }
    }
}
