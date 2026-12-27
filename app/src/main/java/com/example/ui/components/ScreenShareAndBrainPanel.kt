package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.media.projection.MediaProjectionManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoMode
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.StopScreenShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.AutonomyGrants
import com.example.device.ScreenCaptureService
import com.example.device.ScreenShareState
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeuralIndigo

@Composable
fun ScreenShareAndBrainPanel(
    screenShareState: ScreenShareState,
    autonomyGrants: AutonomyGrants,
    isBrainRunning: Boolean,
    brainStatus: String?,
    onStartBrain: () -> Unit,
    onStopBrain: () -> Unit,
    onUpdateGrants: ((AutonomyGrants) -> AutonomyGrants) -> Unit,
    onGrantAll: () -> Unit,
    onRevokeAll: () -> Unit
) {
    val context = LocalContext.current
    var expanded by remember { mutableStateOf(false) }

    val captureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            ScreenCaptureService.start(context, result.resultCode, result.data!!)
        }
    }

    fun launchScreenShare() {
        val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
        if (mpm != null) {
            captureLauncher.launch(mpm.createScreenCaptureIntent())
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            when {
                isBrainRunning -> EmeraldPulse.copy(alpha = 0.55f)
                screenShareState.isSharing -> ElectricCyan.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Compact action strip: Screen Share + AI Brain + Expand Permissions
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Screen Share button
                OutlinedButton(
                    onClick = {
                        if (screenShareState.isSharing) ScreenCaptureService.stop(context)
                        else launchScreenShare()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("screen_share_toggle_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (screenShareState.isSharing) CoralAlert.copy(alpha = 0.6f) else ElectricCyan.copy(alpha = 0.5f)
                    )
                ) {
                    Icon(
                        imageVector = if (screenShareState.isSharing) Icons.Rounded.StopScreenShare else Icons.Rounded.Cast,
                        contentDescription = null,
                        tint = if (screenShareState.isSharing) CoralAlert else ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (screenShareState.isSharing) "Stop Share" else "Share Screen",
                        color = if (screenShareState.isSharing) CoralAlert else ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                // Autonomous AI Brain button
                Button(
                    onClick = {
                        if (isBrainRunning) onStopBrain() else onStartBrain()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("autonomous_brain_toggle_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isBrainRunning) CoralAlert else EmeraldPulse,
                        contentColor = if (isBrainRunning) Color.White else Color(0xFF042218)
                    )
                ) {
                    Icon(
                        imageVector = if (isBrainRunning) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isBrainRunning) "Stop Brain" else "AI Brain",
                        maxLines = 1,
                        fontWeight = FontWeight.Bold
                    )
                }

                IconButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("expand_autonomy_permissions_button")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = "Toggle autonomy permissions",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Live status line
            if (isBrainRunning || screenShareState.isSharing) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (isBrainRunning) EmeraldPulse else ElectricCyan)
                    )
                    Text(
                        text = when {
                            isBrainRunning && !brainStatus.isNullOrBlank() -> brainStatus
                            screenShareState.isSharing -> "Live screen share active • ${screenShareState.frameCount} frame(s) captured"
                            else -> "AI Brain running autonomously"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (screenShareState.isSharing) {
                        IconButton(onClick = { ScreenCaptureService.requestFreshFrame() }) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Capture screen frame now",
                                tint = ElectricCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Live Screen Share Thumbnail Preview
            AnimatedVisibility(visible = screenShareState.latestFrame != null && screenShareState.isSharing) {
                screenShareState.latestFrame?.let { bmp ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black)
                    ) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Live screen share preview",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxWidth().height(112.dp)
                        )
                        Surface(
                            modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = ElectricCyan.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = "LIVE • ${screenShareState.width}x${screenShareState.height}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF041A24),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // Expandable User-Granted Autonomy Permissions Panel
            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = NeuralIndigo,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AI AUTONOMY PERMISSIONS",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeuralIndigo,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onGrantAll) {
                            Text("Grant All", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = onRevokeAll) {
                            Text("Pause All", color = CoralAlert, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    GrantToggleRow("Telemetry & Status", autonomyGrants.allowTelemetry) { v ->
                        onUpdateGrants { it.copy(allowTelemetry = v) }
                    }
                    GrantToggleRow("Hardware (Torch, Volume, Vibrate)", autonomyGrants.allowHardware) { v ->
                        onUpdateGrants { it.copy(allowHardware = v) }
                    }
                    GrantToggleRow("Screen Share Inspection", autonomyGrants.allowScreenShare) { v ->
                        onUpdateGrants { it.copy(allowScreenShare = v) }
                    }
                    GrantToggleRow("Web Search Actions", autonomyGrants.allowWebSearch) { v ->
                        onUpdateGrants { it.copy(allowWebSearch = v) }
                    }
                    GrantToggleRow("Apps, Timers & Settings", autonomyGrants.allowAppsAndSettings) { v ->
                        onUpdateGrants { it.copy(allowAppsAndSettings = v) }
                    }
                    GrantToggleRow("Autonomous AI-to-AI Talk", autonomyGrants.allowAutonomousAiTalk) { v ->
                        onUpdateGrants { it.copy(allowAutonomousAiTalk = v) }
                    }

                    Row(
                        modifier = Modifier.padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.AutoMode, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
                        Text(
                            text = "AI Brain only runs actions whose permission switch is ON.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GrantToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF041A24), checkedTrackColor = ElectricCyan)
        )
    }
}
