package com.moc.calendar.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import com.moc.calendar.domain.event.EventTag
import com.moc.calendar.domain.event.EventType
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class LinocutMotif {
    WINDMILL,
    SUNRISE_REEDS,
    CITY_SKYLINE,
    FRIENDS_WALK,
    HANDSHAKE,
    STEAMING_BOWL,
    LANTERN_MOON,
    LOTUS_NATURE,
    BIRTHDAY_CAKE,
    WEDDING_RINGS,
    MEMORIAL_INCENSE,
    MILESTONE_FLAG,
    DATING_HEARTS,
    RETIREMENT_BENCH,
    CONTRACT_SEAL,
    DEBT_COINS,
    GRADUATION_CAP,
    SEALED_ENVELOPE;

    companion object {
        fun selectForEventType(eventType: EventType): LinocutMotif = when (eventType) {
            EventType.BIRTHDAY -> BIRTHDAY_CAKE
            EventType.WEDDING -> WEDDING_RINGS
            EventType.LUNAR_MEMORIAL -> MEMORIAL_INCENSE
            EventType.DATING -> DATING_HEARTS
            EventType.RETIREMENT -> RETIREMENT_BENCH
            EventType.CONTRACT_EXPIRY -> CONTRACT_SEAL
            EventType.DEBT_PAYMENT -> DEBT_COINS
            EventType.GRADUATION -> GRADUATION_CAP
            EventType.CUSTOM -> MILESTONE_FLAG
        }

        fun selectForDay(
            dayOfYear: Int,
            primaryEventTag: EventTag?,
            isHoliday: Boolean,
            primaryEventType: EventType? = null
        ): LinocutMotif {
            if (primaryEventType != null && primaryEventType != EventType.CUSTOM) {
                return selectForEventType(primaryEventType)
            }
            if (primaryEventTag != null) {
                return when (primaryEventTag) {
                    EventTag.BIRTHDAY -> BIRTHDAY_CAKE
                    EventTag.WEDDING -> WEDDING_RINGS
                    EventTag.ANNIVERSARY -> WEDDING_RINGS
                    EventTag.MEMORIAL -> MEMORIAL_INCENSE
                    EventTag.MILESTONE -> MILESTONE_FLAG
                    EventTag.PERSONAL -> HANDSHAKE
                }
            }
            if (isHoliday) return LANTERN_MOON
            val everyday = listOf(
                WINDMILL,
                SUNRISE_REEDS,
                CITY_SKYLINE,
                FRIENDS_WALK,
                HANDSHAKE,
                STEAMING_BOWL,
                LOTUS_NATURE,
                LANTERN_MOON
            )
            return everyday[dayOfYear.mod(everyday.size)]
        }
    }
}

/**
 * Two-color linocut / woodcut illustration panel:
 * 1) Rough red-orange ink block with roller streaks, torn edges, and 2-4px misregistration
 * 2) Bold dark-ink silhouette with cream carved interior woodcut cuts (zero gradients/blur)
 */
