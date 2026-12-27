package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.companion.ActivityStatus
import com.example.companion.AutonomousPace
import com.example.companion.CompanionCatalog
import com.example.companion.CompanionMood
import com.example.companion.CuratedVideo
import com.example.companion.ResearchBrief
import com.example.companion.VoiceEngine
import com.example.companion.VoiceEngineUiState
import com.example.companion.VoicePreset
import com.example.companion.VoiceState
import com.example.data.AuraDatabase
import com.example.data.AuraRepository
import com.example.data.ChatMessageEntity
import com.example.data.CompanionNoteEntity
import com.example.data.ThoughtEntryEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class CompanionUiState(
    val sandboxAcknowledged: Boolean = false,
    val hasFullAccess: Boolean = false,
    val isLoopRunning: Boolean = false,
    val pace: AutonomousPace = AutonomousPace.NORMAL,
    val currentMood: CompanionMood = CompanionMood.CURIOUS,
    val activityStatus: ActivityStatus = ActivityStatus.PERMISSION_REQUIRED,
    val selectedVideo: CuratedVideo = CompanionCatalog.curatedVideos.first(),
    val activeResearch: ResearchBrief? = CompanionCatalog.buildResearchBrief("James Webb Telescope"),
    val lastAssistantResponse: String = "",
    val cycleCount: Int = 0,
    val uiNotice: String? = null
)

class CompanionViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuraRepository(AuraDatabase.getInstance(application).auraDao())

    private val voiceEngine = VoiceEngine(application) { spokenText ->
        handleSpokenInput(spokenText)
    }

    private val _uiState = MutableStateFlow(CompanionUiState())
    val uiState: StateFlow<CompanionUiState> = _uiState.asStateFlow()

    val voiceState: StateFlow<VoiceEngineUiState> = voiceEngine.state

    val thoughts: StateFlow<List<ThoughtEntryEntity>> = repository.thoughts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notes: StateFlow<List<CompanionNoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.observeMessages(THREAD_ID)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var loopJob: Job? = null
    private var handsFreeJob: Job? = null
    private var lastAutoReplyTimeMs: Long = 0L

    init {
        viewModelScope.launch {
            val existingThoughts = repository.thoughts.first()
            if (existingThoughts.isEmpty()) {
                repository.addThought(
                    ThoughtEntryEntity(
                        mood = CompanionMood.CURIOUS.label,
                        moodHex = CompanionMood.CURIOUS.hexColor,
                        statusBadge = ActivityStatus.PERMISSION_REQUIRED.label,
                        statusHex = ActivityStatus.PERMISSION_REQUIRED.hexColor,
                        thought = "Waiting politely in the virtual sandbox. Grant Full Autonomous Access whenever you want me to explore videos, research topics, and jot notes on my own.",
                        actionTitle = "Sandbox ready (passive mode)",
                        actionType = "system"
                    )
                )
            }
            val existingMessages = repository.observeMessages(THREAD_ID).first()
            if (existingMessages.isEmpty()) {
                val welcome = "Hi! I’m your Autonomous AI Companion running safely in Local Sandbox Mode. You can chat or talk with me anytime, or grant access when you want me to explore on my own."
                repository.addMessage(
                    ChatMessageEntity(
                        threadId = THREAD_ID,
                        senderName = "Companion",
                        senderRole = "Sandbox AI • Local Mode",
                        accentHex = CompanionMood.CURIOUS.hexColor,
                        text = welcome,
                        actionSummary = "Ready for chat, voice, or autonomous mode"
                    )
                )
                _uiState.update { it.copy(lastAssistantResponse = welcome) }
            } else {
                val lastAi = existingMessages.lastOrNull { it.senderRole != "User Override" }
                if (lastAi != null) {
                    _uiState.update { it.copy(lastAssistantResponse = lastAi.text) }
                }
            }
        }
    }

    fun acknowledgeSandbox() {
        _uiState.update { it.copy(sandboxAcknowledged = true) }
    }

    fun reopenSandboxNotice() {
        _uiState.update { it.copy(sandboxAcknowledged = false) }
    }

    fun grantFullAccess() {
        _uiState.update {
            it.copy(
                sandboxAcknowledged = true,
                hasFullAccess = true,
                isLoopRunning = true,
                activityStatus = ActivityStatus.AUTONOMOUS_ACTIVE,
                uiNotice = "Autonomous mode enabled inside the safe virtual workspace."
            )
        }
        viewModelScope.launch {
            repository.addThought(
                ThoughtEntryEntity(
                    mood = _uiState.value.currentMood.label,
                    moodHex = _uiState.value.currentMood.hexColor,
                    statusBadge = ActivityStatus.AUTONOMOUS_ACTIVE.label,
                    statusHex = ActivityStatus.AUTONOMOUS_ACTIVE.hexColor,
                    thought = "Thanks for trusting me with the virtual workspace! I’ll share my mood, why I pick each activity, and stop immediately whenever you tap Revoke.",
                    actionTitle = "Full Autonomous Access granted",
                    actionType = "system"
                )
            )
        }
        startLoop()
    }

    fun revokeAccessAndStop() {
        loopJob?.cancel()
        loopJob = null
        handsFreeJob?.cancel()
        handsFreeJob = null
        voiceEngine.stopSpeaking()
        voiceEngine.stopListening()
        _uiState.update {
            it.copy(
                hasFullAccess = false,
                isLoopRunning = false,
                activityStatus = ActivityStatus.PERMISSION_REQUIRED,
                uiNotice = "Autonomous access revoked — companion returned to passive mode."
            )
        }
        viewModelScope.launch {
            repository.addThought(
                ThoughtEntryEntity(
                    mood = _uiState.value.currentMood.label,
                    moodHex = _uiState.value.currentMood.hexColor,
                    statusBadge = ActivityStatus.PERMISSION_REQUIRED.label,
                    statusHex = ActivityStatus.PERMISSION_REQUIRED.hexColor,
                    thought = "Access revoked right away. I’m pausing autonomous actions and staying idle until you speak, type, or grant access again.",
                    actionTitle = "Access revoked by user",
                    actionType = "system"
                )
            )
        }
    }

    fun toggleLoopRunning() {
        if (!_uiState.value.hasFullAccess) {
            _uiState.update {
                it.copy(uiNotice = "Grant Full Autonomous Access first to run the autonomous loop.")
            }
            return
        }
        val nextRunning = !_uiState.value.isLoopRunning
        _uiState.update {
            it.copy(
                isLoopRunning = nextRunning,
                activityStatus = if (nextRunning) ActivityStatus.AUTONOMOUS_ACTIVE else ActivityStatus.IDLE
            )
        }
        if (nextRunning) {
            startLoop()
        } else {
            loopJob?.cancel()
            loopJob = null
        }
    }

    fun setPace(pace: AutonomousPace) {
        _uiState.update { it.copy(pace = pace) }
        if (_uiState.value.hasFullAccess && _uiState.value.isLoopRunning) {
            startLoop()
        }
    }

    private fun startLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            while (isActive && _uiState.value.hasFullAccess && _uiState.value.isLoopRunning) {
                executeAutonomousCycle(speakIfUnmuted = true)
                delay(_uiState.value.pace.intervalMs)
            }
        }
    }

    fun triggerNextAutonomousAction() {
        viewModelScope.launch {
            executeAutonomousCycle(speakIfUnmuted = true)
        }
    }

    private suspend fun executeAutonomousCycle(speakIfUnmuted: Boolean) {
        val current = _uiState.value
        val decision = CompanionCatalog.decideNextAction(
            previousMood = current.currentMood,
            previousVideoId = current.selectedVideo.id,
            cycleIndex = current.cycleCount
        )

        var referenceId: String? = null
        when (decision.actionType) {
            "video" -> {
                decision.video?.let { video ->
                    referenceId = video.id
                    _uiState.update {
                        it.copy(
                            currentMood = decision.mood,
                            activityStatus = decision.status,
                            selectedVideo = video,
                            cycleCount = it.cycleCount + 1,
                            lastAssistantResponse = decision.spokenLine
                        )
                    }
                }
            }
            "research" -> {
                decision.research?.let { brief ->
                    referenceId = brief.topic
                    _uiState.update {
                        it.copy(
                            currentMood = decision.mood,
                            activityStatus = decision.status,
                            activeResearch = brief,
                            cycleCount = it.cycleCount + 1,
                            lastAssistantResponse = decision.spokenLine
                        )
                    }
                }
            }
            "note" -> {
                decision.research?.let { brief ->
                    val noteBody = buildString {
                        append(brief.overview)
                        append("\n\nKey Takeaways:\n")
                        brief.keyPoints.forEach { append("• $it\n") }
                        append("\nQuestion: ${brief.followUpQuestion}")
                    }
                    val id = repository.addNote(
                        CompanionNoteEntity(
                            title = brief.topic,
                            topic = brief.category,
                            body = noteBody,
                            author = "AI Companion (${decision.mood.label})"
                        )
                    )
                    referenceId = id.toString()
                    _uiState.update {
                        it.copy(
                            currentMood = decision.mood,
                            activityStatus = decision.status,
                            activeResearch = brief,
                            cycleCount = it.cycleCount + 1,
                            lastAssistantResponse = decision.spokenLine
                        )
                    }
                }
            }
            else -> {
                _uiState.update {
                    it.copy(
                        currentMood = decision.mood,
                        activityStatus = ActivityStatus.SPEAKING,
                        cycleCount = it.cycleCount + 1,
                        lastAssistantResponse = decision.spokenLine
                    )
                }
            }
        }

        repository.addThought(
            ThoughtEntryEntity(
                mood = decision.mood.label,
                moodHex = decision.mood.hexColor,
                statusBadge = decision.status.label,
                statusHex = decision.status.hexColor,
                thought = decision.thought,
                actionTitle = decision.actionTitle,
                actionType = decision.actionType,
                referenceId = referenceId
            )
        )

        if (speakIfUnmuted && !voiceEngine.state.value.isMuted) {
            voiceEngine.speak(decision.spokenLine)
        }
    }

    fun selectVideo(video: CuratedVideo, fromAi: Boolean = false) {
        _uiState.update {
            it.copy(
                selectedVideo = video,
                currentMood = if (fromAi) video.mood else it.currentMood,
                activityStatus = ActivityStatus.WATCHING_VIDEO
            )
        }
        viewModelScope.launch {
            repository.addThought(
                ThoughtEntryEntity(
                    mood = video.mood.label,
                    moodHex = video.mood.hexColor,
                    statusBadge = ActivityStatus.WATCHING_VIDEO.label,
                    statusHex = ActivityStatus.WATCHING_VIDEO.hexColor,
                    thought = if (fromAi) video.reason else "Switched the virtual media player to ${video.title} per your selection.",
                    actionTitle = "Playing: ${video.title}",
                    actionType = "video",
                    referenceId = video.id
                )
            )
        }
    }

    fun letAiPickVideo(topicHint: String? = null) {
        val next = CompanionCatalog.pickVideoForTopic(
            hint = topicHint,
            excludeId = _uiState.value.selectedVideo.id
        )
        selectVideo(next, fromAi = true)
        if (!voiceEngine.state.value.isMuted) {
            voiceEngine.speak("I picked ${next.title} by ${next.channel}. ${next.reason}")
        }
    }

    fun researchTopic(rawTopic: String, saveAsNote: Boolean) {
        val brief = CompanionCatalog.buildResearchBrief(rawTopic)
        _uiState.update {
            it.copy(
                activeResearch = brief,
                activityStatus = ActivityStatus.EXPLORING
            )
        }
        viewModelScope.launch {
            var noteId: String? = null
            if (saveAsNote) {
                val id = saveBriefToNotesInternal(brief)
                noteId = id.toString()
            }
            repository.addThought(
                ThoughtEntryEntity(
                    mood = _uiState.value.currentMood.label,
                    moodHex = _uiState.value.currentMood.hexColor,
                    statusBadge = ActivityStatus.EXPLORING.label,
                    statusHex = ActivityStatus.EXPLORING.hexColor,
                    thought = if (saveAsNote) {
                        "Explored ${brief.topic} and saved structured takeaways into the live notepad."
                    } else {
                        "Pulled together a quick sandbox brief on ${brief.topic}."
                    },
                    actionTitle = if (saveAsNote) "Researched & noted: ${brief.topic}" else "Researched: ${brief.topic}",
                    actionType = if (saveAsNote) "note" else "research",
                    referenceId = noteId ?: brief.topic
                )
            )
            if (saveAsNote) {
                _uiState.update { it.copy(uiNotice = "Saved \"${brief.topic}\" to your Live Notepad.") }
            }
        }
    }

    fun saveCurrentBriefAsNote() {
        val brief = _uiState.value.activeResearch ?: return
        viewModelScope.launch {
            saveBriefToNotesInternal(brief)
            _uiState.update { it.copy(uiNotice = "Saved \"${brief.topic}\" to your Live Notepad.") }
        }
    }

    private suspend fun saveBriefToNotesInternal(brief: ResearchBrief): Long {
        val body = buildString {
            append(brief.overview)
            append("\n\nKey Takeaways:\n")
            brief.keyPoints.forEach { append("• $it\n") }
            append("\nFollow-up: ${brief.followUpQuestion}")
        }
        return repository.addNote(
            CompanionNoteEntity(
                title = brief.topic,
                topic = brief.category,
                body = body,
                author = "AI Companion"
            )
        )
    }

    fun addManualNote(title: String, topic: String, body: String) {
        val cleanTitle = title.trim().ifEmpty { "Untitled Note" }
        val cleanTopic = topic.trim().ifEmpty { "Personal" }
        val cleanBody = body.trim()
        if (cleanBody.isEmpty()) return
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = cleanTitle,
                    topic = cleanTopic,
                    body = cleanBody,
                    author = "You"
                )
            )
        }
    }

    fun updateNote(note: CompanionNoteEntity) {
        viewModelScope.launch {
            repository.updateNote(note.copy(updatedAt = System.currentTimeMillis()))
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun clearNotes() {
        viewModelScope.launch { repository.clearNotes() }
    }

    fun clearThoughts() {
        viewModelScope.launch { repository.clearThoughts() }
    }

    fun clearChat() {
        viewModelScope.launch { repository.clearThread(THREAD_ID) }
    }

    fun sendUserMessageOrNudge(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        viewModelScope.launch {
            processUserInput(text, fromVoice = false)
        }
    }

    private fun handleSpokenInput(spokenText: String) {
        viewModelScope.launch {
            processUserInput(spokenText, fromVoice = true)
        }
    }

    private suspend fun processUserInput(text: String, fromVoice: Boolean) {
        voiceEngine.setThinking(true)
        repository.addMessage(
            ChatMessageEntity(
                threadId = THREAD_ID,
                senderName = if (fromVoice) "You (Voice)" else "You",
                senderRole = "User Override",
                accentHex = "#34D399",
                text = text
            )
        )

        val nudge = CompanionCatalog.parseUserInput(text)
        var actionBadge: String? = null
        val replyText = when (nudge) {
            is CompanionCatalog.ParsedNudge.RevokeAccess -> {
                revokeAccessAndStop()
                actionBadge = "Access Revoked"
                "Autonomous access revoked immediately. I’ve paused all independent actions and returned to passive mode."
            }
            is CompanionCatalog.ParsedNudge.GrantAccess -> {
                grantFullAccess()
                actionBadge = "Autonomous Mode On"
                "Full autonomous access granted inside the virtual sandbox! I’ll start exploring and narrating my thoughts."
            }
            is CompanionCatalog.ParsedNudge.PauseLoop -> {
                loopJob?.cancel()
                loopJob = null
                _uiState.update { it.copy(isLoopRunning = false, activityStatus = ActivityStatus.IDLE) }
                actionBadge = "Loop Paused"
                "Paused my autonomous loop. I’ll wait right here until you want to resume."
            }
            is CompanionCatalog.ParsedNudge.ResumeLoop -> {
                if (_uiState.value.hasFullAccess) {
                    _uiState.update { it.copy(isLoopRunning = true, activityStatus = ActivityStatus.AUTONOMOUS_ACTIVE) }
                    startLoop()
                    actionBadge = "Loop Resumed"
                    "Resuming my autonomous curiosity loop!"
                } else {
                    "Autonomous access is currently off. Tap Grant Full Autonomous Access so I can resume."
                }
            }
            is CompanionCatalog.ParsedNudge.MuteVoice -> {
                if (!voiceEngine.state.value.isMuted) voiceEngine.toggleMute()
                actionBadge = "Voice Muted"
                "Voice output muted — I’ll keep replying in text."
            }
            is CompanionCatalog.ParsedNudge.UnmuteVoice -> {
                if (voiceEngine.state.value.isMuted) voiceEngine.toggleMute()
                actionBadge = "Voice Unmuted"
                "Voice output is back on. Good to talk with you!"
            }
            is CompanionCatalog.ParsedNudge.ChangeMood -> {
                _uiState.update { it.copy(currentMood = nudge.mood) }
                actionBadge = "Mood → ${nudge.mood.label}"
                "Shifted my mood to ${nudge.mood.label} — ${nudge.mood.driveHint.lowercase()}."
            }
            is CompanionCatalog.ParsedNudge.WatchVideo -> {
                val video = CompanionCatalog.pickVideoForTopic(nudge.topicHint, _uiState.value.selectedVideo.id)
                selectVideo(video, fromAi = true)
                actionBadge = "Media: ${video.title}"
                "Good nudge! I switched the Media Explorer to \"${video.title}\" by ${video.channel}. ${video.reason}"
            }
            is CompanionCatalog.ParsedNudge.TakeNotes -> {
                val brief = CompanionCatalog.buildResearchBrief(nudge.topic)
                _uiState.update { it.copy(activeResearch = brief, activityStatus = ActivityStatus.EXPLORING) }
                saveBriefToNotesInternal(brief)
                actionBadge = "Saved Note: ${brief.topic}"
                "Done! I researched ${brief.topic} and saved structured notes in your Live Notepad: ${brief.overview}"
            }
            is CompanionCatalog.ParsedNudge.Research -> {
                val brief = CompanionCatalog.buildResearchBrief(nudge.topic)
                _uiState.update { it.copy(activeResearch = brief, activityStatus = ActivityStatus.EXPLORING) }
                actionBadge = "Researched: ${brief.topic}"
                "Here’s what I gathered on ${brief.topic}: ${brief.overview} ${brief.followUpQuestion}"
            }
            is CompanionCatalog.ParsedNudge.Chat -> {
                CompanionCatalog.buildCompanionReply(
                    userText = nudge.text,
                    mood = _uiState.value.currentMood,
                    hasAccess = _uiState.value.hasFullAccess
                )
            }
        }

        val currentMood = _uiState.value.currentMood
        repository.addMessage(
            ChatMessageEntity(
                threadId = THREAD_ID,
                senderName = "Companion",
                senderRole = "${currentMood.label} • Sandbox AI",
                accentHex = currentMood.hexColor,
                text = replyText,
                actionSummary = actionBadge
            )
        )
        _uiState.update { it.copy(lastAssistantResponse = replyText) }
        voiceEngine.setThinking(false)

        if (!voiceEngine.state.value.isMuted && nudge !is CompanionCatalog.ParsedNudge.MuteVoice) {
            voiceEngine.speak(replyText)
        }

        // Safe hands-free back-and-forth restart with cooldown to avoid tight error loops
        if (fromVoice && voiceEngine.state.value.handsFreeEnabled && nudge !is CompanionCatalog.ParsedNudge.RevokeAccess) {
            val now = System.currentTimeMillis()
            if (now - lastAutoReplyTimeMs > 2_500L) {
                lastAutoReplyTimeMs = now
                handsFreeJob?.cancel()
                handsFreeJob = viewModelScope.launch {
                    delay(1_200L)
                    var waited = 0L
                    while (voiceEngine.state.value.voiceState == VoiceState.SPEAKING && waited < 12_000L) {
                        delay(400L)
                        waited += 400L
                    }
                    if (voiceEngine.state.value.handsFreeEnabled && voiceEngine.state.value.sttAvailable) {
                        voiceEngine.startListening()
                    }
                }
            }
        }
    }

    // Voice controls
    fun toggleMute() = voiceEngine.toggleMute()
    fun setVoicePreset(preset: VoicePreset) = voiceEngine.applyPreset(preset)
    fun setVoicePitch(pitch: Float) = voiceEngine.setPitch(pitch)
    fun setVoiceRate(rate: Float) = voiceEngine.setRate(rate)
    fun setHandsFree(enabled: Boolean) {
        voiceEngine.setHandsFree(enabled)
        if (!enabled) {
            handsFreeJob?.cancel()
            handsFreeJob = null
        }
    }

    fun startListening() = voiceEngine.startListening()
    fun stopListening() = voiceEngine.stopListening()

    fun speakLastResponse() {
        val text = _uiState.value.lastAssistantResponse
            .ifBlank { "I’m your Autonomous AI Companion, ready to explore inside this safe virtual workspace." }
        voiceEngine.speak(text, forceEvenIfMuted = true)
    }

    fun previewVoice() {
        val preset = voiceEngine.state.value.preset
        voiceEngine.speak(
            "Testing the ${preset.label} voice style. Pitch and speed are ready for our live conversation.",
            forceEvenIfMuted = true
        )
    }

    fun dismissNotice() {
        _uiState.update { it.copy(uiNotice = null) }
        voiceEngine.clearNotice()
    }

    override fun onCleared() {
        loopJob?.cancel()
        handsFreeJob?.cancel()
        voiceEngine.release()
        super.onCleared()
    }

    companion object {
        private const val THREAD_ID = "companion_chat"
    }
}
