package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnimatedSunIcon(modifier: Modifier = Modifier.size(64.dp)) {
    val infiniteTransition = rememberInfiniteTransition(label = "sun")
    
    // Ambient rotating angle for solar rays
    val rotationAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    // Pulsing core radius
    val sunPulseScale by infiniteTransition.animateFloat(
        initialValue = 0.9f,
        targetValue = 1.1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2500, easing = EasyInOutEasing()),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2, size.height / 2)
        val baseRadius = size.width * 0.25f
        val pulseRadius = baseRadius * sunPulseScale

        // Draw primary golden sun core
        drawCircle(
            color = Color(0xFFFFD54F),
            radius = pulseRadius,
            center = center
        )

        // Draw thin subtle glowing aura outline
        drawCircle(
            color = Color(0xFFFFB300),
            radius = pulseRadius + 3.dp.toPx(),
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        // Rotate rays
        rotate(rotationAngle, pivot = center) {
            val numRays = 8
            val startDistanceFromCenter = pulseRadius + 6.dp.toPx()
            val rayLength = 8.dp.toPx()
            val rayWidth = 3.dp.toPx()

            for (i in 0 until numRays) {
                val angleRad = (i * 2 * PI / numRays).toFloat()
                val startX = center.x + startDistanceFromCenter * cos(angleRad)
                val startY = center.y + startDistanceFromCenter * sin(angleRad)
                val endX = center.x + (startDistanceFromCenter + rayLength) * cos(angleRad)
                val endY = center.y + (startDistanceFromCenter + rayLength) * sin(angleRad)

                drawLine(
                    color = Color(0xFFFFB300),
                    start = Offset(startX, startY),
                    end = Offset(endX, endY),
                    strokeWidth = rayWidth
                )
            }
        }
    }
}

private fun EasyInOutEasing() = Easing { fraction ->
    if (fraction < 0.5f) {
        2f * fraction * fraction
    } else {
        (4f - 2f * fraction) * fraction - 1f
    }
}

