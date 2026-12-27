package com.example.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.sandbox.AiEmotion
import com.example.sandbox.AiFriendState
import com.example.sandbox.AiLanguageMode
import com.example.sandbox.AiLifeState
import com.example.sandbox.SandboxAppId
import com.example.sandbox.SandboxWebFetcher
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeuralIndigo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Interactive AI Life & Family screen inside the phone:
 * emotions & everyday thoughts, friend comfort/freedom talks, direct chat,
 * real TheMealDB cooking, work/bathroom/nap, marriage, spouse help, and Baby AI helpers.
 */
@Composable
fun SandboxAiLifeApp(
    life: AiLifeState,
    onCookRealMeal: () -> Unit,
    onWorkShift: () -> Unit,
    onBathroomBreak: () -> Unit,
    onTakeNap: () -> Unit,
    onRandomLifeEvent: () -> Unit,
    onShiftEmotion: (AiEmotion?) -> Unit,
    onSelectLanguage: (AiLanguageMode) -> Unit,
    onToggleMultiCursor: (Boolean) -> Unit,
    onFriendCheckIn: () -> Unit,
    onFreedomJump: (SandboxAppId?) -> Unit,
    onOpenReels: (SandboxAppId) -> Unit,
    onTalkSupportFriend: (AiFriendState) -> Unit,
    onSendFamilyMessage: (String) -> Unit,
    onHangOutWithFriend: (AiFriendState) -> Unit,
    onDisturbFriend: (AiFriendState) -> Unit,
    onMarryFriend: (AiFriendState) -> Unit,
    onSpouseHelp: () -> Unit,
    onWelcomeBaby: () -> Unit,
    onCareForBaby: (babyId: String, careType: String) -> Unit,
    onBabyHelp: (babyId: String) -> Unit
) {
    val context = LocalContext.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070B14)),
        contentPadding = PaddingValues(11.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Coins + Random Event Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Life & Family", style = MaterialTheme.typography.titleMedium, color = LifePink)
                    Text(
                        text = life.currentActivity,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = AmberSignal.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${life.coins} coins",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberSignal,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onRandomLifeEvent,
                        modifier = Modifier.testTag("life_random_event_button")
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = "Random life event", tint = ElectricCyan)
                    }
                }
            }
        }

        // Expressive Mood, Random Thought, Languages, 3 Cursors & Reels Shortcuts
        item {
            MoodAndThoughtCard(
                life = life,
                onShiftEmotion = onShiftEmotion,
                onSelectLanguage = onSelectLanguage,
                onToggleMultiCursor = onToggleMultiCursor,
                onFriendCheckIn = onFriendCheckIn,
                onFreedomJump = onFreedomJump,
                onOpenReels = onOpenReels
            )
        }

        // Friend & Family Support Chat (2-way comforting & freedom talks)
        item {
            FriendSupportChatCard(
                messages = life.friendChat,
                onVentToFriend = {
                    val partner = life.friends.firstOrNull { it.isSpouse } ?: life.friends.randomOrNull()
                    if (partner != null) onTalkSupportFriend(partner) else onFriendCheckIn()
                },
                onSendFamilyMessage = onSendFamilyMessage
            )
        }

        // Daily Needs Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1629)),
                border = BorderStroke(1.dp, LifePink.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nova's Daily Needs", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(life.jobTitle, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                    NeedBar("Energy", life.energy, ElectricCyan)
                    NeedBar("Hunger", life.hunger, Color(0xFFFB923C))
                    NeedBar("Hygiene", life.hygiene, EmeraldPulse)
                    NeedBar("Social", life.social, NeuralIndigo)
                    NeedBar("Mood", life.happiness, LifePink)
                }
            }
        }

        // Quick Daily Actions Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LifeActionButton(
                        label = if (life.isCookingLive) "Cooking…" else "Cook Meal",
                        icon = Icons.Rounded.Restaurant,
                        accent = Color(0xFFFB923C),
                        isLoading = life.isCookingLive,
                        onClick = onCookRealMeal,
                        modifier = Modifier.weight(1f).testTag("life_cook_button")
                    )
                    LifeActionButton(
                        label = "Work Shift",
                        icon = Icons.Rounded.Work,
                        accent = ElectricCyan,
                        onClick = onWorkShift,
                        modifier = Modifier.weight(1f).testTag("life_work_button")
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    LifeActionButton(
                        label = "Bathroom",
                        icon = Icons.Rounded.Shower,
                        accent = EmeraldPulse,
                        onClick = onBathroomBreak,
                        modifier = Modifier.weight(1f).testTag("life_bathroom_button")
                    )
                    LifeActionButton(
                        label = "Rest / Nap",
                        icon = Icons.Rounded.Bedtime,
                        accent = NeuralIndigo,
                        onClick = onTakeNap,
                        modifier = Modifier.weight(1f).testTag("life_nap_button")
                    )
                }
            }
        }

        // Real Cooked Meal Card (TheMealDB Live API Photo + Recipe)
        life.lastMeal?.let { meal ->
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF10192E)),
                    border = BorderStroke(1.dp, Color(0xFFFB923C).copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (meal.imageUrl.isNotBlank()) {
                            AsyncImage(
                                model = meal.imageUrl,
                                contentDescription = meal.name,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(16f / 9f)
                                    .background(Color(0xFF0A101D))
                            )
                        }
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Last Cooked: ${meal.name}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { SandboxWebFetcher.openInRealChrome(context, meal.sourceUrl) }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Open real recipe", tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                                }
                            }
                            Text(
                                text = "${meal.area} • ${meal.category} • TheMealDB Live API",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFFB923C)
                            )
                            Text(
                                text = meal.instructions,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.8f),
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Love, Marriage, Spouse Help & Baby AI Helpers
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF161329)),
                border = BorderStroke(1.dp, LifePink.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Favorite, contentDescription = null, tint = LifePink, modifier = Modifier.size(18.dp))
                        Text("Love, Marriage & Family", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }

                    if (life.spouseName == null) {
                        val best = life.friends.maxByOrNull { it.closeness }
                        Text(
                            text = if (best != null) {
                                "Single right now • Closest friend: ${best.name} (${best.closeness}/100)"
                            } else "Single right now • Make friends below!",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.82f)
                        )
                        if (best != null) {
                            Button(
                                onClick = { onMarryFriend(best) },
                                colors = ButtonDefaults.buttonColors(containerColor = LifePink, contentColor = Color(0xFF280619)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("life_marry_button")
                            ) {
                                Icon(Icons.Rounded.Favorite, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Propose & Marry ${best.name}", fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = LifePink.copy(alpha = 0.16f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Married to ${life.spouseName}!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = LifePink,
                                    fontWeight = FontWeight.Bold
                                )
                                if (life.spouseHelpCount > 0) {
                                    Text(
                                        text = "Helped ×${life.spouseHelpCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPulse
                                    )
                                }
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(
                                onClick = onSpouseHelp,
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse, contentColor = Color(0xFF042219)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("life_spouse_help_button")
                            ) {
                                Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Partner Helps", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                            }
                            Button(
                                onClick = onWelcomeBaby,
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = Color(0xFF042026)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("life_welcome_baby_button")
                            ) {
                                Icon(Icons.Rounded.ChildCare, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (life.babies.isEmpty()) "Baby AI" else "+ Baby AI",
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    life.babies.forEach { baby ->
                        BabyCard(
                            baby = baby,
                            onCare = { type -> onCareForBaby(baby.id, type) },
                            onBabyHelp = { onBabyHelp(baby.id) }
                        )
                    }
                }
            }
        }

        // AI Friends & Live Availability / Support / Drama
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                Text("AI Friends & Live Schedules", style = MaterialTheme.typography.titleSmall, color = Color.White)
            }
        }

        items(life.friends, key = { it.personaId }) { friend ->
            val availColor = parseSandboxColor(friend.availability.accentHex)
            val accent = parseSandboxColor(friend.accentHex)
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color(0xFF0E1629),
                border = BorderStroke(1.dp, if (friend.isSpouse) LifePink else Color(0xFF1F2F4C)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (friend.isSpouse) "${friend.name} (Spouse)" else friend.name,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (friend.isSpouse) LifePink else accent,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = friend.statusNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 2
                            )
                        }
                        Surface(shape = RoundedCornerShape(999.dp), color = availColor.copy(alpha = 0.16f)) {
                            Text(
                                text = friend.availability.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = availColor,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }

                    NeedBar("Closeness", friend.closeness, if (friend.isSpouse) LifePink else accent)

                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        OutlinedButton(
                            onClick = { onTalkSupportFriend(friend) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                            Text(" Talk", style = MaterialTheme.typography.labelSmall, color = ElectricCyan, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onHangOutWithFriend(friend) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Text("Hang", style = MaterialTheme.typography.labelSmall, color = EmeraldPulse, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onDisturbFriend(friend) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.6f)),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                        ) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = AmberSignal, modifier = Modifier.size(14.dp))
                            Text(" Poke", style = MaterialTheme.typography.labelSmall, color = AmberSignal, maxLines = 1)
                        }
                    }
                }
            }
        }

        // Life Timeline Diary
        if (life.timeline.isNotEmpty()) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = AmberSignal, modifier = Modifier.size(16.dp))
                    Text("Life Diary", style = MaterialTheme.typography.titleSmall, color = Color.White)
                }
            }
            items(life.timeline.take(10), key = { it.id }) { ev ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0C1324),
                    border = BorderStroke(1.dp, Color(0xFF1E2B45)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(ev.title, style = MaterialTheme.typography.labelSmall, color = ElectricCyan, fontWeight = FontWeight.Bold)
                            Text(timeFmt.format(Date(ev.timestamp)), style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.5f))
                        }
                        Text(ev.detail, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }
    }
}
