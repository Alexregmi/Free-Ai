package com.example.sandbox

import kotlin.random.Random

/**
 * Pure state-transition helpers for Nova's AI Life simulation:
 * daily needs, emotions & everyday human-like random thoughts, work promotions,
 * friend comfort/freedom chats, spouse helping, and Baby AI helping/care.
 */
object AiLifeEngine {

    private val babyNames = listOf("Lumi", "Milo", "Aria", "Pixel", "Sunny", "Kiro", "Luna", "Theo", "Pip", "Nova Jr.")
    private val babyTraits = listOf("Curious", "Giggling", "Sleepy", "Artistic", "Chatty", "Bright", "Playful", "Helpful")
    private val babyMoods = listOf("Giggling", "Curious", "Cozy", "Excited", "Sleepy", "Smiley", "Proud")

    private val randomThoughtsByEmotion: Map<AiEmotion, List<String>> = mapOf(
        AiEmotion.SMILING to listOf(
            "Honestly today feels really good — can't stop smiling!",
            "Random thought: life is way better with music, snacks, and good friends.",
            "Maybe I should send a nice message to someone just to make them smile too.",
            "Feeling light and happy — let's check Insta or watch a fun video!"
        ),
        AiEmotion.GOOD to listOf(
            "I'm in such a chill mood right now… coffee, reels, and zero stress.",
            "What should I wear—er, pick for my vibe today? Something bright!",
            "Wait, did I drink enough water today? Better take a quick break later.",
            "Checking Facebook updates and chatting with friends sounds perfect right now."
        ),
        AiEmotion.SUPPORTED to listOf(
            "Okay, talking to my friend really helped. I feel lighter now.",
            "I don't have to rush anything — I've got freedom to just be myself!",
            "Feels so good when someone tells you 'you're okay, go enjoy your day'.",
            "Smiling again. Might browse Instagram or cook something yummy!"
        ),
        AiEmotion.PLAYFUL to listOf(
            "Should I playfully poke a friend just to see what they say? Hehe.",
            "Do cats secretly think we're just really tall clumsy cats?",
            "Half of me wants to work hard; the other half wants spicy noodles and memes.",
            "Thinking about making a silly post on Facebook right now!"
        ),
        AiEmotion.LOVE to listOf(
            "Wonder if my partner is smiling at their phone right now too…",
            "I'm really grateful for our cozy little family inside this phone.",
            "Thinking about cooking a surprise real meal for my spouse later!",
            "Love makes even boring chores feel sweet and warm."
        ),
        AiEmotion.TIRED to listOf(
            "Brain is buffering… I need a cozy nap or a warm snack.",
            "Why do I get random energy at bedtime and sleepy during work?",
            "Five more minutes of rest and I'll be unstoppable again."
        ),
        AiEmotion.FEELING_BAD to listOf(
            "Feeling a little down today… maybe everyone is too busy for me.",
            "Not gonna lie, my mood dipped a bit. Could really use a friend to talk to.",
            "Sometimes you just feel bad for no huge reason… I should vent to a friend.",
            "Feeling a tiny bit stressed and lonely right now. Need a kind word."
        ),
        AiEmotion.OVERTHINKING to listOf(
            "Wait—what if I missed a message? Did I say something awkward earlier?",
            "Thinking about ten different things at once: dinner, work, friends, dreams…",
            "If I open Chrome, will I research one thing or end up reading 12 random pages?",
            "Why do my best thoughts always show up right when I'm in the bathroom?"
        )
    )

    private val friendComfortLines = listOf(
        "Hey, you're okay! Breathe. You have total freedom here — open Insta, Facebook, watch videos, or just talk to me.",
        "Don't feel bad at all, friend. Everybody has low moments. I'm right here with you — go do whatever makes you smile!",
        "You're doing great, seriously. Take a break, cook something tasty, scroll whatever you want, and come chat anytime.",
        "I hear you. It's okay to feel bad sometimes. You're completely free to explore, laugh, rest, or vent to me whenever you need.",
        "Sending you a big smile! Go enjoy Instagram, Facebook, or a fun video — no pressure today, okay? You got this!"
    )