@Composable
fun AnimatedCloudyIcon(modifier: Modifier = Modifier.size(64.dp)) {
    val infiniteTransition = rememberInfiniteTransition(label = "cloud")
    
    // Soft horizontal drifting motion
    val horizontalOffset by infiniteTransition.animateFloat(
        initialValue = -4.dp.value,
        targetValue = 4.dp.value,
        animationSpec = infiniteRepeatable(
            animation = tween(4000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "drift"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val driftPx = horizontalOffset.dp.toPx()

        val mainCloudPath = Path().apply {
            moveTo(width * 0.3f + driftPx, height * 0.75f)
            // Left curve
            cubicTo(
                width * 0.1f + driftPx, height * 0.75f,
                width * 0.1f + driftPx, height * 0.5f,
                width * 0.3f + driftPx, height * 0.5f
            )
            // Top puff
            cubicTo(
                width * 0.35f + driftPx, height * 0.25f,
                width * 0.65f + driftPx, height * 0.25f,
                width * 0.7f + driftPx, height * 0.5f
            )
            // Right puff
            cubicTo(
                width * 0.9f + driftPx, height * 0.5f,
                width * 0.9f + driftPx, height * 0.75f,
                width * 0.7f + driftPx, height * 0.75f
            )
            close()
        }

        val backCloudPath = Path().apply {
            moveTo(width * 0.45f - driftPx, height * 0.65f)
            cubicTo(
                width * 0.25f - driftPx, height * 0.65f,
                width * 0.25f - driftPx, height * 0.45f,
                width * 0.4f - driftPx, height * 0.45f
            )
            cubicTo(
                width * 0.45f - driftPx, height * 0.2f,
                width * 0.75f - driftPx, height * 0.2f,
                width * 0.8f - driftPx, height * 0.45f
            )
            cubicTo(
                width * 0.95f - driftPx, height * 0.45f,
                width * 0.95f - driftPx, height * 0.65f,
                width * 0.8f - driftPx, height * 0.65f
            )
            close()
        }

        // Draw background dark-cloud shadow
        drawPath(
            path = backCloudPath,
            color = Color(0xB0B0BEC5)
        )

        // Draw foreground bright-white cloud
        drawPath(
            path = mainCloudPath,
            color = Color(0xFFECEFF1)
        )
    }
}

@Composable
fun AnimatedRainyIcon(modifier: Modifier = Modifier.size(64.dp)) {
    val infiniteTransition = rememberInfiniteTransition(label = "rain")
    
    // Slanted rain drop sliding multiplier
    val rainSlide by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rain_slide"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // Foreground Cloud
        val cloudPath = Path().apply {
            moveTo(width * 0.25f, height * 0.6f)
            cubicTo(
                width * 0.1f, height * 0.6f,
                width * 0.1f, height * 0.4f,
                width * 0.25f, height * 0.4f
            )
            cubicTo(
                width * 0.3f, height * 0.2f,
                width * 0.6f, height * 0.2f,
                width * 0.65f, height * 0.4f
            )
            cubicTo(
                width * 0.85f, height * 0.4f,
                width * 0.85f, height * 0.6f,
                width * 0.65f, height * 0.6f
            )
            close()
        }

        drawPath(
            path = cloudPath,
            color = Color(0xFF90A4AE)
        )

        // Falling Raindrops
        val rainCount = 4
        val startY = height * 0.6f
        val stopYThreshold = height * 0.95f
        val dropWidth = 2.dp.toPx()

        for (i in 0 until rainCount) {
            val relativeX = width * (0.28f + i * 0.15f)
            val currentOffsetProgress = (rainSlide + (i * 0.25f)) % 1f
            val dropStartY = startY + (stopYThreshold - startY) * currentOffsetProgress
            val dropEndY = dropStartY + 8.dp.toPx()

            // Slightly slanted diagonal rainfall
            drawLine(
                color = Color(0xFF64B5F6),
                start = Offset(relativeX - 3.dp.toPx() * currentOffsetProgress, dropStartY),
                end = Offset(relativeX - 3.dp.toPx() * (currentOffsetProgress + 0.1f) - 1.dp.toPx(), dropEndY),
                strokeWidth = dropWidth
            )
        }
    }
}

@Composable
fun AnimatedSnowyIcon(modifier: Modifier = Modifier.size(64.dp)) {
    val infiniteTransition = rememberInfiniteTransition(label = "snow")
    
    val flakeRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow_rotation"
    )

    val flakeSlide by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "snow_slide"
    )

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // Saturated blue/cloud
        val cloudPath = Path().apply {
            moveTo(width * 0.25f, height * 0.55f)
            cubicTo(
                width * 0.1f, height * 0.55f,
                width * 0.1f, height * 0.35f,
                width * 0.25f, height * 0.35f
            )
            cubicTo(
                width * 0.3f, height * 0.15f,
                width * 0.6f, height * 0.15f,
                width * 0.65f, height * 0.35f
            )
            cubicTo(
                width * 0.85f, height * 0.35f,
                width * 0.85f, height * 0.55f,
                width * 0.65f, height * 0.55f
            )
            close()
        }

        drawPath(
            path = cloudPath,
            color = Color(0xFFCFD8DC)
        )

        // Snow dots drifting
        val snowflakesPoints = listOf(
            Offset(width * 0.3f, height * 0.6f),
            Offset(width * 0.45f, height * 0.65f),
            Offset(width * 0.62f, height * 0.62f)
        )

        snowflakesPoints.forEachIndexed { i, baseOffset ->
            val progress = (flakeSlide + (i * 0.33f)) % 1f
            val currentY = baseOffset.y + (height * 0.9f - baseOffset.y) * progress
            val wiggleX = 4.dp.toPx() * sin(progress * 2 * PI + (i * PI / 2)).toFloat()
            val currentX = baseOffset.x + wiggleX

            rotate(flakeRotation + i * 45f, pivot = Offset(currentX, currentY)) {
                // Draw elegant asterisk-style snowflake snowflake crosses
                val r = 4.dp.toPx()
                drawLine(
                    color = Color.White,
                    start = Offset(currentX - r, currentY),
                    end = Offset(currentX + r, currentY),
                    strokeWidth = 1.5.dp.toPx()
                )
                drawLine(
                    color = Color.White,
                    start = Offset(currentX, currentY - r),
                    end = Offset(currentX, currentY + r),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }
    }
}
