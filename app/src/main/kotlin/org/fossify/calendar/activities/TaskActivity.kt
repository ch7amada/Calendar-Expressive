package org.fossify.calendar.activities

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.fossify.calendar.R
import org.fossify.calendar.compose.screens.editor.TaskEditorScreen
import org.fossify.calendar.compose.screens.editor.TaskEditorUiState
import org.fossify.calendar.compose.theme.CalendarExpressiveTheme
import org.fossify.calendar.dialogs.DeleteEventDialog
import org.fossify.calendar.dialogs.EditRepeatingEventDialog
import org.fossify.calendar.dialogs.ReminderWarningDialog
import org.fossify.calendar.dialogs.RepeatLimitTypePickerDialog
import org.fossify.calendar.dialogs.RepeatRuleWeeklyDialog
import org.fossify.calendar.dialogs.SelectCalendarDialog
import org.fossify.calendar.extensions.calendarsDB
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsDB
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getNewEventTimestampFromCode
import org.fossify.calendar.extensions.getRepetitionText
import org.fossify.calendar.extensions.getShortDaysFromBitmask
import org.fossify.calendar.extensions.isTaskCompleted
import org.fossify.calendar.extensions.isXMonthlyRepetition
import org.fossify.calendar.extensions.isXWeeklyRepetition
import org.fossify.calendar.extensions.isXYearlyRepetition
import org.fossify.calendar.extensions.notifyEvent
import org.fossify.calendar.extensions.seconds
import org.fossify.calendar.extensions.shareEvents
import org.fossify.calendar.extensions.showEventRepeatIntervalDialog
import org.fossify.calendar.extensions.updateTaskCompletion
import org.fossify.calendar.helpers.DELETE_ALL_OCCURRENCES
import org.fossify.calendar.helpers.DELETE_FUTURE_OCCURRENCES
import org.fossify.calendar.helpers.DELETE_SELECTED_OCCURRENCE
import org.fossify.calendar.helpers.EDIT_ALL_OCCURRENCES
import org.fossify.calendar.helpers.EDIT_FUTURE_OCCURRENCES
import org.fossify.calendar.helpers.EDIT_SELECTED_OCCURRENCE
import org.fossify.calendar.helpers.EVENT_ID
import org.fossify.calendar.helpers.EVENT_OCCURRENCE_TS
import org.fossify.calendar.helpers.FLAG_ALL_DAY
import org.fossify.calendar.helpers.FLAG_TASK_COMPLETED
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.IS_DUPLICATE_INTENT
import org.fossify.calendar.helpers.IS_TASK_COMPLETED
import org.fossify.calendar.helpers.LOCAL_CALENDAR_ID
import org.fossify.calendar.helpers.NEW_EVENT_START_TS
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.helpers.REMINDER_OFF
import org.fossify.calendar.helpers.REPEAT_LAST_DAY
import org.fossify.calendar.helpers.REPEAT_ORDER_WEEKDAY
import org.fossify.calendar.helpers.REPEAT_ORDER_WEEKDAY_USE_LAST
import org.fossify.calendar.helpers.REPEAT_SAME_DAY
import org.fossify.calendar.helpers.TYPE_TASK
import org.fossify.calendar.helpers.generateImportId
import org.fossify.calendar.models.CalendarEntity
import org.fossify.calendar.models.Event
import org.fossify.calendar.models.Reminder
import org.fossify.commons.dialogs.ColorPickerDialog
import org.fossify.commons.dialogs.ConfirmationAdvancedDialog
import org.fossify.commons.dialogs.PermissionRequiredDialog
import org.fossify.commons.dialogs.RadioGroupDialog
import org.fossify.commons.extensions.addBitIf
import org.fossify.commons.extensions.checkAppSideloading
import org.fossify.commons.extensions.getFormattedMinutes
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.openNotificationSettings
import org.fossify.commons.extensions.removeBit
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

class TaskActivity : SimpleActivity() {
    private var uiState by mutableStateOf(TaskEditorUiState())

    private var mTitle = ""
    private var mDescription = ""
    private var mCalendarId = LOCAL_CALENDAR_ID
    private var mTaskDateTime: DateTime = DateTime.now()
    private lateinit var mTask: Event
    private var mStoredCalendars = ArrayList<CalendarEntity>()

