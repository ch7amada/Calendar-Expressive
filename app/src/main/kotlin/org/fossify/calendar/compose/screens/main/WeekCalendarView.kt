package org.fossify.calendar.compose.screens.main

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.ExpressiveConnectedOptionRow
import org.fossify.calendar.compose.theme.eventContainerColor
import org.fossify.calendar.compose.theme.eventOnContainerColor
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getFirstDayOfWeekDt
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.extensions.shouldStrikeThrough
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.isWeekend
import org.fossify.calendar.models.Event
import org.fossify.commons.helpers.DAY_SECONDS
import org.fossify.commons.helpers.WEEK_SECONDS
import org.joda.time.DateTime
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val WEEK_PAGER_COUNT = 2000
private const val WEEK_PAGER_CENTER = WEEK_PAGER_COUNT / 2
private const val HOURS_IN_DAY = 24
private const val MINUTES_IN_HOUR = 60
private const val MINUTES_IN_DAY = 1440
private val TIME_GUTTER_WIDTH = 52.dp

private data class PlacedTimedEvent(
    val event: Event,
    val startMinutes: Int,
    val endMinutes: Int,
    val column: Int,
    val columnCount: Int,
)

@Composable
fun WeekCalendarView(
    anchorDate: DateTime,
    anchorVersion: Int,
    refreshTrigger: Int,
    onVisibleWeekStartChange: (DateTime) -> Unit,
    onDayHeaderClick: (DateTime) -> Unit,
    onEventClick: (Event) -> Unit,
    onSlotCreateClick: (timestamp: Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config = context.config
    var daysCount by remember(refreshTrigger) { mutableIntStateOf(config.weeklyViewDays.coerceIn(1, 7)) }
    val allowCustomizeDays = config.allowCustomizeDayCount

    val anchorWeekStart = remember(anchorDate, daysCount, config.firstDayOfWeek, config.startWeekWithCurrentDay) {
        context.getFirstDayOfWeekDt(anchorDate)
    }

    val pagerState = rememberPagerState(
        initialPage = WEEK_PAGER_CENTER,
        pageCount = { WEEK_PAGER_COUNT },
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(anchorWeekStart, anchorVersion) {
        if (pagerState.currentPage != WEEK_PAGER_CENTER) {
            if (abs(pagerState.currentPage - WEEK_PAGER_CENTER) <= 3) {
                pagerState.animateScrollToPage(WEEK_PAGER_CENTER)
            } else {
                pagerState.scrollToPage(WEEK_PAGER_CENTER)
            }
        }
    }

    val visibleWeekStart = anchorWeekStart.plusDays((pagerState.currentPage - WEEK_PAGER_CENTER) * daysCount)

    LaunchedEffect(visibleWeekStart) {
        onVisibleWeekStartChange(visibleWeekStart)
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Inline week range & day-count selector
        WeekHeaderControls(
            weekStart = visibleWeekStart,
            daysCount = daysCount,
            allowCustomizeDays = allowCustomizeDays,
            onPrevWeek = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                }
            },
            onNextWeek = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(
                        (pagerState.currentPage + 1).coerceAtMost(WEEK_PAGER_COUNT - 1),
                    )
                }
            },
            onDaysCountChange = { newDays ->
                daysCount = newDays
                config.weeklyViewDays = newDays
            },
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = 1,
        ) { page ->
            val pageStart = anchorWeekStart.plusDays((page - WEEK_PAGER_CENTER) * daysCount)
            WeekPageContent(
                weekStart = pageStart,
                daysCount = daysCount,
                refreshTrigger = refreshTrigger,
                onDayHeaderClick = onDayHeaderClick,
                onEventClick = onEventClick,
                onSlotCreateClick = onSlotCreateClick,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WeekHeaderControls(
    weekStart: DateTime,
    daysCount: Int,
    allowCustomizeDays: Boolean,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onDaysCountChange: (Int) -> Unit,
) {
    val context = LocalContext.current
    val weekEnd = weekStart.plusDays((daysCount - 1).coerceAtLeast(0))
    val rangeLabel = remember(weekStart, weekEnd) {
        val startMonth = Formatter.getShortMonthName(context, weekStart.monthOfYear)
        val endMonth = Formatter.getShortMonthName(context, weekEnd.monthOfYear)
        if (weekStart.monthOfYear == weekEnd.monthOfYear) {
            "$startMonth ${weekStart.dayOfMonth}–${weekEnd.dayOfMonth}"
        } else {
            "$startMonth ${weekStart.dayOfMonth} – $endMonth ${weekEnd.dayOfMonth}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onPrevWeek) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous week")
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = rangeLabel,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (context.config.showWeekNumbers) {
                    Text(
                        text = "${stringResource(R.string.week)} ${weekStart.weekOfWeekyear}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onNextWeek) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next week")
            }
        }

        if (allowCustomizeDays) {
            val dayOptions = remember {
                listOf(3 to "3D", 5 to "5D", 7 to "7D")
            }
            val selectedPreset = if (daysCount in listOf(3, 5, 7)) daysCount else 7
            ExpressiveConnectedOptionRow(
                options = dayOptions,
                selected = selectedPreset,
                onSelect = onDaysCountChange,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
private fun WeekPageContent(
    weekStart: DateTime,
    daysCount: Int,
    refreshTrigger: Int,
    onDayHeaderClick: (DateTime) -> Unit,
    onEventClick: (Event) -> Unit,
    onSlotCreateClick: (timestamp: Long) -> Unit,
) {
    val context = LocalContext.current
    val config = context.config
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val todayCode = remember { Formatter.getTodayCode() }
    val highlightWeekends = config.highlightWeekends
    val weekendColor = Color(config.highlightWeekendsColor)
    val dimPast = config.dimPastEvents
    val dimCompleted = config.dimCompletedTasks
    val showMidnightAtTop = config.showMidnightSpanningEventsAtTop

    val hourHeight: Dp = remember(config.weeklyViewItemHeightMultiplier) {
        (58f * config.weeklyViewItemHeightMultiplier.coerceIn(0.6f, 2.2f)).dp
    }
    val density = LocalDensity.current
    val scrollState = rememberScrollState()

    var events by remember(weekStart, daysCount) { mutableStateOf<List<Event>>(emptyList()) }
    var selectedSlot by remember(weekStart) { mutableStateOf<Pair<Int, Int>?>(null) }

    LaunchedEffect(weekStart, daysCount, refreshTrigger) {
        events = withContext(Dispatchers.IO) {
            val startTS = weekStart.seconds()
            val endTS = startTS + 2 * WEEK_SECONDS
            context.eventsHelper.getEventsBlocking(startTS - DAY_SECONDS, endTS)
        }
    }

    LaunchedEffect(weekStart) {
        val initialY = with(density) { (hourHeight * config.startWeeklyAt).roundToPx() }
        scrollState.scrollTo(initialY)
    }

    val days = remember(weekStart, daysCount) {
        (0 until daysCount).map { weekStart.plusDays(it) }
    }
    val dayCodes = remember(days) { days.map { Formatter.getDayCodeFromDateTime(it) } }

    val (allDayEvents, timedByDay) = remember(events, dayCodes, showMidnightAtTop) {
        partitionWeekEvents(events, dayCodes, showMidnightAtTop)
    }

    val resources = LocalResources.current
    val shortWeekdays = remember(resources) {
        resources.getStringArray(org.fossify.commons.R.array.week_days_short)
    }
    val letterWeekdays = remember(resources) {
        resources.getStringArray(org.fossify.commons.R.array.week_day_letters)
    }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Day Header Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 6.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spacer(modifier = Modifier.width(TIME_GUTTER_WIDTH))
                days.forEachIndexed { idx, day ->
                    val code = dayCodes[idx]
                    val isToday = code == todayCode
                    val dayLabel = if (daysCount <= 5) {
                        shortWeekdays[day.dayOfWeek - 1]
                    } else {
                        letterWeekdays[day.dayOfWeek - 1]
                    }
                    val textColor = when {
                        isToday -> MaterialTheme.colorScheme.onPrimary
                        highlightWeekends && isWeekend(day.dayOfWeek) -> weekendColor
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onDayHeaderClick(day) }
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isToday) {
                                MaterialTheme.colorScheme.primary
                            } else if (highlightWeekends && isWeekend(day.dayOfWeek)) {
                                weekendColor
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                color = textColor,
                            )
                        }
                    }
                }
            }

            // All-day strip
            if (allDayEvents.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, bottom = 4.dp, end = 6.dp),
                ) {
                    Box(
                        modifier = Modifier.width(TIME_GUTTER_WIDTH),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.all_day),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                    days.forEachIndexed { idx, _ ->
                        val code = dayCodes[idx]
                        val dayAllDays = allDayEvents[code].orEmpty()
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 1.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            dayAllDays.take(3).forEach { ev ->
                                val bg = eventContainerColor(ev.color, isDark)
                                val fg = eventOnContainerColor(ev.color, isDark)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { onEventClick(ev) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = bg,
                                ) {
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

            // Scrollable 24-hour grid
            val totalHeight = hourHeight * HOURS_IN_DAY
            val now = remember { DateTime.now() }
            val nowMinuteOffset = remember(now, hourHeight) {
                hourHeight * (now.minuteOfDay / MINUTES_IN_HOUR.toFloat())
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
                    .padding(end = 6.dp, bottom = 72.dp),
            ) {
                // Time Gutter
                Column(
                    modifier = Modifier
                        .width(TIME_GUTTER_WIDTH)
                        .height(totalHeight),
                ) {
                    val hourPattern = remember(config.use24HourFormat) { Formatter.getHourPattern(context) }
                    for (hour in 0 until HOURS_IN_DAY) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(hourHeight),
                            contentAlignment = Alignment.TopEnd,
                        ) {
                            if (hour > 0) {
                                val label = DateTime().withTime(hour, 0, 0, 0).toString(hourPattern)
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 8.dp),
                                )
                            }
                        }
                    }
                }

                // Day Columns Area
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .height(totalHeight),
                ) {
                    val gridWidth = maxWidth
                    val colWidth = gridWidth / daysCount

                    // Horizontal hour lines
                    for (hour in 0 until HOURS_IN_DAY) {
                        HorizontalDivider(
                            modifier = Modifier
                                .fillMaxWidth()
                                .offset(y = hourHeight * hour),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                        )
                    }

                    // Day columns with tap-to-add & timed events
                    Row(modifier = Modifier.fillMaxSize()) {
                        days.forEachIndexed { dayIdx, day ->
                            val code = dayCodes[dayIdx]
                            val isToday = code == todayCode
                            val placedEvents = timedByDay[code].orEmpty()

                            Box(
                                modifier = Modifier
                                    .width(colWidth)
                                    .fillMaxHeight()
                                    .pointerInput(dayIdx, hourHeight) {
                                        detectTapGestures { offset ->
                                            val hourPx = with(density) { hourHeight.toPx() }
                                            val tappedHour = (offset.y / hourPx)
                                                .toInt()
                                                .coerceIn(0, HOURS_IN_DAY - 1)
                                            selectedSlot = dayIdx to tappedHour
                                        }
                                    },
                            ) {
                                // Subtle vertical column divider
                                if (dayIdx > 0) {
                                    Box(
                                        modifier = Modifier
                                            .width(0.5.dp)
                                            .fillMaxHeight()
                                            .background(
                                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                            ),
                                    )
                                }

                                // Highlighted tap-to-create slot
                                if (selectedSlot?.first == dayIdx) {
                                    val slotHour = selectedSlot!!.second
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 2.dp)
                                            .offset(y = hourHeight * slotHour)
                                            .height(hourHeight)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                val ts = day.withTime(slotHour, 0, 0, 0).seconds()
                                                selectedSlot = null
                                                onSlotCreateClick(ts)
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = stringResource(R.string.new_event),
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            )
                                        }
                                    }
                                }

                                // Timed events
                                placedEvents.forEach { placed ->
                                    val topDp = hourHeight * (placed.startMinutes / MINUTES_IN_HOUR.toFloat())
                                    val durationMinutes = (placed.endMinutes - placed.startMinutes).coerceAtLeast(25)
                                    val heightDp = maxOf(
                                        22.dp,
                                        hourHeight * (durationMinutes / MINUTES_IN_HOUR.toFloat()),
                                    )
                                    val itemWidth = colWidth / placed.columnCount
                                    val leftDp = itemWidth * placed.column
                                    val ev = placed.event
                                    val dimmed = if (ev.isTask()) {
                                        dimCompleted && ev.isTaskCompleted()
                                    } else {
                                        dimPast && ev.isPastEvent
                                    }

                                    val bg = eventContainerColor(ev.color, isDark)
                                    val fg = eventOnContainerColor(ev.color, isDark)

                                    Surface(
                                        modifier = Modifier
                                            .offset(x = leftDp, y = topDp)
                                            .width((itemWidth - 2.dp).coerceAtLeast(12.dp))
                                            .height((heightDp - 2.dp).coerceAtLeast(18.dp))
                                            .padding(start = 1.dp, top = 1.dp)
                                            .alpha(if (dimmed) 0.55f else 1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onEventClick(ev) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = bg,
                                    ) {
                                        Row(modifier = Modifier.fillMaxSize()) {
                                            Box(
                                                modifier = Modifier
                                                    .width(3.dp)
                                                    .fillMaxHeight()
                                                    .background(Color(ev.color)),
                                            )
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 4.dp, vertical = 2.dp),
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    if (ev.isTask()) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.CheckCircle,
                                                            contentDescription = null,
                                                            tint = fg,
                                                            modifier = Modifier.size(10.dp),
                                                        )
                                                        Spacer(modifier = Modifier.width(2.dp))
                                                    }
                                                    Text(
                                                        text = ev.title,
                                                        fontSize = 11.sp,
                                                        lineHeight = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = fg,
                                                        maxLines = if (heightDp > 44.dp) 3 else 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textDecoration = if (ev.shouldStrikeThrough()) {
                                                            TextDecoration.LineThrough
                                                        } else {
                                                            TextDecoration.None
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Live current-time indicator bar on Today
                                if (isToday) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .offset(y = nowMinuteOffset - 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(2.dp)
                                                .background(MaterialTheme.colorScheme.primary),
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
}

private fun partitionWeekEvents(
    events: List<Event>,
    dayCodes: List<String>,
    showMidnightAtTop: Boolean,
): Pair<Map<String, List<Event>>, Map<String, List<PlacedTimedEvent>>> {
    val dayCodeSet = dayCodes.toHashSet()
    val allDayMap = LinkedHashMap<String, MutableList<Event>>()
    val rawTimedByDay = LinkedHashMap<String, MutableList<Triple<Event, Int, Int>>>()

    for (event in events) {
        val startDt = Formatter.getDateTimeFromTS(event.startTS)
        val endDt = Formatter.getDateTimeFromTS(event.endTS)
        val startCode = Formatter.getDayCodeFromDateTime(startDt)
        val endCode = Formatter.getDayCodeFromDateTime(endDt)
        val isAllDay = event.getIsAllDay()
        val goesToTop = isAllDay || (showMidnightAtTop && startCode != endCode)

        var curr = startDt
        var currCode = startCode
        var guard = 0
        while (guard < 60) {
            if (currCode in dayCodeSet) {
                if (goesToTop) {
                    allDayMap.getOrPut(currCode) { mutableListOf() }.add(event)
                } else {
                    val startMin = if (currCode == startCode) startDt.minuteOfDay else 0
                    val endMin = if (currCode == endCode) {
                        max(startMin + 30, endDt.minuteOfDay)
                    } else {
                        MINUTES_IN_DAY
                    }
                    rawTimedByDay.getOrPut(currCode) { mutableListOf() }
                        .add(Triple(event, startMin, min(endMin, MINUTES_IN_DAY)))
                }
            }
            if (currCode == endCode) break
            curr = curr.plusDays(1)
            currCode = Formatter.getDayCodeFromDateTime(curr)
            guard++
        }
    }

    val placedMap = LinkedHashMap<String, List<PlacedTimedEvent>>()
    rawTimedByDay.forEach { (code, items) ->
        placedMap[code] = packOverlappingEvents(items)
    }

    return allDayMap to placedMap
}

private fun packOverlappingEvents(
    items: List<Triple<Event, Int, Int>>,
): List<PlacedTimedEvent> {
    if (items.isEmpty()) return emptyList()
    val sorted = items.sortedWith(compareBy<Triple<Event, Int, Int>> { it.second }.thenBy { it.third })
    val result = mutableListOf<PlacedTimedEvent>()

    // Partition into connected overlap clusters so column counts stay minimal per cluster
    var clusterStart = 0
    while (clusterStart < sorted.size) {
        var clusterEndMax = sorted[clusterStart].third
        var clusterEnd = clusterStart + 1
        while (clusterEnd < sorted.size && sorted[clusterEnd].second < clusterEndMax) {
            clusterEndMax = max(clusterEndMax, sorted[clusterEnd].third)
            clusterEnd++
        }

        val cluster = sorted.subList(clusterStart, clusterEnd)
        val columnEndTimes = mutableListOf<Int>()
        val assigned = mutableListOf<Pair<Triple<Event, Int, Int>, Int>>()

        for (item in cluster) {
            var placedCol = -1
            for (c in columnEndTimes.indices) {
                if (columnEndTimes[c] <= item.second) {
                    placedCol = c
                    columnEndTimes[c] = item.third
                    break
                }
            }
            if (placedCol == -1) {
                placedCol = columnEndTimes.size
                columnEndTimes.add(item.third)
            }
            assigned.add(item to placedCol)
        }

        val colCount = columnEndTimes.size.coerceAtLeast(1)
        assigned.forEach { (triple, col) ->
            result.add(
                PlacedTimedEvent(
                    event = triple.first,
                    startMinutes = triple.second,
                    endMinutes = triple.third,
                    column = col,
                    columnCount = colCount,
                ),
            )
        }
        clusterStart = clusterEnd
    }
    return result
}
