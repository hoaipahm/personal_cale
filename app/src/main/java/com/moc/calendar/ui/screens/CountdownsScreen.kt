package com.moc.calendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.domain.counter.CounterDisplayMode
import com.moc.calendar.domain.counter.MocCounter
import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import com.moc.calendar.ui.theme.MocTypography
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.PerforatedTicketDivider
import com.moc.calendar.ui.components.RubberStampBadge
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun CountdownsScreen(
    counters: List<MocCounter>,
    reduceMotion: Boolean,
    onSaveCounter: (MocCounter) -> Unit,
    onDeleteCounter: (Long) -> Unit,
    onPinWidget: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val today = LocalDate.now()
    var showCreate by remember { mutableStateOf(false) }

    val cardPalette = listOf(colors.mustard, colors.blushPink, colors.mossTeal, colors.dustBlue, colors.sheetPaper)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.mod_countdowns),
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.ink
                    )
                    Text(
                        text = stringResource(R.string.mod_countdowns_desc),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.inkMuted
                    )
                }
                Spacer(Modifier.width(8.dp))
                BrutalistButton(
                    text = stringResource(R.string.today_btn_add),
                    onClick = { showCreate = true },
                    containerColor = colors.mustard,
                    shadowColor = colors.brickRed,
                    reduceMotion = reduceMotion,
                    leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = colors.ink) }
                )
            }
        }

        if (counters.isEmpty()) {
            item {
                BrutalistCard(containerColor = colors.cardPaper, shadowColor = colors.ink) {
                    Text(
                        text = stringResource(R.string.counters_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.inkMuted
                    )
                }
            }
        } else {
            itemsIndexed(counters, key = { _, c -> c.id }) { idx, counter ->
                val bg = cardPalette[idx % cardPalette.size]
                val delta = counter.signedDayDelta(today)
                val (v1, v2, v3) = counter.formatValue(today)
                val matchedMilestone = counter.matchedRoundMilestone(today)
                val nextMilestone = counter.nextRoundMilestone(today)

                val bigDisplay = when (counter.displayMode) {
                    CounterDisplayMode.DAYS -> "${abs(delta)}d"
                    CounterDisplayMode.WEEKS_DAYS -> "${v1}w ${v2}d"
                    CounterDisplayMode.YEARS_MONTHS_DAYS -> "${v1}y ${v2}m ${v3}d"
                }

                BrutalistCard(containerColor = bg, shadowColor = colors.ink) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                RubberStampBadge(
                                    text = if (counter.isCountUp) stringResource(R.string.counters_up) else stringResource(R.string.counters_down),
                                    stampColor = colors.redOrangeInk,
                                    rotationDegrees = -2f
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = counter.title,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.ink
                                )
                                Text(
                                    text = LunarLocalization.formatDateByLanguage(counter.anchorDate, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.ink.copy(alpha = 0.8f)
                                )
                            }
                            Text(
                                text = bigDisplay,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontFamily = MocTypography.StencilDigitsFont,
                                    fontSize = 30.sp
                                ),
                                color = colors.ink
                            )
                        }

                        if (matchedMilestone != null) {
                            RubberStampBadge(
                                text = stringResource(R.string.counters_milestone_hit, matchedMilestone),
                                stampColor = colors.redOrangeInk
                            )
                        } else if (nextMilestone != null) {
                            Text(
                                text = stringResource(R.string.counters_next_milestone, nextMilestone.first, nextMilestone.second),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.ink
                            )
                        }

                        PerforatedTicketDivider(notchBackground = colors.appBackground)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                CounterDisplayMode.entries.forEach { mode ->
                                    val label = when (mode) {
                                        CounterDisplayMode.DAYS -> "D"
                                        CounterDisplayMode.WEEKS_DAYS -> "W+D"
                                        CounterDisplayMode.YEARS_MONTHS_DAYS -> "Y+M+D"
                                    }
                                    BrutalistButton(
                                        text = label,
                                        onClick = { onSaveCounter(counter.copy(displayMode = mode)) },
                                        containerColor = if (counter.displayMode == mode) colors.ink else colors.sheetPaper,
                                        contentColor = if (counter.displayMode == mode) colors.sheetPaper else colors.ink,
                                        reduceMotion = reduceMotion
                                    )
                                }
                            }
                            Row {
                                IconButton(onClick = { onPinWidget(counter.id) }) {
                                    Icon(
                                        Icons.Filled.PushPin,
                                        contentDescription = stringResource(R.string.counters_pin_widget),
                                        tint = if (counter.isPinnedWidget) colors.redOrangeInk else colors.ink
                                    )
                                }
                                IconButton(onClick = { onDeleteCounter(counter.id) }) {
                                    Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.redOrangeInk)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var title by remember { mutableStateOf("") }
        var isUp by remember { mutableStateOf(true) }
        var dayText by remember { mutableStateOf(today.dayOfMonth.toString()) }
        var monthText by remember { mutableStateOf(today.monthValue.toString()) }
        var yearText by remember { mutableStateOf(today.year.toString()) }
        var milestonesText by remember { mutableStateOf("100, 365, 1000, 10000") }

        Dialog(onDismissRequest = { showCreate = false }) {
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink, shadowOffset = 6.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.mod_countdowns), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.counters_title_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isUp) stringResource(R.string.counters_up) else stringResource(R.string.counters_down),
                            style = MaterialTheme.typography.titleMedium,
                            color = colors.ink
                        )
                        Switch(checked = isUp, onCheckedChange = { isUp = it })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(value = dayText, onValueChange = { dayText = it.filter(Char::isDigit).take(2) }, label = { Text("D") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = monthText, onValueChange = { monthText = it.filter(Char::isDigit).take(2) }, label = { Text("M") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(value = yearText, onValueChange = { yearText = it.filter(Char::isDigit).take(4) }, label = { Text("Y") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1.3f))
                    }
                    OutlinedTextField(
                        value = milestonesText,
                        onValueChange = { milestonesText = it },
                        label = { Text(stringResource(R.string.counters_milestones_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(stringResource(R.string.btn_back), { showCreate = false }, containerColor = colors.cardPaper, reduceMotion = reduceMotion, modifier = Modifier.weight(1f))
                        BrutalistButton(
                            stringResource(R.string.today_btn_add),
                            onClick = {
                                val d = dayText.toIntOrNull() ?: return@BrutalistButton
                                val m = monthText.toIntOrNull() ?: return@BrutalistButton
                                val y = yearText.toIntOrNull() ?: return@BrutalistButton
                                val parsed = runCatching { LocalDate.of(y.coerceIn(1900, 2100), m.coerceIn(1, 12), d.coerceIn(1, 31)) }.getOrNull()
                                if (title.isNotBlank() && parsed != null) {
                                    val ms = milestonesText.split(",").mapNotNull { it.trim().toIntOrNull() }.ifEmpty { listOf(100, 365, 1000, 10000) }
                                    onSaveCounter(
                                        MocCounter(
                                            title = title.trim(),
                                            anchorDate = parsed,
                                            calendarType = EventCalendarType.SOLAR,
                                            isCountUp = isUp,
                                            customMilestones = ms
                                        )
                                    )
                                    showCreate = false
                                }
                            },
                            containerColor = colors.mustard,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
