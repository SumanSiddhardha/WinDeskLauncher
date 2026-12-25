package com.windesk.launcher

import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.windesk.launcher.data.LauncherViewModel
import com.windesk.launcher.data.OverlayPanel
import com.windesk.launcher.ui.DesktopScreen
import com.windesk.launcher.ui.theme.WinDeskTheme

class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestHighestRefreshRate()

        setContent {
            WinDeskTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()

                BackHandler(enabled = state.activeOverlay != OverlayPanel.NONE) {
                    viewModel.closeOverlays()
                }

                DesktopScreen(state = state, viewModel = viewModel)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            when (event.keyCode) {
                KeyEvent.KEYCODE_TAB -> if (event.isAltPressed) {
                    viewModel.cycleAltTab(forward = !event.isShiftPressed)
                    return true
                }
                KeyEvent.KEYCODE_META_LEFT, KeyEvent.KEYCODE_META_RIGHT -> {
                    viewModel.toggleOverlay(OverlayPanel.START_MENU)
                    return true
                }
                KeyEvent.KEYCODE_1 -> if (event.isCtrlPressed) {
                    viewModel.switchWorkspace(0)
                    return true
                }
                KeyEvent.KEYCODE_2 -> if (event.isCtrlPressed) {
                    viewModel.switchWorkspace(1)
                    return true
                }
                KeyEvent.KEYCODE_3 -> if (event.isCtrlPressed) {
                    viewModel.switchWorkspace(2)
                    return true
                }
                KeyEvent.KEYCODE_ENTER -> {
                    val state = viewModel.uiState.value
                    if (state.activeOverlay == OverlayPanel.ALT_TAB) {
                        val items = if (state.recentApps.isNotEmpty()) state.recentApps else state.pinnedApps
                        items.getOrNull(state.altTabIndex)?.let { viewModel.launchApp(this, it) }
                        return true
                    }
                }
                KeyEvent.KEYCODE_ESCAPE -> {
                    if (viewModel.uiState.value.activeOverlay != OverlayPanel.NONE) {
                        viewModel.closeOverlays()
                        return true
                    }
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun requestHighestRefreshRate() {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        } ?: return

        val bestMode = display.supportedModes.maxByOrNull { it.refreshRate } ?: return
        val params = window.attributes
        params.preferredDisplayModeId = bestMode.modeId
        params.preferredRefreshRate = bestMode.refreshRate
        params.layoutInDisplayCutoutMode =
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        window.attributes = params
    }
}
