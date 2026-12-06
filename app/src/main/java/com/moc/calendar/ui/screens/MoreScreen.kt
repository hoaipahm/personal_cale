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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.HourglassBottom
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.ui.MocUiState
import com.moc.calendar.ui.MoreModule
import com.moc.calendar.ui.components.BrutalistButton
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.DoubleLineSectionDivider
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors
import com.moc.calendar.ui.theme.MocColors

private data class MoreTileSpec(
    val module: MoreModule,
    val titleRes: Int,
    val descRes: Int,
    val icon: ImageVector,
    val cardColor: (MocColors) -> Color,
    val shadowColor: (MocColors) -> Color
)

private val MORE_TILES = listOf(
    MoreTileSpec(MoreModule.COUNTDOWNS, R.string.mod_countdowns, R.string.mod_countdowns_desc, Icons.Filled.Timer, { it.blushPink }, { it.ink }),
    MoreTileSpec(MoreModule.COMPARE, R.string.mod_compare, R.string.mod_compare_desc, Icons.AutoMirrored.Filled.CompareArrows, { it.dustBlue }, { it.ink }),
    MoreTileSpec(MoreModule.TOOLS, R.string.mod_tools, R.string.mod_tools_desc, Icons.Filled.Build, { it.cardPaper }, { it.brickRed }),
    MoreTileSpec(MoreModule.LETTERS, R.string.mod_letters, R.string.mod_letters_desc, Icons.Filled.MailOutline, { it.sheetPaper }, { it.plum }),
    MoreTileSpec(MoreModule.HABITS, R.string.mod_habits, R.string.mod_habits_desc, Icons.Filled.Verified, { it.mossTeal }, { it.ink }),
    MoreTileSpec(MoreModule.FOCUS, R.string.mod_focus, R.string.mod_focus_desc, Icons.Filled.HourglassBottom, { it.mustard }, { it.brickRed }),
    MoreTileSpec(MoreModule.NOTES, R.string.mod_notes, R.string.mod_notes_desc, Icons.Filled.EditNote, { it.sheetPaper }, { it.ink }),
    MoreTileSpec(MoreModule.SOUNDSCAPE, R.string.mod_soundscape, R.string.mod_soundscape_desc, Icons.Filled.GraphicEq, { it.dustBlue }, { it.indigo }),
    MoreTileSpec(MoreModule.BACKUP, R.string.mod_backup, R.string.mod_backup_desc, Icons.Filled.SaveAlt, { it.cardPaper }, { it.ink }),
    MoreTileSpec(MoreModule.HEALTH_CHECK, R.string.health_title, R.string.health_subtitle, Icons.Filled.HealthAndSafety, { it.mossTeal }, { it.ink }),
    MoreTileSpec(MoreModule.SETTINGS, R.string.mod_settings, R.string.mod_settings_desc, Icons.Filled.Settings, { it.mustard }, { it.brickRed })
)

@Composable
fun MoreHubScreen(
    state: MocUiState,
    reduceMotion: Boolean,
    onOpenModule: (MoreModule) -> Unit,
    onCloseModule: () -> Unit,
    moduleContent: @Composable (MoreModule) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val activeModule = state.activeMoreModule

    if (activeModule != null) {
        Column(modifier = modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BrutalistButton(
                    text = stringResource(R.string.btn_back),
                    onClick = onCloseModule,
                    containerColor = colors.cardPaper,
                    reduceMotion = reduceMotion,
                    leadingIcon = {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = colors.ink, modifier = Modifier.size(16.dp))
                    }
                )
            }
            moduleContent(activeModule)
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(stringResource(R.string.more_title), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Spacer(Modifier.height(2.dp))
            Text(stringResource(R.string.more_subtitle), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
            Spacer(Modifier.height(6.dp))
            DoubleLineSectionDivider(stringResource(R.string.nav_more))
        }

        itemsIndexed(MORE_TILES, key = { _, t -> t.module.name }) { _, tile ->
            val cardBg = tile.cardColor(colors)
            val cardFg = colors.inkForContainer(cardBg)
            BrutalistCard(
                containerColor = cardBg,
                shadowColor = tile.shadowColor(colors),
                onClick = { onOpenModule(tile.module) },
                reduceMotion = reduceMotion
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Icon(tile.icon, contentDescription = null, tint = cardFg, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(tile.titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                color = cardFg,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(tile.descRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = cardFg.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    RubberStampBadge(
                        text = stringResource(R.string.phase_badge_active),
                        stampColor = if (colors.isDark && cardFg == colors.inkOnAccent) colors.inkOnAccent else colors.redOrangeInk,
                        rotationDegrees = -3f
                    )
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}
