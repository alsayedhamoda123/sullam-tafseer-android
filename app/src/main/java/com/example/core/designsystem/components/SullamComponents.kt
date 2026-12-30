package com.example.core.designsystem.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.designsystem.theme.LocalAppThemePalette
import com.example.core.designsystem.theme.SullamSpacing
import com.example.core.designsystem.theme.onColorFor

@Composable
fun SullamPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    containerColor: Color? = null,
) {
    val palette = LocalAppThemePalette.current
    val bg = containerColor ?: palette.accent
    val fg = onColorFor(bg)
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = SullamSpacing.minTouchTarget),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = palette.surfaceHigh,
            disabledContentColor = palette.textSecondary,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SullamSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val palette = LocalAppThemePalette.current
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = SullamSpacing.minTouchTarget),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, palette.border),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = palette.textPrimary,
            disabledContentColor = palette.textSecondary,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SullamCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    backgroundColor: Color? = null,
    borderColor: Color? = null,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = baseModifier,
        shape = shape,
        color = backgroundColor ?: palette.surface,
        border = BorderStroke(1.dp, borderColor ?: palette.border),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

@Composable
fun SullamBadge(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color? = null,
    contentColor: Color? = null,
    icon: ImageVector? = null,
) {
    val palette = LocalAppThemePalette.current
    val bg = containerColor ?: palette.surfaceHigh
    val fg = contentColor ?: onColorFor(bg)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SullamProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 8.dp,
    trackColor: Color? = null,
    fillColor: Color? = null,
    endFillColor: Color? = null,
) {
    val palette = LocalAppThemePalette.current
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(stiffness = 220f),
        label = "progress_bar",
    )
    val startColor = fillColor ?: palette.accent
    val endColor = endFillColor ?: startColor.copy(alpha = 0.78f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(trackColor ?: palette.surfaceHigh),
    ) {
        if (animated > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animated)
                    .height(height)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(startColor, endColor),
                        ),
                    ),
            )
        }
    }
}

/**
 * Elevated layered card with a semantic gradient backdrop and subtle Islamic geometric accents.
 */
@Composable
fun SullamGradientCard(
    brush: Brush,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color? = null,
    cornerRadius: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    showDecorations: Boolean = true,
    decorationColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val decorTint = decorationColor ?: palette.accent.copy(alpha = 0.14f)
    val clickModifier = if (onClick != null) {
        modifier
            .clip(shape)
            .clickable(onClick = onClick)
    } else {
        modifier
    }
    Surface(
        modifier = clickModifier,
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, borderColor ?: palette.border.copy(alpha = 0.7f)),
        tonalElevation = 0.dp,
    ) {
        Box(modifier = Modifier.background(brush)) {
            if (showDecorations) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = decorTint.copy(alpha = decorTint.alpha * 0.65f),
                        radius = size.minDimension * 0.55f,
                        center = Offset(size.width * 0.08f, size.height * 0.12f),
                    )
                    drawCircle(
                        color = decorTint.copy(alpha = decorTint.alpha * 0.45f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(size.width * 0.94f, size.height * 0.88f),
                    )
                }
                IslamicStarMotif(
                    color = decorTint,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 18.dp, y = (-14).dp)
                        .size(84.dp),
                    strokeWidth = 2.2f,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(contentPadding),
                content = content,
            )
        }
    }
}

/**
 * Animated circular progress arc ring derived strictly from semantic palette tokens.
 */
@Composable
fun SullamCircularProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    strokeWidth: Dp = 6.dp,
    trackColor: Color? = null,
    fillColor: Color? = null,
    endFillColor: Color? = null,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val palette = LocalAppThemePalette.current
    val clamped = progress.coerceIn(0f, 1f)
    val animated by animateFloatAsState(
        targetValue = clamped,
        animationSpec = spring(stiffness = 190f),
        label = "circular_progress",
    )
    val track = trackColor ?: palette.surfaceHigh
    val start = fillColor ?: palette.accent
    val end = endFillColor ?: palette.info
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animated > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(colors = listOf(start, end, start)),
                    startAngle = -90f,
                    sweepAngle = 360f * animated,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/**
 * Full-bleed edge-to-edge hero banner with image, layered semantic gradient scrim, and subtle motif.
 */
@Composable
fun SullamHeroGradientBanner(
    imageRes: Int,
    height: Dp = 180.dp,
    accentOverlay: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalAppThemePalette.current
    val overlayTint = accentOverlay ?: palette.accent
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height),
    ) {
        Image(
            painter = painterResource(id = imageRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            overlayTint.copy(alpha = if (palette.isDark) 0.42f else 0.24f),
                            palette.background.copy(alpha = if (palette.isDark) 0.68f else 0.56f),
                            palette.background,
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            palette.info.copy(alpha = if (palette.isDark) 0.16f else 0.10f),
                            Color.Transparent,
                            overlayTint.copy(alpha = if (palette.isDark) 0.20f else 0.14f),
                        ),
                    ),
                ),
        )
        IslamicStarMotif(
            color = palette.onAccent.copy(alpha = if (palette.isDark) 0.10f else 0.18f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .offset(x = 24.dp, y = (-8).dp)
                .size(116.dp),
            strokeWidth = 2.2f,
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.Bottom,
            content = content,
        )
    }
}

@Composable
fun SullamEmptyState(
    icon: ImageVector,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val palette = LocalAppThemePalette.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Surface(
            modifier = Modifier.size(68.dp),
            shape = CircleShape,
            color = Color.Transparent,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                palette.accent.copy(alpha = 0.22f),
                                palette.info.copy(alpha = 0.14f),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = palette.textPrimary,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionText != null && onAction != null) {
            Spacer(modifier = Modifier.height(16.dp))
            SullamPrimaryButton(text = actionText, onClick = onAction)
        }
    }
}

/**
 * Subtle decorative eight-pointed star linework motif using semantic palette colors.
 */
@Composable
fun IslamicStarMotif(
    color: Color,
    modifier: Modifier = Modifier,
    strokeWidth: Float = 2f,
) {
    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = minOf(size.width, size.height) * 0.42f
        val side = radius * 1.414f
        val half = side / 2f

        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        drawRect(
            color = color,
            topLeft = Offset(cx - half, cy - half),
            size = Size(side, side),
            style = stroke,
        )
        val path = Path().apply {
            moveTo(cx, cy - radius)
            lineTo(cx + radius, cy)
            lineTo(cx, cy + radius)
            lineTo(cx - radius, cy)
            close()
        }
        drawPath(path = path, color = color, style = stroke)
    }
}
