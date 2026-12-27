package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.sandbox.SandboxAppId
import com.example.ui.sandbox.SandboxAiHubApp
import com.example.ui.sandbox.SandboxAiLifeApp
import com.example.ui.sandbox.SandboxBrowserApp
import com.example.ui.sandbox.SandboxControlPanel
import com.example.ui.sandbox.SandboxFacebookApp
import com.example.ui.sandbox.SandboxHomeApp
import com.example.ui.sandbox.SandboxInstagramApp
import com.example.ui.sandbox.SandboxNotesApp
import com.example.ui.sandbox.SandboxRecentsApp
import com.example.ui.sandbox.SandboxScreenShareApp
import com.example.ui.sandbox.SandboxVoiceApp
import com.example.ui.sandbox.SandboxXApp
import com.example.ui.sandbox.SandboxYouTubeApp
import com.example.ui.sandbox.VirtualPhoneFrame
import com.example.ui.sandbox.parseSandboxColor
import com.example.ui.theme.AuraControlTheme
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.OnElectricCyan
import com.example.viewmodel.VirtualPhoneViewModel

private enum class MobilePane { PHONE, CONTROL }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: VirtualPhoneViewModel = viewModel()
            AuraControlTheme(darkTheme = true) {
                VirtualSandboxShell(vm = vm)
            }
        }
    }
}

