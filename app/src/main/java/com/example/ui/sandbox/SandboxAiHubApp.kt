package com.example.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sandbox.AiHubMessage
import com.example.sandbox.SandboxCatalog
import com.example.sandbox.SandboxPersona
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan

@Composable
fun SandboxAiHubApp(
    personas: List<SandboxPersona>,
    selectedPersona: SandboxPersona,
    messages: List<AiHubMessage>,
    speakAloud: Boolean,
    onSelectPersona: (String) -> Unit,
    onToggleSpeakAloud: (Boolean) -> Unit,
    onTriggerDebate: () -> Unit,
    onTriggerLiveFactDebate: () -> Unit,
    onSendMessage: (String) -> Unit,
    onSaveToNotes: () -> Unit,
    onCreatePersona: (name: String, role: String, style: String, prompt: String, accentHex: String, pitch: Float, rate: Float) -> Unit,
    onDeletePersona: (String) -> Unit,
    onPreviewVoice: (name: String, style: String, pitch: Float, rate: Float) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(messages, selectedPersona.id) {
        messages.filter { it.personaId == selectedPersona.id }
    }
    val personaColor = parseSandboxColor(selectedPersona.accentHex)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI-to-AI Chat Hub", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(
                        text = "${selectedPersona.role} • ${selectedPersona.personalityStyle}",
                        style = MaterialTheme.typography.labelSmall,
                        color = personaColor
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { showCreateDialog = true },
                        modifier = Modifier.testTag("ai_hub_create_persona_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Create custom AI persona",
                            tint = ElectricCyan
                        )
                    }
                    IconButton(onClick = onSaveToNotes) {
                        Icon(
                            imageVector = Icons.Rounded.BookmarkAdd,
                            contentDescription = "Save AI chat to Notes",
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (!selectedPersona.isBuiltIn) {
                        IconButton(onClick = { onDeletePersona(selectedPersona.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete custom AI",
                                tint = CoralAlert,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Persona Tabs
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                personas.forEach { persona ->
                    val accent = parseSandboxColor(persona.accentHex)
                    FilterChip(
                        selected = persona.id == selectedPersona.id,
                        onClick = { onSelectPersona(persona.id) },
                        label = { Text(persona.displayName, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = accent.copy(alpha = 0.24f),
                            selectedLabelColor = accent
                        )
                    )
                }
            }

            // Debate & Distinct-Voice Aloud Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                    Text("Voice aloud", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    Switch(checked = speakAloud, onCheckedChange = onToggleSpeakAloud)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = onTriggerLiveFactDebate,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("ai_hub_live_fact_button")
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = "Debate live web fact", tint = ElectricCyan, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Live Fact", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                    Button(
                        onClick = onTriggerDebate,
                        colors = ButtonDefaults.buttonColors(containerColor = personaColor, contentColor = Color(0xFF07111A)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Debate", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(filtered, key = { it.id }) { msg ->
                val isUser = msg.isFromUser
                val bubbleColor = when {
                    isUser -> Color(0xFF0E3228)
                    msg.isFromMainAi -> Color(0xFF0D2838)
                    else -> Color(0xFF141D33)
                }
                val senderColor = when {
                    isUser -> Color(0xFF34D399)
                    msg.isFromMainAi -> ElectricCyan
                    else -> personaColor
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = bubbleColor,
                        border = BorderStroke(1.dp, senderColor.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(0.92f)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = senderColor, fontWeight = FontWeight.Bold)
                            Text(msg.text, style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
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
                placeholder = { Text("Ask ${selectedPersona.displayName}…", style = MaterialTheme.typography.bodySmall) },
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

    if (showCreateDialog) {
        CreateCustomPersonaDialog(
            onDismiss = { showCreateDialog = false },
            onPreviewVoice = onPreviewVoice,
            onCreate = { name, role, style, prompt, accent, pitch, rate ->
                onCreatePersona(name, role, style, prompt, accent, pitch, rate)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun CreateCustomPersonaDialog(
    onDismiss: () -> Unit,
    onPreviewVoice: (String, String, Float, Float) -> Unit,
    onCreate: (String, String, String, String, String, Float, Float) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var style by remember { mutableStateOf(SandboxCatalog.personalityStyleOptions.first()) }
    var prompt by remember { mutableStateOf("") }
    var accentHex by remember { mutableStateOf(SandboxCatalog.personaAccentOptions.first()) }
    var pitch by remember { mutableFloatStateOf(1.05f) }
    var rate by remember { mutableFloatStateOf(1.02f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Custom AI Persona") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("AI Name") },
                    placeholder = { Text("e.g., Atlas, Sage, Spark") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role / Specialty") },
                    placeholder = { Text("e.g., Science Coach") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Personality Style:", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SandboxCatalog.personalityStyleOptions.forEach { option ->
                        FilterChip(
                            selected = style == option,
                            onClick = { style = option },
                            label = { Text(option) }
                        )
                    }
                }
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it },
                    label = { Text("Personality Note (optional)") },
                    placeholder = { Text("How should it think or reply?") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Accent Color:", style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    SandboxCatalog.personaAccentOptions.forEach { hex ->
                        val color = parseSandboxColor(hex)
                        val selected = hex == accentHex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { accentHex = hex }
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = color,
                                border = BorderStroke(if (selected) 3.dp else 0.dp, Color.White),
                                modifier = Modifier.size(30.dp)
                            ) { Box(Modifier.fillMaxSize()) }
                        }
                    }
                }
                Text("Voice Pitch: ${"%.2f".format(pitch)}x", style = MaterialTheme.typography.labelSmall)
                Slider(value = pitch, onValueChange = { pitch = it }, valueRange = 0.65f..1.45f)
                Text("Voice Speed: ${"%.2f".format(rate)}x", style = MaterialTheme.typography.labelSmall)
                Slider(value = rate, onValueChange = { rate = it }, valueRange = 0.70f..1.50f)

                OutlinedButton(
                    onClick = { onPreviewVoice(name, style, pitch, rate) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preview Voice")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, role, style, prompt, accentHex, pitch, rate) },
                enabled = name.isNotBlank()
            ) {
                Text("Create AI")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
