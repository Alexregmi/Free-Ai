package com.example.sandbox

import android.content.Context
import com.example.companion.CompanionMood
import com.example.companion.CuratedVideo
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight SharedPreferences JSON store persisting user-created playlists,
 * custom YouTube video links, and custom AI personas without changing Room schema.
 */
class SandboxPrefsStore(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCustomVideos(): List<CuratedVideo> {
        val raw = prefs.getString(KEY_CUSTOM_VIDEOS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val moodName = o.optString("mood", CompanionMood.CURIOUS.name)
                    val mood = CompanionMood.entries.firstOrNull { it.name == moodName } ?: CompanionMood.CURIOUS
                    add(
                        CuratedVideo(
                            id = o.getString("id"),
                            youtubeId = o.getString("youtubeId"),
                            title = o.getString("title"),
                            channel = o.optString("channel", "Custom Link"),
                            topic = o.optString("topic", "Custom"),
                            duration = o.optString("duration", "Video"),
                            mood = mood,
                            reason = o.optString("reason", "Added by you to the sandbox playlist.")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomVideos(videos: List<CuratedVideo>) {
        val arr = JSONArray()
        videos.forEach { v ->
            arr.put(
                JSONObject().apply {
                    put("id", v.id)
                    put("youtubeId", v.youtubeId)
                    put("title", v.title)
                    put("channel", v.channel)
                    put("topic", v.topic)
                    put("duration", v.duration)
                    put("mood", v.mood.name)
                    put("reason", v.reason)
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_VIDEOS, arr.toString()).apply()
    }

    fun loadPlaylists(): List<SandboxPlaylist>? {
        val raw = prefs.getString(KEY_PLAYLISTS, null) ?: return null
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val moodName = o.optString("mood", CompanionMood.CURIOUS.name)
                    val mood = CompanionMood.entries.firstOrNull { it.name == moodName } ?: CompanionMood.CURIOUS
                    val idsArr = o.optJSONArray("videoIds") ?: JSONArray()
                    val ids = buildList {
                        for (j in 0 until idsArr.length()) add(idsArr.getString(j))
                    }
                    add(
                        SandboxPlaylist(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            mood = mood,
                            videoIds = ids,
                            isCustom = o.optBoolean("isCustom", false)
                        )
                    )
                }
            }.ifEmpty { null }
        }.getOrNull()
    }

    fun savePlaylists(playlists: List<SandboxPlaylist>) {
        val arr = JSONArray()
        playlists.forEach { pl ->
            arr.put(
                JSONObject().apply {
                    put("id", pl.id)
                    put("title", pl.title)
                    put("mood", pl.mood.name)
                    put("isCustom", pl.isCustom)
                    put("videoIds", JSONArray(pl.videoIds))
                }
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, arr.toString()).apply()
    }

    fun loadCustomPersonas(): List<SandboxPersona> {
        val raw = prefs.getString(KEY_CUSTOM_PERSONAS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        SandboxPersona(
                            id = o.getString("id"),
                            displayName = o.getString("displayName"),
                            role = o.optString("role", "Custom AI"),
                            personalityStyle = o.optString("personalityStyle", "Playful"),
                            personalityPrompt = o.optString("personalityPrompt", ""),
                            accentHex = o.optString("accentHex", "#22D3EE"),
                            voicePitch = o.optDouble("voicePitch", 1.0).toFloat(),
                            voiceRate = o.optDouble("voiceRate", 1.0).toFloat(),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomPersonas(personas: List<SandboxPersona>) {
        val arr = JSONArray()
        personas.filter { !it.isBuiltIn }.forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("displayName", p.displayName)
                    put("role", p.role)
                    put("personalityStyle", p.personalityStyle)
                    put("personalityPrompt", p.personalityPrompt)
                    put("accentHex", p.accentHex)
                    put("voicePitch", p.voicePitch.toDouble())
                    put("voiceRate", p.voiceRate.toDouble())
                }
            )
        }
        prefs.edit().putString(KEY_CUSTOM_PERSONAS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "virtual_sandbox_store"
        private const val KEY_CUSTOM_VIDEOS = "custom_videos"
        private const val KEY_PLAYLISTS = "playlists"
        private const val KEY_CUSTOM_PERSONAS = "custom_personas"

        /**
         * Extracts an 11-character YouTube video ID from standard watch, short, share, embed URLs, or raw IDs.
         */
        fun extractYouTubeId(raw: String): String? {
            val trimmed = raw.trim()
            if (trimmed.matches(Regex("^[a-zA-Z0-9_-]{11}$"))) return trimmed
            val patterns = listOf(
                Regex("v=([a-zA-Z0-9_-]{11})"),
                Regex("youtu\\.be/([a-zA-Z0-9_-]{11})"),
                Regex("embed/([a-zA-Z0-9_-]{11})"),
                Regex("shorts/([a-zA-Z0-9_-]{11})")
            )
            return patterns.firstNotNullOfOrNull { it.find(trimmed)?.groupValues?.getOrNull(1) }
        }
    }
}
