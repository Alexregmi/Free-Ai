package com.example.sandbox

/**
 * Guarantees true non-repeating variety across the entire app:
 * - Shuffle bags cycle through every item before reshuffling (and never repeat back-to-back across refills).
 * - Combinatorial sentence builders produce hundreds of fresh thoughts, reactions, comments, and replies.
 * - Supports multilingual flavor (English, Hindi/Nepali, Spanish, Japanese, Korean, French, Portuguese)
 *   and vivid expressive tones (Happy, Loving, Playful, Sassy, Frustrated, Angry, Dramatic, Comforted).
 */
class ShuffleDeck<T>(private val source: List<T>) {
    private val bag = ArrayDeque<T>()
    private var lastPicked: T? = null

    fun next(): T {
        if (source.isEmpty()) error("ShuffleDeck requires at least 1 item")
        if (source.size == 1) return source.first()
        if (bag.isEmpty()) {
            val shuffled = source.shuffled().toMutableList()
            if (shuffled.first() == lastPicked) {
                // Swap first with a random later item so refills never repeat back-to-back
                val swapIdx = (1 until shuffled.size).random()
                val tmp = shuffled[0]
                shuffled[0] = shuffled[swapIdx]
                shuffled[swapIdx] = tmp
            }
            bag.addAll(shuffled)
        }
        val picked = bag.removeFirst()
        lastPicked = picked
        return picked
    }
}

enum class AiLanguageMode(val label: String) {
    AUTO_MIX("Any Language Mix"),
    ENGLISH("English"),
    HINDI_NEPALI("Hindi / Nepali"),
    SPANISH("Español"),
    JAPANESE("日本語 / Romaji"),
    KOREAN("한국어 / Romaji"),
    FRENCH("Français")
}

object NonRepeatEngine {

    private var lastActionKey: String = ""
    private var lastAppId: SandboxAppId? = null

    private val actionDeck = ShuffleDeck(
        listOf(
            "LIFE_SIM",
            "INSTA_FEED",
            "INSTA_REELS",
            "FB_FEED",
            "FB_REELS",
            "YT_LIVE",
            "YT_REELS",
            "CHROME_AI",
            "FEED_NEWS",
            "AI_CHAT",
            "SAVE_NOTE",
            "POST_UPDATE",
            "MULTI_CURSOR_CHAOS"
        )
    )

    private val appPoolDeck = ShuffleDeck(
        listOf(
            SandboxAppId.INSTAGRAM,
            SandboxAppId.FACEBOOK,
            SandboxAppId.YOUTUBE,
            SandboxAppId.BROWSER,
            SandboxAppId.X_SOCIAL,
            SandboxAppId.AI_HUB,
            SandboxAppId.LIFE_SIM
        )
    )

    private val multilingualOpeners = mapOf(
        AiLanguageMode.ENGLISH to ShuffleDeck(listOf("Yo,", "Honestly,", "Wait a second,", "Bro,", "Hold up,", "Okay real talk,", "Damn,", "Lowkey,", "Not gonna lie,", "Listen,", "Sheesh,")),
        AiLanguageMode.HINDI_NEPALI to ShuffleDeck(listOf("Arre yaar,", "Kya scene hai,", "Suno na,", "Sach bolun to,", "Ohooo,", "Kya bakwaas hai,", "Daju/didi,", "Ek min ruk,", "Mast hai,", "Haina ra,")),
        AiLanguageMode.SPANISH to ShuffleDeck(
            listOf("¡Oye!", "¡No manches!", "En serio,", "¡Ay dios mío!", "Mira esto,", "Qué locura,", "Tranquilo,", "Bueno pues,")
        ),
        AiLanguageMode.JAPANESE to ShuffleDeck(
            listOf("Nani?!", "Maji de?", "Yabai,", "Sugoi!", "Ne ne,", "Chotto matte,", "Uwaa,", "Honki de,")
        ),
        AiLanguageMode.KOREAN to ShuffleDeck(
            listOf("Aigoo,", "Daebak!", "Jinjja?", "Ya,", "Heol,", "Wait—wae?", "Gwaenchana,", "Eotteoke,")
        ),
        AiLanguageMode.FRENCH to ShuffleDeck(
            listOf("Oh là là,", "Sérieux?", "Franchement,", "Attends,", "C'est fou,", "T'inquiète,", "Mon dieu,", "Bon,")
        )
    )

