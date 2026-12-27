package com.example.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRepository
import com.example.ai.AiToolDecision
import com.example.ai.AutonomyGrants
import com.example.ai.PlaceholderAiRepository
import com.example.data.ActionLogEntity
import com.example.data.AiAgentEntity
import com.example.data.AuraDatabase
import com.example.data.AuraRepository
import com.example.data.ChatMessageEntity
import com.example.device.DeviceActionExecutor
import com.example.device.DeviceTelemetry
import com.example.device.ScreenCaptureService
import com.example.device.ScreenShareState
import com.example.security.SecureKeyVault
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.json.JSONObject

data class PendingToolAction(
    val id: Long,
    val request: AiToolDecision,
    val summary: String
)

data class AppSettingsState(
    val isLiveGeminiEnabled: Boolean = false,
    val aiStatusLabel: String = "Sample AI Mode • Live Gemini requires Firebase",
    val availableModels: List<String> = emptyList(),
    val selectedModel: String = "",
    val autoExecuteActions: Boolean = true,
    val voiceReplyEnabled: Boolean = false,
    val darkThemeEnabled: Boolean = true
)

data class CommanderUiState(
    val isThinking: Boolean = false,
    val activeStatus: String? = null,
    val error: String? = null,
    val pendingActions: List<PendingToolAction> = emptyList()
)

data class CouncilUiState(
    val isRunning: Boolean = false,
    val activeAgentName: String? = null,
    val error: String? = null,
    val statusNote: String? = null
)

class AuraViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository: AiRepository = PlaceholderAiRepository()
    private val prefs = SecureKeyVault(application)
    private val db = AuraDatabase.getInstance(application)
    private val repository = AuraRepository(db.auraDao())
    val executor = DeviceActionExecutor(application)

    private var councilJob: Job? = null
    private var brainJob: Job? = null

    val screenShareState: StateFlow<ScreenShareState> = ScreenCaptureService.state

    private val _autonomyGrants = MutableStateFlow(AutonomyGrants())
    val autonomyGrants: StateFlow<AutonomyGrants> = _autonomyGrants.asStateFlow()

    private val _isBrainRunning = MutableStateFlow(false)
    val isBrainRunning: StateFlow<Boolean> = _isBrainRunning.asStateFlow()

    private val _brainStatus = MutableStateFlow<String?>(null)
    val brainStatus: StateFlow<String?> = _brainStatus.asStateFlow()

    val commanderMessages: StateFlow<List<ChatMessageEntity>> =
        repository.observeMessages(THREAD_COMMANDER)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val councilMessages: StateFlow<List<ChatMessageEntity>> =
        repository.observeMessages(THREAD_COUNCIL)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val agents: StateFlow<List<AiAgentEntity>> =
        repository.agents
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val actionLogs: StateFlow<List<ActionLogEntity>> =
        repository.actionLogs
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _settingsState = MutableStateFlow(
        AppSettingsState(
            isLiveGeminiEnabled = aiRepository.isLiveGeminiEnabled,
            aiStatusLabel = aiRepository.statusLabel,
            availableModels = aiRepository.availableModels,
            selectedModel = aiRepository.availableModels.firstOrNull().orEmpty(),
            autoExecuteActions = prefs.autoExecuteActions,
            voiceReplyEnabled = prefs.voiceReplyEnabled,
            darkThemeEnabled = prefs.darkThemeEnabled
        )
    )
    val settingsState: StateFlow<AppSettingsState> = _settingsState.asStateFlow()

    private val _commanderState = MutableStateFlow(CommanderUiState())
    val commanderState: StateFlow<CommanderUiState> = _commanderState.asStateFlow()

    private val _councilState = MutableStateFlow(CouncilUiState())
    val councilState: StateFlow<CouncilUiState> = _councilState.asStateFlow()

    private val _telemetry = MutableStateFlow(executor.readTelemetry())
    val telemetry: StateFlow<DeviceTelemetry> = _telemetry.asStateFlow()

    init {
        viewModelScope.launch {
            repository.seedBuiltInAgentsIfEmpty(
                aiRepository.availableModels.firstOrNull().orEmpty()
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        brainJob?.cancel()
        councilJob?.cancel()
        executor.release()
    }

    fun updateAutonomyGrants(transform: (AutonomyGrants) -> AutonomyGrants) {
        _autonomyGrants.update(transform)
    }

    fun grantAllAutonomy() {
        _autonomyGrants.value = AutonomyGrants(
            allowTelemetry = true,
            allowHardware = true,
            allowScreenShare = true,
            allowWebSearch = true,
            allowAppsAndSettings = true,
            allowAutonomousAiTalk = true
        )
    }

    fun revokeAllAutonomy() {
        stopAutonomousBrain()
        _autonomyGrants.value = AutonomyGrants(
            allowTelemetry = false,
            allowHardware = false,
            allowScreenShare = false,
            allowWebSearch = false,
            allowAppsAndSettings = false,
            allowAutonomousAiTalk = false
        )
    }

    fun startAutonomousBrain() {
        if (brainJob?.isActive == true) return
        _isBrainRunning.value = true
        _brainStatus.value = "AI Brain active — observing & planning…"
        brainJob = viewModelScope.launch {
            var step = 0
            try {
                while (_isBrainRunning.value) {
                    refreshTelemetry()
                    val t = _telemetry.value
                    val ss = screenShareState.value
                    val grants = _autonomyGrants.value

                    val decision = aiRepository.planAutonomousStep(
                        stepIndex = step,
                        telemetry = t,
                        screenShareActive = ss.isSharing,
                        screenFrameCount = ss.frameCount,
                        grants = grants
                    ).getOrNull()

                    if (decision != null) {
                        _brainStatus.value = decision.thought
                        var actionSummary: String? = null

                        decision.toolCall?.let { call ->
                            val execResult = executor.execute(call.name, call.argsJson)
                            repository.logAction(
                                ActionLogEntity(
                                    toolName = call.name,
                                    argsJson = call.argsJson.toString(),
                                    status = if (execResult.success) "EXECUTED" else "FAILED",
                                    resultText = execResult.message,
                                    sourceAgent = "Autonomous AI Brain"
                                )
                            )
                            actionSummary = "${call.name}: ${execResult.message}"
                            refreshTelemetry()
                        }

                        repository.addMessage(
                            ChatMessageEntity(
                                threadId = THREAD_COMMANDER,
                                senderName = "AI Brain • Autonomous",
                                senderRole = "assistant",
                                accentHex = "#34D399",
                                text = decision.thought,
                                actionSummary = actionSummary
                            )
                        )

                        if (decision.triggerAiDialogue && grants.allowAutonomousAiTalk) {
                            val list = agents.value
                            if (list.size >= 2) {
                                runSilentAiPairTurn(list[0], list[1], decision.dialogueTopic)
                            }
                        }

                        if (prefs.voiceReplyEnabled && decision.spokenSummary.isNotBlank()) {
                            executor.speak(decision.spokenSummary)
                        }
                    }

                    step++
                    delay(4500L)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _isBrainRunning.value = false
                _brainStatus.value = null
            }
        }
    }

    fun stopAutonomousBrain() {
        brainJob?.cancel()
        brainJob = null
        _isBrainRunning.value = false
        _brainStatus.value = null
    }

    private suspend fun runSilentAiPairTurn(
        agentA: AiAgentEntity,
        agentB: AiAgentEntity,
        topic: String
    ) {
        aiRepository.generateAgentReply(agentA, topic, "").onSuccess { textA ->
            repository.addMessage(
                ChatMessageEntity(
                    threadId = THREAD_COUNCIL,
                    senderName = "${agentA.name} → ${agentB.name} (Auto)",
                    senderRole = "agent",
                    accentHex = agentA.accentHex,
                    text = textA
                )
            )
            aiRepository.generateAgentReply(agentB, topic, textA).onSuccess { textB ->
                repository.addMessage(
                    ChatMessageEntity(
                        threadId = THREAD_COUNCIL,
                        senderName = "${agentB.name} → ${agentA.name} (Auto)",
                        senderRole = "agent",
                        accentHex = agentB.accentHex,
                        text = textB
                    )
                )
            }
        }
    }

    fun searchWeb(query: String) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return
        if (!_autonomyGrants.value.allowWebSearch) {
            _commanderState.update { it.copy(error = "Enable Web Search permission first to launch searches.") }
            return
        }
        runQuickDeviceAction(
            toolName = "web_search",
            args = JSONObject().put("query", cleaned),
            source = "AI Search"
        )
    }

    fun startAutoTalkLoop(agentA: AiAgentEntity, agentB: AiAgentEntity, topic: String) {
        val mission = topic.trim().ifBlank { "Discuss smart Android automation, live screen context, and battery savings." }
        councilJob?.cancel()
        councilJob = viewModelScope.launch {
            _councilState.update { it.copy(isRunning = true, error = null) }
            repository.addMessage(
                ChatMessageEntity(
                    threadId = THREAD_COUNCIL,
                    senderName = "Autonomous AI Talk",
                    senderRole = "user",
                    accentHex = "#22D3EE",
                    text = "${agentA.name} ↔ ${agentB.name} (Continuous Auto-Talk)\nTopic: $mission"
                )
            )
            var turn = 0
            val transcript = mutableListOf<String>()
            try {
                while (true) {
                    val speaker = if (turn % 2 == 0) agentA else agentB
                    val listener = if (turn % 2 == 0) agentB else agentA
                    _councilState.update {
                        it.copy(
                            activeAgentName = speaker.name,
                            statusNote = "Auto-Talk Turn ${turn + 1} • ${speaker.name} → ${listener.name}"
                        )
                    }
                    aiRepository.generateAgentReply(
                        agent = speaker,
                        prompt = mission,
                        contextTranscript = transcript.takeLast(4).joinToString("\n")
                    ).onSuccess { text ->
                        transcript.add("${speaker.name}: $text")
                        repository.addMessage(
                            ChatMessageEntity(
                                threadId = THREAD_COUNCIL,
                                senderName = "${speaker.name} → ${listener.name}",
                                senderRole = "agent",
                                accentHex = speaker.accentHex,
                                text = text
                            )
                        )
                        if (prefs.voiceReplyEnabled) executor.speak(text)
                    }
                    turn++
                    delay(3200L)
                }
            } catch (e: CancellationException) {
                throw e
            } finally {
                _councilState.update { it.copy(isRunning = false, activeAgentName = null, statusNote = null) }
            }
        }
    }

    fun selectModel(model: String) {
        prefs.selectedModel = model
        _settingsState.update { it.copy(selectedModel = model) }
    }

    fun setAutoExecute(enabled: Boolean) {
        prefs.autoExecuteActions = enabled
        _settingsState.update { it.copy(autoExecuteActions = enabled) }
    }

    fun setVoiceReply(enabled: Boolean) {
        prefs.voiceReplyEnabled = enabled
        _settingsState.update { it.copy(voiceReplyEnabled = enabled) }
    }

    fun setDarkTheme(enabled: Boolean) {
        prefs.darkThemeEnabled = enabled
        _settingsState.update { it.copy(darkThemeEnabled = enabled) }
    }

    fun refreshTelemetry() {
        _telemetry.value = executor.readTelemetry()
    }

    fun runQuickDeviceAction(
        toolName: String,
        args: JSONObject = JSONObject(),
        source: String = "Quick Control"
    ) {
        viewModelScope.launch {
            val result = executor.execute(toolName, args)
            repository.logAction(
                ActionLogEntity(
                    toolName = toolName,
                    argsJson = args.toString(),
                    status = if (result.success) "EXECUTED" else "FAILED",
                    resultText = result.message,
                    sourceAgent = source
                )
            )
            refreshTelemetry()
        }
    }

    fun sendCommanderMessage(promptText: String, imageUri: Uri? = null) {
        val cleaned = promptText.trim()
        if (cleaned.isEmpty() && imageUri == null) return
        val displayPrompt = cleaned.ifEmpty { "Analyze this attached image." }

        viewModelScope.launch {
            _commanderState.update {
                it.copy(isThinking = true, activeStatus = "Processing command…", error = null)
            }
            repository.addMessage(
                ChatMessageEntity(
                    threadId = THREAD_COMMANDER,
                    senderName = "You",
                    senderRole = "user",
                    accentHex = "#22D3EE",
                    text = displayPrompt,
                    imageUri = imageUri?.toString()
                )
            )

            try {
                val result = aiRepository.generateCommanderReply(
                    prompt = displayPrompt,
                    hasImage = imageUri != null,
                    model = _settingsState.value.selectedModel
                )
                result.onSuccess { response ->
                    if (response.toolCalls.isEmpty()) {
                        repository.addMessage(
                            ChatMessageEntity(
                                threadId = THREAD_COMMANDER,
                                senderName = "AuraControl (Sample AI)",
                                senderRole = "assistant",
                                accentHex = "#818CF8",
                                text = response.text
                            )
                        )
                        if (prefs.voiceReplyEnabled) executor.speak(response.text)
                        _commanderState.update { it.copy(isThinking = false, activeStatus = null) }
                    } else if (!prefs.autoExecuteActions) {
                        val pending = response.toolCalls.mapIndexed { idx, call ->
                            PendingToolAction(
                                id = System.currentTimeMillis() + idx,
                                request = call,
                                summary = describeToolCall(call)
                            )
                        }
                        repository.addMessage(
                            ChatMessageEntity(
                                threadId = THREAD_COMMANDER,
                                senderName = "AuraControl (Sample AI)",
                                senderRole = "assistant",
                                accentHex = "#818CF8",
                                text = response.text
                            )
                        )
                        _commanderState.update {
                            it.copy(
                                isThinking = false,
                                activeStatus = null,
                                pendingActions = it.pendingActions + pending
                            )
                        }
                    } else {
                        val summaryLines = mutableListOf<String>()
                        for (call in response.toolCalls) {
                            _commanderState.update { it.copy(activeStatus = "Executing ${call.name}…") }
                            val execResult = executor.execute(call.name, call.argsJson)
                            repository.logAction(
                                ActionLogEntity(
                                    toolName = call.name,
                                    argsJson = call.argsJson.toString(),
                                    status = if (execResult.success) "EXECUTED" else "FAILED",
                                    resultText = execResult.message,
                                    sourceAgent = "Local Command Engine"
                                )
                            )
                            summaryLines.add("${call.name}: ${execResult.message}")
                        }
                        refreshTelemetry()
                        val fullText = buildString {
                            append(response.text)
                            if (summaryLines.isNotEmpty()) {
                                append("\n\n")
                                append(summaryLines.joinToString("\n"))
                            }
                        }
                        repository.addMessage(
                            ChatMessageEntity(
                                threadId = THREAD_COMMANDER,
                                senderName = "AuraControl",
                                senderRole = "assistant",
                                accentHex = "#34D399",
                                text = fullText,
                                actionSummary = summaryLines.joinToString(" | ")
                            )
                        )
                        if (prefs.voiceReplyEnabled) executor.speak(summaryLines.joinToString(". "))
                        _commanderState.update { it.copy(isThinking = false, activeStatus = null) }
                    }
                }.onFailure { err ->
                    _commanderState.update {
                        it.copy(
                            isThinking = false,
                            activeStatus = null,
                            error = err.localizedMessage ?: "Command failed."
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _commanderState.update {
                    it.copy(
                        isThinking = false,
                        activeStatus = null,
                        error = e.localizedMessage ?: "Unexpected error."
                    )
                }
            }
        }
    }

    fun approvePendingAction(pending: PendingToolAction) {
        viewModelScope.launch {
            _commanderState.update {
                it.copy(
                    pendingActions = it.pendingActions.filterNot { item -> item.id == pending.id },
                    activeStatus = "Executing ${pending.request.name}…"
                )
            }
            val result = executor.execute(pending.request.name, pending.request.argsJson)
            repository.logAction(
                ActionLogEntity(
                    toolName = pending.request.name,
                    argsJson = pending.request.argsJson.toString(),
                    status = if (result.success) "EXECUTED" else "FAILED",
                    resultText = result.message,
                    sourceAgent = "Approved Action"
                )
            )
            repository.addMessage(
                ChatMessageEntity(
                    threadId = THREAD_COMMANDER,
                    senderName = "Device Control",
                    senderRole = "system",
                    accentHex = if (result.success) "#34D399" else "#FB7185",
                    text = result.message,
                    actionSummary = "${pending.request.name} • ${if (result.success) "OK" else "FAILED"}"
                )
            )
            refreshTelemetry()
            _commanderState.update { it.copy(activeStatus = null) }
        }
    }

    fun denyPendingAction(pending: PendingToolAction) {
        viewModelScope.launch {
            _commanderState.update {
                it.copy(pendingActions = it.pendingActions.filterNot { item -> item.id == pending.id })
            }
            repository.logAction(
                ActionLogEntity(
                    toolName = pending.request.name,
                    argsJson = pending.request.argsJson.toString(),
                    status = "DENIED",
                    resultText = "Denied by user.",
                    sourceAgent = "AuraControl"
                )
            )
        }
    }

    fun clearCommanderChat() {
        viewModelScope.launch { repository.clearThread(THREAD_COMMANDER) }
    }

    fun clearCouncilChat() {
        viewModelScope.launch { repository.clearThread(THREAD_COUNCIL) }
    }

    fun clearAuditLogs() {
        viewModelScope.launch { repository.clearLogs() }
    }

    fun dismissCommanderError() {
        _commanderState.update { it.copy(error = null) }
    }

    fun dismissCouncilError() {
        _councilState.update { it.copy(error = null) }
    }

    fun addCustomAgent(
        name: String,
        role: String,
        systemPrompt: String,
        modelName: String,
        accentHex: String
    ) {
        viewModelScope.launch {
            repository.addAgent(
                AiAgentEntity(
                    name = name.trim().ifBlank { "Custom AI" },
                    role = role.trim().ifBlank { "Specialist" },
                    systemPrompt = systemPrompt.trim().ifBlank { "You are a helpful AI specialist." },
                    modelName = modelName.trim().ifBlank { "Sample Persona" },
                    accentHex = accentHex,
                    providerType = AiAgentEntity.PROVIDER_GEMINI,
                    isBuiltIn = false
                )
            )
        }
    }

    fun deleteCustomAgent(agent: AiAgentEntity) {
        if (agent.isBuiltIn) return
        viewModelScope.launch { repository.deleteCustomAgent(agent.id) }
    }

    fun askSingleAgent(agent: AiAgentEntity, prompt: String) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty()) return
        councilJob?.cancel()
        councilJob = viewModelScope.launch {
            _councilState.update {
                it.copy(isRunning = true, activeAgentName = agent.name, error = null, statusNote = "${agent.name} is preparing a sample reply…")
            }
            repository.addMessage(
                ChatMessageEntity(
                    threadId = THREAD_COUNCIL,
                    senderName = "Commander (You)",
                    senderRole = "user",
                    accentHex = "#22D3EE",
                    text = "@${agent.name}: $cleaned"
                )
            )
            aiRepository.generateAgentReply(agent, cleaned, "").onSuccess { text ->
                repository.addMessage(
                    ChatMessageEntity(
                        threadId = THREAD_COUNCIL,
                        senderName = "${agent.name} • ${agent.role}",
                        senderRole = "agent",
                        accentHex = agent.accentHex,
                        text = text
                    )
                )
            }.onFailure { err ->
                _councilState.update { it.copy(error = "${agent.name}: ${err.localizedMessage}") }
            }
            _councilState.update { it.copy(isRunning = false, activeAgentName = null, statusNote = null) }
        }
    }

    fun broadcastToCouncil(selectedAgents: List<AiAgentEntity>, prompt: String) {
        val cleaned = prompt.trim()
        if (cleaned.isEmpty() || selectedAgents.isEmpty()) return
        councilJob?.cancel()
        councilJob = viewModelScope.launch {
            _councilState.update { it.copy(isRunning = true, error = null) }
            repository.addMessage(
                ChatMessageEntity(
                    threadId = THREAD_COUNCIL,
                    senderName = "Broadcast Mission",
                    senderRole = "user",
                    accentHex = "#22D3EE",
                    text = cleaned
                )
            )
            for (agent in selectedAgents) {
                _councilState.update {
                    it.copy(activeAgentName = agent.name, statusNote = "${agent.name} responding…")
                }
                aiRepository.generateAgentReply(agent, cleaned, "").onSuccess { text ->
                    repository.addMessage(
                        ChatMessageEntity(
                            threadId = THREAD_COUNCIL,
                            senderName = "${agent.name} • ${agent.role}",
                            senderRole = "agent",
                            accentHex = agent.accentHex,
                            text = text
                        )
                    )
                }
            }
            _councilState.update { it.copy(isRunning = false, activeAgentName = null, statusNote = null) }
        }
    }

    fun startAiToAiRelay(
        agentA: AiAgentEntity,
        agentB: AiAgentEntity,
        topic: String,
        rounds: Int = 4
    ) {
        val cleanedTopic = topic.trim()
        if (cleanedTopic.isEmpty()) return
        councilJob?.cancel()
        councilJob = viewModelScope.launch {
            _councilState.update { it.copy(isRunning = true, error = null) }
            repository.addMessage(
                ChatMessageEntity(
                    threadId = THREAD_COUNCIL,
                    senderName = "AI Relay (Sample Mode)",
                    senderRole = "user",
                    accentHex = "#22D3EE",
                    text = "${agentA.name} ↔ ${agentB.name} ($rounds turns)\nMission: $cleanedTopic"
                )
            )
            val transcript = mutableListOf<String>()
            for (turn in 0 until rounds) {
                val speaker = if (turn % 2 == 0) agentA else agentB
                val listener = if (turn % 2 == 0) agentB else agentA
                _councilState.update {
                    it.copy(
                        activeAgentName = speaker.name,
                        statusNote = "Turn ${turn + 1}/$rounds • ${speaker.name} → ${listener.name}"
                    )
                }
                aiRepository.generateAgentReply(
                    agent = speaker,
                    prompt = cleanedTopic,
                    contextTranscript = transcript.takeLast(4).joinToString("\n")
                ).onSuccess { text ->
                    transcript.add("${speaker.name}: $text")
                    repository.addMessage(
                        ChatMessageEntity(
                            threadId = THREAD_COUNCIL,
                            senderName = "${speaker.name} → ${listener.name}",
                            senderRole = "agent",
                            accentHex = speaker.accentHex,
                            text = text
                        )
                    )
                }
            }
            _councilState.update { it.copy(isRunning = false, activeAgentName = null, statusNote = null) }
        }
    }

    fun stopCouncil() {
        councilJob?.cancel()
        councilJob = null
        _councilState.update { it.copy(isRunning = false, activeAgentName = null, statusNote = "Relay paused") }
    }

    private fun describeToolCall(call: AiToolDecision): String {
        val args = call.argsJson
        return when (call.name) {
            "toggle_flashlight" -> if (args.optBoolean("enabled")) "Turn Flashlight ON" else "Turn Flashlight OFF"
            "set_volume" -> "Set ${args.optString("stream")} volume to ${args.optInt("percent")}%"
            "set_alarm" -> String.format("Set alarm for %02d:%02d", args.optInt("hour"), args.optInt("minute"))
            "set_timer" -> "Start ${args.optInt("seconds")}s timer"
            "open_app" -> "Launch app: ${args.optString("query")}"
            "open_settings" -> "Open ${args.optString("panel")} settings"
            "vibrate_device" -> "Vibrate (${args.optInt("durationMs")}ms)"
            "speak_aloud" -> "Speak aloud via TTS"
            "open_camera" -> "Open Camera"
            "get_device_status" -> "Read live device status"
            "list_launchable_apps" -> "List installed launchable apps"
            "read_clipboard" -> "Read clipboard text"
            else -> call.name
        }
    }

    companion object {
        const val THREAD_COMMANDER = "commander"
        const val THREAD_COUNCIL = "council"
    }
}
