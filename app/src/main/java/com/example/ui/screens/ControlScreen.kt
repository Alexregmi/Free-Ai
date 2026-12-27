package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ActionLogEntity
import com.example.device.DeviceTelemetry
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeuralIndigo
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ControlScreen(
    telemetry: DeviceTelemetry,
    actionLogs: List<ActionLogEntity>,
    onRefreshTelemetry: () -> Unit,
    onRunAction: (String, JSONObject) -> Unit,
    onClearLogs: () -> Unit
) {
    val context = LocalContext.current
    var permVersion by remember { mutableIntStateOf(0) }

    val multiPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        permVersion++
        onRefreshTelemetry()
    }

    val singlePermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        permVersion++
        onRefreshTelemetry()
    }

    LaunchedEffect(Unit) { onRefreshTelemetry() }

    val hasMic = remember(permVersion) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
    }
    val hasCamera = remember(permVersion) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    val hasLocation = remember(permVersion) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }
    val hasNotif = remember(permVersion) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else true
    }
    val canWriteSettings = remember(permVersion) {
        Settings.System.canWrite(context)
    }

    var mediaSlider by remember(telemetry.mediaVolumePct) { mutableFloatStateOf(telemetry.mediaVolumePct.toFloat()) }
    var ringSlider by remember(telemetry.ringVolumePct) { mutableFloatStateOf(telemetry.ringVolumePct.toFloat()) }

    val ramRatio = if (telemetry.totalRamMb > 0) (telemetry.usedRamMb.toFloat() / telemetry.totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f
    val storageUsed = (telemetry.totalStorageGb - telemetry.freeStorageGb).coerceAtLeast(0.0)
    val storageRatio = if (telemetry.totalStorageGb > 0) (storageUsed / telemetry.totalStorageGb).toFloat().coerceIn(0f, 1f) else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Control Center",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${telemetry.deviceModel} • ${telemetry.androidVersion}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = {
                        permVersion++
                        onRefreshTelemetry()
                    },
                    modifier = Modifier.testTag("refresh_telemetry_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh telemetry",
                        tint = ElectricCyan
                    )
                }
            }
        }

        // Telemetry Hero Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryStatBox(
                            modifier = Modifier.weight(1f),
                            icon = if (telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd,
                            label = "BATTERY",
                            value = "${telemetry.batteryPercent}%",
                            accent = if (telemetry.batteryPercent >= 25) EmeraldPulse else CoralAlert
                        )
                        TelemetryStatBox(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Wifi,
                            label = "NETWORK",
                            value = telemetry.networkLabel,
                            accent = if (telemetry.networkLabel != "Offline") ElectricCyan else AmberSignal
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Memory, contentDescription = null, tint = NeuralIndigo, modifier = Modifier.size(16.dp))
                                Text("Memory (RAM)", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = "${telemetry.usedRamMb} / ${telemetry.totalRamMb} MB",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { ramRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = NeuralIndigo,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Storage, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Text("Internal Storage", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                text = String.format(Locale.US, "%.1f GB free", telemetry.freeStorageGb),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        LinearProgressIndicator(
                            progress = { storageRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp)),
                            color = ElectricCyan,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    }
                }
            }
        }

        // Live Hardware Controls
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "LIVE HARDWARE CONTROLS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (telemetry.flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                            contentDescription = null,
                            tint = if (telemetry.flashlightOn) AmberSignal else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Flashlight / Torch", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = if (!telemetry.hasFlashlight) "No flash hardware detected" else if (telemetry.flashlightOn) "ON" else "OFF",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = telemetry.flashlightOn,
                            onCheckedChange = { enabled ->
                                onRunAction("toggle_flashlight", JSONObject().put("enabled", enabled))
                            },
                            enabled = telemetry.hasFlashlight,
                            modifier = Modifier.testTag("flashlight_switch"),
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF041A24), checkedTrackColor = AmberSignal)
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Media Volume", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${mediaSlider.toInt()}%", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                        }
                        Slider(
                            value = mediaSlider,
                            onValueChange = { mediaSlider = it },
                            onValueChangeFinished = {
                                onRunAction("set_volume", JSONObject().put("stream", "media").put("percent", mediaSlider.toInt()))
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                        )
                    }

                    Column {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Ring Volume", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${ringSlider.toInt()}%", style = MaterialTheme.typography.labelSmall, color = NeuralIndigo)
                        }
                        Slider(
                            value = ringSlider,
                            onValueChange = { ringSlider = it },
                            onValueChangeFinished = {
                                onRunAction("set_volume", JSONObject().put("stream", "ring").put("percent", ringSlider.toInt()))
                            },
                            valueRange = 0f..100f,
                            colors = SliderDefaults.colors(thumbColor = NeuralIndigo, activeTrackColor = NeuralIndigo)
                        )
                    }
                }
            }
        }

        // Permissions & System Access Matrix
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PERMISSIONS & ACCESS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Grant full capabilities for AuraControl",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                val list = mutableListOf(
                                    Manifest.permission.RECORD_AUDIO,
                                    Manifest.permission.CAMERA,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    list.add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                multiPermLauncher.launch(list.toTypedArray())
                            },
                            modifier = Modifier.testTag("grant_all_permissions_button")
                        ) {
                            Text("Grant All", color = ElectricCyan, fontWeight = FontWeight.Bold)
                        }
                    }

                    PermissionRow(
                        icon = Icons.Rounded.Mic,
                        title = "Microphone (Voice AI)",
                        granted = hasMic,
                        onGrant = { singlePermLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        PermissionRow(
                            icon = Icons.Rounded.Notifications,
                            title = "Notifications",
                            granted = hasNotif,
                            onGrant = { singlePermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                        )
                    }
                    PermissionRow(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Camera (Capture & Torch)",
                        granted = hasCamera,
                        onGrant = { singlePermLauncher.launch(Manifest.permission.CAMERA) }
                    )
                    PermissionRow(
                        icon = Icons.Rounded.LocationOn,
                        title = "Coarse Location",
                        granted = hasLocation,
                        onGrant = { singlePermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION) }
                    )
                    PermissionRow(
                        icon = Icons.Rounded.Settings,
                        title = "Modify System Settings",
                        granted = canWriteSettings,
                        actionLabel = "Open",
                        onGrant = { onRunAction("open_settings", JSONObject().put("panel", "write_settings")) }
                    )
                    PermissionRow(
                        icon = Icons.Rounded.AccessibilityNew,
                        title = "System Accessibility Panel",
                        granted = false,
                        actionLabel = "Open",
                        neutralBadge = "SYSTEM",
                        onGrant = { onRunAction("open_settings", JSONObject().put("panel", "accessibility")) }
                    )
                }
            }
        }

        // Quick Actions Grid
        item {
            Text(
                text = "QUICK DEVICE ACTIONS",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.Wifi, "Wi-Fi") {
                        onRunAction("open_settings", JSONObject().put("panel", "wifi"))
                    }
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.Bluetooth, "Bluetooth") {
                        onRunAction("open_settings", JSONObject().put("panel", "bluetooth"))
                    }
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.Alarm, "5m Timer") {
                        onRunAction("set_timer", JSONObject().put("seconds", 300).put("label", "Aura Timer"))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.Vibration, "Vibrate") {
                        onRunAction("vibrate_device", JSONObject().put("durationMs", 250))
                    }
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.VolumeUp, "Speak Test") {
                        onRunAction("speak_aloud", JSONObject().put("text", "AuraControl is online and ready."))
                    }
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.Apps, "List Apps") {
                        onRunAction("list_launchable_apps", JSONObject())
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.ContentPaste, "Read Clip") {
                        onRunAction("read_clipboard", JSONObject())
                    }
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.CameraAlt, "Camera") {
                        onRunAction("open_camera", JSONObject())
                    }
                    QuickActionTile(Modifier.weight(1f), Icons.Rounded.Settings, "App Info") {
                        onRunAction("open_settings", JSONObject().put("panel", "app_info"))
                    }
                }
            }
        }

        // Action Audit Log header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTION AUDIT LOG (${actionLogs.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (actionLogs.isNotEmpty()) {
                    IconButton(onClick = onClearLogs) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Clear audit logs",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        if (actionLogs.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(stringResource(R.string.empty_audit_title), style = MaterialTheme.typography.titleSmall)
                        Text(
                            stringResource(R.string.empty_audit_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(actionLogs.take(25), key = { it.id }) { log ->
                AuditLogItem(log)
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun TelemetryStatBox(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    granted: Boolean,
    actionLabel: String = "Grant",
    neutralBadge: String? = null,
    onGrant: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (granted) EmeraldPulse else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (granted) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = "Granted", tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse)
            }
        } else {
            Surface(
                onClick = onGrant,
                shape = RoundedCornerShape(8.dp),
                color = if (neutralBadge != null) NeuralIndigo.copy(alpha = 0.16f) else ElectricCyan.copy(alpha = 0.16f),
                border = BorderStroke(
                    1.dp,
                    if (neutralBadge != null) NeuralIndigo.copy(alpha = 0.45f) else ElectricCyan.copy(alpha = 0.45f)
                )
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (neutralBadge != null) NeuralIndigo else ElectricCyan,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(76.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = ElectricCyan, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
        }
    }
}

@Composable
private fun AuditLogItem(log: ActionLogEntity) {
    val badgeColor = when (log.status) {
        "EXECUTED" -> EmeraldPulse
        "DENIED" -> AmberSignal
        else -> CoralAlert
    }
    val timeStr = remember(log.timestamp) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(log.timestamp))
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = log.toolName,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = badgeColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = log.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = log.resultText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${log.sourceAgent} • $timeStr",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
