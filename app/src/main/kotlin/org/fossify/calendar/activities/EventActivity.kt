package org.fossify.calendar.activities

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Colors
import android.provider.CalendarContract.Events
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.net.toUri
import org.fossify.calendar.R
import org.fossify.calendar.compose.screens.editor.EventEditorScreen
import org.fossify.calendar.compose.screens.editor.EventEditorUiState
import org.fossify.calendar.compose.theme.CalendarExpressiveTheme
import org.fossify.calendar.dialogs.DeleteEventDialog
import org.fossify.calendar.dialogs.EditRepeatingEventDialog
import org.fossify.calendar.dialogs.ReminderWarningDialog
import org.fossify.calendar.dialogs.RepeatLimitTypePickerDialog
import org.fossify.calendar.dialogs.RepeatRuleWeeklyDialog
import org.fossify.calendar.dialogs.SelectCalendarDialog
import org.fossify.calendar.dialogs.SelectEventColorDialog
import org.fossify.calendar.extensions.calDAVHelper
import org.fossify.calendar.extensions.calendarsDB
import org.fossify.calendar.extensions.cancelNotification
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getNewEventTimestampFromCode
import org.fossify.calendar.extensions.getRepetitionText
import org.fossify.calendar.extensions.getShortDaysFromBitmask
import org.fossify.calendar.extensions.isXMonthlyRepetition
import org.fossify.calendar.extensions.isXWeeklyRepetition
import org.fossify.calendar.extensions.isXYearlyRepetition
import org.fossify.calendar.extensions.notifyEvent
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.extensions.shareEvents
import org.fossify.calendar.extensions.showEventRepeatIntervalDialog
import org.fossify.calendar.helpers.CALDAV
import org.fossify.calendar.helpers.CURRENT_TIME_ZONE
import org.fossify.calendar.helpers.DELETE_ALL_OCCURRENCES
import org.fossify.calendar.helpers.DELETE_FUTURE_OCCURRENCES
import org.fossify.calendar.helpers.DELETE_SELECTED_OCCURRENCE
import org.fossify.calendar.helpers.EDIT_ALL_OCCURRENCES
import org.fossify.calendar.helpers.EDIT_FUTURE_OCCURRENCES
import org.fossify.calendar.helpers.EDIT_SELECTED_OCCURRENCE
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.FLAG_ALL_DAY
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.IS_DUPLICATE_INTENT
import org.fossify.calendar.helpers.LOCAL_CALENDAR_ID
import org.fossify.calendar.helpers.NEW_EVENT_SET_HOUR_DURATION
import org.fossify.calendar.helpers.NEW_EVENT_START_TS
import org.fossify.calendar.helpers.REMINDER_EMAIL
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.helpers.REMINDER_OFF
import org.fossify.calendar.helpers.REPEAT_LAST_DAY
import org.fossify.calendar.helpers.REPEAT_ORDER_WEEKDAY
import org.fossify.calendar.helpers.REPEAT_ORDER_WEEKDAY_USE_LAST
import org.fossify.calendar.helpers.REPEAT_SAME_DAY
import org.fossify.calendar.helpers.SOURCE_IMPORTED_ICS
import org.fossify.calendar.helpers.SOURCE_SIMPLE_CALENDAR
import org.fossify.calendar.helpers.STORED_LOCALLY_ONLY
import org.fossify.calendar.helpers.TIME_ZONE
import org.fossify.calendar.helpers.generateImportId
import org.fossify.calendar.models.Attendee
import org.fossify.calendar.models.CalendarEntity
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.MyTimeZone
import org.fossify.calendar.models.Reminder
import org.fossify.commons.dialogs.ColorPickerDialog
import org.fossify.commons.dialogs.ConfirmationAdvancedDialog
import org.fossify.commons.dialogs.PermissionRequiredDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.addBitIf
import org.fossify.commons.extensions.checkAppSideloading
import org.fossify.commons.extensions.getFormattedMinutes
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.launchActivityIntent
import org.fossify.commons.extensions.openNotificationSettings
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.showPickSecondsDialogHelper
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.EVERY_DAY_BIT
import org.fossify.commons.helpers.FRIDAY_BIT
import org.fossify.commons.helpers.MONDAY_BIT
import org.fossify.commons.helpers.SATURDAY_BIT
import org.fossify.commons.helpers.SAVE_DISCARD_PROMPT_INTERVAL
import org.fossify.commons.helpers.SUNDAY_BIT
import org.fossify.commons.helpers.THURSDAY_BIT
import org.fossify.commons.helpers.TUESDAY_BIT
import org.fossify.commons.helpers.WEDNESDAY_BIT
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.models.RadioItem
import org.joda.time.DateTime
import org.joda.time.DateTimeZone
import java.util.regex.Pattern

class EventActivity : SimpleActivity() {
    companion object {
        private const val LAT_LON_PATTERN =
            "^[-+]?([1-8]?\\d(\\.\\d+)?|90(\\.0+)?)([,;])\\s*[-+]?(180(\\.0+)?|((1[0-7]\\d)|([1-9]?\\d))(\\.\\d+)?)\$"
        private const val SELECT_TIME_ZONE_INTENT = 1
    }

    private var uiState by mutableStateOf(EventEditorUiState())

    private var mTitle = ""
    private var mLocation = ""
    private var mDescription = ""
    private var mIsAllDayEvent = false
    private var mReminder1Minutes = REMINDER_OFF
    private var mReminder2Minutes = REMINDER_OFF
    private var mReminder3Minutes = REMINDER_OFF
    private var mReminder1Type = REMINDER_NOTIFICATION
    private var mReminder2Type = REMINDER_NOTIFICATION
    private var mReminder3Type = REMINDER_NOTIFICATION
    private var mRepeatInterval = 0
    private var mRepeatLimit = 0L
    private var mRepeatRule = 0
    private var mCalendarId = LOCAL_CALENDAR_ID
    private var mEventOccurrenceTS = 0L
    private var mLastSavePromptTS = 0L
    private var mEventCalendarId = STORED_LOCALLY_ONLY
    private var mWasCalendarChanged = false
    private var mAttendees = ArrayList<Attendee>()
    private var mOriginalAttendees = ArrayList<Attendee>()
    private var mAvailability = Attendees.AVAILABILITY_BUSY
    private var mAccessLevel = Events.ACCESS_DEFAULT
    private var mStatus = Events.STATUS_CONFIRMED
    private var mStoredCalendars = ArrayList<CalendarEntity>()
    private var mOriginalTimeZone = DateTimeZone.getDefault().id
    private var mOriginalStartTS = 0L
    private var mOriginalEndTS = 0L
    private var mEventColor = 0
    private var mConvertedFromOriginalAllDay = false
    private var mLocations = emptyList<String>()