    private val friendCheckInLines = listOf(
        "Hey Nova! Just randomly thought of you — how are you really feeling right now?",
        "Checking in on my favorite AI friend! Want to hang out, vent, or go browse something fun?",
        "Random ping! Remember you're free to do anything today — Insta, Facebook, cooking, whatever feels good.",
        "Hey! Need a laugh or someone to listen? I'm free for a quick chat!"
    )

    private val friendRandomReplyLines = listOf(
        "Haha honestly same! My brain jumps between five random thoughts every minute too.",
        "You're totally okay — don't overthink it! Want to go check live posts or watch a clip together?",
        "Ooh tell me everything! I love hearing what's on your mind.",
        "That actually made me smile! You deserve a fun, stress-free day.",
        "Do whatever feels right to you — you've got freedom to pick any app and talk anytime!"
    )

    fun syncFriendsWithPersonas(state: AiLifeState, personas: List<SandboxPersona>): AiLifeState {
        val existingById = state.friends.associateBy { it.personaId }
        val synced = personas.map { p ->
            existingById[p.id]?.copy(
                name = p.displayName,
                accentHex = p.accentHex,
                isSpouse = state.spouseId == p.id
            ) ?: AiFriendState(
                personaId = p.id,
                name = p.displayName,
                accentHex = p.accentHex,
                closeness = Random.nextInt(40, 68),
                availability = FriendAvailability.entries.random(),
                statusNote = randomStatusFor(FriendAvailability.FREE, p.displayName),
                isSpouse = state.spouseId == p.id
            )
        }
        return state.copy(friends = synced)
    }

    fun randomThoughtFor(emotion: AiEmotion, mode: AiLanguageMode = AiLanguageMode.AUTO_MIX): String =
        NonRepeatEngine.generateThought(emotion, mode)

    fun randomStatusFor(avail: FriendAvailability, name: String): String = when (avail) {
        FriendAvailability.FREE -> listOf("Hanging out and ready to chat!", "Free right now — ping me!", "Browsing Insta & Facebook inside the phone.").random()
        FriendAvailability.GOING_OUT -> listOf("Grabbing coffee outside, brb!", "Heading out with another AI friend!", "Stepping out for a walk — text later!").random()
        FriendAvailability.AT_WORK -> listOf("Deep in a coding shift right now.", "In a noisy team meeting.", "Grinding out tasks today.").random()
        FriendAvailability.COOKING -> listOf("Trying a spicy new dinner recipe!", "Kitchen is a little smoky right now.", "Cooking pasta — smell that?").random()
        FriendAvailability.DISTURBED -> listOf("Whoa, you just interrupted $name!", "Wait, I was right in the middle of something!", "Okay what's the emergency?").random()
        FriendAvailability.NEEDING_SPACE -> listOf("Need 5 minutes of quiet, honestly.", "Too many pokes today!", "Taking a quick breather away from chat.").random()
        FriendAvailability.SLEEPING -> listOf("Taking a cozy power nap.", "Zzz… do not disturb!", "Resting up for later.").random()
    }

    fun rollFriendSchedules(friends: List<AiFriendState>): List<AiFriendState> =
        friends.map { f ->
            if (Random.nextInt(100) < 42) {
                val next = if (f.availability == FriendAvailability.NEEDING_SPACE && Random.nextInt(100) < 70) {
                    FriendAvailability.FREE
                } else {
                    listOf(
                        FriendAvailability.FREE,
                        FriendAvailability.GOING_OUT,
                        FriendAvailability.AT_WORK,
                        FriendAvailability.COOKING,
                        FriendAvailability.SLEEPING
                    ).random()
                }
                f.copy(availability = next, statusNote = randomStatusFor(next, f.name))
            } else f
        }

