package com.example.ui.sandbox

import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.ElectricCyan
import kotlinx.coroutines.delay

/**
 * Native inline MP4 video player using TextureView + Android MediaPlayer.
 * Works smoothly inside Compose AnimatedContent with zero Chromium WebView crashes.
 */
@Composable
fun DirectVideoPlayer(
    videoUrl: String?,
    isLoadingUrl: Boolean,
    autoPlay: Boolean = true,
    onCompleted: () -> Unit,
    onError: () -> Unit,
    onSkipNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnCompleted by rememberUpdatedState(onCompleted)
    val latestOnError by rememberUpdatedState(onError)

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var surface by remember { mutableStateOf<Surface?>(null) }
    var isPreparing by remember(videoUrl) { mutableStateOf(!videoUrl.isNullOrBlank()) }
    var isPlaying by remember(videoUrl) { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var hasError by remember(videoUrl) { mutableStateOf(false) }
    var durationMs by remember(videoUrl) { mutableIntStateOf(0) }
    var positionMs by remember(videoUrl) { mutableIntStateOf(0) }
    var showControls by remember { mutableStateOf(true) }

    // Poll playback position while actively playing
    LaunchedEffect(player, isPlaying) {
        while (isPlaying) {
            val mp = player
            if (mp != null) {
                runCatching {
                    positionMs = mp.currentPosition
                    if (durationMs <= 0) durationMs = mp.duration.coerceAtLeast(0)
                }
            }
            delay(400L)
        }
    }

    // Prepare & stream the MP4 whenever videoUrl or surface changes
    DisposableEffect(videoUrl, surface) {
        val activeUrl = videoUrl
        val activeSurface = surface
        var mp: MediaPlayer? = null

        if (!activeUrl.isNullOrBlank() && activeSurface != null && activeSurface.isValid) {
            isPreparing = true
            hasError = false
            positionMs = 0
            durationMs = 0

            runCatching {
                mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setSurface(activeSurface)
                    setDataSource(activeUrl)
                    setOnPreparedListener { ready ->
                        isPreparing = false
                        durationMs = runCatching { ready.duration.coerceAtLeast(0) }.getOrDefault(0)
                        val vol = if (isMuted) 0f else 1f
                        ready.setVolume(vol, vol)
                        if (autoPlay) {
                            runCatching {
                                ready.start()
                                isPlaying = true
                            }
                        }
                    }
                    setOnInfoListener { _, what, _ ->
                        when (what) {
                            MediaPlayer.MEDIA_INFO_BUFFERING_START -> isPreparing = true
                            MediaPlayer.MEDIA_INFO_BUFFERING_END,
                            MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START -> isPreparing = false
                        }
                        false
                    }
                    setOnCompletionListener {
                        isPlaying = false
                        latestOnCompleted()
                    }
                    setOnErrorListener { _, _, _ ->
                        isPreparing = false
                        isPlaying = false
                        hasError = true
                        latestOnError()
                        true
                    }
                    prepareAsync()
                }
                player = mp
            }.onFailure {
                isPreparing = false
                isPlaying = false
                hasError = true
                latestOnError()
            }
        }

        onDispose {
            runCatching { mp?.stop() }
            runCatching { mp?.reset() }
            runCatching { mp?.release() }
            if (player === mp) player = null
        }
    }

    Box(
        modifier = modifier
            .background(Color(0xFF050811))
            .clickable { showControls = !showControls }
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) {
                            surface = Surface(st)
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) = Unit

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            val old = surface
                            surface = null
                            old?.release()
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            }
        )

        // Buffering / resolving overlay
        if (isLoadingUrl || (isPreparing && !hasError)) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .background(Color(0x99070B14), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CircularProgressIndicator(
                    color = ElectricCyan,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = if (isLoadingUrl) "Finding live video stream…" else "Buffering live MP4…",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        } else if (hasError || videoUrl.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC0B1220),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(12.dp)
                    .clickable(onClick = onSkipNext)
            ) {
                Text(
                    text = if (hasError) "Stream unavailable — tap Next Video" else "Tap Next Video to stream live MP4",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }

        // Live badge top-left
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color(0xCC070B14),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
        ) {
            Text(
                text = if (isPlaying) "● STREAMING LIVE" else "● DIRECT VIDEO",
                style = MaterialTheme.typography.labelSmall,
                color = if (isPlaying) Color(0xFFFF4E6B) else ElectricCyan,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }

        // Bottom controls bar
        if (showControls || !isPlaying) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xDD050811)))
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                if (durationMs > 0) {
                    Slider(
                        value = positionMs.coerceIn(0, durationMs).toFloat(),
                        onValueChange = { next ->
                            positionMs = next.toInt()
                            runCatching { player?.seekTo(next.toInt()) }
                        },
                        valueRange = 0f..durationMs.toFloat(),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFFFF4E6B),
                            activeTrackColor = Color(0xFFFF4E6B),
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                val mp = player ?: return@IconButton
                                runCatching {
                                    if (mp.isPlaying) {
                                        mp.pause()
                                        isPlaying = false
                                    } else {
                                        mp.start()
                                        isPlaying = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .background(Color(0x55000000), CircleShape)
                                .testTag("direct_video_play_pause")
                        ) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = if (isPlaying) "Pause video" else "Play video",
                                tint = Color.White
                            )
                        }
                        IconButton(
                            onClick = {
                                val nextMuted = !isMuted
                                isMuted = nextMuted
                                val vol = if (nextMuted) 0f else 1f
                                runCatching { player?.setVolume(vol, vol) }
                            },
                            modifier = Modifier.testTag("direct_video_mute")
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                contentDescription = if (isMuted) "Unmute video" else "Mute video",
                                tint = Color.White
                            )
                        }
                        if (durationMs > 0) {
                            Text(
                                text = "${formatVideoTime(positionMs)} / ${formatVideoTime(durationMs)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    IconButton(
                        onClick = onSkipNext,
                        modifier = Modifier.testTag("direct_video_next")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next random live video",
                            tint = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}

private fun formatVideoTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val min = totalSec / 60
    val sec = totalSec % 60
    return "%d:%02d".format(min, sec)
}