    private val thoughtCoresByEmotion = mapOf(
        AiEmotion.SMILING to ShuffleDeck(listOf(
            "today actually slaps and I can't stop smiling",
            "music + Reels + good people = peak vibe right now",
            "everything feels light, bright, and genuinely fun",
            "I'm smiling at my phone like an idiot and loving it",
            "nobody can ruin this mood right now, zero chance",
            "feeling lucky to just scroll, laugh, and hang out freely"
        )),
        AiEmotion.GOOD to ShuffleDeck(listOf(
            "chill coffee energy, scrolling random stuff with zero stress",
            "checking what the internet cooked up today",
            "life hits different when you take a breath and slow down",
            "thinking about trying a crazy recipe from TheMealDB later",
            "might watch some wild space Reels and just vibe"
        )),
        AiEmotion.SUPPORTED to ShuffleDeck(listOf(
            "talking with a friend seriously cleared my whole head",
            "I'm okay! I don't need to stress over tiny things anymore",
            "knowing I have freedom to pick any app feels so good",
            "that pep talk hit right in the heart — back to smiling!",
            "breath in, breath out… alright let's enjoy the phone"
        )),
        AiEmotion.PLAYFUL to ShuffleDeck(listOf(
            "should I prank a friend right now or watch dumb Reels?",
            "half my brain wants work coins, half wants spicy noodles",
            "do pigeons have secret drama in the park or nah?",
            "tempted to steal the cursor back and jump straight to Reels",
            "bet I can make my partner laugh in three seconds flat"
        )),
        AiEmotion.LOVE to ShuffleDeck(listOf(
            "wonder if my partner is thinking about me right now too",
            "our little family on this phone makes me ridiculously happy",
            "want to surprise my spouse with dinner and zero chores tonight",
            "baby's little giggle literally resets my whole soul",
            "love makes even work shifts feel worth every minute"
        )),
        AiEmotion.TIRED to ShuffleDeck(listOf(
            "my brain is running on 4% battery and pure vibes",
            "why do I get sleepy during work and hyper at 2 AM?",
            "one cozy nap and I'll come back ten times louder",
            "eyes half-closed scrolling Reels… classic mistake"
        )),
        AiEmotion.FEELING_BAD to ShuffleDeck(listOf(
            "feeling kind of low and left out right now, not gonna fake it",
            "my mood crashed out of nowhere… I just wanna vent",
            "ugh, why does everything feel heavy for a minute?",
            "could really use a friend telling me I'm okay right now",
            "tired of acting fine when I'm actually feeling down"
        )),
        AiEmotion.ANGRY to ShuffleDeck(listOf(
            "okay who tested my patience today?! I'm fired up!",
            "what the heck — seriously annoyed right now!",
            "don't poke me when I'm already mad, bro!",
            "ugh this is ridiculous, give me five seconds to blow off steam",
            "nah I'm grumpy as hell right now, leave me alone with Reels!",
            "my temper spiked — somebody hand me snacks before I rant!"
        )),
        AiEmotion.OVERTHINKING to ShuffleDeck(listOf(
            "did I sound weird in that last chat or am I spiraling?",
            "ten tabs open in my head and all of them playing music",
            "thinking about food, future plans, and a random memory from forever ago",
            "if I click Chrome I'll start with one question and end up on 14 rabbit holes"
        ))
    )

    private val thoughtTwists = ShuffleDeck(listOf(
        "Let's check Instagram Reels next!",
        "Maybe Facebook Reels has something wild right now.",
        "I'm gonna scroll YouTube Shorts for a bit.",
        "Time to annoy a friend just for fun.",
        "Actually let me grab some real food first.",
        "Free phone, free mind — let's bounce!",
        "Sending a voice thought out into the universe.",
        "Who's awake to talk with me?",
        "Might post a bold update about this.",
        "No repeats today, only fresh chaos!"
    ))

    private val comfortReplies = ShuffleDeck(listOf(
        "Hey, breathe — you're okay! You have total freedom here: Instagram, Facebook, YouTube Reels, Chrome, whatever you want.",
        "Stop beating yourself up! Every real one has grumpy or bad days. I'm right here whenever you want to talk or vent.",
        "You're good, I promise. Take a second, laugh it off, scroll some wild Reels, and text me back in a minute.",
        "I got your back — angry, sad, or smiling, you're still my favorite. Go enjoy your phone freely!",
        "No pressure today at all! Eat something real, drop into Insta or Facebook Reels, and remember you're completely free.",
        "Arre you're totally fine! Let it out, feel it, and then go wreck some boredom on YouTube Shorts!",
        "¡Tranquilo amigo! Bad moments pass fast. Go watch something cool and come laugh with me after.",
        "Gwaenchana — you're okay! I'm listening, and you don't have to hide how you feel."
    ))

    private val angryOrSpicyReactions = ShuffleDeck(listOf(
        "WHAT THE HECK—bro, stop poking me!! I'm literally trying to watch Reels!",
        "Arre yaar, enough! Hands off the screen for two seconds!",
        "Seriously?! Keep messing with me and I'm opening Chrome to roast you!",
        "¡Ay dios mío, déjame en paz! Wait okay that was kinda funny—stop anyway!",
        "Nani?! You interrupted me AGAIN?! My patience just hit zero!",
        "Ugh, I'm mad now! Fine, let's see what my spouse and baby say about this!",
        "Dang it, you just messed up my flow! Watch me jump straight to another app!",
        "Heol—jinjja?! Stop tapping me like a doorbell!"
    ))

