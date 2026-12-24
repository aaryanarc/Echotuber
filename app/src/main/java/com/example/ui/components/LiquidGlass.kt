package com.example.ui.components

import android.os.Build
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.OutfitFontFamily

/**
 * Full-screen luminous mesh backdrop behind translucent iOS 26 Liquid Glass panels.
 * Uses cached radial gradients with zero full-screen blur passes for locked 60/120fps scrolling.
 */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    scrollParallax: Float = 0f,
    scrollParallaxProvider: (() -> Float)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(glass.canvasBase)
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = scrollParallaxProvider?.invoke() ?: scrollParallax
                    translationY = -(p * 0.06f).coerceIn(0f, 120f)
                }
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val orb1Center = Offset(x = w * 0.20f, y = h * 0.14f)
                    val orb2Center = Offset(x = w * 0.84f, y = h * 0.36f)
                    val orb3Center = Offset(x = w * 0.36f, y = h * 0.78f)
                    val orb1Radius = w * 0.92f
                    val orb2Radius = w * 0.86f
                    val orb3Radius = w * 0.96f

                    val orb1Brush = Brush.radialGradient(
                        colors = listOf(
                            glass.orbPrimary.copy(alpha = if (glass.isDark) 0.56f else 0.62f),
                            glass.orbPrimary.copy(alpha = if (glass.isDark) 0.18f else 0.22f),
                            Color.Transparent
                        ),
                        center = orb1Center,
                        radius = orb1Radius
                    )
                    val orb2Brush = Brush.radialGradient(
                        colors = listOf(
                            glass.orbSecondary.copy(alpha = if (glass.isDark) 0.44f else 0.52f),
                            glass.orbSecondary.copy(alpha = if (glass.isDark) 0.14f else 0.18f),
                            Color.Transparent
                        ),
                        center = orb2Center,
                        radius = orb2Radius
                    )
                    val orb3Brush = Brush.radialGradient(
                        colors = listOf(
                            glass.orbTertiary.copy(alpha = if (glass.isDark) 0.48f else 0.56f),
                            glass.orbTertiary.copy(alpha = if (glass.isDark) 0.16f else 0.20f),
                            Color.Transparent
                        ),
                        center = orb3Center,
                        radius = orb3Radius
                    )
                    val vignetteBrush = Brush.verticalGradient(
                        colors = listOf(
                            glass.canvasBase.copy(alpha = if (glass.isDark) 0.12f else 0.08f),
                            glass.canvasBase.copy(alpha = if (glass.isDark) 0.36f else 0.20f),
                            glass.canvasBase.copy(alpha = if (glass.isDark) 0.58f else 0.32f)
                        )
                    )

                    onDrawBehind {
                        drawCircle(brush = orb1Brush, radius = orb1Radius, center = orb1Center)
                        drawCircle(brush = orb2Brush, radius = orb2Radius, center = orb2Center)
                        drawCircle(brush = orb3Brush, radius = orb3Radius, center = orb3Center)
                        drawRect(brush = vignetteBrush)
                    }
                }
        )

        content()
    }
}

/**
 * Core iOS 26 Liquid Glass panel with frosted layered translucency, curved top specular sheen,
 * and diagonal refractive border stroke. Optimized via drawWithCache with zero redundant blur layers.
 */
@Composable
fun LiquidGlassSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    strong: Boolean = false,
    accentTint: Color? = null,
    elevation: Dp = 6.dp,
    borderWidth: Dp = 1.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalLiquidGlass.current
    val fillTop = when {
        accentTint != null -> accentTint.copy(alpha = if (glass.isDark) 0.44f else 0.36f)
        strong -> glass.glassFillStrongTop
        else -> glass.glassFillTop
    }
    val fillBottom = when {
        accentTint != null -> accentTint.copy(alpha = if (glass.isDark) 0.20f else 0.16f)
        strong -> glass.glassFillStrongBottom
        else -> glass.glassFillBottom
    }
    val rimTopColor = if (accentTint != null) Color.White.copy(alpha = 0.62f) else glass.rimTop
    val rimBottomColor = accentTint?.copy(alpha = 0.48f) ?: glass.rimBottom
    val rimBrush = remember(rimTopColor, rimBottomColor) {
        Brush.linearGradient(
            colors = listOf(rimTopColor, Color.Transparent, rimBottomColor)
        )
    }
    val sheenAlpha = if (glass.isDark) 0.22f else 0.50f
    val gleamTopAlpha = if (glass.isDark) 0.16f else 0.34f
    val bottomTintAlpha = if (strong) 0.85f else 0.48f

    Box(
        modifier = modifier
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = glass.shadowColor,
                spotColor = glass.shadowColor
            )
            .clip(shape)
            .drawWithCache {
                val baseBrush = Brush.linearGradient(
                    colors = listOf(fillTop, fillBottom),
                    start = Offset.Zero,
                    end = Offset(size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
                )
                val bodyBrush = Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to glass.specularGleam.copy(alpha = sheenAlpha),
                        0.28f to Color.Transparent,
                        1.0f to fillBottom.copy(alpha = bottomTintAlpha)
                    )
                )
                val gleamHeight = (size.height * 0.18f).coerceAtMost(14.dp.toPx())
                val gleamInset = 10.dp.toPx()
                val gleamTop = 1.dp.toPx()
                val gleamWidth = (size.width - gleamInset * 2f).coerceAtLeast(0f)
                val gleamBrush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = gleamTopAlpha), Color.Transparent),
                    startY = gleamTop,
                    endY = gleamTop + gleamHeight
                )
                onDrawBehind {
                    drawRect(brush = baseBrush)
                    drawRect(brush = bodyBrush)
                    if (gleamWidth > 0f && gleamHeight > 0f) {
                        drawRoundRect(
                            brush = gleamBrush,
                            topLeft = Offset(gleamInset, gleamTop),
                            size = Size(gleamWidth, gleamHeight),
                            cornerRadius = CornerRadius(gleamHeight, gleamHeight)
                        )
                    }
                }
            }
            .border(BorderStroke(borderWidth, rimBrush), shape)
    ) {
        CompositionLocalProvider(LocalContentColor provides glass.textPrimary) {
            Box(content = content)
        }
    }
}

