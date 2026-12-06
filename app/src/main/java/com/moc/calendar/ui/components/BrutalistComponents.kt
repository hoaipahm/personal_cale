package com.moc.calendar.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moc.calendar.ui.theme.LocalMocColors
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Checks whether reduced motion is enabled either by the OS setting or app toggle.
 */
@Composable
fun rememberReduceMotion(appOverride: Boolean): Boolean {
    val context = LocalContext.current
    val systemScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }
    return appOverride || systemScale == 0f
}

/**
 * Draws a crisp ZERO-BLUR Neo-Brutalist offset shadow behind any box.
 */
fun Modifier.brutalistShadow(
    shadowColor: Color,
    offsetX: Dp = 4.dp,
    offsetY: Dp = 4.dp,
    cornerRadius: Dp = 4.dp
): Modifier = this.drawBehind {
    val ox = offsetX.toPx()
    val oy = offsetY.toPx()
    val cr = cornerRadius.toPx()
    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(ox, oy),
        size = Size(size.width, size.height),
        cornerRadius = CornerRadius(cr, cr)
    )
}

/**
 * Subtle dry printed paper-grain backdrop matching the desaturated vintage aesthetic.
 */
@Composable
fun PaperGrainBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalMocColors.current
    val dots = remember {
        val rng = Random(1986)
        List(160) {
            Triple(rng.nextFloat(), rng.nextFloat(), rng.nextBoolean())
        }
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colors.appBackground)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            dots.forEach { (nx, ny, dark) ->
                drawCircle(
                    color = if (dark) colors.ink.copy(alpha = 0.035f) else colors.sheetStain.copy(alpha = 0.14f),
                    radius = 1.2.dp.toPx(),
                    center = Offset(w * nx, h * ny)
                )
            }
        }
        content()
    }
}

/**
 * Rough-edged printed red-orange (or ink) block with horizontal roller streaks
 * for headers, callouts, and stamp banners.
 */
@Composable
fun RoughInkBlock(
    modifier: Modifier = Modifier,
    inkColor: Color = LocalMocColors.current.redOrangeInk,
    streakColor: Color = LocalMocColors.current.redOrangeThin,
    paperColor: Color = LocalMocColors.current.sheetPaper,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable BoxScope.() -> Unit
) {
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val path = Path().apply {
                moveTo(2f, 2f)
                lineTo(w - 3f, 0f)
                lineTo(w - 1f, h - 2f)
                lineTo(1f, h - 1f)
                close()
            }
            drawPath(path, color = inkColor)
            // Roller streaks
            for (i in 1..3) {
                val y = h * (i / 4f)
                drawLine(
                    color = streakColor.copy(alpha = 0.45f),
                    start = Offset(4f, y),
                    end = Offset(w - 4f, y + (if (i % 2 == 0) 2f else -2f)),
                    strokeWidth = 2.dp.toPx()
                )
            }
            // Small paper nicks on edges
            drawRect(paperColor, topLeft = Offset(0f, h * 0.2f), size = Size(3.dp.toPx(), 4.dp.toPx()))
            drawRect(paperColor, topLeft = Offset(w - 3.dp.toPx(), h * 0.65f), size = Size(3.dp.toPx(), 5.dp.toPx()))
        }
        Box(modifier = Modifier.padding(contentPadding), content = content)
    }
}

/**
 * Neo-brutalist card with thick dark-ink border (2.dp) and zero-blur colored hard offset shadow.
 */
