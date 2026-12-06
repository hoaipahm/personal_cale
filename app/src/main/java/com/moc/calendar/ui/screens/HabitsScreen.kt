package com.moc.calendar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.data.local.HabitCheckinEntity
import com.moc.calendar.data.local.HabitEntity
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors
import java.time.YearMonth

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HabitsScreen(
    habits: List<HabitEntity>,
    monthCheckins: List<HabitCheckinEntity>,
    reduceMotion: Boolean,
    onCreateHabit: (String) -> Unit,
    onToggleCheckin: (Long, String) -> Unit,
    onDeleteHabit: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val ym = remember { YearMonth.now() }
    val days = remember(ym) { (1..ym.lengthOfMonth()).map { ym.atDay(it) } }
    var newHabitTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.mod_habits), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Text(stringResource(R.string.mod_habits_desc), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
        }

        item {
            BrutalistCard(containerColor = colors.cardPaper, shadowColor = colors.ink) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = newHabitTitle,
                        onValueChange = { newHabitTitle = it },
                        label = { Text(stringResource(R.string.habits_new_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    BrutalistButton(
                        text = stringResource(R.string.today_btn_add),
                        onClick = {
                            if (newHabitTitle.isNotBlank()) {
                                onCreateHabit(newHabitTitle.trim())
                                newHabitTitle = ""
                            }
                        },
                        containerColor = colors.mustard,
                        reduceMotion = reduceMotion,
                        leadingIcon = { Icon(Icons.Filled.Add, contentDescription = null, tint = colors.ink) }
                    )
                }
            }
        }

        itemsIndexed(habits, key = { _, h -> h.id }) { idx, habit ->
            val checkedDates = remember(monthCheckins, habit.id) {
                monthCheckins.filter { it.habitId == habit.id }.map { it.dateIso }.toSet()
            }
            BrutalistCard(
                containerColor = if (idx % 2 == 0) colors.sheetPaper else colors.mossTeal.copy(alpha = 0.35f),
                shadowColor = colors.ink
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(habit.title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                            Text("${checkedDates.size} / ${days.size}", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                        }
                        RubberStampBadge("${checkedDates.size}D", stampColor = colors.redOrangeInk)
                        IconButton(onClick = { onDeleteHabit(habit.id) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.redOrangeInk)
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        days.forEach { d ->
                            val iso = d.toString()
                            val stamped = iso in checkedDates
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(if (stamped) colors.redOrangeInk.copy(alpha = 0.16f) else colors.cardPaper)
                                    .border(1.5.dp, if (stamped) colors.redOrangeInk else colors.ink, RoundedCornerShape(3.dp))
                                    .clickable { onToggleCheckin(habit.id, iso) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (stamped) {
                                    Icon(
                                        Icons.Filled.Check,
                                        contentDescription = "Stamped $iso",
                                        tint = colors.redOrangeInk,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .graphicsLayer { rotationZ = -6f }
                                    )
                                } else {
                                    Text(
                                        text = d.dayOfMonth.toString(),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = colors.ink
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
