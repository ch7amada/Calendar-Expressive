package org.fossify.calendar.activities

import android.content.ActivityNotFoundException
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.CalendarColorDot
import org.fossify.calendar.compose.components.CalendarSwitch
import org.fossify.calendar.compose.components.CalendarTopBar
import org.fossify.calendar.compose.components.ExpressiveSingleChoiceDialog
import org.fossify.calendar.compose.components.ExpressiveTimePickerDialog
import org.fossify.calendar.compose.theme.CalendarExpressiveTheme
import org.fossify.calendar.compose.theme.LocalCalendarAppearance
import org.fossify.calendar.compose.theme.calendarColorScheme
import org.fossify.calendar.compose.theme.connectedRowShape
import org.fossify.calendar.dialogs.ExportEventsDialog
import org.fossify.calendar.dialogs.ManageAutomaticBackupsDialog
import org.fossify.calendar.dialogs.ManageSyncedCalendarsDialog
import org.fossify.calendar.dialogs.SelectCalendarDialog
import org.fossify.calendar.dialogs.SelectCalendarsDialog
import org.fossify.calendar.extensions.calDAVHelper
import org.fossify.calendar.extensions.calendarsDB
import org.fossify.calendar.extensions.cancelScheduledAutomaticBackup
import org.fossify.calendar.extensions.config
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.extensions.getSyncedCalDAVCalendars
import org.fossify.calendar.extensions.scheduleNextAutomaticBackup
import org.fossify.calendar.extensions.showImportEventsDialog
import org.fossify.calendar.extensions.tryImportEventsFromFile
import org.fossify.calendar.extensions.updateWidgets
import org.fossify.calendar.helpers.ALLOW_CHANGING_TIME_ZONES
import org.fossify.calendar.helpers.ALLOW_CREATING_TASKS
import org.fossify.calendar.helpers.ALLOW_CUSTOMIZE_DAY_COUNT
import org.fossify.calendar.helpers.CalendarAppearance
import org.fossify.calendar.helpers.CalendarPalette
import org.fossify.calendar.helpers.CalendarThemeMode
import org.fossify.calendar.helpers.DAILY_VIEW
import org.fossify.calendar.helpers.DEFAULT_DURATION
import org.fossify.calendar.helpers.DEFAULT_REMINDER_1
import org.fossify.calendar.helpers.DEFAULT_REMINDER_2
import org.fossify.calendar.helpers.DEFAULT_REMINDER_3
import org.fossify.calendar.helpers.DEFAULT_START_TIME
import org.fossify.calendar.helpers.DEFAULT_START_TIME_CURRENT_TIME
import org.fossify.calendar.helpers.DEFAULT_START_TIME_NEXT_FULL_HOUR
import org.fossify.calendar.helpers.DIM_COMPLETED_TASKS
import org.fossify.calendar.helpers.DIM_PAST_EVENTS
import org.fossify.calendar.helpers.DISPLAY_DESCRIPTION
import org.fossify.calendar.helpers.DISPLAY_PAST_EVENTS
import org.fossify.calendar.helpers.EVENTS_LIST_VIEW
import org.fossify.calendar.helpers.Formatter
import org.fossify.calendar.helpers.HIGHLIGHT_WEEKENDS
import org.fossify.calendar.helpers.HIGHLIGHT_WEEKENDS_COLOR
import org.fossify.calendar.helpers.IcsExporter
import org.fossify.calendar.helpers.LAST_EVENT_REMINDER_MINUTES
import org.fossify.calendar.helpers.LAST_EVENT_REMINDER_MINUTES_2
import org.fossify.calendar.helpers.LAST_EVENT_REMINDER_MINUTES_3
import org.fossify.calendar.helpers.LAST_VIEW
import org.fossify.calendar.helpers.LIST_WIDGET_VIEW_TO_OPEN
import org.fossify.calendar.helpers.LOOP_REMINDERS
import org.fossify.calendar.helpers.MONTHLY_DAILY_VIEW
import org.fossify.calendar.helpers.MONTHLY_VIEW
import org.fossify.calendar.helpers.PULL_TO_REFRESH
import org.fossify.calendar.helpers.REMINDER_AUDIO_STREAM
import org.fossify.calendar.helpers.REMINDER_OFF
import org.fossify.calendar.helpers.REPLACE_DESCRIPTION
import org.fossify.calendar.helpers.SHOW_GRID
import org.fossify.calendar.helpers.SHOW_MIDNIGHT_SPANNING_EVENTS_AT_TOP
import org.fossify.calendar.helpers.START_WEEKLY_AT
import org.fossify.calendar.helpers.START_WEEK_WITH_CURRENT_DAY
import org.fossify.calendar.helpers.USE_PREVIOUS_EVENT_REMINDERS
import org.fossify.calendar.helpers.VIBRATE
import org.fossify.calendar.helpers.WEEKLY_VIEW
import org.fossify.calendar.helpers.WEEK_NUMBERS
import org.fossify.calendar.helpers.YEARLY_VIEW
import org.fossify.calendar.models.CalendarEntity
import org.fossify.commons.dialogs.ColorPickerDialog
import org.fossify.commons.dialogs.ConfirmationDialog
import org.fossify.commons.dialogs.CustomIntervalPickerDialog
import org.fossify.commons.dialogs.FilePickerDialog
import org.fossify.commons.dialogs.PermissionRequiredDialog
import org.fossify.commons.extensions.checkAppIconColor
import org.fossify.commons.extensions.formatMinutesToTimeString
import org.fossify.commons.extensions.getAppIconColors
import org.fossify.commons.extensions.getDayOfWeekString
import org.fossify.commons.extensions.getFileOutputStream
import org.fossify.commons.extensions.getFontSizeText
import org.fossify.commons.extensions.getFormattedMinutes
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.hideKeyboard
import org.fossify.commons.extensions.openNotificationSettings
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.showPickSecondsDialogHelper
import org.fossify.commons.extensions.toBoolean
import org.fossify.commons.extensions.toFileDirItem
import org.fossify.commons.extensions.toInt
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ACCENT_COLOR
import org.fossify.commons.helpers.APP_ICON_COLOR
import org.fossify.commons.helpers.BACKGROUND_COLOR
import org.fossify.commons.helpers.FIRST_DAY_OF_WEEK
import org.fossify.commons.helpers.FONT_SIZE
import org.fossify.commons.helpers.FONT_SIZE_EXTRA_LARGE
import org.fossify.commons.helpers.FONT_SIZE_LARGE
import org.fossify.commons.helpers.FONT_SIZE_MEDIUM
import org.fossify.commons.helpers.FONT_SIZE_SMALL
import org.fossify.commons.helpers.IS_CUSTOMIZING_COLORS
import org.fossify.commons.helpers.IS_GLOBAL_THEME_ENABLED
import org.fossify.commons.helpers.PERMISSION_READ_CALENDAR
import org.fossify.commons.helpers.PERMISSION_READ_STORAGE
import org.fossify.commons.helpers.PERMISSION_WRITE_CALENDAR
import org.fossify.commons.helpers.PERMISSION_WRITE_STORAGE
import org.fossify.commons.helpers.PRIMARY_COLOR
import org.fossify.commons.helpers.SNOOZE_TIME
import org.fossify.commons.helpers.SUNDAY_FIRST
import org.fossify.commons.helpers.TEXT_COLOR
import org.fossify.commons.helpers.USE_24_HOUR_FORMAT
import org.fossify.commons.helpers.USE_ENGLISH
import org.fossify.commons.helpers.USE_SAME_SNOOZE
import org.fossify.commons.helpers.WAS_USE_ENGLISH_TOGGLED
import org.fossify.commons.helpers.WIDGET_BG_COLOR
import org.fossify.commons.helpers.WIDGET_TEXT_COLOR
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isOreoPlus
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.helpers.isRPlus
import org.fossify.commons.helpers.isTiramisuPlus
import org.joda.time.DateTime
import org.joda.time.DateTimeConstants
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.system.exitProcess
import org.fossify.commons.R as CommonsR

