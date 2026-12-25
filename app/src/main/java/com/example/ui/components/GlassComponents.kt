package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BentoEmerald
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
private fun isDarkPalette(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Full-screen luminous ambient mesh-gradient & drifting orb backdrop that powers
 * the frosted crystal glassmorphism across every screen in the app.
 */
@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val isDark = isDarkPalette()
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val baseBg = MaterialTheme.colorScheme.background
    val baseSurface = MaterialTheme.colorScheme.surface

    val infiniteTransition = rememberInfiniteTransition(label = "glass_orbs")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_drift"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = if (isDark) {
                        listOf(
                            baseBg,
                            Color(
                                red = (baseBg.red * 0.7f + primary.red * 0.18f).coerceIn(0f, 1f),
                                green = (baseBg.green * 0.7f + primary.green * 0.18f).coerceIn(0f, 1f),
                                blue = (baseBg.blue * 0.7f + primary.blue * 0.22f).coerceIn(0f, 1f),
                                alpha = 1f
                            ),
                            baseSurface
                        )
                    } else {
                        listOf(
                            Color(0xFFF3F6FD),
                            baseBg,
                            Color(
                                red = (baseBg.red * 0.85f + primary.red * 0.15f).coerceIn(0f, 1f),
                                green = (baseBg.green * 0.85f + tertiary.green * 0.12f).coerceIn(0f, 1f),
                                blue = (baseBg.blue * 0.85f + secondary.blue * 0.15f).coerceIn(0f, 1f),
                                alpha = 1f
                            )
                        )
                    }
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val dx1 = sin(drift) * w * 0.06f
            val dy1 = cos(drift) * h * 0.04f
            val dx2 = cos(drift * 0.8f) * w * 0.07f
            val dy2 = sin(drift * 0.8f) * h * 0.05f

            // Top-left luminous primary orb
            val orb1 = Offset(w * 0.16f + dx1, h * 0.14f + dy1)
            val r1 = w * 0.72f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = if (isDark) 0.42f else 0.30f),
                        primary.copy(alpha = if (isDark) 0.12f else 0.08f),
                        Color.Transparent
                    ),
                    center = orb1,
                    radius = r1
                ),
                radius = r1,
                center = orb1
            )

            // Top-right crystal cyan/tertiary orb
            val orb2 = Offset(w * 0.88f - dx2, h * 0.28f + dy2)
            val r2 = w * 0.62f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        tertiary.copy(alpha = if (isDark) 0.30f else 0.28f),
                        tertiary.copy(alpha = if (isDark) 0.08f else 0.06f),
                        Color.Transparent
                    ),
                    center = orb2,
                    radius = r2
                ),
                radius = r2,
                center = orb2
            )

            // Center-left secondary sapphire/theme orb
            val orb3 = Offset(w * 0.22f + dx2 * 0.7f, h * 0.64f - dy1)
            val r3 = w * 0.68f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        secondary.copy(alpha = if (isDark) 0.32f else 0.24f),
                        secondary.copy(alpha = if (isDark) 0.06f else 0.05f),
                        Color.Transparent
                    ),
                    center = orb3,
                    radius = r3
                ),
                radius = r3,
                center = orb3
            )

            // Bottom-right soft emerald/tertiary glass reflection orb
            val orb4 = Offset(w * 0.82f + dx1 * 0.6f, h * 0.88f - dy2 * 0.6f)
            val r4 = w * 0.65f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BentoEmerald.copy(alpha = if (isDark) 0.24f else 0.20f),
                        primary.copy(alpha = if (isDark) 0.12f else 0.08f),
                        Color.Transparent
                    ),
                    center = orb4,
                    radius = r4
                ),
                radius = r4,
                center = orb4
            )

            // Diagonal prismatic satin light sheen across the glass plane
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.035f else 0.18f),
                        Color.Transparent
                    ),
                    start = Offset(0f, h * 0.22f),
                    end = Offset(w, h * 0.58f)
                )
            )
        }

        content()
    }
}

