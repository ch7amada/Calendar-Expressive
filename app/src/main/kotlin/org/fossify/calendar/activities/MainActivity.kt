package org.fossify.calendar.activities

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ShortcutInfo
import android.graphics.drawable.Icon
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import android.provider.ContactsContract.CommonDataKinds
import android.provider.ContactsContract.Contacts
import android.provider.ContactsContract.Data
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.calendar.BuildConfig
import org.fossify.calendar.R
import org.fossify.calendar.compose.screens.main.CalendarMainScreen
import org.fossify.calendar.compose.screens.main.SelectedCalendarEvent
import org.fossify.calendar.compose.theme.CalendarExpressiveTheme
import org.fossify.calendar.databases.EventsDatabase
import org.fossify.calendar.dialogs.DeleteEventDialog
import org.fossify.calendar.dialogs.ManageHolidaysDialog
import org.fossify.calendar.dialogs.SetRemindersDialog
import org.fossify.calendar.extensions.addImportIdsToTasks
import org.fossify.calendar.extensions.calDAVHelper
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.handleEventDeleting
import org.fossify.calendar.extensions.launchNewEventIntent
import org.fossify.calendar.extensions.launchNewTaskIntent
import org.fossify.calendar.extensions.shareEvents
import org.fossify.calendar.extensions.tryImportEventsFromFile
import org.fossify.calendar.extensions.updateTaskCompletion
import org.fossify.calendar.extensions.updateWidgets
import org.fossify.calendar.helpers.ANNIVERSARY_EVENT
import org.fossify.calendar.helpers.BIRTHDAY_EVENT
import org.fossify.calendar.helpers.DAILY_VIEW
import org.fossify.calendar.helpers.DAY_CODE
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.FLAG_ALL_DAY
import org.fossify.calendar.helpers.FLAG_MISSING_YEAR
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.HolidayHelper
import org.fossify.calendar.helpers.IS_TASK
import org.fossify.calendar.helpers.IS_TASK_COMPLETED
import org.fossify.calendar.helpers.IcsImporter.ImportResult
import org.fossify.calendar.helpers.LAST_VIEW
import org.fossify.calendar.helpers.NEW_EVENT_SET_HOUR_DURATION
import org.fossify.calendar.helpers.NEW_EVENT_START_TS
import org.fossify.calendar.helpers.REPEAT_SAME_DAY
import org.fossify.calendar.helpers.SHORTCUT_NEW_EVENT
import org.fossify.calendar.helpers.SHORTCUT_NEW_TASK
import org.fossify.calendar.helpers.SOURCE_CONTACT_ANNIVERSARY
import org.fossify.calendar.helpers.SOURCE_CONTACT_BIRTHDAY
import org.fossify.calendar.helpers.VIEW_TO_OPEN
import org.fossify.calendar.helpers.YEAR
import org.fossify.calendar.helpers.getActivityToOpen
import org.fossify.calendar.jobs.CalDAVUpdateListener
import org.fossify.calendar.models.CalendarEntity
import org.fossify.calendar.models.Event
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.extensions.appLaunched
import org.fossify.commons.extensions.applyColorFilter
import org.fossify.commons.extensions.areDigitsOnly
import org.fossify.commons.extensions.checkWhatsNew
import org.fossify.commons.extensions.convertToBitmap
import org.fossify.commons.extensions.getIntValue
import org.fossify.commons.extensions.getLongValue
import org.fossify.commons.extensions.getMyContactsCursor
import org.fossify.commons.extensions.getStringValue
import org.fossify.commons.extensions.hasPermission
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.queryCursor
import org.fossify.commons.extensions.shortcutManager
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.MyContactsContentProvider
import org.fossify.commons.helpers.PERMISSION_READ_CALENDAR
import org.fossify.commons.helpers.PERMISSION_READ_CONTACTS
import org.fossify.commons.helpers.PERMISSION_WRITE_CALENDAR
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.getDateFormats
import org.fossify.commons.helpers.getDateFormatsWithYear
import org.fossify.commons.helpers.isNougatMR1Plus
import org.fossify.commons.helpers.isNougatPlus
import org.fossify.commons.interfaces.RefreshRecyclerViewListener
import org.fossify.commons.models.Release
import org.fossify.commons.models.SimpleContact
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import java.text.SimpleDateFormat
import java.util.Locale

