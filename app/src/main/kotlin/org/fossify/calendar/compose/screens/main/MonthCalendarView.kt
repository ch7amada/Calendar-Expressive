package org.fossify.calendar.compose.screens.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.EmptyCalendarState
import org.fossify.calendar.compose.components.EventAgendaCard
import org.fossify.calendar.compose.theme.eventContainerColor
import org.fossify.calendar.compose.theme.eventOnContainerColor
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getEventListItems
import org.fossify.calendar.extensions.getProperDayIndexInWeek
import org.fossify.calendar.extensions.isWeekendIndex
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.extensions.shouldStrikeThrough
import org.fossify.calendar.extensions.withFirstDayOfWeekToFront
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.models.DayMonthly
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.ListEvent
import org.fossify.calendar.models.ListSectionDay
import org.joda.time.DateTime
import kotlin.math.abs
import kotlin.math.min

private const val MONTH_PAGER_COUNT = 2400
private const val MONTH_PAGER_CENTER = MONTH_PAGER_COUNT / 2
private const val GRID_DAYS_COUNT = 42
private const val DAYS_PER_WEEK = 7
private const val MAX_CELL_EVENTS = 3

@Composable
fun MonthCalendarView(
    anchorDate: DateTime,
    anchorVersion: Int,
    isSplitMode: Boolean,
    refreshTrigger: Int,
    selectedDayCode: String,
    selectedEventKeys: Set<String>,
    onSelectedDayChange: (String) -> Unit,
    onVisibleMonthChange: (DateTime) -> Unit,
    onDayClick: (DateTime) -> Unit,
    onDayLongClick: (String) -> Unit,
    onEventClick: (Event) -> Unit,
    onListEventClick: (ListEvent) -> Unit,
    onListEventLongClick: (ListEvent) -> Unit,
    onToggleTaskComplete: (Long, Long, Boolean) -> Unit,
    onToggleSplitMode: () -> Unit,
    onCreateEventForDay: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val anchorMonthStart = remember(anchorDate) { anchorDate.withDayOfMonth(1).withTimeAtStartOfDay() }
    val pagerState = rememberPagerState(
        initialPage = MONTH_PAGER_CENTER,
        pageCount = { MONTH_PAGER_COUNT },
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(anchorMonthStart, anchorVersion) {
        if (pagerState.currentPage != MONTH_PAGER_CENTER) {
            if (abs(pagerState.currentPage - MONTH_PAGER_CENTER) <= 3) {
                pagerState.animateScrollToPage(MONTH_PAGER_CENTER)
            } else {
                pagerState.scrollToPage(MONTH_PAGER_CENTER)
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, anchorMonthStart) {
        val visibleMonth = anchorMonthStart.plusMonths(pagerState.currentPage - MONTH_PAGER_CENTER)
        onVisibleMonthChange(visibleMonth)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Subtle inline navigation strip + Month / Month+Agenda toggle
        val currentVisibleMonth = anchorMonthStart.plusMonths(pagerState.currentPage - MONTH_PAGER_CENTER)
        MonthControlStrip(
            visibleMonth = currentVisibleMonth,
            isSplitMode = isSplitMode,
            onPrevMonth = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                }
            },
            onNextMonth = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(
                        (pagerState.currentPage + 1).coerceAtMost(MONTH_PAGER_COUNT - 1),
                    )
                }
            },
            onToggleSplitMode = onToggleSplitMode,
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = 1,
        ) { page ->
            val targetMonth = anchorMonthStart.plusMonths(page - MONTH_PAGER_CENTER)
            MonthPageContent(
                targetMonth = targetMonth,
                isSplitMode = isSplitMode,
                refreshTrigger = refreshTrigger,
                selectedDayCode = selectedDayCode,
                selectedEventKeys = selectedEventKeys,
                onSelectedDayChange = onSelectedDayChange,
                onDayClick = onDayClick,
                onDayLongClick = onDayLongClick,
                onEventClick = onEventClick,
                onListEventClick = onListEventClick,
                onListEventLongClick = onListEventLongClick,
                onToggleTaskComplete = onToggleTaskComplete,
                onCreateEventForDay = onCreateEventForDay,
            )
        }
    }
}

