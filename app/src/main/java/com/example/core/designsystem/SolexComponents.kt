package com.example.core.designsystem

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R

/**
 * Full-bleed atmospheric backdrop matching SOLEX's cosmic navy + neon blue/violet radial aura.
 */
@Composable
fun SolexAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalSolexColors.current.isDark
    val baseBg = MaterialTheme.colorScheme.background

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
            .drawBehind {
                if (isDark) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                SolexColors.ObsidianBg,
                                SolexColors.MidnightNavy,
                                SolexColors.ObsidianBg
                            )
                        )
                    )
                    // Top-center electric cyan/blue ambient glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SolexColors.ElectricBlue.copy(alpha = 0.20f),
                                SolexColors.NeonCyan.copy(alpha = 0.06f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.50f, size.height * 0.08f),
                            radius = size.width * 0.85f
                        )
                    )
                    // Lower-right soft violet glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SolexColors.Violet.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.88f, size.height * 0.72f),
                            radius = size.width * 0.75f
                        )
                    )
                } else {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFF4F8FF),
                                SolexColors.LightBackground,
                                Color(0xFFEFF4FF)
                            )
                        )
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                SolexColors.ElectricBlue.copy(alpha = 0.08f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.5f, size.height * 0.05f),
                            radius = size.width * 0.8f
                        )
                    )
                }
            },
        content = content
    )
}

/**
 * Renders the user-provided full SOLEX brand artwork banner with soft edge-feathered cosmic blend.
 */
@Composable
fun SolexBrandLogoHero(
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1.5f)
            .clip(RoundedCornerShape(26.dp))
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        SolexColors.NeonCyan.copy(alpha = 0.45f),
                        SolexColors.ElectricBlue.copy(alpha = 0.30f),
                        SolexColors.Violet.copy(alpha = 0.45f)
                    )
                ),
                shape = RoundedCornerShape(26.dp)
            )
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_solex_brand_logo),
            contentDescription = "SOLEX - One Number. Endless Connections.",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            SolexColors.ObsidianBg.copy(alpha = 0.35f)
                        )
                    )
                )
        )
    }
}

/**
 * Custom SOLEX emblem matching the user's brand logo:
 * - Geometric cyan-to-violet S halves
 * - White phone handset centered inside the S
 * - Glowing cyan-to-blue orbital swoosh ring
 * - Top-right 3-arc telecom signal waves
 */