private enum class SettingsChoiceMenu {
    Theme,
    Palette,
    FontSize,
    FirstDayOfWeek,
    WeeklyStart,
    AudioStream,
    DefaultStartTime,
    WidgetView,
}

private val CalendarThemeMode.labelRes: Int
    get() = when (this) {
        CalendarThemeMode.System -> R.string.appearance_follow_system
        CalendarThemeMode.Dark -> CommonsR.string.dark_theme
        CalendarThemeMode.Light -> CommonsR.string.light_theme
    }

private val CalendarPalette.labelRes: Int
    get() = when (this) {
        CalendarPalette.System -> R.string.appearance_follow_system
        CalendarPalette.Indigo -> R.string.appearance_palette_indigo
        CalendarPalette.Teal -> R.string.appearance_palette_teal
        CalendarPalette.Violet -> R.string.appearance_palette_violet
        CalendarPalette.Plum -> R.string.appearance_palette_plum
    }

class SettingsActivity : SimpleActivity() {
    companion object {
        private const val PICK_SETTINGS_IMPORT_SOURCE_INTENT = 2
        private const val PICK_EVENTS_IMPORT_SOURCE_INTENT = 3
        private const val PICK_EVENTS_EXPORT_FILE_INTENT = 4
    }

    private var mStoredPrimaryColor = 0
    private var calendarsToExport = listOf<Long>()

    private var settingsRevision by mutableIntStateOf(0)
    private var themeRevision by mutableIntStateOf(0)
    private var hasMultipleCalendars by mutableStateOf(false)
    private var defaultCalendarName by mutableStateOf("")
    private var showDefaultStartTimePicker by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        mStoredPrimaryColor = getProperPrimaryColor()
        defaultCalendarName = getString(R.string.last_used_one)

