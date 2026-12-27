package com.example.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tag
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
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.sandbox.SandboxCatalog
import com.example.sandbox.SandboxTweet
import com.example.sandbox.SandboxWebFetcher
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.OnElectricCyan

@Composable
fun SandboxXApp(
    tweets: List<SandboxTweet>,
    selectedTopic: String,
    isFetchingLiveNews: Boolean,
    onRefreshLiveNews: () -> Unit,
    onSelectTopic: (String) -> Unit,
    onPostTweet: (String, String) -> Unit,
    onLikeTweet: (String) -> Unit,
    onAiReply: (SandboxTweet) -> Unit,
    onSaveToNotes: (SandboxTweet) -> Unit
) {
    val context = LocalContext.current
    var draft by remember { mutableStateOf("") }
    val filtered = remember(tweets, selectedTopic) {
        if (selectedTopic == "All") tweets else tweets.filter { it.topic == selectedTopic }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14)),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
                    Icon(Icons.Rounded.Tag, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                    Text("Live Feed", style = MaterialTheme.typography.titleMedium, color = Color.White, maxLines = 1)
                }
                TextButton(
                    onClick = onRefreshLiveNews,
                    enabled = !isFetchingLiveNews,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("x_live_news_button")
                ) {
                    if (isFetchingLiveNews) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            strokeWidth = 2.dp,
                            color = EmeraldPulse
                        )
                    } else {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = if (isFetchingLiveNews) " Pulling…" else " Pull Live",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPulse,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Composer
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Write a live post…", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onPostTweet(draft, if (selectedTopic == "All") "AI Agents" else selectedTopic)
                            draft = ""
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnElectricCyan),
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Post", fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Trending Topic Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SandboxCatalog.trendingTopics.forEach { topic ->
                    FilterChip(
                        selected = selectedTopic == topic,
                        onClick = { onSelectTopic(topic) },
                        label = { Text(topic) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        items(filtered, key = { it.id }) { tweet ->
            val accent = parseSandboxColor(tweet.accentHex)
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1629)),
                border = BorderStroke(1.dp, if (tweet.isAiAuthored) ElectricCyan.copy(alpha = 0.5f) else Color(0xFF1F2F4C))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tweet.author,
                                style = MaterialTheme.typography.titleSmall,
                                color = accent
                            )
                            Text(
                                text = "${tweet.handle} • ${tweet.timeAgo}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.55f)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = accent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (tweet.isAiAuthored) "AI Post" else tweet.topic,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Text(
                        text = tweet.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )

                    if (!tweet.imageUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = tweet.imageUrl,
                            contentDescription = tweet.author,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A101D))
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { onLikeTweet(tweet.id) }) {
                                Icon(
                                    imageVector = if (tweet.isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Like post",
                                    tint = if (tweet.isLiked) CoralAlert else Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = tweet.likes.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.7f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val linkUrl = tweet.externalUrl
                            if (!linkUrl.isNullOrBlank()) {
                                IconButton(
                                    onClick = { SandboxWebFetcher.openInRealChrome(context, linkUrl) },
                                    modifier = Modifier.testTag("tweet_open_chrome_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                        contentDescription = "Open story in Chrome",
                                        tint = EmeraldPulse,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { onAiReply(tweet) }) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = "Draft AI reply",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(onClick = { onSaveToNotes(tweet) }) {
                                Icon(
                                    imageVector = Icons.Rounded.BookmarkAdd,
                                    contentDescription = "Save post to Notes",
                                    tint = Color(0xFFFBBF24),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
