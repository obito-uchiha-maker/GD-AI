package com.gdai.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

@Composable
fun HolographicOrb(
    isListening: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "orb")
    val pulse by infiniteTransition.animateFloat(
        initialValue = if (isListening) 0.90f else 0.96f,
        targetValue = if (isListening) 1.12f else 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isListening) 700 else 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8000, easing = LinearEasing)
        ),
        label = "rotation"
    )

    Canvas(modifier = modifier.size(160.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val baseRadius = size.minDimension / 2.6f * pulse

        // Outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF7C4DFF).copy(alpha = 0.55f),
                    Color(0xFF00E5FF).copy(alpha = 0.18f),
                    Color.Transparent
                ),
                center = center,
                radius = baseRadius * 1.45f
            ),
            radius = baseRadius * 1.45f,
            center = center
        )

        // Core sphere
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFE1F5FE),
                    Color(0xFF7C4DFF),
                    Color(0xFF1A103D)
                ),
                center = Offset(center.x - baseRadius * 0.25f, center.y - baseRadius * 0.25f),
                radius = baseRadius
            ),
            radius = baseRadius,
            center = center
        )

        // Holographic ring
        drawArc(
            color = if (isListening) Color(0xFF00E5FF) else Color(0xFFB388FF),
            startAngle = rotation,
            sweepAngle = 220f,
            useCenter = false,
            style = Stroke(width = 4f),
            topLeft = Offset(center.x - baseRadius * 1.15f, center.y - baseRadius * 1.15f),
            size = androidx.compose.ui.geometry.Size(baseRadius * 2.3f, baseRadius * 2.3f)
        )
    }
}
