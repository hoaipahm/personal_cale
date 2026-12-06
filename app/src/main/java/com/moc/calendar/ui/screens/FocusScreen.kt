package com.moc.calendar.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moc.calendar.R
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.MocTypography
import kotlinx.coroutines.delay

@Composable
fun FocusScreen(
    reduceMotion: Boolean,
    onCompletedChime: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    var presetMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
            if (remainingSeconds == 0) {
                running = false
                onCompletedChime()
            }
        }
    }

    val totalSeconds = (presetMinutes * 60).coerceAtLeast(1)
    val progress = 1f - (remainingSeconds.toFloat() / totalSeconds.toFloat())
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(stringResource(R.string.mod_focus), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Text(stringResource(R.string.mod_focus_desc), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
        }

        item {
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.brickRed, shadowOffset = 6.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    RubberStampBadge(
                        text = if (running) stringResource(R.string.focus_running) else stringResource(R.string.focus_ready),
                        stampColor = if (running) colors.redOrangeInk else colors.tealHangingBar
                    )

                    // Linocut Hourglass Graphic
                    Canvas(modifier = Modifier.size(140.dp)) {
                        val w = size.width
                        val h = size.height
                        val frame = Path().apply {
                            moveTo(w * 0.20f, h * 0.12f)
                            lineTo(w * 0.80f, h * 0.12f)
                            lineTo(w * 0.52f, h * 0.50f)
                            lineTo(w * 0.80f, h * 0.88f)
                            lineTo(w * 0.20f, h * 0.88f)
                            lineTo(w * 0.48f, h * 0.50f)
                            close()
                        }
                        // Top sand shrinking
                        val topRatio = (1f - progress).coerceIn(0f, 1f)
                        if (topRatio > 0.02f) {
                            val topY = h * 0.50f - (h * 0.34f * topRatio)
                            val halfW = w * 0.26f * topRatio
                            val sandTop = Path().apply {
                                moveTo(w * 0.5f - halfW, topY)
                                lineTo(w * 0.5f + halfW, topY)
                                lineTo(w * 0.5f, h * 0.49f)
                                close()
                            }
                            drawPath(sandTop, color = colors.redOrangeInk)
                        }
                        // Bottom sand growing
                        val botRatio = progress.coerceIn(0f, 1f)
                        if (botRatio > 0.02f) {
                            val topY = h * 0.87f - (h * 0.32f * botRatio)
                            val sandBot = Path().apply {
                                moveTo(w * 0.24f, h * 0.87f)
                                lineTo(w * 0.76f, h * 0.87f)
                                lineTo(w * 0.5f + w * 0.06f, topY)
                                lineTo(w * 0.5f - w * 0.06f, topY)
                                close()
                            }
                            drawPath(sandBot, color = colors.redOrangeInk)
                        }
                        drawPath(frame, color = colors.ink, style = Stroke(width = 4.dp.toPx()))
                        drawLine(colors.ink, Offset(w * 0.14f, h * 0.12f), Offset(w * 0.86f, h * 0.12f), strokeWidth = 6.dp.toPx())
                        drawLine(colors.ink, Offset(w * 0.14f, h * 0.88f), Offset(w * 0.86f, h * 0.88f), strokeWidth = 6.dp.toPx())
                    }

                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontFamily = MocTypography.StencilDigitsFont,
                            fontSize = 56.sp
                        ),
                        color = colors.ink
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(15, 25, 45).forEach { m ->
                            BrutalistButton(
                                text = "${m}m",
                                onClick = {
                                    running = false
                                    presetMinutes = m
                                    remainingSeconds = m * 60
                                },
                                containerColor = if (presetMinutes == m) colors.mustard else colors.cardPaper,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BrutalistButton(
                            text = if (running) stringResource(R.string.focus_pause) else stringResource(R.string.focus_start),
                            onClick = { running = !running },
                            containerColor = if (running) colors.blushPink else colors.mossTeal,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(if (running) Icons.Filled.Pause else Icons.Filled.PlayArrow, contentDescription = null, tint = colors.ink) }
                        )
                        BrutalistButton(
                            text = stringResource(R.string.focus_reset),
                            onClick = {
                                running = false
                                remainingSeconds = presetMinutes * 60
                            },
                            containerColor = colors.cardPaper,
                            reduceMotion = reduceMotion,
                            leadingIcon = { Icon(Icons.Filled.Refresh, contentDescription = null, tint = colors.ink) }
                        )
                    }
                }
            }
        }
    }
}