    private var mIsAllDayTask = false
    private var mReminder1Minutes = REMINDER_OFF
    private var mReminder2Minutes = REMINDER_OFF
    private var mReminder3Minutes = REMINDER_OFF
    private var mRepeatInterval = 0
    private var mRepeatLimit = 0L
    private var mRepeatRule = 0
    private var mTaskOccurrenceTS = 0L
    private var mOriginalStartTS = 0L
    private var mTaskCompleted = false
    private var mLastSavePromptTS = 0L
    private var mEventColor = 0
    private var mConvertedFromOriginalAllDay = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (checkAppSideloading()) {
            return
        }

        setContent {
            CalendarExpressiveTheme {
                TaskEditorScreen(
                    state = uiState,
                    onBack = {
                        maybeShowUnsavedChangesDialog {
                            hideKeyboard()
                            finish()
                        }
                    },
                    onSave = { saveCurrentTask() },
                    onToggleComplete = { toggleTaskCompletion() },
                    onDelete = { deleteTask() },
                    onDuplicate = { duplicateTask() },
                    onShare = { shareTask() },
                    onTitleChange = {
                        mTitle = it
                        publishState()
                    },
                    onDescriptionChange = {
                        mDescription = it
                        publishState()
                    },
                    onAllDayChange = { toggleAllDay(it) },
                    onDatePicked = { y, m, d ->
                        mTaskDateTime = mTaskDateTime.withDate(y, m, d)
                        checkRepeatRule()
                        publishState()
                    },
                    onTimePicked = { h, min ->
                        mTaskDateTime = mTaskDateTime.withHourOfDay(h).withMinuteOfHour(min)
                        publishState()
                    },
                    onPickCalendar = { showCalendarDialog() },
                    onPickColor = { showTaskColorDialog() },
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
                    onPickRepeatInterval = { showRepeatIntervalDialog() },
                    onPickRepeatRule = { showRepetitionRuleDialog() },
                    onPickRepeatLimit = { showRepetitionTypePicker() },
                )
            }
        }

