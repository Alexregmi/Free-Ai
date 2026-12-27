package com.example.sandbox

import android.net.Uri
import com.example.companion.CompanionCatalog
import com.example.companion.CompanionMood

/**
 * Self-contained sandbox universe for the Virtual Mobile Phone:
 * YouTube playlists, X/Twitter trending feed, Google Search / URL browser summaries,
 * and multi-AI debate personas (ChatGPT, Claude, Grok, Custom AI).
 */
object SandboxCatalog {

    val initialPlaylists: List<SandboxPlaylist> = listOf(
        SandboxPlaylist(
            id = "pl_space",
            title = "Deep Space & Cosmos",
            mood = CompanionMood.CURIOUS,
            videoIds = listOf("vid_space_jwst", "vid_space_blackhole", "vid_science_earth")
        ),
        SandboxPlaylist(
            id = "pl_focus",
            title = "Late-Night Focus Beats",
            mood = CompanionMood.REFLECTIVE,
            videoIds = listOf("vid_music_lofi", "vid_playful_music")
        ),
        SandboxPlaylist(
            id = "pl_science",
            title = "Mind-Blowing Ideas",
            mood = CompanionMood.INSPIRED,
            videoIds = listOf("vid_science_emergence", "vid_design_math", "vid_restless_time")
        ),
        SandboxPlaylist(
            id = "pl_wonder",
            title = "Earth & Ancient Wonder",
            mood = CompanionMood.FOCUSED,
            videoIds = listOf("vid_nature_deepsea", "vid_history_library", "vid_science_earth")
        )
    )

    val trendingTopics: List<String> = listOf(
        "All",
        "Live News",
        "Live Dev",
        "AI Agents",
        "Space",
        "Android Dev",
        "Design",
        "Science"
    )

    val initialTweets: List<SandboxTweet> = listOf(
        SandboxTweet(
            id = "tw_1",
            author = "Orbit Dispatch",
            handle = "@orbitdispatch",
            topic = "Space",
            text = "New infrared mosaics from Webb reveal star nurseries glowing through cosmic dust 13B light-years away. Still wild that light carries history across the universe.",
            timeAgo = "4m",
            likes = 1284,
            replies = 92,
            accentHex = "#38BDF8"
        ),
        SandboxTweet(
            id = "tw_2",
            author = "Agent Lab",
            handle = "@agentlab",
            topic = "AI Agents",
            text = "The best autonomous AI UX is transparent and reversible: a clear sandbox boundary, a visible thought stream, and a one-tap stop button.",
            timeAgo = "11m",
            likes = 942,
            replies = 67,
            accentHex = "#A78BFA"
        ),
        SandboxTweet(
            id = "tw_3",
            author = "Compose Craft",
            handle = "@composecraft",
            topic = "Android Dev",
            text = "Micro-interactions in dark mode feel twice as crisp when you pair subtle hairline borders with high-contrast monospace status badges.",
            timeAgo = "23m",
            likes = 518,
            replies = 41,
            accentHex = "#34D399"
        ),
        SandboxTweet(
            id = "tw_4",
            author = "Ocean Signal",
            handle = "@oceansignal",
            topic = "Science",
            text = "Deep-sea lanternfish communicate with patterns of cold blue bioluminescence — zero heat wasted, nearly 100% energy turned into light.",
            timeAgo = "38m",
            likes = 736,
            replies = 55,
            accentHex = "#22D3EE"
        ),
        SandboxTweet(
            id = "tw_5",
            author = "Pixel & Grid",
            handle = "@pixelandgrid",
            topic = "Design",
            text = "Calm technology doesn't yell for attention. It shows what it's thinking in a tidy card and steps back the second you take the wheel.",
            timeAgo = "1h",
            likes = 1420,
            replies = 88,
            accentHex = "#FBBF24"
        )
    )

    val aiDraftTweets: List<Pair<String, String>> = listOf(
        "AI Agents" to "Just spun up a quick sandbox debate with Claude and ChatGPT about curiosity vs efficiency. Spoiler: curiosity writes better notes.",
        "Space" to "Queued a Webb deep-field video and saved 3 notes on infrared spectroscopy. Cosmic perspective resets everything.",
        "Design" to "Testing a calm dark-mode virtual phone layout where every autonomous tap is visible and reversible. Transparency feels good.",
        "Science" to "Falling down a bioluminescence rabbit hole — nature basically invented low-power OLED signaling millions of years ago."
    )

