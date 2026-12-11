package org.fossify.calendar.compose.screens.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.CalendarColorDot
import org.fossify.calendar.compose.components.ExpressiveDatePickerDialog
import org.fossify.calendar.compose.components.ExpressiveSectionCard
import org.fossify.calendar.compose.components.ExpressiveSectionDivider
import org.fossify.calendar.compose.components.ExpressiveSettingRow
import org.fossify.calendar.compose.components.ExpressiveSwitchRow
import org.fossify.calendar.compose.components.ExpressiveTimePickerDialog
import org.fossify.calendar.helpers.REMINDER_OFF
import org.joda.time.DateTime

data class TaskEditorUiState(
    val isExisting: Boolean = false,
    val isCompleted: Boolean = false,
    val title: String = "",
    val description: String = "",
    val isAllDay: Boolean = false,
    val taskDateTime: DateTime = DateTime.now(),
    val dateText: String = "",
    val timeText: String = "",
    val use24HourFormat: Boolean = true,
    val calendarTitle: String = "",
    val calendarColor: Int = 0xFF1B6B4F.toInt(),
    val taskColor: Int = 0,
    val reminder1Minutes: Int = REMINDER_OFF,
    val reminder2Minutes: Int = REMINDER_OFF,
    val reminder3Minutes: Int = REMINDER_OFF,
    val reminder1Text: String = "",
    val reminder2Text: String = "",
    val reminder3Text: String = "",
    val repeatIntervalText: String = "",
    val showRepeatRule: Boolean = false,
    val repeatRuleLabel: String = "",
    val repeatRuleText: String = "",
    val showRepeatLimit: Boolean = false,
    val repeatLimitLabel: String = "",
    val repeatLimitText: String = "",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorScreen(
    state: TaskEditorUiState,
    onBack: () -> Unit,
    onSave: () -> Unit,
    onToggleComplete: () -> Unit,
    onDelete: () -> Unit,
    onDuplicate: () -> Unit,
    onShare: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAllDayChange: (Boolean) -> Unit,
    onDatePicked: (year: Int, month: Int, day: Int) -> Unit,
    onTimePicked: (hour: Int, minute: Int) -> Unit,
    onPickCalendar: () -> Unit,
    onPickColor: () -> Unit,
    onPickReminder1: () -> Unit,
    onPickReminder2: () -> Unit,
    onPickReminder3: () -> Unit,
    onPickRepeatInterval: () -> Unit,
    onPickRepeatRule: () -> Unit,
    onPickRepeatLimit: () -> Unit,
) {
    var showOverflow by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val effectiveColor = if (state.taskColor != 0) state.taskColor else state.calendarColor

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
                            if (state.isExisting) R.string.edit_task else R.string.new_task,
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
                                    text = { Text(stringResource(R.string.duplicate_task)) },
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
            if (state.isExisting) {
                item(key = "complete_cta") {
                    FilledTonalButton(
                        onClick = onToggleComplete,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = MaterialTheme.shapes.large,
                        colors = if (state.isCompleted) {
                            ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        } else {
                            ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        },
                    ) {
                        Icon(
                            imageVector = if (state.isCompleted) {
                                Icons.Rounded.RadioButtonUnchecked
                            } else {
                                Icons.Rounded.CheckCircle
                            },
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(
                                if (state.isCompleted) R.string.mark_incomplete else R.string.mark_completed,
                            ),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }
                }
            }

            // Title Card
            item(key = "task_title_card") {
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

            // Schedule Card
            item(key = "task_schedule_card") {
                ExpressiveSectionCard {
                    ExpressiveSwitchRow(
                        title = stringResource(R.string.all_day),
                        checked = state.isAllDay,
                        onCheckedChange = onAllDayChange,
                        leadingIcon = Icons.Rounded.Schedule,
                    )
                    ExpressiveSectionDivider()
                    DateTimePillRow(
                        label = stringResource(R.string.date_label),
                        dateText = state.dateText,
                        timeText = state.timeText,
                        showTime = !state.isAllDay,
                        isError = false,
                        onDateClick = { showDatePicker = true },
                        onTimeClick = { showTimePicker = true },
                    )
                }
            }

            // Calendar & Color Card
            item(key = "task_calendar_card") {
                ExpressiveSectionCard {
                    ExpressiveSettingRow(
                        title = state.calendarTitle,
                        leadingContent = {
                            CalendarColorDot(color = Color(state.calendarColor), size = 20.dp)
                        },
                        onClick = onPickCalendar,
                    )
                    ExpressiveSectionDivider()
                    ExpressiveSettingRow(
                        title = stringResource(R.string.task_color),
                        subtitle = if (state.taskColor == 0) {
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

            // Reminders Card
            item(key = "task_reminders_card") {
                ExpressiveSectionCard(title = stringResource(R.string.reminders)) {
                    ExpressiveSettingRow(
                        title = state.reminder1Text,
                        leadingIcon = Icons.Rounded.Notifications,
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
                            onClick = onPickReminder3,
                        )
                    }
                }
            }

            // Repetition Card
            item(key = "task_repetition_card") {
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

            // Description Card
            item(key = "task_desc_card") {
                ExpressiveSectionCard(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                ) {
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

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }

    if (showDatePicker) {
        ExpressiveDatePickerDialog(
            initialDate = state.taskDateTime,
            onDismiss = { showDatePicker = false },
            onDateSelected = onDatePicked,
        )
    }
    if (showTimePicker) {
        ExpressiveTimePickerDialog(
            initialHour = state.taskDateTime.hourOfDay,
            initialMinute = state.taskDateTime.minuteOfHour,
            is24Hour = state.use24HourFormat,
            onDismiss = { showTimePicker = false },
            onTimeSelected = onTimePicked,
        )
    }
}
