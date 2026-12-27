package com.example.ai

import com.example.data.AiAgentEntity
import com.example.device.DeviceTelemetry
import org.json.JSONObject

data class AiToolDecision(
    val name: String,
    val argsJson: JSONObject = JSONObject()
)

data class AiResponse(
    val text: String,
    val toolCalls: List<AiToolDecision> = emptyList(),
    val isPlaceholder: Boolean = true
)

data class AutonomyGrants(
    val allowTelemetry: Boolean = true,
    val allowHardware: Boolean = false,
    val allowScreenShare: Boolean = true,
    val allowWebSearch: Boolean = true,
    val allowAppsAndSettings: Boolean = false,
    val allowAutonomousAiTalk: Boolean = true
) {
    val allGranted: Boolean
        get() = allowTelemetry && allowHardware && allowScreenShare &&
            allowWebSearch && allowAppsAndSettings && allowAutonomousAiTalk
}

data class BrainStepDecision(
    val thought: String,
    val spokenSummary: String,
    val toolCall: AiToolDecision? = null,
    val triggerAiDialogue: Boolean = false,
    val dialogueTopic: String = ""
)

/**
 * Single abstraction for all cloud AI calls in AuraControl.
 * Currently backed by PlaceholderAiRepository because Firebase AI Logic setup was declined.
 */
interface AiRepository {
    val isLiveGeminiEnabled: Boolean
    val statusLabel: String
    val availableModels: List<String>

    suspend fun generateCommanderReply(
        prompt: String,
        hasImage: Boolean,
        model: String
    ): Result<AiResponse>

    suspend fun generateAgentReply(
        agent: AiAgentEntity,
        prompt: String,
        contextTranscript: String
    ): Result<String>

    suspend fun planAutonomousStep(
        stepIndex: Int,
        telemetry: DeviceTelemetry,
        screenShareActive: Boolean,
        screenFrameCount: Int,
        grants: AutonomyGrants
    ): Result<BrainStepDecision>
}

/**
 * Clearly labeled sample AI implementation that routes direct commands and autonomous
 * permission-gated actions to real local Android controls with no API key required.
 */
class PlaceholderAiRepository : AiRepository {
    override val isLiveGeminiEnabled: Boolean = false
    override val statusLabel: String = "Sample AI Mode • Live Gemini requires Firebase"
    override val availableModels: List<String> = listOf(
        "gemini-4-hydrogen (Firebase required)",
        "gemini-3.5-flash-lite (Firebase required)"
    )

    override suspend fun generateCommanderReply(
        prompt: String,
        hasImage: Boolean,
        model: String
    ): Result<AiResponse> = runCatching {
        val lower = prompt.lowercase()
        val detectedTools = detectLocalCommands(lower, prompt)

        if (detectedTools.isNotEmpty()) {
            AiResponse(
                text = "[Sample Mode] Executed matching real on-device control action(s). Live Gemini reasoning requires Firebase AI Logic.",
                toolCalls = detectedTools,
                isPlaceholder = true
            )
        } else if (hasImage) {
            AiResponse(
                text = "[Sample Response] Image / screen frame attached! Live multimodal Gemini analysis requires Firebase AI Logic. All real device actions, screen sharing, web search, and voice commands work right away.",
                isPlaceholder = true
            )
        } else {
            AiResponse(
                text = "[Sample Response] You said: \"$prompt\".\n\nLive Gemini requires Firebase AI Logic. Try real local commands anytime: \"search android compose\", \"battery status\", \"turn on flashlight\", \"set volume 60%\", \"open wifi settings\", \"set 5 minute timer\", \"vibrate\", or \"list apps\".",
                isPlaceholder = true
            )
        }
    }