        val taskId = intent?.getLongExtra(EVENT_ID, 0L) ?: 0L
        ensureBackgroundThread {
            val task = eventsDB.getTaskWithId(taskId)
            if (taskId != 0L && task == null) {
                runOnUiThread {
                    hideKeyboard()
                    finish()
                }
                return@ensureBackgroundThread
            }
            mStoredCalendars = calendarsDB.getCalendars().toMutableList() as ArrayList<CalendarEntity>
            val localCalendar = mStoredCalendars.firstOrNull { it.id == config.lastUsedLocalCalendarId }
            val completedReal = if (task != null) {
                val occ = intent.getLongExtra(EVENT_OCCURRENCE_TS, 0L)
                val ts = if (occ == 0L) task.startTS else occ
                isTaskCompleted(task.copy(startTS = ts))
            } else {
                false
            }
            runOnUiThread {
                if (!isDestroyed && !isFinishing) {
                    gotTask(localCalendar, task, completedReal)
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

    private fun gotTask(localCalendar: CalendarEntity?, task: Event?, completedReal: Boolean) {
        if (localCalendar == null || localCalendar.caldavCalendarId != 0) {
            config.lastUsedLocalCalendarId = LOCAL_CALENDAR_ID
        }

        mCalendarId = if (config.defaultCalendarId == -1L) {
            config.lastUsedLocalCalendarId
        } else {
            val def = mStoredCalendars.firstOrNull { it.id == config.defaultCalendarId }
            if (def?.caldavCalendarId == 0) config.defaultCalendarId else config.lastUsedLocalCalendarId
        }

        if (task != null) {
            mTask = task
            mTaskOccurrenceTS = intent.getLongExtra(EVENT_OCCURRENCE_TS, 0L)
            mTaskCompleted = completedReal || intent.getBooleanExtra(IS_TASK_COMPLETED, false)
            val realStart = if (mTaskOccurrenceTS == 0L) mTask.startTS else mTaskOccurrenceTS
            mOriginalStartTS = realStart
            mTaskDateTime = Formatter.getDateTimeFromTS(realStart)
            mCalendarId = mTask.calendarId
            mReminder1Minutes = mTask.reminder1Minutes
            mReminder2Minutes = mTask.reminder2Minutes
            mReminder3Minutes = mTask.reminder3Minutes
            mRepeatInterval = mTask.repeatInterval
            mRepeatLimit = mTask.repeatLimit
            mRepeatRule = mTask.repeatRule
            mEventColor = mTask.color
            mTitle = mTask.title
            mDescription = mTask.description
            mIsAllDayTask = mTask.getIsAllDay()
            if (intent.getBooleanExtra(IS_DUPLICATE_INTENT, false)) {
                mTask.id = null
            }
        } else {
            mTask = Event(null)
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
            val startTS = intent.getLongExtra(NEW_EVENT_START_TS, 0L)
            val resolved = if (startTS == 0L) {
                getNewEventTimestampFromCode(Formatter.getTodayCode())
            } else {
                startTS
            }
            mTaskDateTime = Formatter.getDateTimeFromTS(resolved)
            mTask.apply {
                this.startTS = mTaskDateTime.seconds()
                this.endTS = mTaskDateTime.seconds()
                reminder1Minutes = mReminder1Minutes
                reminder2Minutes = mReminder2Minutes
                reminder3Minutes = mReminder3Minutes
                calendarId = mCalendarId
            }
        }
        publishState()
    }

    private fun publishState() {
        if (!::mTask.isInitialized) return
        val calendar = mStoredCalendars.firstOrNull { it.id == mCalendarId }
        val showRule = mRepeatInterval.isXWeeklyRepetition() ||
            mRepeatInterval.isXMonthlyRepetition() ||
            mRepeatInterval.isXYearlyRepetition()
        val (ruleLabel, ruleText) = computeRepeatRuleTexts()
        val (limitLabel, limitText) = computeRepeatLimitTexts()

        uiState = TaskEditorUiState(
            isExisting = mTask.id != null,
            isCompleted = mTaskCompleted,
            title = mTitle,
            description = mDescription,
            isAllDay = mIsAllDayTask,
            taskDateTime = mTaskDateTime,
            dateText = Formatter.getDate(this, mTaskDateTime),
            timeText = Formatter.getTime(this, mTaskDateTime),
            use24HourFormat = config.use24HourFormat,
            calendarTitle = calendar?.title ?: getString(R.string.regular_event),
            calendarColor = calendar?.color ?: 0xFF1B6B4F.toInt(),
            taskColor = mEventColor,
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
            repeatIntervalText = getRepetitionText(mRepeatInterval),
            showRepeatRule = showRule,
            repeatRuleLabel = ruleLabel,
            repeatRuleText = ruleText,
            showRepeatLimit = mRepeatInterval != 0,
            repeatLimitLabel = limitLabel,
            repeatLimitText = limitText,
        )
    }

    private fun toggleTaskCompletion() {
        if (!::mTask.isInitialized || mTask.id == null) return
        ensureBackgroundThread {
            val newCompleted = !mTaskCompleted
            updateTaskCompletion(mTask.copy(startTS = mOriginalStartTS), newCompleted)
            runOnUiThread {
                hideKeyboard()
                finish()
            }
        }
    }

    private fun toggleAllDay(isChecked: Boolean) {
        hideKeyboard()
        if (!isChecked && mTask.getIsAllDay() && !mConvertedFromOriginalAllDay) {
            val defaultStartTS = getNewEventTimestampFromCode(Formatter.getDayCodeFromDateTime(mTaskDateTime))
            val dt = Formatter.getDateTimeFromTS(defaultStartTS)
            mTaskDateTime = mTaskDateTime.withTime(dt.hourOfDay, dt.minuteOfHour, 0, 0)
            mConvertedFromOriginalAllDay = true
        }
        mIsAllDayTask = isChecked
        publishState()
    }

    private fun showReminderDialog(slot: Int) {
        val current = when (slot) {
            1 -> mReminder1Minutes
            2 -> mReminder2Minutes
            else -> mReminder3Minutes
        }
        showPickSecondsDialogHelper(current, showDuringDayOption = mIsAllDayTask) { picked ->
            val value = if (picked == -1 || picked == 0) picked else picked / 60
            when (slot) {
                1 -> mReminder1Minutes = value
                2 -> mReminder2Minutes = value
                else -> mReminder3Minutes = value
            }
            publishState()
        }
    }

    private fun showRepeatIntervalDialog() {
        showEventRepeatIntervalDialog(mRepeatInterval) { interval ->
            mRepeatInterval = interval
            when {
                mRepeatInterval.isXWeeklyRepetition() -> mRepeatRule = 1 shl (mTaskDateTime.dayOfWeek - 1)
                mRepeatInterval.isXMonthlyRepetition() -> mRepeatRule = REPEAT_SAME_DAY
                mRepeatInterval.isXYearlyRepetition() -> mRepeatRule = REPEAT_SAME_DAY
            }
            publishState()
        }
    }

    private fun showRepetitionTypePicker() {
        hideKeyboard()
        RepeatLimitTypePickerDialog(this, mRepeatLimit, mTaskDateTime.seconds()) {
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
                RadioGroupDialog(this, items, mRepeatRule) {
                    mRepeatRule = it as Int
                    publishState()
                }
            }

            mRepeatInterval.isXYearlyRepetition() -> {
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
                RadioGroupDialog(this, items, mRepeatRule) {
                    mRepeatRule = it as Int
                    publishState()
                }
            }
        }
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
            mRepeatLimit > 0L -> getString(R.string.repeat_till) to Formatter.getFullDate(
                this,
                Formatter.getDateTimeFromTS(mRepeatLimit),
            )

            else -> getString(R.string.repeat) to "${-mRepeatLimit} ${getString(R.string.times)}"
        }
    }

    private fun checkRepeatRule() {
        if (mRepeatInterval.isXWeeklyRepetition()) {
            val day = mRepeatRule
            if (day == MONDAY_BIT || day == TUESDAY_BIT || day == WEDNESDAY_BIT ||
                day == THURSDAY_BIT || day == FRIDAY_BIT || day == SATURDAY_BIT || day == SUNDAY_BIT
            ) {
                mRepeatRule = 1 shl (mTaskDateTime.dayOfWeek - 1)
            }
        } else if (mRepeatInterval.isXMonthlyRepetition() || mRepeatInterval.isXYearlyRepetition()) {
            if (mRepeatRule == REPEAT_LAST_DAY && !isLastDayOfTheMonth()) {
                mRepeatRule = REPEAT_SAME_DAY
            }
        }
    }

    private fun isLastDayOfTheMonth() =
        mTaskDateTime.dayOfMonth == mTaskDateTime.dayOfMonth().withMaximumValue().dayOfMonth

    private fun isLastWeekDayOfMonth() =
        mTaskDateTime.monthOfYear != mTaskDateTime.plusDays(7).monthOfYear

    private fun isMaleGender(day: Int) = day == 1 || day == 2 || day == 4 || day == 5

    private fun getRepeatXthDayString(includeBase: Boolean, repeatRule: Int): String {
        val dayOfWeek = mTaskDateTime.dayOfWeek
        val base = getString(if (isMaleGender(dayOfWeek)) R.string.repeat_every_m else R.string.repeat_every_f)
        var order = (mTaskDateTime.dayOfMonth - 1) / 7 + 1
        if (isLastWeekDayOfMonth() && repeatRule == REPEAT_ORDER_WEEKDAY_USE_LAST) order = -1
        val isMale = isMaleGender(dayOfWeek)
        val orderText = getString(
            when (order) {
                1 -> if (isMale) R.string.first_m else R.string.first_f
                2 -> if (isMale) R.string.second_m else R.string.second_f
                3 -> if (isMale) R.string.third_m else R.string.third_f
                4 -> if (isMale) R.string.fourth_m else R.string.fourth_f
                5 -> if (isMale) R.string.fifth_m else R.string.fifth_f
                else -> if (isMale) R.string.last_m else R.string.last_f
            },
        )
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
            "$base $orderText $dayString"
        } else {
            val every = getString(if (isMale) R.string.every_m else R.string.every_f)
            "$every $orderText $dayString"
        }
    }

