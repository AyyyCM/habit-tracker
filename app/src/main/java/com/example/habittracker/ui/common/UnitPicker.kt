package com.example.habittracker.ui.common

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.habittracker.data.HabitUnit

/**
 * The "Track by" dropdown: preset units (min, times, pages, km, fluid, weight)
 * plus a custom option whose label is typed into a separate field. The shown
 * value adapts to the selection — the custom unit's own text when CUSTOM.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnitDropdown(
    unit: HabitUnit,
    customUnit: String,
    onUnitChange: (HabitUnit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = if (unit == HabitUnit.CUSTOM) customUnit.ifBlank { "Custom" } else unit.inputLabel,
            onValueChange = {},
            readOnly = true,
            label = { Text("Track by") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            HabitUnit.entries.forEach { u ->
                DropdownMenuItem(
                    text = { Text(if (u == HabitUnit.CUSTOM) "Custom…" else u.inputLabel) },
                    onClick = {
                        onUnitChange(u)
                        expanded = false
                    },
                )
            }
        }
    }
}
