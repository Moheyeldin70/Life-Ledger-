package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalAppStrings
import com.example.ui.LifeLedgerUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class UnifiedCalendarEvent(
    val id: String,
    val dateIso: String,
    val timeLabel: String,
    val moduleKey: String, // TASKS, PLANNER, STUDY, TUTORING, GOALS, HABITS
    val title: String,
    val subtitle: String,
    val accentHex: Long,
    val targetTab: String,
    val trackerRoute: String = "",
    val targetId: String = ""
)

enum class UnifiedCalendarViewMode { DAY, WEEK, MONTH, AGENDA }

object UnifiedCalendarBuilder {
    private val dayOfWeekShort = listOf("Sat", "Sun", "Mon", "Tue", "Wed", "Thu", "Fri")

    fun buildEvents(state: LifeLedgerUiState, anchorDateIso: String): List<UnifiedCalendarEvent> {
        val events = mutableListOf<UnifiedCalendarEvent>()
        val discrete = state.settings.habitDiscreteMode

        state.todos.forEach { t ->
            if (InputSanitizers.isValidIsoDate(t.dueDate)) {
                events.add(
                    UnifiedCalendarEvent(
                        id = "todo_${t.id}",
                        dateIso = t.dueDate,
                        timeLabel = "",
                        moduleKey = "TASKS",
                        title = t.title,
                        subtitle = "${t.category} • ${t.priority}${if (t.isCompleted) " • Done" else ""}",
                        accentHex = 0xFF0284C7L,
                        targetTab = "TASKS",
                        targetId = t.id
                    )
                )
            }
        }

        state.plannerBlocks.forEach { p ->
            if (InputSanitizers.isValidIsoDate(p.date)) {
                events.add(
                    UnifiedCalendarEvent(
                        id = "plan_${p.id}",
                        dateIso = p.date,
                        timeLabel = p.startTime,
                        moduleKey = "PLANNER",
                        title = p.title,
                        subtitle = "${p.startTime}-${p.endTime} • ${p.subjectOrTag}",
                        accentHex = 0xFF6366F1L,
                        targetTab = "TASKS",
                        targetId = p.id
                    )
                )
            }
        }

        state.revisionBlocks.forEach { r ->
            if (InputSanitizers.isValidIsoDate(r.date)) {
                events.add(
                    UnifiedCalendarEvent(
                        id = "rev_${r.id}",
                        dateIso = r.date,
                        timeLabel = "",
                        moduleKey = "STUDY",
                        title = listOf(r.subject, r.topic).filter { it.isNotBlank() }.joinToString(": "),
                        subtitle = "${r.durationMinutes} min",
                        accentHex = 0xFF7C3AEDL,
                        targetTab = "TRACKERS",
                        trackerRoute = "REVISION",
                        targetId = r.id
                    )
                )
            }
        }

        state.goals.forEach { g ->
            if (!g.isCompleted && InputSanitizers.isValidIsoDate(g.deadline)) {
                events.add(
                    UnifiedCalendarEvent(
                        id = "goal_${g.id}",
                        dateIso = g.deadline,
                        timeLabel = "",
                        moduleKey = "GOALS",
                        title = g.title,
                        subtitle = "${(g.progressRatio * 100f).toInt()}% • ${g.category}",
                        accentHex = g.accentColorHex,
                        targetTab = "TRACKERS",
                        trackerRoute = "GOALS",
                        targetId = g.id
                    )
                )
            }
        }

        state.habitLogs.forEach { h ->
            if (InputSanitizers.isValidIsoDate(h.date)) {
                events.add(
                    UnifiedCalendarEvent(
                        id = "hab_${h.date}",
                        dateIso = h.date,
                        timeLabel = h.timeStr,
                        moduleKey = "HABITS",
                        title = if (discrete) "Daily Check-in" else h.status,
                        subtitle = if (discrete) "" else h.habitType,
                        accentHex = if (h.status == "CLEAN") 0xFF10B981L else 0xFFDC2626L,
                        targetTab = "TRACKERS",
                        trackerRoute = "HABIT",
                        targetId = h.date
                    )
                )
            }
        }

        // Map recurring weekly tutoring sessions into the anchor week window
        val weekDates = weekDatesContaining(anchorDateIso)
        state.tutoringSessions.filter { !it.isFreeBlock }.forEach { s ->
            val idx = s.dayOfWeek.coerceIn(0, 6)
            val dateIso = weekDates.getOrNull(idx) ?: return@forEach
            events.add(
                UnifiedCalendarEvent(
                    id = "tut_${s.id}_$dateIso",
                    dateIso = dateIso,
                    timeLabel = s.startTime,
                    moduleKey = "TUTORING",
                    title = s.studentName.ifBlank { s.subject },
                    subtitle = "${dayOfWeekShort.getOrElse(idx) { "" }} ${s.startTime}-${s.endTime} • ${s.status}",
                    accentHex = 0xFF0D9488L,
                    targetTab = "TRACKERS",
                    trackerRoute = "TUTORING",
                    targetId = s.id
                )
            )
        }

        return events.sortedWith(compareBy<UnifiedCalendarEvent> { it.dateIso }.thenBy { it.timeLabel })
    }

