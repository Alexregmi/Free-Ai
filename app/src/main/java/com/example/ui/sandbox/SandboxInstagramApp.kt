package com.example.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.sandbox.LiveInstaPost
import com.example.sandbox.LiveVideoItem
import com.example.sandbox.SandboxWebFetcher
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse

private val InstaPink = Color(0xFFE1306C)
private val InstaGradient = Brush.linearGradient(
    listOf(Color(0xFFFEDA75), Color(0xFFFA7E1E), Color(0xFFD62976), Color(0xFF962FBF))
)

/**
 * Instagram-style live photo & Reels app showing REAL photography from Unsplash/Picsum,
 * NASA Images API, and Wikimedia Commons — plus inline live MP4 Reels!
 */
@Composable
fun SandboxInstagramApp(
    posts: List<LiveInstaPost>,
    isLoading: Boolean,
    liveVideos: List<LiveVideoItem>,
    activeLiveVideo: LiveVideoItem?,
    reelMp4Url: String?,
    isLoadingReel: Boolean,
    initialReelsMode: Boolean = false,
    onRefreshPosts: () -> Unit,
    onSelectReel: (LiveVideoItem) -> Unit,
    onNextReel: () -> Unit,
    onLikePost: (String) -> Unit,
    onAiCommentPost: (LiveInstaPost) -> Unit,
    onSavePostToNotes: (LiveInstaPost) -> Unit
) {
    val context = LocalContext.current
    var showReels by remember(initialReelsMode) { mutableStateOf(initialReelsMode) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14)),
        contentPadding = PaddingValues(vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Open Real Instagram + Refresh
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = InstaPink, modifier = Modifier.size(20.dp))
                    Column {
                        Text("Instagram Live", style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                        Text("Real photos & swipe Reels", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefreshPosts,
                        enabled = !isLoading,
                        modifier = Modifier.testTag("insta_refresh_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = InstaPink, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Pull fresh photos", tint = ElectricCyan)
                        }
                    }
                    IconButton(
                        onClick = {
                            SandboxWebFetcher.openInRealApp(context, "com.instagram.android", "https://www.instagram.com/reels/")
                        },
                        modifier = Modifier.testTag("insta_open_real_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open real Instagram", tint = InstaPink)
                    }
                }
            }
        }

        // Photos / Reels toggle chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showReels,
                    onClick = { showReels = false },
                    label = { Text("Live Photos (${posts.size})") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = showReels,
                    onClick = {
                        showReels = true
                        if (reelMp4Url == null) onNextReel()
                    },
                    leadingIcon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("Insta Reels") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("insta_reels_tab")
                )
            }
        }

        if (showReels) {
            item {
                LiveReelsFeed(
                    platformLabel = "Insta Reels",
                    accent = InstaPink,
                    reels = liveVideos,
                    activeVideo = activeLiveVideo,
                    activeMp4Url = reelMp4Url,
                    isLoadingReel = isLoadingReel,
                    realAppPackage = "com.instagram.android",
                    realAppUrl = "https://www.instagram.com/reels/",
                    onSelectReel = onSelectReel,
                    onLoadNextRandomReel = onNextReel,
                    modifier = Modifier.padding(horizontal = 10.dp)
                )
            }
        } else {
            // Stories Strip (Real photo avatars!)
            if (posts.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        posts.take(7).forEach { story ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .width(62.dp)
                                    .clickable {
                                        SandboxWebFetcher.openInRealChrome(context, story.externalUrl)
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .border(2.5.dp, InstaGradient, CircleShape)
                                        .padding(3.dp)
                                ) {
                                    AsyncImage(
                                        model = story.imageUrl,
                                        contentDescription = story.author,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape)
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = story.author.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            if (posts.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = InstaPink)
                        } else {
                            TextButton(onClick = onRefreshPosts) {
                                Text("Tap to load real live photos", color = ElectricCyan)
                            }
                        }
                    }
                }
            }

            items(posts, key = { it.id }) { post ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1629)),
                    border = BorderStroke(1.dp, Color(0xFF1F2F4C)),
                    modifier = Modifier.padding(horizontal = 10.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Author row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                AsyncImage(
                                    model = post.imageUrl,
                                    contentDescription = post.author,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, InstaGradient, CircleShape)
                                )
                                Column {
                                    Text(
                                        text = post.author,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${post.handle} • ${post.sourceLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.55f),
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(
                                onClick = { SandboxWebFetcher.openInRealChrome(context, post.externalUrl) }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = "Open source page",
                                    tint = EmeraldPulse,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // Real live photo
                        AsyncImage(
                            model = post.imageUrl,
                            contentDescription = post.caption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .background(Color(0xFF0A101D))
                        )

                        // Action bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onLikePost(post.id) }) {
                                    Icon(
                                        imageVector = if (post.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                        contentDescription = "Like photo",
                                        tint = if (post.isLiked) CoralAlert else Color.White
                                    )
                                }
                                Text("${post.likes}", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { onAiCommentPost(post) }) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = "AI Comment", tint = ElectricCyan, modifier = Modifier.size(19.dp))
                                }
                                IconButton(onClick = { onSavePostToNotes(post) }) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save to Notes", tint = Color(0xFFFBBF24), modifier = Modifier.size(19.dp))
                                }
                            }
                        }

                        // Caption & AI comments
                        Column(
                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = post.caption,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            post.comments.takeLast(2).forEach { c ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ElectricCyan.copy(alpha = 0.1f)
                                ) {
                                    Text(
                                        text = c,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