/**
 * True Frosted Crystal Glassmorphic Card with specular beveled rim highlights
 * and inner top light sheen.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    borderAlpha: Float = 0.42f,
    glassTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isDarkPalette()
    val primary = MaterialTheme.colorScheme.primary
    val tint = glassTint ?: primary

    val shape = RoundedCornerShape(cornerRadius)

    val glassSurfaceFill = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.145f),
                tint.copy(alpha = 0.085f),
                Color.White.copy(alpha = 0.045f)
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.78f),
                Color.White.copy(alpha = 0.56f),
                tint.copy(alpha = 0.08f)
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
    }

    val specularBorder = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = borderAlpha.coerceIn(0.28f, 0.58f)),
                tint.copy(alpha = 0.26f),
                Color.White.copy(alpha = 0.08f),
                Color.White.copy(alpha = 0.22f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color.White.copy(alpha = 0.62f),
                tint.copy(alpha = 0.18f),
                Color.White.copy(alpha = 0.85f)
            )
        )
    }

    val baseMod = modifier
        .shadow(
            elevation = if (isDark) 14.dp else 10.dp,
            shape = shape,
            ambientColor = tint.copy(alpha = if (isDark) 0.26f else 0.14f),
            spotColor = tint.copy(alpha = if (isDark) 0.30f else 0.18f)
        )
        .clip(shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }

    Surface(
        modifier = baseMod,
        shape = shape,
        color = if (isDark) Color(0x16FFFFFF) else Color(0x52FFFFFF),
        border = BorderStroke(1.15.dp, specularBorder)
    ) {
        Box(
            modifier = Modifier
                .background(glassSurfaceFill)
                .drawBehind {
                    // Subtle overhead specular crystal highlight bar near the top edge
                    drawLine(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = if (isDark) 0.42f else 0.92f),
                                Color.Transparent
                            )
                        ),
                        start = Offset(size.width * 0.08f, 1.5f),
                        end = Offset(size.width * 0.92f, 1.5f),
                        strokeWidth = 2.2f
                    )
                    // Soft diagonal internal light reflection
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.065f else 0.28f),
                                Color.Transparent,
                                Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(size.width * 0.65f, size.height * 0.55f)
                        )
                    )
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                content = content
            )
        }
    }
}

/**
 * Luminous Jewel-Glass Hero Card with layered specular rims and floating light orbs
 */
@Composable
fun BentoHeroCard(
    title: String,
    subtitle: String,
    badgeText: String = "NEW ENTRY",
    icon: ImageVector = Icons.Default.Add,
    animatedAsset: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val shape = RoundedCornerShape(28.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(18.dp, shape, ambientColor = primary.copy(alpha = 0.45f), spotColor = primary.copy(alpha = 0.55f))
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(
            1.3.dp,
            Brush.linearGradient(
                listOf(
                    Color.White.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.22f),
                    tertiary.copy(alpha = 0.55f)
                )
            )
        )
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.88f),
                            secondary.copy(alpha = 0.80f),
                            tertiary.copy(alpha = 0.72f)
                        )
                    )
                )
                .drawBehind {
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.72f), Color.Transparent)
                        ),
                        start = Offset(size.width * 0.08f, 2f),
                        end = Offset(size.width * 0.92f, 2f),
                        strokeWidth = 2.6f
                    )
                }
                .padding(20.dp)
        ) {
            // Two soft floating glass bubbles inside the hero tile
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = 34.dp, y = 34.dp)
                    .background(Color.White.copy(alpha = 0.16f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = (-32).dp, y = (-26).dp)
                    .background(Color.White.copy(alpha = 0.12f), CircleShape)
            )

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(1.dp, Color.White.copy(alpha = 0.50f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (animatedAsset != null) {
                            OfflineAnimatedIcon(
                                assetName = animatedAsset,
                                size = 34.dp,
                                tintOverride = Color.White
                            )
                        } else {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.48f))
                    ) {
                        Text(
                            text = badgeText.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                fontSize = 10.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp
                    ),
                    color = Color.White
                )

                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.90f)
                )
            }
        }
    }
}

/**
 * Translucent Frosted Glass Metric Stat Tile with glowing corner orb & specular bevel
 */