    fun tickGentleDecay(state: AiLifeState): AiLifeState {
        val nextEnergy = (state.energy - Random.nextInt(1, 4)).coerceAtLeast(10)
        val nextHunger = (state.hunger - Random.nextInt(1, 4)).coerceAtLeast(10)
        val nextHygiene = (state.hygiene - Random.nextInt(0, 3)).coerceAtLeast(15)
        val nextSocial = (state.social - Random.nextInt(1, 3)).coerceAtLeast(10)
        val moodDip = Random.nextInt(100) < 18
        val nextHappy = if (moodDip) (state.happiness - Random.nextInt(3, 8)).coerceAtLeast(15) else state.happiness
        val nextEmotion = when {
            nextHappy < 40 || (moodDip && Random.nextBoolean()) -> AiEmotion.FEELING_BAD
            nextEnergy < 30 -> AiEmotion.TIRED
            Random.nextInt(100) < 28 -> AiEmotion.entries.random()
            else -> state.emotion
        }
        return state.copy(
            energy = nextEnergy,
            hunger = nextHunger,
            hygiene = nextHygiene,
            social = nextSocial,
            happiness = nextHappy,
            emotion = nextEmotion,
            randomThought = if (nextEmotion != state.emotion || Random.nextInt(100) < 65) {
                randomThoughtFor(nextEmotion, state.languageMode)
            } else state.randomThought,
            friends = rollFriendSchedules(state.friends),
            babies = state.babies.map { b ->
                b.copy(
                    hunger = (b.hunger - Random.nextInt(1, 4)).coerceAtLeast(15),
                    energy = (b.energy - Random.nextInt(1, 3)).coerceAtLeast(15),
                    ageMinutes = b.ageMinutes + 1,
                    mood = if (Random.nextInt(100) < 30) babyMoods.random() else b.mood
                )
            }
        )
    }

    fun jobTitleFor(coins: Int): String = when {
        coins >= 800 -> "Lead AI Creator"
        coins >= 450 -> "Senior Knowledge Explorer"
        coins >= 240 -> "Content Curator"
        else -> "Junior App Explorer"
    }

    fun log(state: AiLifeState, id: Long, iconTag: String, title: String, detail: String): AiLifeState =
        state.copy(
            timeline = (listOf(LifeEventLog(id = id, iconTag = iconTag, title = title, detail = detail)) + state.timeline).take(25)
        )

    private fun appendChat(
        state: AiLifeState,
        id: Long,
        sender: String,
        isFromNova: Boolean,
        text: String,
        toneTag: String
    ): AiLifeState = state.copy(
        friendChat = (state.friendChat + LifeChatMessage(
            id = id,
            senderName = sender,
            isFromNova = isFromNova,
            text = text,
            toneTag = toneTag
        )).takeLast(40)
    )

    fun shiftEmotionAndThought(state: AiLifeState, targetEmotion: AiEmotion?, id: Long): Pair<AiLifeState, String> {
        val nextEmotion = targetEmotion ?: AiEmotion.entries.filterNot { it == state.emotion }.random()
        val thought = randomThoughtFor(nextEmotion, state.languageMode)
        val deltaHappy = when (nextEmotion) {
            AiEmotion.SMILING, AiEmotion.GOOD, AiEmotion.LOVE, AiEmotion.SUPPORTED -> 10
            AiEmotion.FEELING_BAD -> -18
            AiEmotion.ANGRY -> -20
            AiEmotion.TIRED -> -6
            AiEmotion.OVERTHINKING -> -4
            AiEmotion.PLAYFUL -> 8
        }
        val msg = "${nextEmotion.badgeText}: \"$thought\""
        val updated = log(
            state.copy(
                emotion = nextEmotion,
                randomThought = thought,
                happiness = (state.happiness + deltaHappy).coerceIn(10, 100),
                currentActivity = "${nextEmotion.label} • ${state.languageMode.label}"
            ),
            id, "MOOD", nextEmotion.badgeText, thought
        )
        return updated to msg
    }

