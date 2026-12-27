package com.example.ui.sandbox

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.companion.VoiceEngineUiState
import com.example.companion.VoiceState
import com.example.data.ChatMessageEntity
import com.example.ui.components.VoiceStateBadge
import com.example.ui.components.VoiceVisualizer
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.OnElectricCyan

@Composable
fun SandboxVoiceApp(
    voiceState: VoiceEngineUiState,
    messages: List<ChatMessageEntity>,
    onToggleMute: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSendMessage: (String) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartListening()
    }

    fun onMicTap() {
        if (voiceState.voiceState == VoiceState.LISTENING) {
            onStopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) onStartListening() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Voice Chat", style = MaterialTheme.typography.titleSmall, color = Color(0xFFF472B6))
                VoiceStateBadge(voiceState = voiceState.voiceState)
            }
            VoiceVisualizer(voiceState = voiceState.voiceState, barCount = 18)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val listening = voiceState.voiceState == VoiceState.LISTENING
                Button(
                    onClick = ::onMicTap,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (listening) CoralAlert else ElectricCyan,
                        contentColor = if (listening) Color(0xFF28060E) else OnElectricCyan
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                ) {
                    Icon(if (listening) Icons.Rounded.MicOff else Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(if (listening) " Stop" else " Talk", fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onToggleMute,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Icon(if (voiceState.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isUser = msg.senderRole == "User"
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isUser) EmeraldPulse.copy(alpha = 0.14f) else Color(0xFF10192E),
                    border = BorderStroke(1.dp, if (isUser) EmeraldPulse.copy(alpha = 0.4f) else Color(0xFF233252)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = if (isUser) EmeraldPulse else ElectricCyan, fontWeight = FontWeight.Bold)
                        Text(msg.text, style = MaterialTheme.typography.bodySmall, color = Color.White)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0B1220))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Say or nudge AI…", style = MaterialTheme.typography.bodySmall) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = {
                    if (draft.isNotBlank()) {
                        onSendMessage(draft)
                        draft = ""
                    }
                }
            ) {
                Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = ElectricCyan)
            }
        }
    }
}
