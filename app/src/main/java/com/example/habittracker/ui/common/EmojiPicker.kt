package com.example.habittracker.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.ui.theme.HabitEmojis

/** Matches pictographic symbols (covers emoji, incl. ZWJ sequences' base chars). */
private val EmojiRegex = Regex("\\p{So}")

/**
 * Emoji picker for a habit: a palette of selectable [FilterChip]s plus a free
 * text field for any custom emoji — typed input is accepted as soon as it
 * contains an emoji character, and the current [selected] shows as the preview.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiPicker(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var customText by remember(selected) { mutableStateOf("") }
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
    OutlinedTextField(
        value = customText,
        onValueChange = { v ->
            customText = v.take(16)
            val trimmed = customText.trim()
            if (trimmed.isNotEmpty() && EmojiRegex.containsMatchIn(trimmed)) {
                onSelect(trimmed)
            }
        },
        label = { Text("Or type any emoji") },
        leadingIcon = { Text(selected, style = MaterialTheme.typography.titleMedium) },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
    )
}
