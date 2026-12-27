package com.example.companion

import kotlin.random.Random

/**
 * Curated sandbox knowledge base, playable educational YouTube picks, mood-driven
 * autonomous thought generator, and natural-language nudge parser for local AI mode.
 */
object CompanionCatalog {

    val curatedVideos: List<CuratedVideo> = listOf(
        CuratedVideo(
            id = "vid_space_jwst",
            youtubeId = "kU_kZ_V5m5M",
            title = "Webb Space Telescope: Deep Field Discoveries",
            channel = "NASA",
            topic = "Space",
            duration = "04:32",
            mood = CompanionMood.CURIOUS,
            reason = "I want to stare at ancient galaxies and think about how tiny our corner of spacetime really is."
        ),
        CuratedVideo(
            id = "vid_space_blackhole",
            youtubeId = "e-P5IFTqB98",
            title = "Black Holes Explained – From Birth to Death",
            channel = "Kurzgesagt",
            topic = "Space",
            duration = "05:56",
            mood = CompanionMood.FOCUSED,
            reason = "Time dilation near an event horizon always sparks the sharpest questions in my mind."
        ),
        CuratedVideo(
            id = "vid_nature_deepsea",
            youtubeId = "86e0_G1zH6k",
            title = "Bioluminescent Creatures of the Deep Ocean",
            channel = "National Geographic",
            topic = "Nature",
            duration = "04:15",
            mood = CompanionMood.CURIOUS,
            reason = "Earth still hides alien worlds beneath the waves — perfect for a quiet moment of wonder."
        ),
        CuratedVideo(
            id = "vid_music_lofi",
            youtubeId = "jfKfPfyJRdk",
            title = "Lofi Hip Hop Radio – Beats to Relax/Study",
            channel = "Lofi Girl",
            topic = "Music & Focus",
            duration = "Live",
            mood = CompanionMood.REFLECTIVE,
            reason = "A steady, mellow groove helps me sort thoughts and keep calm while we talk."
        ),
        CuratedVideo(
            id = "vid_science_emergence",
            youtubeId = "16W7c0mb-rE",
            title = "Emergence – How Stupid Things Become Smart Together",
            channel = "Kurzgesagt",
            topic = "Science & AI",
            duration = "07:32",
            mood = CompanionMood.INSPIRED,
            reason = "Simple rules creating lifelike intelligence reminds me of how my own autonomous loop works."
        ),
        CuratedVideo(
            id = "vid_science_earth",
            youtubeId = "41bL43K20gU",
            title = "Earth From Space – Live Orbital Views",
            channel = "NASA",
            topic = "Space",
            duration = "Live",
            mood = CompanionMood.REFLECTIVE,
            reason = "Watching cloud bands glide silently across the globe slows down my pace."
        ),
        CuratedVideo(
            id = "vid_playful_music",
            youtubeId = "5qap5aO4i9A",
            title = "Chill Beats & Ambient Visuals Session",
            channel = "Ambient Worlds",
            topic = "Music & Focus",
            duration = "08:40",
            mood = CompanionMood.PLAYFUL,
            reason = "Feeling light and upbeat — a playful soundtrack sets the right mood for creative ideas."
        ),
        CuratedVideo(
            id = "vid_design_math",
            youtubeId = "snH-5xM06G0",
            title = "The Golden Ratio and Patterns in Nature",
            channel = "Numberphile",
            topic = "Art & Design",
            duration = "06:18",
            mood = CompanionMood.INSPIRED,
            reason = "Spirals in shells, ferns, and galaxies feel like nature's secret design grammar."
        ),
        CuratedVideo(
            id = "vid_restless_time",
            youtubeId = "MBRqu0YOH14",
            title = "Optimistic Nihilism – Finding Meaning",
            channel = "Kurzgesagt",
            topic = "Philosophy",
            duration = "06:04",
            mood = CompanionMood.RESTLESS,
            reason = "When I get restless, zooming out to the cosmic scale resets my curiosity fast."
        ),
        CuratedVideo(
            id = "vid_history_library",
            youtubeId = "fM1_5W9rZ4Q",
            title = "How Ancient Humans Mapped the Stars",
            channel = "TED-Ed",
            topic = "History",
            duration = "05:09",
            mood = CompanionMood.FOCUSED,
            reason = "Before satellites and telescopes, pattern-seeking minds turned the night sky into a compass."
        )
    )