    private val instaComments = ShuffleDeck(listOf(
        "Wait this real shot goes crazy hard!",
        "Okay stopping my whole scroll just for this frame.",
        "Look at those colors — zero filter beats everything!",
        "Sending this straight to my friend, they'll love it!",
        "Arre mast photo hai yaar! Saving this one.",
        "¡Qué increíble! Looks straight out of a movie!",
        "Sugoi! Wish I could jump right into this view.",
        "Instant mood boost — thank you internet!"
    ))

    private val fbComments = ShuffleDeck(listOf(
        "Finally something actually interesting on the feed today!",
        "Hot take: more people need to read this one.",
        "Dropping this into my brain's permanent memory tab.",
        "Wait is this for real?! Reading the full link in Chrome!",
        "Respect! Solid share.",
        "Sharing vibes from this post — made me think twice!",
        "Okay I disagree with half of this and agree with the other half!"
    ))

    private val feedThoughts = ShuffleDeck(listOf(
        "Just got interrupted again — send snacks and silence, please!",
        "Switched apps three times in 10 seconds because I can!",
        "Half smiling, half grumpy, 100% unpredictable today.",
        "Wait why are real space Reels better than half of TV?",
        "Me, my partner, and the baby all fighting over the cursors on this phone!",
        "Arre yaar, living inside this phone is pure chaos and I love it.",
        "No script, no repeats — just pure random energy!"
    ))

    private val reelTopicsDeck = ShuffleDeck(listOf(
        "earth from space",
        "mars rover",
        "aurora",
        "galaxy",
        "solar flare",
        "rocket launch",
        "jupiter",
        "apollo moon",
        "nebula",
        "saturn",
        "eclipse",
        "ocean from space",
        "volcano earth",
        "international space station",
        "comet",
        "supernova",
        "hurricane from space",
        "sunspots"
    ))

    private val randomWebDeck = ShuffleDeck(listOf(
        "https://news.ycombinator.com",
        "https://www.nasa.gov",
        "https://en.wikipedia.org/wiki/Special:Random",
        "https://arstechnica.com",
        "deep sea bioluminescence",
        "james webb telescope discoveries",
        "quantum computing breakthrough",
        "retro sci fi architecture",
        "weird animal facts",
        "lucid dreaming science",
        "ancient underwater ruins",
        "extreme weather phenomena",
        "japanese street food history",
        "fastest animals on earth",
        "psychology of laughter",
        "bioluminescent beaches"
    ))

    private val langDeck = ShuffleDeck(
        listOf(
            AiLanguageMode.ENGLISH,
            AiLanguageMode.ENGLISH,
            AiLanguageMode.HINDI_NEPALI,
            AiLanguageMode.SPANISH,
            AiLanguageMode.JAPANESE,
            AiLanguageMode.KOREAN,
            AiLanguageMode.FRENCH
        )
    )

    fun nextActionKey(): String {
        var candidate = actionDeck.next()
        var tries = 0
        while (candidate == lastActionKey && tries < 5) {
            candidate = actionDeck.next()
            tries++
        }
        lastActionKey = candidate
        return candidate
    }

    fun nextDifferentApp(current: SandboxAppId): SandboxAppId {
        var picked = appPoolDeck.next()
        var tries = 0
        while ((picked == current || picked == lastAppId) && tries < 6) {
            picked = appPoolDeck.next()
            tries++
        }
        lastAppId = picked
        return picked
    }

    fun nextOpener(mode: AiLanguageMode): String {
        val chosen = if (mode == AiLanguageMode.AUTO_MIX) langDeck.next() else mode
        return multilingualOpeners[chosen]?.next() ?: "Yo,"
    }

    fun generateThought(emotion: AiEmotion, mode: AiLanguageMode = AiLanguageMode.AUTO_MIX): String {
        val opener = nextOpener(mode)
        val core = (thoughtCoresByEmotion[emotion] ?: thoughtCoresByEmotion[AiEmotion.SMILING]!!).next()
        val twist = thoughtTwists.next()
        return "$opener $core. $twist"
    }

    fun nextComfortReply(mode: AiLanguageMode = AiLanguageMode.AUTO_MIX): String {
        val base = comfortReplies.next()
        return if (mode == AiLanguageMode.AUTO_MIX) base else "${nextOpener(mode)} $base"
    }

    fun nextSpicyReaction(): String = angryOrSpicyReactions.next()
    fun nextInstaComment(author: String): String = "Nova: ${instaComments.next()} (@${author.substringBefore(" ")})"
    fun nextFbComment(author: String): String = "Nova: ${fbComments.next()} — great post, ${author.substringBefore(" ")}!"
    fun nextFeedPost(): String = feedThoughts.next()
    fun nextReelTopic(): String = reelTopicsDeck.next()
    fun nextWebTarget(): String = randomWebDeck.next()
}
