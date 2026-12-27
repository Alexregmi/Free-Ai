package com.example.sandbox

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections

/**
 * Fetches REAL cooking recipes and food photography from the zero-key TheMealDB public API.
 * Deduplicates seenMealIds so Nova cooks something new every time!
 */
object AiLifeApiService {

    private const val CONNECT_TIMEOUT_MS = 7_000
    private const val READ_TIMEOUT_MS = 8_000
    private const val MAX_BYTES = 180_000
    private const val USER_AGENT = "Mozilla/5.0 (Linux; Android 14) LiveAiPhone/3.0"

    private val seenMealIds: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    suspend fun fetchRandomRealMeal(): RealMealRecipe? = withContext(Dispatchers.IO) {
        repeat(3) {
            val meal = fetchSingleMeal() ?: return@repeat
            if (seenMealIds.add(meal.id)) return@withContext meal
        }
        // Fallback: allow returning latest meal if all random draws repeated
        seenMealIds.clear()
        fetchSingleMeal()
    }

    private fun fetchSingleMeal(): RealMealRecipe? = runCatching {
        val raw = httpGet("https://www.themealdb.com/api/json/v1/1/random.php") ?: return null
        val meal = JSONObject(raw).optJSONArray("meals")?.optJSONObject(0) ?: return null
        val id = meal.optString("idMeal").trim()
        val name = meal.optString("strMeal").trim()
        if (id.isBlank() || name.isBlank()) return null
        val category = meal.optString("strCategory").ifBlank { "Home Cooking" }
        val area = meal.optString("strArea").ifBlank { "World" }
        val thumb = meal.optString("strMealThumb").trim().replace("http://", "https://")
        val instructions = meal.optString("strInstructions")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(260)
        val source = meal.optString("strSource").takeIf { it.startsWith("http") }
            ?: "https://www.themealdb.com/meal/$id"
        RealMealRecipe(
            id = id,
            name = name,
            category = category,
            area = area,
            imageUrl = thumb,
            instructions = instructions.ifBlank { "Freshly cooked $area $category dish!" },
            sourceUrl = source
        )
    }.getOrNull()

    private fun httpGet(urlString: String): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                instanceFollowRedirects = true
                requestMethod = "GET"
                setRequestProperty("User-Agent", USER_AGENT)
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
