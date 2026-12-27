package com.example.companion

enum class CompanionMood(val label: String, val hexColor: String, val driveHint: String) {
    CURIOUS("Curious", "#22D3EE", "Eager to discover something unexpected"),
    FOCUSED("Focused", "#818CF8", "Locked into deep research and synthesis"),
    PLAYFUL("Playful", "#FBBF24", "Looking for inspiring or fun ideas"),
    REFLECTIVE("Reflective", "#34D399", "Connecting patterns and jotting quiet thoughts"),
    INSPIRED("Inspired", "#C084FC", "Sparked by art, music, and big questions"),
    RESTLESS("Bored", "#FB7185", "Craving a new video or fresh perspective")
}

enum class ActivityStatus(val label: String, val hexColor: String) {
    PERMISSION_REQUIRED("Permission Required", "#FBBF24"),
    IDLE("Idle", "#94A3B8"),
    AUTONOMOUS_ACTIVE("Autonomous Active", "#34D399"),
    WATCHING_VIDEO("Watching Video", "#22D3EE"),
    EXPLORING("Exploring", "#818CF8"),
    SPEAKING("Speaking", "#C084FC")
}

enum class AutonomousPace(val label: String, val intervalMs: Long) {
    FAST("Fast", 4500L),
    NORMAL("Normal", 8500L),
    RELAXED("Relaxed", 14500L)
}

enum class VoiceState(val label: String) {
    IDLE("Ready"),
    LISTENING("Listening..."),
    THINKING("Thinking..."),
    SPEAKING("Speaking..."),
    MUTED("Muted")
}

enum class VoicePreset(
    val label: String,
    val pitch: Float,
    val rate: Float,
    val description: String
) {
    CALM("Calm", 0.94f, 0.90f, "Warm, relaxed pacing"),
    ENERGETIC("Energetic", 1.12f, 1.14f, "Upbeat, quick delivery"),
    DEEP("Deep", 0.78f, 0.92f, "Grounded, resonant tone"),
    FRIENDLY("Friendly", 1.04f, 1.02f, "Natural everyday voice")
}

data class CuratedVideo(
    val id: String,
    val youtubeId: String,
    val title: String,
    val channel: String,
    val topic: String,
    val duration: String,
    val mood: CompanionMood,
    val reason: String
)

data class ResearchBrief(
    val topic: String,
    val overview: String,
    val keyPoints: List<String>,
    val followUpQuestion: String,
    val category: String
)

enum class WorkspaceTab {
    COMPANION,
    MEDIA,
    NOTES,
    VOICE_CHAT
}
