package com.example.habittracker.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.Habit

/**
 * The carrot/stick line shown underneath the calendar: the habit's motivation
 * and deterrent. Hidden when both are blank.
 */
@Composable
fun CarrotStickFooter(habit: Habit) {
    val parts = listOfNotNull(
        habit.motivation.takeIf { it.isNotBlank() }?.let { "🎯 $it" },
        habit.deterrent.takeIf { it.isNotBlank() }?.let { "🚫 $it" },
    )
    if (parts.isNotEmpty()) {
        Text(
            text = parts.joinToString("   ·   "),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp, bottom = 2.dp),
        )
    }
}
