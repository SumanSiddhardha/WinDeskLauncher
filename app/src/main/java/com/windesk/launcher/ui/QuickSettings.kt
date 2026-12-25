package com.windesk.launcher.ui

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlignHorizontalCenter
import androidx.compose.material.icons.rounded.AlignHorizontalLeft
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.windesk.launcher.data.LaunchMode
import com.windesk.launcher.data.LauncherUiState
import com.windesk.launcher.data.TaskbarAlignment

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun QuickSettingsOverlay(
    state: LauncherUiState,
    onToggleTaskbarAlignment: () -> Unit,
    onSelectLaunchMode: (LaunchMode) -> Unit,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVol = remember(audioManager) { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }
    var volume by remember {
        mutableFloatStateOf(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVol)
    }

    val currentBrightness = remember(context) {
        runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.SCREEN_BRIGHTNESS) / 255f
        }.getOrDefault(0.6f)
    }

    Surface(
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
        tonalElevation = 12.dp,
        shadowElevation = 20.dp,
        modifier = modifier.width(380.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "Quick Settings",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(Modifier.height(12.dp))

            // Row 1 toggles
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuickTile(
                    title = "Wi-Fi",
                    icon = Icons.Rounded.Wifi,
                    active = true,
                    onClick = { safeStart(context, Intent(Settings.ACTION_WIFI_SETTINGS)) },
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    title = "Bluetooth",
                    icon = Icons.Rounded.Bluetooth,
                    active = false,
                    onClick = { safeStart(context, Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) },
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    title = "Display",
                    icon = Icons.Rounded.DisplaySettings,
                    active = false,
                    onClick = { safeStart(context, Intent(Settings.ACTION_DISPLAY_SETTINGS)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(10.dp))

            // Row 2 toggles
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                QuickTile(
                    title = if (state.taskbarAlignment == TaskbarAlignment.CENTER) "Center Bar" else "Left Bar",
                    icon = if (state.taskbarAlignment == TaskbarAlignment.CENTER) Icons.Rounded.AlignHorizontalCenter else Icons.Rounded.AlignHorizontalLeft,
                    active = true,
                    onClick = onToggleTaskbarAlignment,
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    title = "Diagnostics",
                    icon = Icons.Rounded.MonitorHeart,
                    active = false,
                    onClick = onOpenDiagnostics,
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    title = "Settings",
                    icon = Icons.Rounded.Settings,
                    active = false,
                    onClick = { safeStart(context, Intent(Settings.ACTION_SETTINGS)) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(16.dp))

            // Default window launch mode
            Text(
                text = "App Launch Mode",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                LaunchMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = state.launchMode == mode,
                        onClick = { onSelectLaunchMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = LaunchMode.entries.size),
                        icon = {
                            if (state.launchMode == mode) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        }
                    ) {
                        Text(mode.label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Media volume slider
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(
                    Icons.Rounded.VolumeUp,
                    contentDescription = "Media Volume",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Slider(
                    value = volume,
                    onValueChange = { v ->
                        volume = v
                        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, (v * maxVol).toInt(), 0)
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Brightness readout row (tapping jumps to Display settings)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { safeStart(context, Intent(Settings.ACTION_DISPLAY_SETTINGS)) }
                    .padding(vertical = 4.dp)
            ) {
                Icon(
                    Icons.Rounded.Brightness6,
                    contentDescription = "Display Brightness",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Brightness ${(currentBrightness * 100).toInt()}% (tap to adjust)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = { safeStart(context, Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }) {
                    Text("Developer Options")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun QuickTile(
    title: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (active) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.72f),
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "qtBg"
    )
    val fg = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(68.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(8.dp)
    ) {
        Icon(icon, contentDescription = title, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(6.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = fg,
            maxLines = 1
        )
    }
}

private fun safeStart(context: Context, intent: Intent) {
    runCatching {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