@Composable
fun SolexLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    animated: Boolean = false
) {
    val pulseAlpha = if (animated) {
        val transition = rememberInfiniteTransition(label = "solex_logo_pulse")
        val alpha by transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1.0f,
            animationSpec = infiniteRepeatable(
                animation = tween(1500, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "glow_alpha"
        )
        alpha
    } else {
        0.90f
    }

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val w = this.size.width
            val h = this.size.height

            // Ambient radial glow behind emblem
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        SolexColors.ElectricBlue.copy(alpha = 0.36f * pulseAlpha),
                        SolexColors.NeonCyan.copy(alpha = 0.16f * pulseAlpha),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.48f, h * 0.52f),
                    radius = w * 0.58f
                )
            )

            // 1. Upper S crescent (Neon Cyan -> Electric Blue)
            val upperS = Path().apply {
                moveTo(w * 0.72f, h * 0.16f)
                lineTo(w * 0.36f, h * 0.16f)
                cubicTo(w * 0.17f, h * 0.16f, w * 0.14f, h * 0.52f, w * 0.38f, h * 0.56f)
                cubicTo(w * 0.28f, h * 0.44f, w * 0.31f, h * 0.28f, w * 0.45f, h * 0.28f)
                lineTo(w * 0.63f, h * 0.28f)
                close()
            }
            drawPath(
                path = upperS,
                brush = Brush.linearGradient(
                    colors = listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue),
                    start = Offset(w * 0.2f, h * 0.15f),
                    end = Offset(w * 0.65f, h * 0.55f)
                )
            )

            // 2. Lower S crescent (Cyan -> Electric Blue -> Violet)
            val lowerS = Path().apply {
                moveTo(w * 0.18f, h * 0.86f)
                lineTo(w * 0.54f, h * 0.86f)
                cubicTo(w * 0.74f, h * 0.86f, w * 0.76f, h * 0.46f, w * 0.48f, h * 0.44f)
                cubicTo(w * 0.61f, h * 0.56f, w * 0.58f, h * 0.72f, w * 0.44f, h * 0.72f)
                lineTo(w * 0.27f, h * 0.72f)
                close()
            }
            drawPath(
                path = lowerS,
                brush = Brush.linearGradient(
                    colors = listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue, SolexColors.Violet),
                    start = Offset(w * 0.18f, h * 0.86f),
                    end = Offset(w * 0.72f, h * 0.44f)
                )
            )

            // 3. White Phone Handset centered in the S
            rotate(degrees = -12f, pivot = Offset(w * 0.45f, h * 0.50f)) {
                val handset = Path().apply {
                    moveTo(w * 0.36f, h * 0.42f)
                    cubicTo(w * 0.34f, h * 0.46f, w * 0.40f, h * 0.58f, w * 0.49f, h * 0.61f)
                    cubicTo(w * 0.52f, h * 0.62f, w * 0.55f, h * 0.59f, w * 0.54f, h * 0.56f)
                    lineTo(w * 0.51f, h * 0.54f)
                    cubicTo(w * 0.49f, h * 0.53f, w * 0.47f, h * 0.55f, w * 0.46f, h * 0.54f)
                    cubicTo(w * 0.44f, h * 0.52f, w * 0.43f, h * 0.50f, w * 0.42f, h * 0.48f)
                    cubicTo(w * 0.41f, h * 0.47f, w * 0.43f, h * 0.45f, w * 0.42f, h * 0.43f)
                    lineTo(w * 0.39f, h * 0.40f)
                    cubicTo(w * 0.38f, h * 0.39f, w * 0.36f, h * 0.40f, w * 0.36f, h * 0.42f)
                    close()
                }
                drawPath(path = handset, color = SolexColors.PureWhite)
            }

            // 4. Orbital Swoosh Ring around the S
            rotate(degrees = -18f, pivot = Offset(w * 0.46f, h * 0.58f)) {
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            SolexColors.NeonCyan,
                            SolexColors.ElectricBlue,
                            SolexColors.NeonCyan.copy(alpha = 0.85f)
                        )
                    ),
                    startAngle = -15f,
                    sweepAngle = 215f,
                    useCenter = false,
                    topLeft = Offset(w * 0.08f, h * 0.40f),
                    size = Size(w * 0.78f, h * 0.32f),
                    style = Stroke(width = w * 0.045f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }

            // 5. Top-Right 3-Arc Signal Waves + Dot
            val dotCenter = Offset(w * 0.72f, h * 0.32f)
            drawCircle(
                color = SolexColors.NeonCyan.copy(alpha = pulseAlpha),
                radius = w * 0.032f,
                center = dotCenter
            )
            val signalBrush = Brush.linearGradient(
                colors = listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue),
                start = Offset(w * 0.68f, h * 0.12f),
                end = Offset(w * 0.94f, h * 0.36f)
            )
            listOf(0.11f, 0.18f, 0.25f).forEachIndexed { idx, radiusFactor ->
                val r = w * radiusFactor
                drawArc(
                    brush = signalBrush,
                    startAngle = -92f,
                    sweepAngle = 86f,
                    useCenter = false,
                    topLeft = Offset(dotCenter.x - r, dotCenter.y - r),
                    size = Size(r * 2f, r * 2f),
                    alpha = if (idx == 2) pulseAlpha else 0.95f,
                    style = Stroke(width = w * 0.036f, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun SolexWordmark(
    modifier: Modifier = Modifier,
    showTagline: Boolean = false
) {
    val wordmark = buildAnnotatedString {
        withStyle(
            SpanStyle(
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.ExtraBold
            )
        ) {
            append("SOLE")
        }
        withStyle(
            SpanStyle(
                brush = Brush.linearGradient(
                    colors = listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue, SolexColors.Violet)
                ),
                fontWeight = FontWeight.ExtraBold,
                fontStyle = FontStyle.Italic
            )
        ) {
            append("X")
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = wordmark,
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 32.sp,
                letterSpacing = 5.sp
            )
        )
        if (showTagline) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "One Number. Endless Connections.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.88f),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth(0.72f)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color.Transparent, SolexColors.ElectricBlue, SolexColors.NeonCyan)
                            )
                        )
                )
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(SolexColors.ElectricBlue.copy(alpha = 0.22f))
                        .border(1.dp, SolexColors.NeonCyan.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Public,
                        contentDescription = "Global telecom network",
                        tint = SolexColors.NeonCyan,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue, Color.Transparent)
                            )
                        )
                )
            }
        }
    }
}

/**
 * Pill-shaped luminous cyan-to-violet gradient CTA matching SOLEX theme buttons.
 */
