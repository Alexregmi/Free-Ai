package com.example.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sandbox.SandboxAppId
import com.example.sandbox.SandboxStatusBadge
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.viewmodel.VirtualPhoneUiState

@Composable
fun SandboxScreenShareApp(
    uiState: VirtualPhoneUiState,
    onToggleShare: (Boolean) -> Unit,
    onJumpToApp: (SandboxAppId) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Cast, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("Live Screen Share", style = MaterialTheme.typography.titleSmall, color = Color.White)
            }
            Switch(checked = uiState.screenShareActive, onCheckedChange = onToggleShare)
        }

        // Badge
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (uiState.screenShareActive) EmeraldPulse.copy(alpha = 0.16f) else Color(0xFF1F2B44)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = if (uiState.screenShareActive) EmeraldPulse else Color.Gray, modifier = Modifier.size(14.dp))
                Text(
                    text = if (uiState.screenShareActive) "Live Screen Active" else "Mirror Paused",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.screenShareActive) EmeraldPulse else Color.White.copy(alpha = 0.6f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Live Mirror Preview Card
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F182D)),
            border = BorderStroke(1.dp, if (uiState.screenShareActive) ElectricCyan.copy(alpha = 0.6f) else Color(0xFF243454))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (uiState.hasFullControl) "Live AI Activity Mirror" else "Live Phone Viewport",
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
                Text(
                    text = "Latest status: ${uiState.statusBadge.label}",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White
                )
                Text(
                    text = "YouTube queue: ${uiState.selectedVideo.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Text(
                    text = "Browser: ${uiState.browserPage.displayUrl}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.8f)
                )
                Text(
                    text = "Active AI Partner: ${uiState.selectedPersona.displayName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = parseSandboxColor(uiState.selectedPersona.accentHex)
                )
                Text(
                    text = "This mirrors the in-app phone view right here and never records your other Android apps.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.58f)
                )
            }
        }

        Text("Jump to Live App", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.78f))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(SandboxAppId.YOUTUBE, SandboxAppId.X_SOCIAL, SandboxAppId.AI_HUB).forEach { app ->
                val accent = parseSandboxColor(app.accentHex)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clickable { onJumpToApp(app) }
                ) {
                    Column(
                        modifier = Modifier.padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(sandboxAppIcon(app), contentDescription = app.label, tint = accent, modifier = Modifier.size(18.dp))
                        Text(app.shortLabel, style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }
    }
}
