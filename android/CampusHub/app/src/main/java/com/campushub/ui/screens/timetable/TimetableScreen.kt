package com.campushub.ui.screens.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.campushub.ui.components.*
import com.campushub.ui.theme.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter

private val DAYS = listOf(
    0 to "Sun",
    1 to "Mon",
    2 to "Tue",
    3 to "Wed",
    4 to "Thu",
    5 to "Fri",
    6 to "Sat"
)

@Composable
fun TimetableScreen(
    viewModel: TimetableViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    val today = LocalDate.now()
    val todayIndex = today.dayOfWeek.value % 7 // Sunday(7) -> 0 ... Saturday(6) -> 6
    val weekStart = today.minusDays(todayIndex.toLong()).plusWeeks(state.weekOffset.toLong())
    val fmt = DateTimeFormatter.ofPattern("MMM d")
    val weekLabel = if (state.weekOffset == 0) {
        "This week (${weekStart.format(fmt)} - ${weekStart.plusDays(6).format(fmt)})"
    } else {
        "${weekStart.format(fmt)} - ${weekStart.plusDays(6).format(fmt)}"
    }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Weekly Timetable",
                actions = {
                    IconButton(onClick = viewModel::loadTimetable) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (state.isOffline) {
                OfflineBanner()
            }

            // Week navigation
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.changeWeek(-1) }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous Week")
                }
                Text(weekLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                IconButton(onClick = { viewModel.changeWeek(1) }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next Week")
                }
            }

            // Day selector
            ScrollableTabRow(
                selectedTabIndex = DAYS.indexOfFirst { it.first == state.selectedDay }.coerceAtLeast(0),
                edgePadding = 12.dp
            ) {
                DAYS.forEach { (dayNum, label) ->
                    val dayDate = weekStart.plusDays(dayNum.toLong())
                    Tab(
                        selected = state.selectedDay == dayNum,
                        onClick = { viewModel.selectDay(dayNum) },
                        text = { Text("$label ${dayDate.dayOfMonth}") }
                    )
                }
            }

            when {
                state.isLoading -> LoadingIndicator()
                state.error != null -> ErrorMessage(state.error!!, onRetry = viewModel::loadTimetable)
                else -> {
                    val daySlots = state.slots.filter { it.dayOfWeek == state.selectedDay }
                    if (daySlots.isEmpty()) {
                        EmptyState(
                            title = "No classes scheduled",
                            subtitle = "You have no classes on this day.",
                            icon = Icons.Filled.Schedule
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(daySlots) { slot ->
                                val accentColor = when (slot.slotType) {
                                    "lab" -> Teal500
                                    "tutorial" -> Blue500
                                    else -> Navy700
                                }
                                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(modifier = Modifier.height(IntrinsicSize.Min)) {
                                        Box(
                                            modifier = Modifier
                                                .width(6.dp)
                                                .fillMaxHeight()
                                                .background(accentColor)
                                        )
                                        Column(modifier = Modifier.padding(14.dp).weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "${slot.startTime} - ${slot.endTime}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                StatusBadge(text = slot.slotType.uppercase())
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "${slot.courseCode}: ${slot.courseName}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Instructor: ${slot.instructorName}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = "Room: ${slot.room}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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
    }
}
