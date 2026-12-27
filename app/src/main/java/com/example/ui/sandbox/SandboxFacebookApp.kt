package com.example.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.ThumbUpOffAlt
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.sandbox.LiveFacebookPost
import com.example.sandbox.LiveVideoItem
import com.example.sandbox.SandboxWebFetcher
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse

private val FbBlue = Color(0xFF3B82F6)

/**
 * Facebook-style live community & news feed pulling fresh, never-repeated posts
 * with real cover photography from Dev.to, Wikipedia, and NASA Images APIs.
 */
@Composable
fun SandboxFacebookApp(
    posts: List<LiveFacebookPost>,
    isLoading: Boolean,
    liveVideos: List<LiveVideoItem>,
    activeLiveVideo: LiveVideoItem?,
    reelMp4Url: String?,
    isLoadingReel: Boolean,
    initialReelsMode: Boolean = false,
    onRefreshPosts: () -> Unit,
    onSelectReel: (LiveVideoItem) -> Unit,
    onNextReel: () -> Unit,
    onCreatePost: (String) -> Unit,
    onLikePost: (String) -> Unit,
    onAiCommentPost: (LiveFacebookPost) -> Unit,
    onSavePostToNotes: (LiveFacebookPost) -> Unit
) {
    val context = LocalContext.current
    var statusDraft by remember { mutableStateOf("") }
    var showReels by remember(initialReelsMode) { mutableStateOf(initialReelsMode) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14)),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Refresh + Open Real Facebook
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, tint = FbBlue, modifier = Modifier.size(21.dp))
                    Column {
                        Text("Facebook Live", style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                        Text("Fresh news & swipe Reels", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefreshPosts,
                        enabled = !isLoading,
                        modifier = Modifier.testTag("fb_refresh_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = FbBlue, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Pull fresh posts", tint = ElectricCyan)
                        }
                    }
                    IconButton(
                        onClick = {
                            SandboxWebFetcher.openInRealApp(context, "com.facebook.katana", "https://www.facebook.com/reel/")
                        },
                        modifier = Modifier.testTag("fb_open_real_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open real Facebook", tint = FbBlue)
                    }
                }
            }
        }

        // Feed / Facebook Reels tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showReels,
                    onClick = { showReels = false },
                    label = { Text("Live Feed (${posts.size})") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = showReels,
                    onClick = {
                        showReels = true
                        if (reelMp4Url == null) onNextReel()
                    },
                    leadingIcon = { Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("FB Reels") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("fb_reels_tab")
                )
            }
        }

        if (showReels) {
            item {
                LiveReelsFeed(
                    platformLabel = "FB Reels",
                    accent = FbBlue,
                    reels = liveVideos,
                    activeVideo = activeLiveVideo,
                    activeMp4Url = reelMp4Url,
                    isLoadingReel = isLoadingReel,
                    realAppPackage = "com.facebook.katana",
                    realAppUrl = "https://www.facebook.com/reel/",
                    onSelectReel = onSelectReel,
                    onLoadNextRandomReel = onNextReel
                )
            }
        } else {
            // Status composer
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = statusDraft,
                        onValueChange = { statusDraft = it },
                        placeholder = { Text("Share a live status…", style = MaterialTheme.typography.bodySmall) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            if (statusDraft.isNotBlank()) {
                                onCreatePost(statusDraft)
                                statusDraft = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FbBlue, contentColor = Color.White),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Post", fontWeight = FontWeight.SemiBold)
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
                            CircularProgressIndicator(color = FbBlue)
                        } else {
                            TextButton(onClick = onRefreshPosts) {
                                Text("Tap to load fresh live posts", color = ElectricCyan)
                            }
                        }
                    }
                }
            }

        items(posts, key = { it.id }) { post ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1629)),
                border = BorderStroke(1.dp, Color(0xFF1F2F4C))
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Author header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = FbBlue.copy(alpha = 0.22f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = post.author.firstOrNull()?.uppercase() ?: "L",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = FbBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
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
                                    text = "${post.category} • ${post.sourceLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.58f),
                                    maxLines = 1
                                )
                            }
                        }
                        IconButton(onClick = { SandboxWebFetcher.openInRealChrome(context, post.externalUrl) }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Read full post", tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = post.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )

                    if (!post.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = post.imageUrl,
                            contentDescription = post.author,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .aspectRatio(16f / 10f)
                                .background(Color(0xFF0A101D))
                        )
                    }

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
                                    imageVector = if (post.isLiked) Icons.Rounded.ThumbUp else Icons.Rounded.ThumbUpOffAlt,
                                    contentDescription = "Like post",
                                    tint = if (post.isLiked) FbBlue else Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Text("${post.likes}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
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

                    if (post.comments.isNotEmpty()) {
                        Column(
                            modifier = Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            post.comments.takeLast(2).forEach { c ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = FbBlue.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = c,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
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
}