    fun weekDatesContaining(dateIso: String): List<String> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance(Locale.US).apply {
            time = runCatching { sdf.parse(dateIso) }.getOrNull() ?: Date()
            // Saturday = 0 .. Friday = 6
            val dow = get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
            val offsetFromSat = if (dow == Calendar.SATURDAY) 0 else dow
            add(Calendar.DAY_OF_YEAR, -offsetFromSat)
        }
        return (0..6).map {
            val str = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            str
        }
    }

    fun shiftDate(dateIso: String, days: Int): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance(Locale.US).apply {
            time = runCatching { sdf.parse(dateIso) }.getOrNull() ?: Date()
            add(Calendar.DAY_OF_YEAR, days)
        }
        return sdf.format(cal.time)
    }

    fun monthCells(anchorDateIso: String): Pair<String, List<String?>> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val headerFmt = SimpleDateFormat("MMMM yyyy", Locale.US)
        val cal = Calendar.getInstance(Locale.US).apply {
            time = runCatching { sdf.parse(anchorDateIso) }.getOrNull() ?: Date()
            set(Calendar.DAY_OF_MONTH, 1)
        }
        val title = headerFmt.format(cal.time)
        val firstDow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1..Sat=7
        val leadingBlanks = if (firstDow == Calendar.SATURDAY) 0 else firstDow
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val cells = mutableListOf<String?>()
        repeat(leadingBlanks) { cells.add(null) }
        for (day in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, day)
            cells.add(sdf.format(cal.time))
        }
        while (cells.size % 7 != 0) cells.add(null)
        return title to cells
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UnifiedCalendarSheet(
    state: LifeLedgerUiState,
    onDismiss: () -> Unit,
    onNavigateEvent: (UnifiedCalendarEvent) -> Unit
) {
    val strings = LocalAppStrings.current
    val todayIso = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()) }
    var selectedDate by remember { mutableStateOf(todayIso) }
    var viewMode by remember { mutableStateOf(UnifiedCalendarViewMode.AGENDA) }
    var moduleFilter by remember { mutableStateOf("ALL") }

    val allEvents = remember(
        state.todos,
        state.plannerBlocks,
        state.revisionBlocks,
        state.goals,
        state.habitLogs,
        state.tutoringSessions,
        state.settings.habitDiscreteMode,
        selectedDate
    ) {
        UnifiedCalendarBuilder.buildEvents(state, selectedDate)
    }

    val filteredEvents = remember(allEvents, moduleFilter) {
        if (moduleFilter == "ALL") allEvents else allEvents.filter { it.moduleKey == moduleFilter }
    }
    val eventsByDate = remember(filteredEvents) { filteredEvents.groupBy { it.dateIso } }

    val displayedEvents = remember(filteredEvents, viewMode, selectedDate) {
        when (viewMode) {
            UnifiedCalendarViewMode.DAY -> filteredEvents.filter { it.dateIso == selectedDate }
            UnifiedCalendarViewMode.WEEK -> {
                val wk = UnifiedCalendarBuilder.weekDatesContaining(selectedDate).toSet()
                filteredEvents.filter { it.dateIso in wk }
            }
            UnifiedCalendarViewMode.MONTH -> filteredEvents.filter { it.dateIso == selectedDate }
            UnifiedCalendarViewMode.AGENDA -> filteredEvents.filter { it.dateIso >= todayIso }.take(40)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        text = strings.os.viewCalendar,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("unified_calendar_close")) {
                    Icon(Icons.Filled.Close, contentDescription = strings.cancelButton)
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                UnifiedCalendarViewMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = viewMode == mode,
                        onClick = { viewMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(idx, UnifiedCalendarViewMode.entries.size),
                        modifier = Modifier.testTag("unified_calendar_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = when (mode) {
                                UnifiedCalendarViewMode.DAY -> "Day"
                                UnifiedCalendarViewMode.WEEK -> "Week"
                                UnifiedCalendarViewMode.MONTH -> "Month"
                                UnifiedCalendarViewMode.AGENDA -> "Agenda"
                            },
                            maxLines = 1,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("ALL", "TASKS", "PLANNER", "STUDY", "TUTORING", "GOALS", "HABITS").forEach { key ->
                    FilterChip(
                        selected = moduleFilter == key,
                        onClick = { moduleFilter = key },
                        label = { Text(key, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            if (viewMode != UnifiedCalendarViewMode.AGENDA) {
                val (monthTitle, cells) = remember(selectedDate) { UnifiedCalendarBuilder.monthCells(selectedDate) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val delta = when (viewMode) {
                            UnifiedCalendarViewMode.DAY -> -1
                            UnifiedCalendarViewMode.WEEK -> -7
                            else -> -30
                        }
                        selectedDate = UnifiedCalendarBuilder.shiftDate(selectedDate, delta)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                    }
                    Text(
                        text = if (viewMode == UnifiedCalendarViewMode.MONTH) monthTitle else selectedDate,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    IconButton(onClick = {
                        val delta = when (viewMode) {
                            UnifiedCalendarViewMode.DAY -> 1
                            UnifiedCalendarViewMode.WEEK -> 7
                            else -> 30
                        }
                        selectedDate = UnifiedCalendarBuilder.shiftDate(selectedDate, delta)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                    }
                }

                if (viewMode == UnifiedCalendarViewMode.MONTH) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("S", "S", "M", "T", "W", "T", "F").forEach { d ->
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                                Text(d, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    cells.chunked(7).forEach { week ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            week.forEach { cellDate ->
                                if (cellDate == null) {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val count = eventsByDate[cellDate]?.size ?: 0
                                    val isSelected = cellDate == selectedDate
                                    val isToday = cellDate == todayIso
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { selectedDate = cellDate }
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = cellDate.takeLast(2).trimStart('0').ifEmpty { "0" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (count > 0) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (displayedEvents.isEmpty()) {
                EmptyStateCard(
                    message = "No scheduled items in this view.",
                    icon = Icons.Outlined.CalendarMonth
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(displayedEvents, key = { it.id }) { ev ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onNavigateEvent(ev)
                                    onDismiss()
                                }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(32.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(Color(ev.accentHex))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ev.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOf(ev.dateIso, ev.subtitle).filter { it.isNotBlank() }.joinToString(" • "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color(ev.accentHex).copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = ev.moduleKey.take(5),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(ev.accentHex),
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    }
                }
            }
        }
    }
}
