package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.OutfitFontFamily

/**
 * Aesthetic corner-accented Liquid Glass preview screen for the upcoming AI Agent feature.
 * Uses lightweight opacity/scale transforms only (60fps, zero heavy blurs).
 */
@Composable
fun AiAgentScreen(
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    val pulseTransition = rememberInfiniteTransition(label = "ai_pulse")
    val orbScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_orb_scale"
    )
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.42f,
        targetValue = 0.78f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ai_glow_alpha"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("ai_agent_screen")
    ) {
        // Delicate corner orbital arcs and specular hairline brackets
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val strokeThin = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            val cornerSize = 180.dp.toPx()

            // Top-left corner orbital arc
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        glass.accentSecondary.copy(alpha = 0.55f),
                        glass.accentPrimary.copy(alpha = 0.25f),
                        Color.Transparent
                    ),
                    center = Offset(0f, 0f)
                ),
                startAngle = 0f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(-cornerSize * 0.42f, -cornerSize * 0.42f),
                size = Size(cornerSize, cornerSize),
                style = strokeThin
            )

            // Bottom-right corner orbital arc
            drawArc(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        glass.accentPrimary.copy(alpha = 0.45f),
                        glass.accentSecondary.copy(alpha = 0.55f)
                    )
                ),
                startAngle = 180f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = Offset(w - cornerSize * 0.62f, h - cornerSize * 0.68f),
                size = Size(cornerSize, cornerSize),
                style = strokeThin
            )

            // Subtle corner ambient glows
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.accentSecondary.copy(alpha = 0.20f), Color.Transparent),
                    center = Offset(w * 0.12f, h * 0.10f),
                    radius = 220.dp.toPx()
                ),
                radius = 220.dp.toPx(),
                center = Offset(w * 0.12f, h * 0.10f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glass.accentPrimary.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(w * 0.88f, h * 0.78f),
                    radius = 240.dp.toPx()
                ),
                radius = 240.dp.toPx(),
                center = Offset(w * 0.88f, h * 0.78f)
            )
        }

        // Top-right corner frosted preview pill
        LiquidGlassSurface(
            shape = RoundedCornerShape(50),
            strong = false,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 18.dp, end = 18.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .graphicsLayer { alpha = glowAlpha }
                        .clip(CircleShape)
                        .background(glass.accentSecondary)
                )
                Text(
                    text = "NEXT UPDATE",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 10.sp,
                    letterSpacing = 1.2.sp,
                    color = glass.textPrimary
                )
            }
        }

        // Top-left corner minimal label
        Text(
            text = "ECHOTUBER STUDIO",
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 10.sp,
            letterSpacing = 1.5.sp,
            color = glass.textMuted.copy(alpha = 0.75f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .statusBarsPadding()
                .padding(top = 24.dp, start = 20.dp)
        )

        // Centered centerpiece glass orb & Coming Soon typography
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .widthIn(max = 360.dp)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(128.dp)
                    .graphicsLayer {
                        scaleX = orbScale
                        scaleY = orbScale
                    },
                contentAlignment = Alignment.Center
            ) {
                // Soft luminous halo behind glass orb
                Box(
                    modifier = Modifier
                        .size(124.dp)
                        .graphicsLayer { alpha = glowAlpha }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    glass.accentSecondary.copy(alpha = 0.42f),
                                    glass.accentPrimary.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )
                // Refractive Liquid Glass orb
                LiquidGlassSurface(
                    shape = CircleShape,
                    strong = true,
                    elevation = 16.dp,
                    modifier = Modifier.size(88.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(
                                width = 1.dp,
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.8f),
                                        glass.accentSecondary.copy(alpha = 0.35f),
                                        glass.accentPrimary.copy(alpha = 0.45f)
                                    )
                                ),
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "AI Agent",
                            tint = if (glass.isDark) Color.White else glass.accentSecondary,
                            modifier = Modifier.size(38.dp)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "AI Agent",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 36.sp,
                    letterSpacing = (-0.8).sp,
                    color = glass.textPrimary,
                    textAlign = TextAlign.Center
                )
                LiquidGlassSurface(
                    shape = RoundedCornerShape(50),
                    accentTint = glass.accentSecondary
                ) {
                    Text(
                        text = "This feature is coming soon",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                    )
                }
            }

            LiquidGlassSurface(
                shape = RoundedCornerShape(24.dp),
                elevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Crafted for a calmer experience",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = glass.textPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "An intelligent companion for effortless discovery and smoother viewing is currently in development.",
                        style = MaterialTheme.typography.bodySmall,
                        color = glass.textMuted,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Made with ❤️ by Aaryan",
                style = MaterialTheme.typography.bodySmall,
                color = glass.textMuted.copy(alpha = 0.85f),
                textAlign = TextAlign.Center
            )
        }
    }
}
