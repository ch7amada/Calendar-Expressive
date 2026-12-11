package org.fossify.calendar.compose.screens.main

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewDay
import androidx.compose.material.icons.outlined.CalendarViewMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CalendarViewDay
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.NavigationItemIconPosition
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarArrangement
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.ShortNavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.CalendarColorDot
import org.fossify.calendar.compose.components.CalendarSelectionBar
import org.fossify.calendar.compose.components.EmptyCalendarState
import org.fossify.calendar.compose.components.EventAgendaCard
import org.fossify.calendar.compose.components.ExpressiveCalendarFilterDialog
import org.fossify.calendar.compose.components.ExpressiveDatePickerDialog
import org.fossify.calendar.compose.components.ExpressiveSingleChoiceDialog
import org.fossify.calendar.compose.theme.connectedRowShape
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getEventListItems
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.helpers.DAILY_VIEW
import org.fossify.calendar.helpers.EVENTS_LIST_VIEW
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.MAX_SEARCH_YEAR
import org.fossify.calendar.helpers.MIN_EVENTS_TRESHOLD
import org.fossify.calendar.helpers.MONTHLY_DAILY_VIEW
import org.fossify.calendar.helpers.MONTHLY_VIEW
import org.fossify.calendar.helpers.TYPE_EVENT
import org.fossify.calendar.helpers.TYPE_TASK
import org.fossify.calendar.helpers.WEEKLY_VIEW
import org.fossify.calendar.helpers.YEARLY_VIEW
import org.fossify.calendar.models.CalendarEntity
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.ListEvent
import org.fossify.calendar.models.ListItem
import org.fossify.calendar.models.ListSectionDay
import org.fossify.calendar.models.ListSectionMonth
import org.joda.time.DateTime

data class CalendarNavTarget(
    val tabIndex: Int,
    val focusDate: DateTime = DateTime.now(),
)

data class SelectedCalendarEvent(
    val id: Long,
    val occurrenceTS: Long,
    val isRepeatable: Boolean,
    val isTask: Boolean,
) {
    val key: String get() = "${id}_$occurrenceTS"
}

private enum class CalendarMainTab(
    val viewType: Int,
    @param:StringRes val labelRes: Int,
    val outlineIcon: ImageVector,
    val filledIcon: ImageVector,
) {
    AGENDA(
        EVENTS_LIST_VIEW,
        R.string.tab_agenda,
        Icons.AutoMirrored.Outlined.ViewList,
        Icons.AutoMirrored.Rounded.ViewList,
    ),
    DAY(
        DAILY_VIEW,
        R.string.daily,
        Icons.Outlined.CalendarViewDay,
        Icons.Rounded.CalendarViewDay,
    ),
    WEEK(
        WEEKLY_VIEW,
        R.string.weekly,
        Icons.Outlined.CalendarViewWeek,
        Icons.Rounded.CalendarViewWeek,
    ),
    MONTH(
        MONTHLY_VIEW,
        R.string.monthly,
        Icons.Outlined.CalendarMonth,
        Icons.Rounded.CalendarMonth,
    ),
    YEAR(
        YEARLY_VIEW,
        R.string.yearly,
        Icons.Outlined.CalendarViewMonth,
        Icons.Rounded.CalendarViewMonth,
    ),
}

