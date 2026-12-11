package org.fossify.calendar.activities

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFloatingActionButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import org.fossify.calendar.R
import org.fossify.calendar.compose.components.CalendarColorDot
import org.fossify.calendar.compose.components.CalendarTopBar
import org.fossify.calendar.compose.components.ExpressiveSettingRow
import org.fossify.calendar.compose.theme.CalendarExpressiveTheme
import org.fossify.calendar.compose.theme.connectedRowShape
import org.fossify.calendar.dialogs.EditCalendarDialog
import org.fossify.calendar.extensions.eventsHelper
import org.fossify.calendar.helpers.LOCAL_CALENDAR_ID
import org.fossify.calendar.interfaces.DeleteCalendarsListener
import org.fossify.calendar.models.CalendarEntity
import org.fossify.commons.extensions.toast
import org.fossify.commons.helpers.ensureBackgroundThread

class ManageCalendarsActivity : SimpleActivity(), DeleteCalendarsListener {
    private var calendars by mutableStateOf<List<CalendarEntity>>(emptyList())
    private var calendarPendingDelete by mutableStateOf<CalendarEntity?>(null)

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            CalendarExpressiveTheme {
                Scaffold(
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentWindowInsets = WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
                    topBar = { CalendarTopBar(R.string.event_types, ::finish) },
                    floatingActionButton = {
                        MediumFloatingActionButton(
                            onClick = { showEditCalendarDialog() },
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = stringResource(R.string.add_new_type),
                            )
                        }
                    },
                ) { innerPadding ->
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .consumeWindowInsets(innerPadding),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        val gutter = if (maxWidth < 360.dp) 16.dp else 24.dp
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 680.dp)
                                .fillMaxSize(),
                            contentPadding = PaddingValues(start = gutter, end = gutter, top = 16.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            itemsIndexed(
                                items = calendars,
                                key = { _, cal -> cal.id ?: cal.hashCode().toLong() },
                            ) { index, calendar ->
                                val isBuiltIn = calendar.id == LOCAL_CALENDAR_ID
                                val subtitle = if (calendar.isSyncedCalendar()) {
                                    calendar.caldavEmail
                                } else {
                                    stringResource(R.string.offline_never_synced)
                                }
                                Surface(
                                    shape = connectedRowShape(
                                        first = index == 0,
                                        last = index == calendars.lastIndex,
                                    ),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                ) {
                                    ExpressiveSettingRow(
                                        title = calendar.getDisplayTitle(),
                                        subtitle = subtitle,
                                        leadingContent = {
                                            CalendarColorDot(color = Color(calendar.color), size = 22.dp)
                                        },
                                        trailingContent = if (!isBuiltIn) {
                                            {
                                                IconButton(
                                                    onClick = {
                                                        if (calendar.isSyncedCalendar()) {
                                                            toast(R.string.unsync_caldav_calendar)
                                                        } else {
                                                            calendarPendingDelete = calendar
                                                        }
                                                    },
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Delete,
                                                        contentDescription = stringResource(org.fossify.commons.R.string.delete),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                            }
                                        } else {
                                            null
                                        },
                                        onClick = { showEditCalendarDialog(calendar) },
                                    )
                                }
                            }
                        }
                    }
                }

                val pending = calendarPendingDelete
                if (pending != null) {
                    val colors = MaterialTheme.colorScheme
                    Dialog(onDismissRequest = { calendarPendingDelete = null }) {
                        Surface(
                            modifier = Modifier
                                .widthIn(max = 440.dp)
                                .fillMaxWidth(),
                            shape = MaterialTheme.shapes.extraLarge,
                            color = colors.surfaceContainerHigh,
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Text(
                                    text = pending.getDisplayTitle(),
                                    style = MaterialTheme.typography.titleLargeEmphasized,
                                    modifier = Modifier.semantics { heading() },
                                )
                                Text(
                                    text = stringResource(R.string.move_events_into_default),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurfaceVariant,
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                ) {
                                    TextButton(
                                        onClick = {
                                            deleteCalendars(arrayListOf(pending), deleteEvents = false)
                                            calendarPendingDelete = null
                                        },
                                        shape = CircleShape,
                                    ) {
                                        Text(stringResource(org.fossify.commons.R.string.ok))
                                    }
                                    Button(
                                        onClick = {
                                            deleteCalendars(arrayListOf(pending), deleteEvents = true)
                                            calendarPendingDelete = null
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = colors.error,
                                            contentColor = colors.onError,
                                        ),
                                    ) {
                                        Text(stringResource(R.string.remove_affected_events))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        getCalendars()
    }

    private fun showEditCalendarDialog(calendar: CalendarEntity? = null) {
        EditCalendarDialog(this, calendar?.copy()) {
            getCalendars()
        }
    }

    private fun getCalendars() {
        eventsHelper.getCalendars(this, false) { list ->
            calendars = list
        }
    }

    override fun deleteCalendars(
        calendars: ArrayList<CalendarEntity>,
        deleteEvents: Boolean,
    ): Boolean {
        if (calendars.any { it.caldavCalendarId != 0 }) {
            toast(R.string.unsync_caldav_calendar)
            if (calendars.size == 1) {
                return false
            }
        }

        ensureBackgroundThread {
            eventsHelper.deleteCalendars(calendars, deleteEvents)
            runOnUiThread { getCalendars() }
        }
        return true
    }
}
