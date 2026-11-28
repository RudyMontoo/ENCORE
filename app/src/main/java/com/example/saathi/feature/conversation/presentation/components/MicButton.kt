package com.example.saathi.feature.conversation.presentation.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.saathi.R
import com.example.saathi.core.designsystem.theme.SaathiTheme
import com.example.saathi.feature.conversation.presentation.VoiceStatus

// The one big control the elder needs: start, talk, stop listening, or interrupt Saathi.
@Composable
fun MicButton(
    status: VoiceStatus,
    hasStarted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    // Red is reserved for emergencies, so listening uses a calm colour.
    val (container, content) = when (status) {
        VoiceStatus.IDLE -> colors.primary to colors.onPrimary
        VoiceStatus.LISTENING -> colors.tertiary to colors.onTertiary
        VoiceStatus.SPEAKING -> colors.secondary to colors.onSecondary
        VoiceStatus.THINKING -> colors.surfaceVariant to colors.onSurfaceVariant
    }
    val description = stringResource(
        when {
            !hasStarted -> R.string.mic_cd_start
            status == VoiceStatus.LISTENING -> R.string.mic_cd_stop_listening
            status == VoiceStatus.SPEAKING -> R.string.mic_cd_stop_speaking
            status == VoiceStatus.THINKING -> R.string.mic_cd_thinking
            else -> R.string.mic_cd_listen
        }
    )
    Box(modifier = modifier.size(220.dp), contentAlignment = Alignment.Center) {
        if (status == VoiceStatus.LISTENING) PulseRing(color = container.copy(alpha = 0.25f))
        Surface(
            onClick = onClick,
            enabled = status != VoiceStatus.THINKING,
            shape = CircleShape,
            color = container,
            contentColor = content,
            shadowElevation = 6.dp,
            modifier = Modifier
                .size(168.dp)
                .semantics { contentDescription = description }
        ) {
            Box(contentAlignment = Alignment.Center) {
                when (status) {
                    VoiceStatus.THINKING -> CircularProgressIndicator(color = content, strokeWidth = 6.dp, modifier = Modifier.size(72.dp))
                    VoiceStatus.SPEAKING -> StopGlyph(color = content, modifier = Modifier.size(60.dp))
                    else -> MicGlyph(color = content, modifier = Modifier.size(84.dp))
                }
            }
        }
    }
}

// Scale is read inside graphicsLayer so the pulse never recomposes the screen.
@Composable
private fun PulseRing(color: Color) {
    val transition = rememberInfiniteTransition(label = "pulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulseScale"
    )
    Box(
        modifier = Modifier
            .size(168.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(color, CircleShape)
    )
}

// Drawn by hand so the feature needs no icon library.
@Composable
private fun MicGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.08f
        drawRoundRect(color, Offset(w * 0.35f, h * 0.08f), Size(w * 0.3f, h * 0.5f), CornerRadius(w * 0.15f))
        drawArc(
            color = color,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.28f),
            size = Size(w * 0.56f, h * 0.44f),
            style = Stroke(stroke, cap = StrokeCap.Round)
        )
        drawLine(color, Offset(w * 0.5f, h * 0.72f), Offset(w * 0.5f, h * 0.88f), stroke, StrokeCap.Round)
        drawLine(color, Offset(w * 0.34f, h * 0.9f), Offset(w * 0.66f, h * 0.9f), stroke, StrokeCap.Round)
    }
}

@Composable
private fun StopGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        drawRoundRect(color, cornerRadius = CornerRadius(size.width * 0.18f))
    }
}

@Preview(showBackground = true)
@Composable
private fun MicButtonStartPreview() {
    SaathiTheme(dynamicColor = false) { MicButton(VoiceStatus.IDLE, hasStarted = false, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun MicButtonListeningPreview() {
    SaathiTheme(dynamicColor = false) { MicButton(VoiceStatus.LISTENING, hasStarted = true, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun MicButtonThinkingPreview() {
    SaathiTheme(dynamicColor = false) { MicButton(VoiceStatus.THINKING, hasStarted = true, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun MicButtonSpeakingPreview() {
    SaathiTheme(dynamicColor = false) { MicButton(VoiceStatus.SPEAKING, hasStarted = true, onClick = {}) }
}

@Preview(showBackground = true, widthDp = 900)
@Composable
private fun MicButtonAllStatesPreview() {
    SaathiTheme(dynamicColor = false) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            VoiceStatus.entries.forEach { MicButton(it, hasStarted = true, onClick = {}) }
        }
    }
}
