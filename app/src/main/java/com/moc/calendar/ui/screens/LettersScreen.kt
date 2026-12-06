package com.moc.calendar.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MarkEmailRead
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.data.local.FutureLetterEntity
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.LinocutIllustrationPanel
import com.moc.calendar.ui.components.LinocutMotif
import com.moc.calendar.ui.components.PerforatedTicketDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import java.time.LocalDate

@Composable
fun LettersScreen(
    letters: List<FutureLetterEntity>,
    reduceMotion: Boolean,
    onCreateLetter: (title: String, body: String, recipient: String, openOnDate: LocalDate) -> Unit,
    onMarkOpened: (Long) -> Unit,
    onDeleteLetter: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val today = LocalDate.now()
    var showCreate by remember { mutableStateOf(false) }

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
                    Text(stringResource(R.string.mod_letters), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                    Text(stringResource(R.string.mod_letters_desc), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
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

        if (letters.isEmpty()) {
            item {
                BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        LinocutIllustrationPanel(
                            motif = LinocutMotif.SEALED_ENVELOPE,
                            seed = 77,
                            paperColor = colors.sheetPaper,
                            redInk = colors.redOrangeInk,
                            redThinInk = colors.redOrangeThin,
                            darkInk = colors.ink,
                            modifier = Modifier.fillMaxWidth().height(120.dp)
                        )
                        Text(stringResource(R.string.letters_empty), style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                    }
                }
            }
        } else {
            itemsIndexed(letters, key = { _, l -> l.id }) { idx, letter ->
                val openDate = runCatching { LocalDate.parse(letter.openOnDateIso) }.getOrElse { today }
                val canUnseal = !openDate.isAfter(today)
                val isOpened = letter.openedAtMillis != null && canUnseal
                val bg = if (idx % 2 == 0) colors.sheetPaper else colors.blushPink

                BrutalistCard(containerColor = bg, shadowColor = colors.ink) {
                    AnimatedContent(
                        targetState = isOpened,
                        transitionSpec = {
                            if (reduceMotion) fadeIn() togetherWith fadeOut()
                            else (scaleIn(initialScale = 0.92f) + fadeIn()) togetherWith fadeOut()
                        },
                        label = "letterUnseal"
                    ) { opened ->
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(letter.title, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                                    Text(
                                        text = "${stringResource(R.string.letters_open_on)}: ${LunarLocalization.formatDateByLanguage(openDate, lang)} · ${letter.recipientName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.inkMuted
                                    )
                                }
                                RubberStampBadge(
                                    text = if (opened) stringResource(R.string.letters_opened) else stringResource(R.string.letters_sealed),
                                    stampColor = if (opened) colors.tealHangingBar else colors.redOrangeInk
                                )
                            }

                            if (opened) {
                                PerforatedTicketDivider(notchBackground = colors.appBackground)
                                Text(letter.body, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                            } else {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = colors.redOrangeInk)
                                    Text(
                                        text = if (canUnseal) stringResource(R.string.letters_ready_to_open) else stringResource(R.string.letters_locked_until, LunarLocalization.formatDateByLanguage(openDate, lang)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.ink
                                    )
                                }
                                if (canUnseal) {
                                    BrutalistButton(
                                        text = stringResource(R.string.letters_btn_unseal),
                                        onClick = { onMarkOpened(letter.id) },
                                        containerColor = colors.redOrangeInk,
                                        contentColor = Color(0xFFF7EEDA),
                                        reduceMotion = reduceMotion,
                                        modifier = Modifier.fillMaxWidth(),
                                        leadingIcon = { Icon(Icons.Filled.MarkEmailRead, contentDescription = null, tint = Color(0xFFF7EEDA)) }
                                    )
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                IconButton(onClick = { onDeleteLetter(letter.id) }) {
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
        var recipient by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        val nextYear = today.plusYears(1)
        var openDateStr by remember { mutableStateOf(nextYear.toString()) }

        Dialog(onDismissRequest = { showCreate = false }) {
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink, shadowOffset = 6.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.mod_letters), style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(stringResource(R.string.counters_title_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text(stringResource(R.string.letters_recipient_hint)) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = openDateStr, onValueChange = { openDateStr = it }, label = { Text("${stringResource(R.string.letters_open_on)} (YYYY-MM-DD)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(stringResource(R.string.letters_body_hint)) }, minLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(stringResource(R.string.btn_back), { showCreate = false }, containerColor = colors.cardPaper, reduceMotion = reduceMotion, modifier = Modifier.weight(1f))
                        BrutalistButton(
                            stringResource(R.string.letters_seal_btn),
                            onClick = {
                                val d = runCatching { LocalDate.parse(openDateStr.trim()) }.getOrNull()
                                if (title.isNotBlank() && body.isNotBlank() && d != null) {
                                    onCreateLetter(title.trim(), body.trim(), recipient.trim().ifBlank { "Me" }, d)
                                    showCreate = false
                                }
                            },
                            containerColor = colors.redOrangeInk,
                            contentColor = Color(0xFFF7EEDA),
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
