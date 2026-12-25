package com.windesk.launcher.data

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable

@Immutable
data class AppEntry(
    val key: String,
    val label: String,
    val packageName: String,
    val className: String,
    val user: UserHandle
) {
    val componentName: ComponentName
        get() = ComponentName(packageName, className)
}

@Immutable
data class VirtualWorkspace(
    val id: Int,
    val name: String,
    val shortcutKeys: List<String> = emptyList(),
    val runningKeys: List<String> = emptyList()
)

enum class TaskbarAlignment { CENTER, LEFT }

enum class LaunchMode(val label: String) {
    FREEFORM("Freeform"),
    SPLIT("Split"),
    STANDARD("Standard")
}

enum class OverlayPanel {
    NONE,
    START_MENU,
    QUICK_SETTINGS,
    WORKSPACE_SWITCHER,
    ALT_TAB,
    DIAGNOSTICS
}

@Immutable
data class LauncherUiState(
    val apps: List<AppEntry> = emptyList(),
    val pinnedKeys: List<String> = emptyList(),
    val recentKeys: List<String> = emptyList(),
    val workspaces: List<VirtualWorkspace> = listOf(
        VirtualWorkspace(0, "Desktop 1"),
        VirtualWorkspace(1, "Desktop 2"),
        VirtualWorkspace(2, "Desktop 3")
    ),
    val activeWorkspace: Int = 0,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.CENTER,
    val launchMode: LaunchMode = LaunchMode.FREEFORM,
    val activeOverlay: OverlayPanel = OverlayPanel.NONE,
    val startMenuSearch: String = "",
    val focusStartSearch: Boolean = false,
    val altTabIndex: Int = 0,
    val isLoading: Boolean = true
) {
    val appMap: Map<String, AppEntry> get() = apps.associateBy { it.key }
    val pinnedApps: List<AppEntry> get() = pinnedKeys.mapNotNull { key -> apps.firstOrNull { it.key == key } }
    val recentApps: List<AppEntry> get() = recentKeys.mapNotNull { key -> apps.firstOrNull { it.key == key } }
    val currentWorkspace: VirtualWorkspace get() = workspaces.getOrElse(activeWorkspace) { workspaces.first() }
}