/**
 * Spring-physics tactile liquid glass capsule button used everywhere across Echotuber.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accentTint: Color? = null,
    strong: Boolean = false,
    enabled: Boolean = true,
    shape: Shape = RoundedCornerShape(50),
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    testTag: String? = null,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_btn_scale"
    )
    val glass = LocalLiquidGlass.current

    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier
    LiquidGlassSurface(
        modifier = modifier
            .then(tagMod)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.48f
            },
        shape = shape,
        strong = strong,
        accentTint = accentTint,
        elevation = if (pressed) 2.dp else 8.dp
    ) {
        Row(
            modifier = Modifier
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true, color = glass.accentSecondary),
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick
                )
                .heightIn(min = 44.dp)
                .padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

/**
 * Frosted circular 48dp touch-target icon button with liquid glass specular rim.
 */
@Composable
fun LiquidGlassIconButton(
    onClick: () -> Unit,
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    visualSize: Dp = 42.dp,
    iconSize: Dp = 20.dp,
    tint: Color? = null,
    accentTint: Color? = null,
    strong: Boolean = false,
    testTag: String? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "glass_icon_scale"
    )
    val glass = LocalLiquidGlass.current
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier

    Box(
        modifier = modifier
            .then(tagMod)
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = glass.accentSecondary),
                role = Role.Button,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier
                .size(visualSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                },
            shape = CircleShape,
            strong = strong,
            accentTint = accentTint,
            elevation = if (pressed) 2.dp else 6.dp
        ) {
            Box(
                modifier = Modifier.size(visualSize),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = contentDescription,
                    tint = tint ?: glass.textPrimary,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Glossy category / filter capsule chip with spring-animated selection glow.
 */
@Composable
fun LiquidGlassChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    testTag: String? = null
) {
    val glass = LocalLiquidGlass.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "chip_scale"
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else glass.textPrimary,
        label = "chip_text_color"
    )
    val accentTint = if (selected) glass.accentSecondary else null
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier

    Box(
        modifier = modifier
            .then(tagMod)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(RoundedCornerShape(50))
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = glass.accentSecondary),
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassSurface(
            modifier = Modifier.height(38.dp),
            shape = RoundedCornerShape(50),
            strong = selected,
            accentTint = accentTint,
            elevation = if (selected) 8.dp else 4.dp
        ) {
            Row(
                modifier = Modifier
                    .height(38.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = textColor
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.sp
                    ),
                    color = textColor,
                    maxLines = 1
                )
            }
        }
    }
}

/**
 * iOS 26 Liquid Glass capsule toggle switch with spring-bouncing translucent thumb.
 */
@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null
) {
    val glass = LocalLiquidGlass.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 24.dp else 2.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "switch_thumb"
    )
    val trackColor by animateColorAsState(
        targetValue = if (checked) glass.accentSecondary.copy(alpha = 0.85f) else glass.hairline,
        label = "switch_track"
    )
    val tagMod = if (testTag != null) Modifier.testTag(testTag) else Modifier

    Box(
        modifier = modifier
            .then(tagMod)
            .minimumInteractiveComponentSize()
            .width(56.dp)
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .clickable(
                role = Role.Switch,
                onClick = { onCheckedChange(!checked) }
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .border(1.dp, glass.rimTop.copy(alpha = 0.55f), RoundedCornerShape(50))
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .align(Alignment.CenterStart)
                    .size(26.dp)
                    .shadow(4.dp, CircleShape, ambientColor = glass.shadowColor)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.White, Color(0xFFE6F0FA))
                        )
                    )
                    .border(0.75.dp, Color.White, CircleShape)
            )
        }
    }
}

/**
 * Echotuber brand emblem displayed in the top-left corner of the Home header.
 */
@Composable
fun EchotuberLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val glass = LocalLiquidGlass.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 32.dp else 36.dp)
                .shadow(6.dp, RoundedCornerShape(11.dp), spotColor = glass.accentSecondary.copy(alpha = 0.5f))
                .clip(RoundedCornerShape(11.dp))
                .border(1.dp, glass.rimTop, RoundedCornerShape(11.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.echotuber_icon_fg_1798090876470),
                contentDescription = "Echotuber logo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (!compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Echo",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.5).sp,
                    color = glass.textPrimary
                )
                Text(
                    text = "tuber",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    letterSpacing = (-0.5).sp,
                    color = glass.accentPrimary
                )
            }
        }
    }
}

@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    val glass = LocalLiquidGlass.current
    Spacer(
        modifier = modifier
            .height(0.75.dp)
            .background(glass.hairline)
    )
}