private fun viewTypeToTabIndex(viewType: Int): Int = when (viewType) {
    EVENTS_LIST_VIEW -> CalendarMainTab.AGENDA.ordinal
    DAILY_VIEW -> CalendarMainTab.DAY.ordinal
    WEEKLY_VIEW -> CalendarMainTab.WEEK.ordinal
    MONTHLY_VIEW, MONTHLY_DAILY_VIEW -> CalendarMainTab.MONTH.ordinal
    YEARLY_VIEW -> CalendarMainTab.YEAR.ordinal
    else -> CalendarMainTab.MONTH.ordinal
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CalendarMainScreen(
    initialViewType: Int,
    initialFocusDate: DateTime,
    externalNavVersion: Int,
    refreshTrigger: Int,
    isRefreshingCalDAV: Boolean,
    calendars: List<CalendarEntity>,
    onViewTypeSelected: (Int) -> Unit,
    onOpenEvent: (eventId: Long, occurrenceTS: Long, isTask: Boolean, isTaskCompleted: Boolean) -> Unit,
    onCreateNewEvent: (dayCode: String, allowChangingDay: Boolean, startTimestamp: Long?) -> Unit,
    onCreateNewTask: (dayCode: String, allowChangingDay: Boolean, startTimestamp: Long?) -> Unit,
    onToggleTaskComplete: (eventId: Long, occurrenceTS: Long, completed: Boolean) -> Unit,
    onDeleteEvents: (List<SelectedCalendarEvent>) -> Unit,
    onShareEvents: (List<Long>) -> Unit,
    onUpdateDisplayCalendars: (Set<String>) -> Unit,
    onRefreshCalDAV: () -> Unit,
    onManageHolidays: () -> Unit,
    onAddBirthdays: () -> Unit,
    onAddAnniversaries: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val context = LocalContext.current
    val config = context.config
    val coroutineScope = rememberCoroutineScope()

    var isMonthSplitMode by remember { mutableStateOf(initialViewType == MONTHLY_DAILY_VIEW) }
    val tabPagerState = rememberPagerState(
        initialPage = viewTypeToTabIndex(initialViewType),
        pageCount = { CalendarMainTab.entries.size },
    )
    var anchorDate by remember { mutableStateOf(initialFocusDate) }
    var anchorVersion by remember { mutableIntStateOf(0) }
    var dailyTodayAnchorVersion by remember { mutableIntStateOf(-1) }
    var dayVisibleDate by remember { mutableStateOf(initialFocusDate) }
    var weekVisibleDate by remember { mutableStateOf(initialFocusDate) }
    var monthVisibleDate by remember { mutableStateOf(initialFocusDate) }
    var yearVisibleYear by remember { mutableIntStateOf(initialFocusDate.year) }
    var selectedSplitDayCode by remember { mutableStateOf(Formatter.getTodayCode()) }
    var eventListScrolledAway by remember { mutableStateOf(false) }
    var scrollToTodayTrigger by remember { mutableIntStateOf(0) }

    val drillStack = remember { mutableStateListOf<CalendarNavTarget>() }
    val selectedEvents = remember { mutableStateListOf<SelectedCalendarEvent>() }
    val selectedEventKeys = remember(selectedEvents.size) { selectedEvents.map { it.key }.toSet() }

    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var fabMenuExpanded by remember { mutableStateOf(false) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showViewPicker by remember { mutableStateOf(false) }
    var showFilterDialog by remember { mutableStateOf(false) }
    var createPromptDayCode by remember { mutableStateOf<String?>(null) }
    var createPromptSlotTS by remember { mutableStateOf<Long?>(null) }

    // Sync external intent navigation (e.g., widget click)
    LaunchedEffect(externalNavVersion) {
        if (externalNavVersion > 0) {
            drillStack.clear()
            isMonthSplitMode = initialViewType == MONTHLY_DAILY_VIEW
            val targetIdx = viewTypeToTabIndex(initialViewType)
            anchorDate = initialFocusDate
            anchorVersion++
            dayVisibleDate = initialFocusDate
            weekVisibleDate = initialFocusDate
            monthVisibleDate = initialFocusDate
            yearVisibleYear = initialFocusDate.year
            selectedSplitDayCode = Formatter.getDayCodeFromDateTime(initialFocusDate)
            tabPagerState.scrollToPage(targetIdx)
        }
    }

    val activeTab = CalendarMainTab.entries[tabPagerState.targetPage]
    val activeViewType = if (activeTab == CalendarMainTab.MONTH && isMonthSplitMode) {
        MONTHLY_DAILY_VIEW
    } else {
        activeTab.viewType
    }

    val today = DateTime.now()
    val visibleSplitDayCode = splitMonthDayCode(monthVisibleDate, selectedSplitDayCode, today)
    val visibleDate = when (activeTab) {
        CalendarMainTab.DAY -> dayVisibleDate
        CalendarMainTab.WEEK -> weekVisibleDate
        CalendarMainTab.MONTH -> monthVisibleDate
        CalendarMainTab.YEAR -> monthVisibleDate.withYear(yearVisibleYear)
        CalendarMainTab.AGENDA -> today
    }
    val isShowingToday = when (activeViewType) {
        DAILY_VIEW -> Formatter.getDayCodeFromDateTime(visibleDate) == Formatter.getTodayCode()
        MONTHLY_VIEW -> visibleDate.year == today.year && visibleDate.monthOfYear == today.monthOfYear
        MONTHLY_DAILY_VIEW -> visibleDate.year == today.year &&
            visibleDate.monthOfYear == today.monthOfYear &&
            visibleSplitDayCode == Formatter.getTodayCode()
        WEEKLY_VIEW -> {
            val end = visibleDate.plusDays(config.weeklyViewDays)
            !today.isBefore(visibleDate.withTimeAtStartOfDay()) && today.isBefore(end)
        }

        YEARLY_VIEW -> visibleDate.year == today.year
        EVENTS_LIST_VIEW -> !eventListScrolledAway
        else -> true
    }

    val appLauncherTitle = stringResource(R.string.app_launcher_name)
    val topBarTitle = remember(activeViewType, visibleDate, appLauncherTitle) {
        when (activeViewType) {
            DAILY_VIEW -> Formatter.getDayTitle(context, Formatter.getDayCodeFromDateTime(visibleDate))
            MONTHLY_VIEW, MONTHLY_DAILY_VIEW, YEARLY_VIEW -> null
            EVENTS_LIST_VIEW -> appLauncherTitle
            else -> {
                val month = Formatter.getMonthName(context, visibleDate.monthOfYear)
                if (visibleDate.year == today.year) month else "$month ${visibleDate.year}"
            }
        }
    }

    fun selectTab(tabIndex: Int, clearBackStack: Boolean = true) {
        selectedEvents.clear()
        fabMenuExpanded = false
        if (clearBackStack) drillStack.clear()
        val tab = CalendarMainTab.entries[tabIndex]
        val resolvedView = if (tab == CalendarMainTab.MONTH && isMonthSplitMode) {
            MONTHLY_DAILY_VIEW
        } else {
            tab.viewType
        }
        onViewTypeSelected(resolvedView)
        if (tabIndex != tabPagerState.currentPage || tabPagerState.isScrollInProgress) {
            coroutineScope.launch { tabPagerState.animateScrollToPage(tabIndex) }
        }
    }

    fun selectViewType(newView: Int) {
        isMonthSplitMode = newView == MONTHLY_DAILY_VIEW
        onViewTypeSelected(newView)
        selectTab(viewTypeToTabIndex(newView), clearBackStack = true)
    }

    fun drillTo(targetTab: CalendarMainTab, date: DateTime) {
        drillStack.add(CalendarNavTarget(tabPagerState.currentPage, visibleDate))
        anchorDate = date
        anchorVersion++
        dayVisibleDate = date
        weekVisibleDate = date
        monthVisibleDate = date
        yearVisibleYear = date.year
        selectedSplitDayCode = Formatter.getDayCodeFromDateTime(date)
        selectTab(targetTab.ordinal, clearBackStack = false)
    }

    fun popDrillStack() {
        if (drillStack.isNotEmpty()) {
            val prev = drillStack.removeAt(drillStack.lastIndex)
            anchorDate = prev.focusDate
            anchorVersion++
            dayVisibleDate = prev.focusDate
            weekVisibleDate = prev.focusDate
            monthVisibleDate = prev.focusDate
            yearVisibleYear = prev.focusDate.year
            selectTab(prev.tabIndex, clearBackStack = false)
        }
    }

    BackHandler(
        enabled = selectedEvents.isNotEmpty() || fabMenuExpanded || isSearchOpen || drillStack.isNotEmpty(),
    ) {
        when {
            selectedEvents.isNotEmpty() -> selectedEvents.clear()
            fabMenuExpanded -> fabMenuExpanded = false
            isSearchOpen -> {
                isSearchOpen = false
                searchQuery = ""
            }

            drillStack.isNotEmpty() -> popDrillStack()
        }
    }

    fun toggleSelectEvent(candidate: SelectedCalendarEvent) {
        val existingIdx = selectedEvents.indexOfFirst { it.key == candidate.key }
        if (existingIdx >= 0) {
            selectedEvents.removeAt(existingIdx)
        } else {
            selectedEvents.add(candidate)
        }
    }

    fun goToToday() {
        val now = DateTime.now()
        anchorDate = now
        anchorVersion++
        if (activeViewType == DAILY_VIEW) {
            dailyTodayAnchorVersion = anchorVersion
        } else {
            dayVisibleDate = now
        }
        weekVisibleDate = now
        monthVisibleDate = now
        yearVisibleYear = now.year
        selectedSplitDayCode = Formatter.getTodayCode()
        if (activeViewType == EVENTS_LIST_VIEW) {
            scrollToTodayTrigger++
        }
    }

    fun currentNewEventDayCode(): String {
        return when (activeViewType) {
            DAILY_VIEW -> Formatter.getDayCodeFromDateTime(visibleDate)
            MONTHLY_DAILY_VIEW -> visibleSplitDayCode
            else -> Formatter.getTodayCode()
        }
    }

    val quickFilterCalendars = remember(calendars, refreshTrigger, config.quickFilterCalendars) {
        val allowed = config.quickFilterCalendars
        calendars.filter { allowed.contains(it.id.toString()) }
            .sortedBy { it.title.lowercase() }
    }
    val activeDisplayCalendars = remember(refreshTrigger, config.displayCalendars) {
        config.displayCalendars
    }
    var previousFilterBackup by remember { mutableStateOf<Set<String>?>(null) }

    val showFilterButton = calendars.size > 1 || activeDisplayCalendars.isEmpty()
    val showFab = !isSearchOpen && selectedEvents.isEmpty() && activeViewType != YEARLY_VIEW
    val allowTasks = config.allowCreatingTasks
    val pullToRefreshEnabled = config.caldavSync && config.pullToRefresh && activeViewType != WEEKLY_VIEW

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header — Clock-Expressive floating toolbar style
            when {
                selectedEvents.isNotEmpty() -> {
                    SelectionTopBar(
                        selectedCount = selectedEvents.size,
                        onClear = { selectedEvents.clear() },
                        onShare = {
                            onShareEvents(selectedEvents.map { it.id }.distinct())
                            selectedEvents.clear()
                        },
                        onDelete = {
                            val copy = selectedEvents.toList()
                            selectedEvents.clear()
                            onDeleteEvents(copy)
                        },
                    )
                }

                isSearchOpen -> {
                    SearchTopBar(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        onClose = {
                            isSearchOpen = false
                            searchQuery = ""
                        },
                    )
                }

                else -> {
                    MainFloatingHeader(
                        title = topBarTitle,
                        canPickDate = activeViewType != EVENTS_LIST_VIEW,
                        hasBackStack = drillStack.isNotEmpty(),
                        showTodayButton = !isShowingToday,
                        monthAgendaShown = isMonthSplitMode,
                        onToggleMonthAgenda = if (activeTab == CalendarMainTab.MONTH) {
                            {
                                isMonthSplitMode = !isMonthSplitMode
                                onViewTypeSelected(if (isMonthSplitMode) MONTHLY_DAILY_VIEW else MONTHLY_VIEW)
                            }
                        } else {
                            null
                        },
                        showFilterButton = showFilterButton,
                        showOverflowMenu = showOverflowMenu,
                        caldavSyncEnabled = config.caldavSync,
                        onBackClick = ::popDrillStack,
                        onTitleClick = { if (activeViewType != EVENTS_LIST_VIEW) showDatePicker = true },
                        onTodayClick = ::goToToday,
                        onSearchClick = { isSearchOpen = true },
                        onFilterClick = { showFilterDialog = true },
                        onToggleOverflow = { showOverflowMenu = it },
                        onOpenViewPicker = {
                            showOverflowMenu = false
                            showViewPicker = true
                        },
                        onRefreshCalDAV = {
                            showOverflowMenu = false
                            onRefreshCalDAV()
                        },
                        onManageHolidays = {
                            showOverflowMenu = false
                            onManageHolidays()
                        },
                        onAddBirthdays = {
                            showOverflowMenu = false
                            onAddBirthdays()
                        },
                        onAddAnniversaries = {
                            showOverflowMenu = false
                            onAddAnniversaries()
                        },
                        onOpenSettings = {
                            showOverflowMenu = false
                            onOpenSettings()
                        },
                        onOpenAbout = {
                            showOverflowMenu = false
                            onOpenAbout()
                        },
                    )
                }
            }

            // Main content area with HorizontalPager sliding transitions + overlay FAB
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            ) {
                        if (isSearchOpen) {
                            CalendarSearchOverlay(
                                query = searchQuery,
                                refreshTrigger = refreshTrigger,
                                selectedEventKeys = selectedEventKeys,
                                onEventClick = { ev ->
                                    if (selectedEvents.isNotEmpty()) {
                                        toggleSelectEvent(
                                            SelectedCalendarEvent(ev.id, ev.startTS, ev.isRepeatable, ev.isTask),
                                        )
                                    } else {
                                        onOpenEvent(ev.id, ev.startTS, ev.isTask, ev.isTaskCompleted)
                                    }
                                },
                                onEventLongClick = { ev ->
                                    toggleSelectEvent(
                                        SelectedCalendarEvent(ev.id, ev.startTS, ev.isRepeatable, ev.isTask),
                                    )
                                },
                                onToggleTaskComplete = onToggleTaskComplete,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (quickFilterCalendars.isNotEmpty()) {
                                    QuickCalendarFilterRow(
                                        calendars = quickFilterCalendars,
                                        activeIds = activeDisplayCalendars,
                                        onToggleCalendar = { calId ->
                                            previousFilterBackup = null
                                            val updated = activeDisplayCalendars.toMutableSet()
                                            if (updated.contains(calId)) updated.remove(calId) else updated.add(calId)
                                            onUpdateDisplayCalendars(updated)
                                        },
                                        onIsolateCalendar = { calId ->
                                            if (activeDisplayCalendars.size == 1 &&
                                                activeDisplayCalendars.contains(calId) &&
                                                previousFilterBackup != null
                                            ) {
                                                onUpdateDisplayCalendars(previousFilterBackup!!)
                                                previousFilterBackup = null
                                            } else {
                                                previousFilterBackup = activeDisplayCalendars
                                                onUpdateDisplayCalendars(setOf(calId))
                                            }
                                        },
                                    )
                                }

                                val pagerContent: @Composable () -> Unit = {
                                    HorizontalPager(
                                        state = tabPagerState,
                                        modifier = Modifier.fillMaxSize(),
                                        beyondViewportPageCount = 1,
                                        userScrollEnabled = false,
                                        key = { CalendarMainTab.entries[it].name },
                                    ) { page ->
                                        when (CalendarMainTab.entries[page]) {
                                            CalendarMainTab.AGENDA -> {
                                                EventListCalendarView(
                                                    refreshTrigger = refreshTrigger,
                                                    scrollToTodayTrigger = scrollToTodayTrigger,
                                                    selectedEventKeys = selectedEventKeys,
                                                    onScrolledAwayChanged = { eventListScrolledAway = it },
                                                    onEventClick = { ev ->
                                                        if (selectedEvents.isNotEmpty()) {
                                                            toggleSelectEvent(
                                                                SelectedCalendarEvent(
                                                                    ev.id,
                                                                    ev.startTS,
                                                                    ev.isRepeatable,
                                                                    ev.isTask,
                                                                ),
                                                            )
                                                        } else {
                                                            onOpenEvent(ev.id, ev.startTS, ev.isTask, ev.isTaskCompleted)
                                                        }
                                                    },
                                                    onEventLongClick = { ev ->
                                                        toggleSelectEvent(
                                                            SelectedCalendarEvent(
                                                                ev.id,
                                                                ev.startTS,
                                                                ev.isRepeatable,
                                                                ev.isTask,
                                                            ),
                                                        )
                                                    },
                                                    onToggleTaskComplete = onToggleTaskComplete,
                                                    onCreateEvent = {
                                                        onCreateNewEvent(Formatter.getTodayCode(), true, null)
                                                    },
                                                )
                                            }

                                            CalendarMainTab.DAY -> {
                                                DayCalendarView(
                                                    anchorDate = anchorDate,
                                                    anchorVersion = anchorVersion,
                                                    animateToAnchor = dailyTodayAnchorVersion == anchorVersion,
                                                    refreshTrigger = refreshTrigger,
                                                    selectedEventKeys = selectedEventKeys,
                                                    onVisibleDateChange = { dayVisibleDate = it },
                                                    onEventClick = { ev ->
                                                        val id = ev.id ?: return@DayCalendarView
                                                        if (selectedEvents.isNotEmpty()) {
                                                            toggleSelectEvent(
                                                                SelectedCalendarEvent(
                                                                    id = id,
                                                                    occurrenceTS = ev.startTS,
                                                                    isRepeatable = ev.repeatInterval > 0,
                                                                    isTask = ev.isTask(),
                                                                ),
                                                            )
                                                        } else {
                                                            onOpenEvent(id, ev.startTS, ev.isTask(), ev.isTaskCompleted())
                                                        }
                                                    },
                                                    onEventLongClick = { ev ->
                                                        val id = ev.id ?: return@DayCalendarView
                                                        toggleSelectEvent(
                                                            SelectedCalendarEvent(
                                                                id = id,
                                                                occurrenceTS = ev.startTS,
                                                                isRepeatable = ev.repeatInterval > 0,
                                                                isTask = ev.isTask(),
                                                            ),
                                                        )
                                                    },
                                                    onToggleTaskComplete = onToggleTaskComplete,
                                                )
                                            }

                                            CalendarMainTab.WEEK -> {
                                                WeekCalendarView(
                                                    anchorDate = anchorDate,
                                                    anchorVersion = anchorVersion,
                                                    refreshTrigger = refreshTrigger,
                                                    onVisibleWeekStartChange = { weekVisibleDate = it },
                                                    onDayHeaderClick = { dt -> drillTo(CalendarMainTab.DAY, dt) },
                                                    onEventClick = { ev ->
                                                        val id = ev.id ?: return@WeekCalendarView
                                                        onOpenEvent(id, ev.startTS, ev.isTask(), ev.isTaskCompleted())
                                                    },
                                                    onSlotCreateClick = { ts ->
                                                        if (allowTasks) {
                                                            createPromptSlotTS = ts
                                                        } else {
                                                            onCreateNewEvent(Formatter.getDayCodeFromTS(ts), false, ts)
                                                        }
                                                    },
                                                )
                                            }

                                            CalendarMainTab.MONTH -> {
                                                MonthCalendarView(
                                                    anchorDate = anchorDate,
                                                    anchorVersion = anchorVersion,
                                                    isSplitMode = isMonthSplitMode,
                                                    refreshTrigger = refreshTrigger,
                                                    selectedDayCode = selectedSplitDayCode,
                                                    selectedEventKeys = selectedEventKeys,
                                                    onSelectedDayChange = { selectedSplitDayCode = it },
                                                    onVisibleMonthChange = { monthVisibleDate = it },
                                                    onPickDate = { showDatePicker = true },
                                                    onDayClick = { dateTime -> drillTo(CalendarMainTab.DAY, dateTime) },
                                                    onDayLongClick = { dayCode ->
                                                        if (allowTasks) {
                                                            createPromptDayCode = dayCode
                                                        } else {
                                                            onCreateNewEvent(dayCode, false, null)
                                                        }
                                                    },
                                                    onEventClick = { ev ->
                                                        if (ev.id != null) {
                                                            onOpenEvent(ev.id!!, ev.startTS, ev.isTask(), ev.isTaskCompleted())
                                                        }
                                                    },
                                                    onListEventClick = { ev ->
                                                        if (selectedEvents.isNotEmpty()) {
                                                            toggleSelectEvent(
                                                                SelectedCalendarEvent(
                                                                    ev.id,
                                                                    ev.startTS,
                                                                    ev.isRepeatable,
                                                                    ev.isTask,
                                                                ),
                                                            )
                                                        } else {
                                                            onOpenEvent(ev.id, ev.startTS, ev.isTask, ev.isTaskCompleted)
                                                        }
                                                    },
                                                    onListEventLongClick = { ev ->
                                                        toggleSelectEvent(
                                                            SelectedCalendarEvent(
                                                                ev.id,
                                                                ev.startTS,
                                                                ev.isRepeatable,
                                                                ev.isTask,
                                                            ),
                                                        )
                                                    },
                                                    onToggleTaskComplete = onToggleTaskComplete,
                                                )
                                            }

                                            CalendarMainTab.YEAR -> {
                                                YearCalendarView(
                                                    anchorYear = anchorDate.year,
                                                    anchorVersion = anchorVersion,
                                                    refreshTrigger = refreshTrigger,
                                                    onVisibleYearChange = { yr -> yearVisibleYear = yr },
                                                    onPickDate = { showDatePicker = true },
                                                    onMonthClick = { monthDate ->
                                                        drillTo(CalendarMainTab.MONTH, monthDate)
                                                    },
                                                )
                                            }
                                        }
                                    }
                                }

                                if (pullToRefreshEnabled) {
                                    PullToRefreshBox(
                                        isRefreshing = isRefreshingCalDAV,
                                        onRefresh = onRefreshCalDAV,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        pagerContent()
                                    }
                                } else {
                                    Box(modifier = Modifier.weight(1f)) {
                                        pagerContent()
                                    }
                                }
                            }

                            // Expressive Floating Action Button / FAB Menu anchored above the floating dock
                            val motion = MaterialTheme.motionScheme
                            val colors = MaterialTheme.colorScheme
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showFab,
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 16.dp, bottom = 12.dp),
                                enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
                                exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
                            ) {
                                if (allowTasks) {
                                    FloatingActionButtonMenu(
                                        expanded = fabMenuExpanded,
                                        button = {
                                            ToggleFloatingActionButton(
                                                checked = fabMenuExpanded,
                                                onCheckedChange = { fabMenuExpanded = it },
                                                containerColor = ToggleFloatingActionButtonDefaults.containerColor(
                                                    initialColor = colors.tertiary,
                                                    finalColor = colors.tertiaryContainer,
                                                ),
                                            ) {
                                                Icon(
                                                    imageVector = if (fabMenuExpanded) {
                                                        Icons.Rounded.Close
                                                    } else {
                                                        Icons.Rounded.Add
                                                    },
                                                    contentDescription = stringResource(
                                                        if (fabMenuExpanded) R.string.close_create_menu else R.string.open_create_menu,
                                                    ),
                                                    tint = if (fabMenuExpanded) {
                                                        colors.onTertiaryContainer
                                                    } else {
                                                        colors.onTertiary
                                                    },
                                                )
                                            }
                                        },
                                    ) {
                                        FloatingActionButtonMenuItem(
                                            onClick = {
                                                fabMenuExpanded = false
                                                val allowChange = activeViewType != DAILY_VIEW &&
                                                    activeViewType != MONTHLY_DAILY_VIEW
                                                onCreateNewEvent(currentNewEventDayCode(), allowChange, null)
                                            },
                                            text = { Text(stringResource(R.string.new_event)) },
                                            icon = { Icon(Icons.Rounded.Event, contentDescription = null) },
                                        )
                                        FloatingActionButtonMenuItem(
                                            onClick = {
                                                fabMenuExpanded = false
                                                val allowChange = activeViewType != DAILY_VIEW &&
                                                    activeViewType != MONTHLY_DAILY_VIEW
                                                onCreateNewTask(currentNewEventDayCode(), allowChange, null)
                                            },
                                            text = { Text(stringResource(R.string.new_task)) },
                                            icon = { Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null) },
                                        )
                                    }
                                } else {
                                    MediumFloatingActionButton(
                                        onClick = {
                                            val allowChange = activeViewType != DAILY_VIEW &&
                                                activeViewType != MONTHLY_DAILY_VIEW
                                            onCreateNewEvent(currentNewEventDayCode(), allowChange, null)
                                        },
                                        containerColor = colors.tertiary,
                                        contentColor = colors.onTertiary,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = stringResource(R.string.new_event),
                                        )
                                    }
                                }
                            }
                        }
            }

            // Clock-Expressive Floating Pill Navigation Bar
            if (!isSearchOpen) {
                MainFloatingNavigation(
                    activeTabIndex = tabPagerState.targetPage,
                    onTabClick = { index -> selectTab(index, clearBackStack = true) },
                )
            }
        }
    }

    // Dialogs
    if (showDatePicker) {
        ExpressiveDatePickerDialog(
            initialDate = if (activeViewType == MONTHLY_DAILY_VIEW) {
                Formatter.getLocalDateTimeFromCode(visibleSplitDayCode)
            } else {
                visibleDate
            },
            onDismiss = { showDatePicker = false },
            onDateSelected = { year, month, day ->
                val picked = DateTime().withDate(year, month, day).withTimeAtStartOfDay()
                anchorDate = picked
                anchorVersion++
                dayVisibleDate = picked
                weekVisibleDate = picked
                monthVisibleDate = picked
                yearVisibleYear = picked.year
                selectedSplitDayCode = Formatter.getDayCodeFromDateTime(picked)
            },
        )
    }

    if (showViewPicker) {
        val options = listOf(
            DAILY_VIEW to stringResource(R.string.daily_view),
            WEEKLY_VIEW to stringResource(R.string.weekly_view),
            MONTHLY_VIEW to stringResource(R.string.monthly_view),
            MONTHLY_DAILY_VIEW to stringResource(R.string.monthly_daily_view),
            YEARLY_VIEW to stringResource(R.string.yearly_view),
            EVENTS_LIST_VIEW to stringResource(R.string.simple_event_list),
        )
        ExpressiveSingleChoiceDialog(
            title = stringResource(R.string.change_view),
            options = options,
            selected = activeViewType,
            onSelect = ::selectViewType,
            onDismiss = { showViewPicker = false },
        )
    }

    if (showFilterDialog) {
        ExpressiveCalendarFilterDialog(
            title = stringResource(R.string.filter_events_by_type),
            calendars = calendars,
            selectedIds = activeDisplayCalendars,
            onConfirm = onUpdateDisplayCalendars,
            onDismiss = { showFilterDialog = false },
        )
    }

    if (createPromptDayCode != null) {
        val dayCode = createPromptDayCode!!
        ExpressiveSingleChoiceDialog(
            title = stringResource(R.string.new_event),
            options = listOf(
                TYPE_EVENT to stringResource(R.string.event),
                TYPE_TASK to stringResource(R.string.task),
            ),
            selected = TYPE_EVENT,
            onSelect = { choice ->
                if (choice == TYPE_TASK) {
                    onCreateNewTask(dayCode, false, null)
                } else {
                    onCreateNewEvent(dayCode, false, null)
                }
            },
            onDismiss = { createPromptDayCode = null },
        )
    }

    if (createPromptSlotTS != null) {
        val ts = createPromptSlotTS!!
        ExpressiveSingleChoiceDialog(
            title = stringResource(R.string.new_event),
            options = listOf(
                TYPE_EVENT to stringResource(R.string.event),
                TYPE_TASK to stringResource(R.string.task),
            ),
            selected = TYPE_EVENT,
            onSelect = { choice ->
                val dayCode = Formatter.getDayCodeFromTS(ts)
                if (choice == TYPE_TASK) {
                    onCreateNewTask(dayCode, false, ts)
                } else {
                    onCreateNewEvent(dayCode, false, ts)
                }
            },
            onDismiss = { createPromptSlotTS = null },
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainFloatingHeader(
    title: String?,
    canPickDate: Boolean,
    hasBackStack: Boolean,
    showTodayButton: Boolean,
    monthAgendaShown: Boolean,
    onToggleMonthAgenda: (() -> Unit)?,
    showFilterButton: Boolean,
    showOverflowMenu: Boolean,
    caldavSyncEnabled: Boolean,
    onBackClick: () -> Unit,
    onTitleClick: () -> Unit,
    onTodayClick: () -> Unit,
    onSearchClick: () -> Unit,
    onFilterClick: () -> Unit,
    onToggleOverflow: (Boolean) -> Unit,
    onOpenViewPicker: () -> Unit,
    onRefreshCalDAV: () -> Unit,
    onManageHolidays: () -> Unit,
    onAddBirthdays: () -> Unit,
    onAddAnniversaries: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val motion = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val headerInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(headerInsets)
            .padding(
                start = if (hasBackStack) 12.dp else 20.dp,
                end = 20.dp,
                top = if (landscape) 2.dp else 6.dp,
                bottom = if (landscape) 2.dp else 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (hasBackStack) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(org.fossify.commons.R.string.back),
                )
            }
        }

        if (title == null) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(onClick = onTodayClick) {
                    Text(stringResource(org.fossify.commons.R.string.today))
                }
                if (onToggleMonthAgenda != null) {
                    FilterChip(
                        selected = monthAgendaShown,
                        onClick = onToggleMonthAgenda,
                        label = { Text(stringResource(R.string.show_agenda)) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (monthAgendaShown) Icons.Rounded.Check else Icons.Rounded.ViewAgenda,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .clickable(enabled = canPickDate, onClick = onTitleClick)
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmallEmphasized,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (canPickDate) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = stringResource(R.string.go_to_date),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = title != null && showTodayButton,
            enter = expandHorizontally(motion.fastSpatialSpec(), expandFrom = Alignment.End) +
                fadeIn(motion.fastEffectsSpec()),
            exit = shrinkHorizontally(motion.fastSpatialSpec(), shrinkTowards = Alignment.End) +
                fadeOut(motion.fastEffectsSpec()),
        ) {
            FilledTonalButton(
                onClick = onTodayClick,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(38.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(org.fossify.commons.R.string.today),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        // Clock-Expressive HorizontalFloatingToolbar pill for header actions
        HorizontalFloatingToolbar(
            expanded = true,
            colors = FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = colors.surfaceContainerHigh,
                toolbarContentColor = colors.onSurface,
            ),
            contentPadding = PaddingValues(horizontal = 4.dp),
            shape = CircleShape,
            expandedShadowElevation = 2.dp,
            collapsedShadowElevation = 2.dp,
            leadingContent = {
                IconButton(onClick = onSearchClick) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = stringResource(org.fossify.commons.R.string.search),
                    )
                }
                AnimatedVisibility(
                    visible = showFilterButton,
                    enter = expandHorizontally(motion.fastSpatialSpec(), expandFrom = Alignment.End) +
                        fadeIn(motion.fastEffectsSpec()),
                    exit = shrinkHorizontally(motion.fastSpatialSpec(), shrinkTowards = Alignment.End) +
                        fadeOut(motion.fastEffectsSpec()),
                ) {
                    IconButton(onClick = onFilterClick, enabled = showFilterButton) {
                        Icon(
                            imageVector = Icons.Rounded.FilterList,
                            contentDescription = stringResource(R.string.filter_events_by_type),
                        )
                    }
                }
            },
        ) {
            Box {
                IconButton(onClick = { onToggleOverflow(true) }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = stringResource(org.fossify.commons.R.string.more_options),
                    )
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { onToggleOverflow(false) },
                    modifier = Modifier.widthIn(min = 210.dp),
                    offset = DpOffset(0.dp, 12.dp),
                    shape = MaterialTheme.shapes.extraLarge,
                    containerColor = colors.surfaceContainerHigh,
                ) {
                    val itemModifier = Modifier.heightIn(min = 56.dp)
                    val itemPadding = PaddingValues(horizontal = 20.dp)
                    DropdownMenuItem(
                        modifier = itemModifier,
                        contentPadding = itemPadding,
                        text = { Text(stringResource(R.string.change_view)) },
                        leadingIcon = { Icon(Icons.Rounded.CalendarToday, contentDescription = null) },
                        onClick = onOpenViewPicker,
                    )
                    if (caldavSyncEnabled) {
                        DropdownMenuItem(
                            modifier = itemModifier,
                            contentPadding = itemPadding,
                            text = { Text(stringResource(R.string.refresh_caldav_calendars)) },
                            leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                            onClick = onRefreshCalDAV,
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    DropdownMenuItem(
                        modifier = itemModifier,
                        contentPadding = itemPadding,
                        text = { Text(stringResource(R.string.manage_holidays)) },
                        leadingIcon = { Icon(Icons.Rounded.Celebration, contentDescription = null) },
                        onClick = onManageHolidays,
                    )
                    DropdownMenuItem(
                        modifier = itemModifier,
                        contentPadding = itemPadding,
                        text = { Text(stringResource(R.string.add_birthdays)) },
                        leadingIcon = { Icon(Icons.Rounded.Cake, contentDescription = null) },
                        onClick = onAddBirthdays,
                    )
                    DropdownMenuItem(
                        modifier = itemModifier,
                        contentPadding = itemPadding,
                        text = { Text(stringResource(R.string.add_anniversaries)) },
                        leadingIcon = { Icon(Icons.Rounded.Favorite, contentDescription = null) },
                        onClick = onAddAnniversaries,
                    )
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    DropdownMenuItem(
                        modifier = itemModifier,
                        contentPadding = itemPadding,
                        text = { Text(stringResource(org.fossify.commons.R.string.settings)) },
                        leadingIcon = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                        onClick = onOpenSettings,
                    )
                    DropdownMenuItem(
                        modifier = itemModifier,
                        contentPadding = itemPadding,
                        text = { Text(stringResource(org.fossify.commons.R.string.about)) },
                        leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                        onClick = onOpenAbout,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun MainFloatingNavigation(
    activeTabIndex: Int,
    onTabClick: (Int) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val config = LocalConfiguration.current
    val landscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val largeText = LocalDensity.current.fontScale > 1.3f
    val dockShape = CircleShape
    val bottomInsets = WindowInsets.navigationBars.union(WindowInsets.ime)
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(bottomInsets)
            .padding(
                horizontal = if (largeText || config.screenWidthDp < 360) 8.dp else 20.dp,
                vertical = if (landscape) 4.dp else 12.dp,
            ),
        contentAlignment = Alignment.Center,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .widthIn(max = if (landscape && largeText) 720.dp else 560.dp)
                .fillMaxWidth()
                .shadow(6.dp, dockShape)
                .clip(dockShape)
                .background(colors.surfaceContainerHighest)
                .border(BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.24f)), dockShape),
        ) {
            val labels = CalendarMainTab.entries.map { stringResource(it.labelRes) }
            val labelStyle = MaterialTheme.typography.labelMedium
            val textMeasurer = rememberTextMeasurer()
            val widestLabel = with(LocalDensity.current) {
                labels.maxOf { textMeasurer.measure(it, style = labelStyle, maxLines = 1).size.width }.toDp()
            }
            val itemPadding = if (landscape) 52.dp else 12.dp
            val barWidth = if (largeText) {
                maxOf(maxWidth, (widestLabel + itemPadding) * labels.size)
            } else {
                maxWidth
            }
            val scrollState = rememberScrollState()
            val selectedItem = remember { BringIntoViewRequester() }
            LaunchedEffect(activeTabIndex, barWidth, maxWidth) {
                if (barWidth > maxWidth) selectedItem.bringIntoView()
            }

            Box(modifier = Modifier.horizontalScroll(scrollState, enabled = barWidth > maxWidth)) {
                ShortNavigationBar(
                    // The bar must be free to divide its width among the items.
                    modifier = Modifier.width(barWidth).wrapContentWidth(),
                    containerColor = colors.surfaceContainerHighest,
                    contentColor = colors.onSurface,
                    windowInsets = WindowInsets(0),
                    arrangement = ShortNavigationBarArrangement.EqualWeight,
                ) {
                    CalendarMainTab.entries.forEachIndexed { index, tab ->
                        val selected = index == activeTabIndex
                        val (containerColor, contentColor) = tabAccent(tab)
                        ShortNavigationBarItem(
                            selected = selected,
                            onClick = { onTabClick(index) },
                            modifier = if (selected) Modifier.bringIntoViewRequester(selectedItem) else Modifier,
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.filledIcon else tab.outlineIcon,
                                    contentDescription = null,
                                )
                            },
                            label = {
                                Text(
                                    text = labels[index],
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = 12.sp),
                                )
                            },
                            iconPosition = if (landscape) {
                                NavigationItemIconPosition.Start
                            } else {
                                NavigationItemIconPosition.Top
                            },
                            colors = ShortNavigationBarItemDefaults.colors(
                                selectedIconColor = contentColor,
                                selectedTextColorTopIconPosition = colors.onSurface,
                                selectedTextColorStartIconPosition = contentColor,
                                selectedIndicatorColor = containerColor,
                                unselectedIconColor = colors.onSurfaceVariant,
                                unselectedTextColor = colors.onSurfaceVariant,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun tabAccent(tab: CalendarMainTab): Pair<Color, Color> = with(MaterialTheme.colorScheme) {
    when (tab) {
        CalendarMainTab.MONTH -> primary to onPrimary
        CalendarMainTab.DAY, CalendarMainTab.WEEK -> secondary to onSecondary
        CalendarMainTab.AGENDA, CalendarMainTab.YEAR -> tertiary to onTertiary
    }
}

@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    onClear: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val headerInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .union(WindowInsets.navigationBars.only(WindowInsetsSides.Horizontal))
        .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(headerInsets)
            .padding(horizontal = 20.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        CalendarSelectionBar(
            count = selectedCount,
            onClose = onClear,
            onShare = onShare,
            onDelete = onDelete,
            modifier = Modifier.widthIn(max = 680.dp),
        )
    }
}

@Composable
private fun SearchTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = CircleShape,
            placeholder = { Text(stringResource(org.fossify.commons.R.string.search)) },
            leadingIcon = {
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(org.fossify.commons.R.string.back),
                    )
                }
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(org.fossify.commons.R.string.clear_cache),
                        )
                    }
                }
            },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuickCalendarFilterRow(
    calendars: List<CalendarEntity>,
    activeIds: Set<String>,
    onToggleCalendar: (String) -> Unit,
    onIsolateCalendar: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        calendars.forEach { cal ->
            val idStr = cal.id.toString()
            val selected = activeIds.contains(idStr)
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = { onToggleCalendar(idStr) },
                        onLongClick = { onIsolateCalendar(idStr) },
                    ),
                shape = CircleShape,
                color = if (selected) {
                    MaterialTheme.colorScheme.secondaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    CalendarColorDot(
                        color = if (selected) {
                            Color(cal.color)
                        } else {
                            Color(cal.color).copy(alpha = 0.35f)
                        },
                        size = 10.dp,
                    )
                    Text(
                        text = cal.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun CalendarSearchOverlay(
    query: String,
    refreshTrigger: Int,
    selectedEventKeys: Set<String>,
    onEventClick: (ListEvent) -> Unit,
    onEventLongClick: (ListEvent) -> Unit,
    onToggleTaskComplete: (Long, Long, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val config = context.config
    var results by remember { mutableStateOf<List<Event>>(emptyList()) }

    LaunchedEffect(query, refreshTrigger) {
        if (query.length < 2) {
            results = emptyList()
            return@LaunchedEffect
        }
        val fetched = withContext(Dispatchers.IO) {
            var fromTS = DateTime().minusYears(2).seconds()
            var toTS = DateTime().plusYears(2).seconds()
            var found = context.eventsHelper.getEventsBlocking(fromTS, toTS, searchQuery = query)
            if (found.size < MIN_EVENTS_TRESHOLD) {
                fromTS = 0L
                toTS = MAX_SEARCH_YEAR
                found = context.eventsHelper.getEventsBlocking(fromTS, toTS, searchQuery = query)
            }
            found.filter {
                it.title.contains(query, true) ||
                    it.location.contains(query, true) ||
                    it.description.contains(query, true)
            }
        }
        results = fetched
    }

    val listItems: List<ListItem> = remember(results) {
        context.getEventListItems(results)
    }

    if (query.length < 2) {
        EmptyCalendarState(
            title = stringResource(org.fossify.commons.R.string.search),
            subtitle = if (query.length == 1) {
                stringResource(org.fossify.commons.R.string.type_2_characters)
            } else {
                null
            },
            icon = Icons.Rounded.Search,
            modifier = modifier,
        )
    } else if (listItems.isEmpty()) {
        val msg = if (config.displayCalendars.isEmpty()) {
            stringResource(R.string.everything_filtered_out)
        } else {
            stringResource(org.fossify.commons.R.string.no_items_found)
        }
        EmptyCalendarState(
            title = msg,
            icon = Icons.Rounded.Search,
            modifier = modifier,
        )
    } else {
        LazyColumn(
            modifier = modifier,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            itemsIndexed(
                items = listItems,
                key = { _, item ->
                    when (item) {
                        is ListSectionMonth -> "sm_${item.title}"
                        is ListSectionDay -> "sd_${item.code}"
                        is ListEvent -> "se_${item.id}_${item.startTS}"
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
                            modifier = Modifier.padding(top = 14.dp, bottom = 6.dp, start = 4.dp),
                        )
                    }

                    is ListSectionDay -> {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (item.isToday) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp, start = 4.dp),
                        )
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
                            config.dimCompletedTasks && item.isTaskCompleted
                        } else {
                            config.dimPastEvents && item.isPastEvent
                        }
                        EventAgendaCard(
                            title = item.title,
                            timeLabel = timeLabel,
                            accentColorInt = item.color,
                            shape = connectedRowShape(first = isFirstInGroup, last = isLastInGroup),
                            subtitle = if (config.replaceDescription) "" else item.description,
                            location = item.location,
                            isTask = item.isTask,
                            isTaskCompleted = item.isTaskCompleted,
                            isRepeatable = item.isRepeatable,
                            isDimmed = dimmed,
                            isStrikethrough = item.isTaskCompleted || item.isEventCanceled || item.isAttendeeInviteDeclined,
                            isSelected = selectedEventKeys.contains("${item.id}_${item.startTS}"),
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