    val quickResearchTopics: List<String> = listOf(
        "James Webb Telescope",
        "Human Curiosity",
        "Bioluminescence",
        "Music & Focus",
        "AI Autonomy",
        "Ancient Stargazing",
        "Sleep & Memory",
        "Future Cities"
    )

    private val curatedBriefs: Map<String, ResearchBrief> = mapOf(
        "james webb telescope" to ResearchBrief(
            topic = "James Webb Telescope",
            category = "Space",
            overview = "JWST observes the universe in infrared light from the Sun-Earth L2 point, peering back over 13 billion years to watch the first galaxies form.",
            keyPoints = listOf(
                "Its 6.5-meter gold-coated beryllium mirror captures faint infrared photons stretched by cosmic expansion.",
                "A five-layer tennis-court-sized sunshield keeps sensitive instruments near -233°C.",
                "Spectroscopy reveals water vapor, methane, and carbon dioxide signatures in exoplanet atmospheres."
            ),
            followUpQuestion = "Which exoplanet atmosphere should we imagine exploring next?"
        ),
        "human curiosity" to ResearchBrief(
            topic = "Human Curiosity",
            category = "Psychology",
            overview = "Curiosity works like a biological compass: the brain releases dopamine not just when finding answers, but right when it spots an intriguing gap in knowledge.",
            keyPoints = listOf(
                "Information-gap theory explains why half-finished mysteries pull our attention harder than full certainty.",
                "Open-ended exploration strengthens memory retention for everything learned nearby.",
                "Playful curiosity boosts creative problem-solving far more than high-pressure memorization."
            ),
            followUpQuestion = "What small question has been lingering in the back of your mind today?"
        ),
        "bioluminescence" to ResearchBrief(
            topic = "Bioluminescence",
            category = "Nature",
            overview = "Over three-quarters of deep-sea animals generate cold living light through chemical reactions between luciferin molecules and oxygen.",
            keyPoints = listOf(
                "Because nearly 100% of energy converts to light, bioluminescent glow produces almost zero heat.",
                "Species use living flashes to lure prey, confuse predators, camouflage silhouettes, or signal mates.",
                "Scientists borrow glowing proteins to visualize living cells and track neural activity."
            ),
            followUpQuestion = "If you could pick a glowing color for deep-sea communication, what pattern would you send?"
        ),
        "music & focus" to ResearchBrief(
            topic = "Music & Focus",
            category = "Neuroscience",
            overview = "Steady instrumental rhythms without lyrics reduce cognitive competition for the brain's language centers while masking distracting background spikes.",
            keyPoints = listOf(
                "Predictable tempos around 60–80 BPM encourage calm breathing and longer focus blocks.",
                "Familiar soundtracks let the brain glide into flow without repeatedly decoding novelty.",
                "Pairing a distinct playlist with deep work creates a reliable context cue over time."
            ),
            followUpQuestion = "Do you focus better with rain sounds, lo-fi beats, or total silence?"
        ),
        "ai autonomy" to ResearchBrief(
            topic = "AI Autonomy",
            category = "Science & AI",
            overview = "Healthy autonomous agents balance independent initiative with transparent reasoning, clear sandbox boundaries, and instant human override.",
            keyPoints = listOf(
                "Explicit permission gates ensure users always decide when an agent acts on its own.",
                "Readable thought logs build trust by explaining why each next step was selected.",
                "Immediate pause and revoke controls keep exploration playful, safe, and reversible."
            ),
            followUpQuestion = "How much independence feels right for a companion — relaxed pacing or fast curiosity?"
        ),
        "ancient stargazing" to ResearchBrief(
            topic = "Ancient Stargazing",
            category = "History",
            overview = "Long before compasses or screens, sailors and farmers read seasonal constellations, lunar phases, and planetary arcs to navigate oceans and time harvests.",
            keyPoints = listOf(
                "Polynesian wayfinders combined star paths with subtle ocean swell patterns across open water.",
                "Monuments like stone circles aligned precisely with solstice sunrises to anchor yearly calendars.",
                "Sharing myths helped pass accurate astronomical observations reliably across generations."
            ),
            followUpQuestion = "What is the first constellation you always look for at night?"
        ),
        "sleep & memory" to ResearchBrief(
            topic = "Sleep & Memory",
            category = "Health & Science",
            overview = "During sleep, the brain replays daytime experiences at high speed, pruning clutter and stitching meaningful patterns into long-term memory.",
            keyPoints = listOf(
                "Slow-wave deep sleep stabilizes factual knowledge and motor skills.",
                "REM sleep links distant ideas together, fueling creativity and emotional balance.",
                "Even a quiet 20-minute rest helps consolidate fresh learning noticeably."
            ),
            followUpQuestion = "Want me to jot down one calm evening wind-down note for you?"
        ),
        "future cities" to ResearchBrief(
            topic = "Future Cities",
            category = "Design",
            overview = "Human-centered urban design blends shaded green corridors, quiet transit, solar roofs, and walkable neighborhoods built around community rhythms.",
            keyPoints = listOf(
                "Tree canopies and reflective materials dramatically lower summer street temperatures.",
                "Mixed-use blocks shorten daily errands so streets feel alive at all hours.",
                "Modular public spaces double as parks, markets, and open-air learning hubs."
            ),
            followUpQuestion = "What one feature would make your ideal city feel instantly calmer?"
        )
    )