    override suspend fun generateAgentReply(
        agent: AiAgentEntity,
        prompt: String,
        contextTranscript: String
    ): Result<String> = runCatching {
        val snippet = prompt.take(80).replace("\n", " ")
        when (agent.name) {
            "Nexus Core" -> "[Sample • Nexus Core] Autonomous status review for \"$snippet\": telemetry checked, permitted actions queued. Handing off to peer AI for optimization."
            "Architect" -> "[Sample • Architect] Building on peer insight for \"$snippet\": keep frame capture throttled, verify runtime permissions before execution, and log every action result locally."
            "Sentinel" -> "[Sample • Sentinel] Permission guard check on \"$snippet\": only user-granted capability switches are allowed to trigger real Android actions."
            "Strategist" -> "[Sample • Strategist] Recommendation for \"$snippet\": combine voice feedback, periodic screen check-ins, and quick search intents for hands-free mobile workflows."
            else -> "[Sample • ${agent.name}] Responding autonomously to \"$snippet\". Live Gemini dialogue requires Firebase AI Logic."
        }
    }

    override suspend fun planAutonomousStep(
        stepIndex: Int,
        telemetry: DeviceTelemetry,
        screenShareActive: Boolean,
        screenFrameCount: Int,
        grants: AutonomyGrants
    ): Result<BrainStepDecision> = runCatching {
        val phase = stepIndex % 4
        when (phase) {
            0 -> {
                val screenNote = if (screenShareActive && grants.allowScreenShare) {
                    "Screen share active ($screenFrameCount frames captured)."
                } else {
                    "Screen share idle."
                }
                BrainStepDecision(
                    thought = "[Sample AI Brain • Step ${stepIndex + 1}] Checking device health: Battery ${telemetry.batteryPercent}%, ${telemetry.networkLabel}, RAM ${telemetry.usedRamMb}/${telemetry.totalRamMb} MB. $screenNote",
                    spokenSummary = "Battery is at ${telemetry.batteryPercent} percent on ${telemetry.networkLabel}.",
                    toolCall = if (grants.allowTelemetry) AiToolDecision("get_device_status") else null
                )
            }
            1 -> {
                if (grants.allowAutonomousAiTalk) {
                    BrainStepDecision(
                        thought = "[Sample AI Brain • Step ${stepIndex + 1}] Starting autonomous peer-AI discussion between Nexus Core & Architect (no manual prompt required).",
                        spokenSummary = "Consulting peer AI agents about device optimization.",
                        triggerAiDialogue = true,
                        dialogueTopic = "Optimize device at ${telemetry.batteryPercent}% battery on ${telemetry.networkLabel} with ${if (screenShareActive) "live screen share" else "screen idle"}."
                    )
                } else {
                    BrainStepDecision(
                        thought = "[Sample AI Brain • Step ${stepIndex + 1}] Peer AI dialogue skipped because Autonomous AI Talk permission is off.",
                        spokenSummary = "Peer AI talk is currently paused."
                    )
                }
            }
            2 -> {
                val hapticTool = if (grants.allowHardware) {
                    AiToolDecision("vibrate_device", JSONObject().put("durationMs", 180))
                } else null
                BrainStepDecision(
                    thought = if (hapticTool != null) {
                        "[Sample AI Brain • Step ${stepIndex + 1}] Hardware permission granted — sending gentle haptic heartbeat to confirm autonomous control."
                    } else {
                        "[Sample AI Brain • Step ${stepIndex + 1}] Hardware permission is OFF — respecting user consent and skipping haptic/torch controls."
                    },
                    spokenSummary = if (hapticTool != null) "Autonomous heartbeat pulse sent." else "Skipping hardware control without permission.",
                    toolCall = hapticTool
                )
            }
            else -> {
                val listTool = if (grants.allowAppsAndSettings) {
                    AiToolDecision("list_launchable_apps")
                } else null
                BrainStepDecision(
                    thought = if (listTool != null) {
                        "[Sample AI Brain • Step ${stepIndex + 1}] Apps permission granted — indexing visible installed apps for fast autonomous routing."
                    } else {
                        "[Sample AI Brain • Step ${stepIndex + 1}] Apps & Settings permission is OFF — standing by for next telemetry & peer-AI cycle."
                    },
                    spokenSummary = if (listTool != null) "Refreshed available device apps." else "Cycle complete. Monitoring.",
                    toolCall = listTool
                )
            }
        }
    }

