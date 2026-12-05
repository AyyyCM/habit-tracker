package com.example.habittracker.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.habittracker.ui.theme.LapseRed
import com.example.habittracker.ui.theme.SuccessGreen
import com.example.habittracker.viewmodel.DayBrush

private data class BrushOption(
    val brush: DayBrush,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val color: Color,
    val description: String,
)

/**
 * The "paint tray" at the bottom of the calendar views: an M3 connected button
 * group to pick the brush that tapping a day cell applies — green ✓ tick,
 * red ✗ cross, or the rubber eraser (clears the day back to N/A).
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun BrushBar(
    brush: DayBrush,
    onSelect: (DayBrush) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val options = listOf(
        BrushOption(DayBrush.PLUS, "Tick", Icons.Default.Check, SuccessGreen, "Tick brush: tap a day to add to it"),
        BrushOption(DayBrush.MINUS, "Cross", Icons.Default.Close, LapseRed, "Cross brush: tap a day to remove from it or mark a lapse"),
        BrushOption(DayBrush.ERASE, "Rubber", Icons.AutoMirrored.Filled.Backspace, scheme.onSurfaceVariant, "Rubber: tap a day to clear it back to N/A"),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        ButtonGroup(
            overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
        ) {
            for ((index, option) in options.withIndex()) {
                customItem(
                    buttonGroupContent = {
                        ToggleButton(
                            checked = brush == option.brush,
                            onCheckedChange = { onSelect(option.brush) },
                            shapes = when (index) {
                                0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                            },
                            colors = ToggleButtonDefaults.colors(
                                containerColor = Color.Transparent,
                                contentColor = option.color,
                                checkedContainerColor = option.color,
                                checkedContentColor = Color.White,
                            ),
                        ) {
                            Icon(option.icon, contentDescription = option.description)
                            Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                            Text(option.label, style = MaterialTheme.typography.labelLarge)
                        }
                    },
                    menuContent = { menuState ->
                        DropdownMenuItem(
                            text = { Text(option.label) },
                            onClick = {
                                onSelect(option.brush)
                                menuState.dismiss()
                            },
                        )
                    },
                )
            }
        }
    }
}