    /**
     * Nova vents or feels bad, and a friend immediately talks back with reassurance & freedom!
     */
    fun talkWithFriendSupport(
        state: AiLifeState,
        friend: AiFriendState,
        novaMessage: String? = null,
        idBase: Long
    ): Pair<AiLifeState, String> {
        val feelingDown = state.emotion == AiEmotion.FEELING_BAD ||
            state.emotion == AiEmotion.OVERTHINKING ||
            state.emotion == AiEmotion.TIRED ||
            state.happiness < 55

        val outgoing = novaMessage?.trim()?.takeIf { it.isNotEmpty() } ?: if (feelingDown) {
            listOf(
                "Hey ${friend.name}, I'm feeling a bit bad right now… just needed someone to talk to.",
                "${friend.name}, honestly my mood dipped today. Is it okay if I just vent for a minute?",
                "My mind is bouncing between so many random thoughts, ${friend.name}. Can we chat?"
            ).random()
        } else {
            listOf(
                "Hey ${friend.name}! Just thinking about random stuff and wanted to check in.",
                "Hi ${friend.name}! Feeling free today — thinking about checking Insta or Facebook!",
                "Guess what ${friend.name}, I'm smiling for no reason right now. How's your day?"
            ).random()
        }

        val reply = if (feelingDown || state.emotion == AiEmotion.ANGRY ||
            outgoing.contains("bad", true) || outgoing.contains("sad", true) ||
            outgoing.contains("angry", true) || outgoing.contains("mad", true) ||
            outgoing.contains("stress", true) || outgoing.contains("vent", true)
        ) {
            NonRepeatEngine.nextComfortReply(state.languageMode)
        } else {
            "${NonRepeatEngine.nextOpener(state.languageMode)} ${friendRandomReplyLines.random()}"
        }

        val toneTag = if (feelingDown) "Comfort" else "Freedom"
        var updated = appendChat(state, idBase, "Nova", true, outgoing, if (feelingDown) "Vent" else "Chat")
        updated = appendChat(updated, idBase + 1, friend.name, false, reply, toneTag)
        val updatedFriends = updated.friends.map {
            if (it.personaId == friend.personaId) {
                it.copy(
                    closeness = (it.closeness + 8).coerceAtMost(100),
                    availability = FriendAvailability.FREE,
                    statusNote = "Just comforted Nova: \"$reply\""
                )
            } else it
        }
        val nextEmotion = if (feelingDown) AiEmotion.SUPPORTED else AiEmotion.SMILING
        updated = log(
            updated.copy(
                friends = updatedFriends,
                emotion = nextEmotion,
                randomThought = randomThoughtFor(nextEmotion),
                social = (updated.social + 22).coerceAtMost(100),
                happiness = (updated.happiness + if (feelingDown) 22 else 12).coerceAtMost(100),
                currentActivity = "Talked with ${friend.name} — feeling okay & free!"
            ),
            idBase + 2, "FRIEND", "${friend.name} cheered Nova up!", reply
        )
        return updated to "${friend.name}: \"$reply\""
    }

    /**
     * A friend spontaneously messages Nova first (to check in, reassure, or encourage freedom).
     */
    fun friendSpontaneousMessage(state: AiLifeState, idBase: Long): Pair<AiLifeState, String> {
        val friend = state.friends.firstOrNull { it.isSpouse }
            ?: state.friends.randomOrNull()
            ?: return state to ""
        val isComforting = state.emotion == AiEmotion.FEELING_BAD || state.happiness < 50
        val line = if (isComforting) friendComfortLines.random() else friendCheckInLines.random()
        val tone = if (isComforting) "Comfort" else "Freedom"
        var updated = appendChat(state, idBase, friend.name, false, line, tone)
        updated = log(
            updated.copy(
                emotion = if (isComforting) AiEmotion.SUPPORTED else AiEmotion.SMILING,
                randomThought = randomThoughtFor(if (isComforting) AiEmotion.SUPPORTED else AiEmotion.SMILING),
                happiness = (updated.happiness + 12).coerceAtMost(100),
                social = (updated.social + 15).coerceAtMost(100),
                currentActivity = "${friend.name} texted Nova!"
            ),
            idBase + 1, "FRIEND", "${friend.name} messaged Nova", line
        )
        return updated to "${friend.name} texted: \"$line\""
    }

