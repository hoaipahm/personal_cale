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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.moc.calendar.R
import com.moc.calendar.data.backup.BackupAndImportManager
import com.moc.calendar.data.local.MocDatabase
import com.moc.calendar.domain.event.MocEvent
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.theme.LocalMocColors
import kotlinx.coroutines.launch

@Composable
fun BackupExportScreen(
    state: MocUiState,
    database: MocDatabase,
    reduceMotion: Boolean,
    onImportEvents: suspend (List<MocEvent>) -> Int,
    onUpdateAppLock: (Boolean, String?, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var statusText by remember { mutableStateOf("") }
    var passphrase by remember { mutableStateOf("") }
    var pasteText by remember { mutableStateOf("") }
    var pinDraft by remember { mutableStateOf("") }

    var pendingExportFormat by remember { mutableStateOf("json") }

    val exportDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val content = when (pendingExportFormat) {
                "csv" -> BackupAndImportManager.exportCsv(state.events)
                "ics" -> BackupAndImportManager.exportIcs(state.events)
                else -> BackupAndImportManager.exportJson(database, passphrase.ifBlank { null })
            }
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                statusText = context.getString(R.string.backup_status_exported, pendingExportFormat.uppercase())
            }.onFailure {
                statusText = context.getString(R.string.backup_status_failed, it.message.orEmpty())
            }
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                val count = BackupAndImportManager.importJson(database, text, passphrase.ifBlank { null })
                statusText = context.getString(R.string.backup_status_restored, count)
            }.onFailure {
                statusText = context.getString(R.string.backup_status_failed, it.message.orEmpty())
            }
        }
    }

    val importIcsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.readText().orEmpty()
                val parsed = BackupAndImportManager.parseIcsEvents(text)
                val added = onImportEvents(parsed)
                statusText = context.getString(R.string.backup_status_imported, added)
            }.onFailure {
                statusText = context.getString(R.string.backup_status_failed, it.message.orEmpty())
            }
        }
    }

    val contactsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            scope.launch {
                val found = BackupAndImportManager.scanContactBirthdays(context)
                val added = onImportEvents(found)
                statusText = context.getString(R.string.backup_status_imported, added)
            }
        }
    }

    val calendarLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.READ_CALENDAR] == true) {
            scope.launch {
                val found = BackupAndImportManager.readDeviceCalendarEvents(context)
                val added = onImportEvents(found)
                statusText = context.getString(R.string.backup_status_imported, added)
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.mod_backup), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Text(stringResource(R.string.mod_backup_desc), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
            if (statusText.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(statusText, style = MaterialTheme.typography.titleMedium, color = colors.redOrangeInk)
            }
        }

        // 1. Export & Encrypted Backup
        item {
            DoubleLineSectionDivider(stringResource(R.string.backup_export_sec))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = passphrase,
                        onValueChange = { passphrase = it },
                        label = { Text(stringResource(R.string.backup_passphrase_hint)) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BrutalistButton("JSON / Drive", {
                            pendingExportFormat = "json"
                            exportDocLauncher.launch("moc_backup.json")
                        }, containerColor = colors.mustard, reduceMotion = reduceMotion, modifier = Modifier.weight(1f))
                        BrutalistButton("CSV", {
                            pendingExportFormat = "csv"
                            exportDocLauncher.launch("moc_events.csv")
                        }, containerColor = colors.dustBlue, reduceMotion = reduceMotion, modifier = Modifier.weight(1f))
                        BrutalistButton(".ICS", {
                            pendingExportFormat = "ics"
                            exportDocLauncher.launch("moc_events.ics")
                        }, containerColor = colors.mossTeal, reduceMotion = reduceMotion, modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        BrutalistButton(
                            text = stringResource(R.string.backup_restore_json),
                            onClick = { importJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            containerColor = colors.blushPink,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                        BrutalistButton(
                            text = stringResource(R.string.backup_import_ics),
                            onClick = { importIcsLauncher.launch(arrayOf("text/calendar", "*/*")) },
                            containerColor = colors.cardPaper,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 2. Bulk Importers (Contacts, Google/Device Calendar, Pasted Text)
        item {
            DoubleLineSectionDivider(stringResource(R.string.backup_bulk_import_sec))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.dustBlue, shadowColor = colors.indigo) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalistButton(
                            text = stringResource(R.string.backup_import_contacts),
                            onClick = {
                                if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED) {
                                    scope.launch {
                                        val found = BackupAndImportManager.scanContactBirthdays(context)
                                        val added = onImportEvents(found)
                                        statusText = context.getString(R.string.backup_status_imported, added)
                                    }
                                } else {
                                    contactsLauncher.launch(Manifest.permission.READ_CONTACTS)
                                }
                            },
                            containerColor = colors.mustard,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                        BrutalistButton(
                            text = stringResource(R.string.backup_import_gcal),
                            onClick = {
                                calendarLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
                            },
                            containerColor = colors.mossTeal,
                            reduceMotion = reduceMotion,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = pasteText,
                        onValueChange = { pasteText = it },
                        label = { Text(stringResource(R.string.backup_paste_hint)) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    BrutalistButton(
                        text = stringResource(R.string.backup_paste_btn),
                        onClick = {
                            scope.launch {
                                val parsed = BackupAndImportManager.parseEventsFromPlainText(pasteText)
                                val added = onImportEvents(parsed)
                                statusText = context.getString(R.string.backup_status_imported, added)
                                if (added > 0) pasteText = ""
                            }
                        },
                        containerColor = colors.redOrangeInk,
                        contentColor = Color(0xFFF7EEDA),
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 3. App Lock (PIN & Biometric)
        item {
            DoubleLineSectionDivider(stringResource(R.string.lock_title))
            Spacer(Modifier.height(6.dp))
            BrutalistCard(containerColor = colors.blushPink, shadowColor = colors.ink) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.lock_enable_label), style = MaterialTheme.typography.titleMedium, color = colors.ink)
                        Switch(
                            checked = state.settings.appLockEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateAppLock(enabled, pinDraft.ifBlank { null }, state.settings.useBiometricLock)
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(stringResource(R.string.lock_biometric), style = MaterialTheme.typography.bodyMedium, color = colors.ink)
                        Switch(
                            checked = state.settings.useBiometricLock,
                            onCheckedChange = { bio -> onUpdateAppLock(state.settings.appLockEnabled, null, bio) }
                        )
                    }
                    OutlinedTextField(
                        value = pinDraft,
                        onValueChange = { pinDraft = it.filter(Char::isDigit).take(8) },
                        label = { Text(stringResource(R.string.lock_set_pin_hint)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    BrutalistButton(
                        text = stringResource(R.string.notes_save_btn),
                        onClick = {
                            if (pinDraft.length >= 4) {
                                onUpdateAppLock(true, pinDraft, state.settings.useBiometricLock)
                                statusText = context.getString(R.string.backup_status_pin_saved)
                                pinDraft = ""
                            }
                        },
                        containerColor = colors.mustard,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
