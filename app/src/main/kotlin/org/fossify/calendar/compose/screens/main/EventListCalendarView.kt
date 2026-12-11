package org.fossify.calendar.compose.screens.main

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.EmptyCalendarState
import org.fossify.calendar.compose.components.EventAgendaCard
import org.fossify.calendar.compose.theme.CalendarCondensedFamily
import org.fossify.calendar.compose.theme.connectedRowShape
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getEventListItems
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.helpers.FETCH_INTERVAL
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.MIN_EVENTS_TRESHOLD
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.ListEvent
import org.fossify.calendar.models.ListItem
import org.fossify.calendar.models.ListSectionDay
import org.fossify.calendar.models.ListSectionMonth
import org.joda.time.DateTime

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EventListCalendarView(
    refreshTrigger: Int,
    scrollToTodayTrigger: Int,
    selectedEventKeys: Set<String>,
    onScrolledAwayChanged: (Boolean) -> Unit,
    onEventClick: (ListEvent) -> Unit,
    onEventLongClick: (ListEvent) -> Unit,
    onToggleTaskComplete: (Long, Long, Boolean) -> Unit,
    onCreateEvent: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config = context.config
    val dimPast = config.dimPastEvents
    val dimCompleted = config.dimCompletedTasks
    val replaceDesc = config.replaceDescription

    var minFetchedTS by remember {
        mutableLongStateOf(DateTime().minusMinutes(config.displayPastEvents).seconds())
    }
    var maxFetchedTS by remember {
        mutableLongStateOf(DateTime().plusMonths(6).seconds())
    }
    var events by remember { mutableStateOf<List<Event>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isLoadingMore by remember { mutableStateOf(false) }

    val listItems: List<ListItem> = remember(events, replaceDesc) {
        context.getEventListItems(events)
    }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(refreshTrigger) {
        isLoading = events.isEmpty()
        val (loaded, updatedMax) = withContext(Dispatchers.IO) {
            var toTS = maxFetchedTS
            var fetched = context.eventsHelper.getEventsBlocking(minFetchedTS, toTS)
            if (fetched.size < MIN_EVENTS_TRESHOLD) {
                toTS += FETCH_INTERVAL
                fetched = context.eventsHelper.getEventsBlocking(minFetchedTS, toTS)
            }
            fetched to toTS
        }
        maxFetchedTS = updatedMax
        events = loaded
        isLoading = false
    }

    val firstNonPastIndex = remember(listItems) {
        listItems.indexOfFirst { it is ListSectionDay && !it.isPastSection }
    }

    LaunchedEffect(scrollToTodayTrigger) {
        if (scrollToTodayTrigger > 0) {
            val targetIndex = when {
                firstNonPastIndex >= 0 -> firstNonPastIndex + 1
                listItems.isNotEmpty() -> 0
                else -> -1
            }
            if (targetIndex >= 0) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    val hasScrolledAway by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 1 }
    }
    LaunchedEffect(hasScrolledAway) {
        onScrolledAwayChanged(hasScrolledAway)
    }

    fun loadPreviousPeriod() {
        if (isLoadingMore) return
        isLoadingMore = true
        coroutineScope.launch {
            val oldMin = minFetchedTS
            val newMin = oldMin - FETCH_INTERVAL
            val earlier = withContext(Dispatchers.IO) {
                context.eventsHelper.getEventsBlocking(newMin, oldMin - 1)
            }
            minFetchedTS = newMin
            val existingKeys = events.map { "${it.id}_${it.startTS}" }.toHashSet()
            val merged = earlier.filter { "${it.id}_${it.startTS}" !in existingKeys } + events
            events = merged
            isLoadingMore = false
        }
    }

    fun loadNextPeriod() {
        if (isLoadingMore) return
        isLoadingMore = true
        coroutineScope.launch {
            val oldMax = maxFetchedTS
            val newMax = oldMax + FETCH_INTERVAL
            val later = withContext(Dispatchers.IO) {
                context.eventsHelper.getEventsBlocking(oldMax + 1, newMax)
            }
            maxFetchedTS = newMax
            val existingKeys = events.map { "${it.id}_${it.startTS}" }.toHashSet()
            val merged = events + later.filter { "${it.id}_${it.startTS}" !in existingKeys }
            events = merged
            isLoadingMore = false
        }
    }

    if (isLoading) {
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            ContainedLoadingIndicator()
        }
        return
    }

    if (listItems.isEmpty()) {
        val emptyMsg = if (config.displayCalendars.isEmpty()) {
            stringResource(R.string.everything_filtered_out)
        } else {
            stringResource(R.string.no_upcoming_events)
        }
        Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            EmptyCalendarState(
                title = emptyMsg,
                actionLabel = stringResource(R.string.create_new_event),
                onActionClick = onCreateEvent,
                icon = Icons.Rounded.Add,
            )
        }
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        item(key = "load_earlier") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                FilledTonalButton(
                    onClick = ::loadPreviousPeriod,
                    enabled = !isLoadingMore,
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(R.string.display_past_events))
                }
            }
        }

        itemsIndexed(
            items = listItems,
            key = { _, item ->
                when (item) {
                    is ListSectionMonth -> "month_${item.title}"
                    is ListSectionDay -> "day_${item.code}"
                    is ListEvent -> "ev_${item.id}_${item.startTS}"
                    else -> item.hashCode()
                }
            },
        ) { index, item ->
            when (item) {
                is ListSectionMonth -> {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 18.dp, bottom = 6.dp, start = 4.dp),
                    )
                }

                is ListSectionDay -> {
                    ScheduleDayHeader(section = item)
                }

                is ListEvent -> {
                    val isFirstInGroup = listItems.getOrNull(index - 1) !is ListEvent
                    val isLastInGroup = listItems.getOrNull(index + 1) !is ListEvent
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
                    val key = "${item.id}_${item.startTS}"

                    EventAgendaCard(
                        title = item.title,
                        timeLabel = timeLabel,
                        accentColorInt = item.color,
                        shape = connectedRowShape(first = isFirstInGroup, last = isLastInGroup),
                        subtitle = if (replaceDesc) "" else item.description,
                        location = item.location,
                        isTask = item.isTask,
                        isTaskCompleted = item.isTaskCompleted,
                        isRepeatable = item.isRepeatable,
                        isDimmed = dimmed,
                        isStrikethrough = item.isTaskCompleted || item.isEventCanceled || item.isAttendeeInviteDeclined,
                        isSelected = selectedEventKeys.contains(key),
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

        item(key = "load_more") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                FilledTonalButton(
                    onClick = ::loadNextPeriod,
                    enabled = !isLoadingMore,
                    shape = CircleShape,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.UnfoldMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(org.fossify.commons.R.string.next))
                }
            }
        }
    }
}

@Composable
private fun ScheduleDayHeader(section: ListSectionDay) {
    val dateTime = remember(section.code) { Formatter.getDateTimeFromCode(section.code) }
    val dayNumber = remember(dateTime) { dateTime.dayOfMonth.toString() }
    val weekday = remember(dateTime) { dateTime.toString("EEEE") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (section.isToday) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        ) {
            Text(
                text = dayNumber,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = CalendarCondensedFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (section.isToday) {
                    MaterialTheme.colorScheme.onPrimary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
        }
        Text(
            text = weekday,
            style = MaterialTheme.typography.titleSmall,
            color = if (section.isToday) {
                MaterialTheme.colorScheme.primary
            } else if (section.isPastSection) {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        if (section.isToday) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = stringResource(org.fossify.commons.R.string.today),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }
    }
}
