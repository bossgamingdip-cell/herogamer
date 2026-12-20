package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DrawColor
import com.example.data.model.DrawEntry
import com.example.ui.theme.BrightGold
import com.example.ui.theme.DrawGreen
import com.example.ui.theme.DrawRed
import com.example.ui.theme.DrawViolet
import com.example.ui.theme.EmeraldCard
import com.example.ui.theme.ImperialGold
import com.example.ui.theme.JackpotAmber
import com.example.ui.theme.LuminousEmerald
import com.example.ui.theme.ObsidianEmerald
import com.example.ui.viewmodel.CelebrationBanner
import com.example.ui.viewmodel.CelebrationType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun DrawSphereBadge(
    digit: Int,
    color: DrawColor,
    size: Dp = 38.dp,
    highlighted: Boolean = false
) {
    val sphereColor = when (color) {
        DrawColor.GREEN -> DrawGreen
        DrawColor.RED -> DrawRed
        DrawColor.VIOLET -> DrawViolet
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        sphereColor.copy(alpha = 0.95f),
                        sphereColor.copy(alpha = 0.45f)
                    )
                )
            )
            .border(
                width = if (highlighted) 2.dp else 1.dp,
                color = if (highlighted) ImperialGold else sphereColor.copy(alpha = 0.85f),
                shape = CircleShape
            )
    ) {
        Text(
            text = digit.toString(),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = if (size >= 44.dp) 18.sp else 14.sp
            ),
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ZigZagDeltaWaveChart(
    draws: List<DrawEntry>,
    targetDigits: List<Int>,
    modifier: Modifier = Modifier
) {
    val sequence = remember(draws) { draws.take(15).reversed() }
    val infiniteTransition = rememberInfiniteTransition(label = "wavePulse")
    val pulsePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulsePhase"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val padX = 24f
        val padY = 24f
        val usableW = (w - padX * 2).coerceAtLeast(1f)
        val usableH = (h - padY * 2).coerceAtLeast(1f)

        // Draw Big/Small threshold line (digit 4.5)
        val midY = padY + usableH * 0.5f
        drawLine(
            color = ImperialGold.copy(alpha = 0.45f),
            start = Offset(padX, midY),
            end = Offset(w - padX, midY),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )

        // Subtle horizontal grid lines for 0, 9
        drawLine(
            color = LuminousEmerald.copy(alpha = 0.14f),
            start = Offset(padX, padY),
            end = Offset(w - padX, padY),
            strokeWidth = 1f
        )
        drawLine(
            color = LuminousEmerald.copy(alpha = 0.14f),
            start = Offset(padX, h - padY),
            end = Offset(w - padX, h - padY),
            strokeWidth = 1f
        )

        if (sequence.isEmpty()) return@Canvas

        val totalPoints = sequence.size + (if (targetDigits.isNotEmpty()) 1 else 0)
        val stepX = if (totalPoints > 1) usableW / (totalPoints - 1) else 0f

        val points = sequence.mapIndexed { idx, entry ->
            val x = padX + idx * stepX
            val normalizedY = 1f - (entry.digit / 9f)
            val y = padY + normalizedY * usableH
            Offset(x, y)
        }

        if (points.size >= 2) {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                for (i in 1 until points.size) {
                    lineTo(points[i].x, points[i].y)
                }
            }
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(listOf(LuminousEmerald, ImperialGold)),
                style = Stroke(width = 4.5f, cap = StrokeCap.Round)
            )
        }

        // Draw projected link to primary predicted target digit
        val primaryTarget = targetDigits.firstOrNull()
        if (primaryTarget != null && points.isNotEmpty()) {
            val targetX = padX + sequence.size * stepX
            val targetY = padY + (1f - (primaryTarget / 9f)) * usableH
            val targetOffset = Offset(targetX, targetY)
            drawLine(
                color = BrightGold.copy(alpha = 0.85f),
                start = points.last(),
                end = targetOffset,
                strokeWidth = 3.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
            // Pulsing beacon ring around predicted target point
            drawCircle(
                color = ImperialGold.copy(alpha = (1f - pulsePhase) * 0.7f),
                radius = 12f + pulsePhase * 16f,
                center = targetOffset,
                style = Stroke(width = 3f)
            )
            drawCircle(
                color = BrightGold,
                radius = 9f,
                center = targetOffset
            )
        }

        points.forEachIndexed { idx, pt ->
            val entry = sequence[idx]
            val dotColor = when (entry.colorLabel) {
                DrawColor.GREEN -> DrawGreen
                DrawColor.RED -> DrawRed
                DrawColor.VIOLET -> DrawViolet
            }
            drawCircle(
                color = ObsidianEmerald,
                radius = 8.5f,
                center = pt
            )
            drawCircle(
                color = dotColor,
                radius = 6f,
                center = pt
            )
        }
    }
}

@Composable
fun WinJackpotCelebrationOverlay(
    banner: CelebrationBanner?,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.82f, animationSpec = tween(260)),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.88f, animationSpec = tween(180))
    ) {
        if (banner == null) return@AnimatedVisibility
        val isJackpot = banner.type == CelebrationType.JACKPOT
        val burstProgress = remember(banner) { Animatable(0f) }

        LaunchedEffect(banner) {
            burstProgress.snapTo(0f)
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianEmerald.copy(alpha = 0.82f))
                .padding(24.dp)
        ) {
            // Golden-Green Particle Fireworks Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val p = burstProgress.value
                val particleCount = if (isJackpot) 28 else 18
                for (i in 0 until particleCount) {
                    val angle = (2.0 * PI * i / particleCount).toFloat()
                    val radius = (110f + (i % 3) * 65f) * p
                    val pos = Offset(
                        x = center.x + cos(angle) * radius,
                        y = center.y + sin(angle) * radius
                    )
                    val color = if (i % 2 == 0) ImperialGold else LuminousEmerald
                    drawCircle(
                        color = color.copy(alpha = (1f - p * 0.7f).coerceAtLeast(0.1f)),
                        radius = (10f - p * 5f).coerceAtLeast(3f),
                        center = pos
                    )
                }
                drawCircle(
                    color = (if (isJackpot) JackpotAmber else LuminousEmerald).copy(alpha = (1f - p) * 0.6f),
                    radius = 60f + p * 220f,
                    center = center,
                    style = Stroke(width = 6f)
                )
            }

            Surface(
                color = EmeraldCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(ImperialGold, LuminousEmerald))
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(24.dp)
                ) {
                    Surface(
                        color = if (isJackpot) JackpotAmber.copy(alpha = 0.2f) else LuminousEmerald.copy(alpha = 0.18f),
                        shape = CircleShape,
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isJackpot) Icons.Filled.EmojiEvents else Icons.Filled.Stars,
                                contentDescription = "Win Celebration",
                                tint = if (isJackpot) BrightGold else LuminousEmerald,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = if (isJackpot) "JACKPOT TARGET HIT!" else "VIP SIGNAL WIN!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = if (isJackpot) BrightGold else LuminousEmerald,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Period ${banner.issueNumber} settled on digit ${banner.digit}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.Center) {
                        DrawSphereBadge(
                            digit = banner.digit,
                            color = DrawColor.fromDigit(banner.digit),
                            size = 54.dp,
                            highlighted = true
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialGold,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dismiss_celebration_button")
                    ) {
                        Text(
                            text = "Continue Analysis",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
