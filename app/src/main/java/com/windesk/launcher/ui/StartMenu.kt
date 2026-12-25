package com.windesk.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Splitscreen
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.windesk.launcher.data.AppEntry
import com.windesk.launcher.data.LaunchMode
import com.windesk.launcher.data.LauncherUiState

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun StartMenuOverlay(
    state: LauncherUiState,
    onSearchChange: (String) -> Unit,
    onLaunchApp: (AppEntry, LaunchMode?) -> Unit,
    onTogglePin: (AppEntry) -> Unit,
    onToggleShortcut: (AppEntry) -> Unit,
    onRefresh: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAllApps by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.focusStartSearch) {
        if (state.focusStartSearch) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    val filteredApps = remember(state.apps, state.startMenuSearch) {
        val q = state.startMenuSearch.trim()
        if (q.isEmpty()) state.apps
        else state.apps.filter {
            it.label.contains(q, ignoreCase = true) || it.packageName.contains(q, ignoreCase = true)
        }
    }
    val isSearching = state.startMenuSearch.isNotBlank()

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        tonalElevation = 12.dp,
        shadowElevation = 20.dp,
        modifier = modifier
            .width(640.dp)
            .heightIn(max = 580.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            // Search bar
            OutlinedTextField(
                value = state.startMenuSearch,
                onValueChange = onSearchChange,
                placeholder = { Text("Search apps, tools, or packages…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (isSearching) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.65f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.45f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )

            Spacer(Modifier.height(14.dp))

            // Section header + Pinned/All toggle
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when {
                        isSearching -> "Search results (${filteredApps.size})"
                        showAllApps -> "All apps (${state.apps.size})"
                        else -> "Pinned"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.weight(1f))
                if (!isSearching) {
                    FilterChip(
                        selected = !showAllApps,
                        onClick = { showAllApps = false },
                        label = { Text("Pinned") },
                        leadingIcon = {
                            Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    FilterChip(
                        selected = showAllApps,
                        onClick = { showAllApps = true },
                        label = { Text("All apps") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Apps, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // Content area
            Box(modifier = Modifier.weight(1f, fill = false).heightIn(min = 240.dp, max = 380.dp)) {
                if (!isSearching && !showAllApps) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        contentPadding = PaddingValues(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.pinnedApps, key = { it.key }) { app ->
                            StartMenuPinnedTile(
                                entry = app,
                                onClick = { onLaunchApp(app, null) },
                                onUnpin = { onTogglePin(app) }
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        items(filteredApps, key = { it.key }) { app ->
                            val isPinned = app.key in state.pinnedKeys
                            val onDesktop = app.key in state.currentWorkspace.shortcutKeys
                            StartMenuAppRow(
                                entry = app,
                                isPinned = isPinned,
                                isOnDesktop = onDesktop,
                                onClick = { onLaunchApp(app, null) },
                                onLaunchFreeform = { onLaunchApp(app, LaunchMode.FREEFORM) },
                                onLaunchSplit = { onLaunchApp(app, LaunchMode.SPLIT) },
                                onTogglePin = { onTogglePin(app) },
                                onToggleShortcut = { onToggleShortcut(app) }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Footer bar
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.8f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                    ) {
                        Text(
                            text = "W",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "WinDesk Tablet",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Mode: ${state.launchMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onRefresh) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Refresh")
                    }
                    TextButton(onClick = onOpenDiagnostics) {
                        Icon(Icons.Rounded.MonitorHeart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Diagnostics")
                    }
                }
            }
        }
    }
}

@Composable
private fun StartMenuPinnedTile(
    entry: AppEntry,
    onClick: () -> Unit,
    onUnpin: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 6.dp)
    ) {
        Box {
            AppIconImage(entry = entry, size = 44.dp)
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun StartMenuAppRow(
    entry: AppEntry,
    isPinned: Boolean,
    isOnDesktop: Boolean,
    onClick: () -> Unit,
    onLaunchFreeform: () -> Unit,
    onLaunchSplit: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleShortcut: () -> Unit
) {
    val pinTint by animateColorAsState(
        targetValue = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "pinTint"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        AppIconImage(entry = entry, size = 34.dp)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.label,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = entry.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(onClick = onLaunchFreeform, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.OpenInNew, contentDescription = "Launch Freeform", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onLaunchSplit, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Splitscreen, contentDescription = "Launch Split", modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onToggleShortcut, modifier = Modifier.size(34.dp)) {
            Icon(
                Icons.Rounded.DesktopWindows,
                contentDescription = "Toggle Desktop Shortcut",
                tint = if (isOnDesktop) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onTogglePin, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.PushPin, contentDescription = "Pin/Unpin", tint = pinTint, modifier = Modifier.size(18.dp))
        }
    }
}
