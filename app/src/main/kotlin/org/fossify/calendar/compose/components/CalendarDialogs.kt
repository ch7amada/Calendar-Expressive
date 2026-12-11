package org.fossify.calendar.compose.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.fossify.calendar.models.CalendarEntity
import org.joda.time.DateTime
import org.joda.time.DateTimeZone

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveDatePickerDialog(
    initialDate: DateTime,
    onDismiss: () -> Unit,
    onDateSelected: (year: Int, monthOfYear: Int, dayOfMonth: Int) -> Unit,
) {
    val initialUtcMillis = remember(initialDate) {
        DateTime(
            initialDate.year,
            initialDate.monthOfYear,
            initialDate.dayOfMonth,
            12,
            0,
            DateTimeZone.UTC,
        ).millis
    }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialUtcMillis)

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val selectedMillis = datePickerState.selectedDateMillis
                    if (selectedMillis != null) {
                        val dt = DateTime(selectedMillis, DateTimeZone.UTC)
                        onDateSelected(dt.year, dt.monthOfYear, dt.dayOfMonth)
                    }
                    onDismiss()
                },
            ) {
                Text(stringResource(org.fossify.commons.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(org.fossify.commons.R.string.cancel))
            }
        },
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressiveTimePickerDialog(
    initialHour: Int,
    initialMinute: Int,
    is24Hour: Boolean,
    onDismiss: () -> Unit,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = is24Hour,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    onTimeSelected(state.hour, state.minute)
                    onDismiss()
                },
            ) {
                Text(stringResource(org.fossify.commons.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(org.fossify.commons.R.string.cancel))
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                TimePicker(state = state)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ExpressiveSingleChoiceDialog(
    title: String,
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    trailingContent: (@Composable (T) -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .semantics { paneTitle = title },
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
                    .selectableGroup(),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .semantics { heading() },
                )
                val colors = MaterialTheme.colorScheme
                val motion = MaterialTheme.motionScheme
                options.forEachIndexed { index, (value, label) ->
                    val isSelected = value == selected
                    val first = index == 0
                    val last = index == options.lastIndex
                    val topCorner by animateDpAsState(
                        targetValue = if (isSelected) 16.dp else if (first) 20.dp else 6.dp,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "choice_top_corner",
                    )
                    val bottomCorner by animateDpAsState(
                        targetValue = if (isSelected) 16.dp else if (last) 20.dp else 6.dp,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "choice_bottom_corner",
                    )
                    val containerColor by animateColorAsState(
                        targetValue = if (isSelected) colors.primaryContainer else colors.surfaceContainerLow,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "choice_color",
                    )
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = topCorner.coerceAtLeast(0.dp),
                            topEnd = topCorner.coerceAtLeast(0.dp),
                            bottomStart = bottomCorner.coerceAtLeast(0.dp),
                            bottomEnd = bottomCorner.coerceAtLeast(0.dp),
                        ),
                        color = containerColor,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .selectable(selected = isSelected, role = Role.RadioButton) {
                                    onDismiss()
                                    onSelect(value)
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = isSelected, onClick = null)
                            Text(
                                text = label,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            trailingContent?.invoke(value)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveCalendarFilterDialog(
    title: String,
    calendars: List<CalendarEntity>,
    selectedIds: Set<String>,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val selected = remember(selectedIds) {
        mutableStateListOf<String>().apply { addAll(selectedIds) }
    }
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .semantics { paneTitle = title },
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMediumEmphasized,
                    modifier = Modifier.semantics { heading() },
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    itemsIndexed(
                        items = calendars,
                        key = { _, cal -> cal.id ?: cal.hashCode().toLong() },
                    ) { index, calendar ->
                        val idStr = calendar.id.toString()
                        val isChecked = selected.contains(idStr)
                        val first = index == 0
                        val last = index == calendars.lastIndex
                        val topCorner by animateDpAsState(
                            targetValue = if (isChecked) 16.dp else if (first) 20.dp else 6.dp,
                            animationSpec = motion.fastSpatialSpec(),
                            label = "filter_top_corner",
                        )
                        val bottomCorner by animateDpAsState(
                            targetValue = if (isChecked) 16.dp else if (last) 20.dp else 6.dp,
                            animationSpec = motion.fastSpatialSpec(),
                            label = "filter_bottom_corner",
                        )
                        val rowColor by animateColorAsState(
                            targetValue = if (isChecked) colors.primaryContainer else colors.surfaceContainerLow,
                            animationSpec = motion.fastEffectsSpec(),
                            label = "filter_row_color",
                        )
                        Surface(
                            shape = RoundedCornerShape(
                                topStart = topCorner.coerceAtLeast(0.dp),
                                topEnd = topCorner.coerceAtLeast(0.dp),
                                bottomStart = bottomCorner.coerceAtLeast(0.dp),
                                bottomEnd = bottomCorner.coerceAtLeast(0.dp),
                            ),
                            color = rowColor,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(role = Role.Checkbox) {
                                        if (isChecked) selected.remove(idStr) else selected.add(idStr)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(checked = isChecked, onCheckedChange = null)
                                Spacer(modifier = Modifier.width(10.dp))
                                CalendarColorDot(color = Color(calendar.color), size = 14.dp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = calendar.getDisplayTitle(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (isChecked) colors.onPrimaryContainer else colors.onSurface,
                                )
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss, shape = CircleShape) {
                        Text(stringResource(org.fossify.commons.R.string.cancel))
                    }
                    Button(
                        onClick = {
                            onConfirm(selected.toSet())
                            onDismiss()
                        },
                        shape = CircleShape,
                    ) {
                        Text(stringResource(org.fossify.commons.R.string.ok))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveConfirmationDialog(
    title: String,
    message: String,
    confirmText: String,
    dismissText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDestructive: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
                .semantics { paneTitle = title },
            shape = MaterialTheme.shapes.extraLarge,
            color = colors.surfaceContainerHigh,
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                ) {
                    TextButton(onClick = onDismiss, shape = CircleShape) {
                        Text(text = dismissText)
                    }
                    Button(
                        onClick = {
                            onConfirm()
                            onDismiss()
                        },
                        shape = CircleShape,
                        colors = if (isDestructive) {
                            ButtonDefaults.buttonColors(
                                containerColor = colors.error,
                                contentColor = colors.onError,
                            )
                        } else {
                            ButtonDefaults.buttonColors()
                        },
                    ) {
                        Text(text = confirmText)
                    }
                }
            }
        }
    }
}