@Composable
fun LinocutIllustrationPanel(
    motif: LinocutMotif,
    seed: Int,
    paperColor: Color,
    redInk: Color,
    redThinInk: Color,
    darkInk: Color,
    isCrossedOut: Boolean = false,
    modifier: Modifier = Modifier
) {
    val gouges = remember(seed) {
        val rng = Random(seed * 97 + 13)
        List(26) {
            Triple(
                rng.nextFloat(),
                rng.nextFloat(),
                0.04f + rng.nextFloat() * 0.14f
            )
        }
    }
    val edgeCuts = remember(seed) {
        val rng = Random(seed * 31 + 7)
        List(14) {
            Offset(rng.nextFloat(), rng.nextFloat())
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Misregistration offset (2-4px shifted red layer)
        val misregX = ((seed % 3) - 1) * 2.5f + 2f
        val misregY = (((seed / 3) % 3) - 1) * 2f + 1.5f

        // 1. Red-orange ink block with torn/carved edges
        withTransform({ translate(left = misregX, top = misregY) }) {
            val blockPath = Path().apply {
                moveTo(w * 0.03f, h * 0.04f)
                lineTo(w * 0.96f, h * 0.03f)
                lineTo(w * 0.97f, h * 0.95f)
                lineTo(w * 0.04f, h * 0.96f)
                close()
            }
            drawPath(blockPath, color = redInk)

            // Uneven roller streaks (thin lighter ink bands + carved paper gouges)
            for (i in 0..5) {
                val yPos = h * (0.12f + i * 0.15f)
                drawLine(
                    color = redThinInk.copy(alpha = 0.55f),
                    start = Offset(w * 0.06f, yPos),
                    end = Offset(w * 0.93f, yPos + ((i % 2) * 4f - 2f)),
                    strokeWidth = h * 0.035f
                )
            }
            gouges.forEachIndexed { idx, (nx, ny, len) ->
                val x0 = w * (0.08f + nx * 0.80f)
                val y0 = h * (0.08f + ny * 0.82f)
                val angle = if (idx % 3 == 0) -0.25f else 0.15f
                drawLine(
                    color = paperColor.copy(alpha = if (idx % 2 == 0) 0.85f else 0.45f),
                    start = Offset(x0, y0),
                    end = Offset(x0 + w * len, y0 + h * len * angle),
                    strokeWidth = (1.5f + (idx % 4) * 1.1f),
                    cap = StrokeCap.Butt
                )
            }
            // Rough torn-edge bites on perimeter of the red block
            edgeCuts.forEachIndexed { idx, pt ->
                val biteW = w * (0.04f + (idx % 3) * 0.025f)
                val biteH = h * (0.04f + (idx % 2) * 0.03f)
                val bx = when (idx % 4) {
                    0 -> w * 0.02f
                    1 -> w * 0.94f
                    else -> w * (0.1f + pt.x * 0.8f)
                }
                val by = when (idx % 4) {
                    2 -> h * 0.02f
                    3 -> h * 0.93f
                    else -> h * (0.1f + pt.y * 0.8f)
                }
                drawRect(
                    color = paperColor,
                    topLeft = Offset(bx, by),
                    size = Size(biteW, biteH)
                )
            }
        }

        // 2. Cream paper halo behind dark-ink centerpiece (classic woodcut relief cutout)
        // 3. Dark-ink linocut illustration
        when (motif) {
            LinocutMotif.WINDMILL -> drawWindmill(w, h, paperColor, darkInk)
            LinocutMotif.SUNRISE_REEDS -> drawSunriseReeds(w, h, paperColor, redInk, darkInk)
            LinocutMotif.CITY_SKYLINE -> drawCitySkyline(w, h, paperColor, darkInk)
            LinocutMotif.FRIENDS_WALK -> drawFriendsWalk(w, h, paperColor, darkInk)
            LinocutMotif.HANDSHAKE -> drawHandshake(w, h, paperColor, darkInk)
            LinocutMotif.STEAMING_BOWL -> drawSteamingBowl(w, h, paperColor, darkInk)
            LinocutMotif.LANTERN_MOON -> drawLanternMoon(w, h, paperColor, darkInk)
            LinocutMotif.LOTUS_NATURE -> drawLotusNature(w, h, paperColor, darkInk)
            LinocutMotif.BIRTHDAY_CAKE -> drawBirthdayCake(w, h, paperColor, darkInk)
            LinocutMotif.WEDDING_RINGS -> drawWeddingRings(w, h, paperColor, darkInk)
            LinocutMotif.MEMORIAL_INCENSE -> drawMemorialIncense(w, h, paperColor, darkInk)
            LinocutMotif.MILESTONE_FLAG -> drawMilestoneFlag(w, h, paperColor, darkInk)
            LinocutMotif.DATING_HEARTS -> drawWeddingRings(w, h, paperColor, darkInk)
            LinocutMotif.RETIREMENT_BENCH -> drawSunsetBench(w, h, paperColor, darkInk)
            LinocutMotif.CONTRACT_SEAL -> drawContractSeal(w, h, paperColor, darkInk)
            LinocutMotif.DEBT_COINS -> drawDebtCoins(w, h, paperColor, darkInk)
            LinocutMotif.GRADUATION_CAP -> drawGraduationCap(w, h, paperColor, darkInk)
            LinocutMotif.SEALED_ENVELOPE -> drawSealedEnvelope(w, h, paperColor, darkInk)
        }

        // 4. Optional censored / crossed-out black marker strokes (reference sheet #14)
        if (isCrossedOut) {
            val strokeW = h * 0.055f
            drawLine(darkInk, Offset(w * 0.05f, h * 0.25f), Offset(w * 0.92f, h * 0.18f), strokeW, StrokeCap.Round)
            drawLine(darkInk, Offset(w * 0.03f, h * 0.50f), Offset(w * 0.96f, h * 0.36f), strokeW * 1.1f, StrokeCap.Round)
            drawLine(darkInk, Offset(w * 0.08f, h * 0.72f), Offset(w * 0.88f, h * 0.52f), strokeW, StrokeCap.Round)
            drawLine(darkInk, Offset(w * 0.06f, h * 0.88f), Offset(w * 0.94f, h * 0.84f), strokeW * 1.2f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawWindmill(w: Float, h: Float, paper: Color, ink: Color) {
    // Paper relief cutout behind windmill body
    val body = Path().apply {
        moveTo(w * 0.36f, h * 0.92f)
        lineTo(w * 0.40f, h * 0.42f)
        lineTo(w * 0.50f, h * 0.32f)
        lineTo(w * 0.60f, h * 0.42f)
        lineTo(w * 0.64f, h * 0.92f)
        close()
    }
    drawPath(body, color = paper, style = Stroke(width = w * 0.05f, join = StrokeJoin.Round))
    drawPath(body, color = ink)

    // Carved woodcut planks & arched door
    for (i in 1..4) {
        val y = h * (0.48f + i * 0.09f)
        drawLine(paper, Offset(w * 0.41f, y), Offset(w * 0.59f, y), strokeWidth = 2.5f)
    }
    drawRoundRect(
        color = paper,
        topLeft = Offset(w * 0.46f, h * 0.72f),
        size = Size(w * 0.08f, h * 0.20f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
    )

    // Tail prop
    drawLine(ink, Offset(w * 0.37f, h * 0.62f), Offset(w * 0.24f, h * 0.92f), strokeWidth = w * 0.03f)

    // Four windmill sails rotated at 38 degrees
    val cx = w * 0.50f
    val cy = h * 0.42f
    for (angleDeg in listOf(38f, 128f, 218f, 308f)) {
        withTransform({ rotate(degrees = angleDeg, pivot = Offset(cx, cy)) }) {
            drawRect(
                color = paper,
                topLeft = Offset(cx - w * 0.048f, cy - h * 0.36f),
                size = Size(w * 0.096f, h * 0.32f)
            )
            drawRect(
                color = ink,
                topLeft = Offset(cx - w * 0.038f, cy - h * 0.35f),
                size = Size(w * 0.076f, h * 0.30f),
                style = Stroke(width = w * 0.02f)
            )
            // Lattice cuts
            for (r in 1..5) {
                val ry = cy - h * 0.05f - r * (h * 0.05f)
                drawLine(ink, Offset(cx - w * 0.038f, ry), Offset(cx + w * 0.038f, ry), strokeWidth = 2.5f)
            }
            drawLine(ink, Offset(cx, cy - h * 0.35f), Offset(cx, cy), strokeWidth = w * 0.022f)
        }
    }
    drawCircle(ink, radius = w * 0.032f, center = Offset(cx, cy))
    drawCircle(paper, radius = w * 0.012f, center = Offset(cx, cy))
}

private fun DrawScope.drawSunriseReeds(w: Float, h: Float, paper: Color, red: Color, ink: Color) {
    // Carved cream sky arch behind rising red sun
    drawCircle(color = paper, radius = w * 0.32f, center = Offset(w * 0.50f, h * 0.72f))
    drawCircle(color = red, radius = w * 0.21f, center = Offset(w * 0.50f, h * 0.74f))

    // Horizon ground strip
    drawRect(color = ink, topLeft = Offset(w * 0.06f, h * 0.85f), size = Size(w * 0.88f, h * 0.08f))

    // Silhoutted tall reeds & bamboo stalks in dark ink
    val stalks = listOf(0.14f to 0.52f, 0.22f to 0.42f, 0.31f to 0.34f, 0.43f to 0.48f,
        0.56f to 0.40f, 0.67f to 0.30f, 0.76f to 0.46f, 0.84f to 0.55f)
    stalks.forEachIndexed { idx, (sx, topY) ->
        val lean = if (idx % 2 == 0) 0.04f else -0.03f
        val path = Path().apply {
            moveTo(w * sx, h * 0.87f)
            quadraticTo(w * (sx + lean), h * (topY + 0.20f), w * (sx + lean * 1.8f), h * topY)
        }
        drawPath(path, color = ink, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
        // Leaf blade
        val leaf = Path().apply {
            moveTo(w * (sx + lean * 0.8f), h * (topY + 0.16f))
            lineTo(w * (sx + lean * 0.8f + 0.09f), h * (topY + 0.10f))
            lineTo(w * (sx + lean * 0.8f + 0.02f), h * (topY + 0.19f))
            close()
        }
        drawPath(leaf, color = ink)
    }
    // Carved white grass highlight cuts
    for (i in 0..6) {
        drawLine(
            color = paper,
            start = Offset(w * (0.12f + i * 0.12f), h * 0.89f),
            end = Offset(w * (0.14f + i * 0.12f), h * 0.84f),
            strokeWidth = 2.5f
        )
    }
}

private fun DrawScope.drawCitySkyline(w: Float, h: Float, paper: Color, ink: Color) {
    // Cream silhouette relief halo
    val groundY = h * 0.90f
    drawRect(color = paper, topLeft = Offset(w * 0.08f, h * 0.52f), size = Size(w * 0.84f, h * 0.40f))

    // Buildings & clock tower in solid dark ink
    val blocks = listOf(
        Triple(0.10f, 0.58f, 0.12f),
        Triple(0.24f, 0.42f, 0.11f),
        Triple(0.37f, 0.25f, 0.09f), // Clock tower
        Triple(0.48f, 0.50f, 0.16f),
        Triple(0.66f, 0.46f, 0.11f),
        Triple(0.79f, 0.56f, 0.11f)
    )
    blocks.forEach { (bx, topY, bw) ->
        drawRect(color = ink, topLeft = Offset(w * bx, h * topY), size = Size(w * bw, groundY - h * topY))
    }
    // Clock tower spire & clock dial
    val spire = Path().apply {
        moveTo(w * 0.37f, h * 0.25f)
        lineTo(w * 0.415f, h * 0.10f)
        lineTo(w * 0.46f, h * 0.25f)
        close()
    }
    drawPath(spire, color = ink)
    drawCircle(color = paper, radius = w * 0.025f, center = Offset(w * 0.415f, h * 0.33f))
    drawLine(ink, Offset(w * 0.415f, h * 0.33f), Offset(w * 0.415f, h * 0.31f), 2f)
    drawLine(ink, Offset(w * 0.415f, h * 0.33f), Offset(w * 0.43f, h * 0.33f), 2f)

    // Carved cream windows
    for (row in 0..3) {
        for (col in 0..2) {
            drawRect(
                color = paper,
                topLeft = Offset(w * (0.50f + col * 0.045f), h * (0.55f + row * 0.075f)),
                size = Size(w * 0.025f, h * 0.04f)
            )
        }
    }
    drawRect(color = ink, topLeft = Offset(w * 0.06f, groundY), size = Size(w * 0.88f, h * 0.05f))
}

private fun DrawScope.drawFriendsWalk(w: Float, h: Float, paper: Color, ink: Color) {
    // Cream backdrop behind two figures arm-in-arm
    drawCircle(color = paper, radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.54f))

    fun drawPerson(cx: Float, headY: Float, shoulderW: Float, heightScale: Float) {
        // Head + hat
        drawCircle(ink, radius = w * 0.055f, center = Offset(cx, headY))
        drawRect(ink, Offset(cx - w * 0.045f, headY - h * 0.11f), Size(w * 0.09f, h * 0.065f))
        // Torso & legs
        val torso = Path().apply {
            moveTo(cx - shoulderW, headY + h * 0.08f)
            lineTo(cx + shoulderW, headY + h * 0.08f)
            lineTo(cx + shoulderW * 0.85f, h * 0.92f)
            lineTo(cx - shoulderW * 0.85f, h * 0.92f)
            close()
        }
        drawPath(torso, color = ink)
        // Carved paper gap between legs
        drawLine(paper, Offset(cx, h * (0.64f * heightScale)), Offset(cx, h * 0.93f), strokeWidth = w * 0.025f)
    }

    drawPerson(w * 0.38f, h * 0.29f, w * 0.13f, 1.0f)
    drawPerson(w * 0.61f, h * 0.34f, w * 0.12f, 1.05f)
    // Shared arm across shoulder
    drawLine(ink, Offset(w * 0.38f, h * 0.39f), Offset(w * 0.68f, h * 0.44f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    // Woodcut coat folds in cream
    drawLine(paper, Offset(w * 0.34f, h * 0.45f), Offset(w * 0.36f, h * 0.70f), strokeWidth = 2.5f)
    drawLine(paper, Offset(w * 0.64f, h * 0.48f), Offset(w * 0.62f, h * 0.72f), strokeWidth = 2.5f)
}

private fun DrawScope.drawHandshake(w: Float, h: Float, paper: Color, ink: Color) {
    // Cream relief patch in middle
    drawRoundRect(
        color = paper,
        topLeft = Offset(w * 0.08f, h * 0.25f),
        size = Size(w * 0.84f, h * 0.50f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    // Left cuff & forearm
    drawRect(ink, Offset(w * 0.06f, h * 0.36f), Size(w * 0.22f, h * 0.24f))
    drawRect(paper, Offset(w * 0.09f, h * 0.40f), Size(w * 0.16f, h * 0.16f))
    // Cuff stripe cuts
    drawLine(ink, Offset(w * 0.14f, h * 0.40f), Offset(w * 0.14f, h * 0.56f), 3f)
    drawLine(ink, Offset(w * 0.19f, h * 0.40f), Offset(w * 0.19f, h * 0.56f), 3f)

    // Right cuff & forearm
    withTransform({ rotate(-14f, Offset(w * 0.78f, h * 0.44f)) }) {
        drawRect(ink, Offset(w * 0.68f, h * 0.30f), Size(w * 0.26f, h * 0.22f))
        drawRect(paper, Offset(w * 0.72f, h * 0.34f), Size(w * 0.19f, h * 0.14f))
    }

    // Clasped hands outline + woodcut fingers
    drawRoundRect(
        color = paper,
        topLeft = Offset(w * 0.28f, h * 0.34f),
        size = Size(w * 0.42f, h * 0.32f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    drawRoundRect(
        color = ink,
        topLeft = Offset(w * 0.28f, h * 0.34f),
        size = Size(w * 0.42f, h * 0.32f),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = w * 0.032f)
    )
    for (f in 0..3) {
        val fx = w * (0.35f + f * 0.07f)
        drawRoundRect(
            color = ink,
            topLeft = Offset(fx, h * 0.55f),
            size = Size(w * 0.06f, h * 0.12f),
            cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
            style = Stroke(width = w * 0.02f)
        )
    }
    // Thumb clasp
    drawRoundRect(
        color = ink,
        topLeft = Offset(w * 0.43f, h * 0.36f),
        size = Size(w * 0.10f, h * 0.16f),
        cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
        style = Stroke(width = w * 0.024f)
    )
}

private fun DrawScope.drawSteamingBowl(w: Float, h: Float, paper: Color, ink: Color) {
    drawCircle(paper, radius = w * 0.29f, center = Offset(w * 0.50f, h * 0.56f))
    // Bowl body
    val bowl = Path().apply {
        moveTo(w * 0.24f, h * 0.54f)
        lineTo(w * 0.76f, h * 0.54f)
        quadraticTo(w * 0.74f, h * 0.84f, w * 0.50f, h * 0.86f)
        quadraticTo(w * 0.26f, h * 0.84f, w * 0.24f, h * 0.54f)
        close()
    }
    drawPath(bowl, color = ink)
    drawRect(ink, Offset(w * 0.39f, h * 0.84f), Size(w * 0.22f, h * 0.06f))
    // Carved floral band on bowl
    drawLine(paper, Offset(w * 0.27f, h * 0.62f), Offset(w * 0.73f, h * 0.62f), strokeWidth = 3f)
    for (i in 0..4) {
        drawCircle(paper, radius = w * 0.018f, center = Offset(w * (0.34f + i * 0.08f), h * 0.70f))
    }
    // Chopsticks
    drawLine(ink, Offset(w * 0.44f, h * 0.53f), Offset(w * 0.78f, h * 0.30f), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
    drawLine(ink, Offset(w * 0.48f, h * 0.53f), Offset(w * 0.82f, h * 0.36f), strokeWidth = w * 0.02f, cap = StrokeCap.Round)
    // Rising steam ribbons
    for (s in listOf(0.36f, 0.50f, 0.62f)) {
        val steam = Path().apply {
            moveTo(w * s, h * 0.48f)
            cubicTo(w * (s - 0.06f), h * 0.38f, w * (s + 0.06f), h * 0.28f, w * s, h * 0.16f)
        }
        drawPath(steam, color = ink, style = Stroke(width = w * 0.022f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawLanternMoon(w: Float, h: Float, paper: Color, ink: Color) {
    // Full moon cutout
    drawCircle(paper, radius = w * 0.22f, center = Offset(w * 0.68f, h * 0.34f))
    // Hanging branch
    drawLine(ink, Offset(w * 0.06f, h * 0.16f), Offset(w * 0.65f, h * 0.22f), strokeWidth = w * 0.03f, cap = StrokeCap.Round)
    // Lantern string + body
    drawLine(ink, Offset(w * 0.36f, h * 0.19f), Offset(w * 0.36f, h * 0.34f), strokeWidth = 3f)
    drawOval(paper, topLeft = Offset(w * 0.20f, h * 0.32f), size = Size(w * 0.32f, h * 0.42f))
    drawOval(ink, topLeft = Offset(w * 0.22f, h * 0.34f), size = Size(w * 0.28f, h * 0.38f))
    // Carved lantern ribs
    for (rib in listOf(0.42f, 0.53f, 0.64f)) {
        drawLine(paper, Offset(w * 0.24f, h * rib), Offset(w * 0.48f, h * rib), strokeWidth = 2.5f)
    }
    drawRect(ink, Offset(w * 0.31f, h * 0.31f), Size(w * 0.10f, h * 0.04f))
    drawRect(ink, Offset(w * 0.31f, h * 0.71f), Size(w * 0.10f, h * 0.04f))
    // Tassel
    drawLine(ink, Offset(w * 0.36f, h * 0.75f), Offset(w * 0.36f, h * 0.90f), strokeWidth = w * 0.024f)
}

private fun DrawScope.drawLotusNature(w: Float, h: Float, paper: Color, ink: Color) {
    drawCircle(paper, radius = w * 0.29f, center = Offset(w * 0.50f, h * 0.54f))
    // Stem & pad
    drawLine(ink, Offset(w * 0.50f, h * 0.68f), Offset(w * 0.50f, h * 0.92f), strokeWidth = w * 0.03f)
    drawOval(ink, topLeft = Offset(w * 0.22f, h * 0.80f), size = Size(w * 0.56f, h * 0.10f))
    // Lotus petals
    for (deg in listOf(-45f, -22f, 0f, 22f, 45f)) {
        withTransform({ rotate(deg, Offset(w * 0.50f, h * 0.70f)) }) {
            val petal = Path().apply {
                moveTo(w * 0.50f, h * 0.24f)
                quadraticTo(w * 0.63f, h * 0.48f, w * 0.50f, h * 0.72f)
                quadraticTo(w * 0.37f, h * 0.48f, w * 0.50f, h * 0.24f)
                close()
            }
            drawPath(petal, color = ink)
            drawPath(petal, color = paper, style = Stroke(width = 3f))
        }
    }
}

private fun DrawScope.drawBirthdayCake(w: Float, h: Float, paper: Color, ink: Color) {
    drawRoundRect(paper, Offset(w * 0.18f, h * 0.20f), Size(w * 0.64f, h * 0.70f), CornerRadius(w * 0.08f, w * 0.08f))
    // Plate
    drawRect(ink, Offset(w * 0.18f, h * 0.84f), Size(w * 0.64f, h * 0.05f))
    // Bottom & top cake tiers
    drawRect(ink, Offset(w * 0.24f, h * 0.62f), Size(w * 0.52f, h * 0.21f))
    drawRect(ink, Offset(w * 0.31f, h * 0.42f), Size(w * 0.38f, h * 0.19f))
    // Carved frosting waves
    drawLine(paper, Offset(w * 0.24f, h * 0.70f), Offset(w * 0.76f, h * 0.70f), strokeWidth = 3.5f)
    drawLine(paper, Offset(w * 0.31f, h * 0.50f), Offset(w * 0.69f, h * 0.50f), strokeWidth = 3.5f)
    // Three candles + flames
    for (cx in listOf(0.39f, 0.50f, 0.61f)) {
        drawRect(ink, Offset(w * cx - w * 0.02f, h * 0.28f), Size(w * 0.04f, h * 0.14f))
        val flame = Path().apply {
            moveTo(w * cx, h * 0.14f)
            quadraticTo(w * (cx + 0.04f), h * 0.22f, w * cx, h * 0.27f)
            quadraticTo(w * (cx - 0.04f), h * 0.22f, w * cx, h * 0.14f)
            close()
        }
        drawPath(flame, color = ink)
    }
}

private fun DrawScope.drawWeddingRings(w: Float, h: Float, paper: Color, ink: Color) {
    drawCircle(paper, radius = w * 0.30f, center = Offset(w * 0.50f, h * 0.52f))
    // Interlocked rings
    drawCircle(ink, radius = w * 0.15f, center = Offset(w * 0.41f, h * 0.52f), style = Stroke(width = w * 0.048f))
    drawCircle(ink, radius = w * 0.15f, center = Offset(w * 0.59f, h * 0.52f), style = Stroke(width = w * 0.048f))
    drawCircle(paper, radius = w * 0.15f, center = Offset(w * 0.41f, h * 0.52f), style = Stroke(width = 2.5f))
    // Heart spark above
    val cx = w * 0.50f
    val cy = h * 0.25f
    drawCircle(ink, radius = w * 0.04f, center = Offset(cx - w * 0.03f, cy))
    drawCircle(ink, radius = w * 0.04f, center = Offset(cx + w * 0.03f, cy))
    val tri = Path().apply {
        moveTo(cx - w * 0.068f, cy + h * 0.01f)
        lineTo(cx + w * 0.068f, cy + h * 0.01f)
        lineTo(cx, cy + h * 0.11f)
        close()
    }
    drawPath(tri, color = ink)
}

private fun DrawScope.drawMemorialIncense(w: Float, h: Float, paper: Color, ink: Color) {
    drawCircle(paper, radius = w * 0.29f, center = Offset(w * 0.50f, h * 0.55f))
    // Brass incense burner silhouette
    drawOval(ink, topLeft = Offset(w * 0.30f, h * 0.58f), size = Size(w * 0.40f, h * 0.24f))
    drawRect(ink, Offset(w * 0.37f, h * 0.80f), Size(w * 0.26f, h * 0.07f))
    drawLine(paper, Offset(w * 0.33f, h * 0.67f), Offset(w * 0.67f, h * 0.67f), strokeWidth = 3f)
    // Three incense sticks + curling smoke
    for (ix in listOf(0.45f, 0.50f, 0.55f)) {
        drawLine(ink, Offset(w * ix, h * 0.59f), Offset(w * ix, h * 0.38f), strokeWidth = w * 0.016f)
        val smoke = Path().apply {
            moveTo(w * ix, h * 0.36f)
            cubicTo(w * (ix - 0.05f), h * 0.28f, w * (ix + 0.05f), h * 0.20f, w * ix, h * 0.12f)
        }
        drawPath(smoke, color = ink, style = Stroke(width = 2.5f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawMilestoneFlag(w: Float, h: Float, paper: Color, ink: Color) {
    drawCircle(paper, radius = w * 0.29f, center = Offset(w * 0.50f, h * 0.52f))
    // Mountain peak + planted pennant flag
    val peak = Path().apply {
        moveTo(w * 0.18f, h * 0.88f)
        lineTo(w * 0.48f, h * 0.46f)
        lineTo(w * 0.82f, h * 0.88f)
        close()
    }
    drawPath(peak, color = ink)
    drawLine(paper, Offset(w * 0.48f, h * 0.48f), Offset(w * 0.40f, h * 0.78f), strokeWidth = 3f)
    drawLine(ink, Offset(w * 0.48f, h * 0.48f), Offset(w * 0.48f, h * 0.16f), strokeWidth = w * 0.025f)
    val flag = Path().apply {
        moveTo(w * 0.48f, h * 0.16f)
        lineTo(w * 0.76f, h * 0.25f)
        lineTo(w * 0.48f, h * 0.35f)
        close()
    }
    drawPath(flag, color = ink)
}

private fun DrawScope.drawSunsetBench(w: Float, h: Float, paper: Color, ink: Color) {
    drawCircle(paper, radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.56f))
    drawRect(ink, Offset(w * 0.22f, h * 0.54f), Size(w * 0.56f, h * 0.08f))
    drawRect(ink, Offset(w * 0.20f, h * 0.66f), Size(w * 0.60f, h * 0.07f))
    drawLine(ink, Offset(w * 0.26f, h * 0.54f), Offset(w * 0.26f, h * 0.88f), strokeWidth = w * 0.03f)
    drawLine(ink, Offset(w * 0.74f, h * 0.54f), Offset(w * 0.74f, h * 0.88f), strokeWidth = w * 0.03f)
    drawLine(paper, Offset(w * 0.24f, h * 0.58f), Offset(w * 0.76f, h * 0.58f), strokeWidth = 2.5f)
}

private fun DrawScope.drawContractSeal(w: Float, h: Float, paper: Color, ink: Color) {
    drawRoundRect(paper, Offset(w * 0.22f, h * 0.16f), Size(w * 0.56f, h * 0.68f), CornerRadius(w * 0.04f, w * 0.04f))
    drawRoundRect(ink, Offset(w * 0.24f, h * 0.18f), Size(w * 0.52f, h * 0.64f), CornerRadius(w * 0.03f, w * 0.03f), style = Stroke(w * 0.03f))
    for (i in 0..3) {
        val y = h * (0.28f + i * 0.10f)
        drawLine(ink, Offset(w * 0.32f, y), Offset(w * 0.68f, y), strokeWidth = w * 0.025f)
    }
    drawCircle(ink, radius = w * 0.09f, center = Offset(w * 0.60f, h * 0.70f))
    drawCircle(paper, radius = w * 0.04f, center = Offset(w * 0.60f, h * 0.70f), style = Stroke(2.5f))
}

private fun DrawScope.drawDebtCoins(w: Float, h: Float, paper: Color, ink: Color) {
    drawCircle(paper, radius = w * 0.28f, center = Offset(w * 0.50f, h * 0.54f))
    for (i in 0..2) {
        val cy = h * (0.68f - i * 0.13f)
        drawOval(ink, Offset(w * 0.28f, cy), Size(w * 0.44f, h * 0.14f))
        drawOval(paper, Offset(w * 0.30f, cy + h * 0.02f), Size(w * 0.40f, h * 0.10f), style = Stroke(2.5f))
    }
}

private fun DrawScope.drawGraduationCap(w: Float, h: Float, paper: Color, ink: Color) {
    drawCircle(paper, radius = w * 0.29f, center = Offset(w * 0.50f, h * 0.52f))
    val topDiamond = Path().apply {
        moveTo(w * 0.50f, h * 0.26f)
        lineTo(w * 0.84f, h * 0.46f)
        lineTo(w * 0.50f, h * 0.64f)
        lineTo(w * 0.16f, h * 0.46f)
        close()
    }
    drawPath(topDiamond, color = ink)
    drawRect(ink, Offset(w * 0.32f, h * 0.56f), Size(w * 0.36f, h * 0.20f))
    drawLine(paper, Offset(w * 0.32f, h * 0.60f), Offset(w * 0.68f, h * 0.60f), strokeWidth = 3f)
    drawLine(ink, Offset(w * 0.80f, h * 0.48f), Offset(w * 0.80f, h * 0.76f), strokeWidth = w * 0.024f)
}

private fun DrawScope.drawSealedEnvelope(w: Float, h: Float, paper: Color, ink: Color) {
    drawRoundRect(paper, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.52f), CornerRadius(w * 0.04f, w * 0.04f))
    drawRect(ink, Offset(w * 0.16f, h * 0.26f), Size(w * 0.68f, h * 0.48f), style = Stroke(w * 0.032f))
    drawLine(ink, Offset(w * 0.16f, h * 0.26f), Offset(w * 0.50f, h * 0.54f), strokeWidth = w * 0.03f)
    drawLine(ink, Offset(w * 0.84f, h * 0.26f), Offset(w * 0.50f, h * 0.54f), strokeWidth = w * 0.03f)
    drawCircle(ink, radius = w * 0.07f, center = Offset(w * 0.50f, h * 0.54f))
    drawCircle(paper, radius = w * 0.03f, center = Offset(w * 0.50f, h * 0.54f))
}