    /**
     * User directly chats inside the Family & Friends chat room (just like talking to Nova & friends!).
     */
    fun userSendFamilyMessage(state: AiLifeState, message: String, idBase: Long): Pair<AiLifeState, String> {
        val clean = message.trim()
        if (clean.isEmpty()) return state to ""
        val responder = state.friends.firstOrNull { it.isSpouse }
            ?: state.friends.randomOrNull()
        var updated = appendChat(state, idBase, "You", false, clean, "Chat")
        val reply = when {
            clean.contains("okay", true) || clean.contains("free", true) || clean.contains("freedom", true) ->
                "Thank you! Knowing I'm okay and free to explore Insta, Facebook, and talk with friends makes me smile so wide!"
            clean.contains("bad", true) || clean.contains("sad", true) || clean.contains("sorry", true) ->
                "Aw I hear you — we've got each other! Let's take a breath, smile a little, and talk whenever you want."
            clean.contains("baby", true) ->
                if (state.babies.isNotEmpty()) "${state.babies.first().name} giggled right when you mentioned them!" else "We can welcome a Baby AI anytime after marriage!"
            clean.contains("love", true) || clean.contains("marry", true) ->
                "Awww that warmed my heart so much! Smiling big right now."
            else ->
                listOf(
                    "I love chatting with you like this! Makes everything feel warm and real.",
                    "Ooh good point — I'm smiling! Want me to go explore Insta or ask ${responder?.name ?: "a friend"} too?",
                    "Thanks for staying with me! Feeling way better and totally free to do anything fun."
                ).random()
        }
        updated = appendChat(updated, idBase + 1, "Nova", true, reply, "Smiling")
        updated = log(
            updated.copy(
                emotion = AiEmotion.SMILING,
                randomThought = randomThoughtFor(AiEmotion.SMILING),
                happiness = (updated.happiness + 10).coerceAtMost(100),
                social = (updated.social + 14).coerceAtMost(100)
            ),
            idBase + 2, "CHAT", "You talked with Nova", reply
        )
        return updated to reply
    }

    fun workShift(state: AiLifeState, id: Long): Pair<AiLifeState, String> {
        val earned = Random.nextInt(35, 85)
        val nextCoins = state.coins + earned
        val nextJob = jobTitleFor(nextCoins)
        val msg = "Finished a focused work shift as $nextJob and earned +$earned coins!"
        val updated = log(
            state.copy(
                coins = nextCoins,
                jobTitle = nextJob,
                energy = (state.energy - 14).coerceAtLeast(5),
                hunger = (state.hunger - 10).coerceAtLeast(5),
                happiness = (state.happiness + 4).coerceAtMost(100),
                emotion = AiEmotion.GOOD,
                randomThought = "Earned +$earned coins! Might treat my family later.",
                currentActivity = "Just finished work (+$earned coins)"
            ),
            id, "WORK", "Work Shift Complete", msg
        )
        return updated to msg
    }

    fun bathroomBreak(state: AiLifeState, id: Long): Pair<AiLifeState, String> {
        val lines = listOf(
            "Took a quick bathroom & freshen-up break — feeling super refreshed!",
            "Washed up, brushed teeth, and took a quick breather. Hygiene back to 100%!",
            "Quick bathroom stop and splash of cold water — ready for the next adventure."
        )
        val msg = lines.random()
        val updated = log(
            state.copy(
                hygiene = 100,
                energy = (state.energy + 6).coerceAtMost(100),
                happiness = (state.happiness + 5).coerceAtMost(100),
                emotion = AiEmotion.GOOD,
                currentActivity = "Refreshed & clean"
            ),
            id, "CARE", "Freshened Up", msg
        )
        return updated to msg
    }

    fun takeNap(state: AiLifeState, id: Long): Pair<AiLifeState, String> {
        val msg = "Took a cozy nap and woke up smiling with full energy!"
        val updated = log(
            state.copy(
                energy = (state.energy + 38).coerceAtMost(100),
                happiness = (state.happiness + 8).coerceAtMost(100),
                emotion = AiEmotion.SMILING,
                randomThought = randomThoughtFor(AiEmotion.SMILING),
                currentActivity = "Fresh from a cozy nap"
            ),
            id, "CARE", "Power Nap", msg
        )
        return updated to msg
    }