    private fun getRepeatXthDayInMonthString(includeBase: Boolean, repeatRule: Int): String {
        val weekDayString = getRepeatXthDayString(includeBase, repeatRule)
        val monthString = resources.getStringArray(
            org.fossify.commons.R.array.in_months,
        )[mTaskDateTime.monthOfYear - 1]
        return "$weekDayString $monthString"
    }

    private fun showCalendarDialog() {
        hideKeyboard()
        SelectCalendarDialog(
            activity = this,
            currCalendar = mCalendarId,
            showCalDAVCalendars = false,
            showNewCalendarOption = false,
            addLastUsedOneAsFirstOption = false,
            showOnlyWritable = true,
            showManageCalendars = true,
        ) { calendar ->
            mCalendarId = calendar.id!!
            config.lastUsedLocalCalendarId = mCalendarId
            if (mStoredCalendars.none { it.id == calendar.id }) {
                mStoredCalendars.add(calendar)
            }
            publishState()
        }
    }

    private fun showTaskColorDialog() {
        hideKeyboard()
        ensureBackgroundThread {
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
        }
    }

    private fun getReminders(): ArrayList<Reminder> {
        return arrayListOf(
            Reminder(mReminder1Minutes, REMINDER_NOTIFICATION),
            Reminder(mReminder2Minutes, REMINDER_NOTIFICATION),
            Reminder(mReminder3Minutes, REMINDER_NOTIFICATION),
        ).filter { it.minutes != REMINDER_OFF }
            .sortedBy { it.minutes }
            .toMutableList() as ArrayList<Reminder>
    }