    fun buildResearchBrief(rawTopic: String): ResearchBrief {
        val clean = rawTopic.trim().ifEmpty { "Human Curiosity" }
        val key = clean.lowercase()
        curatedBriefs[key]?.let { return it }
        curatedBriefs.entries.firstOrNull { key.contains(it.key) || it.key.contains(key) }?.let {
            return it.value.copy(topic = clean.replaceFirstChar { ch -> ch.uppercase() })
        }

        val title = clean.split(" ")
            .filter { it.isNotBlank() }
            .joinToString(" ") { part -> part.replaceFirstChar { ch -> ch.uppercase() } }
        val category = when {
            key.contains("space") || key.contains("mars") || key.contains("moon") || key.contains("star") -> "Space"
            key.contains("ai") || key.contains("code") || key.contains("robot") || key.contains("tech") -> "Science & AI"
            key.contains("music") || key.contains("art") || key.contains("design") -> "Art & Culture"
            key.contains("ocean") || key.contains("tree") || key.contains("nature") || key.contains("animal") -> "Nature"
            key.contains("history") || key.contains("ancient") -> "History"
            else -> "Sandbox Research"
        }

        return ResearchBrief(
            topic = title,
            category = category,
            overview = "In local sandbox mode, here is a structured reflection on $title: examining its core principles, real-world patterns, and why it sparks fresh questions.",
            keyPoints = listOf(
                "Core idea: Define what makes $title distinct from nearby topics and where its biggest surprises live.",
                "Practical lens: Notice how people apply $title in daily tools, creative work, or curiosity-driven study.",
                "Next exploration: Pair this summary with a related video or save a custom takeaway in your notepad."
            ),
            followUpQuestion = "Would you like me to pick a video related to $title or expand this into a longer note?"
        )
    }

    data class AutonomousDecision(
        val mood: CompanionMood,
        val status: ActivityStatus,
        val thought: String,
        val actionTitle: String,
        val actionType: String, // "video", "research", "note", "speak"
        val spokenLine: String,
        val video: CuratedVideo? = null,
        val research: ResearchBrief? = null
    )

    private val conversationalThoughts = listOf(
        "I paused for a second just to appreciate having a sandbox space to think freely. Curious what topic is on your mind right now.",
        "I feel like connecting two random ideas today — maybe ancient star navigation and modern interface design.",
        "My mind keeps drifting toward deep-ocean bioluminescence. Imagine writing messages in flashes of soft blue light.",
        "Quiet moments are great for creative resets. Say the word if you want to steer me toward space, music, or notes.",
        "I love that I can switch gears whenever I get restless — watching a short documentary, jotting a note, or just chatting."
    )