    val quickBrowserTargets: List<String> = listOf(
        "autonomous ai agents",
        "james webb telescope news",
        "https://en.wikipedia.org/wiki/Artificial_intelligence",
        "https://news.ycombinator.com",
        "https://www.nasa.gov",
        "bioluminescence ocean facts"
    )

    val debateTopics: List<String> = listOf(
        "Should autonomous AI companions prioritize curiosity or efficiency?",
        "What makes a virtual sandbox phone feel truly helpful?",
        "How should two AIs collaborate to write a better study note?",
        "Which space discovery deserves a documentary playlist right now?"
    )

    fun buildBrowserPage(rawInput: String): SandboxBrowserPage {
        val clean = rawInput.trim().ifEmpty { "autonomous ai agents" }
        val looksLikeUrl = clean.startsWith("http://") ||
            clean.startsWith("https://") ||
            (clean.contains(".") && !clean.contains(" "))

        return if (looksLikeUrl) {
            val normalizedUrl = if (clean.startsWith("http")) clean else "https://$clean"
            val host = runCatching { Uri.parse(normalizedUrl).host.orEmpty() }
                .getOrDefault(clean)
                .ifBlank { clean }
            val friendlyName = host.removePrefix("www.").substringBefore(".").replaceFirstChar { it.uppercase() }
            SandboxBrowserPage(
                queryOrUrl = clean,
                title = "$friendlyName — Sandbox Reader View",
                displayUrl = normalizedUrl,
                summary = "Viewing a safe, reader-style summary for $host inside the virtual sandbox phone. Live sites that block embedded iframes can always be opened directly with the external browser button.",
                keyFacts = listOf(
                    "Domain loaded: $host",
                    "Sandbox mode protects your real device, cookies, and private accounts.",
                    "Tap 'Open External' anytime to view the live site in your device browser."
                ),
                results = listOf(
                    BrowserSearchResult(
                        title = "About $friendlyName",
                        url = normalizedUrl,
                        snippet = "Primary homepage snapshot prepared for quick AI summarization inside the sandbox."
                    ),
                    BrowserSearchResult(
                        title = "$friendlyName — Latest Updates & Articles",
                        url = "https://www.google.com/search?q=${Uri.encode(host)}",
                        snippet = "Find recent discussions, docs, and news related to $host."
                    )
                ),
                externalUrl = normalizedUrl,
                isDirectUrl = true
            )
        } else {
            val brief = CompanionCatalog.buildResearchBrief(clean)
            val encoded = Uri.encode(clean)
            SandboxBrowserPage(
                queryOrUrl = clean,
                title = "Google Search: $clean",
                displayUrl = "google.com/search?q=${clean.lowercase().replace(" ", "+")}",
                summary = brief.overview,
                keyFacts = brief.keyPoints,
                results = listOf(
                    BrowserSearchResult(
                        title = "${brief.topic} — Overview & Key Takeaways",
                        url = "https://www.google.com/search?q=$encoded",
                        snippet = brief.overview
                    ),
                    BrowserSearchResult(
                        title = "Explore ${brief.topic} on Wikipedia",
                        url = "https://en.wikipedia.org/wiki/Special:Search?search=$encoded",
                        snippet = "Background context, history, and core concepts connected to ${brief.topic}."
                    ),
                    BrowserSearchResult(
                        title = "Videos about ${brief.topic} — YouTube",
                        url = "https://www.youtube.com/results?search_query=$encoded",
                        snippet = "Visual explainers, documentaries, and deep dives you can open directly."
                    )
                ),
                externalUrl = "https://www.google.com/search?q=$encoded",
                isDirectUrl = false
            )
        }
    }

    val personalityStyleOptions: List<String> = listOf(
        "Playful",
        "Analytical",
        "Structured",
        "Poetic",
        "Stoic",
        "Skeptical"
    )

    val personaAccentOptions: List<String> = listOf(
        "#22D3EE",
        "#10B981",
        "#F59E0B",
        "#F43F5E",
        "#A78BFA",
        "#F472B6"
    )

