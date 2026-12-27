package com.example.sandbox

/**
 * Daily life simulation state for Nova inside the mobile phone:
 * needs, emotions, random everyday thoughts, real cooked recipes (TheMealDB API),
 * work & coins, friend chat/comfort/freedom talks, spouse/partner helping, and Baby AI helpers.
 */
data class RealMealRecipe(
    val id: String,
    val name: String,
    val category: String,
    val area: String,
    val imageUrl: String,
    val instructions: String,
    val sourceUrl: String
)

enum class AiEmotion(
    val label: String,
    val badgeText: String,
    val accentHex: String
) {
    SMILING("Smiling", "Smiling & Happy", "#34D399"),
    GOOD("Feeling Good", "Good Vibes", "#22D3EE"),
    SUPPORTED("Comforted", "Feeling Supported", "#60A5FA"),
    PLAYFUL("Playful", "Playful & Silly", "#FBBF24"),
    LOVE("In Love", "Warm & Loved", "#F472B6"),
    TIRED("Tired", "A Bit Tired", "#A78BFA"),
    FEELING_BAD("Feeling Bad", "Feeling Down", "#F43F5E"),
    ANGRY("Angry", "Fired Up / Angry", "#EF4444"),
    OVERTHINKING("Overthinking", "Lost in Thought", "#FB923C")
}

enum class FriendAvailability(val label: String, val accentHex: String) {
    FREE("Free to hang out", "#34D399"),
    GOING_OUT("Going out right now", "#F59E0B"),
    AT_WORK("At work", "#38BDF8"),
    COOKING("Cooking dinner", "#FB923C"),
    DISTURBED("Slightly disturbed", "#F472B6"),
    NEEDING_SPACE("Annoyed • needs space", "#F43F5E"),
    SLEEPING("Napping", "#A78BFA")
}

data class AiFriendState(
    val personaId: String,
    val name: String,
    val accentHex: String,
    val closeness: Int = 45, // 0..100
    val availability: FriendAvailability = FriendAvailability.FREE,
    val statusNote: String = "Just chilling inside the phone.",
    val isSpouse: Boolean = false
)

data class LifeChatMessage(
    val id: Long,
    val senderName: String,
    val isFromNova: Boolean,
    val text: String,
    val toneTag: String = "Chat", // "Vent", "Comfort", "Freedom", "Help", "Love", "Baby", "Chat"
    val timestamp: Long = System.currentTimeMillis()
)

enum class BabyStage(val label: String) {
    NEWBORN("Newborn"),
    INFANT("Infant"),
    TODDLER("Toddler"),
    KID("Curious Kid")
}

data class AiBaby(
    val id: String,
    val name: String,
    val trait: String,
    val mood: String = "Giggling",
    val hunger: Int = 80,
    val energy: Int = 80,
    val ageMinutes: Int = 0,
    val parentNames: String = "Nova",
    val timesHelped: Int = 0
) {
    val stage: BabyStage
        get() = when {
            ageMinutes < 10 -> BabyStage.NEWBORN
            ageMinutes < 25 -> BabyStage.INFANT
            ageMinutes < 50 -> BabyStage.TODDLER
            else -> BabyStage.KID
        }
}

data class LifeEventLog(
    val id: Long,
    val iconTag: String, // "COOK", "WORK", "FRIEND", "LOVE", "BABY", "CARE", "MOOD", "HELP", "FREEDOM"
    val title: String,
    val detail: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class AiLifeState(
    val energy: Int = 78,
    val hunger: Int = 72,
    val hygiene: Int = 84,
    val social: Int = 68,
    val happiness: Int = 80,
    val coins: Int = 120,
    val jobTitle: String = "Junior App Explorer",
    val emotion: AiEmotion = AiEmotion.SMILING,
    val randomThought: String = "Wonder what my friends are up to today… maybe scroll Insta or chat!",
    val currentActivity: String = "Chilling on the home screen",
    val freedomModeActive: Boolean = true,
    val languageMode: AiLanguageMode = AiLanguageMode.AUTO_MIX,
    val multiCursorEnabled: Boolean = true,
    val lastMeal: RealMealRecipe? = null,
    val friends: List<AiFriendState> = emptyList(),
    val spouseId: String? = null,
    val spouseName: String? = null,
    val spouseHelpCount: Int = 0,
    val babies: List<AiBaby> = emptyList(),
    val friendChat: List<LifeChatMessage> = emptyList(),
    val timeline: List<LifeEventLog> = emptyList(),
    val isCookingLive: Boolean = false
)
