package com.example.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * Declares all real Android device control tools exposed to Gemini via Function Calling.
 */
object DeviceToolsSchema {

    fun buildToolsArray(): JSONArray {
        val declarations = JSONArray()
            .put(fn(
                "get_device_status",
                "Read live Android telemetry: battery percentage, charging status, network type, RAM, storage, volume levels, flashlight state, model, and Android version.",
                JSONObject()
            ))
            .put(fn(
                "toggle_flashlight",
                "Turn the device rear flashlight / torch ON or OFF.",
                JSONObject().put("enabled", prop("boolean", "true to turn on, false to turn off")),
                listOf("enabled")
            ))
            .put(fn(
                "set_volume",
                "Adjust device audio stream volume percentage (0 to 100).",
                JSONObject()
                    .put("stream", propEnum("Audio stream to adjust", listOf("media", "ring", "alarm", "notification")))
                    .put("percent", prop("integer", "Volume level from 0 to 100")),
                listOf("stream", "percent")
            ))
            .put(fn(
                "set_alarm",
                "Create a real alarm in the device Clock app.",
                JSONObject()
                    .put("hour", prop("integer", "Hour in 24-hour format (0-23)"))
                    .put("minute", prop("integer", "Minute (0-59)"))
                    .put("label", prop("string", "Optional alarm label")),
                listOf("hour", "minute")
            ))
            .put(fn(
                "set_timer",
                "Start a real countdown timer in the device Clock app.",
                JSONObject()
                    .put("seconds", prop("integer", "Duration in seconds"))
                    .put("label", prop("string", "Optional timer label")),
                listOf("seconds")
            ))
            .put(fn(
                "open_app",
                "Launch an installed Android app by name (e.g., Chrome, YouTube, Maps, Camera, Settings, Messages, Clock, Spotify, Calculator) or package name.",
                JSONObject().put("query", prop("string", "App name or package name")),
                listOf("query")
            ))
            .put(fn(
                "open_settings",
                "Open a specific Android system settings panel.",
                JSONObject().put(
                    "panel",
                    propEnum(
                        "System settings screen to open",
                        listOf(
                            "main", "wifi", "bluetooth", "display", "sound", "battery",
                            "airplane", "location", "apps", "accessibility",
                            "notifications", "datetime", "security", "storage", "app_info"
                        )
                    )
                ),
                listOf("panel")
            ))
            .put(fn(
                "dial_number",
                "Open the phone dialer pre-filled with a phone number.",
                JSONObject().put("phoneNumber", prop("string", "Phone number to dial")),
                listOf("phoneNumber")
            ))
            .put(fn(
                "send_sms_draft",
                "Open the SMS messaging app pre-filled with recipient and message body.",
                JSONObject()
                    .put("phoneNumber", prop("string", "Recipient phone number"))
                    .put("message", prop("string", "Message body")),
                listOf("message")
            ))
            .put(fn(
                "send_email_draft",
                "Open the email composer pre-filled with recipient, subject, and body.",
                JSONObject()
                    .put("to", prop("string", "Recipient email address"))
                    .put("subject", prop("string", "Email subject"))
                    .put("body", prop("string", "Email body")),
                listOf("subject", "body")
            ))
            .put(fn(
                "open_url",
                "Open a web URL in the browser.",
                JSONObject().put("url", prop("string", "Full URL starting with https:// or http://")),
                listOf("url")
            ))
            .put(fn(
                "web_search",
                "Run a web search on the device.",
                JSONObject().put("query", prop("string", "Search query")),
                listOf("query")
            ))
            .put(fn(
                "open_maps",
                "Open Maps navigation or search for a place or address.",
                JSONObject().put("query", prop("string", "Place name, address, or search query")),
                listOf("query")
            ))
            .put(fn(
                "create_calendar_event",
                "Open the Calendar app pre-filled with a new event.",
                JSONObject()
                    .put("title", prop("string", "Event title"))
                    .put("description", prop("string", "Event description"))
                    .put("location", prop("string", "Event location"))
                    .put("minutesFromNow", prop("integer", "Start offset in minutes from now"))
                    .put("durationMinutes", prop("integer", "Event duration in minutes")),
                listOf("title")
            ))
            .put(fn(
                "set_clipboard",
                "Copy text to the Android system clipboard.",
                JSONObject().put("text", prop("string", "Text to copy")),
                listOf("text")
            ))
            .put(fn(
                "read_clipboard",
                "Read the current text stored in the Android clipboard.",
                JSONObject()
            ))
            .put(fn(
                "share_text",
                "Open the Android Share Sheet to send text to another app.",
                JSONObject()
                    .put("text", prop("string", "Text to share"))
                    .put("title", prop("string", "Share title")),
                listOf("text")
            ))
            .put(fn(
                "vibrate_device",
                "Trigger haptic vibration feedback on the device.",
                JSONObject().put("durationMs", prop("integer", "Duration in milliseconds (50-1500)")),
                listOf("durationMs")
            ))
            .put(fn(
                "speak_aloud",
                "Speak text aloud through the device speaker using Text-to-Speech.",
                JSONObject().put("text", prop("string", "Text to speak aloud")),
                listOf("text")
            ))
            .put(fn(
                "send_notification",
                "Post a local Android notification with a title and message.",
                JSONObject()
                    .put("title", prop("string", "Notification title"))
                    .put("message", prop("string", "Notification body")),
                listOf("title", "message")
            ))
            .put(fn(
                "open_camera",
                "Launch the Android Camera app.",
                JSONObject()
            ))
            .put(fn(
                "list_launchable_apps",
                "List names of installed launchable apps visible to AuraControl.",
                JSONObject()
            ))

        return JSONArray().put(JSONObject().put("function_declarations", declarations))
    }

    private fun fn(
        name: String,
        description: String,
        properties: JSONObject,
        required: List<String> = emptyList()
    ): JSONObject {
        val params = JSONObject()
            .put("type", "OBJECT")
            .put("properties", properties)
        if (required.isNotEmpty()) {
            params.put("required", JSONArray(required))
        }
        return JSONObject()
            .put("name", name)
            .put("description", description)
            .put("parameters", params)
    }

    private fun prop(type: String, description: String): JSONObject =
        JSONObject()
            .put("type", type.uppercase())
            .put("description", description)

    private fun propEnum(description: String, values: List<String>): JSONObject =
        JSONObject()
            .put("type", "STRING")
            .put("description", description)
            .put("enum", JSONArray(values))
}
