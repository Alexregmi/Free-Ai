package com.example.security

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyInfo
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec

data class StoredApiKey(
    val id: String,
    val label: String,
    val maskedKey: String,
    val status: String, // VERIFIED, INVALID, UNVERIFIED
    val lastVerifiedAt: Long,
    val lastLatencyMs: Long,
    val modelCount: Int,
    val createdAt: Long,
    val isActive: Boolean
)

data class VaultSecurityInfo(
    val algorithm: String,
    val keySizeBits: Int,
    val hardwareBacked: Boolean,
    val backingLabel: String,
    val keyAlias: String,
    val backupsDisabled: Boolean = true,
    val storedKeyCount: Int = 0
)

data class KeyFormatCheck(
    val nonEmptyNoWhitespace: Boolean,
    val sufficientLength: Boolean,
    val validCharacters: Boolean,
    val looksLikeGoogleKey: Boolean
) {
    val isReadyForLiveCheck: Boolean
        get() = nonEmptyNoWhitespace && sufficientLength && validCharacters
}

/**
 * Encrypts user-supplied Gemini and external AI API keys using an Android Keystore AES-256-GCM master key.
 * Keys are stored as encrypted JSON entries in MODE_PRIVATE SharedPreferences and never logged or backed up.
 */
class SecureKeyVault(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    init {
        migrateLegacySingleKeyIfNeeded()
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun getSecurityInfo(): VaultSecurityInfo {
        val key = runCatching { getOrCreateMasterKey() }.getOrNull()
        val hardwareBacked = runCatching {
            if (key == null) return@runCatching false
            val factory = SecretKeyFactory.getInstance(key.algorithm, ANDROID_KEYSTORE)
            val info = factory.getKeySpec(key, KeyInfo::class.java) as KeyInfo
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                info.securityLevel == KeyProperties.SECURITY_LEVEL_TRUSTED_ENVIRONMENT ||
                    info.securityLevel == KeyProperties.SECURITY_LEVEL_STRONGBOX
            } else {
                @Suppress("DEPRECATION")
                info.isInsideSecureHardware
            }
        }.getOrDefault(false)

        val backingLabel = if (hardwareBacked) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) "Hardware-Backed TEE / StrongBox"
            else "Hardware-Backed Keystore"
        } else {
            "Android Keystore (Software)"
        }

        return VaultSecurityInfo(
            algorithm = "AES-256-GCM",
            keySizeBits = 256,
            hardwareBacked = hardwareBacked,
            backingLabel = backingLabel,
            keyAlias = KEY_ALIAS,
            backupsDisabled = true,
            storedKeyCount = readRawProfiles().length()
        )
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateMasterKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val ctB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$ivB64:$ctB64"
    }

    private fun decrypt(payload: String): String? {
        return try {
            val parts = payload.split(":", limit = 2)
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateMasterKey(), GCMParameterSpec(128, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    private fun migrateLegacySingleKeyIfNeeded() {
        val legacyEnc = prefs.getString(KEY_GEMINI_API_LEGACY, null) ?: return
        val existingArr = readRawProfiles()
        if (existingArr.length() == 0) {
            val plain = decrypt(legacyEnc)
            if (!plain.isNullOrBlank()) {
                upsertGeminiKey(
                    label = "Primary Gemini Key",
                    apiKey = plain,
                    status = STATUS_VERIFIED,
                    latencyMs = 0L,
                    modelCount = cachedModels.size,
                    makeActive = true
                )
            }
        }
        prefs.edit().remove(KEY_GEMINI_API_LEGACY).apply()
    }

    private fun readRawProfiles(): JSONArray {
        val raw = prefs.getString(KEY_PROFILES_JSON, null) ?: return JSONArray()
        return runCatching { JSONArray(raw) }.getOrElse { JSONArray() }
    }

    private fun writeRawProfiles(array: JSONArray) {
        prefs.edit().putString(KEY_PROFILES_JSON, array.toString()).commit()
    }

    fun getStoredKeyProfiles(): List<StoredApiKey> {
        val activeId = prefs.getString(KEY_ACTIVE_PROFILE_ID, null)
        val arr = readRawProfiles()
        val list = mutableListOf<StoredApiKey>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id")
            list.add(
                StoredApiKey(
                    id = id,
                    label = obj.optString("label", "Gemini Key"),
                    maskedKey = obj.optString("maskedKey", "••••••••"),
                    status = obj.optString("status", STATUS_UNVERIFIED),
                    lastVerifiedAt = obj.optLong("lastVerifiedAt", 0L),
                    lastLatencyMs = obj.optLong("lastLatencyMs", 0L),
                    modelCount = obj.optInt("modelCount", 0),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis()),
                    isActive = id == activeId
                )
            )
        }
        return list.sortedWith(compareByDescending<StoredApiKey> { it.isActive }.thenByDescending { it.lastVerifiedAt })
    }

    fun upsertGeminiKey(
        label: String,
        apiKey: String,
        status: String,
        latencyMs: Long,
        modelCount: Int,
        makeActive: Boolean = true,
        existingId: String? = null
    ): StoredApiKey {
        val cleaned = apiKey.trim()
        val arr = readRawProfiles()
        val now = System.currentTimeMillis()
        val encrypted = encrypt(cleaned)
        val masked = maskedKey(cleaned)

        var targetId = existingId
        var matchedIndex = -1
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if ((existingId != null && obj.optString("id") == existingId) ||
                obj.optString("maskedKey") == masked
            ) {
                matchedIndex = i
                targetId = obj.optString("id")
                break
            }
        }

        val finalId = targetId ?: UUID.randomUUID().toString()
        val cleanLabel = label.trim().ifBlank { "Gemini Key #${arr.length() + 1}" }

        val record = JSONObject()
            .put("id", finalId)
            .put("label", cleanLabel)
            .put("maskedKey", masked)
            .put("encryptedKey", encrypted)
            .put("status", status)
            .put("lastVerifiedAt", if (status == STATUS_VERIFIED) now else 0L)
            .put("lastLatencyMs", latencyMs)
            .put("modelCount", modelCount)
            .put("createdAt", if (matchedIndex >= 0) arr.getJSONObject(matchedIndex).optLong("createdAt", now) else now)

        if (matchedIndex >= 0) {
            arr.put(matchedIndex, record)
        } else {
            arr.put(record)
        }
        writeRawProfiles(arr)

        if (makeActive) {
            prefs.edit()
                .putString(KEY_ACTIVE_PROFILE_ID, finalId)
                .putBoolean(KEY_SESSION_UNLOCKED, status == STATUS_VERIFIED)
                .commit()
        }

        return StoredApiKey(
            id = finalId,
            label = cleanLabel,
            maskedKey = masked,
            status = status,
            lastVerifiedAt = if (status == STATUS_VERIFIED) now else 0L,
            lastLatencyMs = latencyMs,
            modelCount = modelCount,
            createdAt = record.optLong("createdAt", now),
            isActive = makeActive || prefs.getString(KEY_ACTIVE_PROFILE_ID, null) == finalId
        )
    }

    fun getDecryptedKeyById(id: String): String? {
        val arr = readRawProfiles()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id") == id) {
                return decrypt(obj.optString("encryptedKey"))?.takeIf { it.isNotBlank() }
            }
        }
        return null
    }

    fun getActiveProfile(): StoredApiKey? =
        getStoredKeyProfiles().firstOrNull { it.isActive } ?: getStoredKeyProfiles().firstOrNull()

    fun getGeminiApiKey(): String? {
        val activeId = prefs.getString(KEY_ACTIVE_PROFILE_ID, null)
        if (!activeId.isNullOrBlank()) {
            getDecryptedKeyById(activeId)?.let { return it }
        }
        // Fallback to first stored key if active was removed
        val firstId = readRawProfiles().optJSONObject(0)?.optString("id")
        return if (!firstId.isNullOrBlank()) getDecryptedKeyById(firstId) else null
    }

    fun setActiveProfile(id: String, markUnlocked: Boolean) {
        prefs.edit()
            .putString(KEY_ACTIVE_PROFILE_ID, id)
            .putBoolean(KEY_SESSION_UNLOCKED, markUnlocked)
            .commit()
    }

    fun updateProfileVerification(id: String, status: String, latencyMs: Long, modelCount: Int) {
        val arr = readRawProfiles()
        val now = System.currentTimeMillis()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id") == id) {
                obj.put("status", status)
                obj.put("lastLatencyMs", latencyMs)
                if (status == STATUS_VERIFIED) {
                    obj.put("lastVerifiedAt", now)
                    obj.put("modelCount", modelCount)
                }
                arr.put(i, obj)
                writeRawProfiles(arr)
                return
            }
        }
    }

    fun renameProfile(id: String, newLabel: String) {
        val clean = newLabel.trim()
        if (clean.isEmpty()) return
        val arr = readRawProfiles()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id") == id) {
                obj.put("label", clean)
                arr.put(i, obj)
                writeRawProfiles(arr)
                return
            }
        }
    }

    fun deleteProfile(id: String) {
        val arr = readRawProfiles()
        val next = JSONArray()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            if (obj.optString("id") != id) next.put(obj)
        }
        writeRawProfiles(next)
        if (prefs.getString(KEY_ACTIVE_PROFILE_ID, null) == id) {
            val replacementId = next.optJSONObject(0)?.optString("id")
            val editor = prefs.edit()
            if (replacementId.isNullOrBlank()) {
                editor.remove(KEY_ACTIVE_PROFILE_ID)
                    .putBoolean(KEY_SESSION_UNLOCKED, false)
                    .remove(KEY_MODELS_CACHE)
            } else {
                editor.putString(KEY_ACTIVE_PROFILE_ID, replacementId)
            }
            editor.commit()
        }
    }

    fun hasGeminiApiKey(): Boolean = getGeminiApiKey() != null

    var isSessionUnlocked: Boolean
        get() = prefs.getBoolean(KEY_SESSION_UNLOCKED, false) && hasGeminiApiKey()
        set(value) { prefs.edit().putBoolean(KEY_SESSION_UNLOCKED, value).commit() }

    /**
     * Locks the vault session while keeping encrypted keys securely saved for quick re-unlock.
     */
    fun lockSessionOnly() {
        prefs.edit().putBoolean(KEY_SESSION_UNLOCKED, false).commit()
    }

    /**
     * Permanently removes all encrypted keys and rotates the Android Keystore master key.
     */
    fun wipeVaultAndRotateMasterKey() {
        prefs.edit()
            .remove(KEY_PROFILES_JSON)
            .remove(KEY_ACTIVE_PROFILE_ID)
            .remove(KEY_GEMINI_API_LEGACY)
            .remove(KEY_MODELS_CACHE)
            .putBoolean(KEY_SESSION_UNLOCKED, false)
            .commit()

        runCatching {
            val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            if (keyStore.containsAlias(KEY_ALIAS)) {
                keyStore.deleteEntry(KEY_ALIAS)
            }
        }
    }

    fun saveGeminiApiKey(apiKey: String) {
        upsertGeminiKey(
            label = "Primary Gemini Key",
            apiKey = apiKey,
            status = STATUS_VERIFIED,
            latencyMs = 0L,
            modelCount = cachedModels.size,
            makeActive = true
        )
    }

    fun clearGeminiApiKey() {
        wipeVaultAndRotateMasterKey()
    }

    fun saveAgentApiKey(alias: String, apiKey: String) {
        val cleaned = apiKey.trim()
        if (cleaned.isEmpty()) {
            prefs.edit().remove("$AGENT_KEY_PREFIX$alias").apply()
        } else {
            prefs.edit().putString("$AGENT_KEY_PREFIX$alias", encrypt(cleaned)).apply()
        }
    }

    fun getAgentApiKey(alias: String): String? {
        val raw = prefs.getString("$AGENT_KEY_PREFIX$alias", null) ?: return null
        return decrypt(raw)?.takeIf { it.isNotBlank() }
    }

    fun deleteAgentApiKey(alias: String) {
        prefs.edit().remove("$AGENT_KEY_PREFIX$alias").apply()
    }

    var selectedModel: String
        get() = prefs.getString(KEY_SELECTED_MODEL, DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(value) { prefs.edit().putString(KEY_SELECTED_MODEL, value).apply() }

    var autoExecuteActions: Boolean
        get() = prefs.getBoolean(KEY_AUTO_EXECUTE, true)
        set(value) { prefs.edit().putBoolean(KEY_AUTO_EXECUTE, value).apply() }

    var voiceReplyEnabled: Boolean
        get() = prefs.getBoolean(KEY_VOICE_REPLY, false)
        set(value) { prefs.edit().putBoolean(KEY_VOICE_REPLY, value).apply() }

    var darkThemeEnabled: Boolean
        get() = prefs.getBoolean(KEY_DARK_THEME, true)
        set(value) { prefs.edit().putBoolean(KEY_DARK_THEME, value).apply() }

    var cachedModels: List<String>
        get() {
            val raw = prefs.getString(KEY_MODELS_CACHE, null).orEmpty()
            return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        }
        set(value) {
            prefs.edit().putString(KEY_MODELS_CACHE, value.joinToString(",")).apply()
        }

    fun maskedKey(apiKey: String? = getGeminiApiKey()): String {
        val k = apiKey ?: return "Not configured"
        if (k.length <= 10) return "••••••••"
        return "${k.take(6)}••••••${k.takeLast(4)}"
    }

    companion object {
        private const val PREFS_NAME = "auracontrol_secure_vault"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "auracontrol_master_key_v1"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_GEMINI_API_LEGACY = "gemini_api_key_enc"
        private const val KEY_PROFILES_JSON = "gemini_key_profiles_v2"
        private const val KEY_ACTIVE_PROFILE_ID = "active_gemini_profile_id"
        private const val KEY_SESSION_UNLOCKED = "vault_session_unlocked"
        private const val AGENT_KEY_PREFIX = "agent_key_enc_"
        private const val KEY_SELECTED_MODEL = "selected_gemini_model"
        private const val KEY_AUTO_EXECUTE = "auto_execute_device_actions"
        private const val KEY_VOICE_REPLY = "voice_reply_enabled"
        private const val KEY_DARK_THEME = "dark_theme_enabled"
        private const val KEY_MODELS_CACHE = "cached_models_csv"
        const val DEFAULT_MODEL = "gemini-2.5-flash"

        const val STATUS_VERIFIED = "VERIFIED"
        const val STATUS_INVALID = "INVALID"
        const val STATUS_UNVERIFIED = "UNVERIFIED"

        fun inspectFormat(raw: String): KeyFormatCheck {
            val extracted = extractApiKeyFromText(raw)
            val hasText = extracted.isNotEmpty()
            val noSpaces = hasText && extracted.none { it.isWhitespace() }
            val minLen = extracted.length >= 20
            val validChars = hasText && extracted.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == '.' }
            val googlePrefix = extracted.startsWith("AIza") || extracted.startsWith("AQ.")
            return KeyFormatCheck(
                nonEmptyNoWhitespace = noSpaces,
                sufficientLength = minLen,
                validCharacters = validChars,
                looksLikeGoogleKey = googlePrefix
            )
        }

        /**
         * Extracts a Gemini API key from raw text or an uploaded .env / .txt / .key / .json file.
         */
        fun extractApiKeyFromText(rawContent: String): String {
            val text = rawContent.trim()
            if (text.isEmpty()) return ""

            val envRegex = Regex(
                """(?:GEMINI_API_KEY|GOOGLE_API_KEY|API_KEY)\s*[:=]\s*["']?([A-Za-z0-9_.\-]{16,})["']?""",
                RegexOption.IGNORE_CASE
            )
            envRegex.find(text)?.groupValues?.getOrNull(1)?.let { return it.trim() }

            val aizaRegex = Regex("""AIza[0-9A-Za-z_\-]{20,}""")
            aizaRegex.find(text)?.value?.let { return it.trim() }

            return text.lines()
                .map { it.trim() }
                .firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
                ?.trim('"', '\'', ' ')
                .orEmpty()
        }
    }
}
