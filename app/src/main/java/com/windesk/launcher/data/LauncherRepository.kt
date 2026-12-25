package com.windesk.launcher.data

import android.content.Context
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LauncherRepository(private val context: Context) {

    private val prefs = context.getSharedPreferences("windesk_prefs", Context.MODE_PRIVATE)

    suspend fun loadInstalledApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val launcherApps = context.getSystemService(LauncherApps::class.java) ?: return@withContext emptyList()
        val userManager = context.getSystemService(UserManager::class.java)
        val profiles = userManager?.userProfiles?.ifEmpty { listOf(Process.myUserHandle()) }
            ?: listOf(Process.myUserHandle())

        val ownPackage = context.packageName
        val result = mutableListOf<AppEntry>()
        for (profile in profiles) {
            val activities = try {
                launcherApps.getActivityList(null, profile)
            } catch (_: Exception) {
                emptyList()
            }
            for (info in activities) {
                if (info.componentName.packageName == ownPackage) continue
                val key = "${info.componentName.flattenToShortString()}#${profile.hashCode()}"
                result += AppEntry(
                    key = key,
                    label = info.label?.toString().orEmpty().ifBlank { info.componentName.packageName },
                    packageName = info.componentName.packageName,
                    className = info.componentName.className,
                    user = profile
                )
            }
        }
        result.sortedBy { it.label.lowercase() }
    }

    fun loadPinnedKeys(allApps: List<AppEntry>): List<String> {
        val saved = prefs.getString("pinned_keys", null)
        if (!saved.isNullOrBlank()) {
            return saved.split("\n").filter { it.isNotBlank() }
        }
        val defaults = allApps.take(8).map { it.key }
        savePinnedKeys(defaults)
        return defaults
    }

    fun savePinnedKeys(keys: List<String>) {
        prefs.edit().putString("pinned_keys", keys.joinToString("\n")).apply()
    }

    fun loadWorkspaceShortcuts(workspaceId: Int, allApps: List<AppEntry>): List<String> {
        val saved = prefs.getString("ws_shortcuts_$workspaceId", null)
        if (saved != null) {
            return saved.split("\n").filter { it.isNotBlank() }
        }
        val chunk = allApps.drop(workspaceId * 6).take(6).map { it.key }
        saveWorkspaceShortcuts(workspaceId, chunk)
        return chunk
    }

    fun saveWorkspaceShortcuts(workspaceId: Int, keys: List<String>) {
        prefs.edit().putString("ws_shortcuts_$workspaceId", keys.joinToString("\n")).apply()
    }

    fun loadTaskbarAlignment(): TaskbarAlignment {
        val raw = prefs.getString("taskbar_align", TaskbarAlignment.CENTER.name)
        return runCatching { TaskbarAlignment.valueOf(raw ?: TaskbarAlignment.CENTER.name) }
            .getOrDefault(TaskbarAlignment.CENTER)
    }

    fun saveTaskbarAlignment(alignment: TaskbarAlignment) {
        prefs.edit().putString("taskbar_align", alignment.name).apply()
    }

    fun loadLaunchMode(): LaunchMode {
        val raw = prefs.getString("launch_mode", LaunchMode.FREEFORM.name)
        return runCatching { LaunchMode.valueOf(raw ?: LaunchMode.FREEFORM.name) }
            .getOrDefault(LaunchMode.FREEFORM)
    }

    fun saveLaunchMode(mode: LaunchMode) {
        prefs.edit().putString("launch_mode", mode.name).apply()
    }
}