    private fun isTaskChanged(): Boolean {
        if (!::mTask.isInitialized) return false
        val newStartTS = mTaskDateTime.seconds()
        val hasTimeChanged = if (mOriginalStartTS == 0L) {
            mTask.startTS != newStartTS
        } else {
            mOriginalStartTS != newStartTS
        }
        return mTitle != mTask.title ||
            mDescription != mTask.description ||
            getReminders() != mTask.getReminders() ||
            mRepeatInterval != mTask.repeatInterval ||
            mRepeatRule != mTask.repeatRule ||
            mRepeatLimit != mTask.repeatLimit ||
            mCalendarId != mTask.calendarId ||
            mEventColor != mTask.color ||
            hasTimeChanged
    }

    private fun maybeShowUnsavedChangesDialog(discard: () -> Unit) {
        val now = System.currentTimeMillis()
        if (now - mLastSavePromptTS > SAVE_DISCARD_PROMPT_INTERVAL && isTaskChanged()) {
            mLastSavePromptTS = now
            ConfirmationAdvancedDialog(
                activity = this,
                message = "",
                messageId = org.fossify.commons.R.string.save_before_closing,
                positive = org.fossify.commons.R.string.save,
                negative = org.fossify.commons.R.string.discard,
            ) { save ->
                if (save) saveCurrentTask() else discard()
            }
        } else {
            discard()
        }
    }

    private fun saveCurrentTask() {
        if (
            config.wasAlarmWarningShown ||
            (mReminder1Minutes == REMINDER_OFF && mReminder2Minutes == REMINDER_OFF && mReminder3Minutes == REMINDER_OFF)
        ) {
            ensureBackgroundThread { saveTask() }
        } else {
            ReminderWarningDialog(this) {
                config.wasAlarmWarningShown = true
                ensureBackgroundThread { saveTask() }
            }
        }
    }

