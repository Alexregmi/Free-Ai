package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AiAgentEntity
import com.example.data.ChatMessageEntity
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.CoralContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeuralIndigo
import com.example.viewmodel.CouncilUiState

private enum class CouncilMode(val label: String) {
    SINGLE("Ask 1-on-1"),
    RELAY("AI ↔ AI Relay"),
    BROADCAST("Broadcast")
}

@Composable
fun CouncilScreen(
    agents: List<AiAgentEntity>,
    messages: List<ChatMessageEntity>,
    councilState: CouncilUiState,
    defaultModel: String,
    availableModels: List<String>,
    onAskSingle: (AiAgentEntity, String) -> Unit,
    onStartRelay: (AiAgentEntity, AiAgentEntity, String, Int) -> Unit,
    onStartAutoTalk: (AiAgentEntity, AiAgentEntity, String) -> Unit,
    onBroadcast: (List<AiAgentEntity>, String) -> Unit,
    onStopCouncil: () -> Unit,
    onAddAgent: (
        name: String,
        role: String,
        systemPrompt: String,
        modelName: String,
        accentHex: String
    ) -> Unit,
    onDeleteAgent: (AiAgentEntity) -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit
) {
    var mode by remember { mutableStateOf(CouncilMode.RELAY) }
    var selectedAgentAId by remember(agents) { mutableStateOf(agents.firstOrNull()?.id) }
    var selectedAgentBId by remember(agents) { mutableStateOf(agents.getOrNull(1)?.id ?: agents.firstOrNull()?.id) }
    var relayRounds by remember { mutableIntStateOf(4) }
    var promptText by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }

    val agentA = agents.firstOrNull { it.id == selectedAgentAId } ?: agents.firstOrNull()
    val agentB = agents.firstOrNull { it.id == selectedAgentBId } ?: agents.getOrNull(1) ?: agentA

    val listState = rememberLazyListState()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Multi-AI Council",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${agents.size} agents ready • Sample AI responses (Firebase required for Gemini)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (messages.isNotEmpty()) {
                IconButton(onClick = onClearChat) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear council transcript",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Surface(
                onClick = { showAddDialog = true },
                modifier = Modifier.testTag("add_ai_agent_button"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Add AI",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricCyan
                    )
                }
            }
        }

        // Mode switcher
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CouncilMode.entries.forEach { m ->
                val selected = mode == m
                FilterChip(
                    selected = selected,
                    onClick = { mode = m },
                    modifier = Modifier.weight(1f),
                    label = {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = ElectricCyan
                    )
                )
            }
        }

        // Agent selector strip
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(agents, key = { it.id }) { agent ->
                val accent = parseHexColor(agent.accentHex, ElectricCyan)
                val isA = agent.id == agentA?.id
                val isB = mode == CouncilMode.RELAY && agent.id == agentB?.id
                val isActive = isA || isB || mode == CouncilMode.BROADCAST

                Surface(
                    onClick = {
                        when (mode) {
                            CouncilMode.SINGLE -> selectedAgentAId = agent.id
                            CouncilMode.RELAY -> {
                                if (isA) return@Surface
                                selectedAgentBId = selectedAgentAId
                                selectedAgentAId = agent.id
                            }
                            CouncilMode.BROADCAST -> {}
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isActive) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        if (isA || isB) 1.5.dp else 1.dp,
                        if (isA || isB) accent else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent)
                        )
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = agent.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (mode == CouncilMode.RELAY && (isA || isB)) {
                                    Text(
                                        text = if (isA) "[A]" else "[B]",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = accent
                                    )
                                }
                            }
                            Text(
                                text = if (agent.providerType == AiAgentEntity.PROVIDER_OPENAI_COMPAT) "External AI" else agent.role,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        if (!agent.isBuiltIn) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Delete custom agent",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { onDeleteAgent(agent) }
                            )
                        }
                    }
                }
            }
        }

        // Relay controls bar
        AnimatedVisibility(visible = mode == CouncilMode.RELAY && agentA != null && agentB != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SwapHoriz,
                    contentDescription = null,
                    tint = NeuralIndigo,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "${agentA?.name} ↔ ${agentB?.name}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                listOf(2, 4, 6).forEach { count ->
                    Surface(
                        onClick = { relayRounds = count },
                        shape = RoundedCornerShape(8.dp),
                        color = if (relayRounds == count) NeuralIndigo.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, if (relayRounds == count) NeuralIndigo else MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = "${count}t",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (relayRounds == count) NeuralIndigo else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Transcript
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = NeuralIndigo.copy(alpha = 0.14f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Forum,
                                    contentDescription = null,
                                    tint = NeuralIndigo,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.empty_council_title),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.empty_council_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                if (agentA != null && agentB != null) {
                                    onStartAutoTalk(
                                        agentA,
                                        agentB,
                                        "Collaborate autonomously on smart phone automation, screen context awareness, and battery optimization."
                                    )
                                }
                            },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("start_auto_talk_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Start Continuous Auto-Talk")
                        }
                    }
                }
            } else {
                items(messages, key = { it.id }) { msg ->
                    val accent = parseHexColor(msg.accentHex, ElectricCyan)
                    val isUser = msg.senderRole == "user"
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, accent.copy(alpha = if (isUser) 0.45f else 0.28f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Text(
                                    text = msg.senderName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = accent
                                )
                            }
                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            if (councilState.isRunning) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, NeuralIndigo.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = NeuralIndigo
                            )
                            Text(
                                text = councilState.statusNote ?: "AI Council running…",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onStopCouncil) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Stop", color = CoralAlert)
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(visible = councilState.error != null) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(12.dp),
                color = CoralContainer
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(councilState.error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = CoralAlert, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismissError) {
                        Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = CoralAlert, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Mission input bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = promptText,
                onValueChange = { promptText = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("council_input"),
                placeholder = {
                    Text(
                        text = when (mode) {
                            CouncilMode.SINGLE -> "Ask ${agentA?.name ?: "agent"}…"
                            CouncilMode.RELAY -> "Enter mission for AI-to-AI talk…"
                            CouncilMode.BROADCAST -> "Broadcast to all agents…"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                maxLines = 3,
                shape = RoundedCornerShape(20.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = NeuralIndigo,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                )
            )
            Surface(
                onClick = {
                    if (councilState.isRunning) {
                        onStopCouncil()
                    } else if (promptText.isNotBlank()) {
                        when (mode) {
                            CouncilMode.SINGLE -> agentA?.let { onAskSingle(it, promptText) }
                            CouncilMode.RELAY -> if (agentA != null && agentB != null) {
                                onStartRelay(agentA, agentB, promptText, relayRounds)
                            }
                            CouncilMode.BROADCAST -> onBroadcast(agents, promptText)
                        }
                        promptText = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("council_send_button"),
                shape = CircleShape,
                color = if (councilState.isRunning) CoralAlert else NeuralIndigo
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (councilState.isRunning) Icons.Rounded.Stop else Icons.AutoMirrored.Rounded.Send,
                        contentDescription = if (councilState.isRunning) "Stop" else "Start",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddAiAgentDialog(
            defaultModel = defaultModel,
            availableModels = availableModels,
            onDismiss = { showAddDialog = false },
            onSave = { name, role, sysPrompt, model, accent ->
                onAddAgent(name, role, sysPrompt, model, accent)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun AddAiAgentDialog(
    defaultModel: String,
    availableModels: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("") }
    var systemPrompt by remember { mutableStateOf("") }
    var modelName by remember { mutableStateOf(defaultModel) }
    val palette = listOf("#22D3EE", "#818CF8", "#34D399", "#FBBF24", "#FB7185")
    var selectedHex by remember { mutableStateOf(palette[1]) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add AI Agent Persona") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Agent Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Role / Specialty") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = systemPrompt,
                    onValueChange = { systemPrompt = it },
                    label = { Text("System Prompt / Personality") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    palette.forEach { hex ->
                        val c = parseHexColor(hex, ElectricCyan)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(c)
                                .clickable { selectedHex = hex },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedHex == hex) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, role, systemPrompt, modelName, selectedHex)
                },
                enabled = name.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF041A24))
            ) {
                Text("Save Agent", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun parseHexColor(hex: String, fallback: Color): Color =
    runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(fallback)