@Composable
private fun MonthControlStrip(
    visibleMonth: DateTime,
    isSplitMode: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleSplitMode: () -> Unit,
) {
    val context = LocalContext.current
    val monthTitle = remember(visibleMonth) {
        val month = Formatter.getMonthName(context, visibleMonth.monthOfYear)
        "$month ${visibleMonth.year}"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrevMonth) {
            Icon(
                imageVector = Icons.Rounded.ChevronLeft,
                contentDescription = stringResource(R.string.accessibility_previous_month),
            )
        }
        Text(
            text = monthTitle,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
            textAlign = TextAlign.Center,
        )
        IconButton(onClick = onNextMonth) {
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = stringResource(R.string.accessibility_next_month),
            )
        }
        FilledTonalIconButton(
            onClick = onToggleSplitMode,
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = if (isSplitMode) Icons.Rounded.ViewModule else Icons.Rounded.ViewAgenda,
                contentDescription = stringResource(
                    if (isSplitMode) R.string.monthly_view else R.string.monthly_daily_view,
                ),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun MonthPageContent(
    targetMonth: DateTime,
    isSplitMode: Boolean,
    refreshTrigger: Int,
    selectedDayCode: String,
    selectedEventKeys: Set<String>,
    onSelectedDayChange: (String) -> Unit,
    onDayClick: (DateTime) -> Unit,
    onDayLongClick: (String) -> Unit,
    onEventClick: (Event) -> Unit,
    onListEventClick: (ListEvent) -> Unit,
    onListEventLongClick: (ListEvent) -> Unit,
    onToggleTaskComplete: (Long, Long, Boolean) -> Unit,
    onCreateEventForDay: (String) -> Unit,
) {
    val context = LocalContext.current
    val config = context.config
    val showWeekNumbers = config.showWeekNumbers
    val showGrid = config.showGrid
    val highlightWeekends = config.highlightWeekends
    val weekendColor = Color(config.highlightWeekendsColor)
    val dimPast = config.dimPastEvents
    val dimCompleted = config.dimCompletedTasks
    val replaceDesc = config.replaceDescription

    var days by remember(targetMonth) {
        mutableStateOf(buildMonthDays(context, targetMonth, emptyList()))
    }
    var monthEvents by remember(targetMonth) { mutableStateOf<List<Event>>(emptyList()) }

    LaunchedEffect(targetMonth, refreshTrigger) {
        val loaded = withContext(Dispatchers.IO) {
            val startTS = targetMonth.minusDays(7).seconds()
            val endTS = targetMonth.plusDays(43).seconds()
            context.eventsHelper.getEventsBlocking(startTS, endTS)
        }
        monthEvents = loaded
        days = withContext(Dispatchers.Default) {
            buildMonthDays(context, targetMonth, loaded)
        }
    }

    val resources = LocalResources.current
    val weekdayHeaders = remember(config.firstDayOfWeek, resources) {
        context.withFirstDayOfWeekToFront(
            resources.getStringArray(org.fossify.commons.R.array.week_day_letters).toList(),
        )
    }

    if (!isSplitMode) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 4.dp),
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
            ) {
                WeekdayHeaderRow(
                    headers = weekdayHeaders,
                    showWeekNumbers = showWeekNumbers,
                    highlightWeekends = highlightWeekends,
                    weekendColor = weekendColor,
                    isWeekendIndex = { context.isWeekendIndex(it) },
                )
                Spacer(modifier = Modifier.height(4.dp))
                Column(modifier = Modifier.weight(1f)) {
                    for (row in 0 until 6) {
                        if (showGrid && row > 0) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            val rowDays = days.subList(row * DAYS_PER_WEEK, (row + 1) * DAYS_PER_WEEK)
                            if (showWeekNumbers) {
                                Box(
                                    modifier = Modifier
                                        .width(24.dp)
                                        .fillMaxHeight(),
                                    contentAlignment = Alignment.TopCenter,
                                ) {
                                    Text(
                                        text = rowDays.first().weekOfYear.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                            rowDays.forEach { day ->
                                FullMonthDayCell(
                                    day = day,
                                    highlightWeekends = highlightWeekends,
                                    weekendColor = weekendColor,
                                    dimPast = dimPast,
                                    dimCompleted = dimCompleted,
                                    onClick = { onDayClick(Formatter.getDateTimeFromCode(day.code)) },
                                    onLongClick = { onDayLongClick(day.code) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Adaptive Split View: Side-by-side on medium/expanded (>= 600dp), vertical on compact
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 600.dp
            val filteredEvents = remember(monthEvents, selectedDayCode, targetMonth) {
                monthEvents.filter { event ->
                    if (selectedDayCode.isEmpty()) {
                        val startDt = Formatter.getDateTimeFromTS(event.startTS)
                        startDt.year == targetMonth.year && startDt.monthOfYear == targetMonth.monthOfYear
                    } else {
                        val selDate = Formatter.getDateTimeFromCode(selectedDayCode).toLocalDate()
                        val startDate = Formatter.getDateFromTS(event.startTS)
                        val endDate = Formatter.getDateFromTS(event.endTS)
                        selDate in startDate..endDate
                    }
                }
            }
            val listItems = remember(filteredEvents, selectedDayCode, replaceDesc) {
                context.getEventListItems(
                    events = filteredEvents,
                    addSectionDays = selectedDayCode.isEmpty(),
                    addSectionMonths = false,
                )
            }
            val agendaHeader = remember(selectedDayCode, targetMonth) {
                if (selectedDayCode.isNotEmpty()) {
                    Formatter.getDayTitle(context, selectedDayCode, addDayOfWeek = true)
                } else {
                    Formatter.getMonthName(context, targetMonth.monthOfYear)
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CompactMonthGridCard(
                        days = days,
                        weekdayHeaders = weekdayHeaders,
                        showWeekNumbers = showWeekNumbers,
                        highlightWeekends = highlightWeekends,
                        weekendColor = weekendColor,
                        selectedDayCode = selectedDayCode,
                        isWeekendIndex = { context.isWeekendIndex(it) },
                        onDaySelect = { onSelectedDayChange(it.code) },
                        onDayLongClick = { onDayLongClick(it.code) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    SplitDayAgendaPane(
                        headerTitle = agendaHeader,
                        selectedDayCode = selectedDayCode.ifEmpty { Formatter.getTodayCode() },
                        listItems = listItems,
                        selectedEventKeys = selectedEventKeys,
                        dimPast = dimPast,
                        dimCompleted = dimCompleted,
                        replaceDesc = replaceDesc,
                        onEventClick = onListEventClick,
                        onEventLongClick = onListEventLongClick,
                        onToggleTaskComplete = onToggleTaskComplete,
                        onCreateEvent = {
                            onCreateEventForDay(
                                selectedDayCode.ifEmpty { Formatter.getDayCodeFromDateTime(targetMonth) },
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    CompactMonthGridCard(
                        days = days,
                        weekdayHeaders = weekdayHeaders,
                        showWeekNumbers = showWeekNumbers,
                        highlightWeekends = highlightWeekends,
                        weekendColor = weekendColor,
                        selectedDayCode = selectedDayCode,
                        isWeekendIndex = { context.isWeekendIndex(it) },
                        onDaySelect = { onSelectedDayChange(it.code) },
                        onDayLongClick = { onDayLongClick(it.code) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    SplitDayAgendaPane(
                        headerTitle = agendaHeader,
                        selectedDayCode = selectedDayCode.ifEmpty { Formatter.getTodayCode() },
                        listItems = listItems,
                        selectedEventKeys = selectedEventKeys,
                        dimPast = dimPast,
                        dimCompleted = dimCompleted,
                        replaceDesc = replaceDesc,
                        onEventClick = onListEventClick,
                        onEventLongClick = onListEventLongClick,
                        onToggleTaskComplete = onToggleTaskComplete,
                        onCreateEvent = {
                            onCreateEventForDay(
                                selectedDayCode.ifEmpty { Formatter.getDayCodeFromDateTime(targetMonth) },
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun WeekdayHeaderRow(
    headers: List<String>,
    showWeekNumbers: Boolean,
    highlightWeekends: Boolean,
    weekendColor: Color,
    isWeekendIndex: (Int) -> Boolean,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (showWeekNumbers) {
            Spacer(modifier = Modifier.width(24.dp))
        }
        headers.forEachIndexed { index, letter ->
            val color = if (highlightWeekends && isWeekendIndex(index)) {
                weekendColor
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
            Text(
                text = letter,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FullMonthDayCell(
    day: DayMonthly,
    highlightWeekends: Boolean,
    weekendColor: Color,
    dimPast: Boolean,
    dimCompleted: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cellAlpha = if (day.isThisMonth) 1f else 0.4f

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = 2.dp, vertical = 3.dp)
            .alpha(cellAlpha),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val numberBg = if (day.isToday) MaterialTheme.colorScheme.primary else Color.Transparent
        val numberColor = when {
            day.isToday -> MaterialTheme.colorScheme.onPrimary
            highlightWeekends && day.isWeekend -> weekendColor
            else -> MaterialTheme.colorScheme.onSurface
        }

        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(numberBg),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = day.value.toString(),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (day.isToday) FontWeight.Bold else FontWeight.Medium,
                color = numberColor,
            )
        }

        Spacer(modifier = Modifier.height(2.dp))

        val visibleEvents = remember(day.dayEvents) {
            day.dayEvents.sortedWith(
                compareBy<Event> { !it.getIsAllDay() }.thenBy { it.startTS }.thenBy { it.title },
            )
        }

        visibleEvents.take(MAX_CELL_EVENTS).forEach { event ->
            val dimmed = if (event.isTask()) {
                dimCompleted && event.isTaskCompleted()
            } else {
                dimPast && event.isPastEvent
            }
            val pillBg = eventContainerColor(event.color, isDark)
            val pillFg = eventOnContainerColor(event.color, isDark)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 1.dp)
                    .alpha(if (dimmed) 0.55f else 1f),
                shape = RoundedCornerShape(5.dp),
                color = pillBg,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (event.isTask()) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = pillFg,
                            modifier = Modifier.size(9.dp),
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                    }
                    Text(
                        text = event.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = pillFg,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textDecoration = if (event.shouldStrikeThrough()) {
                            TextDecoration.LineThrough
                        } else {
                            TextDecoration.None
                        },
                    )
                }
            }
        }

        val overflowCount = visibleEvents.size - MAX_CELL_EVENTS
        if (overflowCount > 0) {
            Text(
                text = "+$overflowCount",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CompactMonthGridCard(
    days: List<DayMonthly>,
    weekdayHeaders: List<String>,
    showWeekNumbers: Boolean,
    highlightWeekends: Boolean,
    weekendColor: Color,
    selectedDayCode: String,
    isWeekendIndex: (Int) -> Boolean,
    onDaySelect: (DayMonthly) -> Unit,
    onDayLongClick: (DayMonthly) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
        ) {
            WeekdayHeaderRow(
                headers = weekdayHeaders,
                showWeekNumbers = showWeekNumbers,
                highlightWeekends = highlightWeekends,
                weekendColor = weekendColor,
                isWeekendIndex = isWeekendIndex,
            )
            Spacer(modifier = Modifier.height(4.dp))
            for (row in 0 until 6) {
                val rowDays = days.subList(row * DAYS_PER_WEEK, (row + 1) * DAYS_PER_WEEK)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showWeekNumbers) {
                        Text(
                            text = rowDays.first().weekOfYear.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(24.dp),
                        )
                    }
                    rowDays.forEach { day ->
                        val isSelected = day.code == selectedDayCode
                        val bg = when {
                            day.isToday -> MaterialTheme.colorScheme.primary
                            isSelected -> MaterialTheme.colorScheme.primaryContainer
                            else -> Color.Transparent
                        }
                        val fg = when {
                            day.isToday -> MaterialTheme.colorScheme.onPrimary
                            isSelected -> MaterialTheme.colorScheme.onPrimaryContainer
                            highlightWeekends && day.isWeekend -> weekendColor
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val border = if (isSelected && !day.isToday) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .combinedClickable(
                                    onClick = { onDaySelect(day) },
                                    onLongClick = { onDayLongClick(day) },
                                )
                                .padding(vertical = 2.dp)
                                .alpha(if (day.isThisMonth) 1f else 0.38f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Surface(
                                modifier = Modifier.size(32.dp),
                                shape = CircleShape,
                                color = bg,
                                border = border,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = day.value.toString(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (day.isToday || isSelected) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Medium
                                        },
                                        color = fg,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier.height(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                day.dayEvents
                                    .map { it.color }
                                    .distinct()
                                    .take(3)
                                    .forEach { colorInt ->
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(Color(colorInt)),
                                        )
                                    }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SplitDayAgendaPane(
    headerTitle: String,
    selectedDayCode: String,
    listItems: List<org.fossify.calendar.models.ListItem>,
    selectedEventKeys: Set<String>,
    dimPast: Boolean,
    dimCompleted: Boolean,
    replaceDesc: Boolean,
    onEventClick: (ListEvent) -> Unit,
    onEventLongClick: (ListEvent) -> Unit,
    onToggleTaskComplete: (Long, Long, Boolean) -> Unit,
    onCreateEvent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = headerTitle,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = "${listItems.count { it is ListEvent }}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 3.dp),
            )
        }

        if (listItems.isEmpty()) {
            EmptyCalendarState(
                title = stringResource(R.string.no_upcoming_events),
                actionLabel = stringResource(R.string.new_event),
                onActionClick = onCreateEvent,
                icon = Icons.Rounded.Add,
                modifier = Modifier.weight(1f),
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = listItems,
                    key = { item ->
                        when (item) {
                            is ListEvent -> "ev_${item.id}_${item.startTS}"
                            is ListSectionDay -> "day_${item.code}"
                            else -> item.hashCode()
                        }
                    },
                ) { item ->
                    when (item) {
                        is ListSectionDay -> {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (item.isToday) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(start = 8.dp, top = 6.dp, bottom = 2.dp),
                            )
                        }

                        is ListEvent -> {
                            val timeLabel = if (item.isAllDay) {
                                stringResource(R.string.all_day)
                            } else {
                                val start = Formatter.getTimeFromTS(context, item.startTS)
                                val end = Formatter.getTimeFromTS(context, item.endTS)
                                if (start == end) start else "$start – $end"
                            }
                            val dimmed = if (item.isTask) {
                                dimCompleted && item.isTaskCompleted
                            } else {
                                dimPast && item.isPastEvent
                            }
                            val eventKey = "${item.id}_${item.startTS}"
                            EventAgendaCard(
                                title = item.title,
                                timeLabel = timeLabel,
                                accentColorInt = item.color,
                                subtitle = if (replaceDesc) "" else item.description,
                                location = item.location,
                                isTask = item.isTask,
                                isTaskCompleted = item.isTaskCompleted,
                                isRepeatable = item.isRepeatable,
                                isDimmed = dimmed,
                                isStrikethrough = item.isTaskCompleted || item.isEventCanceled || item.isAttendeeInviteDeclined,
                                isSelected = selectedEventKeys.contains(eventKey),
                                onClick = { onEventClick(item) },
                                onLongClick = { onEventLongClick(item) },
                                onToggleTaskComplete = if (item.isTask) {
                                    { onToggleTaskComplete(item.id, item.startTS, !item.isTaskCompleted) }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

internal fun buildMonthDays(
    context: android.content.Context,
    targetDate: DateTime,
    events: List<Event>,
): List<DayMonthly> {
    val todayCode = Formatter.getTodayCode()
    val firstDayOfMonth = targetDate.withDayOfMonth(1)
    val firstDayIndex = context.getProperDayIndexInWeek(firstDayOfMonth)
    val currMonthDays = targetDate.dayOfMonth().maximumValue
    val prevMonthDays = targetDate.minusMonths(1).dayOfMonth().maximumValue

    val dayEventsMap = HashMap<String, ArrayList<Event>>()
    events.forEach { event ->
        val startDateTime = Formatter.getDateTimeFromTS(event.startTS)
        val endDateTime = Formatter.getDateTimeFromTS(event.endTS)
        val endCode = Formatter.getDayCodeFromDateTime(endDateTime)
        var currDay = startDateTime
        var dayCode = Formatter.getDayCodeFromDateTime(currDay)
        dayEventsMap.getOrPut(dayCode) { ArrayList() }.add(event)
        var guard = 0
        while (dayCode != endCode && guard < 400) {
            currDay = currDay.plusDays(1)
            dayCode = Formatter.getDayCodeFromDateTime(currDay)
            dayEventsMap.getOrPut(dayCode) { ArrayList() }.add(event)
            guard++
        }
    }

    val days = ArrayList<DayMonthly>(GRID_DAYS_COUNT)
    var isThisMonth = false
    var value = prevMonthDays - firstDayIndex + 1
    var curDay = targetDate

    for (i in 0 until GRID_DAYS_COUNT) {
        when {
            i < firstDayIndex -> {
                isThisMonth = false
                curDay = firstDayOfMonth.minusMonths(1)
            }

            i == firstDayIndex -> {
                value = 1
                isThisMonth = true
                curDay = targetDate
            }

            value == currMonthDays + 1 -> {
                value = 1
                isThisMonth = false
                curDay = firstDayOfMonth.plusMonths(1)
            }
        }

        val maxVal = curDay.dayOfMonth().maximumValue
        val newDay = curDay.withDayOfMonth(min(value, maxVal))
        val dayCode = Formatter.getDayCodeFromDateTime(newDay)
        val isToday = dayCode == todayCode
        days.add(
            DayMonthly(
                value = value,
                isThisMonth = isThisMonth,
                isToday = isToday,
                code = dayCode,
                weekOfYear = newDay.weekOfWeekyear,
                dayEvents = dayEventsMap[dayCode] ?: ArrayList(),
                indexOnMonthView = i,
                isWeekend = context.isWeekendIndex(i),
            ),
        )
        value++
    }
    return days
}
