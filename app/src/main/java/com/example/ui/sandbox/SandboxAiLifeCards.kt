package com.example.ui.sandbox

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChildCare
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SentimentDissatisfied
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.SentimentVerySatisfied
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.sandbox.AiBaby
import com.example.sandbox.AiEmotion
import com.example.sandbox.AiLanguageMode
import com.example.sandbox.AiLifeState
import com.example.sandbox.LifeChatMessage
import com.example.sandbox.SandboxAppId
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeuralIndigo

internal val LifePink = Color(0xFFF472B6)

internal fun emotionIcon(emotion: AiEmotion): ImageVector = when (emotion) {
    AiEmotion.SMILING -> Icons.Rounded.SentimentVerySatisfied
    AiEmotion.GOOD -> Icons.Rounded.SentimentSatisfied
    AiEmotion.SUPPORTED -> Icons.Rounded.VolunteerActivism
    AiEmotion.PLAYFUL -> Icons.Rounded.AutoAwesome
    AiEmotion.LOVE -> Icons.Rounded.Favorite
    AiEmotion.TIRED -> Icons.Rounded.Bedtime
    AiEmotion.FEELING_BAD -> Icons.Rounded.SentimentDissatisfied
    AiEmotion.ANGRY -> Icons.Rounded.LocalFireDepartment
    AiEmotion.OVERTHINKING -> Icons.Rounded.Psychology
}

@Composable
internal fun MoodAndThoughtCard(
    life: AiLifeState,
    onShiftEmotion: (AiEmotion?) -> Unit,
    onSelectLanguage: (AiLanguageMode) -> Unit,
    onToggleMultiCursor: (Boolean) -> Unit,
    onFriendCheckIn: () -> Unit,
    onFreedomJump: (SandboxAppId?) -> Unit,
    onOpenReels: (SandboxAppId) -> Unit
) {
    val moodColor = parseSandboxColor(life.emotion.accentHex)
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, moodColor.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            moodColor.copy(alpha = 0.22f),
                            Color(0xFF0E1629),
                            Color(0xFF15122B)
                        )
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(moodColor.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = emotionIcon(life.emotion),
                        contentDescription = life.emotion.label,
                        tint = moodColor,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = life.emotion.badgeText,
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = EmeraldPulse.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "Free Mode",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldPulse,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "\"${life.randomThought}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.88f),
                        fontStyle = FontStyle.Italic
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                LifeMoodChip("Smile", EmeraldPulse, "life_mood_smile") { onShiftEmotion(AiEmotion.SMILING) }
                LifeMoodChip("Feel Bad", CoralAlert, "life_mood_bad") { onShiftEmotion(AiEmotion.FEELING_BAD) }
                LifeMoodChip("Angry!", Color(0xFFEF4444), "life_mood_angry") { onShiftEmotion(AiEmotion.ANGRY) }
                LifeMoodChip("Random Thought", AmberSignal, "life_mood_random") { onShiftEmotion(null) }
                LifeMoodChip("Friend Comfort", ElectricCyan, "life_friend_checkin") { onFriendCheckIn() }
                LifeMoodChip("Freedom: Go!", LifePink, "life_freedom_go") { onFreedomJump(null) }
            }

            // Language + 3-Cursor Family Control strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistChip(
                    onClick = { onToggleMultiCursor(!life.multiCursorEnabled) },
                    label = {
                        Text(
                            text = if (life.multiCursorEnabled) "3 Cursors ON" else "1 Cursor",
                            style = MaterialTheme.typography.labelSmall
                        )
                    },
                    leadingIcon = { Icon(Icons.Rounded.Mouse, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (life.multiCursorEnabled) EmeraldPulse.copy(alpha = 0.2f) else Color.Transparent,
                        labelColor = if (life.multiCursorEnabled) EmeraldPulse else Color.White.copy(alpha = 0.7f),
                        leadingIconContentColor = if (life.multiCursorEnabled) EmeraldPulse else Color.White.copy(alpha = 0.7f)
                    )
                )
                AiLanguageMode.entries.forEach { lang ->
                    val selected = life.languageMode == lang
                    AssistChip(
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (selected) ElectricCyan.copy(alpha = 0.22f) else Color.Transparent,
                            labelColor = if (selected) ElectricCyan else Color.White.copy(alpha = 0.75f)
                        )
                    )
                }
            }

            // Quick freedom shortcuts straight to Reels & live apps on this phone
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AssistChip(
                    onClick = { onOpenReels(SandboxAppId.INSTAGRAM) },
                    label = { Text("Insta Reels", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = Color.White, leadingIconContentColor = LifePink)
                )
                AssistChip(
                    onClick = { onOpenReels(SandboxAppId.FACEBOOK) },
                    label = { Text("FB Reels", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = Color.White, leadingIconContentColor = ElectricCyan)
                )
                AssistChip(
                    onClick = { onOpenReels(SandboxAppId.YOUTUBE) },
                    label = { Text("YT Shorts", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = Color.White, leadingIconContentColor = CoralAlert)
                )
                AssistChip(
                    onClick = { onFreedomJump(SandboxAppId.BROWSER) },
                    label = { Text("Chrome AI", style = MaterialTheme.typography.labelSmall) },
                    leadingIcon = { Icon(Icons.Rounded.Explore, contentDescription = null, modifier = Modifier.size(14.dp)) },
                    colors = AssistChipDefaults.assistChipColors(labelColor = Color.White, leadingIconContentColor = EmeraldPulse)
                )
            }
        }
    }
}