@Composable
fun BrutalistCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalMocColors.current.cardPaper,
    shadowColor: Color = LocalMocColors.current.ink,
    borderColor: Color = LocalMocColors.current.ink,
    borderWidth: Dp = 2.dp,
    shadowOffset: Dp = 4.dp,
    cornerRadius: Dp = 4.dp,
    contentPadding: PaddingValues = PaddingValues(14.dp),
    onClick: (() -> Unit)? = null,
    reduceMotion: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val pressProgress by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 1f else 0f,
        animationSpec = if (reduceMotion) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.65f, stiffness = 700f)
        },
        label = "brutalistCardPress"
    )

    val density = LocalDensity.current
    val offsetPx = with(density) { (shadowOffset * pressProgress).toPx() }
    val remainingShadow = shadowOffset * (1f - pressProgress)

    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .padding(end = shadowOffset, bottom = shadowOffset)
            .offset { IntOffset(offsetPx.roundToInt(), offsetPx.roundToInt()) }
            .drawBehind {
                val rem = remainingShadow.toPx()
                val cr = cornerRadius.toPx()
                if (rem > 0.5f) {
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(rem, rem),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                }
            }
            .clip(shape)
            .background(containerColor)
            .border(borderWidth, borderColor, shape)
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        role = Role.Button
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    }
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Ticket-styled card with perforated middle divider between header and body.
 */
@Composable
fun PerforatedTicketCard(
    modifier: Modifier = Modifier,
    containerColor: Color = LocalMocColors.current.cardPaper,
    shadowColor: Color = LocalMocColors.current.ink,
    notchBackground: Color = LocalMocColors.current.appBackground,
    header: @Composable () -> Unit,
    body: @Composable () -> Unit
) {
    val colors = LocalMocColors.current
    BrutalistCard(
        modifier = modifier,
        containerColor = containerColor,
        shadowColor = shadowColor,
        contentPadding = PaddingValues(vertical = 10.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                header()
            }
            Spacer(Modifier.height(6.dp))
            PerforatedTicketDivider(
                notchBackground = notchBackground,
                lineColor = colors.ink
            )
            Spacer(Modifier.height(6.dp))
            Box(modifier = Modifier.padding(horizontal = 14.dp)) {
                body()
            }
        }
    }
}

/**
 * Typewriter-key Neo-Brutalist button: depresses down-right into its hard shadow on press.
 * Flexible sizing supports 30-40% longer German/Dutch strings without clipping.
 */
@Composable
fun BrutalistButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = LocalMocColors.current.mustard,
    contentColor: Color = LocalMocColors.current.inkForContainer(containerColor),
    shadowColor: Color = LocalMocColors.current.ink,
    borderColor: Color = LocalMocColors.current.ink,
    cornerRadius: Dp = 4.dp,
    shadowOffset: Dp = 4.dp,
    enabled: Boolean = true,
    reduceMotion: Boolean = false,
    maxLines: Int = 2,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val pressProgress by animateFloatAsState(
        targetValue = if (enabled && isPressed) 1f else 0f,
        animationSpec = if (reduceMotion) {
            spring(stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.6f, stiffness = 800f)
        },
        label = "typewriterKeyPress"
    )

    val density = LocalDensity.current
    val shiftPx = with(density) { (shadowOffset * pressProgress).toPx() }
    val remainingShadow = shadowOffset * (1f - pressProgress)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .padding(end = shadowOffset, bottom = shadowOffset)
            .offset { IntOffset(shiftPx.roundToInt(), shiftPx.roundToInt()) }
            .drawBehind {
                val rem = remainingShadow.toPx()
                val cr = cornerRadius.toPx()
                if (enabled && rem > 0.5f) {
                    drawRoundRect(
                        color = shadowColor,
                        topLeft = Offset(rem, rem),
                        size = Size(size.width, size.height),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                }
            }
            .clip(shape)
            .background(if (enabled) containerColor else containerColor.copy(alpha = 0.45f))
            .border(2.dp, borderColor, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                role = Role.Button
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text.uppercase(),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    letterSpacing = 0.9.sp
                ),
                color = if (enabled) contentColor else contentColor.copy(alpha = 0.5f),
                maxLines = maxLines,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Tilted faded-red rubber stamp badge ("TODAY", "HOLIDAY", "LUNAR 1ST", "ACTIVE").
 */
@Composable
fun RubberStampBadge(
    text: String,
    modifier: Modifier = Modifier,
    stampColor: Color = LocalMocColors.current.redOrangeInk,
    rotationDegrees: Float = -4f,
    scale: Float = 1f
) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        modifier = modifier
            .graphicsLayer {
                rotationZ = rotationDegrees
                scaleX = scale
                scaleY = scale
            }
            .border(2.dp, stampColor.copy(alpha = 0.88f), shape)
            .background(stampColor.copy(alpha = 0.08f), shape)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                letterSpacing = 1.1.sp
            ),
            color = stampColor.copy(alpha = 0.92f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Double-line Neo-Brutalist section divider with a tiny four-point star.
 */
@Composable
fun DoubleLineSectionDivider(
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        FourPointStar(color = colors.redOrangeInk, size = 12.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = colors.ink,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        Spacer(Modifier.width(10.dp))
        Canvas(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
        ) {
            drawLine(
                color = colors.ink,
                start = Offset(0f, 2f),
                end = Offset(size.width, 2f),
                strokeWidth = 2f
            )
            drawLine(
                color = colors.ink,
                start = Offset(0f, 6f),
                end = Offset(size.width, 6f),
                strokeWidth = 1f
            )
        }
    }
}

@Composable
fun FourPointStar(
    color: Color,
    size: Dp = 14.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w / 2f
        val cy = h / 2f
        val inner = w * 0.18f
        val path = Path().apply {
            moveTo(cx, 0f)
            lineTo(cx + inner, cy - inner)
            lineTo(w, cy)
            lineTo(cx + inner, cy + inner)
            lineTo(cx, h)
            lineTo(cx - inner, cy + inner)
            lineTo(0f, cy)
            lineTo(cx - inner, cy - inner)
            close()
        }
        drawPath(path, color = color)
    }
}

