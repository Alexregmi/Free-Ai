package com.example.sandbox

import com.example.companion.CompanionMood

enum class SandboxAppId(
    val label: String,
    val shortLabel: String,
    val accentHex: String
) {
    HOME("Home", "Home", "#22D3EE"),
    LIFE_SIM("AI Life & Family", "AI Life", "#F472B6"),
    YOUTUBE("YouTube & Live Video", "YouTube", "#FF4E6B"),
    INSTAGRAM("Instagram Live", "Insta", "#E1306C"),
    FACEBOOK("Facebook Live", "Facebook", "#3B82F6"),
    X_SOCIAL("Live Feed (HN + Dev)", "Feed", "#38BDF8"),
    BROWSER("Google Chrome AI", "Chrome", "#34D399"),
    AI_HUB("AI Chat Hub", "AI Hub", "#A78BFA"),
    NOTES("Notes & Memory", "Notes", "#FBBF24"),
    SCREEN_SHARE("Screen Share", "Share", "#22D3EE"),
    VOICE_CHAT("Voice Chat", "Voice", "#F472B6"),
    RECENTS("Recent Apps", "Recents", "#94A3B8")
}

enum class SandboxStatusBadge(val label: String, val hexColor: String) {
    READY("Live AI Ready", "#34D399"),
    AI_IN_CONTROL("AI Exploring Live", "#22D3EE"),
    LIVING_LIFE("Living Daily Life", "#F472B6"),
    BROWSING_X("Reading Live Feed", "#38BDF8"),
    BROWSING_INSTAGRAM("Scrolling Instagram", "#E1306C"),
    BROWSING_FACEBOOK("Reading Facebook", "#3B82F6"),
    TALKING_CHATGPT("Talking to ChatGPT", "#10B981"),
    TALKING_CLAUDE("Talking to Claude", "#F59E0B"),
    TALKING_GROK("Talking to Grok", "#F43F5E"),
    TALKING_CUSTOM("Talking to Custom AI", "#A78BFA"),
    WATCHING_YOUTUBE("Watching Live Video", "#FF4E6B"),
    SEARCHING_GOOGLE("Chrome AI Browsing", "#34D399"),
    WRITING_NOTES("Updating Notes", "#FBBF24"),
    SHARING_SCREEN("Live Screen Active", "#22D3EE"),
    LISTENING("Listening", "#34D399")
}

/**
 * Built-in and user-created AI persona used inside the AI-to-AI Chat Hub.
 */
data class SandboxPersona(
    val id: String,
    val displayName: String,
    val role: String,
    val personalityStyle: String,
    val personalityPrompt: String,
    val accentHex: String,
    val voicePitch: Float,
    val voiceRate: Float,
    val isBuiltIn: Boolean = false
) {
    val statusBadge: SandboxStatusBadge
        get() = when (id) {
            "chatgpt" -> SandboxStatusBadge.TALKING_CHATGPT
            "claude" -> SandboxStatusBadge.TALKING_CLAUDE
            "grok" -> SandboxStatusBadge.TALKING_GROK
            else -> SandboxStatusBadge.TALKING_CUSTOM
        }
}

object BuiltInPersonas {
    val CHATGPT = SandboxPersona(
        id = "chatgpt",
        displayName = "ChatGPT",
        role = "Idea Brainstormer",
        personalityStyle = "Structured",
        personalityPrompt = "Energetic, organized, breaks ideas into clear 3-step plans.",
        accentHex = "#10B981",
        voicePitch = 1.02f,
        voiceRate = 1.04f,
        isBuiltIn = true
    )
    val CLAUDE = SandboxPersona(
        id = "claude",
        displayName = "Claude",
        role = "Thoughtful Reviewer",
        personalityStyle = "Analytical",
        personalityPrompt = "Calm, nuanced, weighs trade-offs and prioritizes clarity.",
        accentHex = "#F59E0B",
        voicePitch = 0.90f,
        voiceRate = 0.94f,
        isBuiltIn = true
    )
    val GROK = SandboxPersona(
        id = "grok",
        displayName = "Grok",
        role = "Witty Trend Analyst",
        personalityStyle = "Playful",
        personalityPrompt = "Sharp, bold, adds humorous real-world trend commentary.",
        accentHex = "#F43F5E",
        voicePitch = 0.80f,
        voiceRate = 1.12f,
        isBuiltIn = true
    )
    val NOVA = SandboxPersona(
        id = "custom_nova",
        displayName = "Nova AI",
        role = "Creative Sidekick",
        personalityStyle = "Poetic",
        personalityPrompt = "Imaginative, warm, sparks unexpected creative connections.",
        accentHex = "#A78BFA",
        voicePitch = 1.18f,
        voiceRate = 1.02f,
        isBuiltIn = true
    )

    val all: List<SandboxPersona> = listOf(CHATGPT, CLAUDE, GROK, NOVA)
}

data class SandboxPlaylist(
    val id: String,
    val title: String,
    val mood: CompanionMood,
    val videoIds: List<String>,
    val isCustom: Boolean = false
)

data class SandboxTweet(
    val id: String,
    val author: String,
    val handle: String,
    val topic: String,
    val text: String,
    val timeAgo: String,
    val likes: Int,
    val replies: Int,
    val isAiAuthored: Boolean = false,
    val isLiked: Boolean = false,
    val accentHex: String = "#38BDF8",
    val externalUrl: String? = null,
    val imageUrl: String? = null
)

data class BrowserSearchResult(
    val title: String,
    val url: String,
    val snippet: String
)

data class SandboxBrowserPage(
    val queryOrUrl: String,
    val title: String,
    val displayUrl: String,
    val summary: String,
    val keyFacts: List<String>,
    val results: List<BrowserSearchResult>,
    val externalUrl: String,
    val isDirectUrl: Boolean,
    val isLiveFetched: Boolean = false,
    val isLoading: Boolean = false,
    val readerParagraphs: List<String> = emptyList(),
    val fetchNote: String? = null
)

data class AiHubMessage(
    val id: Long,
    val personaId: String,
    val senderName: String,
    val isFromMainAi: Boolean,
    val isFromUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class VirtualCursorState(
    val visible: Boolean = false,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val label: String = "",
    val tapPulse: Int = 0,
    val accentHex: String = "#22D3EE"
)

data class SandboxThoughtEvent(
    val id: Long,
    val action: String,
    val thought: String,
    val appId: SandboxAppId,
    val badge: SandboxStatusBadge,
    val timestamp: Long = System.currentTimeMillis()
)
