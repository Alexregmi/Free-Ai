package com.example.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AddLink
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.companion.CompanionMood
import com.example.companion.CuratedVideo
import com.example.sandbox.LiveVideoItem
import com.example.sandbox.SandboxPlaylist
import com.example.sandbox.SandboxWebFetcher
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse

private val VideoAccent = Color(0xFFFF4E6B)
private val QuickVideoTopics = listOf(
    "earth from space",
    "mars rover",
    "aurora",
    "galaxy",
    "rocket launch",
    "jupiter",
    "apollo moon",
    "ocean from space"
)

@Composable
fun SandboxYouTubeApp(
    liveVideos: List<LiveVideoItem>,
    activeLiveVideo: LiveVideoItem?,
    activeMp4Url: String?,
    isFetchingVideos: Boolean,
    isResolvingMp4: Boolean,
    allVideos: List<CuratedVideo>,
    selectedVideo: CuratedVideo,
    playlists: List<SandboxPlaylist>,
    activePlaylistId: String,
    initialReelsMode: Boolean = false,
    onSearchLiveVideos: (String) -> Unit,
    onSelectLiveVideo: (LiveVideoItem) -> Unit,
    onRandomLiveVideo: () -> Unit,
    onSelectVideo: (CuratedVideo) -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateMoodPlaylist: () -> Unit,
    onCreateCustomPlaylist: (String, CompanionMood) -> Unit,
    onDeleteCustomPlaylist: (String) -> Unit,
    onAddVideoLink: (String, String, String, CompanionMood) -> Boolean,
    onRemoveVideoFromPlaylist: (String, String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showNewPlaylistDialog by remember { mutableStateOf(false) }
    var showAddLinkDialog by remember { mutableStateOf(false) }
    var showPlaylistsSection by remember { mutableStateOf(false) }
    var showShortsReels by remember(initialReelsMode) { mutableStateOf(initialReelsMode) }

    val activePlaylist = playlists.firstOrNull { it.id == activePlaylistId } ?: playlists.firstOrNull()
    val playlistVideos = remember(activePlaylist?.id, playlists, allVideos) {
        val ids = activePlaylist?.videoIds.orEmpty()
        val mapped = ids.mapNotNull { id -> allVideos.firstOrNull { it.id == id } }
        mapped.ifEmpty { allVideos }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14)),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Random Live Video Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Live Video Player",
                        style = MaterialTheme.typography.titleMedium,
                        color = VideoAccent,
                        maxLines = 1
                    )
                    Text(
                        text = "Direct MP4 streaming • NASA Video API",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPulse
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRandomLiveVideo,
                        modifier = Modifier.testTag("video_random_button")
                    ) {
                        if (isFetchingVideos) {
                            CircularProgressIndicator(
                                color = ElectricCyan,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Play random live video",
                                tint = ElectricCyan
                            )
                        }
                    }
                    IconButton(
                        onClick = { showAddLinkDialog = true },
                        modifier = Modifier.testTag("yt_add_link_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddLink,
                            contentDescription = "Add YouTube link",
                            tint = Color.White.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }

        // Videos vs YouTube Shorts / Reels Toggle
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !showShortsReels,
                    onClick = { showShortsReels = false },
                    label = { Text("Live Videos") },
                    modifier = Modifier.heightIn(min = 48.dp)
                )
                FilterChip(
                    selected = showShortsReels,
                    onClick = {
                        showShortsReels = true
                        if (activeMp4Url == null) onRandomLiveVideo()
                    },
                    label = { Text("Shorts / Reels") },
                    modifier = Modifier.heightIn(min = 48.dp).testTag("yt_shorts_tab")
                )
            }
        }

        if (showShortsReels) {
            item {
                LiveReelsFeed(
                    platformLabel = "YT Shorts",
                    accent = VideoAccent,
                    reels = liveVideos,
                    activeVideo = activeLiveVideo,
                    activeMp4Url = activeMp4Url,
                    isLoadingReel = isFetchingVideos || isResolvingMp4,
                    realAppPackage = "com.google.android.youtube",
                    realAppUrl = "https://www.youtube.com/shorts",
                    onSelectReel = onSelectLiveVideo,
                    onLoadNextRandomReel = onRandomLiveVideo
                )
            }
        } else {
            // Direct Inline MP4 Video Player (NO links needed, NO WebView crashes!)
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF10192E)),
                    border = BorderStroke(1.dp, VideoAccent.copy(alpha = 0.55f))
                ) {
                    Column {
                        DirectVideoPlayer(
                            videoUrl = activeMp4Url,
                            isLoadingUrl = isFetchingVideos || isResolvingMp4,
                            autoPlay = true,
                            onCompleted = onRandomLiveVideo,
                            onError = onRandomLiveVideo,
                            onSkipNext = onRandomLiveVideo,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(16f / 9f)
                        )
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = activeLiveVideo?.title ?: "Tap Random to stream live NASA footage",
                                style = MaterialTheme.typography.titleSmall,
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (activeLiveVideo != null) {
                                Text(
                                    text = "${activeLiveVideo.source} • ${activeLiveVideo.topic} ${activeLiveVideo.dateCreated}".trim(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPulse
                                )
                                Text(
                                    text = activeLiveVideo.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.78f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Live Video API Search Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search live videos (mars, galaxy…)", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("video_search_input")
                )
                Button(
                    onClick = { onSearchLiveVideos(searchQuery.ifBlank { "space" }) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = VideoAccent, contentColor = Color.White),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("video_search_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search live videos", modifier = Modifier.size(18.dp))
                }
            }
        }

        // Quick Topic Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                QuickVideoTopics.forEach { topic ->
                    AssistChip(
                        onClick = {
                            searchQuery = topic
                            onSearchLiveVideos(topic)
                        },
                        label = { Text(topic.replaceFirstChar { it.uppercase() }, maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Live API Video Queue
        if (liveVideos.isNotEmpty()) {
            item {
                Text(
                    text = "Live Streams Ready (${liveVideos.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(liveVideos, key = { it.id }) { item ->
                val isSelected = item.id == activeLiveVideo?.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) VideoAccent.copy(alpha = 0.16f) else Color(0xFF10192E),
                    border = BorderStroke(1.dp, if (isSelected) VideoAccent else Color(0xFF202F4C)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLiveVideo(item) }
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayCircle,
                            contentDescription = "Stream video",
                            tint = if (isSelected) VideoAccent else EmeraldPulse,
                            modifier = Modifier.size(28.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${item.topic} • Direct MP4",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.62f)
                            )
                        }
                    }
                }
            }
        }

        // Saved YouTube Playlists Toggle (kept for custom saved links)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showPlaylistsSection = !showPlaylistsSection }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (showPlaylistsSection) "Hide Saved YouTube Playlists" else "Saved YouTube Playlists (${playlists.size}) ▾",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = { showNewPlaylistDialog = true },
                    modifier = Modifier.testTag("yt_new_playlist_button")
                ) {
                    Icon(Icons.Rounded.PlaylistAdd, contentDescription = "Create playlist", tint = ElectricCyan, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (showPlaylistsSection) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    playlists.forEach { pl ->
                        FilterChip(
                            selected = pl.id == activePlaylist?.id,
                            onClick = { onSelectPlaylist(pl.id) },
                            label = { Text("${pl.title} (${pl.videoIds.size})", maxLines = 1) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VideoAccent.copy(alpha = 0.24f),
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    OutlinedButton(
                        onClick = onCreateMoodPlaylist,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("+ Mood Mix", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                }
            }

            if (activePlaylist != null && activePlaylist.isCustom && playlists.size > 1) {
                item {
                    TextButton(
                        onClick = { onDeleteCustomPlaylist(activePlaylist.id) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(14.dp))
                        Text(" Delete ${activePlaylist.title}", style = MaterialTheme.typography.labelSmall, color = CoralAlert)
                    }
                }
            }

            items(playlistVideos, key = { it.id }) { video ->
                val selected = video.id == selectedVideo.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) ElectricCyan.copy(alpha = 0.14f) else Color(0xFF0E1629),
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else Color(0xFF202F4C)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectVideo(video) }
                ) {
                    Row(
                        modifier = Modifier.padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.PlayCircle, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(video.title, style = MaterialTheme.typography.bodySmall, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${video.channel} • ${video.duration}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.6f))
                        }
                        IconButton(onClick = { SandboxWebFetcher.openInRealChrome(context, "https://www.youtube.com/watch?v=${video.youtubeId}") }) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open in Chrome", tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                        }
                        if (activePlaylist != null && activePlaylist.videoIds.size > 1) {
                            IconButton(onClick = { onRemoveVideoFromPlaylist(activePlaylist.id, video.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove from playlist", tint = Color.White.copy(alpha = 0.5f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewPlaylistDialog) {
        NewPlaylistDialog(
            onDismiss = { showNewPlaylistDialog = false },
            onCreate = { title, mood ->
                onCreateCustomPlaylist(title, mood)
                showNewPlaylistDialog = false
            }
        )
    }

    if (showAddLinkDialog) {
        AddYouTubeLinkDialog(
            playlistName = activePlaylist?.title ?: "Playlist",
            onDismiss = { showAddLinkDialog = false },
            onAdd = { url, title, channel, mood ->
                val ok = onAddVideoLink(url, title, channel, mood)
                if (ok) showAddLinkDialog = false
                ok
            }
        )
    }
}

@Composable
private fun NewPlaylistDialog(
    onDismiss: () -> Unit,
    onCreate: (String, CompanionMood) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf(CompanionMood.CURIOUS) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Playlist") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Playlist name") },
                    placeholder = { Text("e.g., Space Documentaries") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Mood tag:", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompanionMood.entries.forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m.label) })
                    }
                }
            }
        },
        confirmButton = { Button(onClick = { onCreate(title, mood) }) { Text("Create") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddYouTubeLinkDialog(
    playlistName: String,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, CompanionMood) -> Boolean
) {
    var urlOrId by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf(CompanionMood.CURIOUS) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add to $playlistName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = urlOrId,
                    onValueChange = { urlOrId = it; errorText = null },
                    label = { Text("YouTube URL or Video ID") },
                    placeholder = { Text("https://youtu.be/...") },
                    singleLine = true,
                    isError = errorText != null,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(errorText.orEmpty(), style = MaterialTheme.typography.labelSmall, color = CoralAlert)
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = channel,
                    onValueChange = { channel = it },
                    label = { Text("Channel (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompanionMood.entries.forEach { m ->
                        FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                val ok = onAdd(urlOrId, title, channel, mood)
                if (!ok) errorText = "Enter a valid YouTube URL or 11-character video ID."
            }) { Text("Add Video") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