class MainActivity : SimpleActivity(), RefreshRecyclerViewListener {
    private var showCalDAVRefreshToast = false
    private var updatingHolidays = false

    private var refreshTrigger by mutableIntStateOf(0)
    private var themeRevision by mutableIntStateOf(0)
    private var isRefreshingCalDAV by mutableStateOf(false)
    private var calendarsState by mutableStateOf<List<CalendarEntity>>(emptyList())
    private var externalNavVersion by mutableIntStateOf(0)
    private var initialViewType by mutableIntStateOf(DAILY_VIEW)
    private var initialFocusDate by mutableStateOf(DateTime.now())

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        appLaunched(BuildConfig.APPLICATION_ID)
        initialViewType = config.storedView

        config.initializeHolidayManagementNotice(BuildConfig.VERSION_CODE)
        checkWhatsNewDialog()

        if (!hasPermission(PERMISSION_WRITE_CALENDAR) || !hasPermission(PERMISSION_READ_CALENDAR)) {
            config.caldavSync = false
        }

        checkIsViewIntent()
        checkIsOpenIntent()

        setContent {
            CalendarExpressiveTheme(themeRevision = themeRevision) {
                CalendarMainScreen(
                    initialViewType = initialViewType,
                    initialFocusDate = initialFocusDate,
                    externalNavVersion = externalNavVersion,
                    refreshTrigger = refreshTrigger,
                    isRefreshingCalDAV = isRefreshingCalDAV,
                    calendars = calendarsState,
                    onViewTypeSelected = { view ->
                        config.storedView = view
                    },
                    onOpenEvent = { eventId, occurrenceTS, isTask, isTaskCompleted ->
                        hideKeyboard()
                        Intent(this, getActivityToOpen(isTask)).apply {
                            putExtra(EVENT_ID, eventId)
                            putExtra(EVENT_OCCURRENCE_TS, occurrenceTS)
                            putExtra(IS_TASK_COMPLETED, isTaskCompleted)
                            startActivity(this)
                        }
                    },
                    onCreateNewEvent = { dayCode, allowChangingDay, startTS ->
                        hideKeyboard()
                        if (startTS != null) {
                            Intent(this, EventActivity::class.java).apply {
                                putExtra(NEW_EVENT_START_TS, startTS)
                                putExtra(NEW_EVENT_SET_HOUR_DURATION, true)
                                startActivity(this)
                            }
                        } else {
                            launchNewEventIntent(dayCode, allowChangingDay)
                        }
                    },
                    onCreateNewTask = { dayCode, allowChangingDay, startTS ->
                        hideKeyboard()
                        if (startTS != null) {
                            Intent(this, TaskActivity::class.java).apply {
                                putExtra(NEW_EVENT_START_TS, startTS)
                                putExtra(NEW_EVENT_SET_HOUR_DURATION, true)
                                startActivity(this)
                            }
                        } else {
                            launchNewTaskIntent(dayCode, allowChangingDay)
                        }
                    },
                    onToggleTaskComplete = { eventId, occurrenceTS, completed ->
                        ensureBackgroundThread {
                            val event = eventsDB.getEventOrTaskWithId(eventId)
                            if (event != null) {
                                updateTaskCompletion(event.copy(startTS = occurrenceTS), completed)
                                runOnUiThread {
                                    updateWidgets()
                                    refreshTrigger++
                                }
                            }
                        }
                    },
                    onDeleteEvents = { selected ->
                        if (selected.isEmpty()) return@CalendarMainScreen
                        val hasRepeatable = selected.any { it.isRepeatable }
                        val allTasks = selected.all { it.isTask }
                        DeleteEventDialog(
                            activity = this,
                            eventIds = selected.map { it.id },
                            hasRepeatableEvent = hasRepeatable,
                            isTask = allTasks,
                        ) { deleteRule ->
                            ensureBackgroundThread {
                                handleEventDeleting(
                                    eventIds = selected.map { it.id },
                                    timestamps = selected.map { it.occurrenceTS },
                                    action = deleteRule,
                                )
                                runOnUiThread {
                                    refreshTrigger++
                                }
                            }
                        }
                    },
                    onShareEvents = { ids ->
                        shareEvents(ids)
                    },
                    onUpdateDisplayCalendars = { updated ->
                        config.displayCalendars = updated
                        if (updated.isEmpty() && !config.wasFilteredOutWarningShown) {
                            toast(R.string.everything_filtered_out, Toast.LENGTH_LONG)
                            config.wasFilteredOutWarningShown = true
                        }
                        refreshTrigger++
                        updateWidgets()
                    },
                    onRefreshCalDAV = { refreshCalDAVCalendars(true) },
                    onManageHolidays = ::manageHolidays,
                    onAddBirthdays = ::tryAddBirthdays,
                    onAddAnniversaries = ::tryAddAnniversaries,
                    onOpenSettings = ::launchSettings,
                    onOpenAbout = ::launchAbout,
                )
            }
        }