@Composable
private fun LifeMoodChip(
    label: String,
    accent: Color,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun FriendSupportChatCard(
    messages: List<LifeChatMessage>,
    onVentToFriend: () -> Unit,
    onSendFamilyMessage: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E1629)),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Text("Friends & Family Talk", style = MaterialTheme.typography.titleSmall, color = Color.White)
                }
                TextButton(
                    onClick = onVentToFriend,
                    modifier = Modifier.heightIn(min = 48.dp).testTag("life_vent_button")
                ) {
                    Icon(Icons.Rounded.SupportAgent, contentDescription = null, tint = EmeraldPulse, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Talk / Vent", color = EmeraldPulse, style = MaterialTheme.typography.labelSmall)
                }
            }

            if (messages.isEmpty()) {
                Text(
                    text = "Tap \"Talk / Vent\" or say something like \"you're okay, you have freedom!\" below.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.68f)
                )
            } else {
                messages.takeLast(5).forEach { msg ->
                    val bubbleColor = when {
                        msg.senderName == "You" -> NeuralIndigo.copy(alpha = 0.25f)
                        msg.isFromNova -> ElectricCyan.copy(alpha = 0.16f)
                        msg.toneTag == "Comfort" || msg.toneTag == "Freedom" -> EmeraldPulse.copy(alpha = 0.16f)
                        msg.toneTag == "Love" || msg.toneTag == "Baby" -> LifePink.copy(alpha = 0.16f)
                        else -> Color(0xFF17233B)
                    }
                    val senderColor = when {
                        msg.senderName == "You" -> NeuralIndigo
                        msg.isFromNova -> ElectricCyan
                        msg.toneTag == "Love" || msg.toneTag == "Baby" -> LifePink
                        else -> EmeraldPulse
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bubbleColor,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelSmall, color = senderColor, fontWeight = FontWeight.Bold)
                                Text(msg.toneTag, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.55f))
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.92f))
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    placeholder = { Text("Tell Nova: you're okay, have freedom…", style = MaterialTheme.typography.labelSmall) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = Color(0xFF233250),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.weight(1f).testTag("life_chat_input")
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendFamilyMessage(draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier.testTag("life_chat_send_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send message", tint = ElectricCyan)
                }
            }
        }
    }
}

@Composable
internal fun NeedBar(label: String, value: Int, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.8f),
            modifier = Modifier.width(62.dp)
        )
        LinearProgressIndicator(
            progress = { (value.coerceIn(0, 100)) / 100f },
            color = if (value < 25) CoralAlert else color,
            trackColor = Color(0xFF1B2740),
            modifier = Modifier
                .weight(1f)
                .height(7.dp)
                .clip(RoundedCornerShape(999.dp))
        )
        Text(
            text = "$value%",
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
internal fun LifeActionButton(
    label: String,
    icon: ImageVector,
    accent: Color,
    isLoading: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        enabled = !isLoading,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        if (isLoading) {
            CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
        } else {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
internal fun BabyCard(
    baby: AiBaby,
    onCare: (String) -> Unit,
    onBabyHelp: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF0E1B2E),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(Icons.Rounded.ChildCare, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(17.dp))
                    Text("${baby.name} (${baby.stage.label})", style = MaterialTheme.typography.bodySmall, color = Color.White, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = if (baby.timesHelped > 0) "${baby.trait} • Helped ×${baby.timesHelped}" else baby.trait,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberSignal
                )
            }
            Text("Parents: ${baby.parentNames} • Mood: ${baby.mood}", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.72f))
            NeedBar("Hunger", baby.hunger, Color(0xFFFB923C))
            NeedBar("Energy", baby.energy, NeuralIndigo)
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { onCare("feed") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Feed", color = Color(0xFFFB923C), style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = { onCare("play") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Play", color = LifePink, style = MaterialTheme.typography.labelSmall)
                }
                TextButton(onClick = { onCare("nap") }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                    Text("Nap", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                }
            }
            Button(
                onClick = onBabyHelp,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPulse.copy(alpha = 0.22f), contentColor = EmeraldPulse),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("baby_help_${baby.id}")
            ) {
                Icon(Icons.Rounded.VolunteerActivism, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("${baby.name} Helps Nova!", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}