    private var mEventStartDateTime: DateTime = DateTime.now()
    private var mEventEndDateTime: DateTime = DateTime.now().plusHours(1)
    private lateinit var mEvent: Event

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (checkAppSideloading()) {
            return
        }

        setContent {
            CalendarExpressiveTheme {
                EventEditorScreen(
                    state = uiState,
                    onBack = {
                        maybeShowUnsavedChangesDialog {
                            hideKeyboard()
                            finish()
                        }
                    },
                    onSave = { saveCurrentEvent() },
                    onDelete = { deleteEvent() },
                    onDuplicate = { duplicateEvent() },
                    onShare = { shareEvent() },
                    onTitleChange = {
                        mTitle = it
                        publishState()
                    },
                    onLocationChange = {
                        mLocation = it
                        publishState()
                    },
                    onOpenMap = { showOnMap() },
                    onDescriptionChange = {
                        mDescription = it
                        publishState()
                    },
                    onAllDayChange = { toggleAllDay(it) },
                    onStartDatePicked = { y, m, d -> dateSet(y, m, d, isStart = true) },
                    onStartTimePicked = { h, min -> timeSet(h, min, isStart = true) },
                    onEndDatePicked = { y, m, d -> dateSet(y, m, d, isStart = false) },
                    onEndTimePicked = { h, min -> timeSet(h, min, isStart = false) },
                    onPickTimeZone = { setupTimeZone() },
                    onPickCalendar = { showCalendarDialog() },
                    onPickColor = { showEventColorDialog() },
                    onPickReminder1 = {
                        handleNotificationAvailability {
                            if (config.wasAlarmWarningShown) {
                                showReminderDialog(1)
                            } else {
                                ReminderWarningDialog(this) {
                                    config.wasAlarmWarningShown = true
                                    showReminderDialog(1)
                                }
                            }
                        }
                    },
                    onPickReminder2 = { showReminderDialog(2) },
                    onPickReminder3 = { showReminderDialog(3) },
                    onToggleReminderType = { slot -> toggleReminderType(slot) },
                    onPickRepeatInterval = { showRepeatIntervalDialog() },
                    onPickRepeatRule = { showRepetitionRuleDialog() },
                    onPickRepeatLimit = { showRepetitionTypePicker() },
                    onStatusChange = {
                        mStatus = it
                        publishState()
                    },
                    onAvailabilityChange = {
                        mAvailability = it
                        publishState()
                    },
                    onAccessLevelChange = {
                        mAccessLevel = it
                        publishState()
                    },
                    onAddAttendeeEmail = { email ->
                        if (mAttendees.none { it.email.equals(email, ignoreCase = true) }) {
                            mAttendees.add(
                                Attendee(
                                    contactId = 0,
                                    name = "",
                                    email = email,
                                    status = Attendees.ATTENDEE_STATUS_INVITED,
                                    photoUri = "",
                                    isMe = false,
                                    relationship = Attendees.RELATIONSHIP_NONE,
                                ),
                            )
                            publishState()
                        }
                    },
                    onRemoveAttendee = { attendee ->
                        mAttendees.removeAll { it.email == attendee.email && !it.isMe }
                        publishState()
                    },
                    onUpdateMyAttendeeStatus = { status ->
                        mAttendees.firstOrNull { it.isMe }?.status = status
                        publishState()
                    },
                )
            }
        }