@Composable
fun SolexGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    testTag: String? = null
) {
    val pillShape = RoundedCornerShape(50)
    val brush = if (enabled) {
        Brush.horizontalGradient(
            colors = listOf(
                SolexColors.NeonCyan,
                SolexColors.ElectricBlue,
                SolexColors.Violet
            )
        )
    } else {
        Brush.horizontalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }

    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        contentPadding = PaddingValues(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            contentColor = SolexColors.PureWhite,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
        ),
        shape = pillShape,
        modifier = modifier
            .height(52.dp)
            .shadow(
                elevation = if (enabled) 10.dp else 0.dp,
                shape = pillShape,
                ambientColor = SolexColors.ElectricBlue.copy(alpha = 0.55f),
                spotColor = SolexColors.Violet.copy(alpha = 0.45f)
            )
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(pillShape)
                .background(brush),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    strokeWidth = 2.5.dp,
                    color = SolexColors.PureWhite
                )
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun SolexGlassCard(
    modifier: Modifier = Modifier,
    glowAccent: Color = LocalSolexColors.current.cardBorder,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = LocalSolexColors.current.isDark
    val shape = RoundedCornerShape(20.dp)
    val surfaceBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                if (highlighted) SolexColors.CardHighlightNavy else SolexColors.ElevatedNavy.copy(alpha = 0.90f),
                SolexColors.DeepNavy.copy(alpha = 0.96f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(
                MaterialTheme.colorScheme.surface,
                if (highlighted) Color(0xFFEDF4FF) else MaterialTheme.colorScheme.surface
            )
        )
    }

    val borderBrush = if (highlighted) {
        Brush.horizontalGradient(
            colors = listOf(SolexColors.NeonCyan, SolexColors.ElectricBlue, SolexColors.Violet)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                glowAccent.copy(alpha = if (isDark) 0.55f else 0.40f),
                glowAccent.copy(alpha = if (isDark) 0.25f else 0.20f)
            )
        )
    }

    val cardModifier = modifier
        .shadow(
            elevation = if (highlighted) 14.dp else if (isDark) 8.dp else 3.dp,
            shape = shape,
            ambientColor = (if (highlighted) SolexColors.Violet else glowAccent).copy(alpha = 0.35f),
            spotColor = (if (highlighted) SolexColors.NeonCyan else glowAccent).copy(alpha = 0.35f)
        )
        .clip(shape)
        .background(surfaceBrush)
        .border(width = if (highlighted) 1.5.dp else 1.dp, brush = borderBrush, shape = shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(
        modifier = cardModifier.padding(16.dp),
        content = content
    )
}

@Composable
fun TelecomStatusBadge(
    connected: Boolean,
    label: String,
    modifier: Modifier = Modifier
) {
    val ext = LocalSolexColors.current
    val badgeColor = if (connected) ext.success else ext.warning
    Surface(
        modifier = modifier,
        color = badgeColor.copy(alpha = 0.14f),
        contentColor = badgeColor,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (connected) Icons.Rounded.Public else Icons.Rounded.WarningAmber,
                contentDescription = label,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun SolexStatusChip(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.16f),
        contentColor = color,
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.dp, color.copy(alpha = 0.40f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall
            )
        }
    }
}

@Composable
fun SolexSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = LocalSolexColors.current.cyanAccent
                )
            }
        }
    }
}

@Composable
fun SolexEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    SolexGlassCard(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                SolexColors.NeonCyan.copy(alpha = 0.20f),
                                SolexColors.Violet.copy(alpha = 0.20f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = LocalSolexColors.current.cyanAccent,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                SolexGradientButton(
                    text = actionLabel,
                    onClick = onAction,
                    modifier = Modifier.fillMaxWidth(0.72f)
                )
            }
        }
    }
}

@Composable
fun SolexErrorBanner(
    message: String,
    modifier: Modifier = Modifier,
    onDismiss: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = SolexColors.ErrorRed.copy(alpha = 0.14f),
        contentColor = SolexColors.ErrorRed,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SolexColors.ErrorRed.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = "Error",
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (onDismiss != null) {
                TextButton(onClick = onDismiss) {
                    Text("Dismiss", color = SolexColors.ErrorRed)
                }
            }
        }
    }
}

fun formatCents(cents: Long): String {
    val absCents = kotlin.math.abs(cents)
    val dollars = absCents / 100
    val rem = absCents % 100
    val sign = if (cents < 0) "-" else ""
    return "$sign$${dollars}.${rem.toString().padStart(2, '0')}"
}

fun formatDuration(seconds: Long): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
}
