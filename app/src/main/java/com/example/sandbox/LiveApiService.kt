package com.example.sandbox

import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import kotlin.random.Random

/**
 * Direct-playable live video item fetched from zero-key public APIs (NASA Video Library).
 */
data class LiveVideoItem(
    val id: String,
    val title: String,
    val description: String,
    val source: String,
    val topic: String,
    val collectionUrl: String,
    val directMp4Url: String? = null,
    val thumbnailUrl: String? = null,
    val dateCreated: String = ""
)

data class LiveFact(
    val title: String,
    val text: String,
    val sourceName: String,
    val sourceUrl: String
)

/**
 * Real zero-key live internet APIs powering every app in the AI Phone:
 * - NASA Images & Video Library API (real direct-streaming MP4 videos)
 * - Hacker News Firebase API (top/new/ask live stories)
 * - Dev.to Public Articles API (live tech & AI posts)
 * - Wikipedia Random Summary API & Useless Facts API (live serendipity facts)
 * - DuckDuckGo Instant Answer API (live search answers for Chrome)
 */
object LiveApiService {

    private const val CONNECT_TIMEOUT_MS = 7_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_BYTES = 260_000
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) LiveAiPhone/2.0"

    private val seenVideoIds: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf())
    private val seenFeedIds: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf())

    val randomVideoTopics = listOf(
        "earth from space",
        "mars rover",
        "aurora",
        "galaxy",
        "apollo moon",
        "solar flare",
        "international space station",
        "jupiter",
        "rocket launch",
        "nebula",
        "ocean from space",
        "volcano earth",
        "saturn",
        "eclipse"
    )

    val randomSearchTopics = listOf(
        "quantum teleportation",
        "deep sea creatures",
        "ancient lost cities",
        "james webb telescope discoveries",
        "artificial general intelligence",
        "bioluminescence",
        "black hole event horizon",
        "robotics breakthroughs",
        "aurora borealis science",
        "exoplanets habitable zone",
        "neuroscience dreams",
        "fusion energy progress"
    )

    suspend fun fetchLiveVideos(
        query: String = randomVideoTopics.random(),
        limit: Int = 8
    ): List<LiveVideoItem> = withContext(Dispatchers.IO) {
        val clean = query.trim().ifEmpty { randomVideoTopics.random() }
        runCatching {
            val encoded = Uri.encode(clean)
            val page = Random.nextInt(1, 3)
            val apiUrl = "https://images-api.nasa.gov/search?q=$encoded&media_type=video&page=$page"
            val raw = httpGet(apiUrl) ?: return@withContext emptyList()
            val items = JSONObject(raw)
                .optJSONObject("collection")
                ?.optJSONArray("items")
                ?: return@withContext emptyList()

            val out = mutableListOf<LiveVideoItem>()
            for (i in 0 until items.length()) {
                if (out.size >= limit) break
                val item = items.optJSONObject(i) ?: continue
                val collectionUrl = item.optString("href").trim()
                if (!collectionUrl.startsWith("http")) continue
                val dataArr = item.optJSONArray("data") ?: continue
                val data = dataArr.optJSONObject(0) ?: continue
                val nasaId = data.optString("nasa_id").trim()
                val title = data.optString("title").trim()
                if (nasaId.isBlank() || title.isBlank()) continue
                val desc = data.optString("description").trim()
                    .replace(Regex("<[^>]+>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .take(260)
                val date = data.optString("date_created").take(10)
                val thumb = item.optJSONArray("links")
                    ?.optJSONObject(0)
                    ?.optString("href")
                    ?.replace("http://", "https://")
                    ?.takeIf { it.startsWith("https://") }

                out += LiveVideoItem(
                    id = "nasa_$nasaId",
                    title = title,
                    description = desc.ifBlank { "Live NASA video stream about $clean." },
                    source = "NASA Video API",
                    topic = clean,
                    collectionUrl = collectionUrl.replace("http://", "https://"),
                    thumbnailUrl = thumb,
                    dateCreated = date
                )
            }
            val shuffled = out.shuffled()
            val unseen = shuffled.filter { seenVideoIds.add(it.id) }
            if (unseen.isNotEmpty()) unseen else {
                seenVideoIds.clear()
                shuffled
            }
        }.getOrDefault(emptyList())
    }

    /**
     * Resolves a real, fast-streaming direct `.mp4` URL from a NASA collection.json manifest.
     * Prefers smaller/mobile encodes so videos start quickly inside the native Android player.
     */
    suspend fun resolveDirectMp4(collectionUrl: String): String? = withContext(Dispatchers.IO) {
        if (collectionUrl.isBlank()) return@withContext null
        runCatching {
            val raw = httpGet(collectionUrl.replace("http://", "https://")) ?: return@withContext null
            val arr = JSONArray(raw)
            val mp4s = mutableListOf<String>()
            for (i in 0 until arr.length()) {
                val url = arr.optString(i).trim()
                if (url.lowercase().endsWith(".mp4") && url.startsWith("http")) {
                    mp4s += url.replace("http://", "https://")
                }
            }
            if (mp4s.isEmpty()) return@withContext null
            // Prefer lighter MP4 encodes for instant mobile/emulator streaming
            mp4s.firstOrNull { it.contains("~small.mp4", ignoreCase = true) }
                ?: mp4s.firstOrNull { it.contains("~medium.mp4", ignoreCase = true) }
                ?: mp4s.firstOrNull { it.contains("~mobile.mp4", ignoreCase = true) }
                ?: mp4s.firstOrNull { it.contains("~preview.mp4", ignoreCase = true) }
                ?: mp4s.firstOrNull { !it.contains("~orig.mp4", ignoreCase = true) }
                ?: mp4s.first()
        }.getOrNull()
    }

    /**
     * Fetches randomized live Hacker News stories (rotating between top/new/ask endpoints).
     */
    suspend fun fetchLiveHackerNews(limit: Int = 5): List<SandboxTweet> = withContext(Dispatchers.IO) {
        val endpoints = listOf("topstories", "newstories", "askstories", "showstories")
        val chosen = endpoints.random()
        runCatching {
            val idsRaw = httpGet("https://hacker-news.firebaseio.com/v0/$chosen.json")
                ?: return@withContext emptyList()
            val ids = JSONArray(idsRaw)
            if (ids.length() == 0) return@withContext emptyList()

            val poolLimit = minOf(ids.length(), 40)
            val sampledIndices = (0 until poolLimit).shuffled().take(limit + 3)
            val out = mutableListOf<SandboxTweet>()

            for (idx in sampledIndices) {
                if (out.size >= limit) break
                val id = ids.optLong(idx, -1L)
                if (id <= 0L) continue
                val itemRaw = httpGet("https://hacker-news.firebaseio.com/v0/item/$id.json") ?: continue
                val item = JSONObject(itemRaw)
                val title = item.optString("title").trim()
                if (title.isBlank()) continue
                val by = item.optString("by", "hn_user")
                val score = item.optInt("score", 12)
                val comments = item.optInt("descendants", 0)
                val url = item.optString("url").takeIf { it.startsWith("http") }
                    ?: "https://news.ycombinator.com/item?id=$id"
                val host = runCatching { Uri.parse(url).host?.removePrefix("www.") }.getOrNull() ?: "news.ycombinator.com"
                val tag = when (chosen) {
                    "askstories" -> "Ask HN"
                    "showstories" -> "Show HN"
                    "newstories" -> "HN New"
                    else -> "Hacker News"
                }
                out += SandboxTweet(
                    id = "hn_$id",
                    author = tag,
                    handle = "@$by",
                    topic = "Live News",
                    text = "$title ($host)",
                    timeAgo = "live",
                    likes = score,
                    replies = comments,
                    isAiAuthored = false,
                    accentHex = "#FB923C",
                    externalUrl = url
                )
            }
            out
        }.getOrDefault(emptyList())
    }

    /**
     * Fetches real live tech & AI articles from the public Dev.to API (zero key needed).
     */
    suspend fun fetchLiveDevToPosts(limit: Int = 5): List<SandboxTweet> = withContext(Dispatchers.IO) {
        val randomPage = Random.nextInt(1, 5)
        runCatching {
            val raw = httpGet("https://dev.to/api/articles?per_page=10&page=$randomPage&top=7")
                ?: return@withContext emptyList()
            val arr = JSONArray(raw)
            val out = mutableListOf<SandboxTweet>()
            for (i in 0 until arr.length()) {
                if (out.size >= limit) break
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optLong("id", -1L)
                val title = obj.optString("title").trim()
                val desc = obj.optString("description").trim()
                val url = obj.optString("url").trim()
                if (id <= 0L || title.isBlank() || !url.startsWith("http")) continue
                val userObj = obj.optJSONObject("user")
                val author = userObj?.optString("name")?.ifBlank { "Dev.to Author" } ?: "Dev.to Author"
                val handle = userObj?.optString("username")?.ifBlank { "devto" } ?: "devto"
                val reactions = obj.optInt("positive_reactions_count", 10)
                val comments = obj.optInt("comments_count", 0)
                val img = obj.optString("cover_image").takeIf { it.startsWith("https://") }
                    ?: obj.optString("social_image").takeIf { it.startsWith("https://") }
                val snippet = if (desc.isNotBlank()) " — ${desc.take(120)}" else ""
                out += SandboxTweet(
                    id = "devto_$id",
                    author = "Dev.to • $author",
                    handle = "@$handle",
                    topic = "Live Dev",
                    text = "$title$snippet",
                    timeAgo = "live",
                    likes = reactions,
                    replies = comments,
                    isAiAuthored = false,
                    accentHex = "#34D399",
                    externalUrl = url,
                    imageUrl = img
                )
            }
            out.shuffled()
        }.getOrDefault(emptyList())
    }

    /**
     * Pulls a fresh randomized mix of real internet stories from Hacker News + Dev.to without repeats.
     */
    suspend fun fetchMixedLiveFeed(perSource: Int = 4): List<SandboxTweet> = withContext(Dispatchers.IO) {
        val hn = fetchLiveHackerNews(limit = perSource + 2)
        val dev = fetchLiveDevToPosts(limit = perSource + 2)
        val combined = (hn + dev).shuffled()
        val unseen = combined.filter { seenFeedIds.add(it.id) }.take(perSource * 2)
        if (unseen.isNotEmpty()) unseen else {
            seenFeedIds.clear()
            combined.take(perSource * 2)
        }
    }

    /**
     * Fetches a genuine random fact/article from Wikipedia REST API or Useless Facts API.
     */
    suspend fun fetchRandomLiveFact(): LiveFact? = withContext(Dispatchers.IO) {
        if (Random.nextBoolean()) {
            fetchWikipediaRandom() ?: fetchUselessFact()
        } else {
            fetchUselessFact() ?: fetchWikipediaRandom()
        }
    }

    private fun fetchWikipediaRandom(): LiveFact? = runCatching {
        val raw = httpGet("https://en.wikipedia.org/api/rest_v1/page/random/summary") ?: return null
        val obj = JSONObject(raw)
        val title = obj.optString("title").trim()
        val extract = obj.optString("extract").trim()
        if (title.isBlank() || extract.isBlank()) return null
        val pageUrl = obj.optJSONObject("content_urls")
            ?.optJSONObject("desktop")
            ?.optString("page")
            ?.takeIf { it.startsWith("http") }
            ?: "https://en.wikipedia.org/wiki/${Uri.encode(title.replace(" ", "_"))}"
        LiveFact(
            title = title,
            text = extract.take(280),
            sourceName = "Wikipedia Live",
            sourceUrl = pageUrl
        )
    }.getOrNull()

    private fun fetchUselessFact(): LiveFact? = runCatching {
        val raw = httpGet("https://uselessfacts.jsph.pl/api/v2/facts/random?language=en") ?: return null
        val obj = JSONObject(raw)
        val text = obj.optString("text").trim()
        if (text.isBlank()) return null
        val srcUrl = obj.optString("source_url").takeIf { it.startsWith("http") }
            ?: "https://uselessfacts.jsph.pl/"
        LiveFact(
            title = "Random Live Fact",
            text = text.take(260),
            sourceName = "Live Facts API",
            sourceUrl = srcUrl
        )
    }.getOrNull()

    /**
     * Queries DuckDuckGo Instant Answer API for live search results inside Chrome.
     */
    suspend fun fetchDuckDuckGoAnswer(query: String): Pair<String, List<BrowserSearchResult>>? =
        withContext(Dispatchers.IO) {
            runCatching {
                val encoded = Uri.encode(query.trim())
                val raw = httpGet("https://api.duckduckgo.com/?q=$encoded&format=json&no_html=1&skip_disambig=1")
                    ?: return@withContext null
                val obj = JSONObject(raw)
                val abstractText = obj.optString("AbstractText").trim()
                val related = obj.optJSONArray("RelatedTopics")
                val results = mutableListOf<BrowserSearchResult>()
                if (related != null) {
                    for (i in 0 until related.length()) {
                        if (results.size >= 5) break
                        val item = related.optJSONObject(i) ?: continue
                        val text = item.optString("Text").trim()
                        val firstUrl = item.optString("FirstURL").trim()
                        if (text.isNotBlank() && firstUrl.startsWith("http")) {
                            val title = text.substringBefore(" - ").take(65)
                            results += BrowserSearchResult(title = title, url = firstUrl, snippet = text)
                        }
                    }
                }
                if (abstractText.isBlank() && results.isEmpty()) return@withContext null
                abstractText to results
            }.getOrNull()
        }

    private fun httpGet(urlString: String): String? {
        val scheme = runCatching { Uri.parse(urlString).scheme?.lowercase() }.getOrNull()
        if (scheme != "http" && scheme != "https") return null
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
                setRequestProperty("Accept", "application/json,text/html;q=0.9,*/*;q=0.5")
            }
            val code = conn.responseCode
            if (code !in 200..299) return null
            val reader = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
            val sb = StringBuilder()
            val buf = CharArray(4096)
            var total = 0
            while (total < MAX_BYTES) {
                val read = reader.read(buf)
                if (read == -1) break
                val take = minOf(read, MAX_BYTES - total)
                sb.append(buf, 0, take)
                total += take
            }
            reader.close()
            sb.toString()
        } catch (_: Exception) {
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}
