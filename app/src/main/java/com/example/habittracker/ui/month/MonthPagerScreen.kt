package com.example.habittracker.ui.month

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.habittracker.data.CalendarMath
import com.example.habittracker.data.DayStatus
import com.example.habittracker.data.Habit
import com.example.habittracker.data.HabitEntry
import com.example.habittracker.data.HabitStore
import com.example.habittracker.data.dayCellLabel
import com.example.habittracker.data.dayStatus
import com.example.habittracker.ui.common.CarrotStickFooter
import com.example.habittracker.ui.common.StatsFooter
import com.example.habittracker.ui.common.rememberPopScale
import com.example.habittracker.ui.theme.LapseRed
import com.example.habittracker.ui.theme.PartialGreen
import com.example.habittracker.ui.theme.PartialGreenText
import com.example.habittracker.ui.theme.SuccessGreen
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private const val ANCHOR_PAGE = 600
private const val PAGE_COUNT = 1200 // +/- 50 years of months around today

/**
 * Scrollable month view: swipe (or use the chevrons) horizontally to move
 * between months. Tap a day to tally it (WEAN habits: mark it green/true).
 * Long-press: WEAN records a red fail tally; BUILD marks an untallied day as a
 * red lapse (or untallies a tallied day). Double-tap resets the day back to
 * N/A (undo for a misclick). Cells are green when the target is met, light
 * green when done but under target, red when lapsed.
 */
@Composable
fun MonthPagerScreen(
    habit: Habit,
    entries: Map<String, HabitEntry>,
    onDayTap: (Long) -> Unit,
    onDayLongPress: (Long) -> Unit,
    onDayDoubleTap: (Long) -> Unit,
) {
    val anchor = YearMonth.now()
    val pagerState = rememberPagerState(initialPage = ANCHOR_PAGE) { PAGE_COUNT }
    val scope = rememberCoroutineScope()
    val current = CalendarMath.pageToYearMonth(anchor, ANCHOR_PAGE, pagerState.currentPage)
    val today = LocalDate.now()
    val todayEpochDay = today.toEpochDay()

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            IconButton(onClick = {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
            }) {
                Icon(Icons.Default.ChevronLeft, contentDescription = "Previous month")
            }
            Text(
                text = "${current.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${current.year}",
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = {
                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
            }) {
                Icon(Icons.Default.ChevronRight, contentDescription = "Next month")
            }
        }

        Row(Modifier.fillMaxWidth()) {
            for (label in CalendarMath.WEEKDAY_LABELS_MON_FIRST) {
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f),
        ) { page ->
            val ym = CalendarMath.pageToYearMonth(anchor, ANCHOR_PAGE, page)
            MonthGrid(
                yearMonth = ym,
                habit = habit,
                entries = entries,
                today = today,
                todayEpochDay = todayEpochDay,
                onDayTap = onDayTap,
                onDayLongPress = onDayLongPress,
                onDayDoubleTap = onDayDoubleTap,
            )
        }

        StatsFooter(habit, entries)
        CarrotStickFooter(habit)
    }
}

@Composable
private fun MonthGrid(
    yearMonth: YearMonth,
    habit: Habit,
    entries: Map<String, HabitEntry>,
    today: LocalDate,
    todayEpochDay: Long,
    onDayTap: (Long) -> Unit,
    onDayLongPress: (Long) -> Unit,
    onDayDoubleTap: (Long) -> Unit,
) {
    val firstBlank = CalendarMath.firstWeekdayIndexMondayFirst(yearMonth.year, yearMonth.monthValue)
    val days = CalendarMath.daysInMonth(yearMonth.year, yearMonth.monthValue)
    val totalCells = firstBlank + days
    val weeks = (0 until totalCells step 7).map { start -> start until minOf(start + 7, totalCells) }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
    ) {
        for (week in weeks) {
            Row(Modifier.fillMaxWidth()) {
                for (cell in week) {
                    if (cell < firstBlank) {
                        Box(Modifier.weight(1f).aspectRatio(1f))
                    } else {
                        val day = cell - firstBlank + 1
                        val epochDay = CalendarMath.epochDay(yearMonth.year, yearMonth.monthValue, day)
                        val entry = entries[HabitStore.entryKey(habit.id, epochDay)]
                        val isToday = yearMonth.year == today.year &&
                            yearMonth.monthValue == today.monthValue &&
                            day == today.dayOfMonth
                        val status = dayStatus(habit, epochDay, entry, todayEpochDay)
                        MonthDayCell(
                            popKey = epochDay,
                            day = day,
                            status = status,
                            label = dayCellLabel(entry),
                            entry = entry,
                            isToday = isToday,
                            onTap = { onDayTap(epochDay) },
                            onLongPress = { onDayLongPress(epochDay) },
                            onDoubleTap = { onDayDoubleTap(epochDay) },
                        )
                    }
                }
                // Pad the final week so every cell stays square.
                repeat(7 - week.count()) {
                    Box(Modifier.weight(1f).aspectRatio(1f))
                }
            }
        }
    }
}

@Composable
private fun RowScope.MonthDayCell(
    popKey: Any,
    day: Int,
    status: DayStatus,
    label: String?,
    entry: HabitEntry?,
    isToday: Boolean,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    onDoubleTap: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val background = when (status) {
        DayStatus.SUCCESS -> SuccessGreen.copy(alpha = 0.85f)
        DayStatus.PARTIAL -> PartialGreen
        DayStatus.LAPSE -> LapseRed.copy(alpha = 0.85f)
        DayStatus.PENDING -> Color.Transparent
    }
    val animatedBackground by animateColorAsState(targetValue = background, animationSpec = tween(250))
    val textColor = when (status) {
        DayStatus.PARTIAL -> PartialGreenText
        DayStatus.PENDING -> scheme.onSurfaceVariant
        else -> Color.White
    }
    // Springy pop whenever this day's mark changes (tap / long-press).
    val pop = rememberPopScale(popKey, entry to status)
    Box(
        modifier = Modifier
            .weight(1f)
            .aspectRatio(1f)
            .graphicsLayer(scaleX = pop, scaleY = pop)
            .border(
                width = if (isToday) 2.dp else 0.5.dp,
                color = if (isToday) scheme.primary else scheme.outlineVariant,
            )
            .background(animatedBackground)
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { onLongPress() },
                    onDoubleTap = { onDoubleTap() },
                )
            }
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = day.toString(),
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
            )
            if (label != null) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                )
            }
        }
    }
}
