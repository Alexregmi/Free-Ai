package com.example.sandbox

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Fetches live readable webpage text or Wikipedia search summaries safely on Dispatchers.IO.
 * Falls back cleanly to curated SandboxCatalog content when blocked, offline, or non-HTML.
 */
object SandboxWebFetcher {

    private const val CONNECT_TIMEOUT_MS = 6_000
    private const val READ_TIMEOUT_MS = 6_500
    private const val MAX_BYTES = 220_000
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) LivePhoneReader/2.0"

    suspend fun fetchPage(rawInput: String): SandboxBrowserPage = withContext(Dispatchers.IO) {
        val clean = rawInput.trim().ifEmpty { "autonomous ai agents" }
        val looksLikeUrl = clean.startsWith("http://") ||
            clean.startsWith("https://") ||
            (clean.contains(".") && !clean.contains(" "))

        if (looksLikeUrl) {
            val normalizedUrl = if (clean.startsWith("http")) clean else "https://$clean"
            fetchLiveUrl(rawInput = clean, url = normalizedUrl)
                ?: SandboxCatalog.buildBrowserPage(clean).copy(
                    fetchNote = "Site blocked inline reader — tap Open in Chrome to view live."
                )
        } else {
            fetchLiveSearch(query = clean)
                ?: SandboxCatalog.buildBrowserPage(clean).copy(
                    fetchNote = "Live search unavailable right now — showing cached brief."
                )
        }
    }

    private fun fetchLiveUrl(rawInput: String, url: String): SandboxBrowserPage? {
        return runCatching {
            val body = httpGetString(url) ?: return null
            val title = extractTag(body, "title")
                ?: runCatching { Uri.parse(url).host }.getOrNull()
                ?: url
            val metaDesc = extractMetaDescription(body)
            val paragraphs = extractReadableParagraphs(body)
            if (paragraphs.isEmpty() && metaDesc.isNullOrBlank()) return null

            val host = runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault(url)
            val summary = metaDesc?.takeIf { it.length >= 25 }
                ?: paragraphs.firstOrNull().orEmpty()
            val highlights = paragraphs
                .drop(if (metaDesc.isNullOrBlank()) 1 else 0)
                .take(3)
                .map { if (it.length > 160) it.take(157) + "…" else it }

            SandboxBrowserPage(
                queryOrUrl = rawInput,
                title = decodeHtmlEntities(title).take(90),
                displayUrl = url,
                summary = decodeHtmlEntities(summary).take(360),
                keyFacts = highlights.ifEmpty {
                    listOf("Fetched live from $host on this phone.")
                },
                results = listOf(
                    BrowserSearchResult(
                        title = "Open original page on $host",
                        url = url,
                        snippet = "View full layout, media, and scripts in your device browser."
                    )
                ),
                externalUrl = url,
                isDirectUrl = true,
                isLiveFetched = true,
                isLoading = false,
                readerParagraphs = paragraphs.take(10),
                fetchNote = "Live webpage text fetched from $host"
            )
        }.getOrNull()
    }

    private suspend fun fetchLiveSearch(query: String): SandboxBrowserPage? {
        val ddg = LiveApiService.fetchDuckDuckGoAnswer(query)
        val wikiPage = fetchWikipediaSearch(query)

        if (wikiPage != null) {
            val ddgAbstract = ddg?.first.orEmpty()
            val ddgResults = ddg?.second.orEmpty()
            val mergedResults = (wikiPage.results + ddgResults)
                .distinctBy { it.url }
                .take(7)
            val combinedSummary = when {
                ddgAbstract.length >= 40 && wikiPage.summary.length < 40 -> ddgAbstract
                else -> wikiPage.summary
            }
            val combinedParagraphs = buildList {
                if (ddgAbstract.isNotBlank() && ddgAbstract != combinedSummary) add(ddgAbstract)
                addAll(wikiPage.readerParagraphs)
            }
            return wikiPage.copy(
                summary = combinedSummary,
                results = mergedResults,
                readerParagraphs = combinedParagraphs,
                fetchNote = if (ddg != null) {
                    "Live web search via DuckDuckGo + Wikipedia API"
                } else wikiPage.fetchNote
            )
        }

        if (ddg != null) {
            val encoded = Uri.encode(query)
            val leadUrl = ddg.second.firstOrNull()?.url ?: "https://www.google.com/search?q=$encoded"
            val summary = ddg.first.ifBlank {
                ddg.second.firstOrNull()?.snippet ?: "Live web answers loaded for \"$query\"."
            }
            return SandboxBrowserPage(
                queryOrUrl = query,
                title = "Google Chrome AI: $query",
                displayUrl = "google.com/search?q=$encoded",
                summary = summary,
                keyFacts = ddg.second.take(3).map { it.snippet.take(120) },
                results = ddg.second,
                externalUrl = leadUrl,
                isDirectUrl = false,
                isLiveFetched = true,
                isLoading = false,
                readerParagraphs = listOf(summary),
                fetchNote = "Live search via DuckDuckGo Instant Answer API"
            )
        }
        return null
    }

    private fun fetchWikipediaSearch(query: String): SandboxBrowserPage? {
        return runCatching {
            val encoded = Uri.encode(query)
            val apiUrl = "https://en.wikipedia.org/w/api.php?action=opensearch&search=$encoded&limit=5&namespace=0&format=json"
            val jsonText = httpGetString(apiUrl) ?: return null
            val root = JSONArray(jsonText)
            if (root.length() < 4) return null

            val titles = root.getJSONArray(1)
            val snippets = root.getJSONArray(2)
            val urls = root.getJSONArray(3)
            if (titles.length() == 0) return null

            val results = mutableListOf<BrowserSearchResult>()
            var leadSummary = ""
            var leadTitle = query
            var leadUrl = "https://www.google.com/search?q=$encoded"
            for (i in 0 until titles.length()) {
                val t = titles.optString(i).trim()
                val s = snippets.optString(i).trim()
                val u = urls.optString(i).trim()
                if (t.isBlank() || u.isBlank()) continue
                if (results.isEmpty()) {
                    leadTitle = t
                    leadSummary = s
                    leadUrl = u
                }
                results += BrowserSearchResult(
                    title = t,
                    url = u,
                    snippet = s.ifBlank { "Tap to read live article summary." }
                )
            }
            if (results.isEmpty()) return null

            val restTitle = Uri.encode(leadTitle.replace(" ", "_"))
            val extractParagraphs = runCatching {
                val summaryJson = httpGetString("https://en.wikipedia.org/api/rest_v1/page/summary/$restTitle")
                    ?.let { JSONObject(it) }
                val extract = summaryJson?.optString("extract").orEmpty().trim()
                if (extract.isNotEmpty()) {
                    leadSummary = extract
                    listOf(extract)
                } else emptyList()
            }.getOrDefault(emptyList())

            SandboxBrowserPage(
                queryOrUrl = query,
                title = leadTitle,
                displayUrl = "google.com/search • $query",
                summary = leadSummary.ifBlank { "Live web results loaded for \"$query\"." },
                keyFacts = results.take(3).map { "${it.title}: ${it.snippet.take(110)}" },
                results = results,
                externalUrl = leadUrl,
                isDirectUrl = false,
                isLiveFetched = true,
                isLoading = false,
                readerParagraphs = extractParagraphs,
                fetchNote = "Live search fetched via Wikipedia API"
            )
        }.getOrNull()
    }

    private fun httpGetString(urlString: String): String? {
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
                setRequestProperty("Accept", "text/html,application/json;q=0.9,*/*;q=0.5")
            }
            val code = conn.responseCode
            if (code !in 200..299) return null

            val contentType = conn.contentType.orEmpty().lowercase()
            if (contentType.isNotBlank() &&
                !contentType.contains("text") &&
                !contentType.contains("json") &&
                !contentType.contains("xml")
            ) {
                return null
            }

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

    private fun extractTag(html: String, tag: String): String? {
        val regex = Regex("<$tag[^>]*>(.*?)</$tag>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        return regex.find(html)?.groupValues?.getOrNull(1)
            ?.replace(Regex("<[^>]+>"), " ")
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.takeIf { it.isNotBlank() }
    }

    private fun extractMetaDescription(html: String): String? {
        val r1 = Regex(
            "<meta[^>]+name=[\"']description[\"'][^>]+content=[\"']([^\"']+)[\"']",
            RegexOption.IGNORE_CASE
        )
        val r2 = Regex(
            "<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+name=[\"']description[\"']",
            RegexOption.IGNORE_CASE
        )
        val match = r1.find(html) ?: r2.find(html)
        return match?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun extractReadableParagraphs(html: String): List<String> {
        val cleaned = html
            .replace(Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL), " ")
            .replace(Regex("<(script|style|noscript|svg|header|footer|nav)[^>]*>.*?</\\1>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)), " ")

        val pRegex = Regex("<p[^>]*>(.*?)</p>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val extracted = pRegex.findAll(cleaned)
            .map { match ->
                decodeHtmlEntities(
                    match.groupValues[1]
                        .replace(Regex("<[^>]+>"), " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                )
            }
            .filter { it.length >= 45 }
            .distinct()
            .take(12)
            .toList()

        if (extracted.isNotEmpty()) return extracted

        // Fallback plain text chunking for simple pages without <p> tags
        val plain = decodeHtmlEntities(
            cleaned.replace(Regex("<[^>]+>"), "\n")
                .replace(Regex("[ \\t]+"), " ")
        )
        return plain.lines()
            .map { it.trim() }
            .filter { it.length >= 50 }
            .distinct()
            .take(8)
    }

    private fun decodeHtmlEntities(input: String): String = input
        .replace("&amp;", "&")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&nbsp;", " ")
        .replace(Regex("&#(\\d+);")) { m ->
            val code = m.groupValues[1].toIntOrNull()
            if (code != null && code in 32..126) code.toChar().toString() else " "
        }

    /**
     * Fetches real live tech headlines from the public Hacker News Firebase API (no API key needed).
     */
    suspend fun fetchLiveTechHeadlines(limit: Int = 5): List<SandboxTweet> = withContext(Dispatchers.IO) {
        runCatching {
            val idsRaw = httpGetString("https://hacker-news.firebaseio.com/v0/topstories.json") ?: return@withContext emptyList()
            val ids = JSONArray(idsRaw)
            val result = mutableListOf<SandboxTweet>()
            val count = minOf(limit, ids.length())
            for (i in 0 until count) {
                val id = ids.optLong(i, -1L)
                if (id <= 0L) continue
                val itemRaw = httpGetString("https://hacker-news.firebaseio.com/v0/item/$id.json") ?: continue
                val item = JSONObject(itemRaw)
                val title = item.optString("title").trim()
                if (title.isBlank()) continue
                val by = item.optString("by", "hn_user")
                val score = item.optInt("score", 10)
                val comments = item.optInt("descendants", 0)
                val url = item.optString("url").takeIf { it.startsWith("http") }
                    ?: "https://news.ycombinator.com/item?id=$id"
                val host = runCatching { Uri.parse(url).host?.removePrefix("www.") }.getOrNull() ?: "news.ycombinator.com"
                result += SandboxTweet(
                    id = "hn_$id",
                    author = "Hacker News Live",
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
            result
        }.getOrDefault(emptyList())
    }

    /**
     * Launches a real URL directly in Google Chrome when installed, falling back cleanly to the default browser.
     */
    fun openInRealChrome(context: Context, rawUrl: String): Boolean =
        openInRealApp(context, "com.android.chrome", rawUrl)

    /**
     * Launches a real URL inside a preferred Android app (Instagram, Facebook, YouTube, Chrome),
     * falling back cleanly to Chrome or the default system browser if not installed.
     */
    fun openInRealApp(context: Context, preferredPackage: String, rawUrl: String): Boolean {
        val clean = rawUrl.trim()
        if (clean.isBlank()) return false
        val normalized = if (clean.startsWith("http://") || clean.startsWith("https://")) clean else "https://$clean"
        val uri = Uri.parse(normalized)
        val appIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(preferredPackage)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(appIntent)
            true
        }.getOrElse {
            runCatching {
                val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }
}