        if (config.caldavSync) {
            refreshCalDAVCalendars(false)
        }

        checkAppOnSDCard()

        if (savedInstanceState == null) {
            checkCalDAVUpdateListener()
        }

        addBirthdaysAnniversariesAtStart()
        refreshHolidays()

        addImportIdsToTasks {
            runOnUiThread { refreshTrigger++ }
        }

        maybeRequestExactAlarmPermission()
    }

    override fun onResume() {
        super.onResume()
        themeRevision++
        loadCalendars()
        refreshTrigger++
        updateWidgets()
        checkShortcuts()

        if (config.caldavSync) {
            updateCalDAVEvents()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (!isChangingConfigurations) {
            EventsDatabase.destroyInstance()
            stopCalDAVUpdateListener()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        checkIsOpenIntent()
        checkIsViewIntent()
    }

    private fun loadCalendars() {
        eventsHelper.getCalendars(this, false) { list ->
            calendarsState = list
        }
    }

    private fun checkCalDAVUpdateListener() {
        if (isNougatPlus()) {
            val updateListener = CalDAVUpdateListener()
            if (config.caldavSync) {
                if (!updateListener.isScheduled(applicationContext)) {
                    updateListener.scheduleJob(applicationContext)
                }
            } else {
                updateListener.cancelJob(applicationContext)
            }
        }
    }

    private fun stopCalDAVUpdateListener() {
        if (isNougatPlus() && !config.caldavSync) {
            CalDAVUpdateListener().cancelJob(applicationContext)
        }
    }

    @SuppressLint("NewApi")
    private fun checkShortcuts() {
        val appIconColor = config.appIconColor
        if (isNougatMR1Plus() && config.lastHandledShortcutColor != appIconColor) {
            val newEvent = getNewEventShortcut(appIconColor)
            val shortcuts = arrayListOf(newEvent)
            if (config.allowCreatingTasks) {
                shortcuts.add(getNewTaskShortcut(appIconColor))
            }
            try {
                shortcutManager.dynamicShortcuts = shortcuts
                config.lastHandledShortcutColor = appIconColor
            } catch (_: Exception) {
            }
        }
    }

    @SuppressLint("NewApi")
    private fun getNewEventShortcut(appIconColor: Int): ShortcutInfo {
        val newEvent = getString(R.string.new_event)
        val newEventDrawable = resources.getDrawable(R.drawable.shortcut_event, theme)
        (newEventDrawable as LayerDrawable).findDrawableByLayerId(R.id.shortcut_event_background)
            .applyColorFilter(appIconColor)
        val newEventBitmap = newEventDrawable.convertToBitmap()
        val newEventIntent = Intent(this, SplashActivity::class.java).apply {
            action = SHORTCUT_NEW_EVENT
        }
        return ShortcutInfo.Builder(this, "new_event")
            .setShortLabel(newEvent)
            .setLongLabel(newEvent)
            .setIcon(Icon.createWithBitmap(newEventBitmap))
            .setIntent(newEventIntent)
            .build()
    }

    @SuppressLint("NewApi")
    private fun getNewTaskShortcut(appIconColor: Int): ShortcutInfo {
        val newTask = getString(R.string.new_task)
        val newTaskDrawable = resources.getDrawable(R.drawable.shortcut_task, theme)
        (newTaskDrawable as LayerDrawable).findDrawableByLayerId(R.id.shortcut_task_background)
            .applyColorFilter(appIconColor)
        val newTaskBitmap = newTaskDrawable.convertToBitmap()
        val newTaskIntent = Intent(this, SplashActivity::class.java).apply {
            action = SHORTCUT_NEW_TASK
        }
        return ShortcutInfo.Builder(this, "new_task")
            .setShortLabel(newTask)
            .setLongLabel(newTask)
            .setIcon(Icon.createWithBitmap(newTaskBitmap))
            .setIntent(newTaskIntent)
            .build()
    }

    private fun checkIsOpenIntent(): Boolean {
        val dayCodeToOpen = intent.getStringExtra(DAY_CODE) ?: ""
        val viewToOpen = intent.getIntExtra(VIEW_TO_OPEN, DAILY_VIEW)
        intent.removeExtra(VIEW_TO_OPEN)
        intent.removeExtra(DAY_CODE)
        if (dayCodeToOpen.isNotEmpty()) {
            if (viewToOpen != LAST_VIEW) {
                config.storedView = viewToOpen
            }
            initialViewType = config.storedView
            initialFocusDate = Formatter.getLocalDateTimeFromCode(dayCodeToOpen)
            externalNavVersion++
            return true
        }

        val eventIdToOpen = intent.getLongExtra(EVENT_ID, 0L)
        val eventOccurrenceToOpen = intent.getLongExtra(EVENT_OCCURRENCE_TS, 0L)
        val isTask = intent.getBooleanExtra(IS_TASK, false)
        intent.removeExtra(EVENT_ID)
        intent.removeExtra(EVENT_OCCURRENCE_TS)
        intent.removeExtra(IS_TASK)
        if (eventIdToOpen != 0L && eventOccurrenceToOpen != 0L) {
            hideKeyboard()
            Intent(this, getActivityToOpen(isTask)).apply {
                putExtra(EVENT_ID, eventIdToOpen)
                putExtra(EVENT_OCCURRENCE_TS, eventOccurrenceToOpen)
                startActivity(this)
            }
        }
        return false
    }

    private fun checkIsViewIntent() {
        if (intent?.action == Intent.ACTION_VIEW && intent.data != null) {
            val uri = intent.data ?: return
            if (
                uri.authority?.equals("com.android.calendar") == true ||
                uri.authority?.substringAfter("@") == "com.android.calendar"
            ) {
                val path = uri.path.orEmpty()
                if (path.startsWith("/events")) {
                    ensureBackgroundThread {
                        val eventId = uri.lastPathSegment
                        val id = eventsDB.getEventIdWithLastImportId("%-$eventId")
                        if (id != null) {
                            hideKeyboard()
                            Intent(this, EventActivity::class.java).apply {
                                putExtra(EVENT_ID, id)
                                startActivity(this)
                            }
                        } else {
                            toast(R.string.caldav_event_not_found, Toast.LENGTH_LONG)
                        }
                    }
                } else if (
                    path.startsWith("/time") ||
                    intent?.extras?.getBoolean("DETAIL_VIEW", false) == true
                ) {
                    val timestamp = uri.pathSegments.lastOrNull()
                    if (timestamp != null && timestamp.areDigitsOnly()) {
                        openDayAt(timestamp.toLong())
                    }
                }
            } else {
                tryImportEventsFromFile(uri) { imported ->
                    if (imported) {
                        runOnUiThread {
                            loadCalendars()
                            refreshTrigger++
                        }
                    }
                }
            }
        }
    }

    private fun openDayAt(timestamp: Long) {
        val dayCode = Formatter.getDayCodeFromTS(timestamp / 1000L)
        config.storedView = DAILY_VIEW
        initialViewType = DAILY_VIEW
        initialFocusDate = Formatter.getLocalDateTimeFromCode(dayCode)
        externalNavVersion++
    }

    private fun updateCalDAVEvents() {
        ensureBackgroundThread {
            calDAVHelper.refreshCalendars(showToasts = false, scheduleNextSync = true) {
                runOnUiThread { refreshTrigger++ }
            }
        }
    }

    private fun refreshCalDAVCalendars(showRefreshToast: Boolean) {
        showCalDAVRefreshToast = showRefreshToast
        if (showRefreshToast) {
            isRefreshingCalDAV = true
            toast(R.string.refreshing)
        }
        updateCalDAVEvents()
        syncCalDAVCalendars {
            calDAVHelper.refreshCalendars(showToasts = true, scheduleNextSync = true) {
                runOnUiThread {
                    isRefreshingCalDAV = false
                    refreshTrigger++
                    loadCalendars()
                }
                if (showCalDAVRefreshToast) {
                    toast(R.string.refreshing_complete)
                }
            }
        }
    }

    private fun manageHolidays() {
        if (updatingHolidays) {
            toast(org.fossify.commons.R.string.importing)
            return
        }
        if (config.showHolidayManagementNotice) {
            ConfirmationDialog(
                activity = this,
                messageId = R.string.holiday_management_notice,
                positive = org.fossify.commons.R.string.ok,
                negative = 0,
                dialogTitle = getString(R.string.manage_holidays),
            ) {
                config.showHolidayManagementNotice = false
                manageHolidays()
            }
            return
        }
        ensureBackgroundThread {
            val countries = HolidayHelper(this).load().countries
            runOnUiThread {
                if (!isDestroyed && !isFinishing) {
                    ManageHolidaysDialog(this, countries) { paths, reminders ->
                        refreshHolidays(paths, reminders)
                    }
                }
            }
        }
    }

    private fun refreshHolidays(
        paths: Set<String>? = null,
        reminders: ArrayList<Int> = config.holidayReminders,
    ) {
        updatingHolidays = true
        ensureBackgroundThread {
            val helper = HolidayHelper(this)
            val result = if (paths == null) {
                helper.refreshIfNeeded()
            } else {
                helper.updateSelection(paths, reminders)
            }
            runOnUiThread {
                updatingHolidays = false
                if (isDestroyed || isFinishing) return@runOnUiThread
                if (paths != null) {
                    toast(
                        if (result == ImportResult.IMPORT_FAIL) {
                            R.string.importing_holidays_failed
                        } else {
                            R.string.holidays_updated
                        },
                    )
                }
                if (result == ImportResult.IMPORT_OK) {
                    loadCalendars()
                    refreshTrigger++
                }
            }
        }
    }

    private fun tryAddBirthdays() {
        handlePermission(PERMISSION_READ_CONTACTS) { granted ->
            if (granted) {
                SetRemindersDialog(this, BIRTHDAY_EVENT) { reminders ->
                    val privateCursor = getMyContactsCursor(false, false)
                    ensureBackgroundThread {
                        val privateContacts =
                            MyContactsContentProvider.getSimpleContacts(this, privateCursor)
                        addPrivateEvents(true, privateContacts, reminders) { eventsFound, eventsAdded ->
                            addContactEvents(true, reminders, eventsFound, eventsAdded) { count ->
                                when {
                                    count > 0 -> {
                                        toast(R.string.birthdays_added)
                                        loadCalendars()
                                        refreshTrigger++
                                    }

                                    count == -1 -> toast(R.string.no_new_birthdays)
                                    else -> toast(R.string.no_birthdays)
                                }
                            }
                        }
                    }
                }
            } else {
                toast(org.fossify.commons.R.string.no_contacts_permission)
            }
        }
    }

    private fun tryAddAnniversaries() {
        handlePermission(PERMISSION_READ_CONTACTS) { granted ->
            if (granted) {
                SetRemindersDialog(this, ANNIVERSARY_EVENT) { reminders ->
                    val privateCursor = getMyContactsCursor(false, false)
                    ensureBackgroundThread {
                        val privateContacts =
                            MyContactsContentProvider.getSimpleContacts(this, privateCursor)
                        addPrivateEvents(false, privateContacts, reminders) { eventsFound, eventsAdded ->
                            addContactEvents(false, reminders, eventsFound, eventsAdded) { count ->
                                when {
                                    count > 0 -> {
                                        toast(R.string.anniversaries_added)
                                        loadCalendars()
                                        refreshTrigger++
                                    }

                                    count == -1 -> toast(R.string.no_new_anniversaries)
                                    else -> toast(R.string.no_anniversaries)
                                }
                            }
                        }
                    }
                }
            } else {
                toast(org.fossify.commons.R.string.no_contacts_permission)
            }
        }
    }

    private fun addBirthdaysAnniversariesAtStart() {
        if (
            (!config.addBirthdaysAutomatically && !config.addAnniversariesAutomatically) ||
            !hasPermission(PERMISSION_READ_CONTACTS)
        ) {
            return
        }
        val privateCursor = getMyContactsCursor(false, false)
        ensureBackgroundThread {
            val privateContacts = MyContactsContentProvider.getSimpleContacts(this, privateCursor)
            if (config.addBirthdaysAutomatically) {
                addPrivateEvents(true, privateContacts, config.birthdayReminders) { found, added ->
                    addContactEvents(true, config.birthdayReminders, found, added) { count ->
                        if (count > 0) {
                            toast(R.string.birthdays_added)
                            loadCalendars()
                            refreshTrigger++
                        }
                    }
                }
            }
            if (config.addAnniversariesAutomatically) {
                addPrivateEvents(false, privateContacts, config.anniversaryReminders) { found, added ->
                    addContactEvents(false, config.anniversaryReminders, found, added) { count ->
                        if (count > 0) {
                            toast(R.string.anniversaries_added)
                            loadCalendars()
                            refreshTrigger++
                        }
                    }
                }
            }
        }
    }

    private fun addContactEvents(
        birthdays: Boolean,
        reminders: ArrayList<Int>,
        initEventsFound: Int,
        initEventsAdded: Int,
        callback: (Int) -> Unit,
    ) {
        var eventsFound = initEventsFound
        var eventsAdded = initEventsAdded
        val uri = Data.CONTENT_URI
        val projection = arrayOf(
            Contacts.DISPLAY_NAME,
            CommonDataKinds.Event.CONTACT_ID,
            CommonDataKinds.Event.CONTACT_LAST_UPDATED_TIMESTAMP,
            CommonDataKinds.Event.START_DATE,
        )
        val selection = "${Data.MIMETYPE} = ? AND ${CommonDataKinds.Event.TYPE} = ?"
        val type = if (birthdays) {
            CommonDataKinds.Event.TYPE_BIRTHDAY
        } else {
            CommonDataKinds.Event.TYPE_ANNIVERSARY
        }
        val selectionArgs = arrayOf(CommonDataKinds.Event.CONTENT_ITEM_TYPE, type.toString())

        val dateFormats = getDateFormats()
        val yearDateFormats = getDateFormatsWithYear()
        val existingEvents = if (birthdays) eventsDB.getBirthdays() else eventsDB.getAnniversaries()
        val importIDs = HashMap<String, Long>()
        existingEvents.forEach { importIDs[it.importId] = it.startTS }

        val calendarId = if (birthdays) {
            eventsHelper.getLocalBirthdaysCalendarId()
        } else {
            eventsHelper.getAnniversariesCalendarId()
        }
        val source = if (birthdays) SOURCE_CONTACT_BIRTHDAY else SOURCE_CONTACT_ANNIVERSARY

        queryCursor(
            uri = uri,
            projection = projection,
            selection = selection,
            selectionArgs = selectionArgs,
            showErrors = true,
        ) { cursor ->
            val contactId = cursor.getIntValue(CommonDataKinds.Event.CONTACT_ID).toString()
            val name = cursor.getStringValue(Contacts.DISPLAY_NAME)
            val startDate = cursor.getStringValue(CommonDataKinds.Event.START_DATE)

            for (format in dateFormats) {
                try {
                    val date = SimpleDateFormat(format, Locale.getDefault()).parse(startDate) ?: continue
                    val flags = if (format in yearDateFormats) {
                        FLAG_ALL_DAY
                    } else {
                        FLAG_ALL_DAY or FLAG_MISSING_YEAR
                    }
                    val timestamp = date.time / 1000L
                    val lastUpdated = cursor.getLongValue(CommonDataKinds.Event.CONTACT_LAST_UPDATED_TIMESTAMP)
                    val event = Event(
                        id = null,
                        startTS = timestamp,
                        endTS = timestamp,
                        title = name,
                        reminder1Minutes = reminders[0],
                        reminder2Minutes = reminders[1],
                        reminder3Minutes = reminders[2],
                        importId = contactId,
                        timeZone = DateTimeZone.getDefault().id,
                        flags = flags,
                        repeatInterval = YEAR,
                        repeatRule = REPEAT_SAME_DAY,
                        calendarId = calendarId,
                        source = source,
                        lastUpdated = lastUpdated,
                    )

                    val toDelete = importIDs.filter { it.key == contactId && it.value != timestamp }.keys
                    toDelete.forEach { key ->
                        if (eventsDB.deleteBirthdayAnniversary(source, key) == 1) {
                            importIDs.remove(key)
                        }
                    }

                    eventsFound++
                    if (!importIDs.containsKey(contactId)) {
                        if (existingEvents.none { it.title == event.title && it.startTS == event.startTS }) {
                            eventsHelper.insertEvent(event, false, false) { eventsAdded++ }
                        }
                    }
                    break
                } catch (_: Exception) {
                }
            }
        }

        runOnUiThread {
            callback(if (eventsAdded == 0 && eventsFound > 0) -1 else eventsAdded)
        }
    }

    private fun addPrivateEvents(
        birthdays: Boolean,
        contacts: ArrayList<SimpleContact>,
        reminders: ArrayList<Int>,
        callback: (eventsFound: Int, eventsAdded: Int) -> Unit,
    ) {
        var eventsAdded = 0
        var eventsFound = 0
        if (contacts.isEmpty()) {
            callback(0, 0)
            return
        }

        try {
            val calendarId = if (birthdays) {
                eventsHelper.getLocalBirthdaysCalendarId()
            } else {
                eventsHelper.getAnniversariesCalendarId()
            }
            val source = if (birthdays) SOURCE_CONTACT_BIRTHDAY else SOURCE_CONTACT_ANNIVERSARY
            val existingEvents = if (birthdays) eventsDB.getBirthdays() else eventsDB.getAnniversaries()
            val importIDs = HashMap<String, Long>()
            existingEvents.forEach { importIDs[it.importId] = it.startTS }

            contacts.forEach { contact ->
                val events = if (birthdays) contact.birthdays else contact.anniversaries
                events.forEach { raw ->
                    val missingYear = raw.startsWith("--")
                    val format = if (missingYear) "--MM-dd" else "yyyy-MM-dd"
                    val flags = if (missingYear) FLAG_ALL_DAY or FLAG_MISSING_YEAR else FLAG_ALL_DAY
                    val date = SimpleDateFormat(format, Locale.getDefault()).parse(raw) ?: return@forEach
                    val timestamp = date.time / 1000L
                    val event = Event(
                        id = null,
                        startTS = timestamp,
                        endTS = timestamp,
                        title = contact.name,
                        reminder1Minutes = reminders[0],
                        reminder2Minutes = reminders[1],
                        reminder3Minutes = reminders[2],
                        importId = contact.contactId.toString(),
                        timeZone = DateTimeZone.getDefault().id,
                        flags = flags,
                        repeatInterval = YEAR,
                        repeatRule = REPEAT_SAME_DAY,
                        calendarId = calendarId,
                        source = source,
                        lastUpdated = System.currentTimeMillis(),
                    )
                    val cid = contact.contactId.toString()
                    val toDelete = importIDs.filter { it.key == cid && it.value != timestamp }.keys
                    toDelete.forEach { key ->
                        if (eventsDB.deleteBirthdayAnniversary(source, key) == 1) {
                            importIDs.remove(key)
                        }
                    }
                    eventsFound++
                    if (!importIDs.containsKey(cid)) {
                        eventsHelper.insertEvent(event, false, false) { eventsAdded++ }
                    }
                }
            }
        } catch (e: Exception) {
            showErrorToast(e)
        }
        callback(eventsFound, eventsAdded)
    }

    private fun launchSettings() {
        hideKeyboard()
        startActivity(Intent(applicationContext, SettingsActivity::class.java))
    }

    private fun launchAbout() {
        startActivity(Intent(this, AboutActivity::class.java))
    }

    private fun checkWhatsNewDialog() {
        checkWhatsNew(arrayListOf<Release>(), BuildConfig.VERSION_CODE)
    }

    // Legacy compatibility hooks kept for any fragment/adapter references
    fun refreshMenuItems() {}
    fun showGoToDateDialog() {}
    fun toggleGoToTodayVisibility(beVisible: Boolean) {}
    fun openMonthFromYearly(dateTime: DateTime) {
        initialFocusDate = dateTime
        externalNavVersion++
    }

    fun openDayFromMonthly(dateTime: DateTime) {
        initialViewType = DAILY_VIEW
        initialFocusDate = dateTime
        externalNavVersion++
    }

    fun openDayFromWeekly(dateTime: DateTime) {
        initialViewType = DAILY_VIEW
        initialFocusDate = dateTime
        externalNavVersion++
    }

    override fun refreshItems() {
        runOnUiThread {
            loadCalendars()
            refreshTrigger++
        }
    }
}
