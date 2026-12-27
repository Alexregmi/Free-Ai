package com.example.device

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.MediaStore
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import org.json.JSONObject
import java.util.Locale

data class DeviceTelemetry(
    val batteryPercent: Int,
    val isCharging: Boolean,
    val networkLabel: String,
    val mediaVolumePct: Int,
    val ringVolumePct: Int,
    val alarmVolumePct: Int,
    val usedRamMb: Long,
    val totalRamMb: Long,
    val freeStorageGb: Double,
    val totalStorageGb: Double,
    val deviceModel: String,
    val androidVersion: String,
    val flashlightOn: Boolean,
    val hasFlashlight: Boolean
)

data class ActionExecutionResult(
    val success: Boolean,
    val message: String,
    val payloadJson: JSONObject = JSONObject()
)

class DeviceActionExecutor(private val context: Context) {

    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var torchEnabled: Boolean = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            torchEnabled = enabled
        }
    }

    init {
        createNotificationChannel()
        runCatching {
            val cm = appContext.getSystemService(CameraManager::class.java)
            cm?.registerTorchCallback(torchCallback, null)
        }
        runCatching {
            tts = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    tts?.language = Locale.getDefault()
                    ttsReady = true
                }
            }
        }
    }

    fun release() {
        runCatching {
            val cm = appContext.getSystemService(CameraManager::class.java)
            cm?.unregisterTorchCallback(torchCallback)
        }
        runCatching {
            tts?.stop()
            tts?.shutdown()
            tts = null
        }
    }

    fun isTorchOn(): Boolean = torchEnabled

    fun readTelemetry(): DeviceTelemetry {
        val batteryIntent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val cm = appContext.getSystemService(ConnectivityManager::class.java)
        val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
        val networkLabel = when {
            caps == null -> "Offline"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Connected"
        }

        val audio = appContext.getSystemService(AudioManager::class.java)
        val mediaPct = streamPercent(audio, AudioManager.STREAM_MUSIC)
        val ringPct = streamPercent(audio, AudioManager.STREAM_RING)
        val alarmPct = streamPercent(audio, AudioManager.STREAM_ALARM)

        val am = appContext.getSystemService(ActivityManager::class.java)
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val usedRamMb = (memInfo.totalMem - memInfo.availMem).coerceAtLeast(0L) / (1024L * 1024L)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalStorageGb = (stat.totalBytes.toDouble()) / (1024.0 * 1024.0 * 1024.0)
        val freeStorageGb = (stat.availableBytes.toDouble()) / (1024.0 * 1024.0 * 1024.0)

        val hasFlash = findTorchCameraId() != null

        return DeviceTelemetry(
            batteryPercent = batteryPct,
            isCharging = charging,
            networkLabel = networkLabel,
            mediaVolumePct = mediaPct,
            ringVolumePct = ringPct,
            alarmVolumePct = alarmPct,
            usedRamMb = usedRamMb,
            totalRamMb = totalRamMb,
            freeStorageGb = freeStorageGb,
            totalStorageGb = totalStorageGb,
            deviceModel = "${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }} ${Build.MODEL}",
            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            flashlightOn = torchEnabled,
            hasFlashlight = hasFlash
        )
    }

    fun execute(toolName: String, args: JSONObject): ActionExecutionResult {
        return when (toolName) {
            "get_device_status" -> {
                val t = readTelemetry()
                val json = JSONObject()
                    .put("batteryPercent", t.batteryPercent)
                    .put("isCharging", t.isCharging)
                    .put("network", t.networkLabel)
                    .put("mediaVolumePercent", t.mediaVolumePct)
                    .put("ringVolumePercent", t.ringVolumePct)
                    .put("alarmVolumePercent", t.alarmVolumePct)
                    .put("usedRamMb", t.usedRamMb)
                    .put("totalRamMb", t.totalRamMb)
                    .put("freeStorageGb", String.format(Locale.US, "%.1f", t.freeStorageGb))
                    .put("totalStorageGb", String.format(Locale.US, "%.1f", t.totalStorageGb))
                    .put("flashlightOn", t.flashlightOn)
                    .put("device", t.deviceModel)
                    .put("android", t.androidVersion)
                ActionExecutionResult(
                    success = true,
                    message = "Battery ${t.batteryPercent}%${if (t.isCharging) " (charging)" else ""}, ${t.networkLabel}, Media ${t.mediaVolumePct}%, RAM ${t.usedRamMb}/${t.totalRamMb} MB, ${String.format(Locale.US, "%.1f", t.freeStorageGb)} GB free.",
                    payloadJson = json
                )
            }

            "toggle_flashlight" -> setFlashlight(args.optBoolean("enabled", !torchEnabled))

            "set_volume" -> setStreamVolume(
                streamName = args.optString("stream", "media"),
                percent = args.optInt("percent", 50).coerceIn(0, 100)
            )

            "set_alarm" -> setAlarm(
                hour = args.optInt("hour", 7).coerceIn(0, 23),
                minute = args.optInt("minute", 0).coerceIn(0, 59),
                label = args.optString("label", "AuraControl Alarm")
            )

            "set_timer" -> setTimer(
                seconds = args.optInt("seconds", 60).coerceAtLeast(1),
                label = args.optString("label", "AuraControl Timer")
            )

            "open_app" -> launchAppByQuery(args.optString("query", ""))

            "list_launchable_apps" -> listLaunchableApps()

            "open_settings" -> openSettingsPanel(args.optString("panel", "main"))

            "dial_number" -> {
                val number = args.optString("phoneNumber", "").trim()
                if (number.isEmpty()) ActionExecutionResult(false, "Phone number is empty.")
                else startExternalIntent(
                    Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")),
                    "Opened dialer for $number"
                )
            }

            "send_sms_draft" -> {
                val phone = args.optString("phoneNumber", "").trim()
                val msg = args.optString("message", "")
                val uri = Uri.parse(if (phone.isNotEmpty()) "smsto:$phone" else "smsto:")
                val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                    putExtra("sms_body", msg)
                }
                startExternalIntent(intent, "Opened SMS composer${if (phone.isNotEmpty()) " for $phone" else ""}.")
            }

            "send_email_draft" -> {
                val to = args.optString("to", "").trim()
                val subject = args.optString("subject", "")
                val body = args.optString("body", "")
                val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:")).apply {
                    if (to.isNotEmpty()) putExtra(Intent.EXTRA_EMAIL, arrayOf(to))
                    putExtra(Intent.EXTRA_SUBJECT, subject)
                    putExtra(Intent.EXTRA_TEXT, body)
                }
                startExternalIntent(intent, "Opened email composer: \"$subject\"")
            }

            "open_url" -> {
                val rawUrl = args.optString("url", "").trim()
                val normalized = when {
                    rawUrl.startsWith("http://") || rawUrl.startsWith("https://") -> rawUrl
                    rawUrl.isNotEmpty() -> "https://$rawUrl"
                    else -> ""
                }
                if (normalized.isEmpty()) ActionExecutionResult(false, "URL is empty.")
                else startExternalIntent(
                    Intent(Intent.ACTION_VIEW, Uri.parse(normalized)),
                    "Opened $normalized"
                )
            }

            "web_search" -> {
                val query = args.optString("query", "").trim()
                if (query.isEmpty()) ActionExecutionResult(false, "Search query is empty.")
                else {
                    val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
                        putExtra(android.app.SearchManager.QUERY, query)
                    }
                    val res = startExternalIntent(intent, "Searching for \"$query\"")
                    if (res.success) res else startExternalIntent(
                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}")),
                        "Opened web search for \"$query\""
                    )
                }
            }

            "open_maps" -> {
                val query = args.optString("query", "").trim()
                if (query.isEmpty()) ActionExecutionResult(false, "Location query is empty.")
                else startExternalIntent(
                    Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}")),
                    "Opened Maps for \"$query\""
                )
            }

            "create_calendar_event" -> {
                val title = args.optString("title", "AuraControl Event")
                val desc = args.optString("description", "")
                val loc = args.optString("location", "")
                val startOffsetMin = args.optInt("minutesFromNow", 60)
                val durationMin = args.optInt("durationMinutes", 30).coerceAtLeast(5)
                val startMs = System.currentTimeMillis() + startOffsetMin * 60_000L
                val endMs = startMs + durationMin * 60_000L
                val intent = Intent(Intent.ACTION_INSERT).apply {
                    data = CalendarContract.Events.CONTENT_URI
                    putExtra(CalendarContract.Events.TITLE, title)
                    putExtra(CalendarContract.Events.DESCRIPTION, desc)
                    putExtra(CalendarContract.Events.EVENT_LOCATION, loc)
                    putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMs)
                    putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMs)
                }
                startExternalIntent(intent, "Opened Calendar event: \"$title\"")
            }

            "set_clipboard" -> {
                val text = args.optString("text", "")
                val cb = appContext.getSystemService(ClipboardManager::class.java)
                cb?.setPrimaryClip(ClipData.newPlainText("AuraControl", text))
                ActionExecutionResult(true, "Copied to clipboard (${text.length} chars).")
            }

            "read_clipboard" -> {
                val cb = appContext.getSystemService(ClipboardManager::class.java)
                val text = cb?.primaryClip?.getItemAt(0)?.coerceToText(appContext)?.toString().orEmpty()
                if (text.isEmpty()) ActionExecutionResult(true, "Clipboard is currently empty.")
                else ActionExecutionResult(
                    true,
                    "Clipboard content: \"${text.take(180)}\"",
                    JSONObject().put("text", text)
                )
            }

            "share_text" -> {
                val text = args.optString("text", "")
                val title = args.optString("title", "Share via AuraControl")
                val share = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startExternalIntent(Intent.createChooser(share, title), "Opened Share Sheet.")
            }

            "vibrate_device" -> {
                val duration = args.optLong("durationMs", 250L).coerceIn(50L, 1500L)
                vibrate(duration)
            }

            "speak_aloud" -> speak(args.optString("text", ""))

            "send_notification" -> postNotification(
                title = args.optString("title", "AuraControl"),
                message = args.optString("message", "")
            )

            "open_camera" -> startExternalIntent(
                Intent(MediaStore.ACTION_IMAGE_CAPTURE),
                "Launched Camera."
            )

            else -> ActionExecutionResult(false, "Unknown action: $toolName")
        }
    }

    fun setFlashlight(enabled: Boolean): ActionExecutionResult {
        return try {
            val cm = appContext.getSystemService(CameraManager::class.java)
                ?: return ActionExecutionResult(false, "CameraManager unavailable.")
            val camId = findTorchCameraId()
                ?: return ActionExecutionResult(false, "No flashlight hardware detected on this device.")
            cm.setTorchMode(camId, enabled)
            torchEnabled = enabled
            ActionExecutionResult(true, if (enabled) "Flashlight turned ON." else "Flashlight turned OFF.")
        } catch (e: Exception) {
            ActionExecutionResult(false, "Flashlight error: ${e.localizedMessage ?: "Unavailable"}")
        }
    }

    fun setStreamVolume(streamName: String, percent: Int): ActionExecutionResult {
        val stream = when (streamName.lowercase()) {
            "ring" -> AudioManager.STREAM_RING
            "alarm" -> AudioManager.STREAM_ALARM
            "notification" -> AudioManager.STREAM_NOTIFICATION
            else -> AudioManager.STREAM_MUSIC
        }
        return try {
            val audio = appContext.getSystemService(AudioManager::class.java)
                ?: return ActionExecutionResult(false, "AudioManager unavailable.")
            val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
            val target = ((percent.coerceIn(0, 100) / 100.0) * max).toInt().coerceIn(0, max)
            audio.setStreamVolume(stream, target, 0)
            ActionExecutionResult(true, "${streamName.replaceFirstChar { it.uppercase() }} volume set to $percent% ($target/$max).")
        } catch (e: Exception) {
            ActionExecutionResult(false, "Could not change volume (Do Not Disturb may restrict ring changes): ${e.localizedMessage}")
        }
    }

    fun setAlarm(hour: Int, minute: Int, label: String): ActionExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startExternalIntent(
            intent,
            String.format(Locale.US, "Alarm requested for %02d:%02d (%s).", hour, minute, label)
        )
    }

    fun setTimer(seconds: Int, label: String): ActionExecutionResult {
        val intent = Intent(AlarmClock.ACTION_SET_TIMER).apply {
            putExtra(AlarmClock.EXTRA_LENGTH, seconds)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
            putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        return startExternalIntent(intent, "Timer set for ${seconds}s ($label).")
    }

    fun openSettingsPanel(panel: String): ActionExecutionResult {
        val action = when (panel.lowercase()) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "airplane" -> Settings.ACTION_AIRPLANE_MODE_SETTINGS
            "location" -> Settings.ACTION_LOCATION_SOURCE_SETTINGS
            "apps" -> Settings.ACTION_APPLICATION_SETTINGS
            "accessibility" -> Settings.ACTION_ACCESSIBILITY_SETTINGS
            "notifications" -> Settings.ACTION_APP_NOTIFICATION_SETTINGS
            "datetime" -> Settings.ACTION_DATE_SETTINGS
            "security" -> Settings.ACTION_SECURITY_SETTINGS
            "storage" -> Settings.ACTION_INTERNAL_STORAGE_SETTINGS
            "app_info" -> Settings.ACTION_APPLICATION_DETAILS_SETTINGS
            "write_settings" -> Settings.ACTION_MANAGE_WRITE_SETTINGS
            else -> Settings.ACTION_SETTINGS
        }
        val intent = Intent(action).apply {
            when (panel.lowercase()) {
                "app_info", "write_settings" -> data = Uri.parse("package:${appContext.packageName}")
                "notifications" -> putExtra(Settings.EXTRA_APP_PACKAGE, appContext.packageName)
            }
        }
        return startExternalIntent(intent, "Opened ${panel.replace('_', ' ')} settings.")
    }

    fun launchAppByQuery(query: String): ActionExecutionResult {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return ActionExecutionResult(false, "App name is empty.")
        val pm = appContext.packageManager

        // Direct package name check
        pm.getLaunchIntentForPackage(trimmed)?.let { direct ->
            return startExternalIntent(direct, "Launched $trimmed")
        }

        // Search installed launcher activities declared via <queries>
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(mainIntent, 0)
        val match = apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString()
            label.equals(trimmed, ignoreCase = true)
        } ?: apps.firstOrNull { info ->
            val label = info.loadLabel(pm).toString()
            label.contains(trimmed, ignoreCase = true) ||
                info.activityInfo.packageName.contains(trimmed, ignoreCase = true)
        }

        return if (match != null) {
            val launch = pm.getLaunchIntentForPackage(match.activityInfo.packageName)
            if (launch != null) {
                startExternalIntent(launch, "Launched ${match.loadLabel(pm)}.")
            } else {
                ActionExecutionResult(false, "Found ${match.loadLabel(pm)}, but it cannot be launched directly.")
            }
        } else {
            ActionExecutionResult(false, "No installed app matched \"$trimmed\".")
        }
    }

    private fun listLaunchableApps(): ActionExecutionResult {
        val pm = appContext.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val labels = pm.queryIntentActivities(mainIntent, 0)
            .map { it.loadLabel(pm).toString() }
            .distinct()
            .sorted()
        val sample = labels.take(40).joinToString(", ")
        return ActionExecutionResult(
            success = true,
            message = "${labels.size} apps visible: $sample",
            payloadJson = JSONObject().put("count", labels.size).put("apps", sample)
        )
    }

    fun vibrate(durationMs: Long): ActionExecutionResult {
        return try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(durationMs)
                }
                ActionExecutionResult(true, "Vibrated device for ${durationMs}ms.")
            } else {
                ActionExecutionResult(false, "Device does not have a vibrator motor.")
            }
        } catch (e: Exception) {
            ActionExecutionResult(false, "Vibration failed: ${e.localizedMessage}")
        }
    }

    fun speak(text: String): ActionExecutionResult {
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return ActionExecutionResult(false, "No text to speak.")
        return if (ttsReady && tts != null) {
            tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "aura_tts_${System.currentTimeMillis()}")
            ActionExecutionResult(true, "Speaking aloud: \"${cleaned.take(60)}${if (cleaned.length > 60) "…" else ""}\"")
        } else {
            ActionExecutionResult(false, "Text-to-Speech engine is initializing. Please try again.")
        }
    }

    fun postNotification(title: String, message: String): ActionExecutionResult {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                return ActionExecutionResult(false, "Notification permission not granted yet. Enable it in Control Hub.")
            }
        }
        return try {
            val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            NotificationManagerCompat.from(appContext)
                .notify((System.currentTimeMillis() % 100000).toInt(), notification)
            ActionExecutionResult(true, "Notification posted: \"$title\"")
        } catch (e: SecurityException) {
            ActionExecutionResult(false, "Notification permission required.")
        }
    }

    private fun startExternalIntent(intent: Intent, successMessage: String): ActionExecutionResult {
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(intent)
            ActionExecutionResult(true, successMessage)
        } catch (e: Exception) {
            ActionExecutionResult(false, "Could not launch action: ${e.localizedMessage ?: "No compatible app found."}")
        }
    }

    private fun streamPercent(audio: AudioManager?, stream: Int): Int {
        if (audio == null) return 0
        val max = audio.getStreamMaxVolume(stream).coerceAtLeast(1)
        val cur = audio.getStreamVolume(stream)
        return ((cur * 100.0) / max).toInt().coerceIn(0, 100)
    }

    private fun findTorchCameraId(): String? {
        return try {
            val cm = appContext.getSystemService(CameraManager::class.java) ?: return null
            cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            } ?: cm.cameraIdList.firstOrNull { id ->
                cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                appContext.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = appContext.getString(R.string.notification_channel_desc)
            }
            appContext.getSystemService(NotificationManager::class.java)
                ?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_ID = "auracontrol_actions"
    }
}
