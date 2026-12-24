package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.OutfitFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * YouTube-inspired smooth opening splash animation with liquid glass specular halo pulse.
 */
@Composable
fun EchotuberSplashOverlay(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalLiquidGlass.current
    var visible by remember { mutableStateOf(true) }

    val logoScale = remember { Animatable(0.55f) }
    val logoAlpha = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.65f) }
    val ringAlpha = remember { Animatable(0f) }
    val wordmarkOffsetX = remember { Animatable(32f) }
    val wordmarkAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(140L)
            ringAlpha.animateTo(0.6f, tween(240))
            launch { ringScale.animateTo(2.15f, tween(760, easing = FastOutSlowInEasing)) }
            ringAlpha.animateTo(0f, tween(680, easing = FastOutSlowInEasing))
        }
        launch {
            delay(220L)
            launch { wordmarkOffsetX.animateTo(0f, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow)) }
            wordmarkAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing))
        }
        delay(1280L)
        visible = false
        delay(320L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(300, easing = FastOutSlowInEasing)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (glass.isDark) {
                            listOf(Color(0xFF060A14), Color(0xFF0B1424), Color(0xFF060911))
                        } else {
                            listOf(Color(0xFFF6F9FF), Color(0xFFEAF1FD), Color(0xFFF4F8FF))
                        }
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            // Expanding specular glass halo ring
            Box(
                modifier = Modifier
                    .size(116.dp)
                    .graphicsLayer {
                        scaleX = ringScale.value
                        scaleY = ringScale.value
                        alpha = ringAlpha.value
                    }
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                glass.accentPrimary.copy(alpha = 0.35f),
                                glass.accentSecondary.copy(alpha = 0.25f),
                                Color.Transparent
                            )
                        )
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.7f), glass.accentSecondary.copy(alpha = 0.4f))
                        ),
                        shape = CircleShape
                    )
            )

            // Center emblem + sliding brand wordmark
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .graphicsLayer {
                            scaleX = logoScale.value
                            scaleY = logoScale.value
                            alpha = logoAlpha.value
                        }
                        .shadow(18.dp, RoundedCornerShape(22.dp), spotColor = glass.accentPrimary.copy(alpha = 0.5f))
                        .clip(RoundedCornerShape(22.dp))
                        .border(
                            width = 1.25.dp,
                            brush = Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.75f), glass.accentSecondary.copy(alpha = 0.45f))
                            ),
                            shape = RoundedCornerShape(22.dp)
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.echotuber_icon_fg_1798090876470),
                        contentDescription = "Echotuber",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.width(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.graphicsLayer {
                        translationX = wordmarkOffsetX.value
                        alpha = wordmarkAlpha.value
                    }
                ) {
                    Text(
                        text = "Echo",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        letterSpacing = (-1).sp,
                        color = glass.textPrimary
                    )
                    Text(
                        text = "tuber",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 32.sp,
                        letterSpacing = (-1).sp,
                        color = glass.accentPrimary
                    )
                }
            }
        }
    }
}
