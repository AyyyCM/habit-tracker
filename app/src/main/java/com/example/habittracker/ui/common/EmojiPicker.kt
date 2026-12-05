package com.example.habittracker.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.ui.theme.HabitEmojis

/** Emoji picker for a habit: one selectable [FilterChip] per emoji. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiPicker(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier,
    ) {
        HabitEmojis.forEach { e ->
            FilterChip(
                selected = selected == e,
                onClick = { onSelect(e) },
                label = { Text(e, style = MaterialTheme.typography.titleMedium) },
            )
        }
    }
}
