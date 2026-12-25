package com.windesk.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.windesk.launcher.data.AppEntry
import com.windesk.launcher.data.LauncherUiState
import com.windesk.launcher.data.LauncherViewModel
import com.windesk.launcher.data.OverlayPanel
import com.windesk.launcher.data.TaskbarAlignment

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalFoundationApi::class)
@Composable
fun DesktopScreen(
    state: LauncherUiState,
    viewModel: LauncherViewModel
) {
    val context = LocalContext.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Subtle dynamic tint scrim over the live system wallpaper for crisp readability
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.scrim.copy(alpha = 0.22f),
                        Color.Transparent,
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.28f)
                    )
                )
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { viewModel.closeOverlays() }
            )
    ) {
        // Top desktop status pill strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                onClick = { viewModel.cycleLaunchMode() }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = state.launchMode.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.72f),
                onClick = { viewModel.toggleOverlay(OverlayPanel.WORKSPACE_SWITCHER) }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Layers,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = state.currentWorkspace.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Virtual Desktop icon grid with spring slide transition
        val wsSpatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<androidx.compose.ui.unit.IntOffset>()
        val wsFadeInSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
        val wsFadeOutSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
        AnimatedContent(
            targetState = state.currentWorkspace,
            transitionSpec = {
                val forward = targetState.id >= initialState.id
                (slideInHorizontally(wsSpatialSpec) { w ->
                    if (forward) w / 4 else -w / 4
                } + fadeIn(wsFadeInSpec)) togetherWith
                    (slideOutHorizontally(wsSpatialSpec) { w ->
                        if (forward) -w / 4 else w / 4
                    } + fadeOut(wsFadeOutSpec))
            },
            label = "workspaceCanvas",
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 18.dp, start = 20.dp, end = 20.dp, bottom = 96.dp)
        ) { workspace ->
            val shortcutApps = remember(workspace.shortcutKeys, state.apps) {
                workspace.shortcutKeys.mapNotNull { key -> state.apps.firstOrNull { it.key == key } }
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 104.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth(0.55f)
            ) {
                items(shortcutApps, key = { it.key }) { app ->
                    DesktopShortcutTile(
                        entry = app,
                        onClick = { viewModel.launchApp(context, app) },
                        onLongClick = { viewModel.toggleWorkspaceShortcut(app) }
                    )
                }
            }
        }

        // Dim scrim when an overlay panel is open
        AnimatedVisibility(
            visible = state.activeOverlay != OverlayPanel.NONE,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.24f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { viewModel.closeOverlays() }
                    )
            )
        }

        // Start Menu overlay
        val startAlignment = if (state.taskbarAlignment == TaskbarAlignment.CENTER) {
            Alignment.BottomCenter
        } else {
            Alignment.BottomStart
        }
        AnimatedVisibility(
            visible = state.activeOverlay == OverlayPanel.START_MENU,
            enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 5 } +
                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.94f),
            exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it / 6 } +
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.96f),
            modifier = Modifier
                .align(startAlignment)
                .padding(start = 16.dp, end = 16.dp, bottom = 88.dp)
        ) {
            StartMenuOverlay(
                state = state,
                onSearchChange = viewModel::updateSearch,
                onLaunchApp = { app, mode -> viewModel.launchApp(context, app, mode) },
                onTogglePin = viewModel::togglePin,
                onToggleShortcut = viewModel::toggleWorkspaceShortcut,
                onRefresh = viewModel::refreshApps,
                onOpenDiagnostics = { viewModel.toggleOverlay(OverlayPanel.DIAGNOSTICS) }
            )
        }

        // Quick Settings overlay
        AnimatedVisibility(
            visible = state.activeOverlay == OverlayPanel.QUICK_SETTINGS,
            enter = slideInVertically(MaterialTheme.motionScheme.defaultSpatialSpec()) { it / 5 } +
                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.94f),
            exit = slideOutVertically(MaterialTheme.motionScheme.fastSpatialSpec()) { it / 6 } +
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.96f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 88.dp)
        ) {
            QuickSettingsOverlay(
                state = state,
                onToggleTaskbarAlignment = viewModel::toggleTaskbarAlignment,
                onSelectLaunchMode = viewModel::setLaunchMode,
                onOpenDiagnostics = { viewModel.toggleOverlay(OverlayPanel.DIAGNOSTICS) }
            )
        }

        // Virtual workspace switcher overlay
        AnimatedVisibility(
            visible = state.activeOverlay == OverlayPanel.WORKSPACE_SWITCHER,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.92f),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.95f),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 96.dp)
        ) {
            WorkspaceSwitcherOverlay(
                state = state,
                onSelectWorkspace = viewModel::switchWorkspace
            )
        }

        // Alt+Tab recent apps switcher
        AnimatedVisibility(
            visible = state.activeOverlay == OverlayPanel.ALT_TAB,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.92f),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.95f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            AltTabOverlay(
                state = state,
                onSelect = { idx, app ->
                    viewModel.selectAltTabIndex(idx)
                    viewModel.launchApp(context, app)
                }
            )
        }

        // Diagnostics modal
        AnimatedVisibility(
            visible = state.activeOverlay == OverlayPanel.DIAGNOSTICS,
            enter = fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleIn(MaterialTheme.motionScheme.defaultSpatialSpec(), initialScale = 0.92f),
            exit = fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()) +
                scaleOut(MaterialTheme.motionScheme.fastSpatialSpec(), targetScale = 0.95f),
            modifier = Modifier.align(Alignment.Center)
        ) {
            DiagnosticsDialog(onDismiss = { viewModel.closeOverlays() })
        }

        // Persistent Windows 11 Taskbar
        WinDeskTaskbar(
            state = state,
            onStartClick = { viewModel.toggleOverlay(OverlayPanel.START_MENU, focusSearch = false) },
            onSearchClick = { viewModel.toggleOverlay(OverlayPanel.START_MENU, focusSearch = true) },
            onWorkspacesClick = { viewModel.toggleOverlay(OverlayPanel.WORKSPACE_SWITCHER) },
            onAltTabClick = { viewModel.toggleOverlay(OverlayPanel.ALT_TAB) },
            onAppClick = { app -> viewModel.launchApp(context, app) },
            onQuickSettingsClick = { viewModel.toggleOverlay(OverlayPanel.QUICK_SETTINGS) },
            onDiagnosticsClick = { viewModel.toggleOverlay(OverlayPanel.DIAGNOSTICS) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DesktopShortcutTile(
    entry: AppEntry,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        AppIconImage(entry = entry, size = 48.dp)
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Medium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(Color.Black.copy(alpha = 0.36f))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
