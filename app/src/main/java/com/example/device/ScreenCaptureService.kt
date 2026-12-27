package com.example.device

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Display
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ScreenShareState(
    val isSharing: Boolean = false,
    val latestFrame: Bitmap? = null,
    val frameCount: Int = 0,
    val width: Int = 0,
    val height: Int = 0,
    val lastUpdatedMs: Long = 0L,
    val error: String? = null
)

/**
 * Android 14+ compliant MediaProjection foreground service that captures live screen frames
 * only after explicit user approval through the system screen capture consent dialog.
 */
class ScreenCaptureService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var bgThread: HandlerThread? = null
    private var bgHandler: Handler? = null
    private var lastFrameCaptureMs: Long = 0L

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            stopProjectionAndSelf()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        bgThread = HandlerThread("AuraScreenCapture").apply { start() }
        bgHandler = Handler(bgThread!!.looper)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopProjectionAndSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val notification = buildNotification()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
                val resultData: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    @Suppress("DEPRECATION")
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                if (resultData == null) {
                    _state.update { it.copy(isSharing = false, error = "Screen share permission data missing.") }
                    stopSelf()
                    return START_NOT_STICKY
                }

                startProjection(resultCode, resultData)
            }
        }
        return START_NOT_STICKY
    }

    private fun startProjection(resultCode: Int, data: Intent) {
        runCatching {
            val mpm = getSystemService(MediaProjectionManager::class.java)
                ?: throw IllegalStateException("MediaProjectionManager unavailable.")
            val proj = mpm.getMediaProjection(resultCode, data)
                ?: throw IllegalStateException("Could not acquire MediaProjection.")

            proj.registerCallback(projectionCallback, bgHandler)
            mediaProjection = proj

            val (captureW, captureH, densityDpi) = resolveCaptureMetrics()
            val reader = ImageReader.newInstance(captureW, captureH, PixelFormat.RGBA_8888, 2)
            imageReader = reader

            reader.setOnImageAvailableListener({ r ->
                val img = runCatching { r.acquireLatestImage() }.getOrNull() ?: return@setOnImageAvailableListener
                val now = System.currentTimeMillis()
                // Throttle automatic updates to ~1 frame/sec to keep memory & CPU super light
                if (forceNextFrame || now - lastFrameCaptureMs >= 1100L) {
                    forceNextFrame = false
                    lastFrameCaptureMs = now
                    val bmp = imageToScaledBitmap(img, maxDim = 720)
                    if (bmp != null) {
                        _state.update {
                            it.copy(
                                isSharing = true,
                                latestFrame = bmp,
                                frameCount = it.frameCount + 1,
                                width = bmp.width,
                                height = bmp.height,
                                lastUpdatedMs = now,
                                error = null
                            )
                        }
                    }
                }
                img.close()
            }, bgHandler)

            virtualDisplay = proj.createVirtualDisplay(
                "AuraControlScreenShare",
                captureW,
                captureH,
                densityDpi,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                reader.surface,
                null,
                bgHandler
            )

            _state.update {
                it.copy(isSharing = true, error = null, width = captureW, height = captureH)
            }
        }.onFailure { err ->
            _state.update {
                it.copy(
                    isSharing = false,
                    error = "Screen share failed: ${err.localizedMessage ?: "Permission error"}"
                )
            }
            stopProjectionAndSelf()
        }
    }

    private fun resolveCaptureMetrics(): Triple<Int, Int, Int> {
        val dm = getSystemService(DisplayManager::class.java)
        val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        if (display != null) {
            display.getRealMetrics(metrics)
        } else {
            val wm = getSystemService(WindowManager::class.java)
            @Suppress("DEPRECATION")
            wm?.defaultDisplay?.getRealMetrics(metrics)
        }
        val rawW = metrics.widthPixels.coerceAtLeast(360)
        val rawH = metrics.heightPixels.coerceAtLeast(640)
        val scale = if (maxOf(rawW, rawH) > 960) 960f / maxOf(rawW, rawH) else 1f
        val w = (rawW * scale).toInt().coerceAtLeast(180)
        val h = (rawH * scale).toInt().coerceAtLeast(320)
        val dpi = metrics.densityDpi.coerceAtLeast(160)
        return Triple(w, h, dpi)
    }

    private fun imageToScaledBitmap(image: Image, maxDim: Int): Bitmap? {
        return runCatching {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width
            val paddedBitmap = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height,
                Bitmap.Config.ARGB_8888
            )
            paddedBitmap.copyPixelsFromBuffer(buffer)
            val cropped = Bitmap.createBitmap(paddedBitmap, 0, 0, image.width, image.height)
            if (cropped !== paddedBitmap) paddedBitmap.recycle()

            val scale = if (maxOf(cropped.width, cropped.height) > maxDim) {
                maxDim.toFloat() / maxOf(cropped.width, cropped.height)
            } else 1f
            if (scale < 1f) {
                val scaled = Bitmap.createScaledBitmap(
                    cropped,
                    (cropped.width * scale).toInt().coerceAtLeast(1),
                    (cropped.height * scale).toInt().coerceAtLeast(1),
                    true
                )
                cropped.recycle()
                scaled
            } else {
                cropped
            }
        }.getOrNull()
    }

    private fun stopProjectionAndSelf() {
        runCatching { virtualDisplay?.release() }
        virtualDisplay = null
        runCatching { imageReader?.close() }
        imageReader = null
        runCatching {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        }
        mediaProjection = null
        _state.update { it.copy(isSharing = false) }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        runCatching { virtualDisplay?.release() }
        runCatching { imageReader?.close() }
        runCatching {
            mediaProjection?.unregisterCallback(projectionCallback)
            mediaProjection?.stop()
        }
        bgThread?.quitSafely()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ScreenCaptureService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("AuraControl Screen Share Active")
            .setContentText("Sharing screen frames with your AI workspace.")
            .setContentIntent(openAppIntent)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Screen Share Service",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Shown while AuraControl live screen sharing is active"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "auracontrol_screen_share"
        private const val NOTIFICATION_ID = 4201
        const val ACTION_START = "com.example.action.SCREEN_SHARE_START"
        const val ACTION_STOP = "com.example.action.SCREEN_SHARE_STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"

        @Volatile
        private var forceNextFrame = false

        private val _state = MutableStateFlow(ScreenShareState())
        val state: StateFlow<ScreenShareState> = _state.asStateFlow()

        fun start(context: Context, resultCode: Int, data: Intent) {
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun requestFreshFrame() {
            forceNextFrame = true
        }

        fun stop(context: Context) {
            val intent = Intent(context, ScreenCaptureService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
            _state.update { it.copy(isSharing = false) }
        }

        fun clearError() {
            _state.update { it.copy(error = null) }
        }
    }
}
