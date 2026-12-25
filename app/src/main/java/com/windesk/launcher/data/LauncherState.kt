package com.windesk.launcher.data

import android.app.Application
import android.content.Context
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.windesk.launcher.util.WindowLauncher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LauncherRepository(application)
    private val launcherApps = application.getSystemService(LauncherApps::class.java)

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            taskbarAlignment = repository.loadTaskbarAlignment(),
            launchMode = repository.loadLaunchMode()
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) { refreshApps() }
        override fun onPackageAdded(packageName: String?, user: UserHandle?) { refreshApps() }
        override fun onPackageChanged(packageName: String?, user: UserHandle?) { refreshApps() }
        override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) { refreshApps() }
        override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) { refreshApps() }
    }

    init {
        launcherApps?.registerCallback(packageCallback, Handler(Looper.getMainLooper()))
        refreshApps()
    }

    override fun onCleared() {
        launcherApps?.unregisterCallback(packageCallback)
        super.onCleared()
    }

    fun refreshApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val apps = repository.loadInstalledApps()
            val pinned = repository.loadPinnedKeys(apps)
            val workspaces = listOf(0, 1, 2).map { id ->
                val name = when (id) {
                    0 -> "Desktop 1"
                    1 -> "Desktop 2"
                    else -> "Desktop 3"
                }
                val shortcuts = repository.loadWorkspaceShortcuts(id, apps)
                val existingRunning = _uiState.value.workspaces.getOrNull(id)?.runningKeys.orEmpty()
                VirtualWorkspace(id = id, name = name, shortcutKeys = shortcuts, runningKeys = existingRunning)
            }
            _uiState.update {
                it.copy(
                    apps = apps,
                    pinnedKeys = pinned,
                    workspaces = workspaces,
                    isLoading = false
                )
            }
        }
    }

    fun launchApp(context: Context, entry: AppEntry, modeOverride: LaunchMode? = null) {
        val mode = modeOverride ?: _uiState.value.launchMode
        val wsIndex = _uiState.value.activeWorkspace
        val staggerOffset = (_uiState.value.recentKeys.size % 5) * 48
        WindowLauncher.launch(context, entry, mode, staggerOffset)

        _uiState.update { state ->
            val newRecents = (listOf(entry.key) + state.recentKeys.filterNot { it == entry.key }).take(12)
            val newWorkspaces = state.workspaces.map { ws ->
                if (ws.id == wsIndex) {
                    val running = (listOf(entry.key) + ws.runningKeys.filterNot { it == entry.key }).take(8)
                    ws.copy(runningKeys = running)
                } else ws
            }
            state.copy(
                recentKeys = newRecents,
                workspaces = newWorkspaces,
                activeOverlay = OverlayPanel.NONE,
                focusStartSearch = false
            )
        }
    }

    fun togglePin(entry: AppEntry) {
        _uiState.update { state ->
            val updated = if (entry.key in state.pinnedKeys) {
                state.pinnedKeys.filterNot { it == entry.key }
            } else {
                state.pinnedKeys + entry.key
            }
            repository.savePinnedKeys(updated)
            state.copy(pinnedKeys = updated)
        }
    }

    fun toggleWorkspaceShortcut(entry: AppEntry) {
        val wsId = _uiState.value.activeWorkspace
        _uiState.update { state ->
            val newWorkspaces = state.workspaces.map { ws ->
                if (ws.id != wsId) ws else {
                    val updated = if (entry.key in ws.shortcutKeys) {
                        ws.shortcutKeys.filterNot { it == entry.key }
                    } else {
                        ws.shortcutKeys + entry.key
                    }
                    repository.saveWorkspaceShortcuts(wsId, updated)
                    ws.copy(shortcutKeys = updated)
                }
            }
            state.copy(workspaces = newWorkspaces)
        }
    }

    fun switchWorkspace(index: Int) {
        val clamped = index.coerceIn(0, _uiState.value.workspaces.lastIndex)
        _uiState.update { it.copy(activeWorkspace = clamped, activeOverlay = OverlayPanel.NONE) }
    }

    fun toggleOverlay(panel: OverlayPanel, focusSearch: Boolean = false) {
        _uiState.update { state ->
            val next = if (state.activeOverlay == panel && !(panel == OverlayPanel.START_MENU && focusSearch && !state.focusStartSearch)) {
                OverlayPanel.NONE
            } else {
                panel
            }
            state.copy(
                activeOverlay = next,
                focusStartSearch = if (next == OverlayPanel.START_MENU) focusSearch else false,
                startMenuSearch = if (next == OverlayPanel.START_MENU) state.startMenuSearch else "",
                altTabIndex = if (next == OverlayPanel.ALT_TAB) 0 else state.altTabIndex
            )
        }
    }

    fun closeOverlays() {
        _uiState.update {
            it.copy(activeOverlay = OverlayPanel.NONE, focusStartSearch = false, startMenuSearch = "")
        }
    }

    fun updateSearch(query: String) {
        _uiState.update { it.copy(startMenuSearch = query) }
    }

    fun toggleTaskbarAlignment() {
        _uiState.update { state ->
            val next = if (state.taskbarAlignment == TaskbarAlignment.CENTER) {
                TaskbarAlignment.LEFT
            } else {
                TaskbarAlignment.CENTER
            }
            repository.saveTaskbarAlignment(next)
            state.copy(taskbarAlignment = next)
        }
    }

    fun cycleLaunchMode() {
        _uiState.update { state ->
            val modes = LaunchMode.entries
            val next = modes[(modes.indexOf(state.launchMode) + 1) % modes.size]
            repository.saveLaunchMode(next)
            state.copy(launchMode = next)
        }
    }

    fun setLaunchMode(mode: LaunchMode) {
        repository.saveLaunchMode(mode)
        _uiState.update { it.copy(launchMode = mode) }
    }

    fun cycleAltTab(forward: Boolean = true) {
        _uiState.update { state ->
            val items = if (state.recentApps.isNotEmpty()) state.recentApps else state.pinnedApps
            if (items.isEmpty()) return@update state
            val nextIdx = if (state.activeOverlay != OverlayPanel.ALT_TAB) {
                if (items.size > 1 && forward) 1 else 0
            } else {
                val delta = if (forward) 1 else -1
                (state.altTabIndex + delta + items.size) % items.size
            }
            state.copy(activeOverlay = OverlayPanel.ALT_TAB, altTabIndex = nextIdx)
        }
    }

    fun selectAltTabIndex(index: Int) {
        _uiState.update { it.copy(altTabIndex = index) }
    }
}