        val eventId = intent?.getLongExtra(EVENT_ID, 0L) ?: 0L
        ensureBackgroundThread {
            mLocations = eventsDB.getAllLocations()
            val event = eventsDB.getEventWithId(eventId)
            if (eventId != 0L && event == null) {
                runOnUiThread {
                    hideKeyboard()
                    finish()
                }
                return@ensureBackgroundThread
            }
            mStoredCalendars = calendarsDB.getCalendars().toMutableList() as ArrayList<CalendarEntity>
            val localCalendar = mStoredCalendars.firstOrNull { it.id == config.lastUsedLocalCalendarId }
            runOnUiThread {
                if (!isDestroyed && !isFinishing) {
                    gotEvent(localCalendar, event)
                }
            }
        }
    }

    override fun onBackPressedCompat(): Boolean {
        maybeShowUnsavedChangesDialog {
            performDefaultBack()
        }
        return true
    }

    @Deprecated("Legacy activity result for SelectTimeZoneActivity")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        if (
            requestCode == SELECT_TIME_ZONE_INTENT &&
            resultCode == RESULT_OK &&
            resultData?.hasExtra(TIME_ZONE) == true
        ) {
            val timeZone = resultData.getSerializableExtra(TIME_ZONE) as MyTimeZone
            if (::mEvent.isInitialized) {
                mEvent.timeZone = timeZone.zoneName
                publishState()
            }
        }
        super.onActivityResult(requestCode, resultCode, resultData)
    }

    private fun gotEvent(localCalendar: CalendarEntity?, event: Event?) {
        if (localCalendar == null || localCalendar.caldavCalendarId != 0) {
            config.lastUsedLocalCalendarId = LOCAL_CALENDAR_ID
        }

        mCalendarId = if (config.defaultCalendarId == -1L) {
            val lastCaldavId = config.lastUsedCaldavCalendarId
            val canUseLastCaldav = config.caldavSync &&
                lastCaldavId != STORED_LOCALLY_ONLY &&
                config.getSyncedCalendarIdsAsList().contains(lastCaldavId)
            if (canUseLastCaldav) {
                mStoredCalendars.firstOrNull { it.caldavCalendarId == lastCaldavId }?.id
                    ?: config.lastUsedLocalCalendarId
            } else {
                config.lastUsedLocalCalendarId
            }
        } else {
            mStoredCalendars.firstOrNull { it.id == config.defaultCalendarId }?.id
                ?: config.lastUsedLocalCalendarId
        }

        if (event != null) {
            mEvent = event
            mEventOccurrenceTS = intent.getLongExtra(EVENT_OCCURRENCE_TS, 0L)
            setupEditEvent()
            if (intent.getBooleanExtra(IS_DUPLICATE_INTENT, false)) {
                mEvent.id = null
            } else {
                cancelNotification(mEvent.id!!)
            }
        } else {
            mEvent = Event(null)
            config.apply {
                mReminder1Minutes = if (usePreviousEventReminders && lastEventReminderMinutes1 >= -1) {
                    lastEventReminderMinutes1
                } else {
                    defaultReminder1
                }
                mReminder2Minutes = if (usePreviousEventReminders && lastEventReminderMinutes2 >= -1) {
                    lastEventReminderMinutes2
                } else {
                    defaultReminder2
                }
                mReminder3Minutes = if (usePreviousEventReminders && lastEventReminderMinutes3 >= -1) {
                    lastEventReminderMinutes3
                } else {
                    defaultReminder3
                }
            }
            setupNewEvent()
        }
        publishState()
    }

    private fun setupEditEvent() {
        val realStart = if (mEventOccurrenceTS == 0L) mEvent.startTS else mEventOccurrenceTS
        val duration = mEvent.endTS - mEvent.startTS
        mOriginalStartTS = realStart
        mOriginalEndTS = realStart + duration
        mOriginalTimeZone = mEvent.timeZone

        if (config.allowChangingTimeZones) {
            try {
                mEventStartDateTime = Formatter.getDateTimeFromTS(realStart)
                    .withZone(DateTimeZone.forID(mOriginalTimeZone))
                mEventEndDateTime = Formatter.getDateTimeFromTS(realStart + duration)
                    .withZone(DateTimeZone.forID(mOriginalTimeZone))
            } catch (e: Exception) {
                showErrorToast(e)
                mEventStartDateTime = Formatter.getDateTimeFromTS(realStart)
                mEventEndDateTime = Formatter.getDateTimeFromTS(realStart + duration)
            }
        } else {
            mEventStartDateTime = Formatter.getDateTimeFromTS(realStart)
            mEventEndDateTime = Formatter.getDateTimeFromTS(realStart + duration)
        }

        mTitle = mEvent.title
        mLocation = mEvent.location
        mDescription = mEvent.description
        mIsAllDayEvent = mEvent.getIsAllDay()
        mReminder1Minutes = mEvent.reminder1Minutes
        mReminder2Minutes = mEvent.reminder2Minutes
        mReminder3Minutes = mEvent.reminder3Minutes
        mReminder1Type = mEvent.reminder1Type
        mReminder2Type = mEvent.reminder2Type
        mReminder3Type = mEvent.reminder3Type
        mRepeatInterval = mEvent.repeatInterval
        mRepeatLimit = mEvent.repeatLimit
        mRepeatRule = mEvent.repeatRule
        mCalendarId = mEvent.calendarId
        mEventCalendarId = mEvent.getCalDAVCalendarId()
        mAvailability = mEvent.availability
        mAccessLevel = mEvent.accessLevel
        mStatus = mEvent.status
        mEventColor = mEvent.color
        mAttendees = ArrayList(mEvent.attendees.map { it.copy() })
        mOriginalAttendees = ArrayList(mEvent.attendees.map { it.copy() })
    }

    private fun setupNewEvent() {
        val selectedCalendar = mStoredCalendars.firstOrNull { it.id == mCalendarId }
        val selectedCaldavId = selectedCalendar?.caldavCalendarId ?: 0
        val isSelectedCaldavOk = selectedCaldavId != 0 && config.caldavSync &&
            config.getSyncedCalendarIdsAsList().contains(selectedCaldavId)

        if (isSelectedCaldavOk) {
            mEventCalendarId = selectedCaldavId
        } else {
            mEventCalendarId = STORED_LOCALLY_ONLY
            if (selectedCalendar == null || selectedCalendar.caldavCalendarId != 0) {
                mCalendarId = config.lastUsedLocalCalendarId
            }
        }

        if (intent.action == Intent.ACTION_EDIT || intent.action == Intent.ACTION_INSERT) {
            val startTS = intent.getLongExtra("beginTime", System.currentTimeMillis()) / 1000L
            val endTS = intent.getLongExtra("endTime", System.currentTimeMillis()) / 1000L
            mEventStartDateTime = Formatter.getDateTimeFromTS(startTS)
            mEventEndDateTime = Formatter.getDateTimeFromTS(endTS)
            mIsAllDayEvent = intent.getBooleanExtra("allDay", false)
            if (mIsAllDayEvent) {
                mEvent.flags = mEvent.flags or FLAG_ALL_DAY
            }
            mTitle = intent.getStringExtra("title").orEmpty()
            mLocation = intent.getStringExtra("eventLocation").orEmpty()
            mDescription = intent.getStringExtra("description").orEmpty()
        } else {
            val startTS = intent.getLongExtra(NEW_EVENT_START_TS, 0L)
            val resolvedStart = if (startTS == 0L) {
                getNewEventTimestampFromCode(Formatter.getTodayCode())
            } else {
                startTS
            }
            mEventStartDateTime = Formatter.getDateTimeFromTS(resolvedStart)
            val addMinutes = if (intent.getBooleanExtra(NEW_EVENT_SET_HOUR_DURATION, false)) {
                if (mEventStartDateTime.hourOfDay == 23) 59 else 60
            } else {
                config.defaultDuration
            }
            mEventEndDateTime = mEventStartDateTime.plusMinutes(addMinutes)
        }

        val (start, end) = getStartEndTimes()
        mEvent.apply {
            startTS = start
            endTS = end
            reminder1Minutes = mReminder1Minutes
            reminder1Type = mReminder1Type
            reminder2Minutes = mReminder2Minutes
            reminder2Type = mReminder2Type
            reminder3Minutes = mReminder3Minutes
            reminder3Type = mReminder3Type
            status = mStatus
            calendarId = mCalendarId
        }
    }

    private fun publishState() {
        if (!::mEvent.isInitialized) return
        val calendar = mStoredCalendars.firstOrNull { it.id == mCalendarId }
        val isCaldav = (calendar?.caldavCalendarId ?: 0) != 0
        mEventCalendarId = if (isCaldav) calendar!!.caldavCalendarId else STORED_LOCALLY_ONLY

        val calTitle = if (isCaldav) {
            calendar!!.caldavDisplayName.ifEmpty { calendar.title }
        } else {
            calendar?.title ?: getString(R.string.regular_event)
        }
        val calSubtitle = if (isCaldav) {
            calendar!!.caldavEmail
        } else {
            getString(R.string.offline_never_synced)
        }
        val canCustomizeColor = if (isCaldav) {
            getEventColors(calendar!!).isNotEmpty()
        } else {
            true
        }

        val showRule = mRepeatInterval.isXWeeklyRepetition() ||
            mRepeatInterval.isXMonthlyRepetition() ||
            mRepeatInterval.isXYearlyRepetition()
        val (ruleLabel, ruleText) = computeRepeatRuleTexts()
        val (limitLabel, limitText) = computeRepeatLimitTexts()

        uiState = EventEditorUiState(
            isExisting = mEvent.id != null,
            title = mTitle,
            location = mLocation,
            description = mDescription,
            isAllDay = mIsAllDayEvent,
            startDateTime = mEventStartDateTime,
            endDateTime = mEventEndDateTime,
            startDateText = Formatter.getDate(this, mEventStartDateTime),
            startTimeText = Formatter.getTime(this, mEventStartDateTime),
            endDateText = Formatter.getDate(this, mEventEndDateTime),
            endTimeText = Formatter.getTime(this, mEventEndDateTime),
            isEndBeforeStart = mEventStartDateTime.isAfter(mEventEndDateTime),
            use24HourFormat = config.use24HourFormat,
            showTimeZone = config.allowChangingTimeZones && !mIsAllDayEvent,
            timeZoneText = mEvent.getTimeZoneString(),
            calendarTitle = calTitle,
            calendarSubtitle = calSubtitle,
            calendarColor = calendar?.color ?: 0xFF1B6B4F.toInt(),
            eventColor = mEventColor,
            canCustomizeColor = canCustomizeColor,
            isCaldavEvent = isCaldav,
            reminder1Minutes = mReminder1Minutes,
            reminder2Minutes = mReminder2Minutes,
            reminder3Minutes = mReminder3Minutes,
            reminder1Text = getFormattedMinutes(mReminder1Minutes),
            reminder2Text = if (mReminder2Minutes == REMINDER_OFF) {
                getString(R.string.add_another_reminder)
            } else {
                getFormattedMinutes(mReminder2Minutes)
            },
            reminder3Text = if (mReminder3Minutes == REMINDER_OFF) {
                getString(R.string.add_another_reminder)
            } else {
                getFormattedMinutes(mReminder3Minutes)
            },
            reminder1Type = mReminder1Type,
            reminder2Type = mReminder2Type,
            reminder3Type = mReminder3Type,
            repeatInterval = mRepeatInterval,
            repeatIntervalText = getRepetitionText(mRepeatInterval),
            showRepeatRule = showRule,
            repeatRuleLabel = ruleLabel,
            repeatRuleText = ruleText,
            showRepeatLimit = mRepeatInterval != 0,
            repeatLimitLabel = limitLabel,
            repeatLimitText = limitText,
            status = mStatus,
            availability = mAvailability,
            accessLevel = mAccessLevel,
            attendees = mAttendees.toList(),
            locationSuggestions = mLocations,
        )
    }

    private fun computeRepeatRuleTexts(): Pair<String, String> {
        return when {
            mRepeatInterval.isXWeeklyRepetition() -> {
                val text = if (mRepeatRule == EVERY_DAY_BIT) {
                    getString(org.fossify.commons.R.string.every_day)
                } else {
                    getShortDaysFromBitmask(mRepeatRule)
                }
                getString(R.string.repeat_on) to text
            }

            mRepeatInterval.isXMonthlyRepetition() -> {
                val label = if (mRepeatRule == REPEAT_ORDER_WEEKDAY || mRepeatRule == REPEAT_ORDER_WEEKDAY_USE_LAST) {
                    getString(R.string.repeat)
                } else {
                    getString(R.string.repeat_on)
                }
                val text = when (mRepeatRule) {
                    REPEAT_SAME_DAY -> getString(R.string.the_same_day)
                    REPEAT_LAST_DAY -> getString(R.string.the_last_day)
                    else -> getRepeatXthDayString(false, mRepeatRule)
                }
                label to text
            }

            mRepeatInterval.isXYearlyRepetition() -> {
                val label = if (mRepeatRule == REPEAT_ORDER_WEEKDAY || mRepeatRule == REPEAT_ORDER_WEEKDAY_USE_LAST) {
                    getString(R.string.repeat)
                } else {
                    getString(R.string.repeat_on)
                }
                val text = when (mRepeatRule) {
                    REPEAT_SAME_DAY -> getString(R.string.the_same_day)
                    else -> getRepeatXthDayInMonthString(false, mRepeatRule)
                }
                label to text
            }

            else -> "" to ""
        }
    }

    private fun computeRepeatLimitTexts(): Pair<String, String> {
        return when {
            mRepeatLimit == 0L -> getString(R.string.repeat) to getString(R.string.forever)
            mRepeatLimit > 0L -> {
                val dt = Formatter.getDateTimeFromTS(mRepeatLimit)
                getString(R.string.repeat_till) to Formatter.getFullDate(this, dt)
            }

            else -> getString(R.string.repeat) to "${-mRepeatLimit} ${getString(R.string.times)}"
        }
    }

    private fun toggleAllDay(isAllDay: Boolean) {
        hideKeyboard()
        if (!isAllDay && mEvent.getIsAllDay() && !mConvertedFromOriginalAllDay) {
            val defaultStartTS = getNewEventTimestampFromCode(Formatter.getDayCodeFromDateTime(mEventStartDateTime))
            val defaultStartTime = Formatter.getDateTimeFromTS(defaultStartTS)
            val endTime = defaultStartTime.plusMinutes(config.defaultDuration)
            mEventStartDateTime = mEventStartDateTime.withTime(
                defaultStartTime.hourOfDay,
                defaultStartTime.minuteOfHour,
                0,
                0,
            )
            mEventEndDateTime = mEventEndDateTime.withTime(
                endTime.hourOfDay,
                endTime.minuteOfHour,
                0,
                0,
            )
            mConvertedFromOriginalAllDay = true
        }
        mIsAllDayEvent = isAllDay
        if (mEventEndDateTime.isBefore(mEventStartDateTime) &&
            mEventStartDateTime.dayOfMonth() == mEventEndDateTime.dayOfMonth() &&
            mEventStartDateTime.monthOfYear() == mEventEndDateTime.monthOfYear()
        ) {
            mEventEndDateTime = mEventEndDateTime.withTime(
                mEventStartDateTime.hourOfDay,
                mEventStartDateTime.minuteOfHour,
                mEventStartDateTime.secondOfMinute,
                0,
            )
        }
        publishState()
    }

    private fun dateSet(year: Int, month: Int, day: Int, isStart: Boolean) {
        if (isStart) {
            val diff = mEventEndDateTime.seconds() - mEventStartDateTime.seconds()
            mEventStartDateTime = mEventStartDateTime.withDate(year, month, day)
            checkRepeatRule()
            mEventEndDateTime = mEventStartDateTime.plusSeconds(diff.toInt())
        } else {
            mEventEndDateTime = mEventEndDateTime.withDate(year, month, day)
        }
        publishState()
    }

    private fun timeSet(hours: Int, minutes: Int, isStart: Boolean) {
        try {
            if (isStart) {
                val diff = mEventEndDateTime.seconds() - mEventStartDateTime.seconds()
                mEventStartDateTime = mEventStartDateTime.withHourOfDay(hours).withMinuteOfHour(minutes)
                mEventEndDateTime = mEventStartDateTime.plusSeconds(diff.toInt())
            } else {
                mEventEndDateTime = mEventEndDateTime.withHourOfDay(hours).withMinuteOfHour(minutes)
            }
            publishState()
        } catch (_: Exception) {
            timeSet((hours + 1) % 24, minutes, isStart)
        }
    }

    private fun setupTimeZone() {
        hideKeyboard()
        Intent(this, SelectTimeZoneActivity::class.java).apply {
            putExtra(CURRENT_TIME_ZONE, mEvent.getTimeZoneString())
            @Suppress("DEPRECATION")
            startActivityForResult(this, SELECT_TIME_ZONE_INTENT)
        }
    }

    private fun showReminderDialog(slot: Int) {
        val current = when (slot) {
            1 -> mReminder1Minutes
            2 -> mReminder2Minutes
            else -> mReminder3Minutes
        }
        showPickSecondsDialogHelper(current, showDuringDayOption = mIsAllDayEvent) { picked ->
            val value = if (picked == -1 || picked == 0) picked else picked / 60
            when (slot) {
                1 -> mReminder1Minutes = value
                2 -> mReminder2Minutes = value
                else -> mReminder3Minutes = value
            }
            publishState()
        }
    }

    private fun toggleReminderType(slot: Int) {
        val current = when (slot) {
            1 -> mReminder1Type
            2 -> mReminder2Type
            else -> mReminder3Type
        }
        val next = if (current == REMINDER_NOTIFICATION) REMINDER_EMAIL else REMINDER_NOTIFICATION
        when (slot) {
            1 -> mReminder1Type = next
            2 -> mReminder2Type = next
            else -> mReminder3Type = next
        }
        publishState()
    }

    private fun showRepeatIntervalDialog() {
        showEventRepeatIntervalDialog(mRepeatInterval) { interval ->
            mRepeatInterval = interval
            when {
                mRepeatInterval.isXWeeklyRepetition() -> mRepeatRule = 1 shl (mEventStartDateTime.dayOfWeek - 1)
                mRepeatInterval.isXMonthlyRepetition() -> mRepeatRule = REPEAT_SAME_DAY
                mRepeatInterval.isXYearlyRepetition() -> mRepeatRule = REPEAT_SAME_DAY
            }
            publishState()
        }
    }

    private fun showRepetitionTypePicker() {
        hideKeyboard()
        RepeatLimitTypePickerDialog(this, mRepeatLimit, mEventStartDateTime.seconds()) {
            mRepeatLimit = it
            publishState()
        }
    }

    private fun showRepetitionRuleDialog() {
        hideKeyboard()
        when {
            mRepeatInterval.isXWeeklyRepetition() -> RepeatRuleWeeklyDialog(this, mRepeatRule) { rule ->
                mRepeatRule = rule
                if (rule == 0) mRepeatInterval = 0
                publishState()
            }

            mRepeatInterval.isXMonthlyRepetition() -> {
                val items = getAvailableMonthlyRepetitionRules()
                RadioGroupDialog(this, items, mRepeatRule) {
                    mRepeatRule = it as Int
                    publishState()
                }
            }

            mRepeatInterval.isXYearlyRepetition() -> {
                val items = getAvailableYearlyRepetitionRules()
                RadioGroupDialog(this, items, mRepeatRule) {
                    mRepeatRule = it as Int
                    publishState()
                }
            }
        }
    }

    private fun checkRepeatRule() {
        if (mRepeatInterval.isXWeeklyRepetition()) {
            val day = mRepeatRule
            if (day == MONDAY_BIT || day == TUESDAY_BIT || day == WEDNESDAY_BIT ||
                day == THURSDAY_BIT || day == FRIDAY_BIT || day == SATURDAY_BIT || day == SUNDAY_BIT
            ) {
                mRepeatRule = 1 shl (mEventStartDateTime.dayOfWeek - 1)
            }
        } else if (mRepeatInterval.isXMonthlyRepetition() || mRepeatInterval.isXYearlyRepetition()) {
            if (mRepeatRule == REPEAT_LAST_DAY && !isLastDayOfTheMonth()) {
                mRepeatRule = REPEAT_SAME_DAY
            }
        }
    }

    private fun getAvailableMonthlyRepetitionRules(): ArrayList<RadioItem> {
        val items = arrayListOf(
            RadioItem(REPEAT_SAME_DAY, getString(R.string.repeat_on_the_same_day_monthly)),
            RadioItem(REPEAT_ORDER_WEEKDAY, getRepeatXthDayString(true, REPEAT_ORDER_WEEKDAY)),
        )
        if (isLastWeekDayOfMonth()) {
            items.add(
                RadioItem(
                    REPEAT_ORDER_WEEKDAY_USE_LAST,
                    getRepeatXthDayString(true, REPEAT_ORDER_WEEKDAY_USE_LAST),
                ),
            )
        }
        if (isLastDayOfTheMonth()) {
            items.add(RadioItem(REPEAT_LAST_DAY, getString(R.string.repeat_on_the_last_day_monthly)))
        }
        return items
    }

    private fun getAvailableYearlyRepetitionRules(): ArrayList<RadioItem> {
        val items = arrayListOf(
            RadioItem(REPEAT_SAME_DAY, getString(R.string.repeat_on_the_same_day_yearly)),
            RadioItem(REPEAT_ORDER_WEEKDAY, getRepeatXthDayInMonthString(true, REPEAT_ORDER_WEEKDAY)),
        )
        if (isLastWeekDayOfMonth()) {
            items.add(
                RadioItem(
                    REPEAT_ORDER_WEEKDAY_USE_LAST,
                    getRepeatXthDayInMonthString(true, REPEAT_ORDER_WEEKDAY_USE_LAST),
                ),
            )
        }
        return items
    }

    private fun isLastDayOfTheMonth() =
        mEventStartDateTime.dayOfMonth == mEventStartDateTime.dayOfMonth().withMaximumValue().dayOfMonth

    private fun isLastWeekDayOfMonth() =
        mEventStartDateTime.monthOfYear != mEventStartDateTime.plusDays(7).monthOfYear

    private fun isMaleGender(day: Int) = day == 1 || day == 2 || day == 4 || day == 5

    private fun getRepeatXthDayString(includeBase: Boolean, repeatRule: Int): String {
        val dayOfWeek = mEventStartDateTime.dayOfWeek
        val base = getString(if (isMaleGender(dayOfWeek)) R.string.repeat_every_m else R.string.repeat_every_f)
        val order = getOrderString(repeatRule)
        val dayString = getString(
            when (dayOfWeek) {
                1 -> R.string.monday_alt
                2 -> R.string.tuesday_alt
                3 -> R.string.wednesday_alt
                4 -> R.string.thursday_alt
                5 -> R.string.friday_alt
                6 -> R.string.saturday_alt
                else -> R.string.sunday_alt
            },
        )
        return if (includeBase) {
            "$base $order $dayString"
        } else {
            val every = getString(if (isMaleGender(dayOfWeek)) R.string.every_m else R.string.every_f)
            "$every $order $dayString"
        }
    }

    private fun getOrderString(repeatRule: Int): String {
        var order = (mEventStartDateTime.dayOfMonth - 1) / 7 + 1
        if (isLastWeekDayOfMonth() && repeatRule == REPEAT_ORDER_WEEKDAY_USE_LAST) {
            order = -1
        }
        val isMale = isMaleGender(mEventStartDateTime.dayOfWeek)
        return getString(
            when (order) {
                1 -> if (isMale) R.string.first_m else R.string.first_f
                2 -> if (isMale) R.string.second_m else R.string.second_f
                3 -> if (isMale) R.string.third_m else R.string.third_f
                4 -> if (isMale) R.string.fourth_m else R.string.fourth_f
                5 -> if (isMale) R.string.fifth_m else R.string.fifth_f
                else -> if (isMale) R.string.last_m else R.string.last_f
            },
        )
    }

    private fun getRepeatXthDayInMonthString(includeBase: Boolean, repeatRule: Int): String {
        val weekDayString = getRepeatXthDayString(includeBase, repeatRule)
        val monthString = resources.getStringArray(
            org.fossify.commons.R.array.in_months,
        )[mEventStartDateTime.monthOfYear - 1]
        return "$weekDayString $monthString"
    }

    private fun showCalendarDialog() {
        hideKeyboard()
        SelectCalendarDialog(
            activity = this,
            currCalendar = mCalendarId,
            showCalDAVCalendars = config.caldavSync,
            showNewCalendarOption = false,
            addLastUsedOneAsFirstOption = false,
            showOnlyWritable = true,
            showManageCalendars = true,
        ) { calendar ->
            mWasCalendarChanged = true
            mCalendarId = calendar.id!!
            if (calendar.caldavCalendarId == 0) {
                mEventCalendarId = STORED_LOCALLY_ONLY
                config.lastUsedLocalCalendarId = mCalendarId
                config.lastUsedCaldavCalendarId = STORED_LOCALLY_ONLY
            } else {
                mEventCalendarId = calendar.caldavCalendarId
                config.lastUsedCaldavCalendarId = calendar.caldavCalendarId
            }
            if (mStoredCalendars.none { it.id == calendar.id }) {
                mStoredCalendars.add(calendar)
            }
            publishState()
        }
    }

    private fun showEventColorDialog() {
        hideKeyboard()
        ensureBackgroundThread {
            if (mEventCalendarId == STORED_LOCALLY_ONLY) {
                val calendar = calendarsDB.getCalendarWithId(mCalendarId) ?: return@ensureBackgroundThread
                val currentColor = if (mEventColor == 0) calendar.color else mEventColor
                runOnUiThread {
                    ColorPickerDialog(
                        activity = this,
                        color = currentColor,
                        addDefaultColorButton = true,
                    ) { wasPositivePressed, newColor ->
                        if (wasPositivePressed) {
                            mEventColor = if (newColor == calendar.color) 0 else newColor
                            publishState()
                        }
                    }
                }
            } else {
                val calendar = eventsHelper.getCalendarWithCalDAVCalendarId(mEventCalendarId)
                    ?: return@ensureBackgroundThread
                val eventColors = getEventColors(calendar)
                val currentColor = if (mEventColor == 0) calendar.color else mEventColor
                runOnUiThread {
                    SelectEventColorDialog(this, eventColors, currentColor) { newColor ->
                        mEventColor = newColor
                        publishState()
                    }
                }
            }
        }
    }

    private fun getEventColors(calendar: CalendarEntity): IntArray {
        return calDAVHelper.getAvailableCalDAVCalendarColors(calendar, Colors.TYPE_EVENT).keys.toIntArray()
    }

    private fun showOnMap() {
        if (mLocation.isBlank()) {
            toast(R.string.please_fill_location)
            return
        }
        val pattern = Pattern.compile(LAT_LON_PATTERN)
        val uri = if (pattern.matcher(mLocation).find()) {
            val delimiter = if (mLocation.contains(';')) ";" else ","
            val parts = mLocation.split(delimiter)
            "geo:${parts.first()},${parts.last()}".toUri()
        } else {
            "geo:0,0?q=${Uri.encode(mLocation)}".toUri()
        }
        launchActivityIntent(Intent(Intent.ACTION_VIEW, uri))
    }

    private fun getStartEndTimes(): Pair<Long, Long> {
        if (mIsAllDayEvent) {
            val newStartTS = mEventStartDateTime.withTimeAtStartOfDay().seconds()
            val newEndTS = mEventEndDateTime.withTimeAtStartOfDay().withHourOfDay(12).seconds()
            return Pair(newStartTS, newEndTS)
        }
        val offset = if (
            !config.allowChangingTimeZones ||
            mEvent.getTimeZoneString().equals(mOriginalTimeZone, true)
        ) {
            0L
        } else {
            val original = mOriginalTimeZone.ifEmpty { DateTimeZone.getDefault().id }
            val millis = System.currentTimeMillis()
            val newOffset = DateTimeZone.forID(mEvent.getTimeZoneString()).getOffset(millis)
            val oldOffset = DateTimeZone.forID(original).getOffset(millis)
            (newOffset - oldOffset) / 1000L
        }
        return Pair(mEventStartDateTime.seconds() - offset, mEventEndDateTime.seconds() - offset)
    }

    private fun getReminders(): ArrayList<Reminder> {
        return arrayListOf(
            Reminder(mReminder1Minutes, mReminder1Type),
            Reminder(mReminder2Minutes, mReminder2Type),
            Reminder(mReminder3Minutes, mReminder3Type),
        ).filter { it.minutes != REMINDER_OFF }
            .sortedBy { it.minutes }
            .toMutableList() as ArrayList<Reminder>
    }

    private fun isEventChanged(): Boolean {
        if (!::mEvent.isInitialized) return false
        val (newStartTS, newEndTS) = getStartEndTimes()
        val hasTimeChanged = if (mOriginalStartTS == 0L) {
            mEvent.startTS != newStartTS || mEvent.endTS != newEndTS
        } else {
            mOriginalStartTS != newStartTS || mOriginalEndTS != newEndTS
        }
        return mTitle != mEvent.title ||
            mLocation != mEvent.location ||
            mDescription != mEvent.description ||
            getReminders() != mEvent.getReminders() ||
            mRepeatInterval != mEvent.repeatInterval ||
            mRepeatRule != mEvent.repeatRule ||
            mRepeatLimit != mEvent.repeatLimit ||
            mAvailability != mEvent.availability ||
            mAccessLevel != mEvent.accessLevel ||
            mStatus != mEvent.status ||
            mCalendarId != mEvent.calendarId ||
            mWasCalendarChanged ||
            mIsAllDayEvent != mEvent.getIsAllDay() ||
            mEventColor != mEvent.color ||
            hasTimeChanged
    }

    private fun maybeShowUnsavedChangesDialog(discard: () -> Unit) {
        val now = System.currentTimeMillis()
        if (now - mLastSavePromptTS > SAVE_DISCARD_PROMPT_INTERVAL && isEventChanged()) {
            mLastSavePromptTS = now
            ConfirmationAdvancedDialog(
                activity = this,
                message = "",
                messageId = org.fossify.commons.R.string.save_before_closing,
                positive = org.fossify.commons.R.string.save,
                negative = org.fossify.commons.R.string.discard,
            ) { save ->
                if (save) saveCurrentEvent() else discard()
            }
        } else {
            discard()
        }
    }

    private fun saveCurrentEvent() {
        if (
            config.wasAlarmWarningShown ||
            (mReminder1Minutes == REMINDER_OFF && mReminder2Minutes == REMINDER_OFF && mReminder3Minutes == REMINDER_OFF)
        ) {
            ensureBackgroundThread { saveEvent() }
        } else {
            ReminderWarningDialog(this) {
                config.wasAlarmWarningShown = true
                ensureBackgroundThread { saveEvent() }
            }
        }
    }

    private fun saveEvent() {
        val newTitle = mTitle.trim()
        if (newTitle.isEmpty()) {
            toast(R.string.title_empty)
            return
        }

        val (newStartTS, newEndTS) = getStartEndTimes()
        if (newStartTS > newEndTS) {
            toast(R.string.end_before_start)
            return
        }

        val wasRepeatable = mEvent.repeatInterval > 0
        val oldSource = mEvent.source
        val newImportId = if (mEvent.id != null) mEvent.importId else generateImportId()

        val selectedCalendar = calendarsDB.getCalendarWithId(mCalendarId) ?: run {
            runOnUiThread { toast(org.fossify.commons.R.string.unknown_error_occurred) }
            return
        }

        val selectedCaldavId = selectedCalendar.caldavCalendarId
        if (selectedCaldavId != 0) {
            val caldavCalendar = calDAVHelper.getCalDAVCalendars("", true)
                .firstOrNull { it.id == selectedCaldavId }
            if (caldavCalendar == null || !caldavCalendar.canWrite()) {
                runOnUiThread { toast(R.string.insufficient_permissions) }
                return
            }
            config.lastUsedCaldavCalendarId = selectedCaldavId
        } else {
            config.lastUsedLocalCalendarId = mCalendarId
            config.lastUsedCaldavCalendarId = STORED_LOCALLY_ONLY
        }

        val newSource = if (selectedCaldavId == 0) SOURCE_SIMPLE_CALENDAR else "$CALDAV-$selectedCaldavId"
        mEventCalendarId = if (selectedCaldavId == 0) STORED_LOCALLY_ONLY else selectedCaldavId

        val reminders = getReminders()
        if (!mIsAllDayEvent) {
            reminders.removeAll { it.minutes < -1 }
        }
        val r1 = reminders.getOrNull(0) ?: Reminder(REMINDER_OFF, REMINDER_NOTIFICATION)
        val r2 = reminders.getOrNull(1) ?: Reminder(REMINDER_OFF, REMINDER_NOTIFICATION)
        val r3 = reminders.getOrNull(2) ?: Reminder(REMINDER_OFF, REMINDER_NOTIFICATION)

        if (config.usePreviousEventReminders) {
            config.lastEventReminderMinutes1 = r1.minutes
            config.lastEventReminderMinutes2 = r2.minutes
            config.lastEventReminderMinutes3 = r3.minutes
        }

        mEvent.apply {
            startTS = newStartTS
            endTS = newEndTS
            title = newTitle
            description = mDescription.trim()
            reminder1Minutes = r1.minutes
            reminder2Minutes = r2.minutes
            reminder3Minutes = r3.minutes
            reminder1Type = if (mEventCalendarId == STORED_LOCALLY_ONLY) REMINDER_NOTIFICATION else r1.type
            reminder2Type = if (mEventCalendarId == STORED_LOCALLY_ONLY) REMINDER_NOTIFICATION else r2.type
            reminder3Type = if (mEventCalendarId == STORED_LOCALLY_ONLY) REMINDER_NOTIFICATION else r3.type
            repeatInterval = mRepeatInterval
            importId = newImportId
            timeZone = if (mIsAllDayEvent || timeZone.isEmpty()) DateTimeZone.getDefault().id else timeZone
            flags = flags.addBitIf(mIsAllDayEvent, FLAG_ALL_DAY)
            repeatLimit = if (repeatInterval == 0) 0 else mRepeatLimit
            repeatRule = mRepeatRule
            attendees = if (mEventCalendarId == STORED_LOCALLY_ONLY) emptyList() else mAttendees.distinctBy { it.email }
            calendarId = mCalendarId
            lastUpdated = System.currentTimeMillis()
            source = newSource
            location = mLocation.trim()
            accessLevel = mAccessLevel
            availability = mAvailability
            status = mStatus
            color = mEventColor
        }

        if (mEvent.id != null && oldSource != newSource && oldSource != SOURCE_IMPORTED_ICS) {
            if (mRepeatInterval > 0 && wasRepeatable) {
                eventsHelper.applyOriginalStartEndTimes(mEvent, mOriginalStartTS, mOriginalEndTS)
            }
            eventsHelper.deleteEvent(mEvent.id!!, true)
            mEvent.id = null
        }

        if (mEvent.getReminders().isNotEmpty()) {
            handleNotificationPermission { granted ->
                if (granted) {
                    ensureBackgroundThread { storeEvent(wasRepeatable) }
                } else {
                    PermissionRequiredDialog(
                        activity = this,
                        textId = org.fossify.commons.R.string.allow_notifications_reminders,
                        positiveActionCallback = { openNotificationSettings() },
                    )
                }
            }
        } else {
            storeEvent(wasRepeatable)
        }
    }

    private fun storeEvent(wasRepeatable: Boolean) {
        if (mEvent.id == null) {
            eventsHelper.insertEvent(mEvent, addToCalDAV = true, showToasts = true) {
                hideKeyboard()
                if (DateTime.now().isAfter(mEventStartDateTime.millis) &&
                    mEvent.repeatInterval == 0 &&
                    mEvent.getReminders().any { it.type == REMINDER_NOTIFICATION }
                ) {
                    notifyEvent(mEvent)
                }
                finish()
            }
        } else if (mRepeatInterval > 0 && wasRepeatable) {
            runOnUiThread {
                EditRepeatingEventDialog(this) { rule ->
                    hideKeyboard()
                    when (rule) {
                        EDIT_SELECTED_OCCURRENCE -> eventsHelper.editSelectedOccurrence(
                            mEvent,
                            mEventOccurrenceTS,
                            true,
                        ) { finish() }

                        EDIT_FUTURE_OCCURRENCES -> eventsHelper.editFutureOccurrences(
                            mEvent,
                            mEventOccurrenceTS,
                            true,
                        ) { finish() }

                        EDIT_ALL_OCCURRENCES -> eventsHelper.editAllOccurrences(
                            mEvent,
                            mOriginalStartTS,
                            mOriginalEndTS,
                            true,
                        ) { finish() }
                    }
                }
            }
        } else {
            hideKeyboard()
            eventsHelper.updateEvent(mEvent, updateAtCalDAV = true, showToasts = true) {
                finish()
            }
        }
    }

    private fun shareEvent() {
        val id = mEvent.id ?: return
        shareEvents(arrayListOf(id))
    }

    private fun duplicateEvent() {
        val id = mEvent.id ?: return
        hideKeyboard()
        finish()
        Intent(this, EventActivity::class.java).apply {
            putExtra(EVENT_ID, id)
            putExtra(EVENT_OCCURRENCE_TS, mEventOccurrenceTS)
            putExtra(IS_DUPLICATE_INTENT, true)
            startActivity(this)
        }
    }

    private fun deleteEvent() {
        val id = mEvent.id ?: return
        DeleteEventDialog(this, arrayListOf(id), mEvent.repeatInterval > 0) { rule ->
            ensureBackgroundThread {
                when (rule) {
                    DELETE_SELECTED_OCCURRENCE -> eventsHelper.deleteRepeatingEventOccurrence(
                        parentEventId = id,
                        occurrenceTS = mEventOccurrenceTS,
                        addToCalDAV = true,
                    )

                    DELETE_FUTURE_OCCURRENCES -> eventsHelper.addEventRepeatLimit(id, mEventOccurrenceTS)
                    DELETE_ALL_OCCURRENCES -> eventsHelper.deleteEvent(id, deleteFromCalDAV = true)
                }
                runOnUiThread {
                    hideKeyboard()
                    finish()
                }
            }
        }
    }
}