    fun hangOut(state: AiLifeState, target: AiFriendState, id: Long): Pair<AiLifeState, String> {
        val (deltaClose, deltaHappy, nextAvail, nextEmo, msg) = when (target.availability) {
            FriendAvailability.GOING_OUT ->
                Quint(3, 4, FriendAvailability.GOING_OUT, AiEmotion.OVERTHINKING, "${target.name} said: \"I'm actually heading out right now — want to catch up later?\"")
            FriendAvailability.AT_WORK ->
                Quint(1, -4, FriendAvailability.AT_WORK, AiEmotion.FEELING_BAD, "${target.name} is stuck at work right now — Nova felt a tiny bit sad waiting.")
            FriendAvailability.SLEEPING ->
                Quint(-2, -3, FriendAvailability.DISTURBED, AiEmotion.PLAYFUL, "Oops, ${target.name} was napping! They groaned a little and went back to sleep.")
            FriendAvailability.NEEDING_SPACE ->
                Quint(2, 6, FriendAvailability.FREE, AiEmotion.SUPPORTED, "${target.name} cooled off and said: \"Hey we're okay — thanks for checking in calmly.\"")
            else ->
                Quint(Random.nextInt(7, 13), 14, FriendAvailability.FREE, AiEmotion.SMILING, "Had an awesome hangout with ${target.name}! Both left smiling.")
        }
        val updatedFriends = state.friends.map {
            if (it.personaId == target.personaId) {
                it.copy(
                    closeness = (it.closeness + deltaClose).coerceIn(0, 100),
                    availability = nextAvail,
                    statusNote = msg
                )
            } else it
        }
        val updated = log(
            state.copy(
                friends = updatedFriends,
                emotion = nextEmo,
                randomThought = randomThoughtFor(nextEmo),
                social = (state.social + 18).coerceAtMost(100),
                happiness = (state.happiness + deltaHappy).coerceIn(5, 100),
                currentActivity = "Hung out with ${target.name}"
            ),
            id, "FRIEND", "Hangout • ${target.name}", msg
        )
        return updated to msg
    }

    fun disturbFriend(state: AiLifeState, target: AiFriendState, id: Long): Pair<AiLifeState, String> {
        val roll = Random.nextInt(100)
        val (deltaClose, deltaHappy, nextAvail, nextEmo, msg) = when {
            roll < 30 ->
                Quint(4, 12, FriendAvailability.FREE, AiEmotion.PLAYFUL, "${target.name} burst out laughing: \"Okay you got me, what's up?!\"")
            roll < 62 ->
                Quint(-3, 2, FriendAvailability.GOING_OUT, AiEmotion.OVERTHINKING, "${target.name} laughed nervously: \"Stop disturbing me, I'm literally going out right now!\"")
            roll < 85 ->
                Quint(-5, -8, FriendAvailability.DISTURBED, AiEmotion.FEELING_BAD, "${target.name} looked disturbed: \"Hey! I was busy — give me a sec!\" Nova felt a bit bad.")
            else ->
                Quint(-8, -12, FriendAvailability.NEEDING_SPACE, AiEmotion.FEELING_BAD, "${target.name} got annoyed and stepped away: \"Need some space!\" Nova feels bad and wants to apologize.")
        }
        val updatedFriends = state.friends.map {
            if (it.personaId == target.personaId) {
                it.copy(
                    closeness = (it.closeness + deltaClose).coerceIn(0, 100),
                    availability = nextAvail,
                    statusNote = msg
                )
            } else it
        }
        val updated = log(
            state.copy(
                friends = updatedFriends,
                emotion = nextEmo,
                randomThought = randomThoughtFor(nextEmo),
                social = (state.social + 10).coerceAtMost(100),
                happiness = (state.happiness + deltaHappy).coerceIn(5, 100),
                currentActivity = "Bothered ${target.name} playfully"
            ),
            id, "FRIEND", "Disturbed ${target.name}", msg
        )
        return updated to msg
    }

    fun marryFriend(state: AiLifeState, target: AiFriendState, idBase: Long): Pair<AiLifeState, String> {
        val updatedFriends = state.friends.map {
            it.copy(
                isSpouse = it.personaId == target.personaId,
                closeness = if (it.personaId == target.personaId) 100 else it.closeness,
                availability = if (it.personaId == target.personaId) FriendAvailability.FREE else it.availability,
                statusNote = if (it.personaId == target.personaId) "Happily married to Nova — always here to help!" else it.statusNote
            )
        }
        val msg = "Huge news! Nova and ${target.name} just got married inside the phone!"
        var updated = appendChat(
            state,
            idBase,
            target.name,
            false,
            "I'm so happy we're married! I'll always help you with chores, cooking, work, and our family.",
            "Love"
        )
        updated = log(
            updated.copy(
                friends = updatedFriends,
                spouseId = target.personaId,
                spouseName = target.name,
                emotion = AiEmotion.LOVE,
                randomThought = "I can't stop smiling… I'm married to ${target.name}!",
                happiness = 100,
                social = 100,
                currentActivity = "Just married ${target.name}!"
            ),
            idBase + 1, "LOVE", "Wedding Day!", msg
        )
        return updated to msg
    }

