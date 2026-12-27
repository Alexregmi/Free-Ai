package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.companion.VoiceState
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldPulse
import com.example.ui.theme.NeuralIndigo
import kotlin.math.abs
import kotlin.math.sin

fun voiceStateColor(state: VoiceState): Color = when (state) {
    VoiceState.LISTENING -> EmeraldPulse
    VoiceState.THINKING -> AmberSignal
    VoiceState.SPEAKING -> ElectricCyan
    VoiceState.MUTED -> CoralAlert
    VoiceState.IDLE -> NeuralIndigo
}

@Composable
fun VoiceStateBadge(
    voiceState: VoiceState,
    modifier: Modifier = Modifier
) {
    val accent = voiceStateColor(voiceState)
    val icon = when (voiceState) {
        VoiceState.LISTENING -> Icons.Rounded.Mic
        VoiceState.THINKING -> Icons.Rounded.Psychology
        VoiceState.SPEAKING -> Icons.Rounded.VolumeUp
        VoiceState.MUTED -> Icons.Rounded.VolumeOff
        VoiceState.IDLE -> Icons.Rounded.GraphicEq
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = voiceState.label,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = voiceState.label,
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}

@Composable
fun VoiceVisualizer(
    voiceState: VoiceState,
    modifier: Modifier = Modifier,
    barCount: Int = 24
) {
    val accent = voiceStateColor(voiceState)
    val isActive = voiceState == VoiceState.LISTENING ||
        voiceState == VoiceState.SPEAKING ||
        voiceState == VoiceState.THINKING

    val infiniteTransition = rememberInfiniteTransition(label = "voice_wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (voiceState) {
                    VoiceState.SPEAKING -> 900
                    VoiceState.LISTENING -> 1100
                    VoiceState.THINKING -> 1600
                    else -> 2600
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        val gap = 6.dp.toPx()
        val totalGap = gap * (barCount - 1)
        val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(3f)
        val centerY = size.height / 2f

        for (i in 0 until barCount) {
            val normPos = i.toFloat() / (barCount - 1).coerceAtLeast(1)
            val envelope = 1f - abs(normPos - 0.5f) * 1.65f
            val wave = if (isActive) {
                val freq = if (voiceState == VoiceState.THINKING) 0.55f else 0.9f
                val amp = abs(sin(phase + i * freq))
                (0.22f + amp * 0.78f) * envelope.coerceAtLeast(0.2f)
            } else if (voiceState == VoiceState.MUTED) {
                0.08f
            } else {
                (0.14f + abs(sin(phase * 0.5f + i * 0.4f)) * 0.14f) * envelope.coerceAtLeast(0.35f)
            }

            val barHeight = (size.height * wave).coerceIn(5.dp.toPx(), size.height * 0.92f)
            val x = i * (barWidth + gap)
            drawRoundRect(
                color = accent.copy(alpha = if (isActive) 0.55f + 0.45f * wave else 0.35f),
                topLeft = Offset(x, centerY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