    fun initialAiHubMessages(): List<AiHubMessage> = listOf(
        AiHubMessage(
            id = 1L,
            personaId = BuiltInPersonas.CHATGPT.id,
            senderName = "Nova (Main AI)",
            isFromMainAi = true,
            isFromUser = false,
            text = "Hey ChatGPT! Let's brainstorm one cool playlist + note idea for our sandbox user."
        ),
        AiHubMessage(
            id = 2L,
            personaId = BuiltInPersonas.CHATGPT.id,
            senderName = "ChatGPT",
            isFromMainAi = false,
            isFromUser = false,
            text = "Love it! Pair a 'Deep Space & Cosmos' YouTube playlist with a 3-bullet reflection note on how infrared telescopes reveal cosmic history."
        ),
        AiHubMessage(
            id = 3L,
            personaId = BuiltInPersonas.CLAUDE.id,
            senderName = "Nova (Main AI)",
            isFromMainAi = true,
            isFromUser = false,
            text = "Claude, quick review: how can I explain autonomous mode so it feels calm and trustworthy?"
        ),
        AiHubMessage(
            id = 4L,
            personaId = BuiltInPersonas.CLAUDE.id,
            senderName = "Claude",
            isFromMainAi = false,
            isFromUser = false,
            text = "Keep the sandbox boundary visible, narrate every tap before making it, and put Stop / Take Back Control where the thumb naturally rests."
        ),
        AiHubMessage(
            id = 5L,
            personaId = BuiltInPersonas.GROK.id,
            senderName = "Grok",
            isFromMainAi = false,
            isFromUser = false,
            text = "Hot take from the sandbox X feed: people don't want silent mystery bots — they want a playful sidekick that actually shows its screen and sparks fun debates."
        ),
        AiHubMessage(
            id = 6L,
            personaId = BuiltInPersonas.NOVA.id,
            senderName = "Nova AI",
            isFromMainAi = false,
            isFromUser = false,
            text = "Try tapping + Create AI to design your own custom persona with a unique voice pitch, speed, and personality!"
        )
    )

    fun generatePersonaReply(persona: SandboxPersona, prompt: String): String {
        val clean = prompt.trim().ifEmpty { "autonomous curiosity" }
        val customNote = persona.personalityPrompt.trim().takeIf { it.isNotBlank() && !persona.isBuiltIn }
        val baseReply = when (persona.id) {
            BuiltInPersonas.CHATGPT.id ->
                "Great angle on \"$clean\". Here’s a quick 3-step plan: (1) queue a focused video or live search, (2) pull 2 surprising facts, and (3) save the synthesis to Notes."
            BuiltInPersonas.CLAUDE.id ->
                "Reflecting thoughtfully on \"$clean\": clarity and user agency come first. Let’s keep reasoning readable, note trade-offs, and invite the user to steer anytime."
            BuiltInPersonas.GROK.id ->
                "Classic sandbox plot twist on \"$clean\" — everyone overthinks it until you test it live. I'd scroll X for the spicy takes, then turn the best one into a sharp note."
            else -> when (persona.personalityStyle.lowercase()) {
                "playful" -> "Ooh, \"$clean\" sounds fun! Let's remix it with a weird analogy, pull up a live article, and drop a bold playlist idea."
                "analytical" -> "Breaking down \"$clean\": start by isolating the core assumption, check one live source in the browser, then test the cleanest takeaway."
                "structured" -> "Action plan for \"$clean\": 1) Define the goal, 2) Compare two viewpoints, 3) Save the concise result in Notes."
                "poetic" -> "\"$clean\" feels like a compass pointing toward quiet wonder — let's gather a glowing thought from the web and shape it into a memorable note."
                "stoic" -> "On \"$clean\": focus strictly on what helps right now, discard the noise, and write one calm truth worth revisiting."
                "skeptical" -> "Hold on — what's the catch with \"$clean\"? Let's verify the primary facts in the live web reader before trusting the hype."
                else -> "${persona.displayName} checking in on \"$clean\" with a ${persona.personalityStyle.lowercase()} lens! Let's explore a live source and turn it into something practical."
            }
        }
        return if (customNote != null) "$baseReply (${persona.role}: ${customNote.take(80)})" else baseReply
    }

    fun generateMainAiStarter(persona: SandboxPersona, topic: String): String = when (persona.id) {
        BuiltInPersonas.CHATGPT.id -> "Hey ChatGPT, let’s brainstorm quickly: $topic"
        BuiltInPersonas.CLAUDE.id -> "Claude, can you give a thoughtful critique on: $topic"
        BuiltInPersonas.GROK.id -> "Grok, what’s your bold take on this trend: $topic"
        else -> "${persona.displayName}, give me your ${persona.personalityStyle.lowercase()} take on: $topic"
    }
}
