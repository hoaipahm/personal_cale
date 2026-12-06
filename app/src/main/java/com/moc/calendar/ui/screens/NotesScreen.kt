package com.moc.calendar.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.moc.calendar.R
import com.moc.calendar.core.i18n.LunarLocalization
import com.moc.calendar.core.media.VoiceNoteHelper
import com.moc.calendar.data.local.DailyNoteEntity
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.LocalMocLanguage
import java.time.LocalDate

@Composable
fun NotesScreen(
    selectedDate: LocalDate,
    allNotes: List<DailyNoteEntity>,
    voiceNoteHelper: VoiceNoteHelper,
    reduceMotion: Boolean,
    onSaveNote: (DailyNoteEntity) -> Unit,
    onDeleteNote: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val lang = LocalMocLanguage.current
    val context = LocalContext.current

    val dateIso = selectedDate.toString()
    val existing = allNotes.firstOrNull { it.dateIso == dateIso }
    var noteText by remember(dateIso, existing?.content) { mutableStateOf(existing?.content ?: "") }
    var linkText by remember(dateIso, existing?.linkUrl) { mutableStateOf(existing?.linkUrl ?: "") }
    var voicePath by remember(dateIso, existing?.voiceNotePath) { mutableStateOf(existing?.voiceNotePath) }
    var isRecording by remember { mutableStateOf(false) }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            isRecording = true
            voiceNoteHelper.startRecording()
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.mod_notes), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Text(
                text = LunarLocalization.formatDateByLanguage(selectedDate, lang),
                style = MaterialTheme.typography.labelMedium,
                color = colors.redOrangeInk
            )
        }

        item {
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text(stringResource(R.string.notes_editor_hint)) },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = linkText,
                        onValueChange = { linkText = it },
                        label = { Text(stringResource(R.string.notes_link_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(
                            text = if (isRecording) stringResource(R.string.notes_stop_voice) else stringResource(R.string.notes_record_voice),
                            onClick = {
                                if (isRecording) {
                                    voicePath = voiceNoteHelper.stopRecording()
                                    isRecording = false
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        isRecording = true
                                        voiceNoteHelper.startRecording()
                                    } else {
                                        micPermission.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                }
                            },
                            containerColor = if (isRecording) colors.redOrangeInk else colors.dustBlue,
                            contentColor = if (isRecording) Color(0xFFF7EEDA) else colors.ink,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f),
                            leadingIcon = { Icon(if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic, contentDescription = null, tint = if (isRecording) Color(0xFFF7EEDA) else colors.ink) }
                        )
                        if (!voicePath.isNullOrBlank()) {
                            BrutalistButton(
                                text = stringResource(R.string.notes_play_voice),
                                onClick = { voiceNoteHelper.play(voicePath!!) },
                                containerColor = colors.mossTeal,
                                reduceMotion = reduceMotion,
                                leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = colors.ink) }
                            )
                        }
                    }

                    BrutalistButton(
                        text = stringResource(R.string.notes_save_btn),
                        onClick = {
                            onSaveNote(
                                DailyNoteEntity(
                                    dateIso = dateIso,
                                    content = noteText.trim(),
                                    photoUri = existing?.photoUri,
                                    voiceNotePath = voicePath,
                                    linkUrl = linkText.trim().ifBlank { null },
                                    updatedAtMillis = System.currentTimeMillis()
                                )
                            )
                        },
                        containerColor = colors.mustard,
                        shadowColor = colors.brickRed,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (allNotes.isNotEmpty()) {
            item { DoubleLineSectionDivider(stringResource(R.string.notes_archive_title)) }
            itemsIndexed(allNotes, key = { _, n -> n.dateIso }) { idx, note ->
                val bg = if (idx % 2 == 0) colors.cardPaper else colors.blushPink.copy(alpha = 0.45f)
                BrutalistCard(containerColor = bg, shadowColor = colors.ink) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            RubberStampBadge(note.dateIso, stampColor = colors.redOrangeInk)
                            Text(note.content, style = MaterialTheme.typography.bodyLarge, color = colors.ink)
                            if (!note.linkUrl.isNullOrBlank()) {
                                Text(note.linkUrl, style = MaterialTheme.typography.labelSmall, color = colors.tealHangingBar)
                            }
                            if (!note.voiceNotePath.isNullOrBlank()) {
                                BrutalistButton(
                                    text = stringResource(R.string.notes_play_voice),
                                    onClick = { voiceNoteHelper.play(note.voiceNotePath) },
                                    containerColor = colors.mossTeal,
                                    reduceMotion = reduceMotion
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteNote(note.dateIso) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete", tint = colors.redOrangeInk)
                        }
                    }
                }
            }
        }
    }
}
