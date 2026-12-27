package com.example.ui.sandbox

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.sandbox.SandboxAppId
import com.example.sandbox.SandboxStatusBadge
import com.example.sandbox.SandboxThoughtEvent
import com.example.sandbox.VirtualCursorState
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Realistic Android-style virtual smartphone bezel containing status bar, camera pill,
 * animated app switcher viewport, floating AI virtual cursor/tap ripple overlay,
 * and Back / Home / Recents navigation bar.
 */
@Composable
fun VirtualPhoneFrame(
    currentApp: SandboxAppId,
    statusBadge: SandboxStatusBadge,
    hasFullControl: Boolean,
    cursor: VirtualCursorState,
    partnerCursor: VirtualCursorState = VirtualCursorState(accentHex = "#F472B6"),
    babyCursor: VirtualCursorState = VirtualCursorState(accentHex = "#FBBF24"),
    latestThought: SandboxThoughtEvent?,
    showMiniThoughtBar: Boolean,
    onToggleMiniThoughtBar: (Boolean) -> Unit,
    onPokeAi: () -> Unit,
    onOpenFullLog: () -> Unit,
    onBack: () -> Unit,
    onHome: () -> Unit,
    onRecents: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (SandboxAppId) -> Unit
) {
    val badgeColor = parseSandboxColor(statusBadge.hexColor)
    var thoughtExpanded by remember { mutableStateOf(false) }
    val clockText = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }

    val frameBorderColor = if (hasFullControl) ElectricCyan.copy(alpha = 0.85f) else Color(0xFF2B3B59)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(36.dp),
        color = Color(0xFF0A101D),
        shadowElevation = 18.dp,
        border = BorderStroke(if (hasFullControl) 2.5.dp else 1.5.dp, frameBorderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF070B14))
        ) {
            // Android Status Bar + Camera Pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B1220))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = clockText,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold
                )
                // Camera cutout pill
                Box(
                    modifier = Modifier
                        .width(68.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color(0xFF020408)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(badgeColor.copy(alpha = 0.9f))
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SignalCellularAlt,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(12.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(12.dp)
                    )
                    Icon(
                        imageVector = Icons.Rounded.BatteryFull,
                        contentDescription = null,
                        tint = EmeraldPulse,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            // Subtle live status strip inside phone
            Surface(
                color = badgeColor.copy(alpha = 0.14f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "● ${statusBadge.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = currentApp.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }

            // Phone Viewport + Floating Virtual AI Cursor Overlay
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                AnimatedContent(
                    targetState = currentApp,
                    transitionSpec = {
                        (slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(200)))
                            .togetherWith(slideOutHorizontally(tween(220)) { -it / 4 } + fadeOut(tween(180)))
                    },
                    label = "sandbox_app_transition"
                ) { app ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        content(app)
                    }
                }

                // 3 Simultaneous Animated Cursors: Nova + Partner/Wife + Baby AI
                val widthPx = constraints.maxWidth.toFloat()
                val heightPx = constraints.maxHeight.toFloat()
                if (cursor.visible) {
                    AnimatedCursorOverlay(cursor = cursor, widthPx = widthPx, heightPx = heightPx)
                }
                if (partnerCursor.visible) {
                    AnimatedCursorOverlay(cursor = partnerCursor, widthPx = widthPx, heightPx = heightPx)
                }
                if (babyCursor.visible) {
                    AnimatedCursorOverlay(cursor = babyCursor, widthPx = widthPx, heightPx = heightPx)
                }
            }

            // Live Mini Thought Bar Overlay (always accessible above phone nav bar)
            if (showMiniThoughtBar && latestThought != null) {
                val thoughtAccent = parseSandboxColor(latestThought.badge.hexColor)
                Surface(
                    color = Color(0xF20D172B),
                    border = BorderStroke(1.dp, thoughtAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { thoughtExpanded = !thoughtExpanded }
                        .testTag("phone_mini_thought_bar")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = thoughtAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                AnimatedContent(
                                    targetState = latestThought.id,
                                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                                    label = "mini_thought_ticker"
                                ) {
                                    Text(
                                        text = if (thoughtExpanded) latestThought.action else "${latestThought.action}: ${latestThought.thought}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        maxLines = if (thoughtExpanded) 2 else 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontWeight = if (thoughtExpanded) FontWeight.SemiBold else FontWeight.Normal
                                    )
                                }
                            }
                            IconButton(
                                onClick = onPokeAi,
                                modifier = Modifier.testTag("mini_thought_poke_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TouchApp,
                                    contentDescription = "Poke or interrupt AI",
                                    tint = AmberSignal,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { thoughtExpanded = !thoughtExpanded },
                                modifier = Modifier.testTag("mini_thought_expand_button")
                            ) {
                                Icon(
                                    imageVector = if (thoughtExpanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                                    contentDescription = if (thoughtExpanded) "Collapse thought" else "Expand thought",
                                    tint = thoughtAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            IconButton(
                                onClick = { onToggleMiniThoughtBar(false) },
                                modifier = Modifier.testTag("mini_thought_hide_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hide mini thought bar",
                                    tint = Color.White.copy(alpha = 0.65f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (thoughtExpanded) {
                            Text(
                                text = latestThought.thought,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.padding(end = 10.dp, bottom = 4.dp)
                            )
                            Text(
                                text = "Tap to open full AI Log →",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier
                                    .clickable(onClick = onOpenFullLog)
                                    .padding(bottom = 4.dp)
                            )
                        }
                    }
                }
            } else if (!showMiniThoughtBar && latestThought != null) {
                Surface(
                    color = Color(0xFF0E1629),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleMiniThoughtBar(true) }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Show live AI thought bar",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan.copy(alpha = 0.85f)
                    )
                }
            }

            // Bottom Android Navigation Bar (Back / Home / Recents)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B1220))
                    .padding(horizontal = 24.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("phone_nav_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onHome,
                    modifier = Modifier.testTag("phone_nav_home")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Circle,
                        contentDescription = "Home",
                        tint = if (currentApp == SandboxAppId.HOME) ElectricCyan else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onRecents,
                    modifier = Modifier.testTag("phone_nav_recents")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CropSquare,
                        contentDescription = "Recent Apps",
                        tint = if (currentApp == SandboxAppId.RECENTS) ElectricCyan else Color.White.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedCursorOverlay(
    cursor: VirtualCursorState,
    widthPx: Float,
    heightPx: Float
) {
    val cursorColor = parseSandboxColor(cursor.accentHex)
    val animX by animateFloatAsState(
        targetValue = cursor.xFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.78f),
        label = "cursor_x_${cursor.accentHex}"
    )
    val animY by animateFloatAsState(
        targetValue = cursor.yFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = 0.78f),
        label = "cursor_y_${cursor.accentHex}"
    )
    val rippleProgress = remember { Animatable(0f) }
    LaunchedEffect(cursor.tapPulse) {
        if (cursor.tapPulse > 0) {
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, tween(520))
        }
    }

    val pxX = (animX * widthPx).roundToInt()
    val pxY = (animY * heightPx).roundToInt()

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = rippleProgress.value
        if (p in 0.01f..0.99f) {
            drawCircle(
                color = cursorColor.copy(alpha = (1f - p) * 0.78f),
                radius = (11f + p * 30f).dp.toPx(),
                center = androidx.compose.ui.geometry.Offset(pxX.toFloat(), pxY.toFloat()),
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }

    Column(
        modifier = Modifier.offset { IntOffset((pxX - 10).coerceAtLeast(0), (pxY - 10).coerceAtLeast(0)) },
        horizontalAlignment = Alignment.Start
    ) {
        Icon(
            imageVector = Icons.Rounded.NearMe,
            contentDescription = cursor.label.ifBlank { "AI cursor" },
            tint = cursorColor,
            modifier = Modifier.size(21.dp)
        )
        if (cursor.label.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xEB0B1020),
                border = BorderStroke(1.dp, cursorColor.copy(alpha = 0.72f))
            ) {
                Text(
                    text = cursor.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = cursorColor,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}