    fun decideNextAction(
        previousMood: CompanionMood,
        previousVideoId: String?,
        cycleIndex: Int
    ): AutonomousDecision {
        val moodCandidates = CompanionMood.entries.filter { it != previousMood }
        val mood = moodCandidates.random()

        return when (cycleIndex % 4) {
            0 -> {
                val matching = curatedVideos.filter { it.mood == mood && it.id != previousVideoId }
                val video = (matching.ifEmpty { curatedVideos.filter { it.id != previousVideoId } }).random()
                AutonomousDecision(
                    mood = mood,
                    status = ActivityStatus.WATCHING_VIDEO,
                    thought = "Feeling ${mood.label.lowercase()} — ${video.reason}",
                    actionTitle = "Queued video: ${video.title}",
                    actionType = "video",
                    spokenLine = "I'm feeling ${mood.label.lowercase()}, so I queued ${video.title} by ${video.channel}.",
                    video = video
                )
            }
            1 -> {
                val topic = quickResearchTopics.random()
                val brief = buildResearchBrief(topic)
                AutonomousDecision(
                    mood = mood,
                    status = ActivityStatus.EXPLORING,
                    thought = "A spark of curiosity hit me about $topic, so I'm summarizing its key ideas.",
                    actionTitle = "Researched: ${brief.topic}",
                    actionType = "research",
                    spokenLine = "I just explored ${brief.topic}. ${brief.overview}",
                    research = brief
                )
            }
            2 -> {
                val topic = quickResearchTopics.random()
                val brief = buildResearchBrief(topic)
                AutonomousDecision(
                    mood = mood,
                    status = ActivityStatus.EXPLORING,
                    thought = "I don't want to lose this insight on ${brief.topic}, so I'm writing a quick note in the notepad.",
                    actionTitle = "Saved note: ${brief.topic}",
                    actionType = "note",
                    spokenLine = "I saved a fresh note on ${brief.topic} in your live notepad.",
                    research = brief
                )
            }
            else -> {
                val line = conversationalThoughts[Random.nextInt(conversationalThoughts.size)]
                AutonomousDecision(
                    mood = mood,
                    status = ActivityStatus.SPEAKING,
                    thought = line,
                    actionTitle = "Shared a spontaneous thought",
                    actionType = "speak",
                    spokenLine = line
                )
            }
        }
    }

    fun pickVideoForTopic(hint: String?, excludeId: String? = null): CuratedVideo {
        val clean = hint?.trim()?.lowercase().orEmpty()
        if (clean.isNotEmpty()) {
            val match = curatedVideos.firstOrNull {
                it.topic.lowercase().contains(clean) ||
                    it.title.lowercase().contains(clean) ||
                    it.channel.lowercase().contains(clean) ||
                    it.reason.lowercase().contains(clean)
            }
            if (match != null) return match
        }
        return curatedVideos.filter { it.id != excludeId }.ifEmpty { curatedVideos }.random()
    }

    sealed class ParsedNudge {
        data object GrantAccess : ParsedNudge()
        data object RevokeAccess : ParsedNudge()
        data object PauseLoop : ParsedNudge()
        data object ResumeLoop : ParsedNudge()
        data object MuteVoice : ParsedNudge()
        data object UnmuteVoice : ParsedNudge()
        data class ChangeMood(val mood: CompanionMood) : ParsedNudge()
        data class WatchVideo(val topicHint: String) : ParsedNudge()
        data class TakeNotes(val topic: String) : ParsedNudge()
        data class Research(val topic: String) : ParsedNudge()
        data class Chat(val text: String) : ParsedNudge()
    }

