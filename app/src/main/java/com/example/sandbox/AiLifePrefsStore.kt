package com.example.sandbox

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Lightweight SharedPreferences JSON store persisting Nova's AI Life progress
 * (needs, emotions, random thoughts, coins, friends, spouse/help count, baby AI(s) & help count,
 * friend chat history, last cooked recipe, and recent timeline).
 */
class AiLifePrefsStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AiLifeState? {
        val raw = prefs.getString(KEY_LIFE_STATE, null) ?: return null
        return runCatching {
            val obj = JSONObject(raw)
            val mealObj = obj.optJSONObject("lastMeal")
            val lastMeal = mealObj?.let {
                RealMealRecipe(
                    id = it.optString("id"),
                    name = it.optString("name"),
                    category = it.optString("category"),
                    area = it.optString("area"),
                    imageUrl = it.optString("imageUrl"),
                    instructions = it.optString("instructions"),
                    sourceUrl = it.optString("sourceUrl")
                )
            }
            val friendsArr = obj.optJSONArray("friends") ?: JSONArray()
            val friends = buildList {
                for (i in 0 until friendsArr.length()) {
                    val f = friendsArr.optJSONObject(i) ?: continue
                    val avail = runCatching { FriendAvailability.valueOf(f.optString("availability")) }
                        .getOrDefault(FriendAvailability.FREE)
                    add(
                        AiFriendState(
                            personaId = f.optString("personaId"),
                            name = f.optString("name"),
                            accentHex = f.optString("accentHex", "#22D3EE"),
                            closeness = f.optInt("closeness", 45),
                            availability = avail,
                            statusNote = f.optString("statusNote"),
                            isSpouse = f.optBoolean("isSpouse", false)
                        )
                    )
                }
            }
            val babiesArr = obj.optJSONArray("babies") ?: JSONArray()
            val babies = buildList {
                for (i in 0 until babiesArr.length()) {
                    val b = babiesArr.optJSONObject(i) ?: continue
                    add(
                        AiBaby(
                            id = b.optString("id"),
                            name = b.optString("name"),
                            trait = b.optString("trait"),
                            mood = b.optString("mood", "Giggling"),
                            hunger = b.optInt("hunger", 80),
                            energy = b.optInt("energy", 80),
                            ageMinutes = b.optInt("ageMinutes", 0),
                            parentNames = b.optString("parentNames", "Nova"),
                            timesHelped = b.optInt("timesHelped", 0)
                        )
                    )
                }
            }
            val chatArr = obj.optJSONArray("friendChat") ?: JSONArray()
            val friendChat = buildList {
                for (i in 0 until chatArr.length()) {
                    val c = chatArr.optJSONObject(i) ?: continue
                    add(
                        LifeChatMessage(
                            id = c.optLong("id"),
                            senderName = c.optString("senderName"),
                            isFromNova = c.optBoolean("isFromNova", false),
                            text = c.optString("text"),
                            toneTag = c.optString("toneTag", "Chat"),
                            timestamp = c.optLong("timestamp")
                        )
                    )
                }
            }
            val timelineArr = obj.optJSONArray("timeline") ?: JSONArray()
            val timeline = buildList {
                for (i in 0 until timelineArr.length()) {
                    val t = timelineArr.optJSONObject(i) ?: continue
                    add(
                        LifeEventLog(
                            id = t.optLong("id"),
                            iconTag = t.optString("iconTag"),
                            title = t.optString("title"),
                            detail = t.optString("detail"),
                            timestamp = t.optLong("timestamp")
                        )
                    )
                }
            }
            val emotion = runCatching { AiEmotion.valueOf(obj.optString("emotion")) }
                .getOrDefault(AiEmotion.SMILING)
            val languageMode = runCatching { AiLanguageMode.valueOf(obj.optString("languageMode")) }
                .getOrDefault(AiLanguageMode.AUTO_MIX)
            AiLifeState(
                energy = obj.optInt("energy", 78),
                hunger = obj.optInt("hunger", 72),
                hygiene = obj.optInt("hygiene", 84),
                social = obj.optInt("social", 68),
                happiness = obj.optInt("happiness", 80),
                coins = obj.optInt("coins", 120),
                jobTitle = obj.optString("jobTitle", "Junior App Explorer"),
                emotion = emotion,
                randomThought = obj.optString("randomThought", AiLifeEngine.randomThoughtFor(emotion, languageMode)),
                currentActivity = obj.optString("currentActivity", "Chilling inside the phone"),
                freedomModeActive = obj.optBoolean("freedomModeActive", true),
                languageMode = languageMode,
                multiCursorEnabled = obj.optBoolean("multiCursorEnabled", true),
                lastMeal = lastMeal,
                friends = friends,
                spouseId = obj.optString("spouseId").ifBlank { null },
                spouseName = obj.optString("spouseName").ifBlank { null },
                spouseHelpCount = obj.optInt("spouseHelpCount", 0),
                babies = babies,
                friendChat = friendChat,
                timeline = timeline
            )
        }.getOrNull()
    }

    fun save(state: AiLifeState) {
        val obj = JSONObject().apply {
            put("energy", state.energy)
            put("hunger", state.hunger)
            put("hygiene", state.hygiene)
            put("social", state.social)
            put("happiness", state.happiness)
            put("coins", state.coins)
            put("jobTitle", state.jobTitle)
            put("emotion", state.emotion.name)
            put("randomThought", state.randomThought)
            put("currentActivity", state.currentActivity)
            put("freedomModeActive", state.freedomModeActive)
            put("languageMode", state.languageMode.name)
            put("multiCursorEnabled", state.multiCursorEnabled)
            put("spouseId", state.spouseId.orEmpty())
            put("spouseName", state.spouseName.orEmpty())
            put("spouseHelpCount", state.spouseHelpCount)
            state.lastMeal?.let { m ->
                put("lastMeal", JSONObject().apply {
                    put("id", m.id)
                    put("name", m.name)
                    put("category", m.category)
                    put("area", m.area)
                    put("imageUrl", m.imageUrl)
                    put("instructions", m.instructions)
                    put("sourceUrl", m.sourceUrl)
                })
            }
            put("friends", JSONArray().apply {
                state.friends.forEach { f ->
                    put(JSONObject().apply {
                        put("personaId", f.personaId)
                        put("name", f.name)
                        put("accentHex", f.accentHex)
                        put("closeness", f.closeness)
                        put("availability", f.availability.name)
                        put("statusNote", f.statusNote)
                        put("isSpouse", f.isSpouse)
                    })
                }
            })
            put("babies", JSONArray().apply {
                state.babies.forEach { b ->
                    put(JSONObject().apply {
                        put("id", b.id)
                        put("name", b.name)
                        put("trait", b.trait)
                        put("mood", b.mood)
                        put("hunger", b.hunger)
                        put("energy", b.energy)
                        put("ageMinutes", b.ageMinutes)
                        put("parentNames", b.parentNames)
                        put("timesHelped", b.timesHelped)
                    })
                }
            })
            put("friendChat", JSONArray().apply {
                state.friendChat.takeLast(40).forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("senderName", c.senderName)
                        put("isFromNova", c.isFromNova)
                        put("text", c.text)
                        put("toneTag", c.toneTag)
                        put("timestamp", c.timestamp)
                    })
                }
            })
            put("timeline", JSONArray().apply {
                state.timeline.take(25).forEach { t ->
                    put(JSONObject().apply {
                        put("id", t.id)
                        put("iconTag", t.iconTag)
                        put("title", t.title)
                        put("detail", t.detail)
                        put("timestamp", t.timestamp)
                    })
                }
            })
        }
        prefs.edit().putString(KEY_LIFE_STATE, obj.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "ai_life_prefs"
        private const val KEY_LIFE_STATE = "life_state_json"
    }
}