        setContent {
            CalendarExpressiveTheme(themeRevision = themeRevision) {
                val rev = settingsRevision
                SettingsScreenContent(revision = rev)

                if (showDefaultStartTimePicker) {
                    val now = DateTime.now()
                    ExpressiveTimePickerDialog(
                        initialHour = now.hourOfDay,
                        initialMinute = now.minuteOfHour,
                        is24Hour = config.use24HourFormat,
                        onDismiss = { showDefaultStartTimePicker = false },
                        onTimeSelected = { hour, minute ->
                            config.defaultStartTime = hour * 60 + minute
                            bump()
                        },
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        themeRevision++
        checkPrimaryColor()
        refreshCalendarsInfo()
        bump()
    }

    override fun onPause() {
        super.onPause()
        mStoredPrimaryColor = getProperPrimaryColor()
    }

    override fun onStop() {
        super.onStop()
        val reminders = sortedSetOf(
            config.defaultReminder1,
            config.defaultReminder2,
            config.defaultReminder3,
        ).filter { it != REMINDER_OFF }
        config.defaultReminder1 = reminders.getOrElse(0) { REMINDER_OFF }
        config.defaultReminder2 = reminders.getOrElse(1) { REMINDER_OFF }
        config.defaultReminder3 = reminders.getOrElse(2) { REMINDER_OFF }
    }

    @Deprecated("Legacy SAF activity results")
    override fun onActivityResult(requestCode: Int, resultCode: Int, resultData: Intent?) {
        super.onActivityResult(requestCode, resultCode, resultData)
        val uri = resultData?.data
        if (resultCode != RESULT_OK || uri == null) return
        when (requestCode) {
            PICK_SETTINGS_IMPORT_SOURCE_INTENT -> parseFile(contentResolver.openInputStream(uri))
            PICK_EVENTS_IMPORT_SOURCE_INTENT -> tryImportEventsFromFile(uri)
            PICK_EVENTS_EXPORT_FILE_INTENT -> exportEventsTo(calendarsToExport, contentResolver.openOutputStream(uri))
        }
    }

    private fun bump() {
        settingsRevision++
    }

    private fun refreshCalendarsInfo() {
        eventsHelper.getCalendars(this, false) { list ->
            hasMultipleCalendars = list.size >= 2
        }
        updateDefaultCalendarText()
    }

    private fun checkPrimaryColor() {
        if (getProperPrimaryColor() != mStoredPrimaryColor) {
            ensureBackgroundThread {
                val calendars = eventsHelper.getCalendarsSync()
                val localOnly = calendars.filter { it.caldavCalendarId == 0 }
                if (localOnly.size == 1) {
                    val cal = localOnly.first()
                    cal.color = getProperPrimaryColor()
                    eventsHelper.insertOrUpdateCalendarSync(cal)
                }
            }
        }
    }

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    @Composable
    private fun SettingsScreenContent(revision: Int) {
        // Read revision to ensure recomposition after imperative config updates
        @Suppress("UNUSED_VARIABLE")
        val rev = revision
        var choiceMenu by rememberSaveable { mutableStateOf<SettingsChoiceMenu?>(null) }
        val scrollState = rememberScrollState()
        val appearance = LocalCalendarAppearance.current
        val colors = MaterialTheme.colorScheme
        val currentPlatformLocale = LocalLocale.current.platformLocale

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.surface,
            contentWindowInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
            topBar = { CalendarTopBar(CommonsR.string.settings, ::finish) },
        ) { contentPadding ->
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
                    .consumeWindowInsets(contentPadding),
                contentAlignment = Alignment.TopCenter,
            ) {
                val gutter = if (maxWidth < 360.dp) 16.dp else 24.dp
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxSize()
                        .verticalScroll(scrollState)
                        .padding(horizontal = gutter, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    AppearancePanel(
                        appearance = appearance,
                        onChooseTheme = { choiceMenu = SettingsChoiceMenu.Theme },
                        onChoosePalette = { choiceMenu = SettingsChoiceMenu.Palette },
                    )

                    // General Settings
                    val generalRows = buildList<@Composable () -> Unit> {
                        if (isTiramisuPlus()) {
                            add {
                                SettingsAction(
                                    label = CommonsR.string.language,
                                    summary = currentPlatformLocale.displayLanguage,
                                    onClick = { launchChangeAppLanguageIntent() },
                                )
                            }
                        } else if (config.wasUseEnglishToggled || currentPlatformLocale.language != "en") {
                            add {
                                SettingsToggle(
                                    label = CommonsR.string.use_english_language,
                                    checked = config.useEnglish,
                                    onCheckedChange = {
                                        config.useEnglish = it
                                        exitProcess(0)
                                    },
                                )
                            }
                        }
                        add {
                            SettingsAction(
                                label = CommonsR.string.font_size,
                                summary = getFontSizeText(),
                                onClick = { choiceMenu = SettingsChoiceMenu.FontSize },
                            )
                        }
                        add {
                            SettingsAction(
                                label = R.string.manage_event_types,
                                onClick = {
                                    startActivity(Intent(this@SettingsActivity, ManageCalendarsActivity::class.java))
                                },
                            )
                        }
                        if (hasMultipleCalendars) {
                            add {
                                SettingsAction(
                                    label = R.string.manage_quick_filter_event_types,
                                    onClick = {
                                        SelectCalendarsDialog(this@SettingsActivity, config.quickFilterCalendars) {
                                            config.quickFilterCalendars = it
                                            bump()
                                        }
                                    },
                                )
                            }
                        }
                        add {
                            SettingsToggle(
                                label = CommonsR.string.use_24_hour_time_format,
                                checked = config.use24HourFormat,
                                onCheckedChange = {
                                    config.use24HourFormat = it
                                    bump()
                                },
                            )
                        }
                        add {
                            SettingsAction(
                                label = CommonsR.string.start_week_on,
                                summary = getDayOfWeekString(config.firstDayOfWeek),
                                onClick = { choiceMenu = SettingsChoiceMenu.FirstDayOfWeek },
                            )
                        }
                        add {
                            SettingsToggle(
                                label = R.string.highlight_weekends,
                                checked = config.highlightWeekends,
                                onCheckedChange = {
                                    config.highlightWeekends = it
                                    bump()
                                },
                            )
                        }
                        if (config.highlightWeekends) {
                            add {
                                SettingsAction(
                                    label = R.string.highlight_weekends_color,
                                    trailingContent = {
                                        CalendarColorDot(color = Color(config.highlightWeekendsColor), size = 20.dp)
                                    },
                                    onClick = {
                                        ColorPickerDialog(this@SettingsActivity, config.highlightWeekendsColor) { ok, color ->
                                            if (ok) {
                                                config.highlightWeekendsColor = color
                                                bump()
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        add {
                            SettingsToggle(
                                label = R.string.allow_creating_tasks,
                                checked = config.allowCreatingTasks,
                                onCheckedChange = {
                                    config.allowCreatingTasks = it
                                    bump()
                                },
                            )
                        }
                        add {
                            SettingsToggle(
                                label = R.string.allow_changing_time_zones,
                                checked = config.allowChangingTimeZones,
                                onCheckedChange = {
                                    config.allowChangingTimeZones = it
                                    bump()
                                },
                            )
                        }
                        add {
                            SettingsAction(
                                label = R.string.delete_all_events_and_tasks,
                                titleColor = colors.error,
                                onClick = {
                                    ConfirmationDialog(
                                        activity = this@SettingsActivity,
                                        messageId = R.string.delete_all_events_confirmation,
                                    ) {
                                        eventsHelper.deleteAllEvents()
                                    }
                                },
                            )
                        }
                    }
                    SettingsConnectedSection(
                        title = CommonsR.string.general_settings,
                        headingColor = colors.onSurfaceVariant,
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                        rows = generalRows,
                    )

                    // Weekly & Monthly Views
                    SettingsConnectedSection(
                        title = R.string.weekly_view,
                        headingColor = colors.onSurfaceVariant,
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                        rows = listOf(
                            {
                                SettingsAction(
                                    label = R.string.start_day_at,
                                    summary = getHoursString(config.startWeeklyAt),
                                    onClick = { choiceMenu = SettingsChoiceMenu.WeeklyStart },
                                )
                            },
                            {
                                SettingsToggle(
                                    label = R.string.midnight_spanning,
                                    checked = config.showMidnightSpanningEventsAtTop,
                                    onCheckedChange = {
                                        config.showMidnightSpanningEventsAtTop = it
                                        bump()
                                    },
                                )
                            },
                            {
                                SettingsToggle(
                                    label = R.string.allow_customizing_day_count,
                                    checked = config.allowCustomizeDayCount,
                                    onCheckedChange = {
                                        config.allowCustomizeDayCount = it
                                        bump()
                                    },
                                )
                            },
                            {
                                SettingsToggle(
                                    label = R.string.start_week_with_current_day,
                                    checked = config.startWeekWithCurrentDay,
                                    onCheckedChange = {
                                        config.startWeekWithCurrentDay = it
                                        bump()
                                    },
                                )
                            },
                            {
                                SettingsToggle(
                                    label = R.string.week_numbers,
                                    checked = config.showWeekNumbers,
                                    onCheckedChange = {
                                        config.showWeekNumbers = it
                                        bump()
                                    },
                                )
                            },
                            {
                                SettingsToggle(
                                    label = R.string.show_a_grid,
                                    checked = config.showGrid,
                                    onCheckedChange = {
                                        config.showGrid = it
                                        updateWidgets()
                                        bump()
                                    },
                                )
                            },
                        ),
                    )

                    // Event Lists & Tasks
                    val listRows = buildList<@Composable () -> Unit> {
                        add {
                            SettingsToggle(
                                label = R.string.display_description_or_location,
                                checked = config.displayDescription,
                                onCheckedChange = {
                                    config.displayDescription = it
                                    bump()
                                },
                            )
                        }
                        if (config.displayDescription) {
                            add {
                                SettingsToggle(
                                    label = R.string.replace_description_with_location,
                                    checked = config.replaceDescription,
                                    onCheckedChange = {
                                        config.replaceDescription = it
                                        bump()
                                    },
                                )
                            }
                        }
                        add {
                            SettingsAction(
                                label = R.string.display_past_events,
                                summary = if (config.displayPastEvents == 0) {
                                    stringResource(CommonsR.string.never)
                                } else {
                                    getFormattedMinutes(config.displayPastEvents, false)
                                },
                                onClick = {
                                    CustomIntervalPickerDialog(this@SettingsActivity, config.displayPastEvents * 60) {
                                        config.displayPastEvents = it / 60
                                        bump()
                                    }
                                },
                            )
                        }
                        add {
                            SettingsToggle(
                                label = R.string.dim_past_events,
                                checked = config.dimPastEvents,
                                onCheckedChange = {
                                    config.dimPastEvents = it
                                    bump()
                                },
                            )
                        }
                        add {
                            SettingsToggle(
                                label = R.string.dim_completed_tasks,
                                checked = config.dimCompletedTasks,
                                onCheckedChange = {
                                    config.dimCompletedTasks = it
                                    bump()
                                },
                            )
                        }
                    }
                    SettingsConnectedSection(
                        title = R.string.event_lists,
                        headingColor = colors.onSurfaceVariant,
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                        rows = listRows,
                    )

                    // Reminders (Secondary expressive accent section, matching Clock's Alarm section)
                    val reminderSummaryColor = colors.onSecondaryContainer.copy(alpha = 0.82f)
                    val reminderRows = buildList<@Composable () -> Unit> {
                        if (isOreoPlus()) {
                            add {
                                SettingsAction(
                                    label = CommonsR.string.customize_notifications,
                                    summaryColor = reminderSummaryColor,
                                    onClick = { launchCustomizeNotificationsIntent() },
                                )
                            }
                        }
                        add {
                            SettingsToggle(
                                label = R.string.vibrate,
                                checked = config.vibrateOnReminder,
                                onCheckedChange = {
                                    config.vibrateOnReminder = it
                                    bump()
                                },
                            )
                        }
                        add {
                            SettingsAction(
                                label = R.string.reminder_stream,
                                summary = getAudioStreamText(),
                                summaryColor = reminderSummaryColor,
                                onClick = { choiceMenu = SettingsChoiceMenu.AudioStream },
                            )
                        }
                        add {
                            SettingsToggle(
                                label = R.string.loop_reminders,
                                checked = config.loopReminders,
                                onCheckedChange = {
                                    config.loopReminders = it
                                    bump()
                                },
                            )
                        }
                        add {
                            SettingsToggle(
                                label = CommonsR.string.use_same_snooze,
                                checked = config.useSameSnooze,
                                onCheckedChange = {
                                    config.useSameSnooze = it
                                    bump()
                                },
                            )
                        }
                        if (config.useSameSnooze) {
                            add {
                                SettingsAction(
                                    label = CommonsR.string.snooze_time,
                                    summary = formatMinutesToTimeString(config.snoozeTime),
                                    summaryColor = reminderSummaryColor,
                                    onClick = {
                                        showPickSecondsDialogHelper(config.snoozeTime, true) {
                                            config.snoozeTime = it / 60
                                            bump()
                                        }
                                    },
                                )
                            }
                        }
                    }
                    SettingsConnectedSection(
                        title = R.string.reminders,
                        headingColor = colors.secondary,
                        containerColor = colors.secondaryContainer,
                        contentColor = colors.onSecondaryContainer,
                        emphasizedHeading = true,
                        rows = reminderRows,
                    )

                    // New Events Defaults (Tertiary expressive accent section, matching Clock's Timer section)
                    val newEventSummaryColor = colors.onTertiaryContainer.copy(alpha = 0.82f)
                    val newEventRows = buildList<@Composable () -> Unit> {
                        add {
                            SettingsAction(
                                label = R.string.default_start_time,
                                summary = getDefaultStartTimeText(),
                                summaryColor = newEventSummaryColor,
                                onClick = { choiceMenu = SettingsChoiceMenu.DefaultStartTime },
                            )
                        }
                        add {
                            SettingsAction(
                                label = R.string.default_duration,
                                summary = if (config.defaultDuration == 0) {
                                    "0 ${stringResource(CommonsR.string.minutes_raw)}"
                                } else {
                                    getFormattedMinutes(config.defaultDuration, false)
                                },
                                summaryColor = newEventSummaryColor,
                                onClick = {
                                    CustomIntervalPickerDialog(this@SettingsActivity, config.defaultDuration * 60) {
                                        config.defaultDuration = it / 60
                                        bump()
                                    }
                                },
                            )
                        }
                        add {
                            SettingsAction(
                                label = R.string.default_event_type,
                                summary = defaultCalendarName,
                                summaryColor = newEventSummaryColor,
                                onClick = {
                                    SelectCalendarDialog(
                                        activity = this@SettingsActivity,
                                        currCalendar = config.defaultCalendarId,
                                        showCalDAVCalendars = true,
                                        showNewCalendarOption = false,
                                        addLastUsedOneAsFirstOption = true,
                                        showOnlyWritable = true,
                                        showManageCalendars = false,
                                    ) {
                                        config.defaultCalendarId = it.id!!
                                        updateDefaultCalendarText()
                                        bump()
                                    }
                                },
                            )
                        }
                        add {
                            SettingsToggle(
                                label = R.string.use_last_event_reminders,
                                checked = config.usePreviousEventReminders,
                                onCheckedChange = {
                                    config.usePreviousEventReminders = it
                                    bump()
                                },
                            )
                        }
                        if (!config.usePreviousEventReminders) {
                            add {
                                SettingsAction(
                                    label = R.string.default_reminder_1,
                                    summary = getFormattedMinutes(config.defaultReminder1),
                                    summaryColor = newEventSummaryColor,
                                    onClick = {
                                        showPickSecondsDialogHelper(config.defaultReminder1) {
                                            config.defaultReminder1 = if (it == -1 || it == 0) it else it / 60
                                            bump()
                                        }
                                    },
                                )
                            }
                            add {
                                SettingsAction(
                                    label = R.string.default_reminder_2,
                                    summary = getFormattedMinutes(config.defaultReminder2),
                                    summaryColor = newEventSummaryColor,
                                    onClick = {
                                        showPickSecondsDialogHelper(config.defaultReminder2) {
                                            config.defaultReminder2 = if (it == -1 || it == 0) it else it / 60
                                            bump()
                                        }
                                    },
                                )
                            }
                            add {
                                SettingsAction(
                                    label = R.string.default_reminder_3,
                                    summary = getFormattedMinutes(config.defaultReminder3),
                                    summaryColor = newEventSummaryColor,
                                    onClick = {
                                        showPickSecondsDialogHelper(config.defaultReminder3) {
                                            config.defaultReminder3 = if (it == -1 || it == 0) it else it / 60
                                            bump()
                                        }
                                    },
                                )
                            }
                        }
                    }
                    SettingsConnectedSection(
                        title = R.string.new_events,
                        headingColor = colors.tertiary,
                        containerColor = colors.tertiaryContainer,
                        contentColor = colors.onTertiaryContainer,
                        emphasizedHeading = true,
                        rows = newEventRows,
                    )

                    // CalDAV Sync
                    val caldavRows = buildList<@Composable () -> Unit> {
                        add {
                            SettingsToggle(
                                label = R.string.caldav_sync,
                                checked = config.caldavSync,
                                onCheckedChange = { enable ->
                                    if (!enable) {
                                        toggleCaldavSync(false)
                                    } else {
                                        handlePermission(PERMISSION_WRITE_CALENDAR) { w ->
                                            if (w) {
                                                handlePermission(PERMISSION_READ_CALENDAR) { r ->
                                                    if (r) {
                                                        handleNotificationPermission { n ->
                                                            if (n) toggleCaldavSync(true)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                            )
                        }
                        if (config.caldavSync) {
                            add {
                                SettingsAction(
                                    label = R.string.manage_synced_calendars,
                                    onClick = ::showCalendarPicker,
                                )
                            }
                            add {
                                SettingsToggle(
                                    label = CommonsR.string.enable_pull_to_refresh,
                                    checked = config.pullToRefresh,
                                    onCheckedChange = {
                                        config.pullToRefresh = it
                                        bump()
                                    },
                                )
                            }
                        }
                    }
                    SettingsConnectedSection(
                        title = R.string.caldav,
                        headingColor = colors.onSurfaceVariant,
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                        rows = caldavRows,
                    )

                    // Widgets
                    SettingsConnectedSection(
                        title = CommonsR.string.widgets,
                        headingColor = colors.onSurfaceVariant,
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                        rows = listOf(
                            {
                                SettingsAction(
                                    label = CommonsR.string.customize_widget_colors,
                                    onClick = {
                                        Intent(this@SettingsActivity, WidgetListConfigureActivity::class.java).apply {
                                            putExtra(IS_CUSTOMIZING_COLORS, true)
                                            startActivity(this)
                                        }
                                    },
                                )
                            },
                            {
                                SettingsAction(
                                    label = R.string.view_to_open_from_widget,
                                    summary = getDefaultViewText(),
                                    onClick = { choiceMenu = SettingsChoiceMenu.WidgetView },
                                )
                            },
                        ),
                    )

                    // Automatic Backups (Android 11+)
                    if (isRPlus()) {
                        val backupRows = buildList<@Composable () -> Unit> {
                            add {
                                SettingsToggle(
                                    label = CommonsR.string.enable_automatic_backups,
                                    checked = config.autoBackup,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            maybeRequestExactAlarmPermission {
                                                ManageAutomaticBackupsDialog(
                                                    activity = this@SettingsActivity,
                                                    onSuccess = {
                                                        config.autoBackup = true
                                                        scheduleNextAutomaticBackup()
                                                        bump()
                                                    },
                                                )
                                            }
                                        } else {
                                            cancelScheduledAutomaticBackup()
                                            config.autoBackup = false
                                            bump()
                                        }
                                    },
                                )
                            }
                            if (config.autoBackup) {
                                add {
                                    SettingsAction(
                                        label = CommonsR.string.manage_automatic_backups,
                                        onClick = {
                                            maybeRequestExactAlarmPermission {
                                                ManageAutomaticBackupsDialog(
                                                    activity = this@SettingsActivity,
                                                    onSuccess = { scheduleNextAutomaticBackup() },
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                        SettingsConnectedSection(
                            title = CommonsR.string.backups,
                            headingColor = colors.onSurfaceVariant,
                            containerColor = colors.surfaceContainerLow,
                            contentColor = colors.onSurface,
                            rows = backupRows,
                        )
                    }

                    // Migrating (Import / Export)
                    SettingsConnectedSection(
                        title = CommonsR.string.migrating,
                        headingColor = colors.onSurfaceVariant,
                        containerColor = colors.surfaceContainerLow,
                        contentColor = colors.onSurface,
                        rows = listOf(
                            { SettingsAction(R.string.export_events_to_ics, onClick = ::tryExportEvents) },
                            { SettingsAction(R.string.import_events_from_ics, onClick = ::tryImportEvents) },
                            { SettingsAction(CommonsR.string.export_settings, onClick = ::doExportSettings) },
                            { SettingsAction(CommonsR.string.import_settings, onClick = ::doImportSettings) },
                        ),
                    )
                }
            }
        }

        // Expressive choice dialogs
        when (choiceMenu) {
            SettingsChoiceMenu.Theme -> ExpressiveSingleChoiceDialog(
                title = stringResource(R.string.appearance_theme),
                options = CalendarThemeMode.entries.map { it to stringResource(it.labelRes) },
                selected = appearance.mode,
                onDismiss = { choiceMenu = null },
                onSelect = { mode ->
                    config.appearance = config.appearance.copy(mode = mode)
                    themeRevision++
                },
            )

            SettingsChoiceMenu.Palette -> ExpressiveSingleChoiceDialog(
                title = stringResource(R.string.appearance_color_palette),
                options = CalendarPalette.entries.map { it to stringResource(it.labelRes) },
                selected = appearance.palette,
                onDismiss = { choiceMenu = null },
                onSelect = { palette ->
                    config.appearance = config.appearance.copy(palette = palette)
                    themeRevision++
                },
                trailingContent = { PaletteSwatches(it) },
            )

            SettingsChoiceMenu.FontSize -> ExpressiveSingleChoiceDialog(
                title = stringResource(CommonsR.string.font_size),
                options = listOf(
                    FONT_SIZE_SMALL to stringResource(CommonsR.string.small),
                    FONT_SIZE_MEDIUM to stringResource(CommonsR.string.medium),
                    FONT_SIZE_LARGE to stringResource(CommonsR.string.large),
                    FONT_SIZE_EXTRA_LARGE to stringResource(CommonsR.string.extra_large),
                ),
                selected = config.fontSize,
                onDismiss = { choiceMenu = null },
                onSelect = {
                    config.fontSize = it
                    updateWidgets()
                    bump()
                },
            )

            SettingsChoiceMenu.FirstDayOfWeek -> ExpressiveSingleChoiceDialog(
                title = stringResource(CommonsR.string.start_week_on),
                options = listOf(
                    DateTimeConstants.SUNDAY to stringResource(CommonsR.string.sunday),
                    DateTimeConstants.MONDAY to stringResource(CommonsR.string.monday),
                    DateTimeConstants.TUESDAY to stringResource(CommonsR.string.tuesday),
                    DateTimeConstants.WEDNESDAY to stringResource(CommonsR.string.wednesday),
                    DateTimeConstants.THURSDAY to stringResource(CommonsR.string.thursday),
                    DateTimeConstants.FRIDAY to stringResource(CommonsR.string.friday),
                    DateTimeConstants.SATURDAY to stringResource(CommonsR.string.saturday),
                ),
                selected = config.firstDayOfWeek,
                onDismiss = { choiceMenu = null },
                onSelect = {
                    config.firstDayOfWeek = it
                    bump()
                },
            )

            SettingsChoiceMenu.WeeklyStart -> ExpressiveSingleChoiceDialog(
                title = stringResource(R.string.start_day_at),
                options = (0..16).map { it to getHoursString(it) },
                selected = config.startWeeklyAt,
                onDismiss = { choiceMenu = null },
                onSelect = {
                    config.startWeeklyAt = it
                    bump()
                },
            )

            SettingsChoiceMenu.AudioStream -> ExpressiveSingleChoiceDialog(
                title = stringResource(R.string.reminder_stream),
                options = listOf(
                    AudioManager.STREAM_ALARM to stringResource(R.string.alarm_stream),
                    AudioManager.STREAM_SYSTEM to stringResource(R.string.system_stream),
                    AudioManager.STREAM_NOTIFICATION to stringResource(R.string.notification_stream),
                    AudioManager.STREAM_RING to stringResource(R.string.ring_stream),
                ),
                selected = config.reminderAudioStream,
                onDismiss = { choiceMenu = null },
                onSelect = {
                    config.reminderAudioStream = it
                    bump()
                },
            )

            SettingsChoiceMenu.DefaultStartTime -> {
                val current = when (config.defaultStartTime) {
                    DEFAULT_START_TIME_NEXT_FULL_HOUR -> DEFAULT_START_TIME_NEXT_FULL_HOUR
                    DEFAULT_START_TIME_CURRENT_TIME -> DEFAULT_START_TIME_CURRENT_TIME
                    else -> 0
                }
                ExpressiveSingleChoiceDialog(
                    title = stringResource(R.string.default_start_time),
                    options = listOf(
                        DEFAULT_START_TIME_CURRENT_TIME to stringResource(R.string.current_time),
                        DEFAULT_START_TIME_NEXT_FULL_HOUR to stringResource(R.string.next_full_hour),
                        0 to stringResource(R.string.other_time),
                    ),
                    selected = current,
                    onDismiss = { choiceMenu = null },
                    onSelect = { picked ->
                        if (picked == DEFAULT_START_TIME_NEXT_FULL_HOUR || picked == DEFAULT_START_TIME_CURRENT_TIME) {
                            config.defaultStartTime = picked
                            bump()
                        } else {
                            showDefaultStartTimePicker = true
                        }
                    },
                )
            }

            SettingsChoiceMenu.WidgetView -> ExpressiveSingleChoiceDialog(
                title = stringResource(R.string.view_to_open_from_widget),
                options = listOf(
                    DAILY_VIEW to stringResource(R.string.daily_view),
                    WEEKLY_VIEW to stringResource(R.string.weekly_view),
                    MONTHLY_VIEW to stringResource(R.string.monthly_view),
                    MONTHLY_DAILY_VIEW to stringResource(R.string.monthly_daily_view),
                    YEARLY_VIEW to stringResource(R.string.yearly_view),
                    EVENTS_LIST_VIEW to stringResource(R.string.simple_event_list),
                    LAST_VIEW to stringResource(R.string.last_view),
                ),
                selected = config.listWidgetViewToOpen,
                onDismiss = { choiceMenu = null },
                onSelect = {
                    config.listWidgetViewToOpen = it
                    updateWidgets()
                    bump()
                },
            )

            null -> Unit
        }
    }

    private fun toggleCaldavSync(enable: Boolean) {
        if (enable) {
            showCalendarPicker()
        } else {
            config.caldavSync = false
            bump()
            ensureBackgroundThread {
                config.getSyncedCalendarIdsAsList().forEach {
                    calDAVHelper.deleteCalDAVCalendarEvents(it.toLong())
                }
                calendarsDB.deleteCalendarsWithCalendarIds(config.getSyncedCalendarIdsAsList())
                updateDefaultCalendarText()
            }
        }
    }

    private fun showCalendarPicker() {
        val oldIds = config.getSyncedCalendarIdsAsList()
        ManageSyncedCalendarsDialog(this) {
            val newIds = config.getSyncedCalendarIdsAsList()
            if (newIds.isEmpty() && !config.caldavSync) return@ManageSyncedCalendarsDialog
            config.caldavSync = newIds.isNotEmpty()
            bump()
            if (config.caldavSync) toast(R.string.syncing)

            ensureBackgroundThread {
                if (newIds.isNotEmpty()) {
                    val existingNames = eventsHelper.getCalendarsSync()
                        .map { it.getDisplayTitle().lowercase(Locale.getDefault()) }
                        .toMutableList()
                    getSyncedCalDAVCalendars().forEach {
                        val title = it.getFullTitle()
                        if (!existingNames.contains(title.lowercase(Locale.getDefault()))) {
                            val cal = CalendarEntity(
                                id = null,
                                title = it.displayName,
                                color = it.color,
                                caldavCalendarId = it.id,
                                caldavDisplayName = it.displayName,
                                caldavEmail = it.accountName,
                            )
                            existingNames.add(title.lowercase(Locale.getDefault()))
                            eventsHelper.insertOrUpdateCalendar(this, cal)
                        }
                    }
                    syncCalDAVCalendars {
                        calDAVHelper.refreshCalendars(showToasts = true, scheduleNextSync = true) {
                            if (config.caldavSync) toast(R.string.synchronization_completed)
                        }
                    }
                }
                val removed = oldIds.filter { !newIds.contains(it) }
                removed.forEach {
                    calDAVHelper.deleteCalDAVCalendarEvents(it.toLong())
                    eventsHelper.getCalendarWithCalDAVCalendarId(it)?.let { cal ->
                        eventsHelper.deleteCalendars(arrayListOf(cal), true)
                    }
                }
                calendarsDB.deleteCalendarsWithCalendarIds(removed)
                updateDefaultCalendarText()
            }
        }
    }

    private fun updateDefaultCalendarText() {
        if (config.defaultCalendarId == -1L) {
            runOnUiThread { defaultCalendarName = getString(R.string.last_used_one) }
        } else {
            ensureBackgroundThread {
                val cal = calendarsDB.getCalendarWithId(config.defaultCalendarId)
                if (cal != null) {
                    config.lastUsedCaldavCalendarId = cal.caldavCalendarId
                    runOnUiThread { defaultCalendarName = cal.title }
                } else {
                    config.defaultCalendarId = -1L
                    updateDefaultCalendarText()
                }
            }
        }
    }

    private fun getHoursString(hours: Int): String {
        return if (config.use24HourFormat) {
            String.format(Locale.getDefault(), "%02d:00", hours)
        } else {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hours)
                set(Calendar.MINUTE, 0)
            }
            SimpleDateFormat("hh.mm aa", Locale.getDefault()).format(cal.time)
        }
    }

    private fun getAudioStreamText() = getString(
        when (config.reminderAudioStream) {
            AudioManager.STREAM_ALARM -> R.string.alarm_stream
            AudioManager.STREAM_SYSTEM -> R.string.system_stream
            AudioManager.STREAM_NOTIFICATION -> R.string.notification_stream
            else -> R.string.ring_stream
        },
    )

    private fun getDefaultStartTimeText(): String = when (config.defaultStartTime) {
        DEFAULT_START_TIME_CURRENT_TIME -> getString(R.string.current_time)
        DEFAULT_START_TIME_NEXT_FULL_HOUR -> getString(R.string.next_full_hour)
        else -> {
            val dt = DateTime.now()
                .withHourOfDay(config.defaultStartTime / 60)
                .withMinuteOfHour(config.defaultStartTime % 60)
            Formatter.getTime(this, dt)
        }
    }

    private fun getDefaultViewText() = getString(
        when (config.listWidgetViewToOpen) {
            DAILY_VIEW -> R.string.daily_view
            WEEKLY_VIEW -> R.string.weekly_view
            MONTHLY_VIEW -> R.string.monthly_view
            MONTHLY_DAILY_VIEW -> R.string.monthly_daily_view
            YEARLY_VIEW -> R.string.yearly_view
            EVENTS_LIST_VIEW -> R.string.simple_event_list
            else -> R.string.last_view
        },
    )

    private fun doExportSettings() {
        val configItems = LinkedHashMap<String, Any>().apply {
            put(IS_GLOBAL_THEME_ENABLED, config.isGlobalThemeEnabled)
            put(TEXT_COLOR, config.textColor)
            put(BACKGROUND_COLOR, config.backgroundColor)
            put(PRIMARY_COLOR, config.primaryColor)
            put(ACCENT_COLOR, config.accentColor)
            put(APP_ICON_COLOR, config.appIconColor)
            put(USE_ENGLISH, config.useEnglish)
            put(WAS_USE_ENGLISH_TOGGLED, config.wasUseEnglishToggled)
            put(WIDGET_BG_COLOR, config.widgetBgColor)
            put(WIDGET_TEXT_COLOR, config.widgetTextColor)
            put(WEEK_NUMBERS, config.showWeekNumbers)
            put(START_WEEKLY_AT, config.startWeeklyAt)
            put(SHOW_MIDNIGHT_SPANNING_EVENTS_AT_TOP, config.showMidnightSpanningEventsAtTop)
            put(ALLOW_CUSTOMIZE_DAY_COUNT, config.allowCustomizeDayCount)
            put(START_WEEK_WITH_CURRENT_DAY, config.startWeekWithCurrentDay)
            put(VIBRATE, config.vibrateOnReminder)
            put(LAST_EVENT_REMINDER_MINUTES, config.lastEventReminderMinutes1)
            put(LAST_EVENT_REMINDER_MINUTES_2, config.lastEventReminderMinutes2)
            put(LAST_EVENT_REMINDER_MINUTES_3, config.lastEventReminderMinutes3)
            put(DISPLAY_PAST_EVENTS, config.displayPastEvents)
            put(FONT_SIZE, config.fontSize)
            put(LIST_WIDGET_VIEW_TO_OPEN, config.listWidgetViewToOpen)
            put(REMINDER_AUDIO_STREAM, config.reminderAudioStream)
            put(DISPLAY_DESCRIPTION, config.displayDescription)
            put(REPLACE_DESCRIPTION, config.replaceDescription)
            put(SHOW_GRID, config.showGrid)
            put(LOOP_REMINDERS, config.loopReminders)
            put(DIM_PAST_EVENTS, config.dimPastEvents)
            put(DIM_COMPLETED_TASKS, config.dimCompletedTasks)
            put(ALLOW_CHANGING_TIME_ZONES, config.allowChangingTimeZones)
            put(USE_PREVIOUS_EVENT_REMINDERS, config.usePreviousEventReminders)
            put(DEFAULT_REMINDER_1, config.defaultReminder1)
            put(DEFAULT_REMINDER_2, config.defaultReminder2)
            put(DEFAULT_REMINDER_3, config.defaultReminder3)
            put(PULL_TO_REFRESH, config.pullToRefresh)
            put(DEFAULT_START_TIME, config.defaultStartTime)
            put(DEFAULT_DURATION, config.defaultDuration)
            put(USE_SAME_SNOOZE, config.useSameSnooze)
            put(SNOOZE_TIME, config.snoozeTime)
            put(USE_24_HOUR_FORMAT, config.use24HourFormat)
            put(FIRST_DAY_OF_WEEK, config.firstDayOfWeek)
            put(HIGHLIGHT_WEEKENDS, config.highlightWeekends)
            put(HIGHLIGHT_WEEKENDS_COLOR, config.highlightWeekendsColor)
            put(ALLOW_CREATING_TASKS, config.allowCreatingTasks)
        }
        exportSettings(configItems)
    }

    private fun doImportSettings() {
        if (isQPlus()) {
            Intent(Intent.ACTION_GET_CONTENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "text/plain"
                try {
                    @Suppress("DEPRECATION")
                    startActivityForResult(this, PICK_SETTINGS_IMPORT_SOURCE_INTENT)
                } catch (_: ActivityNotFoundException) {
                    toast(CommonsR.string.system_service_disabled, Toast.LENGTH_LONG)
                } catch (e: Exception) {
                    showErrorToast(e)
                }
            }
        } else {
            handlePermission(PERMISSION_READ_STORAGE) { granted ->
                if (granted) {
                    FilePickerDialog(this) { path ->
                        ensureBackgroundThread { parseFile(File(path).inputStream()) }
                    }
                }
            }
        }
    }

    private fun parseFile(inputStream: InputStream?) {
        if (inputStream == null) {
            toast(CommonsR.string.unknown_error_occurred)
            return
        }
        val configValues = LinkedHashMap<String, Any>()
        inputStream.bufferedReader().use { reader ->
            while (true) {
                val line = reader.readLine() ?: break
                val split = line.split("=".toRegex(), 2)
                if (split.size == 2) configValues[split[0]] = split[1]
            }
        }
        for ((key, value) in configValues) {
            when (key) {
                IS_GLOBAL_THEME_ENABLED -> config.isGlobalThemeEnabled = value.toBoolean()
                TEXT_COLOR -> config.textColor = value.toInt()
                BACKGROUND_COLOR -> config.backgroundColor = value.toInt()
                PRIMARY_COLOR -> config.primaryColor = value.toInt()
                ACCENT_COLOR -> config.accentColor = value.toInt()
                APP_ICON_COLOR -> if (getAppIconColors().contains(value.toInt())) {
                    config.appIconColor = value.toInt()
                    checkAppIconColor()
                }

                USE_ENGLISH -> config.useEnglish = value.toBoolean()
                WAS_USE_ENGLISH_TOGGLED -> config.wasUseEnglishToggled = value.toBoolean()
                WIDGET_BG_COLOR -> config.widgetBgColor = value.toInt()
                WIDGET_TEXT_COLOR -> config.widgetTextColor = value.toInt()
                WEEK_NUMBERS -> config.showWeekNumbers = value.toBoolean()
                START_WEEKLY_AT -> config.startWeeklyAt = value.toInt()
                SHOW_MIDNIGHT_SPANNING_EVENTS_AT_TOP -> config.showMidnightSpanningEventsAtTop = value.toBoolean()
                ALLOW_CUSTOMIZE_DAY_COUNT -> config.allowCustomizeDayCount = value.toBoolean()
                START_WEEK_WITH_CURRENT_DAY -> config.startWeekWithCurrentDay = value.toBoolean()
                VIBRATE -> config.vibrateOnReminder = value.toBoolean()
                LAST_EVENT_REMINDER_MINUTES -> config.lastEventReminderMinutes1 = value.toInt()
                LAST_EVENT_REMINDER_MINUTES_2 -> config.lastEventReminderMinutes2 = value.toInt()
                LAST_EVENT_REMINDER_MINUTES_3 -> config.lastEventReminderMinutes3 = value.toInt()
                DISPLAY_PAST_EVENTS -> config.displayPastEvents = value.toInt()
                FONT_SIZE -> config.fontSize = value.toInt()
                LIST_WIDGET_VIEW_TO_OPEN -> config.listWidgetViewToOpen = value.toInt()
                REMINDER_AUDIO_STREAM -> config.reminderAudioStream = value.toInt()
                DISPLAY_DESCRIPTION -> config.displayDescription = value.toBoolean()
                REPLACE_DESCRIPTION -> config.replaceDescription = value.toBoolean()
                SHOW_GRID -> config.showGrid = value.toBoolean()
                LOOP_REMINDERS -> config.loopReminders = value.toBoolean()
                DIM_PAST_EVENTS -> config.dimPastEvents = value.toBoolean()
                DIM_COMPLETED_TASKS -> config.dimCompletedTasks = value.toBoolean()
                ALLOW_CHANGING_TIME_ZONES -> config.allowChangingTimeZones = value.toBoolean()
                USE_PREVIOUS_EVENT_REMINDERS -> config.usePreviousEventReminders = value.toBoolean()
                DEFAULT_REMINDER_1 -> config.defaultReminder1 = value.toInt()
                DEFAULT_REMINDER_2 -> config.defaultReminder2 = value.toInt()
                DEFAULT_REMINDER_3 -> config.defaultReminder3 = value.toInt()
                PULL_TO_REFRESH -> config.pullToRefresh = value.toBoolean()
                DEFAULT_START_TIME -> config.defaultStartTime = value.toInt()
                DEFAULT_DURATION -> config.defaultDuration = value.toInt()
                USE_SAME_SNOOZE -> config.useSameSnooze = value.toBoolean()
                SNOOZE_TIME -> config.snoozeTime = value.toInt()
                USE_24_HOUR_FORMAT -> config.use24HourFormat = value.toBoolean()
                SUNDAY_FIRST -> config.firstDayOfWeek = DateTimeConstants.SUNDAY
                FIRST_DAY_OF_WEEK -> config.firstDayOfWeek = value.toInt()
                HIGHLIGHT_WEEKENDS -> config.highlightWeekends = value.toBoolean()
                HIGHLIGHT_WEEKENDS_COLOR -> config.highlightWeekendsColor = value.toInt()
                ALLOW_CREATING_TASKS -> config.allowCreatingTasks = value.toBoolean()
            }
        }
        runOnUiThread {
            toast(
                if (configValues.isNotEmpty()) {
                    CommonsR.string.settings_imported_successfully
                } else {
                    CommonsR.string.no_entries_for_importing
                },
            )
            bump()
            themeRevision++
            updateWidgets()
        }
    }

    private fun tryImportEvents() {
        if (isQPlus()) {
            handleNotificationPermission { granted ->
                if (granted) {
                    hideKeyboard()
                    Intent(Intent.ACTION_GET_CONTENT).apply {
                        addCategory(Intent.CATEGORY_OPENABLE)
                        type = "text/calendar"
                        try {
                            @Suppress("DEPRECATION")
                            startActivityForResult(this, PICK_EVENTS_IMPORT_SOURCE_INTENT)
                        } catch (_: ActivityNotFoundException) {
                            toast(CommonsR.string.system_service_disabled, Toast.LENGTH_LONG)
                        } catch (e: Exception) {
                            showErrorToast(e)
                        }
                    }
                } else {
                    PermissionRequiredDialog(
                        activity = this,
                        textId = CommonsR.string.allow_notifications_reminders,
                        positiveActionCallback = { openNotificationSettings() },
                    )
                }
            }
        } else {
            handlePermission(PERMISSION_READ_STORAGE) { granted ->
                if (granted) {
                    FilePickerDialog(this) { path -> showImportEventsDialog(path) {} }
                }
            }
        }
    }

    private fun tryExportEvents() {
        if (isQPlus()) {
            ExportEventsDialog(this, config.lastExportPath, hidePath = true) { file, calendars ->
                calendarsToExport = calendars
                hideKeyboard()
                Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                    type = "text/calendar"
                    putExtra(Intent.EXTRA_TITLE, file.name)
                    addCategory(Intent.CATEGORY_OPENABLE)
                    try {
                        @Suppress("DEPRECATION")
                        startActivityForResult(this, PICK_EVENTS_EXPORT_FILE_INTENT)
                    } catch (_: ActivityNotFoundException) {
                        toast(CommonsR.string.system_service_disabled, Toast.LENGTH_LONG)
                    } catch (e: Exception) {
                        showErrorToast(e)
                    }
                }
            }
        } else {
            handlePermission(PERMISSION_WRITE_STORAGE) { granted ->
                if (granted) {
                    ExportEventsDialog(this, config.lastExportPath, hidePath = false) { file, calendars ->
                        getFileOutputStream(file.toFileDirItem(this), true) {
                            exportEventsTo(calendars, it)
                        }
                    }
                }
            }
        }
    }

    private fun exportEventsTo(calendars: List<Long>, outputStream: OutputStream?) {
        ensureBackgroundThread {
            val events = eventsHelper.getEventsToExport(
                calendars = calendars,
                exportEvents = config.exportEvents,
                exportTasks = config.exportTasks,
                exportPastEntries = config.exportPastEntries,
            )
            if (events.isEmpty()) {
                toast(CommonsR.string.no_entries_for_exporting)
            } else {
                IcsExporter(this).exportEvents(outputStream, events, true) { result ->
                    toast(
                        when (result) {
                            IcsExporter.ExportResult.EXPORT_OK -> CommonsR.string.exporting_successful
                            IcsExporter.ExportResult.EXPORT_PARTIAL -> CommonsR.string.exporting_some_entries_failed
                            else -> CommonsR.string.exporting_failed
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun AppearancePanel(
    appearance: CalendarAppearance,
    onChooseTheme: () -> Unit,
    onChoosePalette: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(topStart = 44.dp, topEnd = 44.dp, bottomStart = 28.dp, bottomEnd = 28.dp),
        color = colors.primary,
        contentColor = colors.onPrimary,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(CommonsR.string.color_customization),
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() },
                    style = MaterialTheme.typography.headlineMediumEmphasized,
                )
                Surface(
                    shape = MaterialShapes.Cookie6Sided.toShape(),
                    color = colors.primaryContainer,
                    contentColor = colors.onPrimaryContainer,
                ) {
                    Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                        Icon(painterResource(CommonsR.drawable.ic_edit_vector), contentDescription = null)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                SettingsConnectedRow(colors.surfaceContainerLow, colors.onSurface, first = true) {
                    SettingsAction(
                        label = R.string.appearance_theme,
                        summary = stringResource(appearance.mode.labelRes),
                        onClick = onChooseTheme,
                    )
                }
                SettingsConnectedRow(colors.surfaceContainerLow, colors.onSurface, last = true) {
                    SettingsAction(
                        label = R.string.appearance_color_palette,
                        summary = stringResource(appearance.palette.labelRes),
                        trailingContent = { PaletteSwatches(appearance.palette) },
                        onClick = onChoosePalette,
                    )
                }
            }
        }
    }
}

@Composable
private fun PaletteSwatches(palette: CalendarPalette) {
    val mode = LocalCalendarAppearance.current.mode
    val scheme = LocalContext.current.calendarColorScheme(palette, mode.isDark(isSystemInDarkTheme()))
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            Modifier
                .size(14.dp)
                .background(scheme.primary, CircleShape),
        )
        Box(
            Modifier
                .size(14.dp)
                .background(scheme.secondary, CircleShape),
        )
        Box(
            Modifier
                .size(14.dp)
                .background(scheme.tertiary, CircleShape),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SettingsConnectedSection(
    @StringRes title: Int,
    headingColor: Color,
    containerColor: Color,
    contentColor: Color,
    emphasizedHeading: Boolean = false,
    rows: List<@Composable () -> Unit>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(title),
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .semantics { heading() },
            style = if (emphasizedHeading) {
                MaterialTheme.typography.titleLargeEmphasized
            } else {
                MaterialTheme.typography.titleMediumEmphasized
            },
            color = headingColor,
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            rows.forEachIndexed { index, row ->
                SettingsConnectedRow(
                    color = containerColor,
                    contentColor = contentColor,
                    first = index == 0,
                    last = index == rows.lastIndex,
                    content = row,
                )
            }
        }
    }
}

@Composable
private fun SettingsConnectedRow(
    color: Color,
    contentColor: Color,
    first: Boolean = false,
    last: Boolean = false,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = connectedRowShape(first = first, last = last),
        color = color,
        contentColor = contentColor,
        content = content,
    )
}

private val SettingsRowModifier = Modifier
    .fillMaxWidth()
    .heightIn(min = 56.dp)

@Composable
private fun SettingsAction(
    @StringRes label: Int,
    summary: String? = null,
    titleColor: Color = Color.Unspecified,
    summaryColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = SettingsRowModifier
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = stringResource(label),
                style = MaterialTheme.typography.titleMedium,
                color = titleColor,
            )
            summary?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = summaryColor,
                )
            }
        }
        trailingContent?.invoke()
        Icon(
            painter = painterResource(CommonsR.drawable.ic_chevron_right_vector),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = LocalContentColor.current.copy(alpha = 0.54f),
        )
    }
}

@Composable
private fun SettingsToggle(
    @StringRes label: Int,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = SettingsRowModifier
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(label),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
        )
        CalendarSwitch(checked = checked, onCheckedChange = null)
    }
}