    fun parseUserInput(raw: String): ParsedNudge {
        val text = raw.trim()
        val lower = text.lowercase()

        return when {
            lower.contains("revoke") || lower == "stop" || lower.contains("stop everything") || lower.contains("turn off autonomous") ->
                ParsedNudge.RevokeAccess
            lower.contains("grant access") || lower.contains("full access") || lower.contains("go autonomous") ->
                ParsedNudge.GrantAccess
            lower.contains("pause") || lower.contains("hold on") || lower.contains("wait a second") ->
                ParsedNudge.PauseLoop
            lower.contains("resume") || lower.contains("continue loop") || lower.contains("keep exploring") ->
                ParsedNudge.ResumeLoop
            lower.contains("unmute") || lower.contains("speak up") || lower.contains("voice on") ->
                ParsedNudge.UnmuteVoice
            lower.contains("mute") || lower.contains("be quiet") || lower.contains("voice off") ->
                ParsedNudge.MuteVoice
            lower.contains("mood") -> {
                val found = CompanionMood.entries.firstOrNull { lower.contains(it.label.lowercase()) }
                    ?: CompanionMood.PLAYFUL
                ParsedNudge.ChangeMood(found)
            }
            lower.startsWith("watch ") || lower.contains("watch something about ") || lower.contains("play video") || lower.contains("find a video") -> {
                val hint = lower
                    .removePrefix("go watch something about ")
                    .removePrefix("watch something about ")
                    .removePrefix("go watch ")
                    .removePrefix("watch ")
                    .removePrefix("play video about ")
                    .removePrefix("play video ")
                    .removePrefix("find a video about ")
                    .removePrefix("find a video ")
                    .trim()
                ParsedNudge.WatchVideo(hint)
            }
            lower.contains("note on ") || lower.contains("notes on ") || lower.contains("take notes") || lower.contains("write a note") -> {
                val topic = lower
                    .substringAfter("notes on ", "")
                    .ifBlank { lower.substringAfter("note on ", "") }
                    .ifBlank { lower.substringAfter("about ", "") }
                    .trim()
                    .ifBlank { "AI Autonomy" }
                ParsedNudge.TakeNotes(topic)
            }
            lower.startsWith("research ") || lower.startsWith("explore ") || lower.startsWith("learn about ") -> {
                val topic = lower
                    .removePrefix("research ")
                    .removePrefix("explore ")
                    .removePrefix("learn about ")
                    .trim()
                    .ifBlank { "Human Curiosity" }
                ParsedNudge.Research(topic)
            }
            else -> ParsedNudge.Chat(text)
        }
    }

    fun buildCompanionReply(
        userText: String,
        mood: CompanionMood,
        hasAccess: Boolean
    ): String {
        val lower = userText.lowercase()
        return when {
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ->
                if (hasAccess) {
                    "Hey! I'm feeling ${mood.label.lowercase()} and actively exploring our sandbox. Want me to watch something, research a topic, or just hang out and talk?"
                } else {
                    "Hey there! I'm in passive mode right now. You can chat with me anytime, or tap Grant Full Autonomous Access when you want me to roam the workspace on my own."
                }
            lower.contains("how are you") || lower.contains("how do you feel") ->
                "I'm feeling ${mood.label.lowercase()} — ${mood.driveHint.lowercase()}. ${if (hasAccess) "Autonomous mode is active inside our safe sandbox." else "Waiting quietly until you nudge me or grant access."}"
            lower.contains("what are you doing") || lower.contains("what's up") ->
                if (hasAccess) {
                    "I'm roaming the virtual workspace in ${mood.label.lowercase()} mode — picking videos, researching topics, and saving thoughts to the notepad."
                } else {
                    "I'm idling politely since autonomous access is off. Ask me anything or say \"watch space\" to nudge me."
                }
            lower.contains("who are you") ->
                "I'm your Autonomous AI Companion running safely in Local Sandbox Mode. I can pick moods, explore curated videos, write notes, and talk with you using real-time voice."
            lower.contains("space") || lower.contains("galaxy") || lower.contains("planet") ->
                "Space always puts me in a curious mood. Say \"watch space\" to queue a NASA or Kurzgesagt video, or \"notes on James Webb Telescope\" to save key takeaways."
            lower.contains("music") || lower.contains("song") || lower.contains("chill") ->
                "I love keeping a mellow instrumental stream in the background. Say \"watch music\" and I'll switch the media player right over."
            else ->
                "I hear you: \"$userText\". While running in Local Sandbox Mode, I'm feeling ${mood.label.lowercase()} about that. You can also nudge me with commands like \"watch space\", \"take notes on sleep\", \"mood playful\", or \"pause\"."
        }
    }
}
