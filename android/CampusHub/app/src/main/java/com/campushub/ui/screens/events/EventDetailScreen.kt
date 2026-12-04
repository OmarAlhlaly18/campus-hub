package com.campushub.ui.screens.events

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.*
import com.campushub.ui.theme.ErrorRed
import com.campushub.ui.theme.Success

@Composable
fun EventDetailScreen(
    eventId: Int,
    navController: NavController,
    viewModel: EventDetailViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(eventId) {
        viewModel.load(eventId)
    }

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "Event Details",
                onBackClick = { navController.popBackStack() }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null && state.event == null -> ErrorMessage(state.error!!, onRetry = { viewModel.load(eventId) }, modifier = Modifier.padding(padding))
            state.event != null -> {
                val ev = state.event!!
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    StatusBadge(text = ev.category.uppercase())
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(ev.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(14.dp))

                    InfoRow(Icons.Filled.CalendarToday, "Date", ev.eventDate)
                    InfoRow(Icons.Filled.Schedule, "Time", "${ev.startTime} - ${ev.endTime}")
                    InfoRow(Icons.Filled.LocationOn, "Location", ev.location)
                    InfoRow(Icons.Filled.Person, "Organizer", ev.organizerName ?: "Campus Hub")
                    InfoRow(Icons.Filled.People, "Attendees", "${ev.goingCount} going")

                    HorizontalDivider(modifier = Modifier.padding(vertical = 16.dp))
                    Text("About this event", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(ev.description ?: "No description provided.", style = MaterialTheme.typography.bodyLarge)

                    Spacer(modifier = Modifier.height(24.dp))
                    Text("Your RSVP", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val isGoing = ev.userRsvpStatus == "going"
                        val isNotGoing = ev.userRsvpStatus == "not_going"

                        Button(
                            onClick = { viewModel.rsvp(ev.id, "going") },
                            enabled = !state.isUpdatingRsvp,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isGoing) Success else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isGoing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Going")
                        }

                        Button(
                            onClick = { viewModel.rsvp(ev.id, "not_going") },
                            enabled = !state.isUpdatingRsvp,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isNotGoing) ErrorRed else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isNotGoing) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Cancel, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Not Going")
                        }
                    }
                }
            }
        }
    }
}
