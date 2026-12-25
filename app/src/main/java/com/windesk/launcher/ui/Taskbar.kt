package com.windesk.launcher.ui

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.windesk.launcher.data.AppEntry
import com.windesk.launcher.data.LauncherUiState
import com.windesk.launcher.data.OverlayPanel
import com.windesk.launcher.data.TaskbarAlignment
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun WinDeskTaskbar(
    state: LauncherUiState,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onWorkspacesClick: () -> Unit,
    onAltTabClick: () -> Unit,
    onAppClick: (AppEntry) -> Unit,
    onQuickSettingsClick: () -> Unit,
    onDiagnosticsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var clockText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var batteryPct by remember { mutableIntStateOf(100) }
    var isCharging by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("MMM d", Locale.getDefault())
        while (true) {
            val now = Date()
            clockText = timeFmt.format(now)
            dateText = dateFmt.format(now)
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            if (intent != null) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                batteryPct = ((level * 100f) / scale).toInt().coerceIn(0, 100)
                val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                    status == BatteryManager.BATTERY_STATUS_FULL
            }
            delay(15_000L)
        }
    }

    val runningKeys = state.currentWorkspace.runningKeys.toSet()
    val taskbarApps = remember(state.pinnedApps, state.currentWorkspace.runningKeys, state.apps) {
        val pinned = state.pinnedApps
        val extraRunning = state.currentWorkspace.runningKeys
            .filter { key -> pinned.none { it.key == key } }
            .mapNotNull { key -> state.apps.firstOrNull { it.key == key } }
        (pinned + extraRunning).take(10)
    }

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f),
        tonalElevation = 10.dp,
        shadowElevation = 14.dp,
        modifier = modifier
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .fillMaxWidth()
            .height(64.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            // Left anchor: Workspace pill when CENTER mode, empty otherwise
            if (state.taskbarAlignment == TaskbarAlignment.CENTER) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
                    onClick = onWorkspacesClick
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Layers,
                            contentDescription = "Workspaces",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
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
                Spacer(Modifier.weight(1f))
            }

            // Core taskbar strip (Start, Search, Workspaces, Alt+Tab, Apps)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                TaskbarIconButton(
                    icon = Icons.Rounded.GridView,
                    contentDescription = "Start Menu",
                    selected = state.activeOverlay == OverlayPanel.START_MENU && !state.focusStartSearch,
                    accent = true,
                    onClick = onStartClick
                )
                TaskbarIconButton(
                    icon = Icons.Rounded.Search,
                    contentDescription = "Search Apps",
                    selected = state.activeOverlay == OverlayPanel.START_MENU && state.focusStartSearch,
                    onClick = onSearchClick
                )
                TaskbarIconButton(
                    icon = Icons.Rounded.Layers,
                    contentDescription = "Virtual Desktops",
                    selected = state.activeOverlay == OverlayPanel.WORKSPACE_SWITCHER,
                    onClick = onWorkspacesClick
                )
                TaskbarIconButton(
                    icon = Icons.Rounded.SwitchAccount,
                    contentDescription = "App Switcher (Alt+Tab)",
                    selected = state.activeOverlay == OverlayPanel.ALT_TAB,
                    onClick = onAltTabClick
                )

                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .width(1.dp)
                        .height(26.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                )

                taskbarApps.forEach { app ->
                    TaskbarAppIcon(
                        entry = app,
                        isRunning = app.key in runningKeys,
                        onClick = { onAppClick(app) }
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // System tray
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TaskbarIconButton(
                    icon = Icons.Rounded.MonitorHeart,
                    contentDescription = "Diagnostics",
                    selected = state.activeOverlay == OverlayPanel.DIAGNOSTICS,
                    onClick = onDiagnosticsClick
                )

                val qsSelected = state.activeOverlay == OverlayPanel.QUICK_SETTINGS
                val qsBg by animateColorAsState(
                    targetValue = if (qsSelected) MaterialTheme.colorScheme.primaryContainer
                    else Color.Transparent,
                    animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                    label = "qsBg"
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(qsBg)
                        .clickable(onClick = onQuickSettingsClick)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Quick Settings",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(16.dp)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            contentDescription = "Battery",
                            tint = if (batteryPct <= 20 && !isCharging) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$batteryPct%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = clockText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TaskbarIconButton(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
    accent: Boolean = false,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val bg by animateColorAsState(
        targetValue = when {
            selected && accent -> MaterialTheme.colorScheme.primary
            selected -> MaterialTheme.colorScheme.primaryContainer
            accent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else -> Color.Transparent
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "tbBtnBg"
    )
    val tint = when {
        selected && accent -> MaterialTheme.colorScheme.onPrimary
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        accent -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.onSurface
    }

    ExpressiveMorphBox(selected = selected, interactionSource = interaction) { shape ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(44.dp)
                .clip(shape)
                .background(bg)
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TaskbarAppIcon(
    entry: AppEntry,
    isRunning: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val indicatorWidth by animateDpAsState(
        targetValue = if (isRunning) 16.dp else 0.dp,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "runIndicator"
    )

    ExpressiveMorphBox(selected = isRunning, interactionSource = interaction) { shape ->
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(46.dp)
                .clip(shape)
                .background(
                    if (isRunning) MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.7f)
                    else Color.Transparent
                )
                .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        ) {
            AppIconImage(entry = entry, size = 30.dp, modifier = Modifier.padding(bottom = if (isRunning) 3.dp else 0.dp))
            if (indicatorWidth > 0.dp) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 3.dp)
                        .width(indicatorWidth)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
            }
        }
    }
}
