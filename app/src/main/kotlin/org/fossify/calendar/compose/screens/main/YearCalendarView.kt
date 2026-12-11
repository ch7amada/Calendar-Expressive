package org.fossify.calendar.compose.screens.main

import android.util.SparseArray
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getProperDayIndexInWeek
import org.fossify.calendar.extensions.isWeekendIndex
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.extensions.withFirstDayOfWeekToFront
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.models.DayYearly
import org.joda.time.DateTime
import kotlin.math.abs

private const val YEAR_PAGER_COUNT = 200
private const val YEAR_PAGER_CENTER = YEAR_PAGER_COUNT / 2

@Composable
fun YearCalendarView(
    anchorYear: Int,
    anchorVersion: Int,
    refreshTrigger: Int,
    onVisibleYearChange: (Int) -> Unit,
    onMonthClick: (DateTime) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(
        initialPage = YEAR_PAGER_CENTER,
        pageCount = { YEAR_PAGER_COUNT },
    )
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(anchorYear, anchorVersion) {
        if (pagerState.currentPage != YEAR_PAGER_CENTER) {
            if (abs(pagerState.currentPage - YEAR_PAGER_CENTER) <= 3) {
                pagerState.animateScrollToPage(YEAR_PAGER_CENTER)
            } else {
                pagerState.scrollToPage(YEAR_PAGER_CENTER)
            }
        }
    }

    LaunchedEffect(pagerState.currentPage, anchorYear) {
        onVisibleYearChange(anchorYear + (pagerState.currentPage - YEAR_PAGER_CENTER))
    }

    val currentYear = anchorYear + (pagerState.currentPage - YEAR_PAGER_CENTER)

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
                    }
                },
            ) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous year")
            }
            Text(
                text = currentYear.toString(),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
            )
            IconButton(
                onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(
                            (pagerState.currentPage + 1).coerceAtMost(YEAR_PAGER_COUNT - 1),
                        )
                    }
                },
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next year")
            }
        }

        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            beyondViewportPageCount = 1,
        ) { page ->
            val year = anchorYear + (page - YEAR_PAGER_CENTER)
            YearPageGrid(
                year = year,
                refreshTrigger = refreshTrigger,
                onMonthClick = onMonthClick,
            )
        }
    }
}

@Composable
private fun YearPageGrid(
    year: Int,
    refreshTrigger: Int,
    onMonthClick: (DateTime) -> Unit,
) {
    val context = LocalContext.current
    val config = context.config
    val today = remember { DateTime.now() }
    val resources = LocalResources.current
    val weekdayLetters = remember(config.firstDayOfWeek, resources) {
        context.withFirstDayOfWeekToFront(
            resources.getStringArray(org.fossify.commons.R.array.week_day_letters).toList(),
        )
    }

    var yearEvents by remember(year) { mutableStateOf(SparseArray<ArrayList<DayYearly>>(12)) }

    LaunchedEffect(year, refreshTrigger) {
        yearEvents = withContext(Dispatchers.IO) {
            val startDateTime = DateTime().withTime(0, 0, 0, 0).withDate(year, 1, 1)
            val startTS = startDateTime.seconds()
            val endTS = startDateTime.plusYears(1).minusSeconds(1).seconds()
            val events = context.eventsHelper.getEventsBlocking(startTS, endTS)
            val arr = SparseArray<ArrayList<DayYearly>>(12)

            fun markDay(dt: DateTime, color: Int) {
                if (dt.year != year) return
                val m = dt.monthOfYear
                val d = dt.dayOfMonth
                if (arr[m] == null) {
                    val list = ArrayList<DayYearly>(33)
                    for (i in 0..32) list.add(DayYearly())
                    arr.put(m, list)
                }
                arr[m][d].addColor(color)
            }

            events.forEach { ev ->
                val startDt = Formatter.getDateTimeFromTS(ev.startTS)
                val endDt = Formatter.getDateTimeFromTS(ev.endTS)
                val endCode = Formatter.getDayCodeFromDateTime(endDt)
                var curr = startDt
                markDay(curr, ev.color)
                var guard = 0
                while (Formatter.getDayCodeFromDateTime(curr) != endCode && guard < 370) {
                    curr = curr.plusDays(1)
                    markDay(curr, ev.color)
                    guard++
                }
            }
            arr
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val columns = when {
            maxWidth >= 900.dp -> 4
            maxWidth >= 600.dp -> 3
            else -> 2
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(12, key = { "${year}_${it + 1}" }) { index ->
                val monthNumber = index + 1
                val isCurrentMonth = year == today.year && monthNumber == today.monthOfYear
                MiniMonthCard(
                    year = year,
                    month = monthNumber,
                    today = today,
                    isCurrentMonth = isCurrentMonth,
                    weekdayLetters = weekdayLetters,
                    monthDaysData = yearEvents[monthNumber],
                    highlightWeekends = config.highlightWeekends,
                    weekendColor = Color(config.highlightWeekendsColor),
                    onClick = { onMonthClick(DateTime().withDate(year, monthNumber, 1)) },
                )
            }
        }
    }
}

@Composable
private fun MiniMonthCard(
    year: Int,
    month: Int,
    today: DateTime,
    isCurrentMonth: Boolean,
    weekdayLetters: List<String>,
    monthDaysData: ArrayList<DayYearly>?,
    highlightWeekends: Boolean,
    weekendColor: Color,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val monthDate = remember(year, month) { DateTime().withDate(year, month, 1) }
    val monthName = remember(month) { Formatter.getMonthName(context, month) }
    val firstDayIndex = remember(monthDate, context.config.firstDayOfWeek) {
        context.getProperDayIndexInWeek(monthDate)
    }
    val daysInMonth = remember(monthDate) { monthDate.dayOfMonth().maximumValue }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        color = if (isCurrentMonth) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        border = if (isCurrentMonth) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f))
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
        ) {
            Text(
                text = monthName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (isCurrentMonth) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
            )

            Row(modifier = Modifier.fillMaxWidth()) {
                weekdayLetters.forEachIndexed { idx, letter ->
                    Text(
                        text = letter,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (highlightWeekends && context.isWeekendIndex(idx)) {
                            weekendColor
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            var dayNum = 1
            for (row in 0 until 6) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        if (cellIndex < firstDayIndex || dayNum > daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f))
                        } else {
                            val d = dayNum
                            dayNum++
                            val isToday = isCurrentMonth && d == today.dayOfMonth
                            val colors = monthDaysData?.getOrNull(d)?.eventColors
                            val dotColor = colors?.firstOrNull()?.let { Color(it) }
                            val textColor = when {
                                isToday -> MaterialTheme.colorScheme.onPrimary
                                highlightWeekends && context.isWeekendIndex(col) -> weekendColor
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = d.toString(),
                                        fontSize = 10.sp,
                                        lineHeight = 12.sp,
                                        fontWeight = if (isToday || dotColor != null) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        color = textColor,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(3.5.dp)
                                        .clip(CircleShape)
                                        .background(dotColor ?: Color.Transparent),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
