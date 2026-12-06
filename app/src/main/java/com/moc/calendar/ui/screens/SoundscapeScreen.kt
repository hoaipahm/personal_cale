package com.moc.calendar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.moc.calendar.R
import com.moc.calendar.data.settings.SoundscapeTrack
import com.moc.calendar.ui.components.BrutalistCard
import com.moc.calendar.ui.components.RubberStampBadge
import com.moc.calendar.ui.theme.LocalMocColors

@Composable
fun SoundscapeScreen(
    activeTrack: SoundscapeTrack,
    volume: Float,
    reduceMotion: Boolean,
    onSelectTrack: (SoundscapeTrack) -> Unit,
    onVolumeChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalMocColors.current
    val palette = listOf(colors.cardPaper, colors.dustBlue, colors.mustard, colors.mossTeal, colors.blushPink)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(R.string.mod_soundscape), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Text(stringResource(R.string.mod_soundscape_desc), style = MaterialTheme.typography.bodyMedium, color = colors.inkMuted)
        }

        item {
            BrutalistCard(containerColor = colors.sheetPaper, shadowColor = colors.ink) {
                Column {
                    Text(stringResource(R.string.soundscape_volume, (volume * 100).toInt()), style = MaterialTheme.typography.titleMedium, color = colors.ink)
                    Slider(
                        value = volume,
                        onValueChange = onVolumeChange,
                        colors = SliderDefaults.colors(
                            thumbColor = colors.redOrangeInk,
                            activeTrackColor = colors.ink
                        )
                    )
                }
            }
        }

        itemsIndexed(SoundscapeTrack.entries, key = { _, t -> t.name }) { idx, track ->
            val selected = activeTrack == track
            val label = when (track) {
                SoundscapeTrack.NONE -> stringResource(R.string.soundscape_off)
                SoundscapeTrack.PAPER_RAIN -> stringResource(R.string.soundscape_rain)
                SoundscapeTrack.TYPEWRITER_ROOM -> stringResource(R.string.soundscape_typewriter)
                SoundscapeTrack.WARM_VINYL -> stringResource(R.string.soundscape_vinyl)
                SoundscapeTrack.NIGHT_CRICKETS -> stringResource(R.string.soundscape_crickets)
            }
            BrutalistCard(
                containerColor = if (selected) colors.mustard else palette[idx % palette.size],
                shadowColor = if (selected) colors.redOrangeInk else colors.ink,
                onClick = { onSelectTrack(track) },
                reduceMotion = reduceMotion
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(label, style = MaterialTheme.typography.titleLarge, color = colors.ink)
                    if (selected) {
                        RubberStampBadge(stringResource(R.string.settings_language_active), stampColor = colors.redOrangeInk)
                    }
                }
            }
        }
    }
}
