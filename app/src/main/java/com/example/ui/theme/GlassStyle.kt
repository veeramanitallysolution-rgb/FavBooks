package com.example.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun isAppDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() <= 0.5f

@Composable
fun GlassmorphicBackdrop(
    isDark: Boolean = isAppDarkTheme(),
    modifier: Modifier = Modifier
) {
    val baseGradient = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFF0A091B),
                Color(0xFF12102D),
                Color(0xFF0B0A1D)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xFFECE6FF),
                Color(0xFFF5F3FE),
                Color(0xFFEAF3FF)
            )
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseGradient)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right violet aura
            val topRightCenter = Offset(w * 0.88f, h * 0.10f)
            val topRightRadius = maxOf(w, h) * 0.46f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0xFF6C63FF).copy(alpha = 0.36f),
                            Color(0xFF4F46E5).copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color(0xFF9C92FF).copy(alpha = 0.30f),
                            Color(0xFFC4BCFF).copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    },
                    center = topRightCenter,
                    radius = topRightRadius
                ),
                radius = topRightRadius,
                center = topRightCenter
            )

            // Mid-left cool cyan-sky aura
            val midLeftCenter = Offset(w * 0.10f, h * 0.44f)
            val midLeftRadius = maxOf(w, h) * 0.44f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0xFF22B8CF).copy(alpha = 0.22f),
                            Color(0xFF3B82F6).copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color(0xFF7DD3FC).copy(alpha = 0.28f),
                            Color(0xFFBAE6FD).copy(alpha = 0.12f),
                            Color.Transparent
                        )
                    },
                    center = midLeftCenter,
                    radius = midLeftRadius
                ),
                radius = midLeftRadius,
                center = midLeftCenter
            )

            // Bottom-right orchid-lavender aura
            val bottomRightCenter = Offset(w * 0.82f, h * 0.78f)
            val bottomRightRadius = maxOf(w, h) * 0.42f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0xFFA855F7).copy(alpha = 0.24f),
                            Color(0xFF6366F1).copy(alpha = 0.08f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color(0xFFE8B4FF).copy(alpha = 0.26f),
                            Color(0xFFF5D0FE).copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    },
                    center = bottomRightCenter,
                    radius = bottomRightRadius
                ),
                radius = bottomRightRadius,
                center = bottomRightCenter
            )
        }
    }
}

fun glassCardBrush(
    isDark: Boolean,
    highlighted: Boolean = false
): Brush = if (isDark) {
    if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF312B66).copy(alpha = 0.70f),
                Color(0xFF1F1C47).copy(alpha = 0.56f),
                Color(0xFF29245B).copy(alpha = 0.66f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF272452).copy(alpha = 0.64f),
                Color(0xFF181636).copy(alpha = 0.52f),
                Color(0xFF211E46).copy(alpha = 0.62f)
            )
        )
    }
} else {
    if (highlighted) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.82f),
                Color(0xFFEAE3FF).copy(alpha = 0.62f),
                Color.White.copy(alpha = 0.72f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.76f),
                Color(0xFFF3EFFD).copy(alpha = 0.54f),
                Color.White.copy(alpha = 0.68f)
            )
        )
    }
}

fun glassBorderBrush(
    isDark: Boolean,
    accent: Color? = null
): Brush = if (isDark) {
    Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.28f),
            (accent ?: Color(0xFF8E88FF)).copy(alpha = 0.24f),
            Color.White.copy(alpha = 0.08f)
        )
    )
} else {
    Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.96f),
            (accent ?: Color(0xFFD2C9FA)).copy(alpha = 0.52f),
            Color.White.copy(alpha = 0.72f)
        )
    )
}

fun glassPillSurfaceColor(
    isDark: Boolean,
    selected: Boolean = false
): Color = when {
    isDark && selected -> Color(0xFF393275).copy(alpha = 0.78f)
    isDark -> Color(0xFF211E45).copy(alpha = 0.64f)
    selected -> Color(0xFFE5DEFF).copy(alpha = 0.82f)
    else -> Color.White.copy(alpha = 0.66f)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    highlighted: Boolean = false,
    accentBorderColor: Color? = null,
    elevation: Dp = 0.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isAppDarkTheme()
    Card(
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        border = BorderStroke(1.dp, glassBorderBrush(isDark = isDark, accent = accentBorderColor)),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.background(glassCardBrush(isDark = isDark, highlighted = highlighted)),
            content = content
        )
    }
}

@Composable
fun GlassIconMedallion(
    icon: ImageVector,
    lightBg: Color,
    lightFg: Color,
    darkGlowColor: Color,
    size: Dp = 36.dp,
    iconSize: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    val isDark = isAppDarkTheme()
    val containerBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                darkGlowColor.copy(alpha = 0.34f),
                darkGlowColor.copy(alpha = 0.14f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.92f),
                lightBg.copy(alpha = 0.88f)
            )
        )
    }
    val rimBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.42f),
                darkGlowColor.copy(alpha = 0.45f),
                Color.White.copy(alpha = 0.10f)
            )
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                lightFg.copy(alpha = 0.28f)
            )
        )
    }
    val iconTint = if (isDark) darkGlowColor else lightFg

    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, rimBrush),
        shadowElevation = 0.dp,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
    ) {
        Box(
            modifier = Modifier
                .background(containerBrush)
                .fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

data class GlassChipPalette(
    val fillBrush: Brush,
    val borderBrush: Brush,
    val contentColor: Color
)

@Composable
fun glassActionChipPalette(
    lightBg: Color,
    lightFg: Color,
    darkGlowColor: Color
): GlassChipPalette {
    val isDark = isAppDarkTheme()
    return if (isDark) {
        GlassChipPalette(
            fillBrush = Brush.linearGradient(
                colors = listOf(
                    darkGlowColor.copy(alpha = 0.26f),
                    darkGlowColor.copy(alpha = 0.12f)
                )
            ),
            borderBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    darkGlowColor.copy(alpha = 0.42f)
                )
            ),
            contentColor = darkGlowColor
        )
    } else {
        GlassChipPalette(
            fillBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.86f),
                    lightBg.copy(alpha = 0.84f)
                )
            ),
            borderBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    lightFg.copy(alpha = 0.30f)
                )
            ),
            contentColor = lightFg
        )
    }
}

