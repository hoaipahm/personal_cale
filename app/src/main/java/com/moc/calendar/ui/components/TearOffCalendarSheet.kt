package com.moc.calendar.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.data.settings.AppLanguage
import com.moc.calendar.domain.astronomy.SolarTimes
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.domain.holiday.HolidayItem
import com.moc.calendar.domain.lunar.LunarDate
import com.moc.calendar.domain.lunar.SolarTermInfo
import com.moc.calendar.domain.world.CountryInfo
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import com.moc.calendar.ui.theme.MocTypography
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.WeekFields
import kotlin.random.Random

@Immutable
data class TearSheetData(
    val date: LocalDate,
    val lunarDate: LunarDate,
    val solarTerm: SolarTermInfo,
    val solarTimes: SolarTimes,
    val events: List<MocEvent>,
    val holidays: List<HolidayItem>,
    val country: CountryInfo,
    val isToday: Boolean
)

/**
 * Soviet-era two-color linocut tear-off wall calendar page with interactive
 * drag-to-tear physics, sound, haptics, flip-back, CJK numeral toggle, and 7-language support.
 */
@Composable
fun TearOffCalendarHero(
    currentSheet: TearSheetData,
    nextSheet: TearSheetData,
    vi: Boolean,
    reduceMotion: Boolean,
    onTearToNextDay: () -> Unit,
    onFlipToPrevDay: () -> Unit,
    onJumpToToday: () -> Unit,
    onPlayTearSound: () -> Unit,
    onSheetTapped: () -> Unit,
    modifier: Modifier = Modifier,
    useCjkNumerals: Boolean = false
) {
    val colors = LocalMocColors.current
    val language = LocalMocLanguage.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var dragY by remember { mutableFloatStateOf(0f) }
    var isAnimatingTear by remember { mutableStateOf(false) }

    val animTranslateY = remember { Animatable(0f) }
    val animRotateZ = remember { Animatable(0f) }
    val animAlpha = remember { Animatable(1f) }
    val settleScale = remember { Animatable(1f) }

    fun triggerTearForward() {
        if (isAnimatingTear) return
        onPlayTearSound()
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        if (reduceMotion) {
            dragY = 0f
            onTearToNextDay()
            return
        }

        scope.launch {
            isAnimatingTear = true
            launch {
                animTranslateY.animateTo(-90f, tween(85, easing = FastOutLinearInEasing))
                animTranslateY.animateTo(920f, tween(290, easing = FastOutLinearInEasing))
            }
            launch {
                animRotateZ.animateTo(16f, tween(340))
            }
            launch {
                animAlpha.animateTo(0.85f, tween(320))
            }
            kotlinx.coroutines.delay(310)
            onTearToNextDay()
            dragY = 0f
            animTranslateY.snapTo(0f)
            animRotateZ.snapTo(0f)
            animAlpha.snapTo(1f)
            settleScale.snapTo(0.96f)
            settleScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f)
            )
            isAnimatingTear = false
        }
    }

    fun triggerFlipBack() {
        if (isAnimatingTear) return
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        if (reduceMotion) {
            onFlipToPrevDay()
            return
        }
        scope.launch {
            isAnimatingTear = true
            onFlipToPrevDay()
            animTranslateY.snapTo(420f)
            animRotateZ.snapTo(-10f)
            launch {
                animTranslateY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 460f))
            }
            launch {
                animRotateZ.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 460f))
            }
            kotlinx.coroutines.delay(240)
            isAnimatingTear = false
        }
    }

    val effectiveOffsetY = if (isAnimatingTear) animTranslateY.value else dragY * 0.65f
    val ripProgress = if (isAnimatingTear) 1f else ((-dragY) / 180f).coerceIn(0f, 1f)
    val liveRotate = if (isAnimatingTear) animRotateZ.value else (dragY / 45f).coerceIn(-6f, 3f)

    val underScale by animateFloatAsState(
        targetValue = (0.97f + 0.03f * ripProgress) * settleScale.value,
        animationSpec = spring(stiffness = 500f),
        label = "underSheetScale"
    )

    val a11yDate = LunarLocalization.formatDateByLanguage(currentSheet.date, language)
    val a11yLunar = LunarLocalization.lunarFullAnnouncement(currentSheet.lunarDate, language)
    val a11yPrefix = if (currentSheet.isToday) stringResource(R.string.sheet_stamp_today) else currentSheet.country.displayName(language)
    val sheetAnnounce = stringResource(R.string.sheet_a11y_announce, a11yPrefix, a11yDate, a11yLunar)
    val sheetHint = stringResource(R.string.sheet_a11y_swipe_hint, sheetAnnounce)

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            MetalHangingBar(
                barColor = colors.tealHangingBar,
                borderColor = colors.ink,
                holeColor = colors.appBackground,
                ripProgress = ripProgress,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
            )

            Box(
                modifier = Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth(0.95f)
                    .aspectRatio(0.84f)
                    .graphicsLayer {
                        scaleX = underScale
                        scaleY = underScale
                    }
            ) {
                TearSheetPaperCard(
                    data = nextSheet,
                    language = language,
                    vi = vi,
                    useCjkNumerals = useCjkNumerals,
                    ripProgress = 0f,
                    onClick = {},
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .padding(top = 20.dp)
                    .fillMaxWidth(0.95f)
                    .aspectRatio(0.84f)
                    .semantics { contentDescription = sheetHint }
                    .graphicsLayer {
                        translationY = effectiveOffsetY
                        rotationZ = liveRotate
                        alpha = animAlpha.value
                    }
                    .pointerInput(currentSheet.date, reduceMotion) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                if (dragY < -115f) {
                                    triggerTearForward()
                                } else if (dragY > 120f) {
                                    dragY = 0f
                                    triggerFlipBack()
                                } else {
                                    dragY = 0f
                                }
                            },
                            onDragCancel = { dragY = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                if (!isAnimatingTear) {
                                    dragY = (dragY + dragAmount).coerceIn(-340f, 150f)
                                }
                            }
                        )
                    }
            ) {
                TearSheetPaperCard(
                    data = currentSheet,
                    language = language,
                    vi = vi,
                    useCjkNumerals = useCjkNumerals,
                    ripProgress = ripProgress,
                    onClick = onSheetTapped,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BrutalistButton(
                text = stringResource(R.string.sheet_btn_prev),
                onClick = { triggerFlipBack() },
                containerColor = colors.cardPaper,
                contentColor = colors.ink,
                shadowColor = colors.ink,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = null,
                        tint = colors.ink,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )
            if (!currentSheet.isToday) {
                BrutalistButton(
                    text = stringResource(R.string.sheet_btn_today),
                    onClick = onJumpToToday,
                    containerColor = colors.dustBlue,
                    contentColor = colors.ink,
                    shadowColor = colors.ink,
                    reduceMotion = reduceMotion,
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Today,
                            contentDescription = null,
                            tint = colors.ink,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
            BrutalistButton(
                text = stringResource(R.string.sheet_btn_tear),
                onClick = { triggerTearForward() },
                containerColor = colors.mustard,
                contentColor = colors.ink,
                shadowColor = colors.brickRed,
                reduceMotion = reduceMotion,
                modifier = Modifier.weight(1f),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.ContentCut,
                        contentDescription = null,
                        tint = colors.ink,
                        modifier = Modifier.size(15.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun MetalHangingBar(
    barColor: Color,
    borderColor: Color,
    holeColor: Color,
    ripProgress: Float,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = borderColor,
            topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
            size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = barColor,
            topLeft = Offset.Zero,
            size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
        )
        drawRoundRect(
            color = borderColor,
            topLeft = Offset.Zero,
            size = Size(w - 4.dp.toPx(), h - 4.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            style = Stroke(width = 2.dp.toPx())
        )
        val holeY = (h - 4.dp.toPx()) * 0.48f
        val r = 5.dp.toPx()
        for (hx in listOf(w * 0.25f, w * 0.75f)) {
            drawCircle(color = holeColor, radius = r, center = Offset(hx, holeY))
            drawCircle(
                color = borderColor,
                radius = r,
                center = Offset(hx, holeY),
                style = Stroke(width = 2.dp.toPx())
            )
        }
        if (ripProgress > 0.02f) {
            val ripEndX = w * ripProgress.coerceIn(0f, 1f)
            drawLine(
                color = holeColor,
                start = Offset(6.dp.toPx(), h - 4.dp.toPx()),
                end = Offset(ripEndX, h - 4.dp.toPx()),
                strokeWidth = 3.dp.toPx()
            )
        }
    }
}

@Composable
private fun TearSheetPaperCard(
    data: TearSheetData,
    language: AppLanguage,
    vi: Boolean,
    useCjkNumerals: Boolean,
    ripProgress: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val daySeed = data.date.year * 372 + data.date.dayOfYear
    val primaryEvent = data.events.firstOrNull { !it.isCanceled } ?: data.events.firstOrNull()
    val allEventsCanceled = data.events.isNotEmpty() && data.events.all { it.isCanceled }
    val primaryHoliday = data.holidays.firstOrNull()

    val customMotif = primaryEvent?.customMotifName?.let { name ->
        runCatching { LinocutMotif.valueOf(name) }.getOrNull()
    }
    val motif = customMotif ?: LinocutMotif.selectForDay(
        dayOfYear = data.date.dayOfYear,
        primaryEventTag = primaryEvent?.tag,
        isHoliday = primaryHoliday != null,
        primaryEventType = primaryEvent?.eventType
    )

    val stains = remember(daySeed) {
        val rng = Random(daySeed)
        List(7) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.08f + rng.nextFloat() * 0.16f)
        }
    }
    val grainDots = remember(daySeed) {
        val rng = Random(daySeed + 19)
        List(75) { Offset(rng.nextFloat(), rng.nextFloat()) }
    }

    val (weekdayName, monthLabel) = remember(data.date, language) {
        LunarLocalization.formatWeekdayAndMonth(data.date, language)
    }

    val headlineSubtitle = when {
        primaryEvent != null -> primaryEvent.title.uppercase(language.toLocale())
        primaryHoliday != null -> (if (vi) primaryHoliday.localName else primaryHoliday.englishName).uppercase(language.toLocale())
        else -> "$weekdayName · $monthLabel"
    }

    val weekNumber = data.date.get(WeekFields.of(data.country.weekStart, 1).weekOfWeekBasedYear())
    val daysLeft = data.date.lengthOfYear() - data.date.dayOfYear
    val solarTermLabel = LunarLocalization.solarTermName(data.solarTerm, language)
    val lunarShortLabel = LunarLocalization.lunarShort(data.lunarDate, language)
    val canChiLabel = LunarLocalization.dayCanChi(data.lunarDate.julianDay, language)

    BrutalistCard(
        modifier = modifier,
        containerColor = colors.sheetPaper,
        shadowColor = colors.ink,
        borderColor = colors.ink,
        borderWidth = 2.dp,
        shadowOffset = 5.dp,
        cornerRadius = 3.dp,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize().clipToBounds()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                stains.forEachIndexed { idx, (nx, ny, rRatio) ->
                    val cx = if (idx < 2) w * 0.08f else if (idx == 2) w * 0.92f else w * nx
                    val cy = if (idx < 2) h * 0.92f else if (idx == 2) h * 0.85f else h * ny
                    drawCircle(
                        color = colors.sheetStain.copy(alpha = 0.42f),
                        radius = w * rRatio,
                        center = Offset(cx, cy)
                    )
                }

                grainDots.forEachIndexed { idx, pt ->
                    drawCircle(
                        color = if (idx % 3 == 0) colors.ink.copy(alpha = 0.08f) else colors.sheetStain.copy(alpha = 0.55f),
                        radius = 1.2.dp.toPx(),
                        center = Offset(w * pt.x, h * pt.y)
                    )
                }

                withTransform({ rotate(-3f, Offset(w * 0.5f, 10f)) }) {
                    drawRect(
                        color = Color(0xAAFFF4D2),
                        topLeft = Offset(w * 0.42f, -2f),
                        size = Size(w * 0.16f, 12.dp.toPx())
                    )
                    drawRect(
                        color = colors.ink.copy(alpha = 0.35f),
                        topLeft = Offset(w * 0.42f, -2f),
                        size = Size(w * 0.16f, 12.dp.toPx()),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                val curlSize = 22.dp.toPx()
                val curlUnder = Path().apply {
                    moveTo(w - curlSize, 0f)
                    lineTo(w, 0f)
                    lineTo(w, curlSize)
                    close()
                }
                drawPath(curlUnder, color = colors.appBackground)
                val curlFlap = Path().apply {
                    moveTo(w - curlSize, 0f)
                    lineTo(w - curlSize * 0.88f, curlSize * 0.88f)
                    lineTo(w, curlSize)
                    close()
                }
                drawPath(curlFlap, color = colors.sheetStain)
                drawPath(curlFlap, color = colors.ink, style = Stroke(width = 1.5.dp.toPx()))

                val tearSteps = 22
                val stepW = w / tearSteps
                for (i in 0 until tearSteps) {
                    val x = i * stepW + stepW * 0.25f
                    val isTorn = (i.toFloat() / tearSteps) < ripProgress
                    drawCircle(
                        color = if (isTorn) colors.redOrangeInk else colors.ink.copy(alpha = 0.45f),
                        radius = if (isTorn) 2.2.dp.toPx() else 1.4.dp.toPx(),
                        center = Offset(x, 6.dp.toPx())
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 1. ~50% Linocut Illustration Panel + Stamp Overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.50f)
                ) {
                    LinocutIllustrationPanel(
                        motif = motif,
                        seed = daySeed,
                        paperColor = colors.sheetPaper,
                        redInk = colors.redOrangeInk,
                        redThinInk = colors.redOrangeThin,
                        darkInk = colors.ink,
                        isCrossedOut = allEventsCanceled,
                        modifier = Modifier.fillMaxSize()
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (data.isToday) {
                            RubberStampBadge(
                                text = stringResource(R.string.sheet_stamp_today),
                                stampColor = colors.redOrangeInk,
                                rotationDegrees = -5f
                            )
                        }
                        if (data.lunarDate.day == 1 || data.lunarDate.day == 15) {
                            RubberStampBadge(
                                text = if (data.lunarDate.day == 1) {
                                    stringResource(R.string.sheet_stamp_lunar_first)
                                } else {
                                    stringResource(R.string.sheet_stamp_full_moon)
                                },
                                stampColor = colors.ink,
                                rotationDegrees = 3f
                            )
                        }
                    }

                    if (primaryHoliday != null) {
                        RubberStampBadge(
                            text = stringResource(R.string.sheet_stamp_holiday),
                            stampColor = colors.redOrangeInk,
                            rotationDegrees = -6f,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))

                // 2. ~13% Day / Holiday / Event Name in Typewriter Monospace
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.13f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = headlineSubtitle,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black
                        ),
                        color = if (primaryHoliday != null || primaryEvent != null) {
                            colors.redOrangeInk
                        } else {
                            colors.ink
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    val metaLine = if (primaryEvent != null || primaryHoliday != null) {
                        "$weekdayName · ${data.country.code} · $monthLabel"
                    } else {
                        "${data.country.displayName(language).uppercase(language.toLocale())} · $lunarShortLabel"
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                        color = colors.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // 3. ~37% HUGE Worn Day Number flanked by clean monospace columns
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.37f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left column: Sunrise, Sunset, Day Length, Solar Term
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        SheetMonoDataRow(stringResource(R.string.sheet_label_sunrise), data.solarTimes.sunriseFormatted, colors.ink)
                        SheetMonoDataRow(stringResource(R.string.sheet_label_sunset), data.solarTimes.sunsetFormatted, colors.ink)
                        SheetMonoDataRow(stringResource(R.string.sheet_label_day_len), data.solarTimes.dayLengthFormatted, colors.inkMuted)
                        Text(
                            text = solarTermLabel.uppercase(language.toLocale()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.redOrangeInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // Center: Huge worn speckled stencil (or optional CJK) day number
                    Box(
                        modifier = Modifier
                            .weight(1.25f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        val dayStr = LunarLocalization.formatDayNumberForSheet(
                            day = data.date.dayOfMonth,
                            lang = language,
                            useCjkNumerals = useCjkNumerals
                        )
                        val isCjkGlyph = useCjkNumerals &&
                            (language == AppLanguage.JA || language == AppLanguage.ZH_HANS || language == AppLanguage.ZH_HANT)
                        WornStencilDayNumber(
                            dayText = dayStr,
                            isCjkGlyph = isCjkGlyph,
                            language = language,
                            seed = daySeed,
                            inkColor = if (data.date.dayOfWeek in data.country.weekendDays || primaryHoliday != null) {
                                colors.redOrangeInk
                            } else {
                                colors.ink
                            },
                            paperColor = colors.sheetPaper
                        )
                    }

                    // Right column: Lunar date, Can Chi, Week number, Days left
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        SheetMonoDataRow(stringResource(R.string.sheet_label_lunar), lunarShortLabel, colors.redOrangeInk)
                        Text(
                            text = canChiLabel.uppercase(language.toLocale()),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        SheetMonoDataRow(stringResource(R.string.sheet_label_week), "%02d".format(weekNumber), colors.inkMuted)
                        SheetMonoDataRow(stringResource(R.string.sheet_label_days_left), "${daysLeft}D", colors.inkMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetMonoDataRow(
    label: String,
    value: String,
    color: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold
            ),
            color = color.copy(alpha = 0.72f),
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Black
            ),
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun WornStencilDayNumber(
    dayText: String,
    isCjkGlyph: Boolean,
    language: AppLanguage,
    seed: Int,
    inkColor: Color,
    paperColor: Color
) {
    val speckles = remember(seed) {
        val rng = Random(seed * 43 + 5)
        List(95) {
            Triple(rng.nextFloat(), rng.nextFloat(), 0.8f + rng.nextFloat() * 2.2f)
        }
    }
    val fontFamily = when {
        isCjkGlyph && language == AppLanguage.JA -> MocTypography.NotoSerifJpFont
        isCjkGlyph -> MocTypography.NotoSerifScFont
        else -> MocTypography.StencilDigitsFont
    }
    val fontSize = when {
        dayText.length >= 3 -> 44.sp
        isCjkGlyph -> 58.sp
        else -> 72.sp
    }

    Box(contentAlignment = Alignment.Center) {
        Text(
            text = dayText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = fontFamily,
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.Black,
                letterSpacing = if (isCjkGlyph) (-2).sp else (-3).sp
            ),
            color = paperColor.copy(alpha = 0.35f),
            modifier = Modifier.graphicsLayer {
                translationX = 2f
                translationY = 2f
            },
            maxLines = 1
        )
        Text(
            text = dayText,
            style = MaterialTheme.typography.displayLarge.copy(
                fontFamily = fontFamily,
                fontSize = fontSize,
                lineHeight = fontSize,
                fontWeight = FontWeight.Black,
                letterSpacing = if (isCjkGlyph) (-2).sp else (-3).sp
            ),
            color = inkColor,
            maxLines = 1
        )
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            speckles.forEach { (nx, ny, r) ->
                drawCircle(
                    color = paperColor.copy(alpha = 0.72f),
                    radius = r.dp.toPx() * 0.6f,
                    center = Offset(w * (0.12f + nx * 0.76f), h * (0.15f + ny * 0.70f))
                )
            }
            if (!isCjkGlyph) {
                drawLine(
                    color = paperColor.copy(alpha = 0.55f),
                    start = Offset(w * 0.10f, h * 0.52f),
                    end = Offset(w * 0.90f, h * 0.52f),
                    strokeWidth = 1.6.dp.toPx(),
                    cap = StrokeCap.Butt
                )
            }
        }
    }
}
