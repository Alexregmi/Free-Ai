package com.example.ui.sandbox

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.sandbox.LiveVideoItem
import com.example.sandbox.SandboxWebFetcher
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import kotlinx.coroutines.launch

/**
 * Shared vertical swipeable Reels / Shorts feed used inside:
 * - Instagram Reels
 * - Facebook Reels
 * - YouTube Shorts / Reels
 * Streams real live MP4 clips from NASA Video API with zero repeats per swipe.
 */
@Composable
fun LiveReelsFeed(
    platformLabel: String,
    accent: Color,
    reels: List<LiveVideoItem>,
    activeVideo: LiveVideoItem?,
    activeMp4Url: String?,
    isLoadingReel: Boolean,
    realAppPackage: String,
    realAppUrl: String,
    onSelectReel: (LiveVideoItem) -> Unit,
    onLoadNextRandomReel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val pageCount = reels.size.coerceAtLeast(1)
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { pageCount })
    var likedIds by remember { mutableStateOf(setOf<String>()) }
    var aiReactionCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(pagerState.currentPage, reels) {
        val item = reels.getOrNull(pagerState.currentPage)
        if (item != null && item.id != activeVideo?.id) {
            onSelectReel(item)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(470.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xFF04070E))
            .testTag("reels_pager_$platformLabel")
    ) {
        VerticalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val reel = reels.getOrNull(page)
            val isCurrent = page == pagerState.currentPage
            val isLiked = reel != null && reel.id in likedIds

            Box(modifier = Modifier.fillMaxSize()) {
                if (isCurrent) {
                    DirectVideoPlayer(
                        videoUrl = activeMp4Url,
                        isLoadingUrl = isLoadingReel,
                        autoPlay = true,
                        onCompleted = {
                            if (page + 1 < pageCount) {
                                scope.launch { pagerState.animateScrollToPage(page + 1) }
                            } else {
                                onLoadNextRandomReel()
                            }
                        },
                        onError = onLoadNextRandomReel,
                        onSkipNext = {
                            if (page + 1 < pageCount) {
                                scope.launch { pagerState.animateScrollToPage(page + 1) }
                            } else {
                                onLoadNextRandomReel()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0B1220)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = reel?.title ?: "Loading next Reel…",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }

                // Bottom scrim gradient for crisp metadata readability
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(148.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xCC04070E), Color(0xF004070E))
                            )
                        )
                )

                // Top platform badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = accent.copy(alpha = 0.24f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                ) {
                    Text(
                        text = "$platformLabel • Swipe ↑",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }

                // Right-side Reels vertical action rail
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(
                        onClick = {
                            if (reel != null) {
                                likedIds = if (isLiked) likedIds - reel.id else likedIds + reel.id
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0x990A101D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Like reel",
                                tint = if (isLiked) CoralAlert else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { aiReactionCount++ }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0x990A101D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "AI react to reel",
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (page + 1 < pageCount) {
                                scope.launch { pagerState.animateScrollToPage(page + 1) }
                            } else {
                                onLoadNextRandomReel()
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0x990A101D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SkipNext,
                                contentDescription = "Next reel",
                                tint = accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = { SandboxWebFetcher.openInRealApp(context, realAppPackage, realAppUrl) }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0x990A101D)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Open real $platformLabel",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Bottom caption
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 12.dp, end = 64.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = reel?.title ?: "Tap Next to load a fresh live Reel",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (reel != null) {
                        Text(
                            text = "${reel.topic} • Direct MP4 • #${page + 1}/$pageCount" +
                                if (aiReactionCount > 0) " • Reacted ×$aiReactionCount" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent
                        )
                        Row {
                            Text(
                                text = reel.description,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.82f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
