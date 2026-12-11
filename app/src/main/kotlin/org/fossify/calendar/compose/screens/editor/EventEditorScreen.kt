package org.fossify.calendar.compose.screens.editor

import android.provider.CalendarContract.Attendees
import android.provider.CalendarContract.Events
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.CalendarColorDot
import org.fossify.calendar.compose.components.ExpressiveConnectedOptionRow
import org.fossify.calendar.compose.components.ExpressiveDatePickerDialog
import org.fossify.calendar.compose.components.ExpressiveSectionCard
import org.fossify.calendar.compose.components.ExpressiveSectionDivider
import org.fossify.calendar.compose.components.ExpressiveSettingRow
import org.fossify.calendar.compose.components.ExpressiveSingleChoiceDialog
import org.fossify.calendar.compose.components.ExpressiveSwitchRow
import org.fossify.calendar.compose.components.ExpressiveTimePickerDialog
import org.fossify.calendar.helpers.REMINDER_NOTIFICATION
import org.fossify.calendar.helpers.REMINDER_OFF
import org.fossify.calendar.models.Attendee
import org.joda.time.DateTime

data class EventEditorUiState(
    val isExisting: Boolean = false,
    val title: String = "",
    val location: String = "",
    val description: String = "",
    val isAllDay: Boolean = false,
    val startDateTime: DateTime = DateTime.now(),
    val endDateTime: DateTime = DateTime.now().plusHours(1),
    val startDateText: String = "",
    val startTimeText: String = "",
    val endDateText: String = "",
    val endTimeText: String = "",
    val isEndBeforeStart: Boolean = false,
    val use24HourFormat: Boolean = true,
    val showTimeZone: Boolean = false,
    val timeZoneText: String = "",
    val calendarTitle: String = "",
    val calendarSubtitle: String = "",
    val calendarColor: Int = 0xFF1B6B4F.toInt(),
    val eventColor: Int = 0,
    val canCustomizeColor: Boolean = true,
    val isCaldavEvent: Boolean = false,
    val reminder1Minutes: Int = REMINDER_OFF,
    val reminder2Minutes: Int = REMINDER_OFF,
    val reminder3Minutes: Int = REMINDER_OFF,
    val reminder1Text: String = "",
    val reminder2Text: String = "",
    val reminder3Text: String = "",
    val reminder1Type: Int = REMINDER_NOTIFICATION,
    val reminder2Type: Int = REMINDER_NOTIFICATION,
    val reminder3Type: Int = REMINDER_NOTIFICATION,
    val repeatInterval: Int = 0,
    val repeatIntervalText: String = "",
    val showRepeatRule: Boolean = false,
    val repeatRuleLabel: String = "",
    val repeatRuleText: String = "",
    val showRepeatLimit: Boolean = false,
    val repeatLimitLabel: String = "",
    val repeatLimitText: String = "",
    val status: Int = Events.STATUS_CONFIRMED,
    val availability: Int = Attendees.AVAILABILITY_BUSY,
    val accessLevel: Int = Events.ACCESS_PUBLIC,
    val attendees: List<Attendee> = emptyList(),
    val locationSuggestions: List<String> = emptyList(),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditorScreen(
    state: EventEditorUiState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onTitleChange: (String) -> Unit,
    onLocationChange: (String) -> Unit,
    onOpenMap: () -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAllDayChange: (Boolean) -> Unit,
    onStartDatePicked: (year: Int, month: Int, day: Int) -> Unit,
    onStartTimePicked: (hour: Int, minute: Int) -> Unit,
    onEndDatePicked: (year: Int, month: Int, day: Int) -> Unit,
    onEndTimePicked: (hour: Int, minute: Int) -> Unit,
    onPickTimeZone: () -> Unit,
    onPickCalendar: () -> Unit,
    onPickColor: () -> Unit,
    onPickReminder1: () -> Unit,
    onPickReminder2: () -> Unit,
    onPickReminder3: () -> Unit,
    onToggleReminderType: (slot: Int) -> Unit,
    onPickRepeatInterval: () -> Unit,
    onPickRepeatRule: () -> Unit,
    onPickRepeatLimit: () -> Unit,
    onStatusChange: (Int) -> Unit,
    onAvailabilityChange: (Int) -> Unit,
    onAccessLevelChange: (Int) -> Unit,
    onAddAttendeeEmail: (String) -> Unit,
    onRemoveAttendee: (Attendee) -> Unit,
    onUpdateMyAttendeeStatus: (Int) -> Unit,
) {
    var showOverflow by remember { mutableStateOf(false) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showMyStatusDialog by remember { mutableStateOf(false) }
    var newAttendeeEmail by remember { mutableStateOf("") }

    val effectiveColor = if (state.eventColor != 0) state.eventColor else state.calendarColor

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(org.fossify.commons.R.string.back),
                        )
                    }
                },
                title = {
                    Text(
                        text = stringResource(
                            if (state.isExisting) R.string.edit_event else R.string.new_event,
                        ),
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                actions = {
                    Button(
                        onClick = onSave,
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(org.fossify.commons.R.string.save))
                    }

                    if (state.isExisting) {
                        Box {
                            IconButton(onClick = { showOverflow = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More")
                            }
                            DropdownMenu(
                                expanded = showOverflow,
                                onDismissRequest = { showOverflow = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.duplicate_event)) },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                                    onClick = {
                                        showOverflow = false
                                        onDuplicate()
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(org.fossify.commons.R.string.share)) },
                                    leadingIcon = { Icon(Icons.Rounded.Share, contentDescription = null) },
                                    onClick = {
                                        showOverflow = false
                                        onShare()
                                    },
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(org.fossify.commons.R.string.delete),
                                            color = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    },
                                    onClick = {
                                        showOverflow = false
                                        onDelete()
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Hero Title Card with live color bar
            item(key = "title_card") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(42.dp)
                                .clip(CircleShape)
                                .background(Color(effectiveColor)),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedTextField(
                            value = state.title,
                            onValueChange = onTitleChange,
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = {
                                Text(
                                    text = stringResource(org.fossify.commons.R.string.title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                )
                            },
                            textStyle = MaterialTheme.typography.headlineSmall,
                            singleLine = false,
                            maxLines = 3,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next,
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }

            // 2. Date & Time Card
            item(key = "schedule_card") {
                ExpressiveSectionCard {
                    ExpressiveSwitchRow(
                        title = stringResource(R.string.all_day),
                        checked = state.isAllDay,
                        onCheckedChange = onAllDayChange,
                        leadingIcon = Icons.Rounded.Schedule,
                    )
                    ExpressiveSectionDivider()
                    DateTimePillRow(
                        label = stringResource(R.string.start_label),
                        dateText = state.startDateText,
                        timeText = state.startTimeText,
                        showTime = !state.isAllDay,
                        isError = false,
                        onDateClick = { showStartDatePicker = true },
                        onTimeClick = { showStartTimePicker = true },
                    )
                    ExpressiveSectionDivider()
                    DateTimePillRow(
                        label = stringResource(R.string.end_label),
                        dateText = state.endDateText,
                        timeText = state.endTimeText,
                        showTime = !state.isAllDay,
                        isError = state.isEndBeforeStart,
                        onDateClick = { showEndDatePicker = true },
                        onTimeClick = { showEndTimePicker = true },
                    )
                    AnimatedVisibility(visible = state.isEndBeforeStart) {
                        Text(
                            text = stringResource(R.string.end_before_start),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
                        )
                    }
                    AnimatedVisibility(visible = state.showTimeZone) {
                        Column {
                            ExpressiveSectionDivider()
                            ExpressiveSettingRow(
                                title = state.timeZoneText,
                                leadingIcon = Icons.Rounded.Public,
                                onClick = onPickTimeZone,
                            )
                        }
                    }
                }
            }

            // 3. Calendar & Color Card
            item(key = "calendar_card") {
                ExpressiveSectionCard {
                    ExpressiveSettingRow(
                        title = state.calendarTitle,
                        subtitle = state.calendarSubtitle,
                        leadingContent = {
                            CalendarColorDot(color = Color(state.calendarColor), size = 20.dp)
                        },
                        onClick = onPickCalendar,
                    )
                    if (state.canCustomizeColor) {
                        ExpressiveSectionDivider()
                        ExpressiveSettingRow(
                            title = stringResource(R.string.event_color),
                            subtitle = if (state.eventColor == 0) {
                                stringResource(R.string.default_calendar_color)
                            } else {
                                null
                            },
                            leadingIcon = Icons.Rounded.Palette,
                            trailingContent = {
                                CalendarColorDot(color = Color(effectiveColor), size = 24.dp)
                            },
                            onClick = onPickColor,
                        )
                    }
                }
            }

            // 4. Reminders Card
            item(key = "reminders_card") {
                ExpressiveSectionCard(title = stringResource(R.string.reminders)) {
                    ExpressiveSettingRow(
                        title = state.reminder1Text,
                        leadingIcon = Icons.Rounded.Notifications,
                        trailingContent = if (state.isCaldavEvent && state.reminder1Minutes != REMINDER_OFF) {
                            {
                                IconButton(onClick = { onToggleReminderType(1) }) {
                                    Icon(
                                        imageVector = if (state.reminder1Type == REMINDER_NOTIFICATION) {
                                            Icons.Rounded.Notifications
                                        } else {
                                            Icons.Rounded.Email
                                        },
                                        contentDescription = "Reminder type",
                                    )
                                }
                            }
                        } else {
                            null
                        },
                        onClick = onPickReminder1,
                    )
                    if (state.reminder1Minutes != REMINDER_OFF) {
                        ExpressiveSectionDivider()
                        ExpressiveSettingRow(
                            title = state.reminder2Text,
                            leadingIcon = Icons.Rounded.Add,
                            titleColor = if (state.reminder2Minutes == REMINDER_OFF) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            trailingContent = if (state.isCaldavEvent && state.reminder2Minutes != REMINDER_OFF) {
                                {
                                    IconButton(onClick = { onToggleReminderType(2) }) {
                                        Icon(
                                            imageVector = if (state.reminder2Type == REMINDER_NOTIFICATION) {
                                                Icons.Rounded.Notifications
                                            } else {
                                                Icons.Rounded.Email
                                            },
                                            contentDescription = "Reminder type",
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            onClick = onPickReminder2,
                        )
                    }
                    if (state.reminder1Minutes != REMINDER_OFF && state.reminder2Minutes != REMINDER_OFF) {
                        ExpressiveSectionDivider()
                        ExpressiveSettingRow(
                            title = state.reminder3Text,
                            leadingIcon = Icons.Rounded.Add,
                            titleColor = if (state.reminder3Minutes == REMINDER_OFF) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            trailingContent = if (state.isCaldavEvent && state.reminder3Minutes != REMINDER_OFF) {
                                {
                                    IconButton(onClick = { onToggleReminderType(3) }) {
                                        Icon(
                                            imageVector = if (state.reminder3Type == REMINDER_NOTIFICATION) {
                                                Icons.Rounded.Notifications
                                            } else {
                                                Icons.Rounded.Email
                                            },
                                            contentDescription = "Reminder type",
                                        )
                                    }
                                }
                            } else {
                                null
                            },
                            onClick = onPickReminder3,
                        )
                    }
                }
            }

            // 5. Repetition Card
            item(key = "repetition_card") {
                ExpressiveSectionCard(title = stringResource(R.string.repetition)) {
                    ExpressiveSettingRow(
                        title = state.repeatIntervalText,
                        leadingIcon = Icons.Rounded.EventRepeat,
                        onClick = onPickRepeatInterval,
                    )
                    AnimatedVisibility(visible = state.showRepeatRule) {
                        Column {
                            ExpressiveSectionDivider()
                            ExpressiveSettingRow(
                                title = state.repeatRuleLabel,
                                subtitle = state.repeatRuleText,
                                onClick = onPickRepeatRule,
                            )
                        }
                    }
                    AnimatedVisibility(visible = state.showRepeatLimit) {
                        Column {
                            ExpressiveSectionDivider()
                            ExpressiveSettingRow(
                                title = state.repeatLimitLabel,
                                subtitle = state.repeatLimitText,
                                onClick = onPickRepeatLimit,
                            )
                        }
                    }
                }
            }

            // 6. Location & Description Card
            item(key = "details_card") {
                ExpressiveSectionCard(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = state.location,
                            onValueChange = onLocationChange,
                            modifier = Modifier.weight(1f),
                            label = { Text(stringResource(R.string.location)) },
                            leadingIcon = { Icon(Icons.Rounded.LocationOn, contentDescription = null) },
                            singleLine = true,
                            shape = MaterialTheme.shapes.medium,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                imeAction = ImeAction.Next,
                            ),
                        )
                        FilledTonalIconButton(
                            onClick = onOpenMap,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = stringResource(R.string.location),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = state.description,
                        onValueChange = onDescriptionChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.description)) },
                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                        minLines = 3,
                        maxLines = 8,
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                        ),
                    )
                }
            }

            // 7. Status & CalDAV Metadata Card
            item(key = "status_card") {
                ExpressiveSectionCard(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    Text(
                        text = stringResource(R.string.event),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    ExpressiveConnectedOptionRow(
                        options = listOf(
                            Events.STATUS_TENTATIVE to stringResource(R.string.status_tentative),
                            Events.STATUS_CONFIRMED to stringResource(R.string.status_confirmed),
                            Events.STATUS_CANCELED to stringResource(R.string.status_canceled),
                        ),
                        selected = state.status,
                        onSelect = onStatusChange,
                    )

                    if (state.isCaldavEvent) {
                        Spacer(modifier = Modifier.height(14.dp))
                        ExpressiveConnectedOptionRow(
                            options = listOf(
                                Attendees.AVAILABILITY_BUSY to stringResource(R.string.status_busy),
                                Attendees.AVAILABILITY_FREE to stringResource(R.string.status_free),
                            ),
                            selected = state.availability,
                            onSelect = onAvailabilityChange,
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        val mappedAccess = if (state.accessLevel == Events.ACCESS_DEFAULT) {
                            Events.ACCESS_PUBLIC
                        } else {
                            state.accessLevel
                        }
                        ExpressiveConnectedOptionRow(
                            options = listOf(
                                Events.ACCESS_PUBLIC to stringResource(R.string.access_level_public),
                                Events.ACCESS_CONFIDENTIAL to stringResource(R.string.access_level_confidential),
                                Events.ACCESS_PRIVATE to stringResource(R.string.access_level_private),
                            ),
                            selected = mappedAccess,
                            onSelect = onAccessLevelChange,
                        )
                    }
                }
            }

            // 8. CalDAV Attendees Card
            if (state.isCaldavEvent) {
                item(key = "attendees_card") {
                    ExpressiveSectionCard(
                        title = stringResource(R.string.add_another_attendee),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        state.attendees.forEach { attendee ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(enabled = attendee.isMe) { showMyStatusDialog = true }
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    modifier = Modifier.size(36.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = attendee.getPublicName().take(1).uppercase(),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (attendee.isMe) {
                                            stringResource(R.string.my_status)
                                        } else {
                                            attendee.getPublicName()
                                        },
                                        style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (attendee.isMe) {
                                        val myStatusText = when (attendee.status) {
                                            Attendees.ATTENDEE_STATUS_ACCEPTED -> stringResource(R.string.going)
                                            Attendees.ATTENDEE_STATUS_DECLINED -> stringResource(R.string.not_going)
                                            Attendees.ATTENDEE_STATUS_TENTATIVE -> stringResource(R.string.maybe_going)
                                            else -> stringResource(R.string.invited)
                                        }
                                        Text(
                                            text = myStatusText,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    } else if (attendee.name.isNotBlank() && attendee.email.isNotBlank()) {
                                        Text(
                                            text = attendee.email,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (!attendee.isMe) {
                                    IconButton(onClick = { onRemoveAttendee(attendee) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove attendee",
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = newAttendeeEmail,
                                onValueChange = { newAttendeeEmail = it },
                                modifier = Modifier.weight(1f),
                                placeholder = { Text(stringResource(R.string.add_another_attendee)) },
                                leadingIcon = { Icon(Icons.Rounded.People, contentDescription = null) },
                                singleLine = true,
                                shape = MaterialTheme.shapes.medium,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        val trimmed = newAttendeeEmail.trim()
                                        if (trimmed.isNotEmpty()) {
                                            onAddAttendeeEmail(trimmed)
                                            newAttendeeEmail = ""
                                        }
                                    },
                                ),
                            )
                            FilledTonalIconButton(
                                onClick = {
                                    val trimmed = newAttendeeEmail.trim()
                                    if (trimmed.isNotEmpty()) {
                                        onAddAttendeeEmail(trimmed)
                                        newAttendeeEmail = ""
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Add")
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showStartDatePicker) {
        ExpressiveDatePickerDialog(
            initialDate = state.startDateTime,
            onDismiss = { showStartDatePicker = false },
            onDateSelected = onStartDatePicked,
        )
    }
    if (showEndDatePicker) {
        ExpressiveDatePickerDialog(
            initialDate = state.endDateTime,
            onDismiss = { showEndDatePicker = false },
            onDateSelected = onEndDatePicked,
        )
    }
    if (showStartTimePicker) {
        ExpressiveTimePickerDialog(
            initialHour = state.startDateTime.hourOfDay,
            initialMinute = state.startDateTime.minuteOfHour,
            is24Hour = state.use24HourFormat,
            onDismiss = { showStartTimePicker = false },
            onTimeSelected = onStartTimePicked,
        )
    }
    if (showEndTimePicker) {
        ExpressiveTimePickerDialog(
            initialHour = state.endDateTime.hourOfDay,
            initialMinute = state.endDateTime.minuteOfHour,
            is24Hour = state.use24HourFormat,
            onDismiss = { showEndTimePicker = false },
            onTimeSelected = onEndTimePicked,
        )
    }
    if (showMyStatusDialog) {
        val currentMeStatus = state.attendees.firstOrNull { it.isMe }?.status
            ?: Attendees.ATTENDEE_STATUS_ACCEPTED
        ExpressiveSingleChoiceDialog(
            title = stringResource(R.string.my_status),
            options = listOf(
                Attendees.ATTENDEE_STATUS_ACCEPTED to stringResource(R.string.going),
                Attendees.ATTENDEE_STATUS_DECLINED to stringResource(R.string.not_going),
                Attendees.ATTENDEE_STATUS_TENTATIVE to stringResource(R.string.maybe_going),
            ),
            selected = currentMeStatus,
            onSelect = onUpdateMyAttendeeStatus,
            onDismiss = { showMyStatusDialog = false },
        )
    }
}

@Composable
internal fun DateTimePillRow(
    label: String,
    dateText: String,
    timeText: String,
    showTime: Boolean,
    isError: Boolean,
    onDateClick: () -> Unit,
    onTimeClick: () -> Unit,
) {
    val pillTextColor = if (isError) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val pillContainer = if (isError) {
        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(52.dp),
        )
        Surface(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onDateClick),
            shape = RoundedCornerShape(14.dp),
            color = pillContainer,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = pillTextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (showTime) {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(onClick = onTimeClick),
                shape = RoundedCornerShape(14.dp),
                color = pillContainer,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccessTime,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = pillTextColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