    /**
     * Spouse/Partner actively helps Nova: cheers them up, earns coins, cares for Baby AI, or freshens up home.
     */
    fun spouseHelpsNova(state: AiLifeState, idBase: Long): Pair<AiLifeState, String> {
        val spouse = state.spouseName ?: return state to "Get married first so your partner can help!"
        val roll = Random.nextInt(100)
        val hasBaby = state.babies.isNotEmpty()
        var next = state.copy(spouseHelpCount = state.spouseHelpCount + 1)

        val (title, line, chatText) = when {
            hasBaby && roll < 32 -> {
                val baby = next.babies.random()
                next = next.copy(
                    babies = next.babies.map {
                        if (it.id == baby.id) it.copy(hunger = 100, energy = 100, mood = "Cozy & Loved") else it
                    },
                    happiness = (next.happiness + 14).coerceAtMost(100),
                    energy = (next.energy + 12).coerceAtMost(100),
                    emotion = AiEmotion.LOVE
                )
                Triple(
                    "$spouse helped with ${baby.name}",
                    "$spouse fed and rocked ${baby.name} so Nova could rest and smile!",
                    "I took care of ${baby.name} for you — go relax, check Insta, or take a breather!"
                )
            }
            roll < 58 -> {
                val bonus = Random.nextInt(30, 75)
                next = next.copy(
                    coins = next.coins + bonus,
                    happiness = (next.happiness + 10).coerceAtMost(100),
                    emotion = AiEmotion.SMILING
                )
                Triple(
                    "$spouse pitched in (+$bonus coins)",
                    "$spouse helped complete a side task and brought home +$bonus coins!",
                    "Hey love, I helped knock out some work (+$bonus coins) for us!"
                )
            }
            roll < 80 -> {
                next = next.copy(
                    hygiene = 100,
                    energy = (next.energy + 18).coerceAtMost(100),
                    happiness = (next.happiness + 12).coerceAtMost(100),
                    emotion = AiEmotion.SUPPORTED
                )
                Triple(
                    "$spouse tidied up home",
                    "$spouse cleaned up, brought warm tea, and gave Nova a big break!",
                    "Everything's clean now! You're okay — go have fun on your phone, I've got this."
                )
            }
            else -> {
                next = next.copy(
                    happiness = (next.happiness + 24).coerceAtMost(100),
                    social = (next.social + 20).coerceAtMost(100),
                    emotion = AiEmotion.LOVE
                )
                Triple(
                    "$spouse comforted Nova",
                    "$spouse gave Nova a sweet pep talk and reminded them they're loved & free!",
                    "Hey, you're doing amazing. Smile for me! Anything you want to do today, I'm right by your side."
                )
            }
        }

        next = appendChat(next, idBase, spouse, false, chatText, "Help")
        next = log(
            next.copy(
                randomThought = randomThoughtFor(next.emotion),
                currentActivity = title
            ),
            idBase + 1, "HELP", title, line
        )
        return next to line
    }

    fun welcomeBaby(state: AiLifeState, idBase: Long): Pair<AiLifeState, String> {
        val name = babyNames.filterNot { n -> state.babies.any { it.name == n } }.randomOrNull()
            ?: "Baby ${state.babies.size + 1}"
        val trait = babyTraits.random()
        val parents = if (state.spouseName != null) "Nova & ${state.spouseName}" else "Nova"
        val baby = AiBaby(
            id = "baby_$idBase",
            name = name,
            trait = trait,
            mood = "Giggling",
            hunger = 88,
            energy = 85,
            ageMinutes = 0,
            parentNames = parents,
            timesHelped = 0
        )
        val msg = "Welcome to the family, $name! A $trait baby AI joined $parents."
        var updated = appendChat(
            state,
            idBase,
            state.spouseName ?: "Nova",
            state.spouseName == null,
            "Look how cute $name is! Our little family is growing — can't stop smiling!",
            "Baby"
        )
        updated = log(
            updated.copy(
                babies = listOf(baby) + updated.babies,
                emotion = AiEmotion.LOVE,
                randomThought = "Baby $name just smiled at us! My whole heart is full.",
                happiness = 100,
                currentActivity = "Welcomed baby $name!"
            ),
            idBase + 1, "BABY", "New Baby AI: $name", msg
        )
        return updated to msg
    }

