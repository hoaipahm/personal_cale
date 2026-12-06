package com.moc.calendar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.StrikethroughS
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.domain.event.EventCalendarType
import com.moc.calendar.domain.event.EventTag
import com.moc.calendar.domain.event.EventType
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.CanceledEventText
import com.moc.calendar.ui.components.PerforatedTicketDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import java.time.LocalDate

private enum class TimeScopeFilter { ALL, UPCOMING, PAST }

@Composable
fun EventsScreen(
    state: MocUiState,
    reduceMotion: Boolean,
    lastDeletedEvent: MocEvent? = null,
    onCreateEvent: () -> Unit,
    onEditEvent: (MocEvent) -> Unit,
    onToggleCanceled: (MocEvent) -> Unit,
    onDeleteEvent: (MocEvent) -> Unit,
    onUndoDelete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val vi = state.vi
    val today = LocalDate.now()

    var searchQuery by remember { mutableStateOf("") }
    var scopeFilter by remember { mutableStateOf(TimeScopeFilter.ALL) }
    var tagFilter by remember { mutableStateOf<EventTag?>(null) }
    var typeFilter by remember { mutableStateOf<EventType?>(null) }
    var monthFilter by remember { mutableIntStateOf(0) }

    val filteredEvents = remember(state.events, searchQuery, scopeFilter, tagFilter, typeFilter, monthFilter, today) {
        state.events.filter { evt ->
            val matchesQuery = searchQuery.isBlank() ||
                evt.title.contains(searchQuery, ignoreCase = true) ||
                evt.note.contains(searchQuery, ignoreCase = true)
            val matchesTag = tagFilter == null || evt.tag == tagFilter
            val matchesType = typeFilter == null || evt.eventType == typeFilter
            val nextOcc = evt.nextOccurrence(today)
            val matchesMonth = monthFilter == 0 || nextOcc?.monthValue == monthFilter || evt.month == monthFilter
            val matchesScope = when (scopeFilter) {
                TimeScopeFilter.ALL -> true
                TimeScopeFilter.UPCOMING -> nextOcc != null && !evt.isCanceled
                TimeScopeFilter.PAST -> nextOcc == null || evt.isCanceled
            }
            matchesQuery && matchesTag && matchesType && matchesMonth && matchesScope
        }
    }

    val alternatingCardColors = listOf(colors.cardPaper, colors.blushPink, colors.dustBlue, colors.mossTeal, colors.sheetPaper)

    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.nav_events), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                Text(
                    pluralStringResource(R.plurals.saved_events_count, filteredEvents.size, filteredEvents.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted
                )
            }
            BrutalistButton(
                text = stringResource(R.string.today_btn_add),
                onClick = onCreateEvent,
                containerColor = colors.mustard,
                shadowColor = colors.brickRed,
                reduceMotion = reduceMotion
            )
        }

        if (lastDeletedEvent != null) {
            BrutalistCard(containerColor = colors.mustard, shadowColor = colors.ink, contentPadding = PaddingValues(10.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("${lastDeletedEvent.title}", style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
                    BrutalistButton(stringResource(R.string.events_undo_delete), onUndoDelete, containerColor = colors.redOrangeInk, contentColor = Color(0xFFF7EEDA), reduceMotion = reduceMotion)
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text(stringResource(R.string.events_search_hint)) },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = colors.ink) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = colors.cardPaper,
                unfocusedContainerColor = colors.cardPaper,
                focusedBorderColor = colors.ink,
                unfocusedBorderColor = colors.ink,
                focusedTextColor = colors.ink,
                unfocusedTextColor = colors.ink
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            TimeScopeFilter.entries.forEach { scope ->
                val scopeLabel = when (scope) {
                    TimeScopeFilter.ALL -> stringResource(R.string.events_filter_all)
                    TimeScopeFilter.UPCOMING -> stringResource(R.string.events_filter_upcoming)
                    TimeScopeFilter.PAST -> stringResource(R.string.events_filter_past)
                }
                FilterStampPill(
                    text = scopeLabel,
                    selected = scopeFilter == scope,
                    selectedColor = colors.mustard,
                    onClick = { scopeFilter = scope }
                )
            }
            FilterStampPill(
                text = if (monthFilter == 0) stringResource(R.string.events_month_all) else stringResource(R.string.cal_jump_month_chip, monthFilter),
                selected = monthFilter != 0,
                selectedColor = colors.dustBlue,
                onClick = { monthFilter = (monthFilter + 1) % 13 }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterStampPill(stringResource(R.string.events_all_types), typeFilter == null, colors.mossTeal) { typeFilter = null }
            EventType.entries.forEach { tp ->
                FilterStampPill(stringResource(tp.labelRes()), typeFilter == tp, colors.blushPink) {
                    typeFilter = if (typeFilter == tp) null else tp
                }
            }
        }

        if (filteredEvents.isEmpty()) {
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink) {
                Text(stringResource(R.string.today_no_milestone), style = MaterialTheme.typography.titleMedium, color = colors.ink)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(filteredEvents, key = { _, e -> e.id }) { idx, event ->
                    val cardBg = alternatingCardColors[idx % alternatingCardColors.size]
                    val cardFg = colors.inkForContainer(cardBg)
                    val stampColor = if (colors.isDark && cardFg == colors.inkOnAccent) colors.inkOnAccent else colors.redOrangeInk
                    val nextOcc = remember(event, today) { event.nextOccurrence(today) }
                    val daysLeft = remember(event, today) { event.daysUntilNext(today) }
                    val years = remember(event, nextOcc) { nextOcc?.let { event.yearsElapsedAt(it) } }

                    BrutalistCard(
                        containerColor = cardBg,
                        shadowColor = colors.ink,
                        onClick = { onEditEvent(event) },
                        reduceMotion = reduceMotion
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    CanceledEventText(text = event.title, isCanceled = event.isCanceled, color = cardFg)
                                    Text(
                                        text = "${stringResource(event.eventType.labelRes())} · ${event.formattedOriginalDate(vi)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cardFg.copy(alpha = 0.85f)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                RubberStampBadge(
                                    text = if (event.calendarType == EventCalendarType.LUNAR) stringResource(R.string.event_badge_lunar) else stringResource(R.string.event_badge_solar),
                                    stampColor = stampColor,
                                    rotationDegrees = -3f
                                )
                            }

                            if (event.note.isNotBlank()) {
                                Text(event.note, style = MaterialTheme.typography.bodyMedium, color = cardFg, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            if (event.giftLog.isNotEmpty()) {
                                Text(
                                    stringResource(R.string.events_gifts_logged, event.giftLog.size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (colors.isDark && cardFg == colors.inkOnAccent) colors.inkOnAccent else colors.stampTeal
                                )
                            }

                            PerforatedTicketDivider(notchBackground = colors.appBackground)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = buildString {
                                        append(stringResource(event.tag.labelRes()).uppercase(lang.toLocale()))
                                        if (years != null) append(" · ${years}Y")
                                        if (daysLeft != null) append(" · ${daysLeft}D")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cardFg
                                )
                                Row {
                                    IconButton(onClick = { onToggleCanceled(event) }) { Icon(Icons.Filled.StrikethroughS, contentDescription = "Cross out", tint = cardFg) }
                                    IconButton(onClick = { onEditEvent(event) }) { Icon(Icons.Filled.Edit, contentDescription = "Edit", tint = cardFg) }
                                    IconButton(onClick = { onDeleteEvent(event) }) { Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = stampColor) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterStampPill(text: String, selected: Boolean, selectedColor: Color, onClick: () -> Unit) {
    val colors = LocalMocColors.current
    val pillBg = if (selected) selectedColor else colors.cardPaper
    val pillFg = colors.inkForContainer(pillBg)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(pillBg)
            .border(2.dp, colors.ink, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = pillFg, maxLines = 1)
    }
}