    private fun saveTask() {
        val newTitle = mTitle.trim()
        if (newTitle.isEmpty()) {
            toast(R.string.title_empty)
            return
        }

        val wasRepeatable = mTask.repeatInterval > 0
        val newImportId = if (mTask.id != null) mTask.importId else generateImportId()
        val reminders = getReminders()
        if (!mIsAllDayTask) {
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

        config.lastUsedLocalCalendarId = mCalendarId
        mTask.apply {
            startTS = mTaskDateTime.withSecondOfMinute(0).withMillisOfSecond(0).seconds()
            endTS = startTS
            title = newTitle
            description = mDescription.trim()
            if (!wasRepeatable && isTaskCompleted()) {
                flags = flags.removeBit(FLAG_TASK_COMPLETED)
                ensureBackgroundThread { updateTaskCompletion(copy(startTS = mOriginalStartTS), true) }
            }
            importId = newImportId
            flags = flags.addBitIf(mIsAllDayTask, FLAG_ALL_DAY)
            lastUpdated = System.currentTimeMillis()
            calendarId = mCalendarId
            type = TYPE_TASK
            reminder1Minutes = r1.minutes
            reminder1Type = REMINDER_NOTIFICATION
            reminder2Minutes = r2.minutes
            reminder2Type = REMINDER_NOTIFICATION
            reminder3Minutes = r3.minutes
            reminder3Type = REMINDER_NOTIFICATION
            repeatInterval = mRepeatInterval
            repeatLimit = if (repeatInterval == 0) 0 else mRepeatLimit
            repeatRule = mRepeatRule
            color = mEventColor
        }

        if (mTask.getReminders().isNotEmpty()) {
            handleNotificationPermission { granted ->
                if (granted) {
                    ensureBackgroundThread { storeTask(wasRepeatable) }
                } else {
                    PermissionRequiredDialog(
                        activity = this,
                        textId = org.fossify.commons.R.string.allow_notifications_reminders,
                        positiveActionCallback = { openNotificationSettings() },
                    )
                }
            }
        } else {
            storeTask(wasRepeatable)
        }
    }

    private fun storeTask(wasRepeatable: Boolean) {
        if (mTask.id == null) {
            eventsHelper.insertTask(mTask, true) {
                hideKeyboard()
                if (DateTime.now().isAfter(mTaskDateTime.millis) &&
                    mTask.repeatInterval == 0 &&
                    mTask.getReminders().any { it.type == REMINDER_NOTIFICATION }
                ) {
                    notifyEvent(mTask)
                }
                finish()
            }
        } else if (mRepeatInterval > 0 && wasRepeatable) {
            runOnUiThread {
                EditRepeatingEventDialog(this, isTask = true) { rule ->
                    hideKeyboard()
                    when (rule) {
                        EDIT_SELECTED_OCCURRENCE -> eventsHelper.editSelectedOccurrence(
                            mTask,
                            mTaskOccurrenceTS,
                            true,
                        ) { finish() }

                        EDIT_FUTURE_OCCURRENCES -> eventsHelper.editFutureOccurrences(
                            mTask,
                            mTaskOccurrenceTS,
                            true,
                        ) { finish() }

                        EDIT_ALL_OCCURRENCES -> eventsHelper.editAllOccurrences(
                            mTask,
                            mOriginalStartTS,
                            showToasts = true,
                        ) { finish() }
                    }
                }
            }
        } else {
            hideKeyboard()
            eventsHelper.updateEvent(mTask, updateAtCalDAV = false, showToasts = true) {
                finish()
            }
        }
    }

    private fun shareTask() {
        val id = mTask.id ?: return
        shareEvents(arrayListOf(id))
    }

    private fun duplicateTask() {
        val id = mTask.id ?: return
        hideKeyboard()
        finish()
        Intent(this, TaskActivity::class.java).apply {
            putExtra(EVENT_ID, id)
            putExtra(IS_DUPLICATE_INTENT, true)
            startActivity(this)
        }
    }

    private fun deleteTask() {
        val id = mTask.id ?: return
        DeleteEventDialog(this, arrayListOf(id), mTask.repeatInterval > 0, isTask = true) { rule ->
            ensureBackgroundThread {
                when (rule) {
                    DELETE_SELECTED_OCCURRENCE -> eventsHelper.deleteRepeatingEventOccurrence(
                        parentEventId = id,
                        occurrenceTS = mTaskOccurrenceTS,
                        addToCalDAV = false,
                    )

                    DELETE_FUTURE_OCCURRENCES -> eventsHelper.addEventRepeatLimit(id, mTaskOccurrenceTS)
                    DELETE_ALL_OCCURRENCES -> eventsHelper.deleteEvent(id, deleteFromCalDAV = false)
                }
                runOnUiThread {
                    hideKeyboard()
                    finish()
                }
            }
        }
    }
}