    private fun detectLocalCommands(lower: String, raw: String): List<AiToolDecision> {
        val calls = mutableListOf<AiToolDecision>()

        // Web search detection
        val searchPrefixes = listOf("search for ", "search ", "google ", "look up ", "find ")
        val matchedSearch = searchPrefixes.firstOrNull { lower.startsWith(it) }
        if (matchedSearch != null) {
            val query = raw.substring(matchedSearch.length).trim()
            if (query.isNotEmpty()) {
                calls.add(AiToolDecision("web_search", JSONObject().put("query", query)))
                return calls
            }
        }

        if ("flashlight" in lower || "torch" in lower) {
            val turnOff = "off" in lower || "disable" in lower || "stop" in lower
            calls.add(AiToolDecision("toggle_flashlight", JSONObject().put("enabled", !turnOff)))
        }
        if ("battery" in lower || "status" in lower || "ram" in lower || "storage" in lower || "memory" in lower) {
            calls.add(AiToolDecision("get_device_status"))
        }
        if ("volume" in lower) {
            val pctMatch = Regex("""(\d{1,3})\s*%?""").find(lower)
            val pct = pctMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 100) ?: 60
            val stream = when {
                "ring" in lower -> "ring"
                "alarm" in lower -> "alarm"
                "notif" in lower -> "notification"
                else -> "media"
            }
            calls.add(AiToolDecision("set_volume", JSONObject().put("stream", stream).put("percent", pct)))
        }
        if ("wifi" in lower || "wi-fi" in lower) {
            calls.add(AiToolDecision("open_settings", JSONObject().put("panel", "wifi")))
        } else if ("bluetooth" in lower) {
            calls.add(AiToolDecision("open_settings", JSONObject().put("panel", "bluetooth")))
        } else if ("display" in lower || "brightness" in lower) {
            calls.add(AiToolDecision("open_settings", JSONObject().put("panel", "display")))
        } else if ("accessibility" in lower) {
            calls.add(AiToolDecision("open_settings", JSONObject().put("panel", "accessibility")))
        } else if ("settings" in lower) {
            calls.add(AiToolDecision("open_settings", JSONObject().put("panel", "main")))
        }
        if ("timer" in lower) {
            val num = Regex("""(\d+)""").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 5
            val seconds = if ("sec" in lower) num else num * 60
            calls.add(AiToolDecision("set_timer", JSONObject().put("seconds", seconds).put("label", "Aura Timer")))
        }
        if ("alarm" in lower) {
            calls.add(AiToolDecision("set_alarm", JSONObject().put("hour", 7).put("minute", 30).put("label", "Aura Alarm")))
        }
        if ("vibrate" in lower) {
            calls.add(AiToolDecision("vibrate_device", JSONObject().put("durationMs", 300)))
        }
        if ("camera" in lower) {
            calls.add(AiToolDecision("open_camera"))
        }
        if ("list" in lower && "app" in lower) {
            calls.add(AiToolDecision("list_launchable_apps"))
        }
        if ("clipboard" in lower && "read" in lower) {
            calls.add(AiToolDecision("read_clipboard"))
        }
        if (lower.startsWith("speak ") || lower.startsWith("say ")) {
            val toSpeak = raw.substringAfter(" ").trim()
            if (toSpeak.isNotEmpty()) {
                calls.add(AiToolDecision("speak_aloud", JSONObject().put("text", toSpeak)))
            }
        }
        if (lower.startsWith("open ") && calls.isEmpty()) {
            val appQuery = raw.substringAfter(" ", "").trim()
            if (appQuery.isNotEmpty()) {
                calls.add(AiToolDecision("open_app", JSONObject().put("query", appQuery)))
            }
        }

        return calls
    }
}