/**
 * Perforated ticket dashed divider line with half-circle ticket notches on left/right edges.
 */
@Composable
fun PerforatedTicketDivider(
    notchBackground: Color,
    lineColor: Color = LocalMocColors.current.ink,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp)
    ) {
        val cy = size.height / 2f
        drawLine(
            color = lineColor,
            start = Offset(10f, cy),
            end = Offset(size.width - 10f, cy),
            strokeWidth = 2f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
        )
        drawCircle(
            color = notchBackground,
            radius = 7.dp.toPx(),
            center = Offset(0f, cy)
        )
        drawCircle(
            color = lineColor,
            radius = 7.dp.toPx(),
            center = Offset(0f, cy),
            style = Stroke(width = 2.dp.toPx())
        )
        drawCircle(
            color = notchBackground,
            radius = 7.dp.toPx(),
            center = Offset(size.width, cy)
        )
        drawCircle(
            color = lineColor,
            radius = 7.dp.toPx(),
            center = Offset(size.width, cy),
            style = Stroke(width = 2.dp.toPx())
        )
    }
}

/**
 * Vector country flag stamp drawn cleanly with Canvas (for countries only, never for languages).
 */
@Composable
fun CountryFlagStamp(
    colorsHex: List<Long>,
    countryCode: String,
    modifier: Modifier = Modifier,
    borderColor: Color = LocalMocColors.current.ink
) {
    val palette = if (colorsHex.isEmpty()) listOf(0xFFD8452B, 0xFF3E6B6C) else colorsHex
    Box(
        modifier = modifier
            .size(width = 40.dp, height = 28.dp)
            .border(2.dp, borderColor, RoundedCornerShape(2.dp))
            .clip(RoundedCornerShape(2.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val stripeHeight = size.height / palette.size.coerceAtLeast(1)
            palette.forEachIndexed { idx, hex ->
                drawRect(
                    color = Color(hex),
                    topLeft = Offset(0f, idx * stripeHeight),
                    size = Size(size.width, stripeHeight + 1f)
                )
            }
        }
        Box(
            modifier = Modifier
                .background(Color(0xE6EFE2C6), RoundedCornerShape(2.dp))
                .border(1.dp, borderColor, RoundedCornerShape(2.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Text(
                text = countryCode.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 9.sp
                ),
                color = Color(0xFF1E2A2B)
            )
        }
    }
}

@Composable
fun CanceledEventText(
    text: String,
    isCanceled: Boolean,
    color: Color,
    modifier: Modifier = Modifier
) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium.copy(
            textDecoration = if (isCanceled) TextDecoration.LineThrough else TextDecoration.None
        ),
        color = if (isCanceled) color.copy(alpha = 0.65f) else color,
        modifier = modifier
    )
}
