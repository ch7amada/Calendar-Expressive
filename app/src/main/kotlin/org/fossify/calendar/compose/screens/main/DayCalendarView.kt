package org.fossify.calendar.compose.screens.main

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.EmptyCalendarState
import org.fossify.calendar.compose.components.EventAgendaCard
import org.fossify.calendar.compose.theme.CalendarCondensedFamily
import org.fossify.calendar.compose.theme.ExpressiveHeroCardShape
import org.fossify.calendar.compose.theme.connectedRowShape
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getFirstDayOfWeekDt
import org.fossify.calendar.extensions.shouldStrikeThrough
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.models.Event
import org.joda.time.DateTime
import org.joda.time.Days
import kotlin.math.abs

private const val DAY_PAGER_COUNT = 20000
private const val DAY_PAGER_CENTER = DAY_PAGER_COUNT / 2

@Composable
fun DayCalendarView(
    anchorDate: DateTime,
    anchorVersion: Int,
    animateToAnchor: Boolean,
    refreshTrigger: Int,
    selectedEventKeys: Set<String>,
    onVisibleDateChange: (DateTime) -> Unit,
    onEventClick: (Event) -> Unit,
    onEventLongClick: (Event) -> Unit,
    onToggleTaskComplete: (Long, Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val requestedDay = remember(anchorDate) { anchorDate.withTimeAtStartOfDay() }
    var anchorDay by rememberSaveable { mutableStateOf(requestedDay) }
    var lastTodayAnchor by rememberSaveable { mutableLongStateOf(Long.MIN_VALUE) }
    val pagerState = rememberPagerState(
        initialPage = DAY_PAGER_CENTER,
        pageCount = { DAY_PAGER_COUNT },
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(requestedDay, anchorVersion) {
        if (animateToAnchor) {
            if (lastTodayAnchor == anchorDate.millis) return@LaunchedEffect
            lastTodayAnchor = anchorDate.millis
            // Keep the visible page mapped to its date while the pager moves to Today.
            val targetPage = DAY_PAGER_CENTER + Days.daysBetween(anchorDay.toLocalDate(), requestedDay.toLocalDate()).days
            if (targetPage in 0 until DAY_PAGER_COUNT) {
                pagerState.animateScrollToPage(targetPage)
                return@LaunchedEffect
            }
        }

        anchorDay = requestedDay
        if (pagerState.currentPage != DAY_PAGER_CENTER) {
            if (abs(pagerState.currentPage - DAY_PAGER_CENTER) <= 3) {
                pagerState.animateScrollToPage(DAY_PAGER_CENTER)
            } else {
                pagerState.scrollToPage(DAY_PAGER_CENTER)
            }
        }
    }

    val currentDate = anchorDay.plusDays(pagerState.currentPage - DAY_PAGER_CENTER)

    LaunchedEffect(pagerState.currentPage, anchorDay) {
        onVisibleDateChange(anchorDay.plusDays(pagerState.currentPage - DAY_PAGER_CENTER))
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Expressive Week Strip Scrubber for 1-tap sibling day switching
        WeekStripBar(
            focusedDate = currentDate,
            onSelectDate = { picked ->
                val diffDays = Days.daysBetween(anchorDay, picked.withTimeAtStartOfDay()).days
                val targetPage = (DAY_PAGER_CENTER + diffDays).coerceIn(0, DAY_PAGER_COUNT - 1)
                coroutineScope.launch { pagerState.animateScrollToPage(targetPage) }
            },
            onPrevDay = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                }
            },
            onNextDay = {
                coroutineScope.launch {
                    pagerState.animateScrollToPage(
                        (pagerState.currentPage + 1).coerceAtMost(DAY_PAGER_COUNT - 1),
                    )
                }
            },
        )

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = 1,
        ) { page ->
            val pageDate = anchorDay.plusDays(page - DAY_PAGER_CENTER)
            DayPageContent(
                date = pageDate,
                refreshTrigger = refreshTrigger,
                selectedEventKeys = selectedEventKeys,
                onEventClick = onEventClick,
                onEventLongClick = onEventLongClick,
                onToggleTaskComplete = onToggleTaskComplete,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WeekStripBar(
    focusedDate: DateTime,
    onSelectDate: (DateTime) -> Unit,
    onPrevDay: () -> Unit,
    onNextDay: () -> Unit,
) {
    val context = LocalContext.current
    val todayCode = remember { Formatter.getTodayCode() }
    val weekStart = remember(focusedDate, context.config.firstDayOfWeek) {
        val firstDay = context.config.firstDayOfWeek
        var d = focusedDate.withTimeAtStartOfDay()
        while (d.dayOfWeek != firstDay) {
            d = d.minusDays(1)
        }
        d
    }
    val resources = LocalResources.current
    val dayLetters = remember(resources) {
        resources.getStringArray(org.fossify.commons.R.array.week_day_letters)
    }
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(24.dp),
        color = colors.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onPrevDay,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronLeft,
                    contentDescription = stringResource(R.string.accessibility_previous_day),
                    modifier = Modifier.size(20.dp),
                )
            }
            for (i in 0 until 7) {
                val day = weekStart.plusDays(i)
                val dayCode = Formatter.getDayCodeFromDateTime(day)
                val isSelected = dayCode == Formatter.getDayCodeFromDateTime(focusedDate)
                val isToday = dayCode == todayCode
                val bg by animateColorAsState(
                    targetValue = when {
                        isSelected -> colors.primary
                        isToday -> colors.primaryContainer
                        else -> Color.Transparent
                    },
                    animationSpec = motion.fastEffectsSpec(),
                    label = "day_strip_bg",
                )
                val fg by animateColorAsState(
                    targetValue = when {
                        isSelected -> colors.onPrimary
                        isToday -> colors.onPrimaryContainer
                        else -> colors.onSurface
                    },
                    animationSpec = motion.fastEffectsSpec(),
                    label = "day_strip_fg",
                )
                val corner by animateDpAsState(
                    targetValue = if (isSelected) 12.dp else 20.dp,
                    animationSpec = motion.fastSpatialSpec(),
                    label = "day_strip_corner",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(corner.coerceAtLeast(0.dp)))
                        .background(bg)
                        .clickable { onSelectDate(day) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = dayLetters[day.dayOfWeek - 1],
                        style = MaterialTheme.typography.labelSmall,
                        color = fg.copy(alpha = if (isSelected) 0.9f else 0.7f),
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                        color = fg,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            IconButton(
                onClick = onNextDay,
                modifier = Modifier.size(34.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = stringResource(R.string.accessibility_next_day),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun DayPageContent(
    date: DateTime,
    refreshTrigger: Int,
    selectedEventKeys: Set<String>,
    onEventClick: (Event) -> Unit,
    onEventLongClick: (Event) -> Unit,
    onToggleTaskComplete: (Long, Long, Boolean) -> Unit,
) {
    val context = LocalContext.current
    val config = context.config
    val dayCode = remember(date) { Formatter.getDayCodeFromDateTime(date) }
    val todayCode = remember { Formatter.getTodayCode() }
    val isToday = dayCode == todayCode
    val replaceDesc = config.replaceDescription
    val dimPast = config.dimPastEvents
    val dimCompleted = config.dimCompletedTasks

    var events by remember(dayCode) { mutableStateOf<List<Event>>(emptyList()) }

    LaunchedEffect(dayCode, refreshTrigger) {
        val loaded = withContext(Dispatchers.IO) {
            val startTS = Formatter.getDayStartTS(dayCode)
            val endTS = Formatter.getDayEndTS(dayCode)
            context.eventsHelper.getEventsBlocking(startTS, endTS)
                .sortedWith(
                    compareBy<Event>({ !it.getIsAllDay() }, { it.startTS }, { it.endTS }, { it.title }),
                )
        }
        events = loaded
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        item(key = "hero_$dayCode") {
            Column {
                DayHeroCard(
                    date = date,
                    isToday = isToday,
                    eventCount = events.size,
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        if (events.isEmpty()) {
            item(key = "empty_$dayCode") {
                EmptyCalendarState(
                    title = stringResource(R.string.no_events_scheduled),
                )
            }
        } else {
            itemsIndexed(
                items = events,
                key = { _, it -> "${it.id}_${it.startTS}" },
            ) { index, event ->
                val startTime = Formatter.getTimeFromTS(context, event.startTS)
                val endTime = Formatter.getTimeFromTS(context, event.endTS)
                val timeLabel = when {
                    event.getIsAllDay() -> stringResource(R.string.all_day)
                    startTime == endTime -> startTime
                    else -> "$startTime – $endTime"
                }
                val dimmed = if (event.isTask()) {
                    dimCompleted && event.isTaskCompleted()
                } else {
                    dimPast && event.isPastEvent
                }
                val key = "${event.id}_${event.startTS}"

                EventAgendaCard(
                    title = event.title,
                    timeLabel = timeLabel,
                    accentColorInt = event.color,
                    shape = connectedRowShape(first = index == 0, last = index == events.lastIndex),
                    subtitle = if (replaceDesc) "" else event.description,
                    location = event.location,
                    isTask = event.isTask(),
                    isTaskCompleted = event.isTaskCompleted(),
                    isRepeatable = event.repeatInterval > 0,
                    isDimmed = dimmed,
                    isStrikethrough = event.shouldStrikeThrough(),
                    isSelected = selectedEventKeys.contains(key),
                    onClick = { onEventClick(event) },
                    onLongClick = { onEventLongClick(event) },
                    onToggleTaskComplete = if (event.isTask() && event.id != null) {
                        { onToggleTaskComplete(event.id!!, event.startTS, !event.isTaskCompleted()) }
                    } else {
                        null
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DayHeroCard(
    date: DateTime,
    isToday: Boolean,
    eventCount: Int,
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val weekdayName = remember(date) { date.toString("EEEE") }
    val monthAndYear = remember(date) {
        "${Formatter.getMonthName(context, date.monthOfYear)} ${date.year}"
    }
    val cardContainer = if (isToday) colors.primaryContainer else colors.surfaceContainerHigh
    val cardContent = if (isToday) colors.onPrimaryContainer else colors.onSurface
    val innerPillContainer = if (isToday) colors.primary else colors.surfaceContainerLow
    val innerPillContent = if (isToday) colors.onPrimary else colors.onSurface

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveHeroCardShape,
        color = cardContainer,
        contentColor = cardContent,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontFamily = CalendarCondensedFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 52.sp,
                            lineHeight = 52.sp,
                        ),
                        color = cardContent,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = weekdayName,
                            style = MaterialTheme.typography.headlineSmallEmphasized,
                            color = cardContent,
                        )
                        Text(
                            text = monthAndYear,
                            style = MaterialTheme.typography.bodyMedium,
                            color = cardContent.copy(alpha = 0.8f),
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = innerPillContainer,
                contentColor = innerPillContent,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (isToday) {
                            stringResource(org.fossify.commons.R.string.today)
                        } else {
                            weekdayName
                        },
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "$eventCount",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(innerPillContent.copy(alpha = 0.14f))
                            .padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}