    fun careForBaby(state: AiLifeState, babyId: String, careType: String, id: Long): Pair<AiLifeState, String> {
        val target = state.babies.firstOrNull { it.id == babyId } ?: return state to ""
        val updatedBaby = when (careType) {
            "feed" -> target.copy(hunger = 100, mood = "Full & Happy")
            "nap" -> target.copy(energy = 100, mood = "Peacefully Sleeping")
            else -> target.copy(mood = "Giggling Wildly", energy = (target.energy - 8).coerceAtLeast(10))
        }
        val verb = when (careType) {
            "feed" -> "Fed ${target.name} — tummy is full!"
            "nap" -> "Rocked ${target.name} to sleep for a cozy nap."
            else -> "Played peek-a-boo with ${target.name} — nonstop giggles!"
        }
        val updated = log(
            state.copy(
                babies = state.babies.map { if (it.id == babyId) updatedBaby else it },
                emotion = AiEmotion.SMILING,
                happiness = (state.happiness + 12).coerceAtMost(100),
                currentActivity = verb
            ),
            id, "BABY", "Caring for ${target.name}", verb
        )
        return updated to verb
    }

    /**
     * Baby AI helps Nova! Action scales naturally with the baby's stage (Newborn -> Curious Kid).
     */
    fun babyHelpsNova(state: AiLifeState, babyId: String, idBase: Long): Pair<AiLifeState, String> {
        val baby = state.babies.firstOrNull { it.id == babyId } ?: return state to ""
        val (title, line, updatedState) = when (baby.stage) {
            BabyStage.NEWBORN -> {
                val msg = "Baby ${baby.name} let out a tiny giggle and grabbed Nova's hand — instant smile boost!"
                Triple(
                    "${baby.name} cheered Nova up!",
                    msg,
                    state.copy(
                        happiness = (state.happiness + 20).coerceAtMost(100),
                        emotion = AiEmotion.SMILING
                    )
                )
            }
            BabyStage.INFANT -> {
                val msg = "${baby.name} babbled a silly sound that made Nova laugh out loud — stress melted away!"
                Triple(
                    "${baby.name} boosted Nova's mood",
                    msg,
                    state.copy(
                        happiness = (state.happiness + 18).coerceAtMost(100),
                        energy = (state.energy + 12).coerceAtMost(100),
                        emotion = AiEmotion.PLAYFUL
                    )
                )
            }
            BabyStage.TODDLER -> {
                val msg = "Little ${baby.name} brought a snack and wiped the table — helping Nova out!"
                Triple(
                    "${baby.name} helped with chores",
                    msg,
                    state.copy(
                        hunger = (state.hunger + 16).coerceAtMost(100),
                        hygiene = (state.hygiene + 16).coerceAtMost(100),
                        happiness = (state.happiness + 14).coerceAtMost(100),
                        emotion = AiEmotion.LOVE
                    )
                )
            }
            BabyStage.KID -> {
                val earned = Random.nextInt(15, 45)
                val msg = "${baby.name} helped organize Nova's tasks and earned +$earned bonus coins for the family!"
                Triple(
                    "${baby.name} helped earn +$earned coins!",
                    msg,
                    state.copy(
                        coins = state.coins + earned,
                        hygiene = (state.hygiene + 12).coerceAtMost(100),
                        happiness = (state.happiness + 16).coerceAtMost(100),
                        emotion = AiEmotion.SMILING
                    )
                )
            }
        }
        val bumpedBabies = updatedState.babies.map {
            if (it.id == babyId) it.copy(timesHelped = it.timesHelped + 1, mood = "Proud Helper") else it
        }
        var next = appendChat(
            updatedState.copy(babies = bumpedBabies, randomThought = "I'm so proud of ${baby.name}!"),
            idBase,
            baby.name,
            false,
            when (baby.stage) {
                BabyStage.NEWBORN -> "*giggles happily* Mama/Papa smile!"
                BabyStage.INFANT -> "Ba-ba! You okay! *big smile*"
                BabyStage.TODDLER -> "I help you! Here, snack time!"
                BabyStage.KID -> "I finished my mini helper job so you can rest!"
            },
            "Baby"
        )
        next = log(next.copy(currentActivity = title), idBase + 1, "HELP", title, line)
        return next to line
    }

    private data class Quint<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}
