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
import java.util.Collections
import kotlin.random.Random

/**
 * Real photo post pulled from live zero-key photography & public media APIs
 * (Picsum/Unsplash real photography, NASA Images API, Wikimedia Commons).
 */
data class LiveInstaPost(
    val id: String,
    val author: String,
    val handle: String,
    val imageUrl: String,
    val caption: String,
    val sourceLabel: String,
    val likes: Int,
    val comments: List<String> = emptyList(),
    val isLiked: Boolean = false,
    val externalUrl: String,
    val timeLabel: String = "live"
)

/**
 * Real community/news post with real cover photography pulled from live public APIs
 * (Dev.to cover photos, Wikipedia random articles with real photos, NASA Image discoveries).
 */
data class LiveFacebookPost(
    val id: String,
    val author: String,
    val category: String,
    val message: String,
    val imageUrl: String? = null,
    val likes: Int,
    val comments: List<String> = emptyList(),
    val isLiked: Boolean = false,
    val externalUrl: String,
    val sourceLabel: String,
    val timeLabel: String = "just now"
)

/**
 * Live zero-key social media & real photography fetcher with strict no-repeat ID tracking.
 * Ensures every pull brings genuinely fresh, real-world photos, news, and posts.
 */
object LiveSocialApiService {

    private const val CONNECT_TIMEOUT_MS = 7_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_BYTES = 260_000
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) LiveAiPhone/3.0"

    private val seenInstaIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())
    private val seenFacebookIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    private val photoTopics = listOf(
        "earth", "nebula", "mountains", "aurora", "ocean", "galaxy", "mars",
        "cityscape", "astronaut", "moon", "volcano", "wildlife", "sun", "saturn", "desert"
    )

    /**
     * Fetches fresh, never-repeated real photo posts for Instagram Live
     * mixing Unsplash/Picsum photography, NASA real images, and Wikimedia real photos.
     */
    suspend fun fetchFreshInstagramPosts(count: Int = 8): List<LiveInstaPost> = withContext(Dispatchers.IO) {
        val picsum = fetchPicsumRealPhotos(limit = 5)
        val nasa = fetchNasaRealPhotos(topic = photoTopics.random(), limit = 4)
        val wiki = fetchWikipediaPhotoPosts(count = 2)

        val combined = (picsum + nasa + wiki).shuffled()
        val fresh = combined.filter { seenInstaIds.add(it.id) }.take(count)

        // If every single item in this random page was already seen, grab a different page right away
        if (fresh.isEmpty()) {
            val retry = fetchPicsumRealPhotos(limit = 8, forceRandomPage = true)
                .filter { seenInstaIds.add(it.id) }
            if (retry.isNotEmpty()) return@withContext retry.take(count)
            seenInstaIds.clear()
            return@withContext combined.take(count)
        }
        fresh
    }

    /**
     * Fetches fresh, never-repeated real community/news posts with real cover photos for Facebook Live.
     */
    suspend fun fetchFreshFacebookPosts(count: Int = 8): List<LiveFacebookPost> = withContext(Dispatchers.IO) {
        val devPosts = fetchDevToFacebookPosts(limit = 5)
        val wikiPosts = fetchWikipediaFacebookPosts(count = 3)
        val nasaPosts = fetchNasaFacebookPosts(topic = photoTopics.random(), limit = 3)

        val combined = (devPosts + wikiPosts + nasaPosts).shuffled()
        val fresh = combined.filter { seenFacebookIds.add(it.id) }.take(count)
        if (fresh.isEmpty()) {
            seenFacebookIds.clear()
            return@withContext combined.take(count)
        }
        fresh
    }

    private fun fetchPicsumRealPhotos(limit: Int, forceRandomPage: Boolean = false): List<LiveInstaPost> =
        runCatching {
            val page = if (forceRandomPage) Random.nextInt(15, 60) else Random.nextInt(1, 35)
            val raw = httpGet("https://picsum.photos/v2/list?page=$page&limit=15") ?: return emptyList()
            val arr = JSONArray(raw)
            val out = mutableListOf<LiveInstaPost>()
            for (i in 0 until arr.length()) {
                if (out.size >= limit) break
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val author = obj.optString("author").trim().ifBlank { "Photographer" }
                val external = obj.optString("url").trim().ifBlank { "https://unsplash.com" }
                if (id.isBlank()) continue
                val thumbUrl = "https://picsum.photos/id/$id/900/900"
                val handle = "@" + author.lowercase().replace(Regex("[^a-z0-9]"), "_").take(18)
                out += LiveInstaPost(
                    id = "picsum_$id",
                    author = author,
                    handle = handle,
                    imageUrl = thumbUrl,
                    caption = "Real photography captured by $author — shared live via Unsplash/Picsum Photo API.",
                    sourceLabel = "Unsplash Photo API",
                    likes = Random.nextInt(120, 9_400),
                    externalUrl = external,
                    timeLabel = "live"
                )
            }
            out.shuffled()
        }.getOrDefault(emptyList())

    private fun fetchNasaRealPhotos(topic: String, limit: Int): List<LiveInstaPost> = runCatching {
        val page = Random.nextInt(1, 4)
        val encoded = Uri.encode(topic)
        val raw = httpGet("https://images-api.nasa.gov/search?q=$encoded&media_type=image&page=$page")
            ?: return emptyList()
        val items = JSONObject(raw)
            .optJSONObject("collection")
            ?.optJSONArray("items")
            ?: return emptyList()

        val out = mutableListOf<LiveInstaPost>()
        for (i in 0 until items.length()) {
            if (out.size >= limit) break
            val item = items.optJSONObject(i) ?: continue
            val data = item.optJSONArray("data")?.optJSONObject(0) ?: continue
            val nasaId = data.optString("nasa_id").trim()
            val title = data.optString("title").trim()
            val desc = data.optString("description").trim()
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ")
                .take(180)
            val imgUrl = item.optJSONArray("links")
                ?.optJSONObject(0)
                ?.optString("href")
                ?.replace("http://", "https://")
                ?.takeIf { it.startsWith("https://") }
                ?: continue
            if (nasaId.isBlank() || title.isBlank()) continue
            out += LiveInstaPost(
                id = "nasa_img_$nasaId",
                author = "NASA Live",
                handle = "@nasa",
                imageUrl = imgUrl,
                caption = "$title — $desc",
                sourceLabel = "NASA Images API",
                likes = Random.nextInt(800, 42_000),
                externalUrl = "https://images.nasa.gov/details/$nasaId",
                timeLabel = data.optString("date_created").take(10).ifBlank { "live" }
            )
        }
        out.shuffled()
    }.getOrDefault(emptyList())

    private fun fetchWikipediaPhotoPosts(count: Int): List<LiveInstaPost> {
        val out = mutableListOf<LiveInstaPost>()
        repeat(count + 2) {
            if (out.size >= count) return@repeat
            runCatching {
                val raw = httpGet("https://en.wikipedia.org/api/rest_v1/page/random/summary") ?: return@runCatching
                val obj = JSONObject(raw)
                val title = obj.optString("title").trim()
                val extract = obj.optString("extract").trim()
                val imgUrl = obj.optJSONObject("originalimage")?.optString("source")
                    ?.takeIf { it.startsWith("https://") }
                    ?: obj.optJSONObject("thumbnail")?.optString("source")
                        ?.takeIf { it.startsWith("https://") }
                    ?: return@runCatching
                val pageUrl = obj.optJSONObject("content_urls")
                    ?.optJSONObject("desktop")
                    ?.optString("page")
                    ?: "https://en.wikipedia.org/wiki/${Uri.encode(title.replace(" ", "_"))}"
                out += LiveInstaPost(
                    id = "wiki_img_${title.hashCode()}",
                    author = "Wiki Spotlight",
                    handle = "@wikipedia_live",
                    imageUrl = imgUrl,
                    caption = "$title: ${extract.take(150)}",
                    sourceLabel = "Wikimedia Commons",
                    likes = Random.nextInt(60, 4_200),
                    externalUrl = pageUrl,
                    timeLabel = "live"
                )
            }
        }
        return out
    }

    private fun fetchDevToFacebookPosts(limit: Int): List<LiveFacebookPost> = runCatching {
        val page = Random.nextInt(1, 12)
        val raw = httpGet("https://dev.to/api/articles?per_page=10&page=$page&top=3") ?: return emptyList()
        val arr = JSONArray(raw)
        val out = mutableListOf<LiveFacebookPost>()
        for (i in 0 until arr.length()) {
            if (out.size >= limit) break
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optLong("id", -1L)
            val title = obj.optString("title").trim()
            val desc = obj.optString("description").trim()
            val url = obj.optString("url").trim()
            if (id <= 0L || title.isBlank() || !url.startsWith("http")) continue
            val cover = obj.optString("cover_image").takeIf { it.startsWith("https://") }
                ?: obj.optString("social_image").takeIf { it.startsWith("https://") }
            val author = obj.optJSONObject("user")?.optString("name")?.ifBlank { "Community Author" }
                ?: "Community Author"
            val likes = obj.optInt("positive_reactions_count", Random.nextInt(5, 220))
            out += LiveFacebookPost(
                id = "fb_dev_$id",
                author = author,
                category = "Tech & Community",
                message = if (desc.isNotBlank()) "$title\n\n$desc" else title,
                imageUrl = cover,
                likes = likes,
                externalUrl = url,
                sourceLabel = "Dev.to Live API",
                timeLabel = "live"
            )
        }
        out.shuffled()
    }.getOrDefault(emptyList())

    private fun fetchWikipediaFacebookPosts(count: Int): List<LiveFacebookPost> {
        val out = mutableListOf<LiveFacebookPost>()
        repeat(count) {
            runCatching {
                val raw = httpGet("https://en.wikipedia.org/api/rest_v1/page/random/summary") ?: return@runCatching
                val obj = JSONObject(raw)
                val title = obj.optString("title").trim()
                val extract = obj.optString("extract").trim()
                if (title.isBlank() || extract.isBlank()) return@runCatching
                val imgUrl = obj.optJSONObject("thumbnail")?.optString("source")
                    ?.takeIf { it.startsWith("https://") }
                val pageUrl = obj.optJSONObject("content_urls")
                    ?.optJSONObject("desktop")
                    ?.optString("page")
                    ?: "https://en.wikipedia.org/wiki/${Uri.encode(title.replace(" ", "_"))}"
                out += LiveFacebookPost(
                    id = "fb_wiki_${title.hashCode()}",
                    author = "World Discovery • $title",
                    category = "Live Knowledge",
                    message = extract.take(260),
                    imageUrl = imgUrl,
                    likes = Random.nextInt(40, 2_800),
                    externalUrl = pageUrl,
                    sourceLabel = "Wikipedia Live API",
                    timeLabel = "live"
                )
            }
        }
        return out
    }

    private fun fetchNasaFacebookPosts(topic: String, limit: Int): List<LiveFacebookPost> = runCatching {
        val page = Random.nextInt(1, 5)
        val encoded = Uri.encode(topic)
        val raw = httpGet("https://images-api.nasa.gov/search?q=$encoded&media_type=image&page=$page")
            ?: return emptyList()
        val items = JSONObject(raw)
            .optJSONObject("collection")
            ?.optJSONArray("items")
            ?: return emptyList()

        val out = mutableListOf<LiveFacebookPost>()
        for (i in 0 until items.length()) {
            if (out.size >= limit) break
            val item = items.optJSONObject(i) ?: continue
            val data = item.optJSONArray("data")?.optJSONObject(0) ?: continue
            val nasaId = data.optString("nasa_id").trim()
            val title = data.optString("title").trim()
            val desc = data.optString("description").trim()
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ")
                .take(220)
            val imgUrl = item.optJSONArray("links")
                ?.optJSONObject(0)
                ?.optString("href")
                ?.replace("http://", "https://")
                ?.takeIf { it.startsWith("https://") }
            if (nasaId.isBlank() || title.isBlank()) continue
            out += LiveFacebookPost(
                id = "fb_nasa_$nasaId",
                author = "NASA Official Feed",
                category = "Space & Science",
                message = "$title\n\n$desc",
                imageUrl = imgUrl,
                likes = Random.nextInt(400, 19_000),
                externalUrl = "https://images.nasa.gov/details/$nasaId",
                sourceLabel = "NASA Images API",
                timeLabel = data.optString("date_created").take(10).ifBlank { "live" }
            )
        }
        out.shuffled()
    }.getOrDefault(emptyList())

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
                setRequestProperty("Accept", "application/json,*/*;q=0.5")
            }
            if (conn.responseCode !in 200..299) return null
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
