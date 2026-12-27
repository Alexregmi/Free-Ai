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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.sandbox.SandboxBrowserPage
import com.example.sandbox.SandboxCatalog
import com.example.sandbox.SandboxWebFetcher
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.OnElectricCyan

@Composable
fun SandboxBrowserApp(
    page: SandboxBrowserPage,
    chromeAiInsight: String,
    onNavigate: (String) -> Unit,
    onRandomSite: () -> Unit,
    onAskChromeAi: () -> Unit,
    onSaveToNotes: () -> Unit
) {
    val context = LocalContext.current
    var address by remember(page.queryOrUrl) { mutableStateOf(page.queryOrUrl) }
    var showFullReader by remember(page.displayUrl) { mutableStateOf(false) }

    LaunchedEffect(page.queryOrUrl) {
        address = page.queryOrUrl
    }

    fun openExternal(url: String) {
        SandboxWebFetcher.openInRealChrome(context, url)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14)),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Google Chrome AI Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(19.dp))
                    Text("Google Chrome AI", style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
                IconButton(
                    onClick = onRandomSite,
                    modifier = Modifier.testTag("chrome_random_site_button")
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = "Open random live site", tint = ElectricCyan)
                }
            }
        }

        // Address Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    placeholder = { Text("Search or type https://…", style = MaterialTheme.typography.bodySmall) },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        IconButton(onClick = { onNavigate(address) }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Fetch live page", tint = ElectricCyan, modifier = Modifier.size(17.dp))
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("browser_address_input")
                )
                Button(
                    onClick = { onNavigate(address) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF05241C)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("browser_go_button")
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Go", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (page.isLoading) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    LinearProgressIndicator(
                        modifier = Modifier.fillMaxWidth(),
                        color = ElectricCyan,
                        trackColor = Color(0xFF1A2540)
                    )
                    Text(
                        text = "Fetching live webpage text…",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                }
            }
        }

        // Quick URLs / Queries
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SandboxCatalog.quickBrowserTargets.forEach { target ->
                    AssistChip(
                        onClick = { onNavigate(target) },
                        label = { Text(target.removePrefix("https://").removePrefix("www.").take(22), maxLines = 1) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        // Live Reader Card
        item {
            val badgeColor = if (page.isLiveFetched) EmeraldPulse else AmberSignal
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1629)),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (page.isLiveFetched) "● Live Web API" else "● Chrome Reader",
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = page.displayUrl,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = page.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )

                    if (!page.fetchNote.isNullOrBlank()) {
                        Text(
                            text = page.fetchNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor.copy(alpha = 0.85f)
                        )
                    }

                    val displayedParagraphs = if (showFullReader) page.readerParagraphs else page.readerParagraphs.take(2)
                    if (displayedParagraphs.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0A1222),
                            border = BorderStroke(1.dp, Color(0xFF1F3050))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text("Extracted Page Text", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                                displayedParagraphs.forEach { p ->
                                    Text(
                                        text = p,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.82f)
                                    )
                                }
                                if (page.readerParagraphs.size > 2) {
                                    Text(
                                        text = if (showFullReader) "Show less" else "Read ${page.readerParagraphs.size - 2} more paragraphs…",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.clickable { showFullReader = !showFullReader }
                                    )
                                }
                            }
                        }
                    } else {
                        page.keyFacts.forEach { fact ->
                            Text(
                                text = "• $fact",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }
                    }

                    // Chrome AI live page insight box
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElectricCyan.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                                    Text("Chrome AI Insight", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                                }
                                TextButton(
                                    onClick = onAskChromeAi,
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("chrome_ask_ai_button")
                                ) {
                                    Text(
                                        text = "Analyze & Speak",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPulse,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = chromeAiInsight.ifBlank { "Tap 'Analyze & Speak' and Chrome AI will break down this live page and react aloud." },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { openExternal(page.externalUrl) },
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = OnElectricCyan),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Open in Chrome", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onSaveToNotes,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save summary to Notes", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        items(page.results, key = { it.url + it.title }) { res ->
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF10192E)),
                border = BorderStroke(1.dp, Color(0xFF20304E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onNavigate(res.url)
                    }
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(res.title, style = MaterialTheme.typography.bodySmall, color = ElectricCyan, fontWeight = FontWeight.SemiBold)
                    Text(res.snippet, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