@Composable
private fun VirtualSandboxShell(vm: VirtualPhoneViewModel) {
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val voiceState by vm.voiceState.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val chatMessages by vm.chatMessages.collectAsStateWithLifecycle()

    var compactPane by rememberSaveable { mutableStateOf(MobilePane.PHONE) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.uiNotice) {
        val notice = uiState.uiNotice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(notice)
        vm.dismissNotice()
    }

    BackHandler(enabled = uiState.currentApp != SandboxAppId.HOME || compactPane == MobilePane.CONTROL) {
        if (compactPane == MobilePane.CONTROL) {
            compactPane = MobilePane.PHONE
        } else {
            vm.goBack()
        }
    }

    val renderPhoneFrame: @Composable (Modifier) -> Unit = { modifier ->
        VirtualPhoneFrame(
            currentApp = uiState.currentApp,
            statusBadge = uiState.statusBadge,
            hasFullControl = uiState.hasFullControl,
            cursor = uiState.cursor,
            partnerCursor = uiState.partnerCursor,
            babyCursor = uiState.babyCursor,
            latestThought = uiState.thoughtEvents.firstOrNull(),
            showMiniThoughtBar = uiState.showMiniThoughtBar,
            onToggleMiniThoughtBar = vm::toggleMiniThoughtBar,
            onPokeAi = { vm.pokeOrAnnoyAi() },
            onOpenFullLog = { compactPane = MobilePane.CONTROL },
            onBack = vm::goBack,
            onHome = vm::goHome,
            onRecents = vm::toggleRecents,
            modifier = modifier
        ) { app ->
            when (app) {
                SandboxAppId.HOME -> SandboxHomeApp(
                    mood = uiState.currentMood,
                    hasFullControl = uiState.hasFullControl,
                    appDrawerOpen = uiState.appDrawerOpen,
                    onToggleDrawer = vm::toggleAppDrawer,
                    onOpenApp = { vm.openApp(it) }
                )
                SandboxAppId.LIFE_SIM -> SandboxAiLifeApp(
                    life = uiState.aiLife,
                    onCookRealMeal = { vm.cookRealMeal() },
                    onWorkShift = { vm.workLifeShift() },
                    onBathroomBreak = { vm.bathroomBreak() },
                    onTakeNap = { vm.takeNap() },
                    onRandomLifeEvent = { vm.triggerRandomLifeMoment() },
                    onShiftEmotion = { vm.shiftLifeEmotion(it) },
                    onSelectLanguage = { vm.setLanguageMode(it) },
                    onToggleMultiCursor = { vm.setMultiCursorEnabled(it) },
                    onFriendCheckIn = { vm.triggerFriendCheckIn() },
                    onFreedomJump = { vm.freedomJumpToApp(it) },
                    onOpenReels = { vm.openReelsApp(it) },
                    onTalkSupportFriend = { vm.talkWithFriendSupport(it) },
                    onSendFamilyMessage = { vm.sendFamilyLifeMessage(it) },
                    onHangOutWithFriend = { vm.hangOutWithFriend(it) },
                    onDisturbFriend = { vm.disturbFriend(it) },
                    onMarryFriend = { vm.marryFriend(it) },
                    onSpouseHelp = { vm.spouseHelpsNova() },
                    onWelcomeBaby = { vm.welcomeBaby() },
                    onCareForBaby = { id, type -> vm.careForBaby(id, type) },
                    onBabyHelp = { vm.babyHelpsNova(it) }
                )
                SandboxAppId.YOUTUBE -> SandboxYouTubeApp(
                    liveVideos = uiState.liveVideos,
                    activeLiveVideo = uiState.activeLiveVideo,
                    activeMp4Url = uiState.activeMp4Url,
                    isFetchingVideos = uiState.isFetchingVideos,
                    isResolvingMp4 = uiState.isResolvingMp4,
                    allVideos = uiState.allVideos,
                    selectedVideo = uiState.selectedVideo,
                    playlists = uiState.playlists,
                    activePlaylistId = uiState.activePlaylistId,
                    initialReelsMode = uiState.openReelsMode && uiState.currentApp == SandboxAppId.YOUTUBE,
                    onSearchLiveVideos = { vm.searchLiveVideos(it) },
                    onSelectLiveVideo = vm::selectLiveVideo,
                    onRandomLiveVideo = vm::playRandomLiveVideo,
                    onSelectVideo = vm::selectVideo,
                    onSelectPlaylist = vm::selectPlaylist,
                    onCreateMoodPlaylist = vm::createMoodPlaylist,
                    onCreateCustomPlaylist = { title, mood -> vm.createCustomPlaylist(title, mood) },
                    onDeleteCustomPlaylist = vm::deleteCustomPlaylist,
                    onAddVideoLink = vm::addVideoLinkToActivePlaylist,
                    onRemoveVideoFromPlaylist = vm::removeVideoFromPlaylist
                )
                SandboxAppId.INSTAGRAM -> SandboxInstagramApp(
                    posts = uiState.instaPosts,
                    isLoading = uiState.isFetchingInsta,
                    liveVideos = uiState.liveVideos,
                    activeLiveVideo = uiState.activeLiveVideo,
                    reelMp4Url = uiState.activeMp4Url,
                    isLoadingReel = uiState.isFetchingVideos || uiState.isResolvingMp4,
                    initialReelsMode = uiState.openReelsMode && uiState.currentApp == SandboxAppId.INSTAGRAM,
                    onRefreshPosts = vm::refreshInstagramPosts,
                    onSelectReel = vm::selectLiveVideo,
                    onNextReel = vm::playRandomLiveVideo,
                    onLikePost = vm::likeInstaPost,
                    onAiCommentPost = { vm.aiCommentOnInstaPost(it) },
                    onSavePostToNotes = vm::saveInstaPostToNotes
                )
                SandboxAppId.FACEBOOK -> SandboxFacebookApp(
                    posts = uiState.facebookPosts,
                    isLoading = uiState.isFetchingFacebook,
                    liveVideos = uiState.liveVideos,
                    activeLiveVideo = uiState.activeLiveVideo,
                    reelMp4Url = uiState.activeMp4Url,
                    isLoadingReel = uiState.isFetchingVideos || uiState.isResolvingMp4,
                    initialReelsMode = uiState.openReelsMode && uiState.currentApp == SandboxAppId.FACEBOOK,
                    onRefreshPosts = vm::refreshFacebookPosts,
                    onSelectReel = vm::selectLiveVideo,
                    onNextReel = vm::playRandomLiveVideo,
                    onCreatePost = vm::createFacebookPost,
                    onLikePost = vm::likeFacebookPost,
                    onAiCommentPost = { vm.aiCommentOnFacebookPost(it) },
                    onSavePostToNotes = vm::saveFacebookPostToNotes
                )
                SandboxAppId.X_SOCIAL -> SandboxXApp(
                    tweets = uiState.tweets,
                    selectedTopic = uiState.selectedTweetTopic,
                    isFetchingLiveNews = uiState.isFetchingLiveNews,
                    onRefreshLiveNews = vm::refreshLiveNews,
                    onSelectTopic = vm::selectTweetTopic,
                    onPostTweet = vm::postTweet,
                    onLikeTweet = vm::likeTweet,
                    onAiReply = vm::replyToTweetWithAi,
                    onSaveToNotes = vm::saveTweetToNotes
                )
                SandboxAppId.BROWSER -> SandboxBrowserApp(
                    page = uiState.browserPage,
                    chromeAiInsight = uiState.chromeAiInsight,
                    onNavigate = { vm.navigateBrowser(it) },
                    onRandomSite = vm::openRandomChromeSite,
                    onAskChromeAi = vm::askChromeAi,
                    onSaveToNotes = vm::saveBrowserPageToNotes
                )
                SandboxAppId.AI_HUB -> SandboxAiHubApp(
                    personas = uiState.personas,
                    selectedPersona = uiState.selectedPersona,
                    messages = uiState.aiHubMessages,
                    speakAloud = uiState.speakAiToAiAloud,
                    onSelectPersona = vm::selectPersona,
                    onToggleSpeakAloud = vm::toggleSpeakAiToAi,
                    onTriggerDebate = vm::triggerAiToAiDebate,
                    onTriggerLiveFactDebate = vm::triggerLiveFactDebate,
                    onSendMessage = vm::sendUserMessageToPersona,
                    onSaveToNotes = vm::savePersonaChatToNotes,
                    onCreatePersona = vm::createCustomPersona,
                    onDeletePersona = vm::deleteCustomPersona,
                    onPreviewVoice = vm::previewPersonaVoice
                )
                SandboxAppId.NOTES -> SandboxNotesApp(
                    notes = notes,
                    onAddNote = vm::addNote,
                    onDeleteNote = vm::deleteNote,
                    onClearNotes = vm::clearNotes
                )
                SandboxAppId.SCREEN_SHARE -> SandboxScreenShareApp(
                    uiState = uiState,
                    onToggleShare = vm::toggleScreenShare,
                    onJumpToApp = { vm.openApp(it) }
                )
                SandboxAppId.VOICE_CHAT -> SandboxVoiceApp(
                    voiceState = voiceState,
                    messages = chatMessages,
                    onToggleMute = vm::toggleMute,
                    onStartListening = vm::startListening,
                    onStopListening = vm::stopListening,
                    onSendMessage = vm::sendUserChatOrNudge
                )
                SandboxAppId.RECENTS -> SandboxRecentsApp(
                    recentApps = uiState.recentApps,
                    onOpenApp = { vm.openApp(it) },
                    onGoHome = vm::goHome
                )
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp

        if (isWide) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        renderPhoneFrame(
                            Modifier
                                .widthIn(max = 410.dp)
                                .fillMaxHeight()
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        SandboxControlPanel(
                            uiState = uiState,
                            voiceState = voiceState,
                            onGrantAccess = vm::grantFullSandboxAccess,
                            onStopControl = vm::stopAndTakeBackControl,
                            onToggleLoop = vm::toggleLoopRunning,
                            onPickNextAction = vm::letAiPickNextAction,
                            onPokeAi = { vm.pokeOrAnnoyAi() },
                            onSelectPace = vm::setPace,
                            onToggleMute = vm::toggleMute,
                            onToggleSpeakAiToAi = vm::toggleSpeakAiToAi,
                            onSelectVoicePreset = vm::setVoicePreset,
                            onPitchChange = vm::setVoicePitch,
                            onRateChange = vm::setVoiceRate,
                            onClearThoughts = vm::clearThoughtFeed,
                            onOpenApp = { vm.openApp(it) }
                        )
                    }
                }
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    CompactSandboxTopBar(
                        statusLabel = uiState.statusBadge.label,
                        statusHex = uiState.statusBadge.hexColor,
                        hasFullControl = uiState.hasFullControl,
                        isMuted = voiceState.isMuted,
                        onGrantAccess = vm::grantFullSandboxAccess,
                        onStopControl = vm::stopAndTakeBackControl,
                        onToggleMute = vm::toggleMute
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = compactPane == MobilePane.PHONE,
                            onClick = { compactPane = MobilePane.PHONE },
                            modifier = Modifier.testTag("nav_sandbox_phone"),
                            icon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = "Live AI Phone") },
                            label = { Text("AI Phone", maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElectricCyan,
                                selectedTextColor = ElectricCyan,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                        NavigationBarItem(
                            selected = compactPane == MobilePane.CONTROL,
                            onClick = { compactPane = MobilePane.CONTROL },
                            modifier = Modifier.testTag("nav_sandbox_control"),
                            icon = { Icon(Icons.Rounded.Psychology, contentDescription = "AI Log & Controls") },
                            label = { Text("AI Log & Voice", maxLines = 1) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = ElectricCyan,
                                selectedTextColor = ElectricCyan,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    if (compactPane == MobilePane.PHONE) {
                        renderPhoneFrame(
                            Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    } else {
                        SandboxControlPanel(
                            uiState = uiState,
                            voiceState = voiceState,
                            onGrantAccess = vm::grantFullSandboxAccess,
                            onStopControl = vm::stopAndTakeBackControl,
                            onToggleLoop = vm::toggleLoopRunning,
                            onPickNextAction = vm::letAiPickNextAction,
                            onPokeAi = { vm.pokeOrAnnoyAi() },
                            onSelectPace = vm::setPace,
                            onToggleMute = vm::toggleMute,
                            onToggleSpeakAiToAi = vm::toggleSpeakAiToAi,
                            onSelectVoicePreset = vm::setVoicePreset,
                            onPitchChange = vm::setVoicePitch,
                            onRateChange = vm::setVoiceRate,
                            onClearThoughts = vm::clearThoughtFeed,
                            onOpenApp = {
                                vm.openApp(it)
                                compactPane = MobilePane.PHONE
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactSandboxTopBar(
    statusLabel: String,
    statusHex: String,
    hasFullControl: Boolean,
    isMuted: Boolean,
    onGrantAccess: () -> Unit,
    onStopControl: () -> Unit,
    onToggleMute: () -> Unit
) {
    val badgeColor = parseSandboxColor(statusHex)
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live AI Phone",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "● $statusLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        maxLines = 1
                    )
                }

                if (!hasFullControl) {
                    Button(
                        onClick = onGrantAccess,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnElectricCyan),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("top_grant_sandbox_button")
                    ) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Grant AI", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                } else {
                    Button(
                        onClick = onStopControl,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralAlert, contentColor = Color(0xFF28060E)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("top_stop_sandbox_button")
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Stop", fontWeight = FontWeight.Bold, maxLines = 1)
                    }
                }

                IconButton(onClick = onToggleMute) {
                    Icon(
                        imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                        contentDescription = "Mute toggle",
                        tint = if (isMuted) CoralAlert else ElectricCyan
                    )
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}