@Composable
fun BentoMetricTile(
    title: String,
    value: String,
    unit: String = "AFN TOTAL",
    badge: String? = null,
    badgeColor: Color = BentoEmerald,
    valueColor: Color = BentoEmerald,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = isDarkPalette()
    val shape = RoundedCornerShape(24.dp)

    val fillBrush = if (isDark) {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.14f),
                valueColor.copy(alpha = 0.085f),
                Color.White.copy(alpha = 0.04f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = 0.80f),
                Color.White.copy(alpha = 0.56f),
                valueColor.copy(alpha = 0.10f)
            )
        )
    }

    Surface(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 12.dp else 8.dp,
                shape = shape,
                ambientColor = valueColor.copy(alpha = 0.22f),
                spotColor = valueColor.copy(alpha = 0.28f)
            )
            .clip(shape)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = shape,
        color = if (isDark) Color(0x16FFFFFF) else Color(0x52FFFFFF),
        border = BorderStroke(
            1.1.dp,
            Brush.linearGradient(
                listOf(
                    if (isDark) Color.White.copy(alpha = 0.44f) else Color.White.copy(alpha = 0.96f),
                    valueColor.copy(alpha = if (isDark) 0.36f else 0.26f),
                    Color.White.copy(alpha = if (isDark) 0.10f else 0.60f)
                )
            )
        )
    ) {
        Box(modifier = Modifier.background(fillBrush)) {
            // Luminous orb shining from behind the frosted glass corner
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 24.dp, y = (-24).dp)
                    .background(valueColor.copy(alpha = if (isDark) 0.26f else 0.18f), CircleShape)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(15.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        fontSize = 10.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                Column {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Black,
                            letterSpacing = (-0.5).sp,
                            fontSize = 21.sp
                        ),
                        color = valueColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = unit.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            fontSize = 9.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (badge != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = badgeColor.copy(alpha = if (isDark) 0.20f else 0.16f),
                        border = BorderStroke(0.8.dp, badgeColor.copy(alpha = 0.44f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (icon != null) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = badgeColor,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.5.sp
                                ),
                                color = badgeColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating Frosted Crystal Top Header Pill with Animated Asset Icon & Avatar Badge
 */
@Composable
fun GlassHeader(
    title: String,
    subtitle: String? = null,
    icon: ImageVector? = null,
    animatedAsset: String? = null,
    userInitials: String = "AD",
    onBackClick: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val isDark = isDarkPalette()
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 14.dp else 10.dp,
                    shape = shape,
                    ambientColor = primary.copy(alpha = if (isDark) 0.25f else 0.14f),
                    spotColor = primary.copy(alpha = if (isDark) 0.30f else 0.18f)
                )
                .clip(shape),
            shape = shape,
            color = if (isDark) Color(0x1CFFFFFF) else Color(0x66FFFFFF),
            border = BorderStroke(
                1.15.dp,
                Brush.linearGradient(
                    if (isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.45f),
                            primary.copy(alpha = 0.30f),
                            Color.White.copy(alpha = 0.12f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.96f),
                            Color.White.copy(alpha = 0.72f),
                            primary.copy(alpha = 0.20f)
                        )
                    }
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.14f),
                                    primary.copy(alpha = 0.10f),
                                    Color.White.copy(alpha = 0.06f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.80f),
                                    Color.White.copy(alpha = 0.58f),
                                    primary.copy(alpha = 0.08f)
                                )
                            }
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (onBackClick != null) {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = primary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    if (animatedAsset != null) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            primary.copy(alpha = if (isDark) 0.28f else 0.16f),
                                            Color.White.copy(alpha = if (isDark) 0.12f else 0.65f)
                                        )
                                    )
                                )
                                .border(
                                    1.dp,
                                    Color.White.copy(alpha = if (isDark) 0.36f else 0.88f),
                                    RoundedCornerShape(14.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            OfflineAnimatedIcon(
                                assetName = animatedAsset,
                                size = 30.dp,
                                contentDescription = title
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.2).sp,
                                fontSize = 17.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = (subtitle ?: "SPIN GHAR MOBILE").uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                fontSize = 9.5.sp
                            ),
                            color = if (isDark) tertiary else primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                if (trailingContent != null) {
                    trailingContent()
                } else {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        primary.copy(alpha = if (isDark) 0.34f else 0.20f),
                                        Color.White.copy(alpha = if (isDark) 0.14f else 0.72f)
                                    )
                                )
                            )
                            .border(
                                1.2.dp,
                                Color.White.copy(alpha = if (isDark) 0.45f else 0.90f),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = userInitials,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = if (isDark) tertiary else primary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating Frosted Glass Pill Navigation Dock item model
 */
data class GlassNavItem(
    val label: String,
    val icon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit
)

/**
 * Ultra-modern floating crystal glass bottom navigation bar
 */
@Composable
fun FloatingGlassNavBar(
    items: List<GlassNavItem>,
    modifier: Modifier = Modifier
) {
    val isDark = isDarkPalette()
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val dockShape = RoundedCornerShape(30.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (isDark) 20.dp else 14.dp,
                    shape = dockShape,
                    ambientColor = primary.copy(alpha = if (isDark) 0.32f else 0.18f),
                    spotColor = primary.copy(alpha = if (isDark) 0.38f else 0.24f)
                )
                .clip(dockShape),
            shape = dockShape,
            color = if (isDark) Color(0x22FFFFFF) else Color(0x78FFFFFF),
            border = BorderStroke(
                1.2.dp,
                Brush.linearGradient(
                    if (isDark) {
                        listOf(
                            Color.White.copy(alpha = 0.50f),
                            primary.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    } else {
                        listOf(
                            Color.White.copy(alpha = 0.98f),
                            Color.White.copy(alpha = 0.78f),
                            primary.copy(alpha = 0.22f)
                        )
                    }
                )
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            if (isDark) {
                                listOf(
                                    Color.White.copy(alpha = 0.16f),
                                    primary.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = 0.06f)
                                )
                            } else {
                                listOf(
                                    Color.White.copy(alpha = 0.84f),
                                    Color.White.copy(alpha = 0.62f)
                                )
                            }
                        )
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val scale by animateFloatAsState(
                        targetValue = if (item.selected) 1.04f else 1f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        label = "nav_scale"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = if (item.selected) {
                            if (isDark) tertiary else primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                        },
                        animationSpec = tween(200),
                        label = "nav_tint"
                    )
                    val pillShape = RoundedCornerShape(22.dp)
                    val interaction = remember { MutableInteractionSource() }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .scale(scale)
                            .clip(pillShape)
                            .then(
                                if (item.selected) {
                                    Modifier
                                        .background(
                                            Brush.linearGradient(
                                                listOf(
                                                    primary.copy(alpha = if (isDark) 0.36f else 0.20f),
                                                    Color.White.copy(alpha = if (isDark) 0.16f else 0.72f)
                                                )
                                            )
                                        )
                                        .border(
                                            1.dp,
                                            Color.White.copy(alpha = if (isDark) 0.42f else 0.90f),
                                            pillShape
                                        )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(bounded = true, color = primary),
                                onClick = item.onClick
                            )
                            .padding(horizontal = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = iconTint,
                                modifier = Modifier.size(if (item.selected) 22.dp else 20.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                fontSize = if (items.size > 4) 8.5.sp else 10.sp,
                                fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
                                color = iconTint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Reusable Polished Empty State Card with Offline Animated Asset Icon
 */
@Composable
fun AnimatedEmptyState(
    message: String,
    assetName: String = "icon_empty_box",
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    GlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 22.dp, horizontal = 12.dp)
        ) {
            OfflineAnimatedIcon(
                assetName = assetName,
                size = 64.dp,
                contentDescription = message
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * Metric Stat Card for compatibility
 */
@Composable
fun MetricStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    BentoMetricTile(
        title = title,
        value = value,
        unit = "AFN",
        badge = "Active",
        badgeColor = color,
        valueColor = color,
        icon = icon,
        modifier = modifier
    )
}
