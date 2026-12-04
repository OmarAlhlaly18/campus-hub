package com.campushub.ui.screens.grades

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.campushub.ui.components.*
import com.campushub.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun GradesScreen(
    navController: NavController,
    viewModel: GradesViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            CampusHubTopBar(
                title = "My Grades",
                onBackClick = { navController.popBackStack() }
            )
        }
    ) { padding ->
        when {
            state.isLoading -> LoadingIndicator(Modifier.padding(padding))
            state.error != null -> ErrorMessage(state.error!!, onRetry = viewModel::loadGrades, modifier = Modifier.padding(padding))
            state.grades.isEmpty() -> EmptyState(
                title = "No grades yet",
                subtitle = "Your assessment grades will appear here once published.",
                icon = Icons.Filled.Grade,
                modifier = Modifier.padding(padding)
            )
            else -> {
                LazyColumn(
                    modifier = Modifier.padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("Overall Average", style = MaterialTheme.typography.labelLarge)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${state.averagePercentage.roundToInt()}%",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    items(state.grades) { g ->
                        val pct = (g.grade / g.maxGrade) * 100.0
                        val scoreColor = when {
                            pct >= 80 -> Success
                            pct >= 60 -> Warning
                            else -> ErrorRed
                        }

                        ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    g.courseCode?.let { StatusBadge(text = it) }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(g.courseName ?: "Course", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(g.assessmentName, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${g.semester} ${g.academicYear}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${g.grade} / ${g.maxGrade}",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = scoreColor
                                    )
                                    Text(
                                        text = "${pct.roundToInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = scoreColor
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
