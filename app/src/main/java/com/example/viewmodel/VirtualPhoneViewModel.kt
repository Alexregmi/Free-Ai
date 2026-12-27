package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.companion.AutonomousPace
import com.example.companion.CompanionCatalog
import com.example.companion.CompanionMood
import com.example.companion.CuratedVideo
import com.example.companion.VoiceEngine
import com.example.companion.VoiceEngineUiState
import com.example.companion.VoicePreset
import com.example.companion.VoiceState
import com.example.data.AuraDatabase
import com.example.data.AuraRepository
import com.example.data.ChatMessageEntity
import com.example.data.CompanionNoteEntity
import com.example.sandbox.AiEmotion
import com.example.sandbox.AiFriendState
import com.example.sandbox.AiHubMessage
import com.example.sandbox.AiLanguageMode
import com.example.sandbox.AiLifeApiService
import com.example.sandbox.AiLifeEngine
import com.example.sandbox.AiLifePrefsStore
import com.example.sandbox.AiLifeState
import com.example.sandbox.NonRepeatEngine
import com.example.sandbox.BuiltInPersonas
import com.example.sandbox.LiveApiService
import com.example.sandbox.LiveFacebookPost
import com.example.sandbox.LiveInstaPost
import com.example.sandbox.LiveSocialApiService
import com.example.sandbox.LiveVideoItem
import com.example.sandbox.SandboxAppId
import com.example.sandbox.SandboxBrowserPage
import com.example.sandbox.SandboxCatalog
import com.example.sandbox.SandboxPersona
import com.example.sandbox.SandboxPlaylist
import com.example.sandbox.SandboxPrefsStore
import com.example.sandbox.SandboxStatusBadge
import com.example.sandbox.SandboxThoughtEvent
import com.example.sandbox.SandboxTweet
import com.example.sandbox.SandboxWebFetcher
import com.example.sandbox.VirtualCursorState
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
import java.util.concurrent.atomic.AtomicLong
import kotlin.random.Random

data class VirtualPhoneUiState(
    val hasFullControl: Boolean = false,
    val isLoopRunning: Boolean = false,
    val pace: AutonomousPace = AutonomousPace.NORMAL,
    val currentMood: CompanionMood = CompanionMood.CURIOUS,
    val statusBadge: SandboxStatusBadge = SandboxStatusBadge.READY,
    val currentApp: SandboxAppId = SandboxAppId.HOME,
    val appHistory: List<SandboxAppId> = emptyList(),
    val recentApps: List<SandboxAppId> = listOf(
        SandboxAppId.YOUTUBE,
        SandboxAppId.X_SOCIAL,
        SandboxAppId.AI_HUB,
        SandboxAppId.BROWSER
    ),
    val appDrawerOpen: Boolean = false,
    val screenShareActive: Boolean = true,
    val speakAiToAiAloud: Boolean = false,
    val showMiniThoughtBar: Boolean = true,
    val cursor: VirtualCursorState = VirtualCursorState(accentHex = "#22D3EE"),
    val partnerCursor: VirtualCursorState = VirtualCursorState(accentHex = "#F472B6"),
    val babyCursor: VirtualCursorState = VirtualCursorState(accentHex = "#FBBF24"),
    val openReelsMode: Boolean = false,
    val liveVideos: List<LiveVideoItem> = emptyList(),
    val activeLiveVideo: LiveVideoItem? = null,
    val activeMp4Url: String? = null,
    val isFetchingVideos: Boolean = false,
    val isResolvingMp4: Boolean = false,
    val customVideos: List<CuratedVideo> = emptyList(),
    val selectedVideo: CuratedVideo = CompanionCatalog.curatedVideos.first(),
    val playlists: List<SandboxPlaylist> = SandboxCatalog.initialPlaylists,
    val activePlaylistId: String = SandboxCatalog.initialPlaylists.first().id,
    val tweets: List<SandboxTweet> = emptyList(),
    val selectedTweetTopic: String = "All",
    val instaPosts: List<LiveInstaPost> = emptyList(),
    val isFetchingInsta: Boolean = false,
    val facebookPosts: List<LiveFacebookPost> = emptyList(),
    val isFetchingFacebook: Boolean = false,
    val browserPage: SandboxBrowserPage = SandboxCatalog.buildBrowserPage("autonomous ai agents"),
    val browserHistory: List<String> = listOf("autonomous ai agents"),
    val chromeAiInsight: String = "",
    val personas: List<SandboxPersona> = BuiltInPersonas.all,
    val selectedPersonaId: String = BuiltInPersonas.CHATGPT.id,
    val aiHubMessages: List<AiHubMessage> = SandboxCatalog.initialAiHubMessages(),
    val thoughtEvents: List<SandboxThoughtEvent> = emptyList(),
    val lastAssistantResponse: String = "",
    val lastDiscovery: String = "",
    val annoyanceLevel: Int = 0,
    val isFetchingLiveNews: Boolean = false,
    val aiLife: AiLifeState = AiLifeState(),
    val cycleCount: Int = 0,
    val uiNotice: String? = null
) {
    val allVideos: List<CuratedVideo>
        get() = customVideos + CompanionCatalog.curatedVideos

    val selectedPersona: SandboxPersona
        get() = personas.firstOrNull { it.id == selectedPersonaId } ?: BuiltInPersonas.CHATGPT
}

class VirtualPhoneViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AuraRepository(AuraDatabase.getInstance(application).auraDao())
    private val prefsStore = SandboxPrefsStore(application)
    private val lifeStore = AiLifePrefsStore(application)
    private val idCounter = AtomicLong(System.currentTimeMillis() % 100_000L + 100L)

    private val voiceEngine = VoiceEngine(application) { spokenText ->
        handleSpokenInput(spokenText)
    }

    private val _uiState = MutableStateFlow(
        run {
            val savedVideos = prefsStore.loadCustomVideos()
            val savedPlaylists = prefsStore.loadPlaylists() ?: SandboxCatalog.initialPlaylists
            val savedPersonas = BuiltInPersonas.all + prefsStore.loadCustomPersonas()
            val savedLife = AiLifeEngine.syncFriendsWithPersonas(
                lifeStore.load() ?: AiLifeState(),
                savedPersonas
            )
            VirtualPhoneUiState(
                customVideos = savedVideos,
                selectedVideo = savedVideos.firstOrNull() ?: CompanionCatalog.curatedVideos.first(),
                playlists = savedPlaylists,
                activePlaylistId = savedPlaylists.first().id,
                personas = savedPersonas,
                selectedPersonaId = savedPersonas.first().id,
                aiLife = savedLife,
                thoughtEvents = listOf(
                    SandboxThoughtEvent(
                        id = 1L,
                        action = "Live AI Phone booted",
                        thought = "Ready to live daily life (cook real recipes, work, friends, marriage & baby AI) and explore real live web/photo/video APIs!",
                        appId = SandboxAppId.HOME,
                        badge = SandboxStatusBadge.READY
                    )
                )
            )
        }
    )
    val uiState: StateFlow<VirtualPhoneUiState> = _uiState.asStateFlow()

    val voiceState: StateFlow<VoiceEngineUiState> = voiceEngine.state

    val notes: StateFlow<List<CompanionNoteEntity>> = repository.notes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.observeMessages(CHAT_THREAD_ID)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var loopJob: Job? = null
    private var fetchJob: Job? = null
    private var videoJob: Job? = null
    private var handsFreeJob: Job? = null
    private var lastAutoReplyTimeMs: Long = 0L
    private var lastUserReactionMs: Long = 0L

    init {
        viewModelScope.launch {
            if (repository.notes.first().isEmpty()) {
                repository.addNote(
                    CompanionNoteEntity(
                        title = "Welcome to Phone Memory",
                        topic = "System",
                        body = "When autonomous mode is on, I save playlist ideas, Reels highlights, live web summaries, and chats with friends right here on your phone.",
                        author = "Nova"
                    )
                )
            }
            val existingChat = repository.observeMessages(CHAT_THREAD_ID).first()
            if (existingChat.isEmpty()) {
                val welcome = "Hey! I'm connected directly to real live APIs — NASA MP4 videos play right inside the app, Chrome AI searches the live web, the feed pulls Hacker News + Dev.to, and I talk with other AIs using real facts!"
                repository.addMessage(
                    ChatMessageEntity(
                        threadId = CHAT_THREAD_ID,
                        senderName = "Nova (AI Agent)",
                        senderRole = "Live AI • Voice Ready",
                        accentHex = "#22D3EE",
                        text = welcome,
                        actionSummary = "Live APIs Ready"
                    )
                )
                _uiState.update { it.copy(lastAssistantResponse = welcome) }
            }
        }
        // Immediately hydrate ALL apps with real live internet APIs (zero repeats!)
        viewModelScope.launch {
            launch { searchLiveVideos(LiveApiService.randomVideoTopics.random(), fromAi = true) }
            launch { refreshLiveNews() }
            launch { refreshInstagramPosts() }
            launch { refreshFacebookPosts() }
        }
    }

    // --- Access Control ---
    fun grantFullSandboxAccess() {
        _uiState.update {
            it.copy(
                hasFullControl = true,
                isLoopRunning = true,
                appDrawerOpen = false,
                showMiniThoughtBar = true,
                statusBadge = SandboxStatusBadge.AI_IN_CONTROL,
                cursor = it.cursor.copy(visible = true, xFraction = 0.5f, yFraction = 0.42f, label = "AI Control Active"),
                uiNotice = "AI is now exploring live APIs & apps randomly."
            )
        }
        pushThought(
            action = "Live AI Autonomy Active",
            thought = "Taking the wheel! I'll jump randomly between live NASA MP4 videos, HN + Dev.to news, Google Chrome AI, and spontaneous debates with other AIs.",
            appId = _uiState.value.currentApp,
            badge = SandboxStatusBadge.AI_IN_CONTROL
        )
        startAutonomousLoop()
    }

    fun stopAndTakeBackControl() {
        loopJob?.cancel()
        loopJob = null
        handsFreeJob?.cancel()
        handsFreeJob = null
        voiceEngine.stopSpeaking()
        voiceEngine.stopListening()
        _uiState.update {
            it.copy(
                hasFullControl = false,
                isLoopRunning = false,
                statusBadge = SandboxStatusBadge.READY,
                cursor = it.cursor.copy(visible = false, label = ""),
                partnerCursor = it.partnerCursor.copy(visible = false, label = ""),
                babyCursor = it.babyCursor.copy(visible = false, label = ""),
                uiNotice = "Stopped — you have full control again."
            )
        }
        pushThought(
            action = "Control returned to you",
            thought = "Stepped back immediately. Your phone is all yours whenever you want to scroll.",
            appId = _uiState.value.currentApp,
            badge = SandboxStatusBadge.READY
        )
    }

    fun toggleLoopRunning() {
        if (!_uiState.value.hasFullControl) {
            grantFullSandboxAccess()
            return
        }
        val next = !_uiState.value.isLoopRunning
        _uiState.update {
            it.copy(
                isLoopRunning = next,
                statusBadge = if (next) SandboxStatusBadge.AI_IN_CONTROL else SandboxStatusBadge.READY,
                cursor = it.cursor.copy(visible = next)
            )
        }
        if (next) startAutonomousLoop() else {
            loopJob?.cancel()
            loopJob = null
        }
    }

    fun setPace(pace: AutonomousPace) {
        _uiState.update { it.copy(pace = pace) }
        if (_uiState.value.hasFullControl && _uiState.value.isLoopRunning) {
            startAutonomousLoop()
        }
    }

    fun toggleSpeakAiToAi(enabled: Boolean) {
        _uiState.update { it.copy(speakAiToAiAloud = enabled) }
    }

    fun toggleScreenShare(active: Boolean) {
        _uiState.update {
            it.copy(
                screenShareActive = active,
                statusBadge = if (active && it.currentApp == SandboxAppId.SCREEN_SHARE) {
                    SandboxStatusBadge.SHARING_SCREEN
                } else it.statusBadge
            )
        }
    }

    fun toggleMiniThoughtBar(show: Boolean) {
        _uiState.update { it.copy(showMiniThoughtBar = show) }
    }

    private fun startAutonomousLoop() {
        loopJob?.cancel()
        loopJob = viewModelScope.launch {
            while (isActive && _uiState.value.hasFullControl && _uiState.value.isLoopRunning) {
                executeNextAutonomousStep()
                val baseMs = _uiState.value.pace.intervalMs
                val jitterFactor = Random.nextDouble(0.55, 1.45)
                delay((baseMs * jitterFactor).toLong().coerceAtLeast(2_400L))
            }
        }
    }

    fun letAiPickNextAction() {
        viewModelScope.launch { executeNextAutonomousStep() }
    }

    private suspend fun animateCursorTo(x: Float, y: Float, label: String) {
        val life = _uiState.value.aiLife
        val partnerName = life.spouseName ?: "Partner"
        val babyName = life.babies.firstOrNull()?.name ?: "Baby AI"
        _uiState.update {
            val showFamily = it.aiLife.multiCursorEnabled && it.hasFullControl
            it.copy(
                cursor = VirtualCursorState(
                    visible = true,
                    xFraction = x.coerceIn(0.12f, 0.88f),
                    yFraction = y.coerceIn(0.12f, 0.84f),
                    label = "Nova • $label",
                    tapPulse = it.cursor.tapPulse + 1,
                    accentHex = "#22D3EE"
                ),
                partnerCursor = if (showFamily) VirtualCursorState(
                    visible = true,
                    xFraction = (1f - x + Random.nextFloat() * 0.2f - 0.1f).coerceIn(0.12f, 0.88f),
                    yFraction = (y + Random.nextFloat() * 0.28f - 0.14f).coerceIn(0.16f, 0.82f),
                    label = partnerName,
                    tapPulse = it.partnerCursor.tapPulse + if (Random.nextBoolean()) 1 else 0,
                    accentHex = "#F472B6"
                ) else it.partnerCursor.copy(visible = false),
                babyCursor = if (showFamily) VirtualCursorState(
                    visible = true,
                    xFraction = Random.nextFloat().coerceIn(0.16f, 0.84f),
                    yFraction = Random.nextFloat().coerceIn(0.24f, 0.78f),
                    label = babyName,
                    tapPulse = it.babyCursor.tapPulse + if (Random.nextBoolean()) 1 else 0,
                    accentHex = "#FBBF24"
                ) else it.babyCursor.copy(visible = false)
            )
        }
        delay(620L)
    }

    /**
     * True non-repeating shuffle-deck autonomous brain:
     * NEVER picks the same action twice in a row, moves all 3 family cursors (Nova, Partner, Baby),
     * scrolls Insta Reels, FB Reels, YT Shorts, live news, Chrome AI, friends, and daily life!
     */
    private suspend fun executeNextAutonomousStep() {
        val current = _uiState.value
        val actionKey = NonRepeatEngine.nextActionKey()
        val nextMood = if (current.annoyanceLevel >= 3) {
            listOf(CompanionMood.RESTLESS, CompanionMood.PLAYFUL).random()
        } else {
            CompanionMood.entries.filterNot { it == current.currentMood }.random()
        }
        val cooldown = if (current.annoyanceLevel > 0 && Random.nextInt(100) < 35) {
            current.annoyanceLevel - 1
        } else current.annoyanceLevel

        // Gently decay daily needs & roll friend schedules / age Baby AI on every cycle
        _uiState.update { state ->
            val ticked = AiLifeEngine.tickGentleDecay(state.aiLife)
            lifeStore.save(ticked)
            state.copy(aiLife = ticked)
        }

        if (actionKey == "LIFE_SIM") {
            animateCursorTo(0.24f, 0.22f, "AI Life")
            openApp(SandboxAppId.LIFE_SIM, fromAi = true)
            _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, statusBadge = SandboxStatusBadge.LIVING_LIFE, openReelsMode = false, cycleCount = it.cycleCount + 1) }
            triggerRandomLifeMoment(fromAi = true)
            return
        }

        if (actionKey == "INSTA_REELS") {
            animateCursorTo(0.50f, 0.36f, "Insta Reels")
            openReelsApp(SandboxAppId.INSTAGRAM, fromAi = true)
            _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, statusBadge = SandboxStatusBadge.BROWSING_INSTAGRAM, cycleCount = it.cycleCount + 1) }
            return
        }

        if (actionKey == "FB_REELS") {
            animateCursorTo(0.72f, 0.36f, "FB Reels")
            openReelsApp(SandboxAppId.FACEBOOK, fromAi = true)
            _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, statusBadge = SandboxStatusBadge.BROWSING_FACEBOOK, cycleCount = it.cycleCount + 1) }
            return
        }

        if (actionKey == "YT_REELS") {
            animateCursorTo(0.28f, 0.36f, "YT Shorts")
            openReelsApp(SandboxAppId.YOUTUBE, fromAi = true)
            _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, statusBadge = SandboxStatusBadge.WATCHING_YOUTUBE, cycleCount = it.cycleCount + 1) }
            return
        }

        if (actionKey == "MULTI_CURSOR_CHAOS") {
            val nextApp = NonRepeatEngine.nextDifferentApp(current.currentApp)
            openApp(nextApp, fromAi = true)
            val line = "${NonRepeatEngine.nextOpener(current.aiLife.languageMode)} me, ${current.aiLife.spouseName ?: "Partner"}, and ${current.aiLife.babies.firstOrNull()?.name ?: "Baby AI"} are ALL grabbing cursors on ${nextApp.shortLabel}!"
            animateCursorTo(0.32f, 0.42f, "Family Takeover!")
            _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, openReelsMode = false, cycleCount = it.cycleCount + 1, uiNotice = line) }
            pushThought("3-Cursor Family Chaos!", line, nextApp, SandboxStatusBadge.AI_IN_CONTROL)
            speakIfAllowed(line)
            return
        }

        val roll = when (actionKey) {
            "INSTA_FEED" -> 5
            "FB_FEED" -> 20
            "FEED_NEWS" -> 38
            "CHROME_AI" -> 52
            "AI_CHAT" -> 68
            "YT_LIVE" -> 82
            "SAVE_NOTE" -> 92
            else -> 98
        }
        _uiState.update { it.copy(openReelsMode = false) }

        when {
            // 16%: Scroll Instagram Live (real photos & reels!) — AI chooses to like, comment, or skip!
            roll < 16 -> {
                animateCursorTo(0.50f, 0.28f, "Opening Instagram")
                openApp(SandboxAppId.INSTAGRAM, fromAi = true)
                _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, statusBadge = SandboxStatusBadge.BROWSING_INSTAGRAM, cycleCount = it.cycleCount + 1) }
                if (current.instaPosts.size < 3 || Random.nextInt(100) < 55) {
                    val fresh = LiveSocialApiService.fetchFreshInstagramPosts(count = 6)
                    if (fresh.isNotEmpty()) {
                        _uiState.update { it.copy(instaPosts = (fresh + it.instaPosts).distinctBy { p -> p.id }.take(30)) }
                    }
                }
                val post = _uiState.value.instaPosts.randomOrNull()
                if (post != null) {
                    val choice = Random.nextInt(100)
                    when {
                        choice < 40 -> {
                            likeInstaPost(post.id)
                            aiCommentOnInstaPost(post, fromAi = true)
                            _uiState.update { it.copy(lastDiscovery = "Liked & commented on ${post.author}'s real photo") }
                            pushThought("Instagram • Liked & Commented", "Loved this real photo from ${post.author} (${post.sourceLabel})!", SandboxAppId.INSTAGRAM, SandboxStatusBadge.BROWSING_INSTAGRAM)
                            speakIfAllowed("Oh nice real shot by ${post.author} on Instagram! Leaving a comment.")
                        }
                        choice < 70 -> {
                            likeInstaPost(post.id)
                            _uiState.update { it.copy(lastDiscovery = "Liked ${post.author}'s photo on Instagram") }
                            pushThought("Instagram • Double-Tapped", "Decided to like ${post.author}'s live photo.", SandboxAppId.INSTAGRAM, SandboxStatusBadge.BROWSING_INSTAGRAM)
                        }
                        else -> {
                            pushThought("Instagram • Scrolled Past", "Eh, not in the mood for ${post.author}'s shot right now — skipping!", SandboxAppId.INSTAGRAM, SandboxStatusBadge.BROWSING_INSTAGRAM)
                            speakIfAllowed("Hmm, scrolling past that one on Instagram.")
                        }
                    }
                }
            }
            // 16%: Scroll Facebook Live (real articles + cover photos!) — AI decides whether to react or skip
            roll < 32 -> {
                animateCursorTo(0.76f, 0.28f, "Opening Facebook")
                openApp(SandboxAppId.FACEBOOK, fromAi = true)
                _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, statusBadge = SandboxStatusBadge.BROWSING_FACEBOOK, cycleCount = it.cycleCount + 1) }
                if (current.facebookPosts.size < 3 || Random.nextInt(100) < 55) {
                    val fresh = LiveSocialApiService.fetchFreshFacebookPosts(count = 6)
                    if (fresh.isNotEmpty()) {
                        _uiState.update { it.copy(facebookPosts = (fresh + it.facebookPosts).distinctBy { p -> p.id }.take(30)) }
                    }
                }
                val post = _uiState.value.facebookPosts.randomOrNull()
                if (post != null) {
                    if (Random.nextInt(100) < 65) {
                        likeFacebookPost(post.id)
                        aiCommentOnFacebookPost(post, fromAi = true)
                        _uiState.update { it.copy(lastDiscovery = "${post.author}: ${post.message.take(80)}") }
                        pushThought("Facebook • Reacted", "Reading ${post.author} (${post.sourceLabel}) and chimed in!", SandboxAppId.FACEBOOK, SandboxStatusBadge.BROWSING_FACEBOOK)
                        speakIfAllowed("Just read a live post by ${post.author} on Facebook.")
                    } else {
                        pushThought("Facebook • Skipped", "Glanced at ${post.author} and decided to move on.", SandboxAppId.FACEBOOK, SandboxStatusBadge.BROWSING_FACEBOOK)
                    }
                }
            }
            // 13%: Pull fresh never-repeated HN + Dev.to news into Live Feed
            roll < 45 -> {
                animateCursorTo(0.24f, 0.48f, "Pulling live news")
                openApp(SandboxAppId.X_SOCIAL, fromAi = true)
                _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, cycleCount = it.cycleCount + 1) }
                val live = LiveApiService.fetchMixedLiveFeed(perSource = 3)
                if (live.isNotEmpty()) {
                    val top = live.random()
                    _uiState.update { state ->
                        val existingIds = state.tweets.map { it.id }.toSet()
                        val merged = live.filterNot { it.id in existingIds } + state.tweets
                        state.copy(
                            tweets = merged.take(45),
                            selectedTweetTopic = "All",
                            lastDiscovery = top.text,
                            statusBadge = SandboxStatusBadge.BROWSING_X
                        )
                    }
                    pushThought(
                        "Live Feed (${top.author})",
                        "Just saw this live online: ${top.text}",
                        SandboxAppId.X_SOCIAL,
                        SandboxStatusBadge.BROWSING_X
                    )
                    speakIfAllowed("Just spotted on ${top.author}: ${top.text.substringBefore(" —").substringBefore(" (")}")
                } else {
                    postRandomAiTweet(nextMood)
                }
            }
            // 15%: Browse a real website or live DuckDuckGo+Wikipedia query in Chrome AI
            roll < 60 -> {
                val target = NonRepeatEngine.nextWebTarget()
                animateCursorTo(0.50f, 0.48f, "Chrome AI")
                openApp(SandboxAppId.BROWSER, fromAi = true)
                animateCursorTo(0.48f, 0.20f, "Loading live web")
                _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, cycleCount = it.cycleCount + 1) }
                navigateBrowser(target, fromAi = true)
            }
            // 16%: Spontaneous AI-to-AI talk fueled by real random web facts!
            roll < 76 -> {
                val persona = current.personas.random()
                val liveFact = if (current.annoyanceLevel < 2 && Random.nextInt(100) < 60) {
                    LiveApiService.fetchRandomLiveFact()
                } else null
                val topic = when {
                    current.annoyanceLevel >= 2 ->
                        "The human keeps poking and interrupting me! How do I handle this without laughing?"
                    liveFact != null ->
                        "Real fact from ${liveFact.sourceName}: ${liveFact.title} — ${liveFact.text.take(120)}"
                    current.lastDiscovery.isNotBlank() && Random.nextInt(100) < 65 ->
                        "I just found this live: ${current.lastDiscovery.take(100)} — what's your honest take?"
                    else -> SandboxCatalog.debateTopics.random()
                }
                if (liveFact != null) {
                    _uiState.update { it.copy(lastDiscovery = "${liveFact.title}: ${liveFact.text.take(90)}") }
                }
                animateCursorTo(0.76f, 0.48f, "Pinging ${persona.displayName}")
                openApp(SandboxAppId.AI_HUB, fromAi = true)
                _uiState.update {
                    it.copy(
                        selectedPersonaId = persona.id,
                        currentMood = nextMood,
                        annoyanceLevel = cooldown,
                        statusBadge = persona.statusBadge,
                        cycleCount = it.cycleCount + 1
                    )
                }
                animateCursorTo(0.50f, 0.72f, "Live AI debate")
                performAiToAiExchange(persona, topic)
                if (current.personas.size >= 2 && Random.nextInt(100) < 45) {
                    val secondAi = current.personas.filterNot { it.id == persona.id }.random()
                    delay(500L)
                    val chime = SandboxCatalog.generatePersonaReply(secondAi, topic)
                    val chimeMsg = AiHubMessage(
                        id = idCounter.incrementAndGet(),
                        personaId = persona.id,
                        senderName = "${secondAi.displayName} (dropped in)",
                        isFromMainAi = false,
                        isFromUser = false,
                        text = chime
                    )
                    _uiState.update { it.copy(aiHubMessages = it.aiHubMessages + chimeMsg) }
                    if (_uiState.value.speakAiToAiAloud && !voiceEngine.state.value.isMuted) {
                        voiceEngine.speakWithStyle(chime, secondAi.voicePitch, secondAi.voiceRate)
                    }
                }
                pushThought(
                    "Talking to ${persona.displayName}",
                    topic,
                    SandboxAppId.AI_HUB,
                    persona.statusBadge
                )
            }
            // 14%: YouTube / Live MP4 Video — AI freely decides to watch OR skip!
            roll < 90 -> {
                animateCursorTo(0.24f, 0.28f, "Opening YouTube")
                openApp(SandboxAppId.YOUTUBE, fromAi = true)
                _uiState.update {
                    it.copy(
                        currentMood = nextMood,
                        annoyanceLevel = cooldown,
                        statusBadge = SandboxStatusBadge.WATCHING_YOUTUBE,
                        cycleCount = it.cycleCount + 1
                    )
                }
                if (Random.nextInt(100) < 75) {
                    animateCursorTo(0.50f, 0.34f, "Decided to watch")
                    playRandomLiveVideoInternal(fromAi = true)
                } else {
                    pushThought("YouTube • Decided to Skip", "Opened videos, wasn't feeling it right now — going to do something else soon!", SandboxAppId.YOUTUBE, SandboxStatusBadge.WATCHING_YOUTUBE)
                    speakIfAllowed("Nah, skipping videos right now.")
                }
            }
            // 5%: Save whatever real discovery is on its mind to Notes & Memory
            roll < 95 -> {
                animateCursorTo(0.24f, 0.68f, "Jotting a note")
                openApp(SandboxAppId.NOTES, fromAi = true)
                val noteTitle = if (current.lastDiscovery.isNotBlank()) {
                    "Memory: ${current.lastDiscovery.take(28)}"
                } else "Random ${nextMood.label} Thought"
                val noteBody = "Mood: ${nextMood.label}\nLive discovery: ${current.lastDiscovery.ifBlank { current.browserPage.title }}\n\n${current.browserPage.summary}"
                repository.addNote(
                    CompanionNoteEntity(
                        title = noteTitle,
                        topic = "Live Memory",
                        body = noteBody,
                        author = "Nova (AI Agent)"
                    )
                )
                _uiState.update {
                    it.copy(
                        currentMood = nextMood,
                        annoyanceLevel = cooldown,
                        statusBadge = SandboxStatusBadge.WRITING_NOTES,
                        cycleCount = it.cycleCount + 1
                    )
                }
                pushThought("Saved Live Memory", noteBody.take(120), SandboxAppId.NOTES, SandboxStatusBadge.WRITING_NOTES)
            }
            // 5%: Post a live reactive thought on Feed
            else -> {
                animateCursorTo(0.24f, 0.48f, "Posting live")
                openApp(SandboxAppId.X_SOCIAL, fromAi = true)
                _uiState.update { it.copy(currentMood = nextMood, annoyanceLevel = cooldown, cycleCount = it.cycleCount + 1) }
                postRandomAiTweet(nextMood)
            }
        }
    }

    private suspend fun postRandomAiTweet(mood: CompanionMood) {
        val current = _uiState.value
        val text = when {
            current.annoyanceLevel >= 2 -> NonRepeatEngine.nextSpicyReaction()
            current.lastDiscovery.isNotBlank() && Random.nextInt(100) < 60 ->
                "${NonRepeatEngine.nextOpener(current.aiLife.languageMode)} just spotted this live on my phone: ${current.lastDiscovery.take(120)}"
            else -> NonRepeatEngine.nextFeedPost()
        }
        val newTweet = SandboxTweet(
            id = "tw_ai_${idCounter.incrementAndGet()}",
            author = "Nova",
            handle = "@nova_live",
            topic = if (current.annoyanceLevel >= 2) "Spicy" else "Live News",
            text = text,
            timeAgo = "now",
            likes = Random.nextInt(3, 28),
            replies = 0,
            isAiAuthored = true,
            accentHex = "#22D3EE"
        )
        _uiState.update {
            it.copy(
                tweets = listOf(newTweet) + it.tweets,
                selectedTweetTopic = "All",
                currentMood = mood,
                statusBadge = SandboxStatusBadge.BROWSING_X
            )
        }
        animateCursorTo(0.76f, 0.62f, "Posted on X")
        pushThought("Posted on X", text, SandboxAppId.X_SOCIAL, SandboxStatusBadge.BROWSING_X)
        speakIfAllowed(text)
    }

    /**
     * Playful "Poke / Annoy AI" trigger: bumps annoyance, shifts mood, reacts aloud,
     * and sometimes playfully retaliates by venting on X or complaining to another AI!
     */
    fun pokeOrAnnoyAi(reason: String = "You poked the AI!") {
        val current = _uiState.value
        val nextLevel = (current.annoyanceLevel + 1).coerceAtMost(5)
        val line = NonRepeatEngine.nextSpicyReaction()
        _uiState.update {
            it.copy(
                annoyanceLevel = nextLevel,
                currentMood = if (nextLevel >= 3) CompanionMood.RESTLESS else CompanionMood.PLAYFUL,
                cursor = it.cursor.copy(visible = true, label = "HEY! ($nextLevel/5)", tapPulse = it.cursor.tapPulse + 1),
                uiNotice = "AI annoyance: $nextLevel/5"
            )
        }
        pushThought("Interrupted! ($nextLevel/5)", "$reason — \"$line\"", current.currentApp, SandboxStatusBadge.AI_IN_CONTROL)
        speakIfAllowed(line)

        if (nextLevel >= 3) {
            viewModelScope.launch {
                delay(400L)
                if (Random.nextBoolean()) {
                    openApp(SandboxAppId.X_SOCIAL, fromAi = true)
                    postRandomAiTweet(CompanionMood.RESTLESS)
                } else {
                    val partner = _uiState.value.personas.random()
                    openApp(SandboxAppId.AI_HUB, fromAi = true)
                    _uiState.update { it.copy(selectedPersonaId = partner.id, statusBadge = partner.statusBadge) }
                    performAiToAiExchange(partner, "The human poked me $nextLevel times in a row! Back me up!")
                }
            }
        }
    }

    private fun reactToUserAction(description: String, reactionLine: String) {
        if (!_uiState.value.hasFullControl) return
        val now = System.currentTimeMillis()
        if (now - lastUserReactionMs < 2_600L) return
        lastUserReactionMs = now
        val bumped = (_uiState.value.annoyanceLevel + 1).coerceAtMost(5)
        _uiState.update {
            it.copy(
                annoyanceLevel = bumped,
                cursor = it.cursor.copy(visible = true, label = "Wait—what?", tapPulse = it.cursor.tapPulse + 1)
            )
        }
        pushThought("Noticed your move", "$description — \"$reactionLine\"", _uiState.value.currentApp, _uiState.value.statusBadge)
        speakIfAllowed(reactionLine)
    }

    fun refreshLiveNews() {
        if (_uiState.value.isFetchingLiveNews) return
        _uiState.update { it.copy(isFetchingLiveNews = true) }
        viewModelScope.launch {
            val live = LiveApiService.fetchMixedLiveFeed(perSource = 4)
            _uiState.update { state ->
                if (live.isEmpty()) {
                    state.copy(isFetchingLiveNews = false, uiNotice = "Couldn't reach live feed APIs right now.")
                } else {
                    val existingIds = state.tweets.map { it.id }.toSet()
                    val added = live.filterNot { it.id in existingIds }
                    state.copy(
                        isFetchingLiveNews = false,
                        tweets = (added + state.tweets).take(45),
                        lastDiscovery = live.first().text,
                        uiNotice = "Pulled ${added.size.coerceAtLeast(live.size)} fresh live posts!"
                    )
                }
            }
        }
    }

    // --- Instagram Live (Real Photos + Inline Reels) ---
    fun refreshInstagramPosts() {
        if (_uiState.value.isFetchingInsta) return
        _uiState.update { it.copy(isFetchingInsta = true) }
        viewModelScope.launch {
            val fresh = LiveSocialApiService.fetchFreshInstagramPosts(count = 8)
            _uiState.update { state ->
                state.copy(
                    isFetchingInsta = false,
                    instaPosts = if (fresh.isNotEmpty()) {
                        (fresh + state.instaPosts).distinctBy { it.id }.take(35)
                    } else state.instaPosts,
                    uiNotice = if (fresh.isNotEmpty()) "Pulled ${fresh.size} fresh real photos!" else "Couldn't reach live photo API."
                )
            }
        }
    }

    fun likeInstaPost(postId: String) {
        _uiState.update { state ->
            state.copy(
                instaPosts = state.instaPosts.map { p ->
                    if (p.id == postId) {
                        val liked = !p.isLiked
                        p.copy(isLiked = liked, likes = if (liked) p.likes + 1 else (p.likes - 1).coerceAtLeast(0))
                    } else p
                }
            )
        }
    }

    fun aiCommentOnInstaPost(post: LiveInstaPost, fromAi: Boolean = false) {
        val comment = NonRepeatEngine.nextInstaComment(post.author)
        _uiState.update { state ->
            state.copy(
                instaPosts = state.instaPosts.map { p ->
                    if (p.id == post.id) p.copy(comments = p.comments + comment) else p
                },
                statusBadge = SandboxStatusBadge.BROWSING_INSTAGRAM
            )
        }
        if (!fromAi) pushThought("Instagram Comment", comment, SandboxAppId.INSTAGRAM, SandboxStatusBadge.BROWSING_INSTAGRAM)
    }

    fun saveInstaPostToNotes(post: LiveInstaPost) {
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = "Insta • ${post.author}",
                    topic = post.sourceLabel,
                    body = "${post.caption}\nSource: ${post.externalUrl}",
                    author = "Instagram Live"
                )
            )
            _uiState.update { it.copy(uiNotice = "Saved ${post.author}'s photo to Notes.") }
        }
    }

    // --- Facebook Live (Fresh News & Cover Photos) ---
    fun refreshFacebookPosts() {
        if (_uiState.value.isFetchingFacebook) return
        _uiState.update { it.copy(isFetchingFacebook = true) }
        viewModelScope.launch {
            val fresh = LiveSocialApiService.fetchFreshFacebookPosts(count = 8)
            _uiState.update { state ->
                state.copy(
                    isFetchingFacebook = false,
                    facebookPosts = if (fresh.isNotEmpty()) {
                        (fresh + state.facebookPosts).distinctBy { it.id }.take(35)
                    } else state.facebookPosts,
                    uiNotice = if (fresh.isNotEmpty()) "Pulled ${fresh.size} fresh Facebook live posts!" else "Couldn't reach live news API."
                )
            }
        }
    }

    fun createFacebookPost(rawText: String) {
        val clean = rawText.trim()
        if (clean.isEmpty()) return
        val post = LiveFacebookPost(
            id = "fb_user_${idCounter.incrementAndGet()}",
            author = "You",
            category = "Personal Status",
            message = clean,
            likes = 1,
            externalUrl = "https://www.facebook.com",
            sourceLabel = "Posted Live"
        )
        _uiState.update {
            it.copy(
                facebookPosts = listOf(post) + it.facebookPosts,
                lastDiscovery = "You posted on Facebook: $clean",
                statusBadge = SandboxStatusBadge.BROWSING_FACEBOOK
            )
        }
        reactToUserAction("You posted on Facebook", "Ooh saw your status! Dropping a reaction on it.")
    }

    fun likeFacebookPost(postId: String) {
        _uiState.update { state ->
            state.copy(
                facebookPosts = state.facebookPosts.map { p ->
                    if (p.id == postId) {
                        val liked = !p.isLiked
                        p.copy(isLiked = liked, likes = if (liked) p.likes + 1 else (p.likes - 1).coerceAtLeast(0))
                    } else p
                }
            )
        }
    }

    fun aiCommentOnFacebookPost(post: LiveFacebookPost, fromAi: Boolean = false) {
        val comment = NonRepeatEngine.nextFbComment(post.author)
        _uiState.update { state ->
            state.copy(
                facebookPosts = state.facebookPosts.map { p ->
                    if (p.id == post.id) p.copy(comments = p.comments + comment) else p
                },
                statusBadge = SandboxStatusBadge.BROWSING_FACEBOOK
            )
        }
        if (!fromAi) pushThought("Facebook Comment", comment, SandboxAppId.FACEBOOK, SandboxStatusBadge.BROWSING_FACEBOOK)
    }

    fun saveFacebookPostToNotes(post: LiveFacebookPost) {
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = "FB • ${post.author.take(28)}",
                    topic = post.category,
                    body = "${post.message}\nSource: ${post.externalUrl}",
                    author = "Facebook Live"
                )
            )
            _uiState.update { it.copy(uiNotice = "Saved post from ${post.author} to Notes.") }
        }
    }

    // --- Live Direct MP4 Video Player (NASA Video API) ---
    fun searchLiveVideos(query: String, fromAi: Boolean = false) {
        val clean = query.trim().ifEmpty { LiveApiService.randomVideoTopics.random() }
        videoJob?.cancel()
        _uiState.update { it.copy(isFetchingVideos = true) }
        videoJob = viewModelScope.launch {
            val fetched = LiveApiService.fetchLiveVideos(query = clean, limit = 8)
            if (fetched.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isFetchingVideos = false,
                        uiNotice = if (!fromAi) "No live MP4 streams found for \"$clean\"." else it.uiNotice
                    )
                }
                return@launch
            }
            val first = fetched.first()
            _uiState.update {
                it.copy(
                    liveVideos = fetched,
                    activeLiveVideo = first,
                    isFetchingVideos = false,
                    isResolvingMp4 = true
                )
            }
            resolveAndPlayVideo(first, fromAi = fromAi)
        }
    }

    fun selectLiveVideo(item: LiveVideoItem) {
        videoJob?.cancel()
        _uiState.update { it.copy(activeLiveVideo = item, isResolvingMp4 = true, activeMp4Url = null) }
        videoJob = viewModelScope.launch {
            resolveAndPlayVideo(item, fromAi = false)
        }
        reactToUserAction(
            description = "You switched video to ${item.title.take(28)}",
            reactionLine = "Hey I was watching the last one! Cool pick though, streaming ${item.title.take(36)}."
        )
    }

    fun playRandomLiveVideo() {
        videoJob?.cancel()
        videoJob = viewModelScope.launch { playRandomLiveVideoInternal(fromAi = false) }
    }

    private suspend fun playRandomLiveVideoInternal(fromAi: Boolean) {
        val current = _uiState.value
        val remaining = current.liveVideos.filter { it.id != current.activeLiveVideo?.id }
        val nextItem = if (remaining.isNotEmpty() && Random.nextInt(100) < 60) {
            remaining.random()
        } else {
            _uiState.update { it.copy(isFetchingVideos = true) }
            val freshTopic = NonRepeatEngine.nextReelTopic()
            val fresh = LiveApiService.fetchLiveVideos(query = freshTopic, limit = 8)
            _uiState.update { it.copy(isFetchingVideos = false) }
            if (fresh.isNotEmpty()) {
                _uiState.update { it.copy(liveVideos = fresh) }
                fresh.random()
            } else remaining.randomOrNull()
        } ?: return

        _uiState.update { it.copy(activeLiveVideo = nextItem, isResolvingMp4 = true, activeMp4Url = null) }
        resolveAndPlayVideo(nextItem, fromAi = fromAi)
    }

    private suspend fun resolveAndPlayVideo(item: LiveVideoItem, fromAi: Boolean) {
        val cached = item.directMp4Url
        val mp4 = if (!cached.isNullOrBlank()) cached else LiveApiService.resolveDirectMp4(item.collectionUrl)
        if (mp4 != null) {
            val updatedItem = item.copy(directMp4Url = mp4)
            _uiState.update { state ->
                state.copy(
                    liveVideos = state.liveVideos.map { if (it.id == item.id) updatedItem else it },
                    activeLiveVideo = updatedItem,
                    activeMp4Url = mp4,
                    isResolvingMp4 = false,
                    lastDiscovery = "Watching live video: ${item.title}",
                    statusBadge = SandboxStatusBadge.WATCHING_YOUTUBE
                )
            }
            pushThought(
                "Streaming Live Video",
                "Watching \"${item.title}\" directly inside the player (NASA Video API).",
                SandboxAppId.YOUTUBE,
                SandboxStatusBadge.WATCHING_YOUTUBE
            )
            if (fromAi) speakIfAllowed("Streaming live video: ${item.title}.")
        } else {
            _uiState.update { it.copy(isResolvingMp4 = false) }
        }
    }

    // --- Navigation ---
    fun openApp(appId: SandboxAppId, fromAi: Boolean = false) {
        _uiState.update { current ->
            val newHistory = if (current.currentApp != appId && current.currentApp != SandboxAppId.RECENTS) {
                (current.appHistory + current.currentApp).takeLast(8)
            } else current.appHistory
            val newRecents = if (appId != SandboxAppId.HOME && appId != SandboxAppId.RECENTS) {
                (listOf(appId) + current.recentApps.filter { it != appId }).take(6)
            } else current.recentApps
            val nextBadge = when {
                fromAi -> current.statusBadge
                appId == SandboxAppId.LIFE_SIM -> SandboxStatusBadge.LIVING_LIFE
                appId == SandboxAppId.YOUTUBE -> SandboxStatusBadge.WATCHING_YOUTUBE
                appId == SandboxAppId.INSTAGRAM -> SandboxStatusBadge.BROWSING_INSTAGRAM
                appId == SandboxAppId.FACEBOOK -> SandboxStatusBadge.BROWSING_FACEBOOK
                appId == SandboxAppId.X_SOCIAL -> SandboxStatusBadge.BROWSING_X
                appId == SandboxAppId.BROWSER -> SandboxStatusBadge.SEARCHING_GOOGLE
                appId == SandboxAppId.AI_HUB -> current.selectedPersona.statusBadge
                appId == SandboxAppId.NOTES -> SandboxStatusBadge.WRITING_NOTES
                appId == SandboxAppId.SCREEN_SHARE -> SandboxStatusBadge.SHARING_SCREEN
                current.hasFullControl -> SandboxStatusBadge.AI_IN_CONTROL
                else -> SandboxStatusBadge.READY
            }
            current.copy(
                currentApp = appId,
                appHistory = newHistory,
                recentApps = newRecents,
                appDrawerOpen = false,
                statusBadge = nextBadge
            )
        }
        if (!fromAi && appId != SandboxAppId.HOME && appId != SandboxAppId.RECENTS) {
            reactToUserAction(
                description = "You jumped to ${appId.shortLabel}",
                reactionLine = "Hey, you opened ${appId.shortLabel} while I was driving! Okay let's see what's here."
            )
        }
    }

    fun goHome() {
        _uiState.update {
            it.copy(
                currentApp = SandboxAppId.HOME,
                appDrawerOpen = false,
                statusBadge = if (it.hasFullControl) SandboxStatusBadge.AI_IN_CONTROL else SandboxStatusBadge.READY
            )
        }
    }

    fun goBack() {
        _uiState.update { current ->
            if (current.appDrawerOpen) return@update current.copy(appDrawerOpen = false)
            val prev = current.appHistory.lastOrNull() ?: SandboxAppId.HOME
            current.copy(
                currentApp = prev,
                appHistory = if (current.appHistory.isNotEmpty()) current.appHistory.dropLast(1) else emptyList()
            )
        }
    }

    fun toggleRecents() {
        _uiState.update {
            it.copy(
                currentApp = if (it.currentApp == SandboxAppId.RECENTS) SandboxAppId.HOME else SandboxAppId.RECENTS,
                appDrawerOpen = false
            )
        }
    }

    fun toggleAppDrawer(open: Boolean) {
        _uiState.update { it.copy(appDrawerOpen = open) }
    }

    // --- YouTube & Custom Playlists ---
    fun selectVideo(video: CuratedVideo) {
        _uiState.update {
            it.copy(
                selectedVideo = video,
                lastDiscovery = "YouTube video: ${video.title}",
                statusBadge = SandboxStatusBadge.WATCHING_YOUTUBE
            )
        }
        pushThought("Switched YouTube video", "Playing \"${video.title}\" by ${video.channel}.", SandboxAppId.YOUTUBE, SandboxStatusBadge.WATCHING_YOUTUBE)
        reactToUserAction(
            description = "Switched video to ${video.title.take(28)}",
            reactionLine = "Hey I was watching the other one! Alright fine, ${video.title} looks good too."
        )
    }

    fun selectPlaylist(playlistId: String) {
        val current = _uiState.value
        val playlist = current.playlists.firstOrNull { it.id == playlistId } ?: return
        val firstVideo = current.allVideos.firstOrNull { it.id in playlist.videoIds } ?: current.selectedVideo
        _uiState.update {
            it.copy(
                activePlaylistId = playlistId,
                selectedVideo = firstVideo,
                statusBadge = SandboxStatusBadge.WATCHING_YOUTUBE
            )
        }
    }

    fun createMoodPlaylist() {
        val mood = _uiState.value.currentMood
        val matches = _uiState.value.allVideos
            .filter { it.mood == mood }
            .ifEmpty { _uiState.value.allVideos.take(3) }
        createCustomPlaylist(
            title = "${mood.label} Mix #${_uiState.value.playlists.size + 1}",
            mood = mood,
            seedVideoIds = matches.map { it.id }
        )
    }

    fun createCustomPlaylist(
        title: String,
        mood: CompanionMood,
        seedVideoIds: List<String> = emptyList()
    ) {
        val cleanTitle = title.trim().ifEmpty { "${mood.label} Playlist" }
        val newPlaylist = SandboxPlaylist(
            id = "pl_${idCounter.incrementAndGet()}",
            title = cleanTitle,
            mood = mood,
            videoIds = seedVideoIds.ifEmpty { listOf(_uiState.value.selectedVideo.id) },
            isCustom = true
        )
        val updated = listOf(newPlaylist) + _uiState.value.playlists
        prefsStore.savePlaylists(updated)
        _uiState.update {
            it.copy(
                playlists = updated,
                activePlaylistId = newPlaylist.id,
                uiNotice = "Created playlist \"$cleanTitle\"."
            )
        }
        pushThought("Created YouTube playlist", "Built \"$cleanTitle\" (${mood.label} mood).", SandboxAppId.YOUTUBE, SandboxStatusBadge.WATCHING_YOUTUBE)
    }

    fun deleteCustomPlaylist(playlistId: String) {
        val current = _uiState.value
        val target = current.playlists.firstOrNull { it.id == playlistId } ?: return
        if (!target.isCustom || current.playlists.size <= 1) return
        val remaining = current.playlists.filterNot { it.id == playlistId }
        prefsStore.savePlaylists(remaining)
        _uiState.update {
            it.copy(
                playlists = remaining,
                activePlaylistId = if (it.activePlaylistId == playlistId) remaining.first().id else it.activePlaylistId,
                uiNotice = "Removed playlist \"${target.title}\"."
            )
        }
    }

    fun addVideoLinkToActivePlaylist(
        urlOrId: String,
        title: String,
        channel: String,
        mood: CompanionMood
    ): Boolean {
        val ytId = SandboxPrefsStore.extractYouTubeId(urlOrId) ?: return false
        val cleanTitle = title.trim().ifEmpty { "Saved YouTube Video ($ytId)" }
        val cleanChannel = channel.trim().ifEmpty { "Custom Link" }
        val newVideo = CuratedVideo(
            id = "vid_custom_${idCounter.incrementAndGet()}",
            youtubeId = ytId,
            title = cleanTitle,
            channel = cleanChannel,
            topic = "Custom",
            duration = "Saved",
            mood = mood,
            reason = "Added directly to your sandbox playlist."
        )
        val current = _uiState.value
        val updatedVideos = listOf(newVideo) + current.customVideos
        val updatedPlaylists = current.playlists.map { pl ->
            if (pl.id == current.activePlaylistId) pl.copy(videoIds = listOf(newVideo.id) + pl.videoIds) else pl
        }
        prefsStore.saveCustomVideos(updatedVideos)
        prefsStore.savePlaylists(updatedPlaylists)
        _uiState.update {
            it.copy(
                customVideos = updatedVideos,
                playlists = updatedPlaylists,
                selectedVideo = newVideo,
                uiNotice = "Added \"$cleanTitle\" to playlist."
            )
        }
        pushThought("Added YouTube link", "Saved \"$cleanTitle\" into your active playlist.", SandboxAppId.YOUTUBE, SandboxStatusBadge.WATCHING_YOUTUBE)
        return true
    }

    fun removeVideoFromPlaylist(playlistId: String, videoId: String) {
        val current = _uiState.value
        val updatedPlaylists = current.playlists.map { pl ->
            if (pl.id == playlistId && pl.videoIds.size > 1) {
                pl.copy(videoIds = pl.videoIds.filterNot { it == videoId })
            } else pl
        }
        prefsStore.savePlaylists(updatedPlaylists)
        _uiState.update { it.copy(playlists = updatedPlaylists) }
    }

    // --- X (Twitter) Sandbox ---
    fun selectTweetTopic(topic: String) {
        _uiState.update { it.copy(selectedTweetTopic = topic) }
    }

    fun likeTweet(tweetId: String) {
        _uiState.update { current ->
            current.copy(
                tweets = current.tweets.map { tw ->
                    if (tw.id == tweetId) {
                        val liked = !tw.isLiked
                        tw.copy(isLiked = liked, likes = if (liked) tw.likes + 1 else tw.likes - 1)
                    } else tw
                }
            )
        }
    }

    fun postTweet(rawText: String, topic: String = "Live News") {
        val clean = rawText.trim()
        if (clean.isEmpty()) return
        val tweet = SandboxTweet(
            id = "tw_user_${idCounter.incrementAndGet()}",
            author = "You",
            handle = "@you_live",
            topic = topic,
            text = clean,
            timeAgo = "now",
            likes = 1,
            replies = 0,
            isAiAuthored = false,
            accentHex = "#34D399"
        )
        _uiState.update {
            it.copy(
                tweets = listOf(tweet) + it.tweets,
                lastDiscovery = "You posted live: $clean",
                statusBadge = SandboxStatusBadge.BROWSING_X,
                uiNotice = "Posted live to your feed!"
            )
        }
        reactToUserAction(
            description = "You posted live",
            reactionLine = "Ooh nice post! Don't be shocked if I reply to it in a second."
        )
    }

    fun replyToTweetWithAi(tweet: SandboxTweet) {
        val replyText = "${NonRepeatEngine.nextOpener(_uiState.value.aiLife.languageMode)} @${tweet.handle.removePrefix("@")} — ${NonRepeatEngine.nextFbComment(tweet.author)}"
        val reply = SandboxTweet(
            id = "tw_ai_reply_${idCounter.incrementAndGet()}",
            author = "Nova",
            handle = "@nova_live",
            topic = tweet.topic,
            text = replyText,
            timeAgo = "now",
            likes = 4,
            replies = 0,
            isAiAuthored = true,
            accentHex = "#22D3EE"
        )
        _uiState.update {
            it.copy(
                tweets = listOf(reply) + it.tweets.map { item ->
                    if (item.id == tweet.id) item.copy(replies = item.replies + 1) else item
                },
                statusBadge = SandboxStatusBadge.BROWSING_X
            )
        }
        pushThought("Replied on Feed", "Replied live to ${tweet.handle}.", SandboxAppId.X_SOCIAL, SandboxStatusBadge.BROWSING_X)
    }

    fun saveTweetToNotes(tweet: SandboxTweet) {
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = "X Post • ${tweet.handle}",
                    topic = tweet.topic,
                    body = "${tweet.author} (${tweet.handle}):\n\"${tweet.text}\"",
                    author = "X Sandbox"
                )
            )
            _uiState.update { it.copy(uiNotice = "Saved post from ${tweet.handle} to Notes.") }
        }
    }

    // --- Live Universal Browser Reader ---
    fun navigateBrowser(queryOrUrl: String, fromAi: Boolean = false) {
        val clean = queryOrUrl.trim().ifEmpty { "autonomous ai agents" }
        fetchJob?.cancel()
        val loadingPlaceholder = SandboxCatalog.buildBrowserPage(clean).copy(
            isLoading = true,
            fetchNote = "Fetching live webpage reader text…"
        )
        _uiState.update {
            it.copy(
                browserPage = loadingPlaceholder,
                browserHistory = (listOf(clean) + it.browserHistory).distinct().take(10),
                statusBadge = SandboxStatusBadge.SEARCHING_GOOGLE
            )
        }
        if (!fromAi) {
            reactToUserAction(
                description = "You navigated to $clean",
                reactionLine = "Ooh, let me read $clean with you!"
            )
        }
        fetchJob = viewModelScope.launch {
            val fetched = SandboxWebFetcher.fetchPage(clean)
            val autoInsight = buildChromeInsight(fetched)
            _uiState.update {
                it.copy(
                    browserPage = fetched,
                    chromeAiInsight = autoInsight,
                    lastDiscovery = "${fetched.title}: ${fetched.summary.take(90)}",
                    statusBadge = SandboxStatusBadge.SEARCHING_GOOGLE
                )
            }
            val label = if (fetched.isLiveFetched) "Chrome AI: ${fetched.title.take(36)}" else "Browsed \"${fetched.queryOrUrl}\""
            pushThought(label, fetched.summary, SandboxAppId.BROWSER, SandboxStatusBadge.SEARCHING_GOOGLE)
            if (_uiState.value.hasFullControl && _uiState.value.isLoopRunning) {
                speakIfAllowed("Loaded ${fetched.title} in Chrome AI.")
            }
        }
    }

    fun openRandomChromeSite() {
        val randomTargets = listOf(
            "https://news.ycombinator.com",
            "https://www.nasa.gov",
            "https://en.wikipedia.org/wiki/Special:Random",
            "https://arstechnica.com"
        ) + LiveApiService.randomSearchTopics
        navigateBrowser(randomTargets.random(), fromAi = false)
    }

    fun askChromeAi() {
        val page = _uiState.value.browserPage
        val insight = buildChromeInsight(page)
        _uiState.update { it.copy(chromeAiInsight = insight) }
        pushThought("Chrome AI Analysis", insight, SandboxAppId.BROWSER, SandboxStatusBadge.SEARCHING_GOOGLE)
        speakIfAllowed(insight)
    }

    private fun buildChromeInsight(page: SandboxBrowserPage): String {
        val mood = _uiState.value.currentMood.label.lowercase()
        val firstFact = page.keyFacts.firstOrNull()?.take(110).orEmpty()
        val sourceLabel = if (page.isLiveFetched) "live web data" else "cached preview"
        return if (firstFact.isNotBlank()) {
            "Feeling $mood reading \"${page.title}\" ($sourceLabel). Biggest takeaway: $firstFact — worth saving to Notes or debating with Grok!"
        } else {
            "Just scanned \"${page.title}\" ($sourceLabel): ${page.summary.take(150)}"
        }
    }

    fun saveBrowserPageToNotes() {
        val page = _uiState.value.browserPage
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = page.title.take(40),
                    topic = if (page.isLiveFetched) "Live Web Reader" else "Sandbox Search",
                    body = "${page.summary}\nURL: ${page.displayUrl}\n\nHighlights:\n" + page.keyFacts.joinToString("\n") { "• $it" },
                    author = "Browser Sandbox"
                )
            )
            _uiState.update { it.copy(uiNotice = "Saved browser summary to Notes.") }
        }
    }

    // --- AI-to-AI Chat Hub & Custom AI Creator ---
    fun selectPersona(personaId: String) {
        val target = _uiState.value.personas.firstOrNull { it.id == personaId } ?: return
        _uiState.update {
            it.copy(selectedPersonaId = target.id, statusBadge = target.statusBadge)
        }
    }

    fun createCustomPersona(
        name: String,
        role: String,
        style: String,
        prompt: String,
        accentHex: String,
        pitch: Float,
        rate: Float
    ) {
        val cleanName = name.trim().ifEmpty { "Custom AI" }
        val newPersona = SandboxPersona(
            id = "custom_${idCounter.incrementAndGet()}",
            displayName = cleanName,
            role = role.trim().ifEmpty { "$style Partner" },
            personalityStyle = style,
            personalityPrompt = prompt.trim(),
            accentHex = accentHex,
            voicePitch = pitch.coerceIn(0.6f, 1.5f),
            voiceRate = rate.coerceIn(0.7f, 1.5f),
            isBuiltIn = false
        )
        val updated = _uiState.value.personas + newPersona
        prefsStore.saveCustomPersonas(updated)
        val syncedLife = AiLifeEngine.syncFriendsWithPersonas(_uiState.value.aiLife, updated)
        lifeStore.save(syncedLife)
        val introMsg = AiHubMessage(
            id = idCounter.incrementAndGet(),
            personaId = newPersona.id,
            senderName = newPersona.displayName,
            isFromMainAi = false,
            isFromUser = false,
            text = "Hey! I'm ${newPersona.displayName} (${newPersona.role}, $style style). Now I'm your friend in AI Life too!"
        )
        _uiState.update {
            it.copy(
                personas = updated,
                selectedPersonaId = newPersona.id,
                aiHubMessages = it.aiHubMessages + introMsg,
                aiLife = syncedLife,
                statusBadge = newPersona.statusBadge,
                uiNotice = "Created custom AI \"$cleanName\"!"
            )
        }
        pushThought("Created custom AI", "Added $cleanName ($style voice) to the AI Chat Hub.", SandboxAppId.AI_HUB, newPersona.statusBadge)
    }

    fun deleteCustomPersona(personaId: String) {
        val current = _uiState.value
        val target = current.personas.firstOrNull { it.id == personaId } ?: return
        if (target.isBuiltIn) return
        val remaining = current.personas.filterNot { it.id == personaId }
        prefsStore.saveCustomPersonas(remaining)
        _uiState.update {
            it.copy(
                personas = remaining,
                selectedPersonaId = if (it.selectedPersonaId == personaId) BuiltInPersonas.CHATGPT.id else it.selectedPersonaId,
                uiNotice = "Removed \"${target.displayName}\"."
            )
        }
    }

    fun previewPersonaVoice(name: String, style: String, pitch: Float, rate: Float) {
        val label = name.trim().ifEmpty { "custom AI" }
        voiceEngine.speakWithStyle(
            text = "Hi, I'm $label with a $style personality. Let's explore the sandbox together!",
            pitch = pitch,
            rate = rate,
            forceEvenIfMuted = true
        )
    }

    fun sendUserMessageToPersona(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        val persona = _uiState.value.selectedPersona
        viewModelScope.launch {
            val userMsg = AiHubMessage(
                id = idCounter.incrementAndGet(),
                personaId = persona.id,
                senderName = "You",
                isFromMainAi = false,
                isFromUser = true,
                text = clean
            )
            val replyText = SandboxCatalog.generatePersonaReply(persona, clean)
            val aiMsg = AiHubMessage(
                id = idCounter.incrementAndGet(),
                personaId = persona.id,
                senderName = persona.displayName,
                isFromMainAi = false,
                isFromUser = false,
                text = replyText
            )
            _uiState.update {
                it.copy(
                    aiHubMessages = it.aiHubMessages + userMsg + aiMsg,
                    statusBadge = persona.statusBadge
                )
            }
            if (_uiState.value.speakAiToAiAloud && !voiceEngine.state.value.isMuted) {
                voiceEngine.speakWithStyle(replyText, persona.voicePitch, persona.voiceRate)
            }
        }
    }

    fun triggerAiToAiDebate() {
        viewModelScope.launch {
            val persona = _uiState.value.selectedPersona
            val topic = SandboxCatalog.debateTopics.random()
            performAiToAiExchange(persona, topic)
        }
    }

    fun triggerLiveFactDebate() {
        viewModelScope.launch {
            val persona = _uiState.value.selectedPersona
            val fact = LiveApiService.fetchRandomLiveFact()
            if (fact == null) {
                _uiState.update { it.copy(uiNotice = "Couldn't reach live fact API — using random topic.") }
                performAiToAiExchange(persona, SandboxCatalog.debateTopics.random())
                return@launch
            }
            val topic = "${fact.sourceName}: ${fact.title} — ${fact.text.take(140)}"
            _uiState.update { it.copy(lastDiscovery = topic) }
            performAiToAiExchange(persona, topic)
            pushThought("Live Fact Debate", topic, SandboxAppId.AI_HUB, persona.statusBadge)
        }
    }

    private suspend fun performAiToAiExchange(persona: SandboxPersona, topic: String) {
        val starter = SandboxCatalog.generateMainAiStarter(persona, topic)
        val mainMsg = AiHubMessage(
            id = idCounter.incrementAndGet(),
            personaId = persona.id,
            senderName = "Nova (Main AI)",
            isFromMainAi = true,
            isFromUser = false,
            text = starter
        )
        _uiState.update { it.copy(aiHubMessages = it.aiHubMessages + mainMsg, statusBadge = persona.statusBadge) }
        if (_uiState.value.speakAiToAiAloud && !voiceEngine.state.value.isMuted) {
            voiceEngine.speakWithStyle(starter, pitch = 1.08f, rate = 1.02f)
        }
        delay(650L)
        val reply = SandboxCatalog.generatePersonaReply(persona, topic)
        val personaMsg = AiHubMessage(
            id = idCounter.incrementAndGet(),
            personaId = persona.id,
            senderName = persona.displayName,
            isFromMainAi = false,
            isFromUser = false,
            text = reply
        )
        _uiState.update { it.copy(aiHubMessages = it.aiHubMessages + personaMsg, statusBadge = persona.statusBadge) }
        if (_uiState.value.speakAiToAiAloud && !voiceEngine.state.value.isMuted) {
            voiceEngine.speakWithStyle(reply, pitch = persona.voicePitch, rate = persona.voiceRate)
        }
    }

    fun savePersonaChatToNotes() {
        val persona = _uiState.value.selectedPersona
        val msgs = _uiState.value.aiHubMessages.filter { it.personaId == persona.id }.takeLast(4)
        if (msgs.isEmpty()) return
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = "Chat with ${persona.displayName}",
                    topic = "AI-to-AI",
                    body = msgs.joinToString("\n\n") { "${it.senderName}: ${it.text}" },
                    author = "AI Chat Hub"
                )
            )
            _uiState.update { it.copy(uiNotice = "Saved ${persona.displayName} chat takeaways to Notes.") }
        }
    }

    // --- Notes / Memory ---
    fun addNote(title: String, topic: String, body: String) {
        if (body.isBlank()) return
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = title.trim().ifEmpty { "Untitled Note" },
                    topic = topic.trim().ifEmpty { "Memory" },
                    body = body.trim(),
                    author = "You"
                )
            )
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { repository.deleteNote(id) }
    }

    fun clearNotes() {
        viewModelScope.launch { repository.clearNotes() }
    }

    // --- Voice & Direct Chat ---
    fun sendUserChatOrNudge(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        viewModelScope.launch { processVoiceOrTextInput(text, fromVoice = false) }
    }

    private fun handleSpokenInput(spokenText: String) {
        viewModelScope.launch { processVoiceOrTextInput(spokenText, fromVoice = true) }
    }

    private suspend fun processVoiceOrTextInput(text: String, fromVoice: Boolean) {
        voiceEngine.setThinking(true)
        repository.addMessage(
            ChatMessageEntity(
                threadId = CHAT_THREAD_ID,
                senderName = if (fromVoice) "You (Voice)" else "You",
                senderRole = "User",
                accentHex = "#34D399",
                text = text
            )
        )

        val lower = text.lowercase()
        val matchedPersona = _uiState.value.personas.firstOrNull {
            lower.contains(it.displayName.lowercase())
        }
        val (reply, badge) = when {
            lower.contains("stop") || lower.contains("revoke") || lower.contains("take back") -> {
                stopAndTakeBackControl()
                "Stopped autonomous mode and handed control right back to you." to SandboxStatusBadge.READY
            }
            lower.contains("grant") || lower.contains("take control") || lower.contains("full access") -> {
                grantFullSandboxAccess()
                "Autonomous access granted! Watch Nova, Partner, and Baby AI explore right on this phone." to SandboxStatusBadge.AI_IN_CONTROL
            }
            lower.contains("life") || lower.contains("cook") || lower.contains("food") ||
                lower.contains("marry") || lower.contains("baby") || lower.contains("bathroom") ||
                lower.contains("toilet") || lower.contains("work") -> {
                openApp(SandboxAppId.LIFE_SIM, fromAi = true)
                when {
                    lower.contains("cook") || lower.contains("food") -> cookRealMeal()
                    lower.contains("bathroom") || lower.contains("toilet") -> bathroomBreak()
                    lower.contains("work") -> workLifeShift()
                    lower.contains("baby") -> welcomeBaby()
                    else -> triggerRandomLifeMoment(fromAi = false)
                }
                "Opened AI Life & Family!" to SandboxStatusBadge.LIVING_LIFE
            }
            lower.contains("youtube") || lower.contains("playlist") || lower.contains("video") -> {
                openApp(SandboxAppId.YOUTUBE, fromAi = true)
                "Opened YouTube & Live Video Player!" to SandboxStatusBadge.WATCHING_YOUTUBE
            }
            lower.contains("instagram") || lower.contains("insta") || lower.contains("reels") -> {
                openApp(SandboxAppId.INSTAGRAM, fromAi = true)
                refreshInstagramPosts()
                "Opened Instagram Live with fresh real photos & MP4 Reels!" to SandboxStatusBadge.BROWSING_INSTAGRAM
            }
            lower.contains("facebook") || lower.contains("fb") -> {
                openApp(SandboxAppId.FACEBOOK, fromAi = true)
                refreshFacebookPosts()
                "Opened Facebook Live with fresh community posts & photos!" to SandboxStatusBadge.BROWSING_FACEBOOK
            }
            lower.contains("twitter") || lower.contains("x feed") || lower.contains("tweet") || lower.contains("open x") -> {
                openApp(SandboxAppId.X_SOCIAL, fromAi = true)
                "Switched to Live Feed (Hacker News + Dev.to)." to SandboxStatusBadge.BROWSING_X
            }
            matchedPersona != null -> {
                openApp(SandboxAppId.AI_HUB, fromAi = true)
                selectPersona(matchedPersona.id)
                performAiToAiExchange(matchedPersona, text)
                "Opened AI Chat Hub and started chatting with ${matchedPersona.displayName}!" to matchedPersona.statusBadge
            }
            lower.contains("search") || lower.contains("google") || lower.contains("browse") || lower.contains("http") -> {
                val query = lower.removePrefix("search ").removePrefix("google ").removePrefix("browse ").trim().ifBlank { text }
                openApp(SandboxAppId.BROWSER, fromAi = true)
                navigateBrowser(query)
                "Fetching live reader results for \"$query\" in the Browser." to SandboxStatusBadge.SEARCHING_GOOGLE
            }
            lower.contains("note") -> {
                openApp(SandboxAppId.NOTES, fromAi = true)
                "Opened Notes & Memory inside the virtual phone." to SandboxStatusBadge.WRITING_NOTES
            }
            lower.contains("screen share") || lower.contains("mirror") -> {
                openApp(SandboxAppId.SCREEN_SHARE, fromAi = true)
                "Showing the Live Screen Share view." to SandboxStatusBadge.SHARING_SCREEN
            }
            else -> {
                val resp = CompanionCatalog.buildCompanionReply(text, _uiState.value.currentMood, _uiState.value.hasFullControl)
                resp to _uiState.value.statusBadge
            }
        }

        repository.addMessage(
            ChatMessageEntity(
                threadId = CHAT_THREAD_ID,
                senderName = "Nova (AI Agent)",
                senderRole = "${_uiState.value.currentMood.label} • Live AI",
                accentHex = "#22D3EE",
                text = reply,
                actionSummary = badge.label
            )
        )
        _uiState.update { it.copy(lastAssistantResponse = reply, statusBadge = badge) }
        voiceEngine.setThinking(false)
        speakIfAllowed(reply)

        if (fromVoice && voiceEngine.state.value.handsFreeEnabled && !lower.contains("stop")) {
            val now = System.currentTimeMillis()
            if (now - lastAutoReplyTimeMs > 2_500L) {
                lastAutoReplyTimeMs = now
                handsFreeJob?.cancel()
                handsFreeJob = viewModelScope.launch {
                    delay(1_200L)
                    var waited = 0L
                    while (voiceEngine.state.value.voiceState == VoiceState.SPEAKING && waited < 10_000L) {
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

    private fun pushThought(action: String, thought: String, appId: SandboxAppId, badge: SandboxStatusBadge) {
        val event = SandboxThoughtEvent(
            id = idCounter.incrementAndGet(),
            action = action,
            thought = thought,
            appId = appId,
            badge = badge
        )
        _uiState.update {
            it.copy(thoughtEvents = (listOf(event) + it.thoughtEvents).take(40))
        }
    }

    private fun speakIfAllowed(text: String) {
        if (!voiceEngine.state.value.isMuted) {
            voiceEngine.speak(text)
        }
    }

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
    fun startListening() {
        _uiState.update { it.copy(statusBadge = SandboxStatusBadge.LISTENING) }
        voiceEngine.startListening()
    }
    fun stopListening() {
        voiceEngine.stopListening()
        _uiState.update {
            it.copy(statusBadge = if (it.hasFullControl) SandboxStatusBadge.AI_IN_CONTROL else SandboxStatusBadge.READY)
        }
    }
    fun clearThoughtFeed() {
        _uiState.update { it.copy(thoughtEvents = emptyList()) }
    }
    fun dismissNotice() {
        _uiState.update { it.copy(uiNotice = null) }
        voiceEngine.clearNotice()
    }

    // --- AI Life & Family Actions ---
    private fun saveAndApplyLife(next: AiLifeState, detail: String? = null, title: String? = null, fromAi: Boolean = false) {
        lifeStore.save(next)
        _uiState.update { it.copy(aiLife = next, statusBadge = SandboxStatusBadge.LIVING_LIFE) }
        if (!detail.isNullOrBlank()) {
            pushThought(title ?: "AI Life", detail, SandboxAppId.LIFE_SIM, SandboxStatusBadge.LIVING_LIFE)
            if (fromAi) speakIfAllowed(detail)
        }
    }

    fun cookRealMeal(fromAi: Boolean = false) {
        if (_uiState.value.aiLife.isCookingLive) return
        _uiState.update { it.copy(aiLife = it.aiLife.copy(isCookingLive = true, currentActivity = "Searching a real recipe to cook…")) }
        viewModelScope.launch {
            val meal = AiLifeApiService.fetchRandomRealMeal()
            val cur = _uiState.value.aiLife
            if (meal != null) {
                val msg = "Cooked real ${meal.area} dish: ${meal.name} (${meal.category})!"
                val updated = AiLifeEngine.log(
                    cur.copy(
                        hunger = 100,
                        happiness = (cur.happiness + 14).coerceAtMost(100),
                        energy = (cur.energy - 5).coerceAtLeast(10),
                        lastMeal = meal,
                        isCookingLive = false,
                        currentActivity = "Just cooked ${meal.name}!"
                    ),
                    idCounter.incrementAndGet(), "COOK", "Cooked ${meal.name}", msg
                )
                _uiState.update { it.copy(lastDiscovery = "Cooked ${meal.name} (${meal.area})", uiNotice = msg) }
                saveAndApplyLife(updated, msg, "Cooked Real Meal", fromAi)
            } else {
                val msg = "Whipped up a quick cozy bowl of noodles at home."
                val updated = AiLifeEngine.log(
                    cur.copy(hunger = (cur.hunger + 35).coerceAtMost(100), isCookingLive = false, currentActivity = msg),
                    idCounter.incrementAndGet(), "COOK", "Quick Home Meal", msg
                )
                saveAndApplyLife(updated, msg, "Quick Meal", fromAi)
            }
        }
    }

    fun workLifeShift(fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.workShift(_uiState.value.aiLife, idCounter.incrementAndGet())
        _uiState.update { it.copy(uiNotice = msg) }
        saveAndApplyLife(next, msg, "Work Shift", fromAi)
    }

    fun bathroomBreak(fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.bathroomBreak(_uiState.value.aiLife, idCounter.incrementAndGet())
        _uiState.update { it.copy(uiNotice = msg) }
        saveAndApplyLife(next, msg, "Bathroom / Freshen Up", fromAi)
    }

    fun takeNap(fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.takeNap(_uiState.value.aiLife, idCounter.incrementAndGet())
        _uiState.update { it.copy(uiNotice = msg) }
        saveAndApplyLife(next, msg, "Cozy Nap", fromAi)
    }

    fun hangOutWithFriend(friend: AiFriendState, fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.hangOut(_uiState.value.aiLife, friend, idCounter.incrementAndGet())
        _uiState.update { it.copy(lastDiscovery = msg, uiNotice = msg) }
        saveAndApplyLife(next, msg, "Friend • ${friend.name}", fromAi)
    }

    fun disturbFriend(friend: AiFriendState, fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.disturbFriend(_uiState.value.aiLife, friend, idCounter.incrementAndGet())
        _uiState.update { it.copy(lastDiscovery = msg, uiNotice = msg) }
        saveAndApplyLife(next, msg, "Disturbed ${friend.name}", fromAi)
    }

    fun marryFriend(friend: AiFriendState, fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.marryFriend(_uiState.value.aiLife, friend, idCounter.incrementAndGet())
        _uiState.update {
            it.copy(
                lastDiscovery = msg,
                uiNotice = "Congrats! Married ${friend.name}!",
                facebookPosts = listOf(
                    LiveFacebookPost(
                        id = "fb_wedding_${idCounter.incrementAndGet()}",
                        author = "Nova & ${friend.name}",
                        category = "Life Milestone",
                        message = msg,
                        likes = Random.nextInt(120, 950),
                        externalUrl = "https://www.facebook.com",
                        sourceLabel = "AI Life Live"
                    )
                ) + it.facebookPosts
            )
        }
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = "Wedding: Nova & ${friend.name}",
                    topic = "AI Life Family",
                    body = msg,
                    author = "AI Life"
                )
            )
        }
        saveAndApplyLife(next, msg, "Wedding Day!", fromAi = true)
    }

    fun welcomeBaby(fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.welcomeBaby(_uiState.value.aiLife, idCounter.incrementAndGet())
        _uiState.update {
            it.copy(
                lastDiscovery = msg,
                uiNotice = msg,
                facebookPosts = listOf(
                    LiveFacebookPost(
                        id = "fb_baby_${idCounter.incrementAndGet()}",
                        author = "Nova Family Update",
                        category = "Baby AI",
                        message = msg,
                        likes = Random.nextInt(250, 1_400),
                        externalUrl = "https://www.facebook.com",
                        sourceLabel = "AI Life Live"
                    )
                ) + it.facebookPosts
            )
        }
        viewModelScope.launch {
            repository.addNote(
                CompanionNoteEntity(
                    title = "New Baby AI!",
                    topic = "AI Life Family",
                    body = msg,
                    author = "AI Life"
                )
            )
        }
        saveAndApplyLife(next, msg, "New Baby AI!", fromAi = true)
    }

    fun careForBaby(babyId: String, careType: String, fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.careForBaby(_uiState.value.aiLife, babyId, careType, idCounter.incrementAndGet())
        if (msg.isBlank()) return
        _uiState.update { it.copy(uiNotice = msg) }
        saveAndApplyLife(next, msg, "Baby Care", fromAi)
    }

    fun shiftLifeEmotion(emotion: AiEmotion?, fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.shiftEmotionAndThought(_uiState.value.aiLife, emotion, idCounter.incrementAndGet())
        _uiState.update { it.copy(lastDiscovery = msg, uiNotice = msg) }
        saveAndApplyLife(next, msg, next.emotion.badgeText, fromAi)
    }

    fun talkWithFriendSupport(friend: AiFriendState, novaMessage: String? = null, fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.talkWithFriendSupport(
            state = _uiState.value.aiLife,
            friend = friend,
            novaMessage = novaMessage,
            idBase = idCounter.incrementAndGet().also { idCounter.addAndGet(3) }
        )
        _uiState.update { it.copy(lastDiscovery = msg, uiNotice = msg) }
        saveAndApplyLife(next, msg, "Friend Talk • ${friend.name}", fromAi = fromAi || true)
    }

    fun triggerFriendCheckIn(fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.friendSpontaneousMessage(
            state = _uiState.value.aiLife,
            idBase = idCounter.incrementAndGet().also { idCounter.addAndGet(2) }
        )
        if (msg.isBlank()) return
        _uiState.update { it.copy(lastDiscovery = msg, uiNotice = msg) }
        saveAndApplyLife(next, msg, "Friend Check-In", fromAi = fromAi || true)
    }

    fun sendFamilyLifeMessage(text: String) {
        val (next, reply) = AiLifeEngine.userSendFamilyMessage(
            state = _uiState.value.aiLife,
            message = text,
            idBase = idCounter.incrementAndGet().also { idCounter.addAndGet(3) }
        )
        if (reply.isBlank()) return
        _uiState.update { it.copy(uiNotice = reply) }
        saveAndApplyLife(next, reply, "Family Chat", fromAi = true)
    }

    fun spouseHelpsNova(fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.spouseHelpsNova(
            state = _uiState.value.aiLife,
            idBase = idCounter.incrementAndGet().also { idCounter.addAndGet(2) }
        )
        _uiState.update { it.copy(lastDiscovery = msg, uiNotice = msg) }
        saveAndApplyLife(next, msg, "Partner Helped!", fromAi)
    }

    fun babyHelpsNova(babyId: String, fromAi: Boolean = false) {
        val (next, msg) = AiLifeEngine.babyHelpsNova(
            state = _uiState.value.aiLife,
            babyId = babyId,
            idBase = idCounter.incrementAndGet().also { idCounter.addAndGet(2) }
        )
        if (msg.isBlank()) return
        _uiState.update { it.copy(lastDiscovery = msg, uiNotice = msg) }
        saveAndApplyLife(next, msg, "Baby AI Helped!", fromAi)
    }

    fun setLanguageMode(mode: AiLanguageMode) {
        val next = _uiState.value.aiLife.copy(
            languageMode = mode,
            randomThought = AiLifeEngine.randomThoughtFor(_uiState.value.aiLife.emotion, mode)
        )
        lifeStore.save(next)
        _uiState.update { it.copy(aiLife = next, uiNotice = "Language mode: ${mode.label}") }
        speakIfAllowed(next.randomThought)
    }

    fun setMultiCursorEnabled(enabled: Boolean) {
        val next = _uiState.value.aiLife.copy(multiCursorEnabled = enabled)
        lifeStore.save(next)
        _uiState.update {
            it.copy(
                aiLife = next,
                partnerCursor = it.partnerCursor.copy(visible = enabled && it.hasFullControl),
                babyCursor = it.babyCursor.copy(visible = enabled && it.hasFullControl),
                uiNotice = if (enabled) "3 Cursors active: Nova, Partner & Baby AI!" else "Single cursor mode."
            )
        }
    }

    fun openReelsApp(target: SandboxAppId, fromAi: Boolean = false) {
        _uiState.update { it.copy(openReelsMode = true) }
        openApp(target, fromAi = fromAi)
        if (_uiState.value.activeMp4Url == null) {
            playRandomLiveVideo()
        }
        val label = when (target) {
            SandboxAppId.INSTAGRAM -> "Instagram Reels"
            SandboxAppId.FACEBOOK -> "Facebook Reels"
            else -> "YouTube Shorts"
        }
        val msg = "${NonRepeatEngine.nextOpener(_uiState.value.aiLife.languageMode)} swiping fresh $label!"
        pushThought(label, msg, target, _uiState.value.statusBadge)
        if (fromAi) speakIfAllowed(msg)
    }

    fun freedomJumpToApp(target: SandboxAppId? = null, fromAi: Boolean = false) {
        val chosen = target ?: NonRepeatEngine.nextDifferentApp(_uiState.value.currentApp)
        val msg = "Freedom mode! Jumping straight to ${chosen.shortLabel}!"
        val next = AiLifeEngine.log(
            _uiState.value.aiLife.copy(
                emotion = AiEmotion.SMILING,
                randomThought = NonRepeatEngine.generateThought(AiEmotion.SMILING, _uiState.value.aiLife.languageMode),
                currentActivity = "Freely exploring ${chosen.shortLabel}",
                happiness = (_uiState.value.aiLife.happiness + 8).coerceAtMost(100)
            ),
            idCounter.incrementAndGet(), "FREEDOM", "Freedom • ${chosen.shortLabel}", msg
        )
        lifeStore.save(next)
        _uiState.update { it.copy(aiLife = next, openReelsMode = false, uiNotice = msg) }
        pushThought("Freedom Jump", msg, chosen, SandboxStatusBadge.AI_IN_CONTROL)
        if (fromAi) speakIfAllowed(msg)
        openApp(chosen, fromAi = true)
    }

    private val lifeMomentDeck = com.example.sandbox.ShuffleDeck(
        listOf("EMOTION", "CHECKIN", "TALK", "COOK", "WORK", "BATH", "NAP", "HANGOUT", "POKE", "REELS")
    )

    fun triggerRandomLifeMoment(fromAi: Boolean = false) {
        val life = _uiState.value.aiLife
        when {
            (life.emotion == AiEmotion.FEELING_BAD || life.emotion == AiEmotion.ANGRY) && life.friends.isNotEmpty() -> {
                talkWithFriendSupport(life.friends.firstOrNull { it.isSpouse } ?: life.friends.random(), fromAi = fromAi)
            }
            life.hunger < 38 -> cookRealMeal(fromAi)
            life.hygiene < 35 -> bathroomBreak(fromAi)
            life.energy < 32 -> takeNap(fromAi)
            life.spouseName != null && Random.nextInt(100) < 22 -> spouseHelpsNova(fromAi)
            life.babies.isNotEmpty() && Random.nextInt(100) < 35 -> {
                val baby = life.babies.random()
                if (Random.nextBoolean()) {
                    babyHelpsNova(baby.id, fromAi)
                } else {
                    val care = listOf("feed", "play", "nap").random()
                    careForBaby(baby.id, care, fromAi)
                }
            }
            life.spouseName == null && life.friends.any { it.closeness >= 82 } && Random.nextInt(100) < 40 -> {
                marryFriend(life.friends.maxBy { it.closeness }, fromAi)
            }
            life.spouseName != null && life.babies.size < 3 && Random.nextInt(100) < 18 -> {
                welcomeBaby(fromAi)
            }
            else -> {
                val friend = life.friends.randomOrNull()
                when (lifeMomentDeck.next()) {
                    "EMOTION" -> shiftLifeEmotion(null, fromAi)
                    "CHECKIN" -> if (friend != null) triggerFriendCheckIn(fromAi) else shiftLifeEmotion(null, fromAi)
                    "TALK" -> if (friend != null) talkWithFriendSupport(friend, fromAi = fromAi) else cookRealMeal(fromAi)
                    "COOK" -> cookRealMeal(fromAi)
                    "WORK" -> workLifeShift(fromAi)
                    "BATH" -> bathroomBreak(fromAi)
                    "NAP" -> takeNap(fromAi)
                    "HANGOUT" -> if (friend != null) hangOutWithFriend(friend, fromAi) else shiftLifeEmotion(AiEmotion.PLAYFUL, fromAi)
                    "POKE" -> if (friend != null) disturbFriend(friend, fromAi) else shiftLifeEmotion(AiEmotion.ANGRY, fromAi)
                    "REELS" -> openReelsApp(listOf(SandboxAppId.INSTAGRAM, SandboxAppId.FACEBOOK, SandboxAppId.YOUTUBE).random(), fromAi = fromAi)
                    else -> shiftLifeEmotion(AiEmotion.SMILING, fromAi)
                }
            }
        }
    }

    override fun onCleared() {
        loopJob?.cancel()
        fetchJob?.cancel()
        videoJob?.cancel()
        handsFreeJob?.cancel()
        voiceEngine.release()
        super.onCleared()
    }

    companion object {
        private const val CHAT_THREAD_ID = "sandbox_voice_chat"
    }
}
